package com.desarrollodroide.adventurelog.feature.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathNode
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.basic.ArrowRight
import top.yukonga.miuix.kmp.icon.basic.ArrowUpDown
import top.yukonga.miuix.kmp.icon.basic.Check
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.AddCircle
import top.yukonga.miuix.kmp.icon.extended.Back
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Clear
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.Community
import top.yukonga.miuix.kmp.icon.extended.Contacts
import top.yukonga.miuix.kmp.icon.extended.Copy
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.Edit
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.FavoritesFill
import top.yukonga.miuix.kmp.icon.extended.Filter
import top.yukonga.miuix.kmp.icon.extended.Folder
import top.yukonga.miuix.kmp.icon.extended.FolderFill
import top.yukonga.miuix.kmp.icon.extended.Forward
import top.yukonga.miuix.kmp.icon.extended.Help
import top.yukonga.miuix.kmp.icon.extended.Hide
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.Image
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Layers
import top.yukonga.miuix.kmp.icon.extended.Link
import top.yukonga.miuix.kmp.icon.extended.Location
import top.yukonga.miuix.kmp.icon.extended.Lock
import top.yukonga.miuix.kmp.icon.extended.MapAlbum
import top.yukonga.miuix.kmp.icon.extended.Months
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.icon.extended.MoreCircle
import top.yukonga.miuix.kmp.icon.extended.Notes
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Photos
import top.yukonga.miuix.kmp.icon.extended.Pin
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Remove
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.icon.extended.Send
import top.yukonga.miuix.kmp.icon.extended.Settings
import top.yukonga.miuix.kmp.icon.extended.Share
import top.yukonga.miuix.kmp.icon.extended.Show
import top.yukonga.miuix.kmp.icon.extended.Sort
import top.yukonga.miuix.kmp.icon.extended.Tasks
import top.yukonga.miuix.kmp.icon.extended.Theme
import top.yukonga.miuix.kmp.icon.extended.Timer
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.icon.extended.Unlock
import top.yukonga.miuix.kmp.icon.extended.Unpin
import top.yukonga.miuix.kmp.icon.extended.UploadCloud

/**
 * Minimal icon facade delegating common icons to `miuix-icons` 0.9.4.
 *
 * Isolates downstream feature modules from direct `MiuixIcons` extension imports so upgrading to
 * `miuix-icons-symbol` later only requires updating mappings in this single file.
 */
object ChinaIcons {
    // Navigation & directional
    val Add: ImageVector get() = MiuixIcons.Add
    val AddCircle: ImageVector get() = MiuixIcons.AddCircle
    // miuix-icons 0.9.4 的 Remove 实际为「退出门」图标，此处按 MiuixIcons.Regular.Add 水平笔画绘制标准减号，
    // 保证与地图「+」放大按钮完全对称。
    val Minus: ImageVector get() = minusIcon
    val Back: ImageVector get() = MiuixIcons.Back
    val Forward: ImageVector get() = MiuixIcons.Forward
    val ArrowRight: ImageVector get() = MiuixIcons.Basic.ArrowRight
    val ArrowUpDown: ImageVector get() = MiuixIcons.Basic.ArrowUpDown
    val ChevronBackward: ImageVector get() = MiuixIcons.ChevronBackward
    val ChevronForward: ImageVector get() = MiuixIcons.ChevronForward
    // miuix-icons 0.9.4 的 ExpandMore/ExpandLess 为全屏角框图标（「·」/┘┌），
    // 此处基于 MiuixIcons.Regular.ChevronForward 旋转生成标准 HyperOS 向上/向下小箭头。
    val ExpandLess: ImageVector get() = chevronUpIcon
    val ExpandMore: ImageVector get() = chevronDownIcon
    val Close: ImageVector get() = MiuixIcons.Close
    val Clear: ImageVector get() = MiuixIcons.Clear
    val Check: ImageVector get() = MiuixIcons.Basic.Check
    val Ok: ImageVector get() = MiuixIcons.Ok

    // Common actions
    val Search: ImageVector get() = MiuixIcons.Search
    val Refresh: ImageVector get() = MiuixIcons.Refresh
    val Edit: ImageVector get() = MiuixIcons.Edit
    val Delete: ImageVector get() = MiuixIcons.Delete
    // miuix-icons 0.9.4 的 Remove 对应门框加向右退出箭头，语义精准对应「退出登录」。
    val Logout: ImageVector get() = MiuixIcons.Remove
    val Share: ImageVector get() = MiuixIcons.Share
    val Copy: ImageVector get() = MiuixIcons.Copy
    val More: ImageVector get() = MiuixIcons.More
    val MoreCircle: ImageVector get() = MiuixIcons.MoreCircle
    val Filter: ImageVector get() = MiuixIcons.Filter
    val Sort: ImageVector get() = MiuixIcons.Sort
    val Pin: ImageVector get() = MiuixIcons.Pin
    val Unpin: ImageVector get() = MiuixIcons.Unpin
    val Link: ImageVector get() = MiuixIcons.Link
    val Download: ImageVector get() = MiuixIcons.Download
    val UploadCloud: ImageVector get() = MiuixIcons.UploadCloud

