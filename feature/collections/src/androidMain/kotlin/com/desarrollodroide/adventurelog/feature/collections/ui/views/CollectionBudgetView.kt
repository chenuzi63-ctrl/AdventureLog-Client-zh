package com.desarrollodroide.adventurelog.feature.collections.ui.views

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.adventurelog.china.ui.components.TripBudgetSummaryCard
import com.adventurelog.china.ui.components.TripExpenseListItem
import com.desarrollodroide.adventurelog.core.common.utils.formatDateForDisplay
import com.desarrollodroide.adventurelog.core.model.ChinaExpenseCategory
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.TripExpense
import com.desarrollodroide.adventurelog.feature.collections.ui.components.toBudgetSummaryUiModel
import com.desarrollodroide.adventurelog.feature.collections.ui.components.toExpenseItemUiModel
import com.desarrollodroide.adventurelog.feature.collections.ui.state.CollectionBudgetUiState
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toLocalDateTime
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleBorder
import top.yukonga.miuix.kmp.theme.MiuixTheme

data class CollectionBudgetActions(
    val onOpenBudgetEditor: () -> Unit,
    val onDismissBudgetEditor: () -> Unit,
    val onBudgetYuanChange: (String) -> Unit,
    val onBudgetNoteChange: (String) -> Unit,
    val onSaveBudget: () -> Unit,
    val onOpenNewExpense: () -> Unit,
    val onOpenEditExpense: (TripExpense) -> Unit,
    val onDismissExpenseEditor: () -> Unit,
    val onExpenseTitleChange: (String) -> Unit,
    val onExpenseAmountChange: (String) -> Unit,
    val onExpenseCategoryChange: (ChinaExpenseCategory) -> Unit,
    val onExpenseDateChange: (String) -> Unit,
    val onExpenseNoteChange: (String) -> Unit,
    val onExpenseLocationChange: (String?) -> Unit,
    val onSaveExpense: () -> Unit,
    val onRequestDeleteExpense: (TripExpense) -> Unit,
    val onDismissDeleteExpense: () -> Unit,
    val onConfirmDeleteExpense: () -> Unit,
    val onRetryLoad: () -> Unit,
)

/**
 * F4 旅行预算标签页列表内容：
 * - 顶部复用 `TripBudgetSummaryCard`（点击编辑总预算与备注）；
 * - 下方列表复用 `TripExpenseListItem` 展示费用明细（币种固定 CNY，整数分 `Long`，不做多人 AA 分账）。
 */
