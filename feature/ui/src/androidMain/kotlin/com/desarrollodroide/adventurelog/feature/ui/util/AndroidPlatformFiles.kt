package com.desarrollodroide.adventurelog.feature.ui.util

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.scope.Scope
import java.io.File

private val logger = Logger.withTag("AndroidPlatformFiles")

class AndroidPlatformFiles(
    private val context: Context
) : PlatformFiles {

    override suspend fun open(bytes: ByteArray, fileName: String): Boolean =
        hand(bytes, fileName) { uri, mimeType ->
            Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

    override suspend fun share(bytes: ByteArray, fileName: String): Boolean =
        hand(bytes, fileName) { uri, mimeType ->
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri(null, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }

    /** Writes the bytes where another app can read them, then starts [buildIntent] in a chooser. */
    private suspend fun hand(
        bytes: ByteArray,
        fileName: String,
        buildIntent: (uri: Uri, mimeType: String) -> Intent
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            // One directory, rewritten each time: these are throwaway copies for another app to
            // read, not a download folder the user manages.
            val directory = File(context.cacheDir, SHARED_DIR).apply { mkdirs() }
            val file = File(directory, fileName.sanitisedFileName())
            file.writeBytes(bytes)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                file
            )

            // A chooser, and no resolveActivity check first: since Android 11 that call is
            // filtered by package visibility and answers null even when a handler is installed,
            // which made every attachment look unopenable.
            val chooser = Intent.createChooser(
                buildIntent(uri, mimeTypeFor(file.extension)),
                null
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            context.startActivity(chooser)
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: ActivityNotFoundException) {
            false
        } catch (e: Exception) {
            logger.e(e) { "Failed to hand off file" }
            false
        }
    }

    /** The handed-over copies above, and the camera's captures (CameraCapture.android.kt). */
    override suspend fun delete() {
        withContext(Dispatchers.IO) {
            File(context.cacheDir, SHARED_DIR).deleteRecursively()
            File(context.cacheDir, CAMERA_DIR).deleteRecursively()
            File(context.cacheDir, SHARED_POSTERS_DIR).deleteRecursively()
        }
    }

    /** The cache folders file_paths.xml lets other apps read: the only ones anything is shared from. */
    internal companion object {
        const val SHARED_DIR = "attachments"
        const val CAMERA_DIR = "images"
        const val SHARED_POSTERS_DIR = "shared_posters"
    }
}

/** Keeps a server-supplied name from escaping the cache directory. */
private fun String.sanitisedFileName(): String =
    substringAfterLast('/')
        .substringAfterLast('\\')
        .trim()
        .takeIf { it.isNotEmpty() && it != "." && it != ".." }
        ?: "attachment"

/** The Android `Context`, already registered by `androidContext()`. */
actual fun Scope.createPlatformFiles(): PlatformFiles =
    AndroidPlatformFiles(get<Context>())
