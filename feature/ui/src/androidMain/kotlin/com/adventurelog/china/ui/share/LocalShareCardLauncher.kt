package com.adventurelog.china.ui.share

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionContext
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import coil3.BitmapImage
import coil3.ImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import com.desarrollodroide.adventurelog.core.model.Collection
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection
import com.desarrollodroide.adventurelog.feature.ui.di.LocalImageLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.TextStyles
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt

private const val SHARE_CARD_RENDER_WIDTH_DP = 360
private const val SHARE_CARD_MIN_WIDTH_PX = 960
private const val SHARE_CARD_COVER_TIMEOUT_MS = 4_000L
private const val SHARE_CARD_COVER_WIDTH_PX = 960
private const val SHARE_CARD_COVER_HEIGHT_PX = 540
private const val SHARE_CARD_BUSY_MESSAGE = "正在生成分享卡片，请稍候…"
private const val SHARE_CARD_FAILED_MESSAGE = "暂时无法生成分享卡片，请稍后重试"

/** 将地点模型映射为本地纯图文分享卡数据。 */
fun Location.toLocationShareCardData(): LocationShareCardData {
    val categoryLabel = category?.displayName
        ?.trim()
        ?.takeIf { it.isNotEmpty() }
        ?.let { if (it.equals("General", ignoreCase = true)) "通用" else it }
    val regionAndCity = listOfNotNull(
        region?.name?.trim()?.takeIf { it.isNotEmpty() },
        city?.name?.trim()?.takeIf { it.isNotEmpty() },
    ).distinct().joinToString(" · ")
    val address = regionAndCity.ifBlank { location?.trim().orEmpty() }.takeIf { it.isNotEmpty() }
    val latestVisitDate = visits
        .mapNotNull { it.startDate?.substringBefore('T')?.trim()?.takeIf(String::isNotEmpty) }
        .maxOrNull()
    val coverUri = images.firstOrNull { it.isPrimary }?.image?.trim()?.takeIf { it.isNotEmpty() }
        ?: images.firstOrNull()?.image?.trim()?.takeIf { it.isNotEmpty() }

    return LocationShareCardData(
        name = name,
        categoryLabel = categoryLabel,
        regionOrAddress = address,
        rating = rating,
        visitedDate = latestVisitDate,
        note = description?.takeIf { it.isNotBlank() },
        coverImageUri = coverUri,
    )
}

/** 将完整行程模型映射为本地纯图文分享卡数据。 */
fun Collection.toTripShareCardData(): TripShareCardData {
    val start = startDate?.substringBefore('T')?.trim()?.takeIf { it.isNotEmpty() }
    val end = endDate?.substringBefore('T')?.trim()?.takeIf { it.isNotEmpty() }
    val stops = locations.map { loc ->
        val subtitle = listOfNotNull(
            loc.region?.name?.trim()?.takeIf { it.isNotEmpty() }
                ?: loc.location?.substringBefore(',')?.trim()?.takeIf { it.isNotEmpty() },
            loc.category?.displayName?.trim()?.takeIf { it.isNotEmpty() }
                ?.let { if (it.equals("General", ignoreCase = true)) "通用" else it },
        ).joinToString(" · ").takeIf { it.isNotEmpty() }
        val visitDate = loc.visits
            .mapNotNull { it.startDate?.substringBefore('T')?.trim()?.takeIf(String::isNotEmpty) }
            .minOrNull()
        TripShareStopData(
            title = loc.name,
            subtitle = subtitle,
            dateLabel = visitDate,
        )
    }

    return TripShareCardData(
        title = name,
        startDate = start,
        endDate = end,
        dayCount = computeInclusiveDayCount(start, end),
        stops = stops,
        totalLocationCount = locations.size,
        summaryNote = description.takeIf { it.isNotBlank() },
    )
}

/** 将精简行程模型映射为本地纯图文分享卡数据。 */
fun UltraSlimCollection.toTripShareCardData(): TripShareCardData {
    val start = startDate?.substringBefore('T')?.trim()?.takeIf { it.isNotEmpty() }
    val end = endDate?.substringBefore('T')?.trim()?.takeIf { it.isNotEmpty() }
    return TripShareCardData(
        title = name,
        startDate = start,
        endDate = end,
        dayCount = computeInclusiveDayCount(start, end),
        stops = emptyList(),
        totalLocationCount = adventureCount,
        summaryNote = description.takeIf { it.isNotBlank() },
    )
}

/**
 * 封装离屏 Compose 分享卡渲染、防重复点击与系统分享调起。
 */
