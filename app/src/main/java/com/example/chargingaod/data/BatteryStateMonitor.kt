package com.example.chargingaod.data

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.example.chargingaod.model.BatteryInfo
import kotlin.math.ceil

object BatteryStateMonitor {
    /** Fast sticky-intent charging check without invoking BatteryManager Binder IPC. */
    fun isCurrentlyCharging(context: Context, batteryIntent: Intent? = null): Boolean {
        val intent = batteryIntent ?: context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
        ) ?: return false
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        return status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            plugged != 0
    }

    fun readBatteryInfo(
        context: Context,
        batteryIntent: Intent? = null,
        cachedRemainingMinutes: Int? = null,
        skipRemainingQuery: Boolean = false,
    ): BatteryInfo {
        val intent = batteryIntent ?: context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED),
        ) ?: return BatteryInfo()

        val rawLevel = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val rawScale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        val level = if (rawLevel >= 0 && rawScale > 0) {
            ((rawLevel * 100f) / rawScale).toInt().coerceIn(0, 100)
        } else {
            0
        }

        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_UNKNOWN)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val isFull = status == BatteryManager.BATTERY_STATUS_FULL || (plugged != 0 && level >= 100)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL ||
            plugged != 0

        val remainingMinutes = if (isCharging && !isFull) {
            if (skipRemainingQuery) cachedRemainingMinutes else readChargeTimeRemainingMinutes(context)
        } else {
            null
        }

        return BatteryInfo(
            level = level,
            isCharging = isCharging,
            isFull = isFull,
            chargeTimeRemainingMinutes = remainingMinutes,
        )
    }

    private fun readChargeTimeRemainingMinutes(context: Context): Int? {
        val manager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return null
        val millis = runCatching { manager.computeChargeTimeRemaining() }.getOrDefault(-1L)
        if (millis <= 0L) return null
        val minutes = ceil(millis / 60_000.0).toInt()
        return if (minutes in 1 until 24 * 60) minutes else null
    }
}
