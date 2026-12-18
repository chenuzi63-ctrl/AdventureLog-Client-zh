package com.desarrollodroide.adventurelog.core.common.data

/**
 * 国内化收口后的默认时区定义（固定锁定为 `Asia/Shanghai`）。
 */
object TimezoneData {
    const val DEFAULT_TIMEZONE = "Asia/Shanghai"

    val allTimezones: List<String> = listOf(DEFAULT_TIMEZONE)
}
