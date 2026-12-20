package com.desarrollodroide.adventurelog.feature.locations.ui.screens.locationsList

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.core.model.Category
import com.desarrollodroide.adventurelog.feature.locations.localizeLocationMessage
import com.desarrollodroide.adventurelog.feature.locations.localizedCategoryDisplayName
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsEmojiBadge
import com.desarrollodroide.adventurelog.feature.locations.viewmodel.LocationsViewModel.CategoriesState
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelBottomSheet
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 分类多选底部面板（纯 Miuix 0.9.4 `TopLevelBottomSheet` + `Card` + `Checkbox`）。
 */
@Composable
internal fun PlacesCategorySheet(
    categoriesState: CategoriesState,
    selected: List<String>,
    onChange: (List<String>) -> Unit,
    onManage: () -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    show: Boolean = true,
) {
    val colors = MiuixTheme.colorScheme
    TopLevelBottomSheet(
        show = show,
        title = "分类",
        endAction = if (selected.isNotEmpty()) {
            {
                TextButton(
                    text = "清除",
                    onClick = { onChange(emptyList()) },
                    minHeight = 32.dp,
                    insideMargin = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        } else null,
        onDismissRequest = onDismiss,
        insideMargin = DpSize(16.dp, 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = categorySummary(categoriesState, selected),
                style = MiuixTheme.textStyles.footnote1,
                color = if (selected.isEmpty()) colors.onSurfaceVariantSummary else colors.primary,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
            ) {
                when (categoriesState) {
                    is CategoriesState.Loading -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(size = 28.dp)
                    }

                    is CategoriesState.Error -> Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
                    ) {
                        Text(
                            text = localizeLocationMessage(categoriesState.message),
                            style = MiuixTheme.textStyles.body2,
                            color = colors.error,
                            textAlign = TextAlign.Center,
                        )
                        Button(onClick = onRetry) {
                            Icon(
                                imageVector = ChinaIcons.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(text = "重试", style = MiuixTheme.textStyles.button)
                        }
                    }

                    is CategoriesState.Success -> {
                        val categories = categoriesState.categories
                        if (categories.isEmpty()) {
                            Text(
                                text = "暂无分类",
                                style = MiuixTheme.textStyles.body2,
                                color = colors.onSurfaceVariantSummary,
                                modifier = Modifier.padding(vertical = 20.dp, horizontal = 4.dp),
                            )
                        } else {
                            Card(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                                    itemsIndexed(categories, key = { _, it -> it.id }) { index, category ->
                                        if (index > 0) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(start = 68.dp, end = 16.dp),
                                                color = colors.dividerLine.copy(alpha = 0.45f),
                                            )
                                        }
                                        val on = category.name in selected
                                        CategoryToggleRow(
                                            category = category,
                                            on = on,
                                            onToggle = {
                                                onChange(
                                                    if (on) selected - category.name else selected + category.name,
                                                )
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick = onManage,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = ChinaIcons.Tune,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(text = "管理", style = MiuixTheme.textStyles.button)
                }
                TextButton(
                    text = "完成",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

@Composable
private fun CategoryToggleRow(
    category: Category,
    on: Boolean,
    onToggle: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val places = category.numAdventures.toIntOrNull() ?: 0
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = on, onValueChange = { onToggle() }, role = Role.Checkbox)
            .heightIn(min = 64.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LocationsEmojiBadge(
            emoji = category.icon.ifBlank { "📁" },
            size = 42.dp,
            containerColor = if (on) colors.primaryContainer else colors.surfaceContainerHigh,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = localizedCategoryDisplayName(category.displayName),
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.Medium,
                color = colors.onSurfaceContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$places 个地点",
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
            )
        }
        Checkbox(
            state = if (on) ToggleableState.On else ToggleableState.Off,
            onClick = null,
        )
    }
}

/** 分类选择摘要。 */
internal fun categorySummary(state: CategoriesState, selected: List<String>): String {
    if (selected.isEmpty()) return "全部分类"
    val chosen = (state as? CategoriesState.Success)?.categories?.filter { it.name in selected }.orEmpty()
    val places = chosen.sumOf { it.numAdventures.toIntOrNull() ?: 0 }
    val head = if (selected.size == 1) {
        chosen.firstOrNull()?.displayName?.let(::localizedCategoryDisplayName) ?: "已选 1 项"
    } else {
        "已选 ${selected.size} 项"
    }
    return if (chosen.isEmpty()) head else "$head · $places 个地点"
}
