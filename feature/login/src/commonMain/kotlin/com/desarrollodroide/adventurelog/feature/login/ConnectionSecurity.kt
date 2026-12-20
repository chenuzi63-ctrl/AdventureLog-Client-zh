package com.desarrollodroide.adventurelog.feature.login

/**
 * Whether [serverUrl] would send the password and everything after it in clear text. Plain http
 * stays allowed (a server at home, on the local network); the form only says what it means.
 */
fun isUnencrypted(serverUrl: String): Boolean = serverUrl.trim().lowercase().startsWith("http://")

/** What the form says under an http:// address. */
const val UNENCRYPTED_CONNECTION =
    "当前连接未加密，同一网络中的其他设备可能读取你的密码。除非服务器位于受信任的局域网内，否则建议使用 https。"
