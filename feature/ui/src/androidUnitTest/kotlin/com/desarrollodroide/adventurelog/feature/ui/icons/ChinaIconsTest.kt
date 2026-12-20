package com.desarrollodroide.adventurelog.feature.ui.icons

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ChinaIconsTest {

    @Test
    fun allExposedIconsProvideValidVectorDimensions() {
        val icons = listOf(
            ChinaIcons.Add,
            ChinaIcons.AddCircle,
            ChinaIcons.Minus,
            ChinaIcons.Back,
            ChinaIcons.Forward,
            ChinaIcons.ArrowRight,
            ChinaIcons.ArrowUpDown,
            ChinaIcons.ChevronBackward,
            ChinaIcons.ChevronForward,
            ChinaIcons.ExpandLess,
            ChinaIcons.ExpandMore,
            ChinaIcons.Close,
            ChinaIcons.Clear,
            ChinaIcons.Check,
            ChinaIcons.Ok,
            ChinaIcons.Search,
            ChinaIcons.Refresh,
            ChinaIcons.Edit,
            ChinaIcons.Delete,
            ChinaIcons.Logout,
            ChinaIcons.Share,
            ChinaIcons.Copy,
            ChinaIcons.More,
            ChinaIcons.MoreCircle,
            ChinaIcons.Filter,
            ChinaIcons.Sort,
            ChinaIcons.Pin,
            ChinaIcons.Unpin,
            ChinaIcons.Link,
            ChinaIcons.Download,
            ChinaIcons.UploadCloud,
            ChinaIcons.Home,
            ChinaIcons.Location,
            ChinaIcons.Map,
            ChinaIcons.Layers,
            ChinaIcons.Folder,
            ChinaIcons.FolderFill,
            ChinaIcons.Calendar,
            ChinaIcons.World,
            ChinaIcons.Timer,
            ChinaIcons.Notes,
            ChinaIcons.Tasks,
            ChinaIcons.Image,
            ChinaIcons.Photos,
            ChinaIcons.Favorites,
            ChinaIcons.FavoritesFill,
            ChinaIcons.Contacts,
            ChinaIcons.Community,
            ChinaIcons.Settings,
            ChinaIcons.Tune,
            ChinaIcons.Theme,
            ChinaIcons.Info,
            ChinaIcons.Help,
            ChinaIcons.Lock,
            ChinaIcons.Unlock,
            ChinaIcons.Show,
            ChinaIcons.Hide,
        )

        icons.forEach { icon ->
            assertTrue(icon.defaultWidth.value > 0f, "Expected positive width for ${icon.name}")
            assertTrue(icon.defaultHeight.value > 0f, "Expected positive height for ${icon.name}")
        }
    }

    @Test
    fun minusAndChevronsUseDedicatedVectorsAndLogoutDiffersFromDelete() {
        assertEquals("ChinaIcons.Minus", ChinaIcons.Minus.name)
        assertEquals("ChinaIcons.ExpandMore", ChinaIcons.ExpandMore.name)
        assertEquals("ChinaIcons.ExpandLess", ChinaIcons.ExpandLess.name)
        assertNotEquals(ChinaIcons.Delete.name, ChinaIcons.Logout.name)
        assertNotEquals(ChinaIcons.Minus.name, ChinaIcons.Logout.name)
    }
}
