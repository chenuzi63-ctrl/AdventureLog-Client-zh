package com.desarrollodroide.adventurelog.core.domain.usecase

import com.desarrollodroide.adventurelog.core.common.ApiResponse

internal const val CANT_REACH_SERVER = "无法连接服务器，请检查网络连接。"
internal const val DECODE_AFTER_SUCCESS_MESSAGE = "数据可能已保存，但返回解析异常，请刷新列表确认，请勿重复提交"

/** A write that returned 2xx must never be presented as a rejected write. */
internal fun ApiResponse.HttpError.saveFailureMessage(): String {
    if (isDecodeErrorAfterSuccess) return DECODE_AFTER_SUCCESS_MESSAGE
    val status = statusCode?.let { "（HTTP $it）" }.orEmpty()
    return when {
        !detail.isNullOrBlank() -> "保存失败$status：$detail"
        status.isNotEmpty() -> "保存失败$status，请稍后重试。"
        else -> "保存失败，请稍后重试。"
    }
}
