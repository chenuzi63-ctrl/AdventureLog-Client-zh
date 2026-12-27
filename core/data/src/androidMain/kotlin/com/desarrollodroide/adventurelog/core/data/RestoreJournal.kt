package com.desarrollodroide.adventurelog.core.data

import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class RestoreRecord(val present: List<Boolean>, val phase: String, val digest: String)

internal class RestoreJournal(
    private val database: File,
    private val files: File,
) {
    private val marker = files.resolve("restore_pending.json")
    private val media = files.resolve("media")
    private val paths = listOf("", "-wal", "-shm", "-journal").map { File(database.path + it) } + media
    private fun backup(path: File) = File(path.path + ".bak")

    private fun persist(record: RestoreRecord) {
        val temp = files.resolve("restore_pending.tmp")
        FileOutputStream(temp).use {
            it.write(Json.encodeToString(record).toByteArray())
            it.fd.sync()
        }
        Files.move(temp.toPath(), marker.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
    }

    fun install(snapshot: File, staged: File, move: (File, File) -> Unit) {
        check(!marker.exists() && paths.none { backup(it).exists() })
        val record = RestoreRecord(paths.map { it.exists() }, "preparing", snapshot.sha256())
        persist(record)
        for (path in paths) if (path.exists()) move(path, backup(path))
        move(snapshot, database)
        move(staged, media)
        persist(record.copy(phase = "installed"))
    }

    fun recover(validate: (File, File) -> Unit) {
        if (!marker.exists()) return
        val record = Json.decodeFromString<RestoreRecord>(marker.readText())
        require(record.present.size == paths.size)
        val commit = record.phase == "committed" || (record.phase == "installed" && runCatching {
            check(media.isDirectory && database.sha256() == record.digest)
            validate(database, files)
        }.isSuccess)
        // Persist the decision before touching any old copy. Replaying either branch is safe.
        if (commit) {
            if (record.phase != "committed") persist(record.copy(phase = "committed"))
            for (path in paths) check(backup(path).deleteRecursively())
        } else {
            if (record.phase == "installed") persist(record.copy(phase = "preparing"))
            paths.forEachIndexed { index, path ->
                val old = backup(path)
                if (old.exists()) {
                    check(path.deleteRecursively())
                    Files.move(old.toPath(), path.toPath(), ATOMIC_MOVE)
                } else if (!record.present[index]) {
                    check(path.deleteRecursively())
                } else {
                    check(path.exists())
                }
            }
        }
        check(marker.delete())
    }
}
