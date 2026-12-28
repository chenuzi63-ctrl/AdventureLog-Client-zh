package com.desarrollodroide.adventurelog.feature.collections.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adventurelog.china.ui.share.rememberLocalShareCardLauncher
import com.desarrollodroide.adventurelog.core.data.LocalLocationRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalBudgetRecord
import com.desarrollodroide.adventurelog.core.data.local.LocalChecklistItemRecord
import com.desarrollodroide.adventurelog.core.data.local.LocalChecklistRecord
import com.desarrollodroide.adventurelog.core.data.local.LocalCollectionRecord
import com.desarrollodroide.adventurelog.core.data.local.LocalCollectionRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalExpenseRecord
import com.desarrollodroide.adventurelog.core.data.local.LocalFinanceRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalItineraryItemRecord
import com.desarrollodroide.adventurelog.core.data.local.LocalItineraryRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalLodgingRecord
import com.desarrollodroide.adventurelog.core.data.local.LocalNoteRecord
import com.desarrollodroide.adventurelog.core.data.local.LocalPlanningRepository
import com.desarrollodroide.adventurelog.core.data.local.LocalTransportRecord
import com.desarrollodroide.adventurelog.core.data.local.LocalTravelRepository
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsDateTimePickerField
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsFilterPill
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsIconBadge
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsLoadingBox
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelBottomSheet
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.UUID

private fun newId() = UUID.randomUUID().toString()
private fun now() = System.currentTimeMillis()
private typealias Submit = (suspend () -> Unit) -> Unit

@Composable
fun LocalTripsTab(modifier: Modifier = Modifier) {
    val trips = koinInject<LocalCollectionRepository>()
    val itinerary = koinInject<LocalItineraryRepository>()
    val finance = koinInject<LocalFinanceRepository>()
    val context = LocalContext.current
    fun notifyUser(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    val launcher = rememberLocalShareCardLauncher(::notifyUser)
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val submit: Submit = { operation ->
        if (!busy) {
            busy = true
            scope.launch {
                try {
                    operation()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    notifyUser("操作失败，请重试")
                } finally {
                    busy = false
                }
            }
        }
    }
    var listRetry by remember { mutableIntStateOf(0) }
    val recordsState by key(listRetry) {
        remember(trips, listRetry) { safeTripLoadFlow { trips.observeCollections() } }
            .collectAsState(initial = LocalTripLoadState.Loading)
    }
    val records = (recordsState as? LocalTripLoadState.Ready)?.value
    var archived by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var editorOpen by rememberSaveable { mutableStateOf(false) }
    var editingTripId by rememberSaveable { mutableStateOf<String?>(null) }
    var editorSession by rememberSaveable { mutableIntStateOf(0) }

    val allTrips = records.orEmpty()
    val current = records?.find { it.id == selected }
    val editingTarget = editingTripId?.let { id -> records?.find { it.id == id } }

    LaunchedEffect(records, selected) {
        if (records != null && selected != null && current == null) {
            selected = null
        }
    }
    LaunchedEffect(records, editingTripId, editorOpen) {
        if (editorOpen && records != null && editingTripId != null && editingTarget == null) {
            editorOpen = false
            editingTripId = null
        }
    }

    fun openCreateEditor() {
        editingTripId = null
        editorSession += 1
        editorOpen = true
    }

    fun openEditEditor(trip: LocalCollectionRecord) {
        editingTripId = trip.id
        editorSession += 1
        editorOpen = true
    }

    fun closeEditor() {
        editorOpen = false
        editingTripId = null
    }

    fun share(trip: LocalCollectionRecord) {
        if (busy) return
        launcher.shareTripData {
            trip.shareModel(
                stops = trips.listLocations(trip.id).map { it.name },
                items = itinerary.listItems(trip.id),
                totalBudgetMinor = finance.getCollectionSpendSummary(trip.id).totalBudgetMinor,
            )
        }
    }

    BackHandler(enabled = !editorOpen && selected != null) {
        selected = null
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.surface),
    ) {
        when (recordsState) {
            LocalTripLoadState.Loading -> {
                CollectionsLoadingBox(
                    message = "正在读取行程…",
                    modifier = Modifier.fillMaxSize(),
                )
            }

            LocalTripLoadState.Failed -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    SectionErrorPanel(
                        message = "暂时无法读取本地行程，请稍后重试。",
                        onRetry = { listRetry += 1 },
                    )
                }
            }

            is LocalTripLoadState.Ready -> when {
                current != null -> key(current.id) {
                    TripDetails(
                        trip = current,
                        trips = trips,
                        submit = submit,
                        back = { selected = null },
                        edit = { openEditEditor(current) },
                        share = { share(current) },
                    )
                }

                else -> {
                    LocalTripsListView(
                        allTrips = allTrips,
                        archived = archived,
                        onSelectArchived = { archived = it },
                        onCreateTrip = ::openCreateEditor,
                        onOpenDetail = { selected = it.id },
                        onShareTrip = ::share,
                    )
                }
            }
        }
    }

    TripEditorSheet(
        show = editorOpen,
        sessionKey = editorSession,
        trip = editingTarget,
        saving = busy,
        onDismiss = ::closeEditor,
        onSave = { record ->
            submit {
                if (editingTarget == null) {
                    trips.createCollection(record)
                } else {
                    check(trips.updateCollection(record))
                }
                archived = nextArchivedFilterAfterSave(record)
                closeEditor()
            }
        },
    )
}

