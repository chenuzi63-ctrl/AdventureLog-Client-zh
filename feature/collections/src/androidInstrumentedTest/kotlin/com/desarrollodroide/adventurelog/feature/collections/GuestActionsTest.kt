package com.desarrollodroide.adventurelog.feature.collections

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import coil3.ImageLoader
import com.desarrollodroide.adventurelog.core.model.UltraSlimCollection
import com.desarrollodroide.adventurelog.feature.collections.ui.components.CollectionActionsSheet
import com.desarrollodroide.adventurelog.feature.ui.di.LocalImageLoader
import org.junit.Test

class GuestActionsTest {

    @Composable
    private fun WithAppLocals(content: @Composable () -> Unit) {
        val context = LocalContext.current
        CompositionLocalProvider(LocalImageLoader provides ImageLoader(context)) { content() }
    }

    private val trip = UltraSlimCollection(
        id = "c1", name = "Peru", description = "", isPublic = false, isArchived = false,
        createdAt = "", updatedAt = "", startDate = null, endDate = null, adventureCount = 1,
        featuredImage = null, link = null, ownerId = "owner-uuid"
    )

    @Composable
    private fun CollectionSheet(isOwner: Boolean, action: (String) -> Unit) = CollectionActionsSheet(
        collection = trip, busyLabel = null, isOwner = isOwner, onDismiss = {},
        onOpen = { action("打开行程") }, onEdit = { action("编辑行程") },
        onShare = { action("分享卡片") }, onArchive = { action("归档") },
        onExportZip = { action("导出 ZIP") }, onDuplicate = { action("复制") },
        onDelete = { action("删除") },
    )

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun guestCanOpenAndShareCardOnly() = runComposeUiTest {
        val actions = mutableListOf<String>()
        setContent { WithAppLocals { CollectionSheet(false) { actions.add(it) } } }
        listOf("编辑行程", "复制", "导出 ZIP", "归档", "删除").forEach {
            onNodeWithText(it).assertDoesNotExist()
        }
        onNodeWithText("打开行程").assertIsDisplayed().performClick()
        onNodeWithText("分享卡片").assertIsDisplayed().performClick()
        runOnIdle { assertEquals(listOf("打开行程", "分享卡片"), actions) }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun ownerActionsDispatchToMatchingCallbacks() = runComposeUiTest {
        val actions = mutableListOf<String>()
        setContent { WithAppLocals { CollectionSheet(true) { actions.add(it) } } }
        val labels = listOf("打开行程", "编辑行程", "分享卡片", "复制", "导出 ZIP", "归档", "删除")
        labels.forEach { onNodeWithText(it).performClick() }
        runOnIdle { assertEquals(labels, actions) }
    }
}
