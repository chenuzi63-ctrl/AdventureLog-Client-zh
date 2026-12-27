package com.desarrollodroide.adventurelog.feature.detail.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.rememberAsyncImagePainter
import com.desarrollodroide.adventurelog.core.model.ContentImage
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection
import com.desarrollodroide.adventurelog.feature.ui.di.LocalImageLoader
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.FloatingActionButton
import top.yukonga.miuix.kmp.basic.FloatingToolbar
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

/** "26年7月6日" 格式的紧凑到访印章；无有效日期时返回 null。 */
fun visitStamp(date: String?): String? {
    val parts = date?.substringBefore('T')?.split("-")?.takeIf { it.size == 3 } ?: return null
    val year = parts[0].toIntOrNull() ?: return null
    val month = parts[1].toIntOrNull()?.takeIf { it in 1..12 } ?: return null
    val day = parts[2].toIntOrNull() ?: return null
    return "${(year % 100).toString().padStart(2, '0')}年${month}月${day}日"
}

/** 优先拼接省/州与国家，否则回退至地点原始地址字段。 */
fun placeWhere(location: Location): String? {
    val structured = listOfNotNull(
        location.region?.name?.takeIf { it.isNotBlank() },
        location.country?.name?.takeIf { it.isNotBlank() },
    )
    return structured.takeIf { it.isNotEmpty() }?.joinToString(", ")
        ?: location.location?.takeIf { it.isNotBlank() }
}

/** 标题下方摘要条的单项事实；若携带 [collection]，点击可跳转对应行程。 */
data class PlaceFact(val label: String, val value: String, val collection: UltraSlimCollection? = null)

/**
 * 地点摘要条数据：上次到访、到访次数、所属行程。
 */
fun placeFacts(location: Location, collections: List<UltraSlimCollection>): List<PlaceFact> = buildList {
    val last = location.visits.mapNotNull { it.startDate?.substringBefore('T') }.maxOrNull()
    visitStamp(last)?.let { add(PlaceFact("上次到访", it)) }
    if (location.visits.isNotEmpty()) add(PlaceFact("到访", location.visits.size.toString()))
    when (collections.size) {
        0 -> Unit
        1 -> add(PlaceFact("行程", collections.first().name, collections.first()))
        else -> add(PlaceFact("行程", collections.size.toString()))
    }
}

/** 封面图在大屏上的最大高度上限。 */
private val HeroMaxHeight = 320.dp

/**
 * 地点顶部封面大图轮播（纯 Miuix 0.9.4 超椭圆裁切 + 悬浮返回/分享按钮 + 页码胶囊 + 视差滚动）。
 */
