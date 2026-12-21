package com.desarrollodroide.adventurelog.core.domain.usecase

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.common.Either
import com.desarrollodroide.adventurelog.core.domain.repository.ImagesRepository
import com.desarrollodroide.adventurelog.core.model.ContentImage

class UploadImageUseCase(
    private val imagesRepository: ImagesRepository
) {
    suspend operator fun invoke(
        contentType: String,
        objectId: String,
        imageBytes: ByteArray,
        fileName: String
    ): Either<String, ContentImage?> {
        if (imageBytes.isEmpty()) {
            return Either.Left("图片数据为空")
        }

        return when (val result = imagesRepository.uploadImage(
            contentType = contentType,
            objectId = objectId,
            imageBytes = imageBytes,
            fileName = fileName
        )) {
            is Either.Left -> {
                when (val error = result.value) {
                    is ApiResponse.IOException -> Either.Left(CANT_REACH_SERVER)
                    is ApiResponse.HttpError -> Either.Left(
                        if (error.isDecodeErrorAfterSuccess) DECODE_AFTER_SUCCESS_MESSAGE
                        else "图片上传失败，请稍后重试。"
                    )
                    is ApiResponse.Forbidden -> Either.Left("你没有权限执行此操作。")
                    is ApiResponse.InvalidCredentials -> Either.Left("登录状态已过期，请重新登录。")
                }
            }
            is Either.Right -> Either.Right(result.value)
        }
    }
}