@Stable
class LocalShareCardLauncher internal constructor(
    private val context: Context,
    private val hostView: View,
    private val composition: CompositionContext,
    private val scope: CoroutineScope,
    private val imageLoader: ImageLoader,
    private val renderWidthPx: Int,
    private val colorsProvider: () -> Colors,
    private val textStylesProvider: () -> TextStyles,
    private val onMessageProvider: () -> (String) -> Unit,
) {
    var isExporting by mutableStateOf(false)
        private set

    fun shareLocation(location: Location) {
        if (isExporting) {
            onMessageProvider()(SHARE_CARD_BUSY_MESSAGE)
            return
        }
        val cardData = location.toLocationShareCardData()
        val colors = colorsProvider()
        val textStyles = textStylesProvider()
        launchExport {
            val coverBitmap = loadCoverBitmap(cardData.coverImageUri)
            val resolution = LocalShareCardExporter.shareLocationCard(
                context = context,
                data = cardData,
                captureBitmap = {
                    withContext(Dispatchers.Main.immediate) {
                        val host = resolveHostViewGroup(hostView, context)
                            ?: throw IllegalStateException("找不到离屏渲染宿主视图")
                        LocalShareCardExporter.renderOffscreenBitmap(
                            host = host,
                            composition = composition,
                            widthPx = renderWidthPx,
                        ) {
                            MiuixTheme(colors = colors, textStyles = textStyles) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(colors.background)
                                        .padding(20.dp),
                                ) {
                                    LocationShareCard(
                                        data = cardData,
                                        coverImageBitmap = coverBitmap,
                                    )
                                }
                            }
                        }
                    }
                },
            )
            resolution.fallbackMessage?.let { onMessageProvider()(it) }
        }
    }

    fun shareTrip(collection: Collection) {
        shareTripData(collection.toTripShareCardData())
    }

    fun shareTrip(collection: UltraSlimCollection) {
        shareTripData(collection.toTripShareCardData())
    }

    private fun shareTripData(cardData: TripShareCardData) {
        if (isExporting) {
            onMessageProvider()(SHARE_CARD_BUSY_MESSAGE)
            return
        }
        val colors = colorsProvider()
        val textStyles = textStylesProvider()
        launchExport {
            val resolution = LocalShareCardExporter.shareTripCard(
                context = context,
                data = cardData,
                captureBitmap = {
                    withContext(Dispatchers.Main.immediate) {
                        val host = resolveHostViewGroup(hostView, context)
                            ?: throw IllegalStateException("找不到离屏渲染宿主视图")
                        LocalShareCardExporter.renderOffscreenBitmap(
                            host = host,
                            composition = composition,
                            widthPx = renderWidthPx,
                        ) {
                            MiuixTheme(colors = colors, textStyles = textStyles) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(colors.background)
                                        .padding(20.dp),
                                ) {
                                    TripShareCard(data = cardData)
                                }
                            }
                        }
                    }
                },
            )
            resolution.fallbackMessage?.let { onMessageProvider()(it) }
        }
    }

    private fun launchExport(block: suspend () -> Unit) {
        isExporting = true
        scope.launch {
            try {
                block()
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Throwable) {
                onMessageProvider()(SHARE_CARD_FAILED_MESSAGE)
            } finally {
                isExporting = false
            }
        }
    }

    private suspend fun loadCoverBitmap(uri: String?): ImageBitmap? {
        val cleaned = uri?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        return withTimeoutOrNull(SHARE_CARD_COVER_TIMEOUT_MS) {
            withContext(Dispatchers.IO) {
                try {
                    val request = ImageRequest.Builder(context)
                        .data(cleaned)
                        .size(SHARE_CARD_COVER_WIDTH_PX, SHARE_CARD_COVER_HEIGHT_PX)
                        .allowHardware(false)
                        .build()
                    val result = imageLoader.execute(request) as? SuccessResult
                    (result?.image as? BitmapImage)?.bitmap?.asImageBitmap()
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Throwable) {
                    null
                }
            }
        }
    }
}

/** 记住当前界面作用域的本地纯图文分享卡启动器。 */
@Composable
fun rememberLocalShareCardLauncher(
    onMessage: (String) -> Unit,
): LocalShareCardLauncher {
    val context = LocalContext.current
    val hostView = LocalView.current
    val density = LocalDensity.current
    val composition = rememberCompositionContext()
    val scope = rememberCoroutineScope()
    val imageLoader = LocalImageLoader.current
    val currentColors by rememberUpdatedState(MiuixTheme.colorScheme)
    val currentTextStyles by rememberUpdatedState(MiuixTheme.textStyles)
    val currentOnMessage by rememberUpdatedState(onMessage)
    val renderWidthPx = remember(density) {
        with(density) { SHARE_CARD_RENDER_WIDTH_DP.dp.toPx() }
            .roundToInt()
            .coerceAtLeast(SHARE_CARD_MIN_WIDTH_PX)
    }

    return remember(context, hostView, composition, scope, imageLoader, renderWidthPx) {
        LocalShareCardLauncher(
            context = context,
            hostView = hostView,
            composition = composition,
            scope = scope,
            imageLoader = imageLoader,
            renderWidthPx = renderWidthPx,
            colorsProvider = { currentColors },
            textStylesProvider = { currentTextStyles },
            onMessageProvider = { currentOnMessage },
        )
    }
}

private fun resolveHostViewGroup(view: View, context: Context): ViewGroup? {
    (view.rootView as? ViewGroup)?.let { return it }
    return context.findActivity()?.window?.decorView as? ViewGroup
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private fun computeInclusiveDayCount(startDate: String?, endDate: String?): Int? {
    if (startDate.isNullOrBlank() || endDate.isNullOrBlank()) return null
    return runCatching {
        val start = LocalDate.parse(startDate)
        val end = LocalDate.parse(endDate)
        val days = ChronoUnit.DAYS.between(start, end) + 1L
        days.takeIf { it > 0L }?.toInt()
    }.getOrNull()
}
