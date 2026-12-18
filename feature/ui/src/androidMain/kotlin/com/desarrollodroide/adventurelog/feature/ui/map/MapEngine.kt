package com.desarrollodroide.adventurelog.feature.ui.map

/** 应用内唯一地图引擎（纯 MapLibre，无 GMS 依赖）。 */
enum class MapEngine { MAPLIBRE }

/** 实际渲染地图的引擎。 */
enum class MapRenderer { MAPLIBRE }

fun resolveMapRenderer(preference: MapEngine = MapEngine.MAPLIBRE): MapRenderer = MapRenderer.MAPLIBRE
