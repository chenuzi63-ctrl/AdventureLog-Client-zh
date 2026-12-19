package com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditLodging

import com.desarrollodroide.adventurelog.feature.ui.components.FormActionBar
import com.desarrollodroide.adventurelog.feature.ui.components.HideShellChrome
import com.desarrollodroide.adventurelog.feature.ui.components.FormHeader
import com.desarrollodroide.adventurelog.feature.ui.components.date.DatePickerField
import com.desarrollodroide.adventurelog.feature.collections.ui.components.PublicSwitchRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Title
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import com.desarrollodroide.adventurelog.core.model.ChinaLodgingTypeLabels
import com.desarrollodroide.adventurelog.core.model.Lodging
import com.desarrollodroide.adventurelog.feature.collections.viewmodel.AddEditLodgingViewModel
import com.desarrollodroide.adventurelog.feature.collections.viewmodel.LodgingTypes
import com.desarrollodroide.adventurelog.feature.ui.components.ContentColumn
import com.desarrollodroide.adventurelog.feature.ui.components.StyledTextField
import com.desarrollodroide.adventurelog.feature.ui.theme.ChinaMiuixTheme
import org.koin.compose.viewmodel.koinViewModel
import com.desarrollodroide.adventurelog.feature.ui.components.rememberDiscardGuard
import com.desarrollodroide.adventurelog.feature.ui.components.SectionCard
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.filled.Hotel
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.Text as MiuixText
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Somewhere to sleep: the dates, the booking, and where it is. */
@Composable
fun AddEditLodgingScreen(
    collectionId: String,
    existingLodging: Lodging?,
    onDone: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddEditLodgingViewModel = koinViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val formKey = collectionId to existingLodging?.id
    // Keep edits synchronous inside the screen. StateFlow is only the load/save boundary: routing
    // every keystroke through it can conflate values and reset the IME selection on fast input.
    var draft by remember(formKey, state.isLoading) { mutableStateOf(state) }
    var stayOpen by remember { mutableStateOf(true) }
    var chinaExtExpanded by remember(formKey, state.isLoading) {
        mutableStateOf(existingLodging == null || draft.hasChinaExtFields())
    }

    LaunchedEffect(collectionId, existingLodging?.id) { viewModel.load(collectionId, existingLodging?.id) }
    // Full screen on a phone, as the canvas draws its forms: Close at the top, no app bars.
    HideShellChrome()
    val leave = rememberDiscardGuard(
        hasChanges = !state.isLoading && viewModel.hasChanges(draft),
        thing = "住宿",
        isEditing = existingLodging != null,
        onLeave = onCancel
    )
    LaunchedEffect(state.saved) { if (state.saved) onDone() }
    LaunchedEffect(state.error) {
        state.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }


    if (state.isLoading || state.loadError != null) {
        // No form until the record is in hand: an empty one could be saved over it.
        Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            if (state.loadError == null) {
                CircularProgressIndicator()
            } else {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(text = state.loadError!!, style = MaterialTheme.typography.bodyLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextButton(onClick = onCancel) { Text("取消") }
                        Button(onClick = { viewModel.retryLoad(collectionId) }) { Text("重试") }
                    }
                }
            }
        }
        return
    }
    ChinaMiuixTheme {
    Box(modifier = modifier.fillMaxSize()) {
        ContentColumn {
            Column(Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(1f).fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FormHeader(
                        title = if (existingLodging == null) "新建住宿" else "编辑住宿",
                        onClose = leave
                    )

                    SectionCard(
                        // The rows below it already sit inside the form's 16dp; the card added its own and
                        // came out narrower than everything else on the page.
                        inset = 0.dp,
                        title = "住宿信息",
                        icon = Icons.Default.Hotel,
                        expanded = stayOpen,
                        onExpandedChange = { stayOpen = it }
                    ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    StyledTextField(
                        value = draft.name,
                        onValueChange = { draft = draft.copy(name = it) },
                        label = "酒店 / 住宿名称",
                        icon = Icons.Default.Title,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text("住宿类型", style = MaterialTheme.typography.labelLarge)

                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        LodgingTypes.forEach { type ->
                            FilterChip(
                                selected = draft.type == type,
                                onClick = { draft = draft.copy(type = type) },
                                label = { Text(ChinaLodgingTypeLabels.labelFor(type)) }
                            )
                        }
                    }

                    // Stacked: side by side on a phone there is no room for a date and its clear button.
                    DatePickerField(
                        label = "入住（24 小时制）",
                        value = draft.checkIn,
                        onValueChange = { draft = draft.copy(checkIn = it) },
                        withTime = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    DatePickerField(
                        label = "退房（24 小时制）",
                        value = draft.checkOut,
                        onValueChange = { draft = draft.copy(checkOut = it) },
                        earliest = draft.checkIn,
                        withTime = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    StyledTextField(
                        value = draft.location,
                        onValueChange = { draft = draft.copy(location = it) },
                        label = "地址 / 位置",
                        icon = Icons.Default.Place,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // One per row: side by side, "Reservation" broke over two lines on a phone.
                    StyledTextField(
                        value = draft.reservationNumber,
                        onValueChange = { draft = draft.copy(reservationNumber = it) },
                        label = "订单 / 预订号",
                        icon = Icons.Default.ConfirmationNumber,
                        modifier = Modifier.fillMaxWidth()
                    )
                    StyledTextField(
                        value = draft.price,
                        onValueChange = { draft = draft.copy(price = it) },
                        label = "价格 (CNY)",
                        icon = Icons.Outlined.Payments,
                        modifier = Modifier.fillMaxWidth()
                    )

                    StyledTextField(
                        value = draft.link,
                        onValueChange = { draft = draft.copy(link = it) },
                        label = "预订链接（可选）",
                        icon = Icons.Default.Link,
                        modifier = Modifier.fillMaxWidth()
                    )

                    }
                    }

                    // ── F2 国内住宿渐进式扩展字段（严禁出现身份证/护照号输入框） ──
                    MiuixCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 18.dp,
                        insideMargin = PaddingValues(16.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { chinaExtExpanded = !chinaExtExpanded },
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    MiuixText(
                                        text = "国内住宿扩展信息",
                                        style = MiuixTheme.textStyles.body1,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MiuixTheme.colorScheme.onSurfaceContainer,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    MiuixText(
                                        text = "房型、前台电话、附近地铁车站与预订渠道",
                                        style = MiuixTheme.textStyles.footnote1,
                                        color = MiuixTheme.colorScheme.onSurfaceContainerVariant,
                                    )
                                }
                                MiuixText(
                                    text = if (chinaExtExpanded) "收起" else "展开填写",
                                    style = MiuixTheme.textStyles.footnote1,
                                    fontWeight = FontWeight.Medium,
                                    color = MiuixTheme.colorScheme.primary,
                                )
                            }

                            AnimatedVisibility(visible = chinaExtExpanded) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    MiuixTextField(
                                        value = draft.roomType,
                                        onValueChange = { draft = draft.copy(roomType = it) },
                                        label = "房型（如 大床房含双早）",
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    MiuixTextField(
                                        value = draft.phone,
                                        onValueChange = { draft = draft.copy(phone = it) },
                                        label = "联系电话（如 0877-0000000）",
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    MiuixTextField(
                                        value = draft.nearbyTransit,
                                        onValueChange = { draft = draft.copy(nearbyTransit = it) },
                                        label = "附近地铁 / 车站（如 距地铁1号线步行5分钟）",
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    MiuixTextField(
                                        value = draft.bookingChannelNote,
                                        onValueChange = { draft = draft.copy(bookingChannelNote = it) },
                                        label = "预订渠道备注（如 携程预订，14:00后入住；勿填证件号）",
                                        maxLines = 3,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }

                    StyledTextField(
                        value = draft.description,
                        onValueChange = { draft = draft.copy(description = it) },
                        label = "补充笔记",
                        icon = Icons.Default.Notes,
                        singleLine = false,
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        PublicSwitchRow(
                            title = "公开",
                            checked = draft.isPublic,
                            onCheckedChange = { draft = draft.copy(isPublic = it) }
                        )
                    }

                }
                // Save and Cancel pinned under the form, as the canvas draws it.
                FormActionBar(
                    onClick = { viewModel.save(collectionId, draft) },
                    text = if (state.isSaving) "保存中…" else "保存",
                    enabled = draft.name.isNotBlank() && !state.isSaving,
                    onCancel = leave
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
    }
}
