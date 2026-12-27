package com.desarrollodroide.adventurelog.core.data

import android.content.ContentResolver
import android.net.Uri
import java.io.File
import java.io.FilterOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.security.MessageDigest
import java.util.zip.CRC32
import java.util.zip.CheckedInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private const val DATABASE = "adventurelog.db"
private const val MANIFEST = "manifest.json"
private const val FORMAT = 1

@Serializable
data class BackupManifest(
    val formatVersion: Int,
    val appVersion: String,
    val schemaVersion: Long,
    val createdAtEpochMs: Long,
    val dbSha256: String,
    val mediaFileCount: Int,
    val totalMediaBytes: Long,
)

data class RestoreResult(val requiresRestart: Boolean, val manifest: BackupManifest)

/**
 * Blocking I/O. The caller owns supplied streams and must suspend repository writes during
 * backup and all database/media access during restore until the application restarts.
 */
class LocalBackupManager internal constructor(
    private val database: File,
    private val filesDir: File,
    private val appVersion: String,
    private val schemaVersion: Long,
    private val vacuumInto: (String) -> Unit,
    private val integrityCheck: (File) -> Boolean,
    private val closeDatabase: () -> Unit,
    private val resolver: ContentResolver? = null,
    private val move: (File, File) -> Unit = { from, to ->
        Files.move(from.toPath(), to.toPath(), ATOMIC_MOVE)
    },
) {
    fun exportToUri(uri: Uri): BackupManifest =
        checkNotNull(checkNotNull(resolver).openOutputStream(uri, "wt")).use(::exportToStream)

    fun importFromUri(uri: Uri): RestoreResult =
        checkNotNull(checkNotNull(resolver).openInputStream(uri)).use(::importFromStream)

    @Synchronized
    fun exportToStream(output: OutputStream): BackupManifest = withWorkspace { work ->
        val snapshot = work.resolve(DATABASE)
        vacuumInto(snapshot.absolutePath)
        val storage = LocalMediaStorage(filesDir)
        val sink = object : FilterOutputStream(output) {
            override fun write(bytes: ByteArray, off: Int, len: Int) = out.write(bytes, off, len)
            override fun close() = flush()
        }
        ZipOutputStream(sink.buffered()).use { zip ->
            zip.addFile(DATABASE, snapshot)
            var count = 0
            var bytes = 0L
            for (folder in LocalMediaStorage.Folder.entries) {
                val dir = filesDir.resolve(folder.path)
                if (!dir.exists()) continue
                require(dir.canonicalFile == dir.absoluteFile)
                for (file in checkNotNull(dir.listFiles())) {
                    val name = folder.path + "/" + file.name
                    bytes += zip.addFile(name, storage.resolve(name))
                    count++
                }
            }
            val manifest = BackupManifest(
                FORMAT, appVersion, schemaVersion, System.currentTimeMillis(), snapshot.sha256(), count, bytes,
            )
            zip.putNextEntry(ZipEntry(MANIFEST))
            zip.write(Json.encodeToString(manifest).toByteArray())
            zip.closeEntry()
            manifest
        }
    }

    @Synchronized
    fun importFromStream(input: InputStream): RestoreResult = withWorkspace { work ->
        // ZipFile requires the central directory, so truncated archives cannot pass as complete.
        val archive = work.resolve("input.zip")
        archive.outputStream().use { input.copyTo(it) }
        val snapshot = work.resolve(DATABASE)
        val media = work.resolve("media")
        check(media.mkdir())
        val manifest = ZipFile(archive).use { extract(it, work) }
        require(manifest.formatVersion == FORMAT && manifest.schemaVersion in 1..schemaVersion)
        require(snapshot.length() >= 100 && snapshot.sha256() == manifest.dbSha256)
        require(integrityCheck(snapshot)) { "SQLite integrity check failed" }
        replace(snapshot, media)
        RestoreResult(requiresRestart = true, manifest = manifest)
    }

    private fun extract(zip: ZipFile, work: File): BackupManifest {
        val storage = LocalMediaStorage(work)
        val directories = LocalMediaStorage.Folder.entries.map { it.path + "/" } + "media/"
        var count = 0
        var bytes = 0L
        val names = mutableSetOf<String>()
        for (entry in zip.entries()) {
            val name = entry.name
            require(names.add(name)) { "Duplicate ZIP entry" }
            if (name in directories) continue
            val file = when (name) {
                DATABASE -> work.resolve(name)
                MANIFEST -> work.resolve(name).also { require(entry.size in 1..65536) }
                // LocalMediaStorage accepts only a single safe filename below an allowed folder.
                else -> storage.resolve(name).also { count++ }
            }
            Files.createDirectories(file.parentFile!!.toPath())
            check(file.createNewFile())
            val crc = CRC32()
            val size = CheckedInputStream(zip.getInputStream(entry), crc).use { source ->
                file.outputStream().use { target ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var written = 0L
                    while (true) {
                        val n = source.read(buffer)
                        if (n < 0) break
                        written += n
                        require(written <= entry.size)
                        target.write(buffer, 0, n)
                    }
                    written
                }
            }
            require(size == entry.size && crc.value == entry.crc)
            if (name.startsWith("media/")) bytes += size
        }
        require(MANIFEST in names && DATABASE in names)
        val manifest = Json.decodeFromString<BackupManifest>(work.resolve(MANIFEST).readText())
        require(count == manifest.mediaFileCount && bytes == manifest.totalMediaBytes)
        return manifest
    }

    private fun replace(snapshot: File, media: File) {
        Files.createDirectories(database.absoluteFile.parentFile!!.toPath())
        val liveMedia = filesDir.resolve("media")
        val originals = listOf("", "-wal", "-shm", "-journal").map { File(database.path + it) } + liveMedia
        val backups = originals.associateWith { File(it.path + ".bak") }
        check(backups.values.none { it.exists() }) { "Previous restore needs recovery" }
        val undo = mutableListOf<Pair<File, File>>()
        fun relocate(from: File, to: File) {
            move(from, to)
            undo.add(to to from)
        }
        closeDatabase()
        try {
            for ((live, backup) in backups) if (live.exists()) relocate(live, backup)
            relocate(snapshot, database)
            relocate(media, liveMedia)
        } catch (failure: Throwable) {
            // Keep any unrecovered .bak outside the disposable workspace.
            for ((from, to) in undo.asReversed()) {
                runCatching { move(from, to) }.onFailure(failure::addSuppressed)
            }
            throw failure
        }
        backups.values.forEach { it.deleteRecursively() }
    }

    private fun <T> withWorkspace(block: (File) -> T): T {
        val work = Files.createTempDirectory(filesDir.toPath(), "backup-").toFile()
        return try {
            block(work)
        } finally {
            work.deleteRecursively()
        }
    }
}

private fun ZipOutputStream.addFile(name: String, file: File): Long {
    putNextEntry(ZipEntry(name))
    val size = file.inputStream().use { it.copyTo(this) }
    closeEntry()
    return size
}

private fun File.sha256(): String {
    val digest = MessageDigest.getInstance("SHA-256")
    inputStream().use { input ->
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        while (true) {
            val n = input.read(buffer)
            if (n < 0) break
            digest.update(buffer, 0, n)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}
