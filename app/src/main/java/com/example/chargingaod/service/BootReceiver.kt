package com.example.chargingaod.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.chargingaod.data.SettingsRepository

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        val action = intent.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_LOCKED_BOOT_COMPLETED) {
            runCatching {
                if (SettingsRepository.get(context).autoLaunchOnCharge) {
                    ChargingMonitorService.start(context, checkChargingOnStart = true)
                }
            }
        }
    }
}
