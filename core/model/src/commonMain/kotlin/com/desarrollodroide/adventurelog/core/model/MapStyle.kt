package com.desarrollodroide.adventurelog.core.model

/**
 * 国内化精简后的全局底图选项（仅保留 3 档：高德标准图、高德卫星图、OpenFreeMap 降级兜底）。
 *
 * `code` 沿用服务端 `BASEMAP_CHOICES` 已支持的标识符（`default`、`satellite`、`openfreemap-liberty`），
 * 保证与服务端账户偏好字段完全兼容；客户端直连公开瓦片，不内嵌任何高德 API Key。
 */
data class MapStyleOption(
    val code: String,
    val label: String,
    val group: String
)

object MapStyles {

    const val DEFAULT = "default"
    const val SATELLITE = "satellite"
    const val OPENFREEMAP = "openfreemap-liberty"

    val options: List<MapStyleOption> = listOf(
        MapStyleOption(DEFAULT, "高德标准图", "标准"),
        MapStyleOption(SATELLITE, "高德卫星图", "卫星"),
        MapStyleOption(OPENFREEMAP, "OpenFreeMap", "兜底")
    )

    fun labelFor(code: String?): String =
        options.firstOrNull { it.code == code }?.label ?: "高德标准图"
}
