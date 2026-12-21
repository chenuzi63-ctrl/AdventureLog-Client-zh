package com.desarrollodroide.adventurelog.core.domain.usecase

import com.desarrollodroide.adventurelog.core.common.ApiResponse

internal fun ApiResponse.HttpError.toDeleteFailureMessage(): String {
    val status = statusCode?.let { "（HTTP $it）" }.orEmpty()
    return when {
        !detail.isNullOrBlank() -> "删除失败$status：$detail"
        status.isNotEmpty() -> "删除失败$status，请稍后重试。"
        else -> "删除失败，请稍后重试。"
    }
}