@Composable
private fun LocalTripsListView(
    allTrips: List<LocalCollectionRecord>,
    archived: Boolean,
    onSelectArchived: (Boolean) -> Unit,
    onCreateTrip: () -> Unit,
    onOpenDetail: (LocalCollectionRecord) -> Unit,
    onShareTrip: (LocalCollectionRecord) -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val counts = remember(allTrips) { allTrips.tripCounts() }
    val visible = remember(allTrips, archived) { allTrips.visibleTrips(archived) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "行程",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                    )
                    Text(
                        text = counts.subtitleLabel(),
                        fontSize = 13.sp,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
                TextButton(
                    text = "新建行程",
                    onClick = onCreateTrip,
                    minHeight = 40.dp,
                    insideMargin = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }

        item(key = "filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CollectionsFilterPill(
                    label = "进行中 (${counts.active})",
                    selected = !archived,
                    onClick = { onSelectArchived(false) },
                )
                CollectionsFilterPill(
                    label = "已归档 (${counts.archived})",
                    selected = archived,
                    onClick = { onSelectArchived(true) },
                )
            }
        }

        if (visible.isEmpty()) {
            item(key = "empty") {
                TripEmptyStateCard(
                    archived = archived,
                    onCreateTrip = onCreateTrip,
                )
            }
        }

        items(visible, key = { it.id }) { trip ->
            Panel {
                TripTitle(trip)
                Actions {
                    Action("查看详情", true) { onOpenDetail(trip) }
                    Action("分享卡片") { onShareTrip(trip) }
                }
            }
        }
    }
}

