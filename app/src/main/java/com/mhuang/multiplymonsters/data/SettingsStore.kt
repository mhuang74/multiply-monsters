package com.mhuang.multiplymonsters.data

import android.content.Context
import android.content.SharedPreferences

/** Tiny local settings store (no accounts, no network). */
class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("multiply_monsters_settings", Context.MODE_PRIVATE)

    var soundOn: Boolean
        get() = prefs.getBoolean(KEY_SOUND, true)
        set(value) = prefs.edit().putBoolean(KEY_SOUND, value).apply()

    private companion object {
        const val KEY_SOUND = "sound_on"
    }
}
