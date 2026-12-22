package com.desarrollodroide.adventurelog.feature.login

/**
 * Whether [serverUrl] would send the password and everything after it in clear text. Plain http
 * stays allowed (a server at home, on the local network); the form only says what it means.
 */
fun isUnencrypted(serverUrl: String): Boolean = serverUrl.trim().lowercase().startsWith("http://")

fun shouldWarnPublicHttp(serverUrl: String): Boolean {
    if (!isUnencrypted(serverUrl)) return false
    val authority = serverUrl.trim().substring(7).takeWhile { it !in "/?#" }.substringAfterLast('@')
    val host = authority.substringBefore(':').lowercase().removeSuffix(".")
    if (host.isEmpty() || host == "localhost" || host.endsWith(".local")) return false
    if (authority.substringBefore(']') == "[::1") return false
    val parts = host.split('.')
    if (parts.size != 4 || parts.any { part ->
            part.length !in 1..3 || part.any { it !in '0'..'9' } ||
                (part.length > 1 && part.startsWith('0')) || part.toInt() > 255
        }) return true
    return when (parts[0]) {
        "127", "10" -> false
        "172" -> parts[1].toInt() !in 16..31
        "192" -> parts[1] != "168"
        else -> true
    }
}

const val UNENCRYPTED_CONNECTION =
    "当前使用公网 HTTP 明文连接，账号与数据存在泄露风险，建议改用 HTTPS。"
