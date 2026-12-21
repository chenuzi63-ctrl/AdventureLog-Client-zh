package com.desarrollodroide.adventurelog.core.data

import com.desarrollodroide.adventurelog.core.common.ApiResponse
import com.desarrollodroide.adventurelog.core.network.ktor.HttpException

internal fun HttpException.toApiResponse(): ApiResponse = when (code) {
    401 -> ApiResponse.InvalidCredentials
    403 -> ApiResponse.Forbidden
    else -> ApiResponse.HttpError.WithDetails(
        statusCode = code,
        detail = detail,
        isDecodeErrorAfterSuccess = isDecodeErrorAfterSuccess,
    )
}
