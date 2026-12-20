package com.desarrollodroide.adventurelog.feature.ui.icons

import androidx.compose.ui.graphics.vector.ImageVector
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
import top.yukonga.miuix.kmp.icon.extended.ExpandLess
import top.yukonga.miuix.kmp.icon.extended.ExpandMore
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
    val Back: ImageVector get() = MiuixIcons.Back
    val Forward: ImageVector get() = MiuixIcons.Forward
    val ArrowRight: ImageVector get() = MiuixIcons.Basic.ArrowRight
    val ArrowUpDown: ImageVector get() = MiuixIcons.Basic.ArrowUpDown
    val ChevronBackward: ImageVector get() = MiuixIcons.ChevronBackward
    val ChevronForward: ImageVector get() = MiuixIcons.ChevronForward
    val ExpandLess: ImageVector get() = MiuixIcons.ExpandLess
    val ExpandMore: ImageVector get() = MiuixIcons.ExpandMore
    val Close: ImageVector get() = MiuixIcons.Close
    val Clear: ImageVector get() = MiuixIcons.Clear
    val Check: ImageVector get() = MiuixIcons.Basic.Check
    val Ok: ImageVector get() = MiuixIcons.Ok

    // Common actions
    val Search: ImageVector get() = MiuixIcons.Search
    val Refresh: ImageVector get() = MiuixIcons.Refresh
    val Edit: ImageVector get() = MiuixIcons.Edit
    val Delete: ImageVector get() = MiuixIcons.Delete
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
}
