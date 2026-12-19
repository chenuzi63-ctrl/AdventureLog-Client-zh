package com.desarrollodroide.adventurelog.feature.settings.ui.components

/**
 * 使用条款与隐私政策（100% 简体中文版）。
 * 每条事实声明均与当前应用实际权限、网络请求及本地存储行为严格对齐。
 */
data class LegalSection(val heading: String, val body: String)

data class LegalText(val title: String, val effective: String, val sections: List<LegalSection>)

const val LEGAL_EFFECTIVE = "生效日期：2026年12月7日。"
const val LEGAL_CONTACT = "desarrollodroide@gmail.com"

private class LegalPlatform(
    val name: String,
    val stored: String,
    val maps: String,
    val wikipedia: String?,
    val handedToApps: String,
    val permissions: String,
)

private val AndroidLegal = LegalPlatform(
    name = "Android",
    stored = "• 你的服务器地址与保持登录状态所需的会话令牌。应用不会存储你的明文密码，退出登录会立即清除会话。\n" +
        "• 你的界面显示偏好（主题模式、动态取色）。\n" +
        "• 图片本地缓存，避免每次打开地点与相册时重复下载。\n\n" +
        "上述数据已排除在 Android 系统云备份与换机传输之外，不会通过该途径离开本机。",
    maps = "• 地图瓦片服务 - 使用 MapLibre 地图引擎时，默认底图与可选样式来自高德地图、OpenFreeMap、OpenStreetMap、" +
        "OpenTopoMap、Esri 或 USGS；使用 Google Maps 引擎（F-Droid 版本不包含）时由 Google Maps（Google LLC）渲染。" +
        "当前启用的地图服务仅接收标准地图请求所需的信息（当前视野区域与设备网络地址）。",
    wikipedia = "• 维基百科（Wikimedia Foundation） - 仅当你主动点击生成简介或检索维基百科图片时，才会将你输入的地点名称发送至维基百科接口。",
    handedToApps = "• 你主动选择的其他应用 - 使用外部地图导航、系统分享、打开网页链接或附件时，会将对应内容交由你所选的应用处理。",
    permissions = "• 相机 - 仅在你主动选择为地点拍摄照片时使用。\n" +
        "• 照片与媒体 - 仅用于读取你主动挑选上传的图片（Android 12 及更早版本显示为“存储权限”）。\n" +
        "• 网络与连接状态 - 用于连接你的服务器并在离线时给出提示。\n" +
        "• 附近设备（Android 17 及更新版本） - 仅在你的服务器部署于局域网内时按系统要求请求，用于连接该局域网服务器，不会扫描其他设备。",
)

private val IosLegal = LegalPlatform(
    name = "iOS",
    stored = "• 你的服务器地址与保持登录状态所需的会话令牌。应用不会存储你的明文密码，退出登录会立即清除会话。\n" +
        "• 你的界面显示偏好（主题模式）。\n\n" +
        "上述数据保存在仅限本机钥匙串中，不会随备份迁移到其他设备；图片仅在应用运行期间保留于内存中。",
    maps = "• Apple 地图（Apple Inc.） - 用于绘制地图。Apple 按其隐私政策（apple.com/legal/privacy）接收标准地图请求所需的区域与网络地址信息。",
    wikipedia = "• 维基百科（Wikimedia Foundation） - 仅当你主动点击从维基百科生成描述或查找维基百科图片时，才会将地点名称发送至维基百科接口。",
    handedToApps = "• 你主动选择的其他应用 - 路线导航、系统分享、打开网页或附件时，会将对应内容交由你所选的应用处理。",
    permissions = "• 相机 - 仅在你主动选择为地点拍摄照片时使用。\n" +
        "• 照片 - 通过系统照片选择器选取图片，应用仅能访问你勾选的照片，无法读取整个相册。",
)

private const val PROVIDER_SIGN_IN =
    "• 你选择的第三方登录服务商 - 使用 GitHub、Google 或服务器配置的其他身份提供商登录时，" +
        "会在独立安全浏览器窗口打开对应服务商页面，由其按自身隐私政策完成认证并向你的服务器确认身份。"

