package com.desarrollodroide.adventurelog.core.data

import java.io.File
import java.io.IOException
import java.io.InputStream

class LocalMediaStorage(filesDir: File) {
    enum class Folder(val path: String) {
        IMAGES("media/images"),
        ATTACHMENTS("media/attachments"),
    }

    private val root = filesDir.canonicalFile

    /** The caller owns the input stream. Never use a supplied filename as a path. */
    fun write(folder: Folder, input: InputStream, extension: String = "bin"): String {
        require(extension.matches(Regex("[a-zA-Z0-9]{1,16}")))
        val dir = File(root, folder.path)
        require(dir.canonicalFile == dir)
        if (!dir.mkdirs() && !dir.isDirectory) throw IOException("Cannot create media directory")
        val target = File.createTempFile("media-", ".$extension", dir)
        try {
            target.outputStream().use { input.copyTo(it) }
            return "${folder.path}/${target.name}"
        } catch (failure: Throwable) {
            target.delete()
            throw failure
        }
    }

    fun resolve(relativePath: String): File {
        val folder = relativePath.substringBeforeLast('/', "")
        val name = relativePath.substringAfterLast('/')
        require(Folder.entries.any { it.path == folder })
        require(name.isNotBlank() && name != "." && name != ".." && name.none { it in "\\:\u0000" })
        val file = File(root, relativePath)
        require(file.canonicalFile == file)
        return file
    }

    fun delete(relativePath: String) {
        val file = resolve(relativePath)
        if (file.exists() && (!file.isFile || !file.delete())) throw IOException("Cannot remove media file")
    }

    internal fun deleteOrphans(paths: Set<String>, referenced: (String) -> Boolean) {
        var failure: IOException? = null
        for (path in paths) {
            if (referenced(path)) continue
            try {
                delete(path)
            } catch (error: IOException) {
                failure = error
            }
        }
        failure?.let { throw it }
    }
}
