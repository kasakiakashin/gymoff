package com.cadock.gym.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AppSettings(
    val weightStep: Double = 1.0,
    val sound: Boolean = true,
    val vibrate: Boolean = true,
    val autoDownload: Boolean = true,
    val wifiOnly: Boolean = true,
    val animMs: Long = 750,
)

class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<AppSettings> = _state.asStateFlow()
    val current get() = _state.value

    private fun read() = AppSettings(
        weightStep = prefs.getFloat("weightStep", 1f).toDouble(),
        sound = prefs.getBoolean("sound", true),
        vibrate = prefs.getBoolean("vibrate", true),
        autoDownload = prefs.getBoolean("autoDownload", true),
        wifiOnly = prefs.getBoolean("wifiOnly", true),
        animMs = prefs.getLong("animMs", 750),
    )

    fun update(f: (AppSettings) -> AppSettings) {
        val s = f(_state.value)
        prefs.edit()
            .putFloat("weightStep", s.weightStep.toFloat())
            .putBoolean("sound", s.sound)
            .putBoolean("vibrate", s.vibrate)
            .putBoolean("autoDownload", s.autoDownload)
            .putBoolean("wifiOnly", s.wifiOnly)
            .putLong("animMs", s.animMs)
            .apply()
        _state.value = s
    }

    var catalogVersion: Int
        get() = prefs.getInt("catalogVersion", 0)
        set(v) = prefs.edit().putInt("catalogVersion", v).apply()

    var notificationAsked: Boolean
        get() = prefs.getBoolean("notifAsked", false)
        set(v) = prefs.edit().putBoolean("notifAsked", v).apply()
}
