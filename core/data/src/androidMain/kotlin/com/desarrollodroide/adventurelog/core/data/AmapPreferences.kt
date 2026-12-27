package com.desarrollodroide.adventurelog.core.data.local

import android.content.SharedPreferences

internal class AmapPreferences(private val prefs: SharedPreferences) : AmapKeyStore {
    override fun read() = prefs.getString("web_service", null)

    override fun write(value: String?) {
        // Only remove the legacy row after a durable write.
        check(prefs.edit().putString("web_service", value).commit())
    }
}
