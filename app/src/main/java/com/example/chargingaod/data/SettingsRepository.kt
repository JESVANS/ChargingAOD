package com.example.chargingaod.data

import android.content.Context
import android.content.SharedPreferences
import com.example.chargingaod.model.AtmospherePreviewMode
import com.example.chargingaod.model.BoardSettings
import com.example.chargingaod.model.ClockStyle
import com.example.chargingaod.model.ColorTheme
import com.example.chargingaod.model.PresetCity
import com.example.chargingaod.model.RingIndicatorStyle
import com.example.chargingaod.model.RingSecondStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object SettingsRepository {
    private const val PREFS_NAME = "charging_aod_prefs"
    private const val KEY_CLOCK_STYLE = "clock_style"
    private const val KEY_COLOR_THEME = "color_theme"
    private const val KEY_RING_SECOND_STYLE = "ring_second_style"
    private const val KEY_RING_INDICATOR_STYLE = "ring_indicator_style"
    private const val KEY_BURN_IN = "burn_in_protection"
    private const val KEY_USE_24H = "use_24_hour"
    private const val KEY_AUTO_LAUNCH = "auto_launch_on_charge"
    private const val KEY_AUTO_EXIT = "auto_exit_on_unplug"
    private const val KEY_AUTO_RETURN_IDLE = "auto_return_on_idle"
    private const val KEY_PRESET_CITY = "preset_city"
    private const val KEY_PREVIEW_MODE = "atmosphere_preview_mode"

    @Volatile
    private var initialized = false
    private val _settings = MutableStateFlow(BoardSettings())
    val settings: StateFlow<BoardSettings> = _settings.asStateFlow()

    fun get(context: Context): BoardSettings {
        ensureLoaded(context)
        return _settings.value
    }

    fun ensureLoaded(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val prefs = prefs(context)
            _settings.value = BoardSettings(
                clockStyle = parseEnum(prefs.getString(KEY_CLOCK_STYLE, null), ClockStyle.SAMSUNG_BOLD),
                colorTheme = parseEnum(prefs.getString(KEY_COLOR_THEME, null), ColorTheme.DYNAMIC_ATMOSPHERE),
                ringSecondStyle = parseEnum(
                    prefs.getString(KEY_RING_SECOND_STYLE, null),
                    RingSecondStyle.TICKING,
                ),
                ringIndicatorStyle = parseEnum(
                    prefs.getString(KEY_RING_INDICATOR_STYLE, null),
                    RingIndicatorStyle.DOT,
                ),
                burnInProtection = prefs.getBoolean(KEY_BURN_IN, true),
                use24Hour = prefs.getBoolean(KEY_USE_24H, true),
                autoLaunchOnCharge = prefs.getBoolean(KEY_AUTO_LAUNCH, true),
                autoExitOnUnplug = prefs.getBoolean(KEY_AUTO_EXIT, true),
                autoReturnOnIdle = prefs.getBoolean(KEY_AUTO_RETURN_IDLE, true),
                presetCity = parseEnum(prefs.getString(KEY_PRESET_CITY, null), PresetCity.AUTO),
                atmospherePreviewMode = parseEnum(
                    prefs.getString(KEY_PREVIEW_MODE, null),
                    AtmospherePreviewMode.LIVE,
                ),
            )
            initialized = true
        }
    }

    fun update(context: Context, transform: (BoardSettings) -> BoardSettings): BoardSettings {
        ensureLoaded(context)
        val updated = transform(_settings.value)
        _settings.value = updated
        prefs(context).edit()
            .putString(KEY_CLOCK_STYLE, updated.clockStyle.name)
            .putString(KEY_COLOR_THEME, updated.colorTheme.name)
            .putString(KEY_RING_SECOND_STYLE, updated.ringSecondStyle.name)
            .putString(KEY_RING_INDICATOR_STYLE, updated.ringIndicatorStyle.name)
            .putBoolean(KEY_BURN_IN, updated.burnInProtection)
            .putBoolean(KEY_USE_24H, updated.use24Hour)
            .putBoolean(KEY_AUTO_LAUNCH, updated.autoLaunchOnCharge)
            .putBoolean(KEY_AUTO_EXIT, updated.autoExitOnUnplug)
            .putBoolean(KEY_AUTO_RETURN_IDLE, updated.autoReturnOnIdle)
            .putString(KEY_PRESET_CITY, updated.presetCity.name)
            .putString(KEY_PREVIEW_MODE, updated.atmospherePreviewMode.name)
            .apply()
        return updated
    }

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return runCatching { enumValueOf<T>(raw) }.getOrDefault(fallback)
    }
}
