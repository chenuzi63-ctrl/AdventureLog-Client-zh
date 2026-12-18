package com.desarrollodroide.adventurelog.feature.home.ui.navigation

import com.desarrollodroide.adventurelog.core.common.navigation.NavigationRoutes

enum class CurrentScreen(val route: String, val index: Int, val title: String) {
    HOME(NavigationRoutes.Home.screen, 0, "首页"),
    // One word for one thing. The bottom bar said Places, this said Locations, and the
    // cards said "3 places" - the web has the same split, calling them Lugares in its nav and
    // ubicaciones in the heading, which is no reason to inherit it.
    PLACES(NavigationRoutes.Locations.route, 1, "地点"),
    COLLECTIONS(NavigationRoutes.Collections.route, 2, "行程"),
    TRAVEL(NavigationRoutes.Travel.route, 3, "足迹"),
    MAP(NavigationRoutes.Map.route, 4, "地图"),
    CALENDAR(NavigationRoutes.Calendar.route, 5, "日历"),
    SETTINGS(NavigationRoutes.Settings.route, 6, "设置"),
    USERS(NavigationRoutes.Users.route, 7, "旅伴");

    companion object {
        fun fromRoute(route: String): CurrentScreen {
            return when {
                route == NavigationRoutes.Home.screen -> HOME
                route == NavigationRoutes.Locations.route -> PLACES
                route.startsWith(NavigationRoutes.Locations.add) -> PLACES
                route.startsWith("adventures/edit") -> PLACES
                route == NavigationRoutes.Collections.route -> COLLECTIONS
                route.startsWith(NavigationRoutes.Collections.add) -> COLLECTIONS
                route.startsWith("edit_collection/") -> COLLECTIONS
                route.startsWith("collection/") -> COLLECTIONS
                route.startsWith(NavigationRoutes.Collections.Transportations.addRoute.substringBefore('?')) -> COLLECTIONS
                route.startsWith("notes/") -> COLLECTIONS
                route.startsWith("checklists/") -> COLLECTIONS
                route.startsWith("lodging/") -> COLLECTIONS
                route.startsWith("transportations/edit") -> COLLECTIONS
                route == NavigationRoutes.Travel.route -> TRAVEL
                // A country sits under World. Without this it fell through to the else and the
                // bar greeted you by name on a screen listing the regions of Afghanistan.
                route.startsWith("${NavigationRoutes.Travel.route}/") -> TRAVEL
                route == NavigationRoutes.Map.route -> MAP
                route == NavigationRoutes.Calendar.route -> CALENDAR
                route == NavigationRoutes.Settings.route -> SETTINGS
                route == NavigationRoutes.Users.route -> USERS
                else -> HOME
            }
        }

        fun fromIndex(index: Int): CurrentScreen {
            return entries.find { it.index == index } ?: HOME
        }
    }
    
    fun getTitle(userName: String = ""): String {
        return when (this) {
            HOME -> "你好，$userName！"
            else -> title
        }
    }
}

/**
 * Whether going from [from] to [to] changes section to land on a top-level screen - a tab, or
 * Calendar, Settings or People from the account menu. Those fade through; going deeper inside a
 * section (a collection, a country, a form) keeps its slide.
 */
fun isSectionSwitch(from: String?, to: String?): Boolean {
    if (from == null || to == null) return false
    if (CurrentScreen.entries.none { it.route == to }) return false
    return CurrentScreen.fromRoute(from) != CurrentScreen.fromRoute(to)
}
