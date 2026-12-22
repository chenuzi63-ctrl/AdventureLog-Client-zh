package com.desarrollodroide.adventurelog.core.network.api

import com.desarrollodroide.adventurelog.core.network.model.response.ContentImageDTO

interface ContentApi {
    /** The image as the server saved it; null if its answer could not be read. */
    suspend fun uploadImage(
        contentType: String,
        objectId: String,
        imageBytes: ByteArray,
        fileName: String
    ): ContentImageDTO?

    suspend fun uploadAttachment(contentType: String, objectId: String, bytes: ByteArray, fileName: String)

    suspend fun deleteImage(imageId: String)

    /** The server refuses (400) an image that is already the primary one. */
    suspend fun setPrimaryImage(imageId: String)
}
