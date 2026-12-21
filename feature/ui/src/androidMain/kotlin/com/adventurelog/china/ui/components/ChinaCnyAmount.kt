package com.adventurelog.china.ui.components

/**
 * 人民币金额格式化的唯一实现（纯 Kotlin，不依赖 `java.text`）。
 *
 * 预算卡与费用明细行原先各自带一份 `formatCents` / `groupThousands`，金额一旦要改格式就会漏改一处；
 * 现在统一走这里。
 */
object ChinaCnyAmount {

    /** 把 `Long`（分）格式化为人民币：`¥1,280.50`；负数为 `-¥1,280.50`。 */
    fun format(cents: Long): String {
        val negative = cents < 0L
        val absolute = if (negative) -cents else cents
        val yuan = absolute / 100L
        val fen = absolute % 100L
        val prefix = if (negative) "-¥" else "¥"
        return prefix + groupThousands(yuan) + "." + fen.toString().padStart(2, '0')
    }

    /** 千分位分组：1280 → `1,280`。 */
    fun groupThousands(value: Long): String {
        val digits = value.toString()
        return buildString {
            for (index in digits.indices) {
                if (index > 0 && (digits.length - index) % 3 == 0) append(',')
                append(digits[index])
            }
        }
    }
}