@Composable
private fun TripEmptyStateCard(
    archived: Boolean,
    onCreateTrip: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        cornerRadius = 18.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CollectionsIconBadge(
                icon = if (archived) ChinaIcons.FolderFill else ChinaIcons.Folder,
                size = 56.dp,
                iconSize = 28.dp,
                cornerRadius = 16.dp,
            )
            Text(
                text = if (archived) "暂无已归档行程" else "还没有进行中的行程",
                style = MiuixTheme.textStyles.title4,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (archived) {
                    "已完成的行程归档后会收纳在这里，随时可以回看或取消归档。"
                } else {
                    "把目的地、日程安排、住宿交通和预算整理在一起，离线也能安心规划下一站。"
                },
                style = MiuixTheme.textStyles.body2,
                color = colors.onSurfaceVariantSummary,
                textAlign = TextAlign.Center,
            )
            if (!archived) {
                Spacer(Modifier.height(4.dp))
                TextButton(
                    text = "新建第一个行程",
                    onClick = onCreateTrip,
                    minHeight = 44.dp,
                    insideMargin = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

@Composable
private fun TripTitle(trip: LocalCollectionRecord) {
    val colors = MiuixTheme.colorScheme
    Heading(trip.name)
    val dates = formatDateRangeLabel(trip.startDate, trip.endDate)
    if (dates != null) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = ChinaIcons.Calendar,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = dates,
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
            )
        }
    }
    trip.description?.takeIf { it.isNotBlank() }?.let {
        Text(
            text = it,
            style = MiuixTheme.textStyles.body2,
            color = colors.onSurfaceVariantSummary,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * 独立顶层底部弹窗承载新建/编辑行程表单（`TopLevelBottomSheet` 独立 Dialog 窗口），
 * 彻底隔离主壳底部五项导航栏，避免系统输入法弹起时将底栏顶在半空中。
 */
@Composable
private fun TripEditorSheet(
    show: Boolean,
    sessionKey: Int,
    trip: LocalCollectionRecord?,
    saving: Boolean,
    onDismiss: () -> Unit,
    onSave: (LocalCollectionRecord) -> Unit,
) {
    var name by rememberSaveable(sessionKey) { mutableStateOf(trip?.name.orEmpty()) }
    var note by rememberSaveable(sessionKey) { mutableStateOf(trip?.description.orEmpty()) }
    var start by rememberSaveable(sessionKey) { mutableStateOf(trip?.startDate?.dateLabel().orEmpty()) }
    var end by rememberSaveable(sessionKey) { mutableStateOf(trip?.endDate?.dateLabel().orEmpty()) }

    LaunchedEffect(show, sessionKey, trip?.id) {
        if (show) {
            name = trip?.name.orEmpty()
            note = trip?.description.orEmpty()
            start = trip?.startDate?.dateLabel().orEmpty()
            end = trip?.endDate?.dateLabel().orEmpty()
        }
    }

    val dateError = validateTripDateRange(start, end)
    val canSave = name.isNotBlank() && dateError == null && !saving

    TopLevelBottomSheet(
        show = show,
        title = if (trip == null) "新建行程" else "编辑行程",
        onDismissRequest = onDismiss,
        startAction = {
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = ChinaIcons.Close,
                    contentDescription = "关闭",
                    tint = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        },
        insideMargin = DpSize(16.dp, 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(top = 4.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Field("行程名称", name) { name = it }
            TextField(
                value = note,
                onValueChange = { note = it },
                label = "简介（选填）",
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
            )
            CollectionsDateTimePickerField(
                label = "出发日期（选填）",
                value = start,
                onValueChange = { start = it },
                latest = end.takeIf { it.isNotBlank() },
            )
            CollectionsDateTimePickerField(
                label = "结束日期（选填）",
                value = end,
                onValueChange = { end = it },
                earliest = start.takeIf { it.isNotBlank() },
            )
            if (dateError != null) {
                Text(
                    text = dateError,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.error,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    text = "取消",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    minHeight = 46.dp,
                )
                TextButton(
                    text = if (saving) "保存中…" else "保存",
                    enabled = canSave,
                    onClick = {
                        val first = start.takeIf { it.isNotBlank() }?.tripDate()
                        val last = end.takeIf { it.isNotBlank() }?.tripDate()
                        val timestamp = now()
                        val base = trip ?: LocalCollectionRecord(
                            id = newId(),
                            name = name.trim(),
                            isArchived = false,
                            createdAt = timestamp,
                            updatedAt = timestamp,
                        )
                        onSave(
                            base.copy(
                                name = name.trim(),
                                description = note.trim(),
                                startDate = first,
                                endDate = last,
                                updatedAt = timestamp,
                            ),
                        )
                    },
                    modifier = Modifier.weight(1.4f),
                    minHeight = 46.dp,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

private enum class Section(val label: String) {
    Places("地点"), Days("日程"), Travel("住宿与交通"), Money("预算与支出"), Plans("清单与笔记")
}

@Composable
private fun TripDetails(
    trip: LocalCollectionRecord,
    trips: LocalCollectionRepository,
    submit: Submit,
    back: () -> Unit,
    edit: () -> Unit,
    share: () -> Unit,
) {
    var section by rememberSaveable { mutableStateOf(Section.Places) }
    var confirming by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Actions {
            Action("返回", click = back)
            Action("编辑", click = edit)
            Action("分享卡片", click = share)
        }
        TripTitle(trip)
        Actions {
            Action(if (trip.isArchived) "取消归档" else "归档") {
                submit {
                    trips.setArchived(trip.id, !trip.isArchived, now())
                    back()
                }
            }
            Action("删除行程") { confirming = true }
        }
        if (confirming) {
            Text("行程及其日程、账目、清单等记录将永久删除，保留本地地点。", color = MiuixTheme.colorScheme.error)
            Actions {
                Action("取消") { confirming = false }
                Action("确认删除") { submit { trips.deleteCollection(trip.id); back() } }
            }
        }
        Actions {
            Section.entries.forEach { tab ->
                CollectionsFilterPill(
                    label = tab.label,
                    selected = tab == section,
                    onClick = { section = tab },
                )
            }
        }
        when (section) {
            Section.Places -> Places(trip.id, trips, submit)
            Section.Days -> Days(trip, submit)
            Section.Travel -> Travel(trip.id, submit)
            Section.Money -> Money(trip.id, submit)
            Section.Plans -> Plans(trip.id, submit)
        }
    }
}

@Composable
private fun Places(id: String, trips: LocalCollectionRepository, submit: Submit) {
    val locations = koinInject<LocalLocationRepository>()
    var linkedRetry by remember(id) { mutableIntStateOf(0) }
    val linkedState by key(id, linkedRetry) {
        remember(trips, id, linkedRetry) { safeTripLoadFlow { trips.observeLocationsForCollection(id) } }
            .collectAsState(initial = LocalTripLoadState.Loading)
    }
    val linked = (linkedState as? LocalTripLoadState.Ready)?.value
    var query by rememberSaveable { mutableStateOf("") }
    var limit by remember(query) { mutableIntStateOf(20) }
    var candidateRetry by remember(id) { mutableIntStateOf(0) }
    val candidatesState by produceState<LocalTripLoadState<List<Pair<String, String>>>>(
        initialValue = LocalTripLoadState.Loading,
        query,
        linked,
        limit,
        candidateRetry,
    ) {
        value = LocalTripLoadState.Loading
        value = try {
            val items = withContext(Dispatchers.IO) {
                val ids = linked.orEmpty().map { it.id }.toSet()
                // Include enough rows to skip every linked place and detect another page.
                locations.search(query, limit = limit.toLong() + ids.size + 1)
                    .filterNot { it.id in ids }
                    .map { it.id to it.name }
            }
            LocalTripLoadState.Ready(items)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            LocalTripLoadState.Failed
        }
    }
    when (val state = linkedState) {
        LocalTripLoadState.Loading -> {
            Panel { Text("正在读取行程地点…", color = MiuixTheme.colorScheme.onSurfaceVariantSummary) }
            return
        }

        LocalTripLoadState.Failed -> {
            SectionErrorPanel("暂时无法读取行程地点，请稍后重试。") { linkedRetry += 1 }
            return
        }

        is LocalTripLoadState.Ready -> {
            val places = state.value
            fun move(index: Int, to: Int) {
                val order = places.map { it.id }.toMutableList()
                order.add(to, order.removeAt(index))
                submit { trips.reorderLocations(id, order) }
            }
            Panel {
                Heading("行程地点 · ${places.size}")
                places.forEachIndexed { i, place ->
                    Text("${i + 1}. ${place.name}")
                    Actions {
                        if (i > 0) Action("上移") { move(i, i - 1) }
                        if (i < places.lastIndex) Action("下移") { move(i, i + 1) }
                        Action("移除") { submit { trips.removeLocation(id, place.id) } }
                    }
                }
            }
        }
    }
    Panel {
        Field("搜索本地地点", query) { query = it }
        when (val state = candidatesState) {
            LocalTripLoadState.Loading -> Text("正在搜索本地地点…", color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
            LocalTripLoadState.Failed -> {
                Text("暂时无法读取候选地点，请重试。", color = MiuixTheme.colorScheme.error)
                Action("重试", true) { candidateRetry += 1 }
            }
            is LocalTripLoadState.Ready -> {
                val candidates = state.value
                if (candidates.isEmpty()) Text("暂无可添加的地点")
                candidates.take(limit).forEach { (placeId, name) ->
                    Action("添加 · $name") {
                        submit {
                            val order = trips.listLocationLinks(id).maxOfOrNull { it.sortOrder } ?: -1L
                            trips.addLocation(id, placeId, order + 1, now())
                        }
                    }
                }
                if (candidates.size > limit) Action("显示更多地点") { limit += 20 }
            }
        }
    }
}

@Composable
private fun Days(trip: LocalCollectionRecord, submit: Submit) {
    val repo = koinInject<LocalItineraryRepository>()
    var retry by remember(trip.id) { mutableIntStateOf(0) }
    val entriesState by key(trip.id, retry) {
        remember(repo, trip.id, retry) { safeTripLoadFlow { repo.observeItems(trip.id) } }
            .collectAsState(initial = LocalTripLoadState.Loading)
    }
    var date by rememberSaveable { mutableStateOf((trip.startDate ?: now()).dateLabel()) }
    when (val state = entriesState) {
        LocalTripLoadState.Loading -> {
            Panel { Text("正在读取行程日程…", color = MiuixTheme.colorScheme.onSurfaceVariantSummary) }
            return
        }

        LocalTripLoadState.Failed -> {
            SectionErrorPanel("暂时无法读取行程日程，请稍后重试。") { retry += 1 }
            return
        }

        is LocalTripLoadState.Ready -> {
            val entries = state.value
            Panel {
                CollectionsDateTimePickerField(
                    label = "日程日期（选填，留空归入未定日期）",
                    value = date,
                    onValueChange = { date = it },
                )
                val day = date.takeIf { it.isNotBlank() }?.tripDate()
                AddRow("日程内容", submit) { title ->
                    val order = entries.filter { it.dayDate == day }.maxOfOrNull { it.sortOrder } ?: -1L
                    repo.createItem(LocalItineraryItemRecord(newId(), trip.id, day, order + 1, "note", title = title))
                }
            }
            entries.groupBy { it.dayDate }.forEach { (day, rows) ->
                Panel {
                    Heading(day?.dateLabel() ?: "未定日期")
                    rows.forEach { row ->
                        RemoveRow(row.title ?: row.itemType) { submit { repo.deleteItem(row.id) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun Travel(id: String, submit: Submit) {
    val repo = koinInject<LocalTravelRepository>()
    var stayRetry by remember(id) { mutableIntStateOf(0) }
    var rideRetry by remember(id) { mutableIntStateOf(0) }
    val staysState by key(id, stayRetry) {
        remember(repo, id, stayRetry) { safeTripLoadFlow { repo.observeLodging(id) } }
            .collectAsState(initial = LocalTripLoadState.Loading)
    }
    val ridesState by key(id, rideRetry) {
        remember(repo, id, rideRetry) { safeTripLoadFlow { repo.observeTransports(id) } }
            .collectAsState(initial = LocalTripLoadState.Loading)
    }

    var stayName by rememberSaveable { mutableStateOf("") }
    var stayCheckIn by rememberSaveable { mutableStateOf("") }
    var stayCheckOut by rememberSaveable { mutableStateOf("") }
    val stayDateError = validateTripDateRange(stayCheckIn, stayCheckOut)

    var rideName by rememberSaveable { mutableStateOf("") }
    var rideDepart by rememberSaveable { mutableStateOf("") }
    var rideArrive by rememberSaveable { mutableStateOf("") }
    val rideDateError = validateTripDateRange(rideDepart, rideArrive)

    when (val state = staysState) {
        LocalTripLoadState.Failed -> SectionErrorPanel("暂时无法读取住宿记录，请稍后重试。") { stayRetry += 1 }
        else -> {
            val stays = (state as? LocalTripLoadState.Ready)?.value.orEmpty()
            Panel {
                Heading("住宿")
                Field("住宿名称", stayName) { stayName = it }
                CollectionsDateTimePickerField(
                    label = "入住日期（选填）",
                    value = stayCheckIn,
                    onValueChange = { stayCheckIn = it },
                    latest = stayCheckOut.takeIf { it.isNotBlank() },
                )
                CollectionsDateTimePickerField(
                    label = "退房日期（选填）",
                    value = stayCheckOut,
                    onValueChange = { stayCheckOut = it },
                    earliest = stayCheckIn.takeIf { it.isNotBlank() },
                )
                if (stayDateError != null) {
                    Text(stayDateError, style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.error)
                }
                TextButton(
                    text = "添加住宿",
                    enabled = stayName.isNotBlank() && stayDateError == null,
                    onClick = {
                        val title = stayName.trim()
                        val checkInMillis = stayCheckIn.takeIf { it.isNotBlank() }?.tripDate()
                        val checkOutMillis = stayCheckOut.takeIf { it.isNotBlank() }?.tripDate()
                        submit {
                            repo.createLodging(
                                LocalLodgingRecord(
                                    id = newId(),
                                    collectionId = id,
                                    name = title,
                                    type = "hotel",
                                    checkIn = checkInMillis,
                                    checkOut = checkOutMillis,
                                    createdAt = now(),
                                ),
                            )
                            stayName = ""
                            stayCheckIn = ""
                            stayCheckOut = ""
                        }
                    },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
                if (state is LocalTripLoadState.Loading) {
                    Text("正在读取住宿记录…", color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                }
                stays.forEach { row ->
                    val dates = formatDateRangeLabel(row.checkIn, row.checkOut)
                    val label = if (dates != null) "${row.name} · $dates" else row.name
                    RemoveRow(label) { submit { repo.deleteLodging(row.id) } }
                }
            }
        }
    }
    when (val state = ridesState) {
        LocalTripLoadState.Failed -> SectionErrorPanel("暂时无法读取交通记录，请稍后重试。") { rideRetry += 1 }
        else -> {
            val rides = (state as? LocalTripLoadState.Ready)?.value.orEmpty()
            Panel {
                Heading("交通")
                Field("车次、航班或路线", rideName) { rideName = it }
                CollectionsDateTimePickerField(
                    label = "出发日期（选填）",
                    value = rideDepart,
                    onValueChange = { rideDepart = it },
                    latest = rideArrive.takeIf { it.isNotBlank() },
                )
                CollectionsDateTimePickerField(
                    label = "到达日期（选填）",
                    value = rideArrive,
                    onValueChange = { rideArrive = it },
                    earliest = rideDepart.takeIf { it.isNotBlank() },
                )
                if (rideDateError != null) {
                    Text(rideDateError, style = MiuixTheme.textStyles.footnote1, color = MiuixTheme.colorScheme.error)
                }
                TextButton(
                    text = "添加交通",
                    enabled = rideName.isNotBlank() && rideDateError == null,
                    onClick = {
                        val title = rideName.trim()
                        val departMillis = rideDepart.takeIf { it.isNotBlank() }?.tripDate()
                        val arriveMillis = rideArrive.takeIf { it.isNotBlank() }?.tripDate()
                        submit {
                            repo.createTransport(
                                LocalTransportRecord(
                                    id = newId(),
                                    collectionId = id,
                                    type = "other",
                                    name = title,
                                    departureTime = departMillis,
                                    arrivalTime = arriveMillis,
                                    createdAt = now(),
                                ),
                            )
                            rideName = ""
                            rideDepart = ""
                            rideArrive = ""
                        }
                    },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
                if (state is LocalTripLoadState.Loading) {
                    Text("正在读取交通记录…", color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                }
                rides.forEach { row ->
                    val dates = formatDateRangeLabel(row.departureTime, row.arrivalTime)
                    val label = if (dates != null) "${row.name} · $dates" else row.name
                    RemoveRow(label) { submit { repo.deleteTransport(row.id) } }
                }
            }
        }
    }
}

@Composable
private fun Money(id: String, submit: Submit) {
    val repo = koinInject<LocalFinanceRepository>()
    var retry by remember(id) { mutableIntStateOf(0) }
    val dataState by key(id, retry) {
        remember(repo, id, retry) {
            safeTripLoadFlow {
                combine(repo.observeBudgets(id), repo.observeExpenses(id)) { budgets, expenses ->
                    Triple(budgets, expenses, repo.getCollectionSpendSummary(id))
                }
            }
        }.collectAsState(initial = LocalTripLoadState.Loading)
    }
    val (budgets, expenses, summary) = when (val state = dataState) {
        LocalTripLoadState.Loading -> {
            Panel { Text("正在读取预算与支出汇总…", color = MiuixTheme.colorScheme.onSurfaceVariantSummary) }
            return
        }

        LocalTripLoadState.Failed -> {
            SectionErrorPanel("暂时无法读取预算与支出汇总，请稍后重试。") { retry += 1 }
            return
        }

        is LocalTripLoadState.Ready -> state.value
    }
    val budget = budgets.firstOrNull()
    Panel {
        Heading("总预算 ¥${summary.totalBudgetMinor.yuan()}")
        Text("已支出 ¥${summary.totalSpentMinor.yuan()}")
        Text(summary.balanceLabel(), color = if (summary.isOverBudget) MiuixTheme.colorScheme.error else MiuixTheme.colorScheme.primary)
        var total by rememberSaveable(summary.totalBudgetMinor) { mutableStateOf(summary.totalBudgetMinor.yuan()) }
        Field("总预算（元）", total) { total = it }
        val amount = total.trim().minorUnits()
        val other = summary.totalBudgetMinor - (budget?.totalAmountMinor ?: 0L)
        when {
            amount == null -> Text("请输入非负金额，最多两位小数")
            amount < other -> Text("其他预算合计 ¥${other.yuan()}，总额不能更低")
            else -> Action("保存预算", true) {
                submit {
                    if (budget == null) repo.createBudget(LocalBudgetRecord(newId(), id, amount, "CNY", updatedAt = now()))
                    else check(repo.updateBudget(budget.copy(totalAmountMinor = amount - other, updatedAt = now())))
                }
            }
        }
    }
    Panel {
        Heading("支出")
        if (budget == null) Text("先保存预算即可记账，预算可设为 0 元")
        else {
            var price by rememberSaveable { mutableStateOf("") }
            var category by rememberSaveable { mutableStateOf("") }
            Field("金额（元）", price) { price = it }
            Field("分类（选填）", category) { category = it }
            val amount = price.trim().minorUnits()
            if (amount == null || amount <= 0) Text("请输入正金额，最多两位小数")
            else AddRow("支出名称", submit) {
                repo.createExpense(LocalExpenseRecord(newId(), budget.id, id, category.trim().ifBlank { "其他" }, it, amount, budget.currency, now()))
                price = ""
            }
        }
        summary.byCategory.forEach { Text("${it.category} · ¥${it.totalSpentMinor.yuan()}") }
        expenses.forEach { row ->
            RemoveRow("${row.title} · ¥${row.amountMinor.yuan()}") { submit { repo.deleteExpense(row.id) } }
        }
    }
}

@Composable
private fun Plans(id: String, submit: Submit) {
    val repo = koinInject<LocalPlanningRepository>()
    var checklistsRetry by remember(id) { mutableIntStateOf(0) }
    var notesRetry by remember(id) { mutableIntStateOf(0) }
    val listsState by key(id, checklistsRetry) {
        remember(repo, id, checklistsRetry) { safeTripLoadFlow { repo.observeChecklists(id) } }
            .collectAsState(initial = LocalTripLoadState.Loading)
    }
    val notesState by key(id, notesRetry) {
        remember(repo, id, notesRetry) { safeTripLoadFlow { repo.observeNotes(id) } }
            .collectAsState(initial = LocalTripLoadState.Loading)
    }
    when (val state = listsState) {
        LocalTripLoadState.Failed -> SectionErrorPanel("暂时无法读取行程清单，请稍后重试。") { checklistsRetry += 1 }
        else -> {
            val lists = (state as? LocalTripLoadState.Ready)?.value.orEmpty()
            Panel {
                Heading("清单")
                AddRow("清单名称", submit) { repo.createChecklist(LocalChecklistRecord(newId(), id, it, createdAt = now())) }
                if (state is LocalTripLoadState.Loading) {
                    Text("正在读取行程清单…", color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                }
            }
            lists.forEach { list ->
                key(list.id) {
                    var itemsRetry by remember(list.id) { mutableIntStateOf(0) }
                    val rowsState by key(list.id, itemsRetry) {
                        remember(repo, list.id, itemsRetry) { safeTripLoadFlow { repo.observeChecklistItems(list.id) } }
                            .collectAsState(initial = LocalTripLoadState.Loading)
                    }
                    when (val itemState = rowsState) {
                        LocalTripLoadState.Failed -> {
                            SectionErrorPanel("暂时无法读取「${list.name}」的清单项，请稍后重试。") { itemsRetry += 1 }
                        }

                        else -> {
                            val rows = (itemState as? LocalTripLoadState.Ready)?.value.orEmpty()
                            Panel {
                                RemoveRow("${list.name} · ${rows.progressLabel()}") { submit { repo.deleteChecklist(list.id) } }
                                if (itemState is LocalTripLoadState.Loading) {
                                    Text("正在读取清单项…", color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                                }
                                rows.forEach { row ->
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Checkbox(state = if (row.isChecked) ToggleableState.On else ToggleableState.Off, onClick = {
                                            submit { repo.setChecklistItemChecked(row.id, !row.isChecked) }
                                        })
                                        Text(row.name, modifier = Modifier.weight(1f).padding(start = 8.dp))
                                        Action("删除") { submit { repo.deleteChecklistItem(row.id) } }
                                    }
                                }
                                AddRow("清单项", submit) {
                                    val order = (rows.maxOfOrNull { row -> row.sortOrder } ?: -1L) + 1
                                    repo.createChecklistItem(LocalChecklistItemRecord(newId(), list.id, it, sortOrder = order))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    when (val state = notesState) {
        LocalTripLoadState.Failed -> SectionErrorPanel("暂时无法读取行程笔记，请稍后重试。") { notesRetry += 1 }
        else -> {
            val notes = (state as? LocalTripLoadState.Ready)?.value.orEmpty()
            Panel {
                Heading("笔记")
                var body by rememberSaveable { mutableStateOf("") }
                TextField(value = body, onValueChange = { body = it }, label = "正文（选填）", modifier = Modifier.fillMaxWidth())
                AddRow("笔记标题", submit) {
                    repo.createNote(LocalNoteRecord(newId(), id, it, body.trim(), createdAt = now(), updatedAt = now()))
                    body = ""
                }
                if (state is LocalTripLoadState.Loading) {
                    Text("正在读取行程笔记…", color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                }
                notes.forEach { row ->
                    RemoveRow(row.name) { submit { repo.deleteNote(row.id) } }
                    row.content?.takeIf { it.isNotBlank() }?.let { Text(it) }
                }
            }
        }
    }
}

@Composable
private fun SectionErrorPanel(message: String, onRetry: () -> Unit) {
    Panel {
        Text(
            text = message,
            style = MiuixTheme.textStyles.body2,
            color = MiuixTheme.colorScheme.onSurface,
        )
        Action("重试", primary = true, click = onRetry)
    }
}

@Composable
private fun Heading(title: String) = Text(title, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)

@Composable
private fun Panel(content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) { content() }
    }
}

@Composable
private fun Actions(content: @Composable () -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) { content() }
}

@Composable
private fun Action(label: String, primary: Boolean = false, click: () -> Unit) {
    if (primary) TextButton(text = label, onClick = click, colors = ButtonDefaults.textButtonColorsPrimary())
    else TextButton(text = label, onClick = click)
}

@Composable
private fun Field(label: String, value: String, change: (String) -> Unit) {
    TextField(value = value, onValueChange = change, label = label, singleLine = true, modifier = Modifier.fillMaxWidth())
}

@Composable
private fun AddRow(label: String, submit: Submit, add: suspend (String) -> Unit) {
    var input by rememberSaveable { mutableStateOf("") }
    Field(label, input) { input = it }
    TextButton(text = "添加", enabled = input.isNotBlank(), onClick = {
        val value = input.trim()
        submit {
            add(value)
            input = ""
        }
    })
}

@Composable
private fun RemoveRow(label: String, remove: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        Action("删除", click = remove)
    }
}