@Composable
fun PlacePhotoHero(
    images: List<ContentImage>,
    onBackClick: () -> Unit,
    onShareClick: () -> Unit,
    showBack: Boolean,
    modifier: Modifier = Modifier,
    isSharing: Boolean = false,
    scrollOffset: () -> Int = { 0 },
) {
    val photos = images.filter { it.image.isNotBlank() }
    val pager = rememberPagerState { photos.size }
    val imageLoader = LocalImageLoader.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .layout { measurable, constraints ->
                val width = constraints.maxWidth
                val height = minOf((width * 264f / 388f).roundToInt(), HeroMaxHeight.roundToPx())
                val placeable = measurable.measure(Constraints.fixed(width, height))
                layout(width, height) { placeable.place(0, 0) }
            }
            .squircleClip(28.dp),
    ) {
        HorizontalPager(state = pager, modifier = Modifier.fillMaxSize()) { page ->
            Image(
                painter = rememberAsyncImagePainter(model = photos[page].image, imageLoader = imageLoader),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val offset = scrollOffset().toFloat()
                        translationY = offset * 0.45f
                        val grow = 1f + (offset / 4000f).coerceAtMost(0.12f)
                        scaleX = grow
                        scaleY = grow
                    },
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            if (showBack) HeroButton(ChinaIcons.Back, "返回", onBackClick) else Spacer(Modifier)
            HeroButton(ChinaIcons.Share, "分享", onShareClick, loading = isSharing)
        }
        if (photos.size > 1) {
            Text(
                text = "${pager.currentPage + 1} / ${photos.size}",
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(14.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
private fun HeroButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    loading: Boolean = false,
) {
    val colors = MiuixTheme.colorScheme
    IconButton(
        onClick = onClick,
        enabled = !loading,
        backgroundColor = colors.surface.copy(alpha = 0.88f),
        cornerRadius = 24.dp,
        minWidth = 46.dp,
        minHeight = 46.dp,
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

/** 地点头部信息：分类与状态胶囊、地点名称、所在地、星级评分（纯 Miuix 0.9.4）。 */
@Composable
fun PlaceHeadline(location: Location, modifier: Modifier = Modifier) {
    val colors = MiuixTheme.colorScheme
    Column(modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            location.category?.displayName?.takeIf { it.isNotBlank() }?.let { rawName ->
                StatusChip(
                    text = localizedDetailCategoryName(rawName),
                    container = colors.tertiaryContainer,
                    ink = colors.onTertiaryContainer,
                    cornerRadius = 10.dp,
                    emoji = location.category?.icon?.takeIf { it.isNotBlank() },
                )
            }
            if (location.isVisited) {
                StatusChip(
                    text = "已去过",
                    container = colors.primaryContainer,
                    ink = colors.onPrimaryContainer,
                    cornerRadius = 16.dp,
                    icon = ChinaIcons.Check,
                )
            } else {
                StatusChip(
                    text = "计划去",
                    container = colors.secondaryContainer,
                    ink = colors.onSecondaryContainer,
                    cornerRadius = 16.dp,
                    icon = ChinaIcons.Timer,
                )
            }
        }
        Text(
            text = location.name,
            fontSize = 32.sp,
            lineHeight = 38.sp,
            fontWeight = FontWeight.Bold,
            color = colors.onSurface,
            modifier = Modifier.padding(top = 14.dp),
        )
        placeWhere(location)?.let { where ->
            Row(
                modifier = Modifier.padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = ChinaIcons.Location,
                    contentDescription = null,
                    tint = colors.onSurfaceVariantSummary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = where,
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onSurfaceVariantSummary,
                )
            }
        }
        val stars = location.rating?.roundToInt()?.coerceIn(0, 5) ?: 0
        if (stars > 0) {
            val springSpec = remember { spring<Float>(dampingRatio = 0.55f, stiffness = 500f) }
            Row(
                modifier = Modifier
                    .padding(top = 10.dp)
                    .clearAndSetSemantics { contentDescription = "评分 $stars / 5" },
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                repeat(5) { i ->
                    val pop = remember(location.id) { Animatable(0f) }
                    LaunchedEffect(location.id) {
                        delay(60L * i)
                        pop.animateTo(1f, springSpec)
                    }
                    Text(
                        text = if (i < stars) "★" else "☆",
                        color = colors.primary,
                        fontSize = 24.sp,
                        modifier = Modifier.graphicsLayer {
                            scaleX = pop.value
                            scaleY = pop.value
                            rotationZ = (1f - pop.value) * -45f
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusChip(
    text: String,
    container: Color,
    ink: Color,
    cornerRadius: Dp,
    icon: ImageVector? = null,
    emoji: String? = null,
) {
    Row(
        modifier = Modifier
            .height(32.dp)
            .squircleBackground(color = container, cornerRadius = cornerRadius)
            .padding(start = if (icon != null) 10.dp else 12.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        icon?.let {
            Icon(
                imageVector = it,
                contentDescription = null,
                tint = ink,
                modifier = Modifier.size(15.dp),
            )
        }
        emoji?.let { Text(text = it, modifier = Modifier.clearAndSetSemantics { }) }
        Text(
            text = text,
            color = ink,
            style = MiuixTheme.textStyles.footnote1,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/** 票根样式摘要条（上次到访 / 到访次数 / 所属行程），纯 Miuix 0.9.4 实现。 */
@Composable
fun PlaceFactsStrip(
    facts: List<PlaceFact>,
    onCollectionClick: (UltraSlimCollection) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (facts.isEmpty()) return
    val colors = MiuixTheme.colorScheme
    val dash = colors.dividerLine
    val page = colors.surface
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceContainer,
        contentColor = colors.onSurfaceContainer,
        border = BorderStroke(1.dp, colors.dividerLine.copy(alpha = 0.55f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .height(IntrinsicSize.Min)
                .padding(vertical = 14.dp),
        ) {
            facts.forEachIndexed { index, fact ->
                val open = fact.collection
                Column(
                    modifier = Modifier
                        .then(if (open != null) Modifier.weight(1f) else Modifier)
                        .fillMaxHeight()
                        .then(
                            if (index > 0) {
                                Modifier.drawBehind {
                                    drawLine(
                                        dash,
                                        Offset(0f, 0f),
                                        Offset(0f, size.height),
                                        strokeWidth = 1.5.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(
                                            floatArrayOf(5.dp.toPx(), 4.dp.toPx()),
                                        ),
                                    )
                                    val r = 8.dp.toPx()
                                    drawCircle(page, r, Offset(0f, -14.dp.toPx() - 1.dp.toPx()))
                                    drawCircle(page, r, Offset(0f, size.height + 14.dp.toPx() + 1.dp.toPx()))
                                }
                            } else {
                                Modifier
                            },
                        )
                        .then(
                            if (open != null) {
                                Modifier
                                    .clickable { onCollectionClick(open) }
                                    .semantics {
                                        contentDescription = "行程：${open.name}"
                                        role = Role.Button
                                    }
                            } else {
                                Modifier
                            },
                        )
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = fact.label,
                        style = MiuixTheme.textStyles.footnote2,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurfaceVariantSummary,
                    )
                    Text(
                        text = fact.value,
                        fontSize = 20.sp,
                        lineHeight = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (open != null) colors.primary else colors.onSurfaceContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (facts.none { it.collection != null }) Spacer(Modifier.weight(1f))
        }
    }
}

/**
 * 地点底部悬浮操作栏（纯 Miuix 0.9.4 [FloatingToolbar] + [FloatingActionButton]）：
 * 按需展示“在地图中打开”、"网站"、“添加到访记录”以及主操作“编辑地点”。
 */
@Composable
fun PlaceActionsToolbar(
    onOpenMaps: (() -> Unit)?,
    onOpenWebsite: (() -> Unit)?,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onAddVisit: (() -> Unit)? = null,
) {
    if (onOpenMaps == null && onOpenWebsite == null && onEdit == null && onAddVisit == null) return
    val colors = MiuixTheme.colorScheme
    val hasToolbarActions = onOpenMaps != null || onOpenWebsite != null || onAddVisit != null

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (hasToolbarActions) {
            FloatingToolbar(
                color = colors.surfaceContainerHigh,
                cornerRadius = 28.dp,
                outSidePadding = PaddingValues(0.dp),
                shadowElevation = 6.dp,
                showDivider = true,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    onOpenMaps?.let { openMaps ->
                        IconButton(
                            onClick = openMaps,
                            minWidth = 44.dp,
                            minHeight = 44.dp,
                            cornerRadius = 22.dp,
                        ) {
                            Icon(
                                imageVector = ChinaIcons.Map,
                                contentDescription = "在地图中打开",
                                tint = colors.onSurface,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    onOpenWebsite?.let { openWebsite ->
                        IconButton(
                            onClick = openWebsite,
                            minWidth = 44.dp,
                            minHeight = 44.dp,
                            cornerRadius = 22.dp,
                        ) {
                            Icon(
                                imageVector = ChinaIcons.Link,
                                contentDescription = "网站",
                                tint = colors.onSurface,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    onAddVisit?.let { addVisit ->
                        Button(
                            onClick = addVisit,
                            cornerRadius = 20.dp,
                            minHeight = 40.dp,
                            insideMargin = PaddingValues(start = 12.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                color = colors.primaryContainer,
                                contentColor = colors.onPrimaryContainer,
                            ),
                            modifier = Modifier.semantics { contentDescription = "添加到访记录" },
                        ) {
                            Icon(
                                imageVector = ChinaIcons.Add,
                                contentDescription = null,
                                tint = colors.onPrimaryContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "到访记录",
                                style = MiuixTheme.textStyles.button,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onPrimaryContainer,
                                modifier = Modifier.padding(start = 5.dp),
                            )
                        }
                    }
                }
            }
        }

        if (onEdit != null) {
            FloatingActionButton(
                onClick = onEdit,
                containerColor = colors.primary,
                minWidth = 54.dp,
                minHeight = 54.dp,
            ) {
                Icon(
                    imageVector = ChinaIcons.Edit,
                    contentDescription = "编辑地点",
                    tint = colors.onPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
