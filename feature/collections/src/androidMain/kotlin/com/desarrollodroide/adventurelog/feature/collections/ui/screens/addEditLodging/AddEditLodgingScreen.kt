package com.desarrollodroide.adventurelog.feature.collections.ui.screens.addEditLodging

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.desarrollodroide.adventurelog.core.model.ChinaLodgingTypeLabels
import com.desarrollodroide.adventurelog.core.model.Lodging
import com.desarrollodroide.adventurelog.feature.collections.localizeCollectionMessage
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsDateTimePickerField
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsErrorCard
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsFilterPill
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsFormActionBar
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsFormTopBar
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsLoadingBox
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsSectionCard
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsTextField
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsThemeHost
import com.desarrollodroide.adventurelog.feature.collections.ui.components.PublicSwitchRow
import com.desarrollodroide.adventurelog.feature.collections.ui.components.rememberCollectionsDiscardGuard
import com.desarrollodroide.adventurelog.feature.collections.viewmodel.AddEditLodgingViewModel
import com.desarrollodroide.adventurelog.feature.collections.viewmodel.LodgingTypes
import com.desarrollodroide.adventurelog.feature.ui.components.ContentColumn
import com.desarrollodroide.adventurelog.feature.ui.components.FloatingBottomBarSnackbarHost
import com.desarrollodroide.adventurelog.feature.ui.components.HideShellChrome
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import org.koin.compose.viewmodel.koinViewModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SnackbarHostState
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.BankCards
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 新建 / 编辑住宿页（纯 Miuix 0.9.4 实现，完整保留本地同步草稿与人民币 CNY 币种锁定）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditLodgingScreen(
    collectionId: String,
    existingLodging: Lodging?,
    onDone: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AddEditLodgingViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val formKey = collectionId to existingLodging?.id
    // 本地同步草稿，防快速输入 / 中文输入法光标回跳
    var draft by remember(formKey, state.isLoading) { mutableStateOf(state) }
    var stayOpen by remember { mutableStateOf(true) }
    var chinaExtExpanded by remember(formKey, state.isLoading) {
        mutableStateOf(existingLodging == null || draft.hasChinaExtFields())
    }

    LaunchedEffect(collectionId, existingLodging?.id) { viewModel.load(collectionId, existingLodging?.id) }
    HideShellChrome()

    LaunchedEffect(state.saved) { if (state.saved) onDone() }
    LaunchedEffect(state.error) {
        state.error?.let {
            snackbarHostState.showSnackbar(localizeCollectionMessage(it))
            viewModel.clearError()
        }
    }

    CollectionsThemeHost {
        val colors = MiuixTheme.colorScheme
        Scaffold(
            modifier = modifier.fillMaxSize(),
            snackbarHost = { FloatingBottomBarSnackbarHost(
                state = snackbarHostState,
                bottomBarClearance = 16.dp,
            ) },
            containerColor = colors.surface,
            contentWindowInsets = WindowInsets(0),
        ) {
            val leave = rememberCollectionsDiscardGuard(
                hasChanges = !state.isLoading && viewModel.hasChanges(draft),
                thing = "住宿",
                isEditing = existingLodging != null,
                onLeave = onCancel,
            )

            if (state.isLoading || state.loadError != null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (state.loadError == null) {
                        CollectionsLoadingBox(message = "正在加载住宿信息…")
                    } else {
                        CollectionsErrorCard(
                            message = state.loadError!!,
                            onRetry = { viewModel.retryLoad(collectionId) },
                            onCancel = onCancel,
                        )
                    }
                }
                return@Scaffold
            }

            ContentColumn {
                Column(Modifier.fillMaxSize()) {
                    CollectionsFormTopBar(
                        title = if (existingLodging == null) "新建住宿" else "编辑住宿",
                        onClose = leave,
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CollectionsSectionCard(
                            inset = 0.dp,
                            title = "住宿信息",
                            icon = ChinaIcons.Home,
                            expanded = stayOpen,
                            onExpandedChange = { stayOpen = it },
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                CollectionsTextField(
                                    value = draft.name,
                                    onValueChange = { draft = draft.copy(name = it) },
                                    label = "酒店 / 住宿名称",
                                    leadingIcon = ChinaIcons.Edit,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                Text(
                                    text = "住宿类型",
                                    style = MiuixTheme.textStyles.footnote1,
                                    fontWeight = FontWeight.Medium,
                                    color = colors.onSurfaceVariantSummary,
                                )

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    LodgingTypes.forEach { type ->
                                        val selected = draft.type == type
                                        CollectionsFilterPill(
                                            label = ChinaLodgingTypeLabels.labelFor(type),
                                            selected = selected,
                                            leadingIcon = if (selected) ChinaIcons.Check else null,
                                            onClick = { draft = draft.copy(type = type) },
                                        )
                                    }
                                }

                                CollectionsDateTimePickerField(
                                    label = "入住（24 小时制）",
                                    value = draft.checkIn,
                                    onValueChange = { draft = draft.copy(checkIn = it) },
                                    withTime = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                CollectionsDateTimePickerField(
                                    label = "退房（24 小时制）",
                                    value = draft.checkOut,
                                    onValueChange = { draft = draft.copy(checkOut = it) },
                                    earliest = draft.checkIn.takeIf { it.isNotBlank() },
                                    withTime = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                CollectionsTextField(
                                    value = draft.location,
                                    onValueChange = { draft = draft.copy(location = it) },
                                    label = "地址 / 位置",
                                    leadingIcon = ChinaIcons.Location,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                CollectionsTextField(
                                    value = draft.reservationNumber,
                                    onValueChange = { draft = draft.copy(reservationNumber = it) },
                                    label = "订单 / 预订号",
                                    leadingIcon = ChinaIcons.Notes,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                // 币种锁定 CNY
                                CollectionsTextField(
                                    value = draft.price,
                                    onValueChange = { draft = draft.copy(price = it) },
                                    label = "价格 (CNY)",
                                    leadingIcon = MiuixIcons.BankCards,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                CollectionsTextField(
                                    value = draft.link,
                                    onValueChange = { draft = draft.copy(link = it) },
                                    label = "预订链接（可选）",
                                    leadingIcon = ChinaIcons.Link,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }

                        // ── F2 国内住宿渐进式扩展字段（严禁出现身份证/护照号输入框） ──
                        Card(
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
                                        Text(
                                            text = "国内住宿扩展信息",
                                            style = MiuixTheme.textStyles.body1,
                                            fontWeight = FontWeight.SemiBold,
                                            color = colors.onSurfaceContainer,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "房型、前台电话、附近地铁车站与预订渠道",
                                            style = MiuixTheme.textStyles.footnote1,
                                            color = colors.onSurfaceContainerVariant,
                                        )
                                    }
                                    Text(
                                        text = if (chinaExtExpanded) "收起" else "展开填写",
                                        style = MiuixTheme.textStyles.footnote1,
                                        fontWeight = FontWeight.Medium,
                                        color = colors.primary,
                                    )
                                }

                                AnimatedVisibility(visible = chinaExtExpanded) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        CollectionsTextField(
                                            value = draft.roomType,
                                            onValueChange = { draft = draft.copy(roomType = it) },
                                            label = "房型（如 大床房含双早）",
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        CollectionsTextField(
                                            value = draft.phone,
                                            onValueChange = { draft = draft.copy(phone = it) },
                                            label = "联系电话（如 0877-0000000）",
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        CollectionsTextField(
                                            value = draft.nearbyTransit,
                                            onValueChange = { draft = draft.copy(nearbyTransit = it) },
                                            label = "附近地铁 / 车站（如 距地铁1号线步行5分钟）",
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        CollectionsTextField(
                                            value = draft.bookingChannelNote,
                                            onValueChange = { draft = draft.copy(bookingChannelNote = it) },
                                            label = "预订渠道备注（如 携程预订，14:00后入住；勿填证件号）",
                                            singleLine = false,
                                            maxLines = 3,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                        }

                        CollectionsTextField(
                            value = draft.description,
                            onValueChange = { draft = draft.copy(description = it) },
                            label = "补充笔记",
                            leadingIcon = ChinaIcons.Notes,
                            singleLine = false,
                            minLines = 4,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 18.dp,
                            insideMargin = PaddingValues(0.dp),
                        ) {
                            PublicSwitchRow(
                                title = "公开",
                                checked = draft.isPublic,
                                onCheckedChange = { draft = draft.copy(isPublic = it) },
                            )
                        }
                    }

                    CollectionsFormActionBar(
                        onClick = { viewModel.save(collectionId, draft) },
                        text = if (state.isSaving) "保存中…" else "保存",
                        enabled = draft.name.isNotBlank() && !state.isSaving,
                        onCancel = leave,
                    )
                }
            }
        }
    }
}
