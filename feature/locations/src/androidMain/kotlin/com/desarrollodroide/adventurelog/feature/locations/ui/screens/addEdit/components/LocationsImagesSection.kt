package com.desarrollodroide.adventurelog.feature.locations.ui.screens.addEdit.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil3.compose.rememberAsyncImagePainter
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsSectionCard
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsSegmentedChoice
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsTextField
import com.desarrollodroide.adventurelog.feature.ui.components.CameraCapture
import com.desarrollodroide.adventurelog.feature.ui.components.ImagePicker
import com.desarrollodroide.adventurelog.feature.ui.data.ImageFormData
import com.desarrollodroide.adventurelog.feature.ui.data.ImageType
import com.desarrollodroide.adventurelog.feature.ui.di.LocalImageLoader
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

private const val MAX_LOCATION_IMAGES = 10

/**
 * 纯 Miuix 0.9.4 地点图片管理分组（相册选择 / 拍照 / URL 添加 / 设为封面 / 删除）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun LocationsImagesSection(
    images: List<ImageFormData>,
    onImagesChange: (List<ImageFormData>) -> Unit,
    initiallyExpanded: Boolean = false,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var urlInput by remember { mutableStateOf("") }
    var showImagePicker by remember { mutableStateOf(false) }
    var showCameraCapture by remember { mutableStateOf(false) }
    val colors = MiuixTheme.colorScheme

    val addImage: (ImageFormData) -> Unit = { incoming ->
        if (images.size < MAX_LOCATION_IMAGES) {
            onImagesChange(images + incoming.copy(isPrimary = images.isEmpty()))
        }
    }

    val addUrlImage = {
        val cleaned = urlInput.trim()
        if (cleaned.isNotEmpty() && images.size < MAX_LOCATION_IMAGES) {
            addImage(ImageFormData(uri = cleaned, type = ImageType.URL, isPrimary = images.isEmpty()))
            urlInput = ""
        }
    }

    LocationsSectionCard(
        title = "图片 (${images.size})",
        icon = ChinaIcons.Image,
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            LocationsSegmentedChoice(
                options = listOf(0 to "上传", 1 to "URL 链接"),
                selected = selectedTab,
                onSelect = { selectedTab = it },
            )

            if (images.size >= MAX_LOCATION_IMAGES) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 14.dp,
                    colors = CardDefaults.defaultColors(
                        color = colors.errorContainer.copy(alpha = 0.45f),
                        contentColor = colors.onErrorContainer,
                    ),
                    insideMargin = PaddingValues(14.dp),
                ) {
                    Text(
                        text = "最多可添加 $MAX_LOCATION_IMAGES 张图片",
                        style = MiuixTheme.textStyles.body2,
                        color = colors.error,
                    )
                }
            } else if (selectedTab == 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { showImagePicker = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = ChinaIcons.Photos,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(text = "从相册选择", style = MiuixTheme.textStyles.button)
                    }
                    Button(
                        onClick = { showCameraCapture = true },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = ChinaIcons.Image,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(text = "拍摄照片", style = MiuixTheme.textStyles.button)
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LocationsTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = "输入图片 URL（https://...）",
                        leadingIcon = ChinaIcons.Link,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { addUrlImage() }),
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        text = "添加",
                        onClick = addUrlImage,
                        enabled = urlInput.isNotBlank(),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    )
                }
            }

            if (images.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    maxItemsInEachRow = 3,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    images.forEachIndexed { index, image ->
                        LocationImageThumbnail(
                            image = image,
                            onSetPrimary = {
                                onImagesChange(
                                    images.mapIndexed { i, item -> item.copy(isPrimary = i == index) },
                                )
                            },
                            onRemove = {
                                val next = images.filterIndexed { i, _ -> i != index }
                                val normalized = if (next.isNotEmpty() && next.none { it.isPrimary }) {
                                    next.mapIndexed { i, item -> item.copy(isPrimary = i == 0) }
                                } else {
                                    next
                                }
                                onImagesChange(normalized)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                Text(
                    text = "暂未添加图片，点击上方按钮添加照片并设置封面。",
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                )
            }
        }
    }

    if (showImagePicker) {
        ImagePicker(
            onImageSelected = { picked ->
                showImagePicker = false
                addImage(picked)
            },
            onDismiss = { showImagePicker = false },
        )
    }

    if (showCameraCapture) {
        CameraCapture(
            onImageCaptured = { captured ->
                showCameraCapture = false
                addImage(captured)
            },
            onDismiss = { showCameraCapture = false },
        )
    }
}

@Composable
private fun LocationImageThumbnail(
    image: ImageFormData,
    onSetPrimary: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val imageLoader = LocalImageLoader.current
    val colors = MiuixTheme.colorScheme
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .squircleClip(14.dp)
            .background(colors.surfaceContainerHigh)
            .clickable(onClick = onSetPrimary),
    ) {
        Image(
            painter = rememberAsyncImagePainter(model = image.uri, imageLoader = imageLoader),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (image.isPrimary) colors.primary else Color.Black.copy(alpha = 0.55f))
                .padding(horizontal = 7.dp, vertical = 3.dp),
        ) {
            Text(
                text = if (image.isPrimary) "封面" else "设为封面",
                style = MiuixTheme.textStyles.footnote2,
                fontWeight = FontWeight.Medium,
                color = if (image.isPrimary) colors.onPrimary else Color.White,
            )
        }
        IconButton(
            onClick = onRemove,
            backgroundColor = Color.Black.copy(alpha = 0.55f),
            cornerRadius = 14.dp,
            minWidth = 28.dp,
            minHeight = 28.dp,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .clip(CircleShape),
        ) {
            Icon(
                imageVector = ChinaIcons.Close,
                contentDescription = "移除图片",
                tint = Color.White,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}
