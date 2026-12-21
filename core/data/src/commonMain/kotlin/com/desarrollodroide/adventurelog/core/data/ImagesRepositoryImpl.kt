package com.desarrollodroide.adventurelog.core.data

import kotlinx.coroutines.CancellationException
import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.ImagesRepository
import com.desarrollodroide.adventurelog.core.network.datasource.AdventureLogNetwork
import com.desarrollodroide.adventurelog.core.model.ContentImage
import com.desarrollodroide.adventurelog.core.network.ktor.HttpException
import com.desarrollodroide.adventurelog.core.network.model.response.toDomainModel
import kotlinx.io.IOException

class ImagesRepositoryImpl(
    private val networkDataSource: AdventureLogNetwork
) : ImagesRepository {

    override suspend fun uploadImage(
        contentType: String,
        objectId: String,
        imageBytes: ByteArray,
        fileName: String
    ): Either<ApiResponse, ContentImage?> {
        return try {
            val saved = networkDataSource.uploadImage(
                contentType = contentType,
                objectId = objectId,
                imageBytes = imageBytes,
                fileName = fileName
            )
            Either.Right(saved?.toDomainModel())
        } catch (e: IOException) {
            Either.Left(ApiResponse.IOException)
        } catch (e: HttpException) {
            Either.Left(e.toApiResponse())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Either.Left(ApiResponse.HttpError)
        }
    }

    override suspend fun deleteImage(imageId: String): Either<ApiResponse, Unit> =
        call { networkDataSource.deleteImage(imageId) }

    override suspend fun setPrimaryImage(imageId: String): Either<ApiResponse, Unit> =
        call { networkDataSource.setPrimaryImage(imageId) }

    private suspend fun call(block: suspend () -> Unit): Either<ApiResponse, Unit> = try {
        block()
        Either.Right(Unit)
    } catch (e: IOException) {
        Either.Left(ApiResponse.IOException)
    } catch (e: HttpException) {
        Either.Left(e.toApiResponse())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Either.Left(ApiResponse.HttpError)
    }
}
