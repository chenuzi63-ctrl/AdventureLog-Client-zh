package com.adventurelog.china.ui.share

import android.content.Context
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.desarrollodroide.adventurelog.core.model.Collection
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException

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
        isVisited = isVisited,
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
        stops = stops,
        totalLocationCount = locations.size,
        itineraryCount = itinerary.size,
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
        stops = emptyList(),
        totalLocationCount = adventureCount,
        summaryNote = description.takeIf { it.isNotBlank() },
    )
}

@Stable
class LocalShareCardLauncher internal constructor(
    private val context: Context,
    private val scope: CoroutineScope,
    private val onMessage: (String) -> Unit,
) {
    var isExporting by mutableStateOf(false)
        private set

    fun shareLocation(location: Location) = launchExport {
        val card = withContext(Dispatchers.Default) {
            formatLocationShareCard(location.toLocationShareCardData())
        }
        val kind = ShareCardKind.LOCATION
        LocalShareCardExporter.shareCanvasCard(
            context = context,
            subject = card.displayTitle,
            shareText = buildLocationShareText(card),
            chooserTitle = kind.chooserTitle,
            fileName = shareCardFileName(kind, card.displayTitle, System.currentTimeMillis()),
            coverImageUri = card.coverImageUri,
        ) { locationCard(card) }
    }

    fun shareTrip(collection: Collection) = shareTripData { collection.toTripShareCardData() }

    fun shareTrip(collection: UltraSlimCollection) = shareTripData { collection.toTripShareCardData() }

    // 从开始读取日程、预算起就防止重复点击，准备数据与绘图都不占用主线程。
    fun shareTripData(load: suspend () -> TripShareCardData) = launchExport {
        val card = withContext(Dispatchers.Default) { formatTripShareCard(load()) }
        val kind = ShareCardKind.TRIP
        LocalShareCardExporter.shareCanvasCard(
            context = context,
            subject = card.displayTitle,
            shareText = buildTripShareText(card),
            chooserTitle = kind.chooserTitle,
            fileName = shareCardFileName(kind, card.displayTitle, System.currentTimeMillis()),
        ) { tripCard(card) }
    }

    private fun launchExport(block: suspend () -> LocalShareResolution) {
        if (isExporting) {
            onMessage(SHARE_CARD_BUSY_MESSAGE)
            return
        }
        isExporting = true
        scope.launch {
            try {
                block().fallbackMessage?.let(onMessage)
            } catch (ce: CancellationException) {
                throw ce
            } catch (failure: Exception) {
                Log.w(SHARE_LOG_TAG, "准备分享卡失败", failure)
                onMessage(SHARE_CARD_FAILED_MESSAGE)
            } finally {
                isExporting = false
            }
        }
    }
}

@Composable
fun rememberLocalShareCardLauncher(
    onMessage: (String) -> Unit,
): LocalShareCardLauncher {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentOnMessage by rememberUpdatedState(onMessage)
    return remember(context, scope) {
        LocalShareCardLauncher(context, scope) { currentOnMessage(it) }
    }
}
