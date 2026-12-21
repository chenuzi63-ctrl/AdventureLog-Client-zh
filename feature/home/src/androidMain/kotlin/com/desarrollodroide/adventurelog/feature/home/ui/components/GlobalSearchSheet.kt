package com.desarrollodroide.adventurelog.feature.home.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.desarrollodroide.adventurelog.core.model.SearchHit
import com.desarrollodroide.adventurelog.core.model.searchTypeIcon
import com.desarrollodroide.adventurelog.core.model.searchTypeLabel
import com.desarrollodroide.adventurelog.feature.home.viewmodel.GlobalSearchViewModel
import com.desarrollodroide.adventurelog.feature.ui.components.TopLevelBottomSheet
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import kotlinx.coroutines.delay
import org.koin.compose.viewmodel.koinViewModel
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TextFieldDefaults
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Search across everything the account holds.
 *
 * Each list on this app searches only itself, which is fine when you know where a thing lives and
 * useless when you do not - and the web has had one box for all of it in the navigation bar the
 * whole time. Results arrive ranked and mixed, so they are shown that way rather than sorted into
 * boxes the user would have to look through in turn.
 *
 * 纯 Miuix 0.9.4：宿主为公共 [TopLevelBottomSheet]，弹层与调光都位于主壳悬浮底栏之上。
 */
@Composable
fun GlobalSearchSheet(
    onOpenLocation: (String) -> Unit,
    onOpenCollection: (String, String) -> Unit,
    onDismiss: () -> Unit,
    show: Boolean = true,
) {
    val viewModel = koinViewModel<GlobalSearchViewModel>()
    val state by viewModel.state.collectAsStateWithLifecycle()

    // The ViewModel belongs to the shell and outlives the sheet, so every way of closing it - a
    // result, the scrim, a drag, back - starts the next search from nothing instead of reopening
    // on the last one.
    DisposableEffect(viewModel) {
        onDispose { viewModel.clear() }
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(show) {
        if (show) {
            // The host composes its window first; asking before that finds nothing to focus.
            delay(120)
            runCatching { focus.requestFocus() }
        }
    }

    WithShellMiuixTheme {
        TopLevelBottomSheet(
            show = show,
            title = "全局搜索",
            onDismissRequest = onDismiss,
            insideMargin = DpSize(16.dp, 0.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp)) {
                GlobalSearchField(
                    query = state.query,
                    onQueryChange = viewModel::onQueryChange,
                    modifier = Modifier.focusRequester(focus),
                )

                Spacer(Modifier.height(8.dp))

                when {
                    state.error != null -> Message(state.error.orEmpty(), icon = ChinaIcons.Info)

                    state.tooShort -> Message("请继续输入（至少 2 个字符）。")

                    state.isSearching && state.hits.isEmpty() -> Box(
                        modifier = Modifier.fillMaxWidth().padding(40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(size = 28.dp)
                    }

                    state.hasSearched && state.hits.isEmpty() -> Message(
                        "未找到与“${state.query.trim()}”匹配的内容。",
                        icon = ChinaIcons.Search,
                    )

                    state.hits.isEmpty() -> Message(
                        "地点、行程、城市——输入任意名称即可搜索。",
                        icon = ChinaIcons.Search,
                    )

                    // One block: the results arrive ranked and mixed, and read as one list.
                    else -> LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val hits = state.hits
                        itemsIndexed(hits, key = { _, it -> "${it.type}-${it.id}" }) { _, hit ->
                            HitRow(
                                hit = hit,
                                onClick = {
                                    when (hit.type) {
                                        SearchHit.LOCATION -> {
                                            onDismiss()
                                            onOpenLocation(hit.id)
                                        }

                                        SearchHit.COLLECTION -> {
                                            onDismiss()
                                            onOpenCollection(hit.id, hit.title)
                                        }

                                        // Everything else - a city, a country, a note inside a
                                        // collection - has no screen of its own here yet, so the row
                                        // says what it found and does not pretend to open it.
                                        else -> Unit
                                    }
                                },
                            )
                        }
                        item { Spacer(Modifier.height(24.dp)) }
                    }
                }
            }
        }
    }
}

