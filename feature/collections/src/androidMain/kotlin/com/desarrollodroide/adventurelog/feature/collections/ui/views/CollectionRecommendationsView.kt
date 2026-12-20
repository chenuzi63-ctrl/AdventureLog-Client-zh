package com.desarrollodroide.adventurelog.feature.collections.ui.views

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.desarrollodroide.adventurelog.core.model.Location
import com.desarrollodroide.adventurelog.core.model.Recommendation
import com.desarrollodroide.adventurelog.core.model.RecommendationCategory
import com.desarrollodroide.adventurelog.feature.collections.localizeCollectionMessage
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsFilterPill
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsIconBadge
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionsTextField
import com.desarrollodroide.adventurelog.feature.collections.viewmodel.RecommendationsUiState
import com.desarrollodroide.adventurelog.feature.ui.components.bleedHorizontally
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import com.desarrollodroide.adventurelog.feature.ui.theme.AdventureType
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.squircle.squircleBackground
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 探索行程周边地点视图（纯 Miuix 0.9.4 实现）。
 */
@Composable
fun CollectionRecommendationsView(
    state: RecommendationsUiState,
    anchors: List<Location>,
    onAnchorSelected: (String?) -> Unit,
    onQueryChanged: (String) -> Unit,
    onCategorySelected: (RecommendationCategory) -> Unit,
    onRadiusSelected: (Int) -> Unit,
    onSearch: () -> Unit,
    onAdd: (Recommendation) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SearchCard(
            state = state,
            anchors = anchors,
            onAnchorSelected = onAnchorSelected,
            onQueryChanged = onQueryChanged,
            onCategorySelected = onCategorySelected,
            onRadiusSelected = onRadiusSelected,
            onSearch = onSearch,
        )

        state.errorMessage?.let { message ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp,
                colors = CardDefaults.defaultColors(
                    color = colors.errorContainer,
                    contentColor = colors.onErrorContainer,
                ),
                insideMargin = PaddingValues(16.dp),
            ) {
                Text(
                    text = localizeCollectionMessage(message),
                    style = MiuixTheme.textStyles.body2,
                    color = colors.onErrorContainer,
                )
            }
        }

        when {
            state.isSearching -> RecommendationCard {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(size = 28.dp)
                }
            }

            state.results.isNotEmpty() -> state.results.forEach { recommendation ->
                ResultCard(
                    recommendation = recommendation,
                    isAdded = recommendation.id in state.added,
                    isAdding = state.addingId == recommendation.id,
                    onAdd = { onAdd(recommendation) },
                )
            }

            state.errorMessage == null -> EmptyResults(hasSearched = state.hasSearched)
        }
    }
}

@Composable
private fun SearchCard(
    state: RecommendationsUiState,
    anchors: List<Location>,
    onAnchorSelected: (String?) -> Unit,
    onQueryChanged: (String) -> Unit,
    onCategorySelected: (RecommendationCategory) -> Unit,
    onRadiusSelected: (Int) -> Unit,
    onSearch: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    RecommendationCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "探索周边地点",
                style = AdventureType.display(26.sp).copy(lineHeight = 32.sp),
                color = colors.onSurfaceContainer,
            )

            if (anchors.isNotEmpty()) {
                Text(
                    text = "四周看看",
                    style = MiuixTheme.textStyles.footnote1,
                    color = colors.onSurfaceVariantSummary,
                )
                Row(
                    modifier = Modifier
                        .bleedHorizontally(18.dp)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    anchors.forEach { place ->
                        val selected = state.anchorLocationId == place.id
                        CollectionsFilterPill(
                            label = place.name,
                            selected = selected,
                            leadingIcon = if (selected) ChinaIcons.Check else null,
                            onClick = { onAnchorSelected(if (selected) null else place.id) },
                        )
                    }
                }
            }

            CollectionsTextField(
                value = state.query,
                onValueChange = onQueryChanged,
                label = if (anchors.isEmpty()) "搜索中心（城市、地址或地标）" else "或输入其他位置（城市、地址或地标）",
                leadingIcon = ChinaIcons.Search,
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = "想找什么",
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
            )
            Row(
                modifier = Modifier
                    .bleedHorizontally(18.dp)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RecommendationCategory.entries.forEach { category ->
                    val selected = state.category == category
                    CollectionsFilterPill(
                        label = category.label,
                        selected = selected,
                        leadingIcon = if (selected) ChinaIcons.Check else null,
                        onClick = { onCategorySelected(category) },
                    )
                }
            }

            Text(
                text = "搜索半径",
                style = MiuixTheme.textStyles.footnote1,
                color = colors.onSurfaceVariantSummary,
            )
            Row(
                modifier = Modifier
                    .bleedHorizontally(18.dp)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Radii.forEach { metres ->
                    val selected = state.radiusMetres == metres
                    CollectionsFilterPill(
                        label = radiusLabel(metres),
                        selected = selected,
                        leadingIcon = if (selected) ChinaIcons.Check else null,
                        onClick = { onRadiusSelected(metres) },
                    )
                }
            }

            Button(
                onClick = onSearch,
                enabled = !state.isSearching,
                colors = ButtonDefaults.buttonColorsPrimary(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
            ) {
                Icon(
                    imageVector = ChinaIcons.Search,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "搜索",
                    style = MiuixTheme.textStyles.button,
                    color = colors.onPrimary,
                )
            }
        }
    }
}

