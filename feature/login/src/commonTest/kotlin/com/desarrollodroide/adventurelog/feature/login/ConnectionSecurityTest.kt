package com.desarrollodroide.adventurelog.feature.login

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The sign-in form says so when the address it is given would send the password in clear text. */
class ConnectionSecurityTest {

    @Test
    fun aPlainHttpAddressIsUnencrypted() {
        assertTrue(isUnencrypted("http://192.168.1.68:8015"))
        assertTrue(isUnencrypted("  HTTP://adventurelog.local  "))
    }

    @Test
    fun httpsIsNot() {
        assertFalse(isUnencrypted("https://ds224.example.ts.net:3447"))
        assertFalse(isUnencrypted("HTTPS://example.com"))
    }

    @Test
    fun anAddressNotYetTypedIsNot() {
        assertFalse(isUnencrypted(""))
        assertFalse(isUnencrypted("http"))
        assertFalse(isUnencrypted("example.com"))
    }

    @Test
    fun unencryptedWarningIsInSimplifiedChinese() {
        assertTrue(UNENCRYPTED_CONNECTION.contains("明文"))
        assertTrue(UNENCRYPTED_CONNECTION.contains("HTTPS"))
    }

    @Test
    fun onlyWarnForPublicHttpHosts() {
        listOf("localhost", "127.1.2.3", "10.0.0.1", "172.16.0.1", "172.31.255.255",
            "192.168.1.1", "nas.LOCAL", "[::1]").forEach {
            assertFalse(shouldWarnPublicHttp(" HTTP://$it:8080/path "))
        }
        listOf("172.15.0.1", "172.32.0.1", "10.example.com", "localhost.example",
            "nas.local@example.com", "example.com/path.local").forEach {
            assertTrue(shouldWarnPublicHttp("http://$it"))
        }
        assertFalse(shouldWarnPublicHttp("https://example.com"))
        assertFalse(shouldWarnPublicHttp("http://"))
    }
}
