package com.desarrollodroide.adventurelog.feature.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.dp
import com.desarrollodroide.adventurelog.feature.home.ui.components.Destination
import com.desarrollodroide.adventurelog.feature.home.ui.components.MainToolbarDefaults
import com.desarrollodroide.adventurelog.feature.home.ui.components.ToolbarScrollState
import com.desarrollodroide.adventurelog.feature.home.ui.navigation.CurrentScreen
import com.desarrollodroide.adventurelog.feature.ui.icons.ChinaIcons
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MainToolbarUnitTest {

    @Test
    fun destinationsCoverAllFiveTabsInOrderWithChinaIcons() {
        val entries = Destination.entries
        assertEquals(5, entries.size)
        assertEquals(
            listOf(
                CurrentScreen.HOME to "首页",
                CurrentScreen.PLACES to "地点",
                CurrentScreen.COLLECTIONS to "行程",
                CurrentScreen.MAP to "地图",
                CurrentScreen.TRAVEL to "足迹",
            ),
            entries.map { it.screen to it.label },
        )

        assertEquals(ChinaIcons.Home, Destination.HOME.icon)
        assertEquals(ChinaIcons.Location, Destination.PLACES.icon)
        assertEquals(ChinaIcons.Folder, Destination.COLLECTIONS.icon)
        assertEquals(ChinaIcons.FolderFill, Destination.COLLECTIONS.selectedIcon)
        assertEquals(ChinaIcons.Map, Destination.MAP.icon)
        assertEquals(ChinaIcons.World, Destination.WORLD.icon)
    }

    @Test
    fun destinationRoutesRoundTripThroughCurrentScreen() {
        Destination.entries.forEach { destination ->
            assertEquals(destination.screen, CurrentScreen.fromRoute(destination.screen.route))
        }
    }

    @Test
    fun toolbarWidthAccountsForChromeAndClampsLongLabels() {
        val noSelection = MainToolbarDefaults.toolbarWidth(labelWidth = null)
        val shortSelection = MainToolbarDefaults.toolbarWidth(labelWidth = 28.dp)
        val hugeSelection = MainToolbarDefaults.toolbarWidth(labelWidth = 240.dp)
        val maxExpected = (MainToolbarDefaults.ContentPadding + MainToolbarDefaults.DividerWidth) * 2 +
            MainToolbarDefaults.ItemSize * 4 + MainToolbarDefaults.MaxPillWidth

        assertTrue(shortSelection > noSelection, "Selected pill should expand toolbar width")
        assertEquals(maxExpected, hugeSelection)
    }

    @Test
    fun scrollStateHidesOnDownwardScrollAndResetsOnShow() {
        val state = ToolbarScrollState().apply { limitPx = 180f }

        state.connection.onPostScroll(
            consumed = Offset(0f, -100f),
            available = Offset.Zero,
            source = NestedScrollSource.UserInput,
        )
        assertEquals(100f, state.hiddenPx)

        state.connection.onPostScroll(
            consumed = Offset(0f, -200f),
            available = Offset.Zero,
            source = NestedScrollSource.UserInput,
        )
        assertEquals(180f, state.hiddenPx)

        state.connection.onPostScroll(
            consumed = Offset(0f, 60f),
            available = Offset.Zero,
            source = NestedScrollSource.UserInput,
        )
        assertEquals(120f, state.hiddenPx)

        state.show()
        assertEquals(0f, state.hiddenPx)
    }
}
