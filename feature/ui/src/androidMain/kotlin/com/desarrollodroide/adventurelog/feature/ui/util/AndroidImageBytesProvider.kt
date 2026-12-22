package com.desarrollodroide.adventurelog.feature.ui.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.provider.OpenableColumns
import androidx.core.net.toUri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.koin.core.scope.Scope
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import kotlin.math.max
import kotlin.math.min

class AndroidImageBytesProvider(
    private val context: Context
) : ImageBytesProvider {

    override suspend fun getImageBytes(uri: String): ByteArray? = withContext(Dispatchers.IO) {
        var decoded: Bitmap? = null
        var oriented: Bitmap? = null
        try {
            val androidUri = uri.toUri()
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(androidUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            } ?: return@withContext null
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null

            var sampleSize = 1
            while (max(bounds.outWidth, bounds.outHeight) / sampleSize > MAX_IMAGE_EDGE) {
                sampleSize *= 2
            }
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            decoded = context.contentResolver.openInputStream(androidUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, options)
            } ?: return@withContext null

            val orientation = context.contentResolver.openInputStream(androidUri)?.use { input ->
                ExifInterface(input).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
            val matrix = orientationMatrix(orientation)
            oriented = if (matrix.isIdentity) {
                decoded
            } else {
                Bitmap.createBitmap(
                    decoded!!, 0, 0, decoded!!.width, decoded!!.height, matrix, true,
                )
            }

            val output = ByteArrayOutputStream()
            for (quality in INITIAL_JPEG_QUALITY downTo MIN_JPEG_QUALITY step JPEG_QUALITY_STEP) {
                output.reset()
                if (!oriented!!.compress(Bitmap.CompressFormat.JPEG, quality, output)) {
                    return@withContext null
                }
                if (output.size() <= MAX_IMAGE_BYTES) return@withContext output.toByteArray()
            }
            null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } finally {
            if (oriented != null && oriented !== decoded) oriented.recycle()
            decoded?.recycle()
        }
    }

    private fun orientationMatrix(orientation: Int): Matrix = Matrix().apply {
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                setRotate(180f)
                postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                setRotate(90f)
                postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                setRotate(-90f)
                postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> setRotate(-90f)
        }
    }

    override fun getFileName(uri: String): String {
        val androidUri = uri.toUri()
        var fileName = "image.jpg"

        runCatching {
            context.contentResolver.query(androidUri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1) {
                        cursor.getString(nameIndex)?.takeIf { it.isNotBlank() }?.let {
                            fileName = it
                        }
                    }
                }
            }
        }

        return fileName
    }

    override suspend fun downloadImageFromUrl(url: String): ByteArray? = withContext(Dispatchers.IO) {
        val connection = try {
            URL(url).openConnection() as? HttpURLConnection
        } catch (_: Exception) {
            null
        } ?: return@withContext null
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = NETWORK_TIMEOUT_MS
            connection.readTimeout = NETWORK_TIMEOUT_MS
            connection.instanceFollowRedirects = true
            if (connection.contentLengthLong > MAX_DOWNLOAD_BYTES) return@withContext null
            connection.connect()
            if (connection.responseCode !in 200..299) return@withContext null
            connection.inputStream.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var total = 0
                while (true) {
                    val count = input.read(buffer, 0, min(buffer.size, MAX_DOWNLOAD_BYTES - total + 1))
                    if (count < 0) break
                    total += count
                    if (total > MAX_DOWNLOAD_BYTES) return@withContext null
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val MAX_IMAGE_EDGE = 2048
        const val MAX_IMAGE_BYTES = 4 * 1024 * 1024
        const val INITIAL_JPEG_QUALITY = 85
        const val MIN_JPEG_QUALITY = 10
        const val JPEG_QUALITY_STEP = 5
        const val NETWORK_TIMEOUT_MS = 15_000
        const val MAX_DOWNLOAD_BYTES = 10 * 1024 * 1024
    }
}

/** The Android Context, already registered by androidContext(). */
actual fun Scope.createImageBytesProvider(): ImageBytesProvider {
    return AndroidImageBytesProvider(get())
}
