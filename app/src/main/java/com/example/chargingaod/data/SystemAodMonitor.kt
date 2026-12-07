package com.example.chargingaod.data

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.provider.Settings

object SystemAodMonitor {
    private const val KEY_AMBIENT_ENABLED = "ambient_enabled"
    private const val KEY_DOZE_ALWAYS_ON = "doze_always_on"
    private const val KEY_AOD_MODE = "aod_mode"

    fun isSystemAodEnabled(context: Context): Boolean {
        val resolver = context.applicationContext.contentResolver

        val globalAmbient = runCatching {
            Settings.Global.getInt(resolver, KEY_AMBIENT_ENABLED)
        }.getOrNull()
        if (globalAmbient != null) {
            return globalAmbient == 1
        }

        val secureDoze = runCatching {
            Settings.Secure.getInt(resolver, KEY_DOZE_ALWAYS_ON)
        }.getOrNull()
        if (secureDoze != null) {
            return secureDoze == 1
        }

        val systemAod = runCatching {
            Settings.System.getInt(resolver, KEY_AOD_MODE)
        }.getOrNull()
        if (systemAod != null) {
            return systemAod == 1
        }

        return false
    }

    fun registerObserver(
        context: Context,
        handler: Handler,
        onChanged: (Boolean) -> Unit,
    ): ContentObserver {
        val appContext = context.applicationContext
        val resolver = appContext.contentResolver
        val observer = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) {
                onChanged(isSystemAodEnabled(appContext))
            }
        }
        runCatching {
            resolver.registerContentObserver(
                Settings.Global.getUriFor(KEY_AMBIENT_ENABLED),
                false,
                observer,
            )
        }
        runCatching {
            resolver.registerContentObserver(
                Settings.Secure.getUriFor(KEY_DOZE_ALWAYS_ON),
                false,
                observer,
            )
        }
        runCatching {
            resolver.registerContentObserver(
                Settings.System.getUriFor(KEY_AOD_MODE),
                false,
                observer,
            )
        }
        return observer
    }

    fun unregisterObserver(context: Context, observer: ContentObserver?) {
        if (observer == null) return
        runCatching {
            context.applicationContext.contentResolver.unregisterContentObserver(observer)
        }
    }
}
