package com.desarrollodroide.adventurelog.feature.collections.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adventurelog.china.ui.share.rememberLocalShareCardLauncher
import com.desarrollodroide.adventurelog.core.data.LocalLocationRepository
import com.desarrollodroide.adventurelog.core.data.local.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.compose.koinInject
import top.yukonga.miuix.kmp.basic.*
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.UUID

private fun newId() = UUID.randomUUID().toString()
private fun now() = System.currentTimeMillis()
private typealias Submit = (suspend () -> Unit) -> Unit

@Composable
fun LocalTripsTab(modifier: Modifier = Modifier) {
    val trips = koinInject<LocalCollectionRepository>()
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
    val records by remember(trips) { trips.observeCollections() }.collectAsState(initial = null)
    var archived by rememberSaveable { mutableStateOf(false) }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var editing by rememberSaveable { mutableStateOf(false) }
    val current = records?.find { it.id == selected }
    LaunchedEffect(records, selected) {
        if (records != null && selected != null && current == null) {
            selected = null
            editing = false
        }
    }
    fun share(trip: LocalCollectionRecord) = submit {
        launcher.shareTrip(trip.shareModel(trips.listLocations(trip.id).map { it.name }))
    }
    BackHandler(editing || selected != null) {
        if (editing) editing = false else selected = null
    }
    Box(modifier.fillMaxSize().imePadding().padding(horizontal = 16.dp)) {
        when {
            records == null -> Text("正在读取行程…")
            editing && (selected == null || current != null) -> TripEditor(current, { editing = false }) { record ->
                submit {
                    if (current == null) trips.createCollection(record) else check(trips.updateCollection(record))
                    archived = record.isArchived
                    editing = false
                }
            }
            current != null -> key(current.id) {
                TripDetails(current, trips, submit, { selected = null }, { editing = true }, { share(current) })
            }
            else -> {
                val visible = records.orEmpty().visibleTrips(archived)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 16.dp)) {
                    item {
                        Heading("我的行程")
                        Actions {
                            Action("进行中", !archived) { archived = false }
                            Action("已归档", archived) { archived = true }
                            Action("新建行程") { editing = true }
                        }
                    }
                    if (visible.isEmpty()) item { Text(if (archived) "暂无已归档行程" else "新建行程，开始安排下一站。") }
                    items(visible, key = { it.id }) { trip ->
                        Panel {
                            TripTitle(trip)
                            Actions {
                                Action("查看详情", true) { selected = trip.id }
                                Action("分享卡片") { share(trip) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TripTitle(trip: LocalCollectionRecord) {
    Heading(trip.name)
    val dates = listOfNotNull(trip.startDate?.dateLabel(), trip.endDate?.dateLabel()).joinToString(" 至 ")
    if (dates.isNotEmpty()) Text(dates)
    trip.description?.takeIf { it.isNotBlank() }?.let { Text(it) }
}

@Composable
private fun TripEditor(trip: LocalCollectionRecord?, cancel: () -> Unit, save: (LocalCollectionRecord) -> Unit) {
    var name by rememberSaveable { mutableStateOf(trip?.name.orEmpty()) }
    var note by rememberSaveable { mutableStateOf(trip?.description.orEmpty()) }
    var start by rememberSaveable { mutableStateOf(trip?.startDate?.dateLabel().orEmpty()) }
    var end by rememberSaveable { mutableStateOf(trip?.endDate?.dateLabel().orEmpty()) }
    val first = start.tripDate()
    val last = end.tripDate()
    val invalid = (start.isNotBlank() && first == null) || (end.isNotBlank() && last == null) ||
        (first != null && last != null && first > last)
    Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Heading(if (trip == null) "新建行程" else "编辑行程")
        Field("行程名称", name) { name = it }
        Field("简介（选填）", note) { note = it }
        Field("出发日期（选填，YYYY-MM-DD）", start) { start = it }
        Field("结束日期（选填，YYYY-MM-DD）", end) { end = it }
        if (invalid) Text("请检查日期格式和先后顺序", color = MiuixTheme.colorScheme.error)
        Actions {
            Action("取消", click = cancel)
            TextButton(text = "保存", enabled = name.isNotBlank() && !invalid, onClick = {
                val base = trip ?: LocalCollectionRecord(newId(), name.trim(), createdAt = now(), updatedAt = now())
                save(base.copy(name = name.trim(), description = note.trim(), startDate = first, endDate = last, updatedAt = now()))
            })
        }
    }
}

private enum class Section(val label: String) {
    Places("地点"), Days("日程"), Travel("住宿与交通"), Money("预算与支出"), Plans("清单与笔记")
}

@Composable
private fun TripDetails(
    trip: LocalCollectionRecord, trips: LocalCollectionRepository, submit: Submit,
    back: () -> Unit, edit: () -> Unit, share: () -> Unit,
) {
    var section by rememberSaveable { mutableStateOf(Section.Places) }
    var confirming by remember { mutableStateOf(false) }
    Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
            Section.entries.forEach { tab -> Action(tab.label, tab == section) { section = tab } }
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
    val linked by remember { trips.observeLocationsForCollection(id) }.collectAsState(initial = null)
    var query by rememberSaveable { mutableStateOf("") }
    var limit by remember(query) { mutableIntStateOf(20) }
    val candidates by produceState(initialValue = emptyList<Pair<String, String>>(), query, linked, limit) {
        value = withContext(Dispatchers.IO) {
            val ids = linked.orEmpty().map { it.id }.toSet()
            // Include enough rows to skip every linked place and detect another page.
            locations.search(query, limit = limit.toLong() + ids.size + 1)
                .filterNot { it.id in ids }
                .map { it.id to it.name }
        }
    }
    val places = linked ?: return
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
    Panel {
        Field("搜索本地地点", query) { query = it }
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

@Composable
private fun Days(trip: LocalCollectionRecord, submit: Submit) {
    val repo = koinInject<LocalItineraryRepository>()
    val entries by remember { repo.observeItems(trip.id) }.collectAsState(emptyList())
    var date by rememberSaveable { mutableStateOf((trip.startDate ?: now()).dateLabel()) }
    Panel {
        Field("日期 YYYY-MM-DD", date) { date = it }
        val day = date.tripDate()
        if (day == null) Text("请输入有效日期") else {
            AddRow("日程内容", submit) { title ->
                val order = entries.filter { it.dayDate == day }.maxOfOrNull { it.sortOrder } ?: -1L
                repo.createItem(LocalItineraryItemRecord(newId(), trip.id, day, order + 1, "note", title = title))
            }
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

@Composable
private fun Travel(id: String, submit: Submit) {
    val repo = koinInject<LocalTravelRepository>()
    val stays by remember { repo.observeLodging(id) }.collectAsState(emptyList())
    val rides by remember { repo.observeTransports(id) }.collectAsState(emptyList())
    Panel {
        Heading("住宿")
        AddRow("住宿名称", submit) { repo.createLodging(LocalLodgingRecord(newId(), id, it, "hotel", createdAt = now())) }
        stays.forEach { row -> RemoveRow(row.name) { submit { repo.deleteLodging(row.id) } } }
    }
    Panel {
        Heading("交通")
        AddRow("车次、航班或路线", submit) { repo.createTransport(LocalTransportRecord(newId(), id, "other", it, createdAt = now())) }
        rides.forEach { row -> RemoveRow(row.name) { submit { repo.deleteTransport(row.id) } } }
    }
}

@Composable
private fun Money(id: String, submit: Submit) {
    val repo = koinInject<LocalFinanceRepository>()
    val data by remember {
        combine(repo.observeBudgets(id), repo.observeExpenses(id)) { budgets, expenses ->
            Triple(budgets, expenses, repo.getCollectionSpendSummary(id))
        }
    }.collectAsState(initial = null)
    val (budgets, expenses, summary) = data ?: return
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
    val lists by remember { repo.observeChecklists(id) }.collectAsState(emptyList())
    val notes by remember { repo.observeNotes(id) }.collectAsState(emptyList())
    Panel {
        Heading("清单")
        AddRow("清单名称", submit) { repo.createChecklist(LocalChecklistRecord(newId(), id, it, createdAt = now())) }
    }
    lists.forEach { list ->
        key(list.id) {
            val rows by remember { repo.observeChecklistItems(list.id) }.collectAsState(emptyList())
            Panel {
                RemoveRow("${list.name} · ${rows.progressLabel()}") { submit { repo.deleteChecklist(list.id) } }
                rows.forEach { row ->
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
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
    Panel {
        Heading("笔记")
        var body by rememberSaveable { mutableStateOf("") }
        TextField(value = body, onValueChange = { body = it }, label = "正文（选填）", modifier = Modifier.fillMaxWidth())
        AddRow("笔记标题", submit) {
            repo.createNote(LocalNoteRecord(newId(), id, it, body.trim(), createdAt = now(), updatedAt = now()))
            body = ""
        }
        notes.forEach { row ->
            RemoveRow(row.name) { submit { repo.deleteNote(row.id) } }
            row.content?.takeIf { it.isNotBlank() }?.let { Text(it) }
        }
    }
}

@Composable
private fun Heading(title: String) = Text(title, fontSize = 20.sp)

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
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f))
        Action("删除", click = remove)
    }
}
