package com.desarrollodroide.adventurelog.feature.home.ui.screen

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.desarrollodroide.adventurelog.feature.world.ui.screen.WorldScreen

/**
 * The World tab: the F3 footprint centre.
 *
 * It used to be a country list with a country-detail pane beside it on a tablet. The footprint
 * centre has no country list and nothing ever opened that pane, so the unreachable country-detail
 * route (and its screen, view model and DI entry) is gone and the tab is the one screen.
 */
@Composable
fun WorldPane(
    onMapClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    WorldScreen(
        onMapClick = onMapClick,
        modifier = modifier,
    )
}
