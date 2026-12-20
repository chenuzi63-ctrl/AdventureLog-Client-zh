package com.desarrollodroide.adventurelog.feature.locations.ui.components.categories

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelDialog
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 分类管理底部面板（纯 Miuix 0.9.4 `TopLevelBottomSheet` + `TopLevelDialog`）。
 */
@Composable
fun ManageCategoriesDialog(
    categoriesState: CategoriesState,
    onDismiss: () -> Unit,
    onAddCategory: (name: String, icon: String) -> Unit,
    onEditCategory: (categoryId: String, name: String, icon: String) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onRetryLoadCategories: () -> Unit,
    show: Boolean = true,
) {
    var showAddCategorySheet by remember { mutableStateOf(false) }
    var categoryToDelete by remember { mutableStateOf<Category?>(null) }
    var categoryToEdit by remember { mutableStateOf<Category?>(null) }
    val colors = MiuixTheme.colorScheme

    TopLevelBottomSheet(
        show = show,
        title = "管理分类",
        onDismissRequest = onDismiss,
        insideMargin = DpSize(16.dp, 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            (categoriesState as? CategoriesState.Success)?.categories?.let { categories ->
                val places = categories.sumOf { it.numAdventures.toIntOrNull() ?: 0 }
                Text(
                    text = "${categories.size} 个分类 · $places 个地点",
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp),
            ) {
                when (categoriesState) {
                    is CategoriesState.Loading -> CenteredBox {
                        CircularProgressIndicator(size = 28.dp)
                    }

                    is CategoriesState.Error -> CenteredBox {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = localizeLocationMessage(categoriesState.message),
                                style = MiuixTheme.textStyles.body2,
                                color = colors.error,
                                textAlign = TextAlign.Center,
                            )
                            Button(onClick = onRetryLoadCategories) {
                                Icon(
                                    imageVector = ChinaIcons.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(text = "重试", style = MiuixTheme.textStyles.button)
                            }
                        }
                    }

                    is CategoriesState.Success -> if (categoriesState.categories.isEmpty()) {
                        CenteredBox {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                LocationsEmojiBadge(emoji = "🗂️", size = 64.dp)
                                Text(
                                    text = "暂无分类",
                                    style = MiuixTheme.textStyles.body1,
                                    color = colors.onSurfaceVariantSummary,
                                )
                            }
                        }
                    } else {
                        val categories = categoriesState.categories
                        Card(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
                            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                                itemsIndexed(categories, key = { _, it -> it.id }) { index, category ->
                                    if (index > 0) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 68.dp, end = 16.dp),
                                            color = colors.dividerLine.copy(alpha = 0.45f),
                                        )
                                    }
                                    CategoryRow(
                                        category = category,
                                        onEdit = { categoryToEdit = category },
                                        onDelete = { categoryToDelete = category },
                                        modifier = Modifier.animateItem(),
                                    )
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
                TextButton(
                    text = "关闭",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                Button(
                    onClick = { showAddCategorySheet = true },
                    enabled = categoriesState is CategoriesState.Success,
                    colors = ButtonDefaults.buttonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = ChinaIcons.Add,
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "新建分类",
                        style = MiuixTheme.textStyles.button,
                        color = colors.onPrimary,
                    )
                }
            }
        }
    }

    AddEditCategorySheet(
        show = showAddCategorySheet,
        category = null,
        onDismiss = { showAddCategorySheet = false },
        onSave = { name, icon ->
            onAddCategory(name, icon)
            showAddCategorySheet = false
        },
    )

    val editing = categoryToEdit
    AddEditCategorySheet(
        show = editing != null,
        category = editing,
        onDismiss = { categoryToEdit = null },
        onSave = { name, icon ->
            editing?.let { onEditCategory(it.id, name, icon) }
            categoryToEdit = null
        },
    )

    val deleting = categoryToDelete
    val deletingDisplay = deleting?.displayName?.let(::localizedCategoryDisplayName).orEmpty()
    val deletingPlaces = deleting?.numAdventures?.toIntOrNull() ?: 0
    TopLevelDialog(
        show = deleting != null,
        title = if (deleting != null) "确定删除“$deletingDisplay”吗？" else null,
        summary = if (deletingPlaces > 0) {
            "有 $deletingPlaces 个地点正在使用此分类，删除后无法撤销。"
        } else {
            "暂无地点使用此分类，删除后无法撤销。"
        },
        onDismissRequest = { categoryToDelete = null },
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(
                text = "取消",
                onClick = { categoryToDelete = null },
                modifier = Modifier.weight(1f),
            )
            TextButton(
                text = "删除",
                onClick = {
                    deleting?.let { onDeleteCategory(it.id) }
                    categoryToDelete = null
                },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColors(
                    color = colors.error,
                    textColor = colors.onError,
                ),
            )
        }
    }
}

@Composable
private fun CategoryRow(
    category: Category,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val places = category.numAdventures.toIntOrNull() ?: 0
    val displayName = localizedCategoryDisplayName(category.displayName)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "编辑 $displayName", onClick = onEdit)
            .heightIn(min = 66.dp)
            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        LocationsEmojiBadge(
            emoji = category.icon.ifEmpty { "📁" },
            size = 44.dp,
            containerColor = colors.secondaryContainer,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayName,
                style = MiuixTheme.textStyles.body1,
                fontWeight = FontWeight.Medium,
                color = colors.onSurfaceContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (places == 0) "暂未使用" else "$places 个地点",
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
            )
        }
        Icon(
            imageVector = ChinaIcons.Edit,
            contentDescription = null,
            tint = colors.onSurfaceVariantActions,
            modifier = Modifier.size(18.dp),
        )
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = ChinaIcons.Delete,
                contentDescription = "删除$displayName",
                tint = colors.onSurfaceVariantActions,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

@Composable
private fun CenteredBox(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 160.dp),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
