package com.desarrollodroide.adventurelog.feature.home.ui.components

import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScope
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.desarrollodroide.adventurelog.feature.home.ui.navigation.CurrentScreen
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons

/**
 * The app's five places to be, always visible.
 *
 * This replaced a navigation drawer. Every switch used to cost two gestures - open the drawer,
 * then aim - starting from the top-left corner, the hardest one to reach one-handed; in an app
 * built around hopping between the list, the map and a collection, that adds up.
 *
 * Five is the ceiling for a bar like this, which is why World is a hub rather than a leaf:
 * countries, regions and cities live under it instead of each claiming a slot.
 *
 * These are supplied as navigation-suite items rather than drawn as a bar, so the same five
 * destinations become a bottom bar on a phone and a rail down the side on a tablet - where a bar
 * pinned to the bottom edge of a large screen is a long way from where the hands are.
 */
fun NavigationSuiteScope.homeNavigationItems(
    current: CurrentScreen,
    onSelect: (CurrentScreen) -> Unit
) {
    Destination.entries.forEach { destination ->
        val selected = destination.screen == current

        item(
            selected = selected,
            onClick = { onSelect(destination.screen) },
            icon = {
                Icon(
                    imageVector = if (selected) destination.selectedIcon else destination.icon,
                    contentDescription = null
                )
            },
            label = { Text(destination.label) }
        )
    }
}

/** The same five destinations as rail items, for the scaffold that also carries a primary action. */
@Composable
fun HomeRailItems(
    current: CurrentScreen,
    navigationSuiteType: NavigationSuiteType,
    onSelect: (CurrentScreen) -> Unit
) {
    Destination.entries.forEach { destination ->
        val selected = destination.screen == current
        NavigationSuiteItem(
            selected = selected,
            onClick = { onSelect(destination.screen) },
            icon = {
                Icon(
                    imageVector = if (selected) destination.selectedIcon else destination.icon,
                    contentDescription = null
                )
            },
            label = { Text(destination.label) },
            navigationSuiteType = navigationSuiteType
        )
    }
}

internal enum class Destination(
    val screen: CurrentScreen,
    val label: String,
    private val iconProvider: () -> ImageVector,
    private val selectedIconProvider: () -> ImageVector = iconProvider,
) {
    HOME(CurrentScreen.HOME, "首页", { ChinaIcons.Home }),
    PLACES(CurrentScreen.PLACES, "地点", { ChinaIcons.Location }),
    COLLECTIONS(
        CurrentScreen.COLLECTIONS,
        "行程",
        { ChinaIcons.Folder },
        { ChinaIcons.FolderFill },
    ),
    MAP(CurrentScreen.MAP, "地图", { ChinaIcons.Map }),
    WORLD(CurrentScreen.TRAVEL, "足迹", { ChinaIcons.World });

    val icon: ImageVector get() = iconProvider()
    val selectedIcon: ImageVector get() = selectedIconProvider()
}
