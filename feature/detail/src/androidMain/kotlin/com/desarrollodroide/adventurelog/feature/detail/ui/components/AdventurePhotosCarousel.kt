package com.desarrollodroide.adventurelog.feature.detail.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import coil3.ImageLoader
import coil3.compose.rememberAsyncImagePainter
import com.desarrollodroide.adventurelog.core.model.ContentImage
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelDialog
import com.desarrollodroide.adventurelog.feature.ui.di.LocalImageLoader
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 地点相册横向轮播与全屏缩放查看器（纯 Miuix 0.9.4 + [TopLevelDialog] 删除确认）。
 */
@Composable
fun AdventurePhotosCarousel(
    images: List<ContentImage>,
    onAddPhoto: (() -> Unit)? = null,
    onDeletePhoto: ((ContentImage) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val imageLoader = LocalImageLoader.current
    val colors = MiuixTheme.colorScheme
    var showFullscreen by remember { mutableStateOf(false) }
    var selectedImageIndex by remember { mutableIntStateOf(0) }
    var pendingDeletePhoto by remember { mutableStateOf<ContentImage?>(null) }

    Column(modifier = modifier.fillMaxWidth()) {
        onAddPhoto?.let { addCallback ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = addCallback,
                    backgroundColor = colors.primaryContainer,
                    cornerRadius = 18.dp,
                    minWidth = 36.dp,
                    minHeight = 36.dp,
                ) {
                    Icon(
                        imageVector = ChinaIcons.Add,
                        contentDescription = "添加照片",
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 0.dp),
        ) {
            itemsIndexed(
                items = images,
                key = { index, image -> image.id.ifBlank { "photo_$index" } },
            ) { index, image ->
                PhotoCarouselItem(
                    image = image,
                    index = index,
                    imageLoader = imageLoader,
                    onClick = {
                        selectedImageIndex = index
                        showFullscreen = true
                    },
                    onDeleteClick = onDeletePhoto?.let { { pendingDeletePhoto = image } },
                    modifier = Modifier
                        .width(136.dp)
                        .height(120.dp)
                        .squircleClip(18.dp),
                )
            }
        }
    }

    if (showFullscreen && images.isNotEmpty()) {
        FullscreenImageViewer(
            images = images,
            initialIndex = selectedImageIndex.coerceIn(0, images.lastIndex),
            onDismiss = { showFullscreen = false },
            onDeletePhoto = onDeletePhoto?.let {
                { target ->
                    showFullscreen = false
                    pendingDeletePhoto = target
                }
            },
        )
    }

    TopLevelDialog(
        show = pendingDeletePhoto != null && onDeletePhoto != null,
        title = "删除照片",
        summary = "确定要删除这张照片吗？删除后无法恢复。",
        onDismissRequest = { pendingDeletePhoto = null },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                text = "取消",
                onClick = { pendingDeletePhoto = null },
                colors = ButtonDefaults.textButtonColors(),
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = "删除",
                onClick = {
                    val target = pendingDeletePhoto
                    pendingDeletePhoto = null
                    if (target != null) {
                        onDeletePhoto?.invoke(target)
                    }
                },
                colors = ButtonDefaults.textButtonColors(
                    color = colors.error,
                    textColor = colors.onError,
                ),
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PhotoCarouselItem(
    image: ContentImage,
    index: Int,
    imageLoader: ImageLoader,
    onClick: () -> Unit,
    onDeleteClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = modifier
            .background(colors.surfaceContainerHigh)
            .clickable(onClick = onClick),
    ) {
        Image(
            painter = rememberAsyncImagePainter(
                model = image.image,
                imageLoader = imageLoader,
            ),
            contentDescription = "地点照片 ${index + 1}",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        if (image.isPrimary) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .squircleBackground(color = colors.primary, cornerRadius = 10.dp)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "主要",
                    style = MiuixTheme.textStyles.footnote2,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onPrimary,
                )
            }
        }

        onDeleteClick?.let { onDelete ->
            IconButton(
                onClick = onDelete,
                backgroundColor = colors.surface.copy(alpha = 0.85f),
                cornerRadius = 16.dp,
                minWidth = 32.dp,
                minHeight = 32.dp,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp),
            ) {
                Icon(
                    imageVector = ChinaIcons.More,
                    contentDescription = "更多选项",
                    tint = colors.onSurface,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Stable
private class ZoomableImageState {
    var scale by mutableFloatStateOf(1f)
    var offset by mutableStateOf(Offset.Zero)

    fun reset() {
        scale = 1f
        offset = Offset.Zero
    }
}

/**
 * 全屏图片查看器（支持双指缩放、双击放大与左右切换，黑色画布不随主题变化）。
 */
@Composable
private fun FullscreenImageViewer(
    images: List<ContentImage>,
    initialIndex: Int,
    onDismiss: () -> Unit,
    onDeletePhoto: ((ContentImage) -> Unit)? = null,
) {
    val imageLoader = LocalImageLoader.current
    val pagerState = rememberPagerState(initialPage = initialIndex) { images.size }
    var showControls by remember { mutableStateOf(true) }
    val controlsAlpha by animateFloatAsState(
        targetValue = if (showControls) 1f else 0f,
        label = "controls alpha",
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
            ) { page ->
                val zoomState = remember(page) { ZoomableImageState() }
                ZoomableImage(
                    imageUrl = images[page].image,
                    imageLoader = imageLoader,
                    contentDescription = "全屏查看图片 ${page + 1}",
                    zoomState = zoomState,
                    onTap = { showControls = !showControls },
                )
            }

            AnimatedVisibility(
                visible = showControls,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(1f),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { alpha = controlsAlpha }
                        .background(Color.Black.copy(alpha = 0.65f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            minWidth = 44.dp,
                            minHeight = 44.dp,
                            cornerRadius = 22.dp,
                        ) {
                            Icon(
                                imageVector = ChinaIcons.Close,
                                contentDescription = "关闭",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        if (images.size > 1) {
                            Text(
                                text = "${pagerState.currentPage + 1} / ${images.size}",
                                style = MiuixTheme.textStyles.body2,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                            )
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }

                        if (onDeletePhoto != null) {
                            IconButton(
                                onClick = {
                                    images.getOrNull(pagerState.currentPage)?.let(onDeletePhoto)
                                },
                                minWidth = 44.dp,
                                minHeight = 44.dp,
                                cornerRadius = 22.dp,
                            ) {
                                Icon(
                                    imageVector = ChinaIcons.Delete,
                                    contentDescription = "删除",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.size(44.dp))
                        }
                    }
                }
            }

            if (images.size > 1 && showControls) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 20.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "双指缩放或双击放大",
                        style = MiuixTheme.textStyles.footnote2,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ZoomableImage(
    imageUrl: String,
    imageLoader: ImageLoader,
    contentDescription: String,
    zoomState: ZoomableImageState,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { tapOffset ->
                        if (zoomState.scale > 1f) {
                            zoomState.reset()
                        } else {
                            zoomState.scale = 2.5f
                            val imageCenter = Offset(size.width / 2f, size.height / 2f)
                            zoomState.offset = (imageCenter - tapOffset) * (zoomState.scale - 1f)
                        }
                    },
                    onTap = { onTap() },
                )
            }
            .pointerInput(Unit) {
                detectTransformGestures { _, pan, zoom, _ ->
                    val newScale = (zoomState.scale * zoom).coerceIn(1f, 5f)
                    if (newScale == 1f) {
                        zoomState.offset = Offset.Zero
                    } else {
                        val maxX = (size.width * (newScale - 1f)) / 2f
                        val maxY = (size.height * (newScale - 1f)) / 2f
                        zoomState.offset = Offset(
                            x = (zoomState.offset.x + pan.x).coerceIn(-maxX, maxX),
                            y = (zoomState.offset.y + pan.y).coerceIn(-maxY, maxY),
                        )
                    }
                    zoomState.scale = newScale
                }
            },
    ) {
        Image(
            painter = rememberAsyncImagePainter(
                model = imageUrl,
                imageLoader = imageLoader,
            ),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = zoomState.scale
                    scaleY = zoomState.scale
                    translationX = zoomState.offset.x
                    translationY = zoomState.offset.y
                },
        )
    }
}
