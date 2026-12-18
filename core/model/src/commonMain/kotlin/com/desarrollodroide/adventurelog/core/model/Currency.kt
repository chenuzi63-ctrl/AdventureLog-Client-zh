package com.desarrollodroide.adventurelog.core.model

/**
 * 国内化收口后的币种定义：默认锁定人民币（`CNY`），同时保留数据模型字段与金额格式化能力，
 * 确保与服务端存量多币种数据完全兼容。
 */
object Currencies {

    const val DEFAULT = "CNY"

    val options: List<Pair<String, String>> = listOf(
        "CNY" to "人民币"
    )

    fun labelFor(code: String?): String =
        options.firstOrNull { it.first == code }?.second ?: code.orEmpty()

    /**
     * 整数金额不带小数，非整数金额固定保留两位小数，与服务端存储与展示规则一致。
     */
    fun formatAmount(amount: Double): String {
        if (amount % 1.0 == 0.0) return amount.toLong().toString()

        val cents = kotlin.math.round(amount * 100).toLong()
        val whole = cents / 100
        val fraction = (if (cents < 0) -cents else cents) % 100
        return "$whole.${fraction.toString().padStart(2, '0')}"
    }
}
