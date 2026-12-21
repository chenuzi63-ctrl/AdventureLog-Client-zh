package com.desarrollodroide.adventurelog.core.data.cache

import com.desarrollodroide.adventurelog.core.common.runSuspendCatching
import android.content.Context
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

internal actual fun currentEpochMillis(): Long = System.currentTimeMillis()

/**
 * Atomic file-backed [OfflineSnapshotStore] storing one `<sanitizedKey>.json` file per key inside
 * [directory]. Writes go to a sibling `.part` temporary file first and replace the target via
 * [Files.move] so readers never observe truncated JSON.
 */
class FileOfflineSnapshotStore(
    private val directory: File,
) : OfflineSnapshotStore {

    private val lock = Any()

    override fun readText(sanitizedKey: String): String? = synchronized(lock) {
        val target = targetFile(sanitizedKey)
        if (!target.isFile) return null
        target.readText(Charsets.UTF_8)
    }

    override fun writeTextAtomically(sanitizedKey: String, content: String): Unit {
        synchronized(lock) {
            if (!directory.exists() && !directory.mkdirs() && !directory.isDirectory) {
                throw IOException("Unable to create snapshot cache directory: $directory")
            }
            if (!directory.isDirectory) {
                throw IOException("Snapshot cache path is not a directory: $directory")
            }

            val target = targetFile(sanitizedKey)
            val tempFile = File.createTempFile(".tmp_${sanitizedKey}_", ".part", directory)
            try {
                FileOutputStream(tempFile).use { fos ->
                    fos.write(content.toByteArray(Charsets.UTF_8))
                    fos.flush()
                    runSuspendCatching { fos.fd.sync() }
                }
                try {
                    Files.move(
                        tempFile.toPath(),
                        target.toPath(),
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE,
                    )
                } catch (_: AtomicMoveNotSupportedException) {
                    Files.move(
                        tempFile.toPath(),
                        target.toPath(),
                        StandardCopyOption.REPLACE_EXISTING,
                    )
                }
            } finally {
                if (tempFile.exists()) {
                    runSuspendCatching { tempFile.delete() }
                }
            }
        }
    }

    override fun delete(sanitizedKey: String): Boolean = synchronized(lock) {
        val target = targetFile(sanitizedKey)
        target.exists() && target.delete()
    }

    override fun deleteAll(): Unit {
        synchronized(lock) {
            if (directory.isDirectory) {
                directory.listFiles()?.forEach { child ->
                    if (child.isFile && (child.name.endsWith(".json") || child.name.endsWith(".part"))) {
                        runSuspendCatching { child.delete() }
                    }
                }
            }
        }
    }

    internal fun targetFile(sanitizedKey: String): File = File(directory, "$sanitizedKey.json")
}

/**
 * Creates a file-backed [OfflineSnapshotCache] rooted at [directory].
 */
fun OfflineSnapshotCache(
    directory: File,
    json: Json = OfflineSnapshotCache.DefaultJson,
    clock: () -> Long = { System.currentTimeMillis() },
): OfflineSnapshotCache = OfflineSnapshotCache(
    store = FileOfflineSnapshotStore(directory),
    json = json,
    clock = clock,
)

/**
 * Creates a file-backed [OfflineSnapshotCache] inside `[Context.getFilesDir]/[dirName]`.
 */
fun OfflineSnapshotCache(
    context: Context,
    dirName: String = OfflineSnapshotCache.DEFAULT_DIR_NAME,
    json: Json = OfflineSnapshotCache.DefaultJson,
    clock: () -> Long = { System.currentTimeMillis() },
): OfflineSnapshotCache = OfflineSnapshotCache(
    directory = File(context.filesDir, dirName),
    json = json,
    clock = clock,
)
