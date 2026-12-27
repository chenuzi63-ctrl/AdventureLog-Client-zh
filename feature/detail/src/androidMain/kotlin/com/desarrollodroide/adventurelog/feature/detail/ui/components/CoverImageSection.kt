package com.desarrollodroide.adventurelog.feature.detail.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.rememberAsyncImagePainter
import com.desarrollodroide.adventurelog.feature.ui.di.LocalImageLoader
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 有封面照片时的顶部封面与悬浮操作按钮（纯 Miuix 0.9.4）。 */
@Composable
fun CoverImageWithButtons(
    imageUrl: String,
    onBackClick: () -> Unit,
    onShareClick: () -> Unit,
    onEditClick: (() -> Unit)? = null,
    showBack: Boolean = true,
    isSharing: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val imageLoader = LocalImageLoader.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(300.dp),
    ) {
        Image(
            painter = rememberAsyncImagePainter(
                model = imageUrl,
                imageLoader = imageLoader,
            ),
            contentDescription = "地点照片",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        if (showBack) {
            CoverButton(
                icon = ChinaIcons.Back,
                description = "返回",
                onClick = onBackClick,
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(16.dp)
                    .align(Alignment.TopStart),
            )
        }

        Row(
            modifier = Modifier
                .statusBarsPadding()
                .padding(16.dp)
                .align(Alignment.TopEnd),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (onEditClick != null) {
                CoverButton(icon = ChinaIcons.Edit, description = "编辑地点", onClick = onEditClick)
            }
            CoverButton(icon = ChinaIcons.Share, description = "分享", onClick = onShareClick)
        }
    }
}

@Composable
private fun CoverButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    IconButton(
        onClick = onClick,
        modifier = modifier,
        backgroundColor = colors.surface.copy(alpha = 0.85f),
        cornerRadius = 22.dp,
        minWidth = 44.dp,
        minHeight = 44.dp,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = colors.onSurface,
            modifier = Modifier.size(22.dp),
        )
    }
}

/**
 * 地点无封面照片时的紧凑顶栏（纯 Miuix 0.9.4）。
 */
@Composable
fun CompactPlaceBar(
    onBackClick: () -> Unit,
    onShareClick: () -> Unit,
    onEditClick: (() -> Unit)? = null,
    showBack: Boolean = true,
    isSharing: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.surface)
            .statusBarsPadding(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showBack) {
                BarButton(icon = ChinaIcons.Back, description = "返回", onClick = onBackClick)
            }
            Spacer(Modifier.weight(1f))
            if (onEditClick != null) {
                BarButton(icon = ChinaIcons.Edit, description = "编辑地点", onClick = onEditClick)
            }
            BarButton(icon = ChinaIcons.Share, description = "分享", onClick = onShareClick, loading = isSharing)
        }
        HorizontalDivider(color = colors.dividerLine.copy(alpha = 0.45f))
    }
}

@Composable
private fun BarButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    loading: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    IconButton(
        onClick = onClick,
        enabled = !loading,
        minWidth = 44.dp,
        minHeight = 44.dp,
        cornerRadius = 22.dp,
    ) {
        if (loading) {
            CircularProgressIndicator(size = 20.dp)
        } else {
            Icon(
                imageVector = icon,
                contentDescription = description,
                tint = colors.onSurface,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

/**
 * 地点暂无照片时的引导卡片（纯 Miuix 0.9.4，虚线超椭圆外框 + 分类图标占位 + 添加照片入口）。
 */
@Composable
fun NoPhotoCard(
    categoryIcon: String?,
    onAddPhoto: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val corner = 20.dp
    val dash = colors.outline.copy(alpha = 0.5f)
    val emoji = categoryIcon?.takeIf { it.isNotBlank() }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .squircleBackground(color = colors.surfaceContainer, cornerRadius = corner)
            .drawBehind {
                val stroke = 1.dp.toPx()
                drawRoundRect(
                    color = dash,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(corner.toPx()),
                    style = Stroke(
                        width = stroke,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx())),
                    ),
                )
            }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .squircleBackground(
                    color = if (emoji != null) colors.secondaryContainer else colors.surfaceContainerHigh,
                    cornerRadius = 16.dp,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (emoji != null) {
                Text(text = emoji, fontSize = 24.sp)
            } else {
                Icon(
                    imageVector = ChinaIcons.Location,
                    contentDescription = null,
                    tint = colors.onSurfaceVariantSummary,
                    modifier = Modifier.size(26.dp),
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "暂无照片",
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceContainer,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "在地点编辑页添加一张照片，它就会成为封面图。",
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
            )
        }
        TextButton(
            text = "添加照片",
            onClick = onAddPhoto,
            colors = ButtonDefaults.textButtonColorsPrimary(),
            cornerRadius = 14.dp,
            minHeight = 36.dp,
            insideMargin = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}
