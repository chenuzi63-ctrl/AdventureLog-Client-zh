package com.desarrollodroide.adventurelog.core.domain.usecase

import com.desarrollodroide.adventurelog.core.common.ApiResponse

// Public: existing collection/location UI state imports this shared value directly.
const val CANT_REACH_SERVER = "无法连接服务器，请检查网络连接。"
internal const val DECODE_AFTER_SUCCESS_MESSAGE = "数据可能已保存，但返回解析异常，请刷新列表确认，请勿重复提交"

/** A write that returned 2xx must never be presented as a rejected write. */
internal fun ApiResponse.saveFailureMessage(): String {
    // Either.Left.value is a public cross-module property, so callers cannot smart-cast it in `when`.
    val error = this as? ApiResponse.HttpError ?: return "保存失败，请稍后重试。"
    if (error.isDecodeErrorAfterSuccess) return DECODE_AFTER_SUCCESS_MESSAGE
    val status = error.statusCode?.let { "（HTTP $it）" }.orEmpty()
    return when {
        !error.detail.isNullOrBlank() -> "保存失败$status：${error.detail}"
        status.isNotEmpty() -> "保存失败$status，请稍后重试。"
        else -> "保存失败，请稍后重试。"
    }
}