fun LazyListScope.collectionBudgetTabItems(
    state: CollectionBudgetUiState,
    actions: CollectionBudgetActions,
) {
    item(key = "budget-summary-card") {
        val summaryModel = state.effectiveSummary.toBudgetSummaryUiModel()
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TripBudgetSummaryCard(
                model = summaryModel,
                onClick = actions.onOpenBudgetEditor,
            )
            val noteText = state.summary.note.trim()
            if (noteText.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 14.dp,
                    insideMargin = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    onClick = actions.onOpenBudgetEditor,
                ) {
                    Text(
                        text = "预算备注：$noteText",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                text = "点击上方预算卡片可设置总预算与备注（币种：人民币 CNY）",
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }

    if (state.errorMessage != null) {
        item(key = "budget-error") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 16.dp,
                insideMargin = PaddingValues(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = state.errorMessage,
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.error,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(
                        text = "重试",
                        onClick = actions.onRetryLoad,
                    )
                }
            }
        }
    }

    item(key = "budget-expenses-header") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "费用明细",
                    style = MiuixTheme.textStyles.title4,
                    fontWeight = FontWeight.Bold,
                    color = MiuixTheme.colorScheme.onSurface,
                )
                if (state.expenses.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "共 ${state.expenses.size} 笔支出，点击条目可编辑或删除",
                        style = MiuixTheme.textStyles.footnote2,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                    )
                }
            }
            TextButton(
                text = "记一笔",
                onClick = actions.onOpenNewExpense,
                minHeight = 40.dp,
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        }
    }

    if (state.isLoading && state.expenses.isEmpty()) {
        item(key = "budget-loading") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(size = 28.dp)
            }
        }
    } else if (state.expenses.isEmpty()) {
        item(key = "budget-empty") {
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                insideMargin = PaddingValues(28.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "还没有记录旅行花费",
                        style = MiuixTheme.textStyles.body1,
                        fontWeight = FontWeight.SemiBold,
                        color = MiuixTheme.colorScheme.onSurfaceContainer,
                    )
                    Text(
                        text = "记录交通、住宿、门票、餐饮、购物等支出，实时掌控行程预算。",
                        style = MiuixTheme.textStyles.footnote1,
                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(
                        text = "记第一笔费用",
                        onClick = actions.onOpenNewExpense,
                        minHeight = 44.dp,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }
    } else {
        items(
            items = state.expenses,
            key = { "expense-${it.id}" },
        ) { expense ->
            TripExpenseListItem(
                model = expense.toExpenseItemUiModel(),
                onClick = { actions.onOpenEditExpense(expense) },
            )
        }
    }
}

/**
 * F4 预算与费用的 Miuix 0.9.4 弹层宿主（`OverlayBottomSheet` + `OverlayDialog`）。
 * 必须挂载在带有 `top.yukonga.miuix.kmp.basic.Scaffold`（或 `MiuixPopupHost`）的 `ChinaMiuixTheme` 内部。
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class, ExperimentalTime::class)
@Composable
fun CollectionBudgetOverlays(
    state: CollectionBudgetUiState,
    tripLocations: List<Location>,
    actions: CollectionBudgetActions,
) {
    var showSpentDatePicker by remember { mutableStateOf(false) }
    val colorScheme = MiuixTheme.colorScheme

    // ── 1. 编辑总预算与备注弹层 ──
    OverlayBottomSheet(
        show = state.showBudgetEditor,
        title = "设置行程总预算",
        onDismissRequest = actions.onDismissBudgetEditor,
    ) {
        val budgetSheetKey = state.showBudgetEditor
        var budgetYuan by remember(budgetSheetKey) { mutableStateOf(state.budgetInputYuan) }
        var budgetNote by remember(budgetSheetKey) { mutableStateOf(state.budgetNoteInput) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "币种固定为人民币（CNY），设为 0 表示不设上限仅记录花费。",
                style = MiuixTheme.textStyles.footnote1,
                color = colorScheme.onSurfaceContainerVariant,
            )
            TextField(
                value = budgetYuan,
                onValueChange = { budgetYuan = it },
                label = "总预算金额（元，如 5000 或 3680.50）",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            TextField(
                value = budgetNote,
                onValueChange = { budgetNote = it },
                label = "预算备注（如 含往返高铁与四晚民宿，可选）",
                maxLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    text = "取消",
                    onClick = actions.onDismissBudgetEditor,
                    modifier = Modifier.weight(1f),
                    minHeight = 46.dp,
                )
                TextButton(
                    text = if (state.isSaving) "保存中…" else "保存预算",
                    onClick = {
                        actions.onBudgetYuanChange(budgetYuan)
                        actions.onBudgetNoteChange(budgetNote)
                        actions.onSaveBudget()
                    },
                    enabled = !state.isSaving,
                    modifier = Modifier.weight(1f),
                    minHeight = 46.dp,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }

    // ── 2. 新增 / 编辑费用明细弹层 ──
    OverlayBottomSheet(
        show = state.showExpenseEditor,
        title = if (state.editingExpense == null) "记一笔费用" else "编辑费用明细",
        onDismissRequest = actions.onDismissExpenseEditor,
    ) {
        val expenseSheetKey = state.showExpenseEditor to state.editingExpense?.id
        var expenseTitle by remember(expenseSheetKey) { mutableStateOf(state.expenseTitleInput) }
        var expenseAmount by remember(expenseSheetKey) { mutableStateOf(state.expenseAmountYuanInput) }
        var expenseNote by remember(expenseSheetKey) { mutableStateOf(state.expenseNoteInput) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            TextField(
                value = expenseTitle,
                onValueChange = { expenseTitle = it },
                label = "费用名称（如 高铁二等座 / 故宫门票 / 晚餐火锅）",
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            TextField(
                value = expenseAmount,
                onValueChange = { expenseAmount = it },
                label = "金额（元，人民币 CNY，如 128.50）",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "支出分类",
                    style = MiuixTheme.textStyles.footnote1,
                    fontWeight = FontWeight.Medium,
                    color = colorScheme.onSurfaceContainerVariant,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ChinaExpenseCategory.entries.forEach { category ->
                        val selected = category == state.expenseCategoryInput
                        val accent = Color(0xFF000000L or category.colorHex)
                        Box(
                            modifier = Modifier
                                .squircleBackground(
                                    color = if (selected) accent else colorScheme.secondaryContainer,
                                    cornerRadius = 10.dp,
                                )
                                .then(
                                    if (selected) Modifier else Modifier.squircleBorder(
                                        width = 1.dp,
                                        color = colorScheme.dividerLine,
                                        cornerRadius = 10.dp,
                                    )
                                )
                                .clickable { actions.onExpenseCategoryChange(category) }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = category.label,
                                style = MiuixTheme.textStyles.footnote1,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) Color.White else colorScheme.onSurfaceContainer,
                            )
                        }
                    }
                }
            }

            // 消费日期选择行（中文格式）
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 14.dp,
                insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                onClick = { showSpentDatePicker = true },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "消费日期",
                        style = MiuixTheme.textStyles.body2,
                        color = colorScheme.onSurfaceContainerVariant,
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = state.expenseDateInput.takeIf { it.isNotBlank() }
                            ?.let(::formatDateForDisplay)
                            ?: "点击选择日期",
                        style = MiuixTheme.textStyles.body2,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.primary,
                    )
                }
            }

            // 可选关联行程地点
            if (tripLocations.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "关联行程地点（可选）",
                        style = MiuixTheme.textStyles.footnote1,
                        fontWeight = FontWeight.Medium,
                        color = colorScheme.onSurfaceContainerVariant,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ExpenseLocationChip(
                            label = "不关联",
                            selected = state.expenseLocationIdInput == null,
                            onClick = { actions.onExpenseLocationChange(null) },
                        )
                        tripLocations.forEach { loc ->
                            ExpenseLocationChip(
                                label = loc.name,
                                selected = state.expenseLocationIdInput == loc.id,
                                onClick = { actions.onExpenseLocationChange(loc.id) },
                            )
                        }
                    }
                }
            }

            TextField(
                value = expenseNote,
                onValueChange = { expenseNote = it },
                label = "备注（可选）",
                maxLines = 2,
                modifier = Modifier.fillMaxWidth(),
            )

            val editing = state.editingExpense
            if (editing != null) {
                TextButton(
                    text = "删除此笔费用",
                    onClick = { actions.onRequestDeleteExpense(editing) },
                    enabled = !state.isSaving,
                    modifier = Modifier.fillMaxWidth(),
                    minHeight = 44.dp,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    text = "取消",
                    onClick = actions.onDismissExpenseEditor,
                    modifier = Modifier.weight(1f),
                    minHeight = 46.dp,
                )
                TextButton(
                    text = if (state.isSaving) "保存中…" else "保存费用",
                    onClick = {
                        actions.onExpenseTitleChange(expenseTitle)
                        actions.onExpenseAmountChange(expenseAmount)
                        actions.onExpenseNoteChange(expenseNote)
                        actions.onSaveExpense()
                    },
                    enabled = !state.isSaving,
                    modifier = Modifier.weight(1f),
                    minHeight = 46.dp,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }

    // ── 3. 删除费用确认 OverlayDialog ──
    val deleting = state.deletingExpense
    OverlayDialog(
        show = deleting != null,
        title = "删除费用记录",
        summary = deleting?.let { "确定要删除“${it.title}”吗？删除后将实时刷新预算汇总。" },
        onDismissRequest = actions.onDismissDeleteExpense,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                text = "取消",
                onClick = actions.onDismissDeleteExpense,
                modifier = Modifier.weight(1f),
                minHeight = 44.dp,
            )
            TextButton(
                text = if (state.isSaving) "删除中…" else "确认删除",
                onClick = actions.onConfirmDeleteExpense,
                enabled = !state.isSaving,
                modifier = Modifier.weight(1f),
                minHeight = 44.dp,
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
        }
    }

    if (showSpentDatePicker) {
        val initialMillis = state.expenseDateInput.takeIf { it.isNotBlank() }?.let { raw ->
            runCatching { LocalDate.parse(raw.take(10)).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds() }.getOrNull()
        }
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showSpentDatePicker = false },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        showSpentDatePicker = false
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.fromEpochMilliseconds(millis)
                                .toLocalDateTime(TimeZone.UTC)
                                .date
                                .toString()
                            actions.onExpenseDateChange(picked)
                        }
                    }
                ) {
                    androidx.compose.material3.Text("确定")
                }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showSpentDatePicker = false }) {
                    androidx.compose.material3.Text("取消")
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun ExpenseLocationChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colorScheme = MiuixTheme.colorScheme
    Box(
        modifier = Modifier
            .squircleBackground(
                color = if (selected) colorScheme.primary else colorScheme.secondaryContainer,
                cornerRadius = 10.dp,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MiuixTheme.textStyles.footnote1,
            color = if (selected) colorScheme.onPrimary else colorScheme.onSurfaceContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
