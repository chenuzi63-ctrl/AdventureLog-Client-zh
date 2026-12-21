package com.desarrollodroide.adventurelog.feature.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * 字体家族兼容入口：已移除内置可变字体资源，统一使用系统默认字体 [FontFamily.Default]。
 */
@Composable
fun robotoFlex(): FontFamily = FontFamily.Default

/**
 * 紧凑标题字体家族兼容入口：已移除内置可变字体资源，统一使用系统默认字体 [FontFamily.Default]。
 */
@Composable
fun robotoFlexCondensed(size: TextUnit): FontFamily = FontFamily.Default

/**
 * 标题字重与紧凑行高规格（纯样式对象，不依赖 Compose 环境，便于单元测试校验）。
 */
fun DisplaySpec(size: TextUnit): TextStyle {
    require(size.isSp) { "Display sizes are in sp" }
    return TextStyle(
        fontWeight = FontWeight(800),
        fontSize = size,
        lineHeight = (size.value * 0.95f).sp,
        letterSpacing = 0.sp,
    )
}

/** 国家/地区代码徽标字样规格（如 "CN"、"JP"）。 */
val StampSpec: TextStyle = TextStyle(
    fontWeight = FontWeight(800),
    fontSize = 15.sp,
    letterSpacing = 1.sp,
)

/** 兼容现有页面引用的标题/徽标样式入口，统一使用系统默认字体 [FontFamily.Default]。 */
object AdventureType {
    @Composable
    fun display(size: TextUnit): TextStyle = DisplaySpec(size).copy(fontFamily = FontFamily.Default)

    @Composable
    fun stamp(): TextStyle = StampSpec.copy(fontFamily = FontFamily.Default)
}
