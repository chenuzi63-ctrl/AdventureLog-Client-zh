package com.desarrollodroide.adventurelog.feature.ui.util

import io.ktor.client.HttpClient
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.contentLength
import io.ktor.http.isSuccess
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CancellationException

/**
 * Fetches a file from the user's own server.
 *
 * Attachments sit behind the same auth check as location photos, so this goes through the client
 * that attaches the session token for the signed-in origin - the same one the image loader uses.
 * Anything opened with a plain request would come back 403.
 */
class AuthenticatedFileDownloader(
    private val client: HttpClient,
    private val maxBytes: Int = MAX_DOWNLOAD_BYTES,
) {
    suspend fun download(url: String): ByteArray? = try {
        client.prepareGet(url).execute { response ->
            if (!response.status.isSuccess()) return@execute null
            val declaredLength = response.contentLength()
            if (declaredLength != null && declaredLength > maxBytes) return@execute null

            val channel = response.bodyAsChannel()
            val chunks = mutableListOf<ByteArray>()
            val buffer = ByteArray(READ_BUFFER_SIZE)
            var total = 0

            while (true) {
                val toRead = minOf(buffer.size.toLong(), maxBytes.toLong() - total.toLong() + 1L).toInt()
                val count = channel.readAvailable(buffer, 0, toRead)
                if (count < 0) break
                if (count == 0) continue
                total += count
                if (total > maxBytes) {
                    channel.cancel(null)
                    return@execute null
                }
                chunks.add(buffer.copyOf(count))
            }

            if (total == 0) return@execute ByteArray(0)
            val result = ByteArray(total)
            var offset = 0
            for (chunk in chunks) {
                chunk.copyInto(result, destinationOffset = offset)
                offset += chunk.size
            }
            result
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    internal companion object {
        const val MAX_DOWNLOAD_BYTES = 25 * 1024 * 1024
        private const val READ_BUFFER_SIZE = 64 * 1024
    }
}
