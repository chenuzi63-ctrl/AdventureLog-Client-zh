package com.desarrollodroide.adventurelog.core.data

import android.content.ContentResolver
import android.net.Uri
import java.io.File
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

/** Blocking I/O. Callers retain ownership of supplied streams. */
class LocalBackupManager internal constructor(
    private val database: File,
    private val filesDir: File,
    private val appVersion: String,
    private val schemaVersion: Long,
    private val vacuumInto: (String) -> Unit,
    private val validate: (File, File) -> Unit,
    private val maintenance: LocalBackupMaintenanceCoordinator = LocalBackupMaintenanceCoordinator.global,
    private val closeDatabase: () -> Unit,
    private val resolver: ContentResolver? = null,
    private val move: (File, File) -> Unit = { from, to ->
        Files.move(from.toPath(), to.toPath(), ATOMIC_MOVE)
    },
) {
    fun exportToUri(uri: Uri) = export { archive ->
        checkNotNull(checkNotNull(resolver).openOutputStream(uri, "wt")).use { output ->
            archive.inputStream().use { it.copyTo(output) }
        }
    }

    fun exportToStream(output: OutputStream) = export { archive ->
        archive.inputStream().use { it.copyTo(output) }
        output.flush()
    }

    private fun export(copy: (File) -> Unit) = maintenance.run(MaintenancePhase.Exporting) {
        withWorkspace { work ->
            val archive = work.resolve("output.zip")
            createArchive(work, archive)
            check(archive.length() <= MAX_ARCHIVE)
            check(work.resolve(DATABASE).delete())
            val manifest = verify(archive, work)
            copy(archive)
            manifest
        }
    }

    private fun createArchive(work: File, archive: File) {
        val snapshot = work.resolve(DATABASE)
        vacuumInto(snapshot.absolutePath)
        val storage = LocalMediaStorage(filesDir)
        ZipOutputStream(archive.outputStream().buffered()).use { zip ->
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
        }
    }

    fun importFromUri(uri: Uri) = maintenance.run(MaintenancePhase.Restoring) {
        checkNotNull(checkNotNull(resolver).openInputStream(uri)).use(::restore)
    }

    fun importFromStream(input: InputStream) = maintenance.run(MaintenancePhase.Restoring) {
        restore(input)
    }

    private fun restore(input: InputStream) = withWorkspace { work ->
        val archive = work.resolve("input.zip")
        archive.outputStream().use { output ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var total = 0L
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                total += n
                require(total <= MAX_ARCHIVE)
                output.write(buffer, 0, n)
            }
        }
        val manifest = verify(archive, work)
        val media = work.resolve("media")
        Files.createDirectories(database.parentFile!!.toPath())
        val journal = RestoreJournal(database, filesDir)
        try {
            closeDatabase()
            journal.install(work.resolve(DATABASE), media, move)
        } catch (failure: Throwable) {
            runCatching { journal.recover(validate) }.onFailure(failure::addSuppressed)
            throw failure
        } finally {
            // A closed driver cannot be used again, even after a successful rollback.
            maintenance.requireRestart()
        }
        RestoreResult(requiresRestart = true, manifest = manifest)
    }

    private fun verify(archive: File, work: File): BackupManifest {
        val snapshot = work.resolve(DATABASE)
        val media = work.resolve("media")
        check(media.mkdir())
        val manifest = ZipFile(archive).use { extract(it, work) }
        require(manifest.formatVersion == FORMAT && manifest.schemaVersion in 1..schemaVersion)
        require(snapshot.length() >= 100 && snapshot.sha256() == manifest.dbSha256)
        validate(snapshot, work)
        return manifest
    }

    private fun extract(zip: ZipFile, work: File): BackupManifest {
        val storage = LocalMediaStorage(work)
        val directories = LocalMediaStorage.Folder.entries.map { it.path + "/" } + "media/"
        var count = 0
        var bytes = 0L
        require(zip.size() <= MAX_ENTRIES)
        var remaining = MAX_EXPANDED
        val names = mutableSetOf<String>()
        for (entry in zip.entries()) {
            val name = entry.name
            require(names.add(name)) { "Duplicate ZIP entry" }
            require(entry.size in 0..remaining)
            remaining -= entry.size
            if (name in directories) {
                require(entry.size == 0L)
                continue
            }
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
                    target.fd.sync()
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

    private companion object {
        const val MAX_ARCHIVE = 2L shl 30
        const val MAX_EXPANDED = 4L shl 30
        const val MAX_ENTRIES = 50_000
    }

    private fun <T> withWorkspace(block: (File) -> T): T {
        val root = Files.createDirectories(filesDir.resolve("restore-work").toPath())
        val work = Files.createTempDirectory(root, "backup-").toFile()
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

internal fun File.sha256(): String {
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
