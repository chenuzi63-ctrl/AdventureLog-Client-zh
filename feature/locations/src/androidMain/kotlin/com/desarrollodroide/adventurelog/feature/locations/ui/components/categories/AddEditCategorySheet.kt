package com.desarrollodroide.adventurelog.feature.locations.ui.components.categories

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desarrollodroide.adventurelog.core.model.Category
import com.desarrollodroide.adventurelog.feature.locations.localizedCategoryDisplayName
import com.desarrollodroide.adventurelog.feature.locations.ui.components.LocationsTextField
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelBottomSheet
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.squircle.squircleClip
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 常用旅行分类图标，更多表情可展开完整表情选择器。 */
private val SuggestedIcons = listOf("🌍", "🏔️", "🏖️", "🏛️", "🏰", "🌋", "🏕️", "🍜", "🍷", "🎢", "🛍️")

private const val TilesPerRow = 6

/**
 * 新建/编辑分类底部面板（纯 Miuix 0.9.4 `TopLevelBottomSheet` + 本地同步草稿输入框）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEditCategorySheet(
    category: Category?,
    onDismiss: () -> Unit,
    onSave: (name: String, icon: String) -> Unit,
    show: Boolean = true,
) {
    var categoryName by remember(category?.id, show) {
        mutableStateOf(category?.displayName?.let(::localizedCategoryDisplayName) ?: "")
    }
    var selectedIcon by remember(category?.id, show) {
        mutableStateOf(category?.icon?.ifBlank { "🌍" } ?: "🌍")
    }
    var allEmoji by remember(show) { mutableStateOf(false) }

    val save = {
        if (categoryName.isNotBlank()) {
            onSave(categoryName.trim(), selectedIcon)
        }
    }

    TopLevelBottomSheet(
        show = show,
        title = if (category == null) "新建分类" else "编辑分类",
        onDismissRequest = onDismiss,
        insideMargin = DpSize(20.dp, 0.dp),
    ) {
        val focus = LocalFocusManager.current
        val keyboard = LocalSoftwareKeyboardController.current
        val colors = MiuixTheme.colorScheme

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                IconStamp(selectedIcon)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "预览效果",
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                    )
                    ChipPreview(icon = selectedIcon, name = categoryName)
                }
            }

            LocationsTextField(
                value = categoryName,
                onValueChange = { categoryName = it },
                label = "分类名称",
                leadingIcon = ChinaIcons.Folder,
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Sentences,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { save() }),
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "图标",
                    style = MiuixTheme.textStyles.footnote1,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurfaceVariantSummary,
                )
                val icons = (if (selectedIcon in SuggestedIcons) SuggestedIcons else listOf(selectedIcon) + SuggestedIcons)
                    .take(SuggestedIcons.size)
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .selectableGroup(),
                    maxItemsInEachRow = TilesPerRow,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    icons.forEach { icon ->
                        IconTile(
                            selected = icon == selectedIcon,
                            onClick = { selectedIcon = icon },
                        ) {
                            Text(text = icon, fontSize = 21.sp)
                        }
                    }
                    IconTile(
                        selected = allEmoji,
                        onClick = {
                            allEmoji = !allEmoji
                            if (allEmoji) {
                                focus.clearFocus()
                                keyboard?.hide()
                            }
                        },
                        label = if (allEmoji) "收起全部表情" else "展开全部表情",
                        role = Role.Button,
                    ) {
                        Icon(
                            imageVector = if (allEmoji) ChinaIcons.ExpandLess else ChinaIcons.AddCircle,
                            contentDescription = null,
                            tint = if (allEmoji) colors.onPrimaryContainer else colors.onSurfaceVariantActions,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = allEmoji,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                EmojiPicker(
                    modifier = Modifier.fillMaxWidth(),
                    onEmojiSelected = { selectedIcon = it },
                    onDismiss = { allEmoji = false },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TextButton(
                    text = "取消",
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = if (category == null) "创建" else "保存",
                    onClick = save,
                    enabled = categoryName.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

@Composable
private fun IconStamp(icon: String) {
    val turn = remember { Animatable(0f) }
    var first by remember { mutableStateOf(true) }
    LaunchedEffect(icon) {
        if (first) {
            first = false
        } else {
            turn.animateTo(turn.targetValue + 30f, spring(dampingRatio = 0.7f, stiffness = 400f))
        }
    }
    Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { rotationZ = turn.value }
                .squircleBackground(
                    color = MiuixTheme.colorScheme.primaryContainer,
                    cornerRadius = 22.dp,
                ),
        )
        AnimatedContent(
            targetState = icon,
            transitionSpec = {
                (scaleIn(initialScale = 0.5f) + fadeIn()) togetherWith
                    (scaleOut(targetScale = 0.5f) + fadeOut())
            },
            label = "categoryStamp",
        ) { emoji ->
            Text(text = emoji, fontSize = 34.sp)
        }
    }
}

@Composable
private fun ChipPreview(icon: String, name: String) {
    val colors = MiuixTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = colors.secondaryContainer,
        contentColor = colors.onSecondaryContainer,
    ) {
        Text(
            text = "$icon ${name.ifBlank { "分类名称" }}",
            style = MiuixTheme.textStyles.body2,
            fontWeight = FontWeight.Medium,
            color = colors.onSecondaryContainer,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRowScope.IconTile(
    selected: Boolean,
    onClick: () -> Unit,
    label: String? = null,
    role: Role = Role.RadioButton,
    content: @Composable () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    val corner by animateDpAsState(
        targetValue = if (selected) 24.dp else 12.dp,
        label = "iconTileCorner",
    )
    val container by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
        label = "iconTileContainer",
    )
    Box(
        modifier = Modifier
            .weight(1f)
            .aspectRatio(1f)
            .squircleClip(corner)
            .squircleBackground(color = container, cornerRadius = corner)
            .selectable(selected = selected, onClick = onClick, role = role)
            .then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