    // Domain & content
    val Home: ImageVector get() = MiuixIcons.Home
    val Location: ImageVector get() = MiuixIcons.Location
    val Map: ImageVector get() = MiuixIcons.MapAlbum
    val Layers: ImageVector get() = MiuixIcons.Layers
    val Folder: ImageVector get() = MiuixIcons.Folder
    val FolderFill: ImageVector get() = MiuixIcons.FolderFill
    val Calendar: ImageVector get() = MiuixIcons.Months
    // miuix-icons 0.9.4 没有地球/指南针/足迹图标；WorldClock 会被渲染成时钟，
    // 改用纸飞机（出行/导航指向）语义的 Send，保持底栏「足迹」Tab 清晰可辨。
    val World: ImageVector get() = MiuixIcons.Send
    val Timer: ImageVector get() = MiuixIcons.Timer
    val Notes: ImageVector get() = MiuixIcons.Notes
    val Tasks: ImageVector get() = MiuixIcons.Tasks
    val Image: ImageVector get() = MiuixIcons.Image
    val Photos: ImageVector get() = MiuixIcons.Photos
    val Favorites: ImageVector get() = MiuixIcons.Favorites
    val FavoritesFill: ImageVector get() = MiuixIcons.FavoritesFill
    val Contacts: ImageVector get() = MiuixIcons.Contacts
    val Community: ImageVector get() = MiuixIcons.Community

    // Settings & security
    val Settings: ImageVector get() = MiuixIcons.Settings
    val Tune: ImageVector get() = MiuixIcons.Tune
    val Theme: ImageVector get() = MiuixIcons.Theme
    val Info: ImageVector get() = MiuixIcons.Info
    val Help: ImageVector get() = MiuixIcons.Help
    val Lock: ImageVector get() = MiuixIcons.Lock
    val Unlock: ImageVector get() = MiuixIcons.Unlock
    val Show: ImageVector get() = MiuixIcons.Show
    val Hide: ImageVector get() = MiuixIcons.Hide

    private val minusIcon: ImageVector by lazy {
        ImageVector.Builder(
            name = "ChinaIcons.Minus",
            defaultWidth = 24.0f.dp,
            defaultHeight = 24.0f.dp,
            viewportWidth = 1168.8f,
            viewportHeight = 1168.8f,
        ).apply {
            group(scaleY = -1.0f, translationY = 1168.8f) {
                addPath(
                    pathData = listOf(
                        PathNode.MoveTo(1043.9f, 629.4f),
                        PathNode.HorizontalTo(124.9f),
                        PathNode.QuadTo(112.9f, 629.4f, 105.4f, 622.4f),
                        PathNode.QuadTo(97.9f, 615.4f, 97.9f, 600.4f),
                        PathNode.VerticalTo(566.4f),
                        PathNode.QuadTo(97.9f, 553.4f, 105.9f, 545.9f),
                        PathNode.QuadTo(113.9f, 538.4f, 124.9f, 538.4f),
                        PathNode.HorizontalTo(1043.9f),
                        PathNode.QuadTo(1056.9f, 538.4f, 1063.9f, 546.4f),
                        PathNode.QuadTo(1070.9f, 554.4f, 1070.9f, 567.4f),
                        PathNode.VerticalTo(601.4f),
                        PathNode.QuadTo(1070.9f, 614.4f, 1063.9f, 621.9f),
                        PathNode.QuadTo(1056.9f, 629.4f, 1043.9f, 629.4f),
                        PathNode.Close,
                    ),
                    fill = SolidColor(Color.Black),
                    fillAlpha = 1f,
                    pathFillType = PathFillType.NonZero,
                )
            }
        }.build()
    }

    private val chevronDownIcon: ImageVector by lazy {
        buildRotatedChevron(name = "ChinaIcons.ExpandMore", degrees = 90f)
    }

    private val chevronUpIcon: ImageVector by lazy {
        buildRotatedChevron(name = "ChinaIcons.ExpandLess", degrees = -90f)
    }

    private fun buildRotatedChevron(name: String, degrees: Float): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.0f.dp,
            defaultHeight = 24.0f.dp,
            viewportWidth = 1207.2f,
            viewportHeight = 1207.2f,
        ).apply {
            group(
                rotate = degrees,
                pivotX = 603.6f,
                pivotY = 603.6f,
            ) {
                group(scaleY = -1.0f, translationY = 1207.2f) {
                    addPath(
                        pathData = listOf(
                            PathNode.MoveTo(362.6f, 1099.6f),
                            PathNode.LineTo(333.6f, 1071.6f),
                            PathNode.QuadTo(326.6f, 1063.6f, 326.1f, 1052.6f),
                            PathNode.QuadTo(325.6f, 1041.6f, 333.6f, 1033.6f),
                            PathNode.LineTo(764.6f, 602.6f),
                            PathNode.LineTo(333.6f, 170.6f),
                            PathNode.QuadTo(325.6f, 162.6f, 326.6f, 152.6f),
                            PathNode.QuadTo(327.6f, 142.6f, 336.6f, 133.6f),
                            PathNode.LineTo(354.6f, 115.6f),
                            PathNode.QuadTo(368.6f, 101.6f, 379.1f, 101.1f),
                            PathNode.QuadTo(389.6f, 100.6f, 399.6f, 110.6f),
                            PathNode.LineTo(873.6f, 583.6f),
                            PathNode.QuadTo(881.6f, 591.6f, 881.6f, 602.6f),
                            PathNode.QuadTo(881.6f, 613.6f, 874.6f, 620.6f),
                            PathNode.LineTo(397.6f, 1097.6f),
                            PathNode.QuadTo(389.6f, 1105.6f, 379.6f, 1106.1f),
                            PathNode.QuadTo(369.6f, 1106.6f, 362.6f, 1099.6f),
                            PathNode.Close,
                        ),
                        fill = SolidColor(Color.Black),
                        fillAlpha = 1f,
                        pathFillType = PathFillType.NonZero,
                    )
                }
            }
        }.build()
}