private fun termsOfUse(platform: LegalPlatform) = LegalText(
    title = "使用条款",
    effective = LEGAL_EFFECTIVE,
    sections = listOf(
        LegalSection(
            "关于本应用",
            "AdventureLog ${platform.name} 版（以下简称“本应用”）是面向自托管旅行日志系统 AdventureLog 的独立开源客户端，" +
                "由 Antonio Corrales 开发维护，与 AdventureLog 官方项目无隶属或背书关系。",
        ),
        LegalSection(
            "你的服务器与账号",
            "本应用本身不提供云端托管服务。应用连接至你自行指定（通常由你本人或受信任方部署）的 AdventureLog 服务器，" +
                "你查看与保存的所有数据均存储在该服务器上并受其规则约束。请对你所连接的服务器及账号安全自行负责。",
        ),
        LegalSection(
            "开源许可",
            "本应用源代码基于 MIT 许可证（MIT License，github.com/DesarrolloAntonio/AdventureLog-Client）发布，" +
                "你可以在遵守该许可证条款的前提下自由使用、复制、修改与分发。",
        ),
        LegalSection(
            "免责声明",
            "本应用按“现状”提供，不附带任何明示或暗示的担保（包括对特定用途适用性的担保）。请妥善做好服务器数据的定期备份。",
        ),
        LegalSection(
            "责任限制",
            "在适用法律允许的最大范围内，开发者不对因使用或无法使用本应用而导致的任何数据丢失、收益损失或其他间接损害承担责任。",
        ),
        LegalSection(
            "条款变更",
            "本使用条款可能随应用新版本更新，页面顶部的生效日期标明了最近一次修订时间。",
        ),
        LegalSection("联系方式", LEGAL_CONTACT),
    ),
)

private fun privacyPolicy(platform: LegalPlatform) = LegalText(
    title = "隐私政策",
    effective = LEGAL_EFFECTIVE,
    sections = listOf(
        LegalSection(
            "概要说明",
            "本应用开发者不收集任何个人数据。你的旅行数据仅发送至你所登录的 AdventureLog 服务器，" +
                "以及在你主动使用相关功能时连接的下述第三方服务。",
        ),
        LegalSection("本机存储内容", platform.stored),
        LegalSection(
            "数据发送去向",
            listOfNotNull(
                "• 你的 AdventureLog 服务器 - 你浏览与保存的地点、到访记录、行程合集、笔记与照片均同步至该服务器，由服务器管理员决定数据存储策略。",
                platform.maps,
                platform.wikipedia,
                PROVIDER_SIGN_IN,
                platform.handedToApps,
            ).joinToString("\n") +
                "\n\n你所连接的服务器在后台可能会自行调用地理编码或天气等外部服务，相关行为由服务器端配置决定。",
        ),
        LegalSection(
            "我们绝不做的事",
            "无数据统计分析、无广告SDK、无崩溃隐私上报、无跨站追踪、无需注册开发者账号，也不会后台读取你的实时地理位置。",
        ),
        LegalSection("系统权限说明", platform.permissions),
        LegalSection("未成年人保护", "本应用不针对未成年人设计，亦不会收集任何用户的个人信息。"),
        LegalSection(
            "政策更新",
            "本隐私政策可能随应用新版本调整，页面顶部的生效日期标明了最近一次更新时间。",
        ),
        LegalSection("联系方式", LEGAL_CONTACT),
    ),
)

val TermsOfUse = termsOfUse(AndroidLegal)
val PrivacyPolicy = privacyPolicy(AndroidLegal)

val IosTermsOfUse = termsOfUse(IosLegal)
val IosPrivacyPolicy = privacyPolicy(IosLegal)

internal fun LegalText.plainText(): String = buildString {
    append("$effective\n\n")
    sections.forEach { section ->
        append("${section.heading}\n\n")
        append("${section.body}\n\n")
    }
}