/** 搜索输入框：本地草稿与在途队列防回弹，中文输入法组合态下光标不回跳。 */
@Composable
private fun GlobalSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var fieldValue by remember {
        mutableStateOf(TextFieldValue(text = query, selection = TextRange(query.length)))
    }
    val pendingSent = remember { ArrayDeque<String>() }

    LaunchedEffect(query) {
        if (query == fieldValue.text) {
            pendingSent.clear()
        } else {
            val echoIndex = pendingSent.indexOf(query)
            if (echoIndex >= 0) {
                repeat(echoIndex + 1) { pendingSent.removeFirst() }
            } else {
                pendingSent.clear()
                fieldValue = TextFieldValue(text = query, selection = TextRange(query.length))
            }
        }
    }

    val colors = MiuixTheme.colorScheme
    TextField(
        value = fieldValue,
        onValueChange = { incoming ->
            val textChanged = incoming.text != fieldValue.text
            fieldValue = incoming
            if (textChanged) {
                if (pendingSent.size >= 32) pendingSent.removeFirst()
                pendingSent.addLast(incoming.text)
                onQueryChange(incoming.text)
            }
        },
        label = "全局搜索",
        useLabelAsPlaceholder = true,
        singleLine = true,
        maxLines = 1,
        cornerRadius = 16.dp,
        insideMargin = DpSize(12.dp, 12.dp),
        colors = TextFieldDefaults.textFieldColors(backgroundColor = colors.surfaceContainer),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(),
        leadingIcon = {
            Icon(
                imageVector = ChinaIcons.Search,
                contentDescription = null,
                tint = colors.onSurfaceVariantActions,
                modifier = Modifier.padding(start = 12.dp, end = 6.dp).size(20.dp),
            )
        },
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun HitRow(hit: SearchHit, onClick: () -> Unit) {
    val openable = hit.type == SearchHit.LOCATION || hit.type == SearchHit.COLLECTION
    val colors = MiuixTheme.colorScheme
    val supporting = listOf(searchTypeLabel(hit.type), hit.subtitle)
        .filter { it.isNotBlank() }
        .distinct()
        .joinToString(" · ")

    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(0.dp),
        colors = CardDefaults.defaultColors(color = colors.surfaceContainerHigh),
    ) {
        Row(
            Modifier
                // A hit with nowhere to go is not a button: no ripple, nothing for TalkBack to press.
                .then(if (openable) Modifier.clickable(onClick = onClick) else Modifier)
                .heightIn(min = 64.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // The kind of thing it is, as the emoji the web uses, on the row's tinted square.
            Box(
                Modifier
                    .size(40.dp)
                    .squircleBackground(
                        color = if (openable) colors.secondaryContainer else colors.surfaceContainerHighest,
                        cornerRadius = 12.dp,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = searchTypeIcon(hit.type), style = MiuixTheme.textStyles.body1)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    hit.title,
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurfaceContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (supporting.isNotEmpty()) {
                    Text(
                        supporting,
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (openable) {
                Icon(
                    imageVector = ChinaIcons.ChevronForward,
                    contentDescription = null,
                    tint = colors.onSurfaceVariantActions,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

/** A line of guidance, with a badge when it is a state of its own (nothing yet, nothing found, offline). */
@Composable
private fun Message(text: String, icon: ImageVector? = null) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .squircleBackground(color = colors.secondaryContainer, cornerRadius = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.onSecondaryContainer,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
        Text(
            text = text,
            style = MiuixTheme.textStyles.body2,
            color = colors.onSurfaceVariantSummary,
            textAlign = TextAlign.Center,
        )
    }
}