@Composable
private fun ResultCard(
    recommendation: Recommendation,
    isAdded: Boolean,
    isAdding: Boolean,
    onAdd: () -> Unit,
) {
    val colors = MiuixTheme.colorScheme
    RecommendationCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = !isAdded && !isAdding, onClick = onAdd)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = recommendation.name,
                    style = MiuixTheme.textStyles.body1,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceContainer,
                )
                val where = listOfNotNull(
                    recommendation.primaryType?.replace('_', ' '),
                    recommendation.distanceKm?.let { distanceLabel(it) },
                ).joinToString(" · ")
                if (where.isNotBlank()) {
                    Text(
                        text = where,
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
                recommendation.address?.let {
                    Text(
                        text = it,
                        style = MiuixTheme.textStyles.footnote1,
                        color = colors.onSurfaceVariantSummary,
                    )
                }
            }

            when {
                isAdding -> CircularProgressIndicator(size = 24.dp)
                isAdded -> Icon(
                    imageVector = ChinaIcons.Check,
                    contentDescription = "已添加",
                    tint = colors.primary,
                    modifier = Modifier.size(22.dp),
                )
                else -> Text(
                    text = "添加",
                    style = MiuixTheme.textStyles.footnote1,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onPrimaryContainer,
                    modifier = Modifier
                        .clip(CircleShape)
                        .squircleBackground(color = colors.primaryContainer, cornerRadius = 16.dp)
                        .padding(horizontal = 14.dp, vertical = 7.dp),
                )
            }
        }
    }
}

@Composable
private fun EmptyResults(hasSearched: Boolean) {
    val colors = MiuixTheme.colorScheme
    RecommendationCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            CollectionsIconBadge(
                icon = ChinaIcons.Search,
                size = 56.dp,
                iconSize = 28.dp,
                cornerRadius = 18.dp,
            )
            Text(
                text = if (hasSearched) "附近未找到相关地点" else "还没有开始搜索",
                style = MiuixTheme.textStyles.title4,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurfaceContainer,
                textAlign = TextAlign.Center,
            )
            Text(
                text = if (hasSearched) {
                    "试试扩大搜索半径，或换一种地点类型。"
                } else {
                    "选择行程中的某个地点，或直接输入地名开始搜索。"
                },
                style = MiuixTheme.textStyles.body2,
                textAlign = TextAlign.Center,
                color = colors.onSurfaceVariantSummary,
            )
        }
    }
}

@Composable
private fun RecommendationCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 20.dp,
        insideMargin = PaddingValues(0.dp),
    ) {
        content()
    }
}

private val Radii = listOf(1000, 2000, 5000, 10000, 25000)

private fun radiusLabel(metres: Int): String =
    if (metres < 1000) "$metres 米" else "${metres / 1000} 公里"

private fun distanceLabel(km: Double): String {
    if (km < 1.0) {
        val metres = (km * 1000).toInt()
        return "距离 $metres 米"
    }
    val whole = km.toInt()
    val tenths = ((km - whole) * 10).toInt()
    return "距离 $whole.$tenths 公里"
}
