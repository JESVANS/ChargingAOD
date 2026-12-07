package com.example.chargingaod.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.database.ContentObserver
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.view.Display
import androidx.core.app.NotificationCompat
import com.example.chargingaod.R
import com.example.chargingaod.data.BatteryStateMonitor
import com.example.chargingaod.data.SettingsRepository
import com.example.chargingaod.data.SystemAodMonitor
import com.example.chargingaod.presentation.MainActivity
import com.example.chargingaod.presentation.board.ChargingBoardActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ChargingMonitorService : Service() {

    private var powerReceiverRegistered = false
    private var idleReceiverRegistered = false
    private var displayListenerRegistered = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingLaunchRunnable: Runnable? = null
    private var postLaunchCheckRunnable: Runnable? = null
    private var lastLaunchTimeMs: Long = 0L
    private var lastDisplayState: Int = Display.STATE_UNKNOWN
    private var displayManager: DisplayManager? = null
    private var aodObserver: ContentObserver? = null

    @Volatile
    private var cachedAodEnabled: Boolean = false

    private val powerConnectionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_POWER_CONNECTED -> handlePowerConnected()
                Intent.ACTION_POWER_DISCONNECTED -> handlePowerDisconnected()
            }
        }
    }

    // Registered only while charging so screen/display broadcasts cause zero wakeups off the charger
    private val idleScreenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF,
                Intent.ACTION_DREAMING_STARTED -> handleIdleTrigger()
            }
        }
    }

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId != Display.DEFAULT_DISPLAY) return
            val newState = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.state ?: return
            val wasActive = lastDisplayState == Display.STATE_ON || lastDisplayState == Display.STATE_UNKNOWN
            val isNowIdle = newState == Display.STATE_DOZE ||
                newState == Display.STATE_DOZE_SUSPEND ||
                newState == Display.STATE_OFF ||
                newState == Display.STATE_ON_SUSPEND
            lastDisplayState = newState
            if (wasActive && isNowIdle) {
                handleIdleTrigger()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        startForeground(
            MONITOR_NOTIFICATION_ID,
            buildMonitorNotification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
        )
        cachedAodEnabled = SystemAodMonitor.isSystemAodEnabled(this)
        aodObserver = SystemAodMonitor.registerObserver(this, mainHandler) { aodEnabled ->
            cachedAodEnabled = aodEnabled
            handleSystemAodChanged(aodEnabled)
        }
        registerPowerReceiver()
        setIdleWatchersEnabled(BatteryStateMonitor.isCurrentlyCharging(this))
        _isRunning.value = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        _isRunning.value = true
        cachedAodEnabled = SystemAodMonitor.isSystemAodEnabled(this)
        val isCharging = BatteryStateMonitor.isCurrentlyCharging(this)
        setIdleWatchersEnabled(isCharging)
        if (intent?.getBooleanExtra(EXTRA_CHECK_CHARGING_ON_START, false) == true) {
            val settings = SettingsRepository.get(this)
            if (settings.autoLaunchOnCharge &&
                cachedAodEnabled &&
                isCharging &&
                !ChargingBoardActivity.isForeground
            ) {
                wakeAndLaunchBoard()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        _isRunning.value = false
        cancelAllPendingRunnables()
        SystemAodMonitor.unregisterObserver(this, aodObserver)
        aodObserver = null
        setIdleWatchersEnabled(false)
        if (powerReceiverRegistered) {
            runCatching { unregisterReceiver(powerConnectionReceiver) }
            powerReceiverRegistered = false
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun registerPowerReceiver() {
        if (powerReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        registerReceiver(powerConnectionReceiver, filter, RECEIVER_NOT_EXPORTED)
        powerReceiverRegistered = true
    }

    private fun setIdleWatchersEnabled(enabled: Boolean) {
        if (enabled) {
            registerIdleReceiver()
            registerDisplayListener()
        } else {
            unregisterIdleReceiver()
            unregisterDisplayListener()
        }
    }

    private fun registerIdleReceiver() {
        if (idleReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_DREAMING_STARTED)
        }
        registerReceiver(idleScreenReceiver, filter, RECEIVER_NOT_EXPORTED)
        idleReceiverRegistered = true
    }

    private fun unregisterIdleReceiver() {
        if (!idleReceiverRegistered) return
        runCatching { unregisterReceiver(idleScreenReceiver) }
        idleReceiverRegistered = false
    }

    private fun registerDisplayListener() {
        if (displayListenerRegistered) return
        val dm = displayManager ?: getSystemService(DisplayManager::class.java)?.also { displayManager = it }
            ?: return
        lastDisplayState = dm.getDisplay(Display.DEFAULT_DISPLAY)?.state ?: Display.STATE_UNKNOWN
        dm.registerDisplayListener(displayListener, mainHandler)
        displayListenerRegistered = true
    }

    private fun unregisterDisplayListener() {
        if (!displayListenerRegistered) return
        runCatching { displayManager?.unregisterDisplayListener(displayListener) }
        displayListenerRegistered = false
    }

    private fun handlePowerConnected() {
        cancelAllPendingRunnables()
        setIdleWatchersEnabled(true)
        cachedAodEnabled = SystemAodMonitor.isSystemAodEnabled(this)

        val settings = SettingsRepository.get(this)
        if (!settings.autoLaunchOnCharge || !cachedAodEnabled) return

        val runnable = Runnable {
            pendingLaunchRunnable = null
            val latestSettings = SettingsRepository.get(this)
            if (!latestSettings.autoLaunchOnCharge) return@Runnable
            if (!cachedAodEnabled) return@Runnable
            if (!BatteryStateMonitor.isCurrentlyCharging(this)) return@Runnable

            wakeAndLaunchBoard()

            val verifyRunnable = Runnable {
                postLaunchCheckRunnable = null
                val currentSettings = SettingsRepository.get(this)
                if (!currentSettings.autoLaunchOnCharge) return@Runnable
                if (!cachedAodEnabled) return@Runnable
                if (!BatteryStateMonitor.isCurrentlyCharging(this)) return@Runnable
                if (!ChargingBoardActivity.isForeground) {
                    wakeAndLaunchBoard()
                }
            }
            postLaunchCheckRunnable = verifyRunnable
            mainHandler.postDelayed(verifyRunnable, POST_LAUNCH_VERIFY_DELAY_MS)
        }
        pendingLaunchRunnable = runnable
        // Fixed 1.5s delay before waking and bringing ChargingBoardActivity to front
        mainHandler.postDelayed(runnable, AUTO_LAUNCH_DELAY_MS)
    }

    private fun handleIdleTrigger() {
        val settings = SettingsRepository.get(this)
        if (!settings.autoLaunchOnCharge || !settings.autoReturnOnIdle) return
        if (!cachedAodEnabled) return
        if (!BatteryStateMonitor.isCurrentlyCharging(this)) {
            setIdleWatchersEnabled(false)
            return
        }
        if (ChargingBoardActivity.isForeground) return
        if (System.currentTimeMillis() - lastLaunchTimeMs < IDLE_DEBOUNCE_MS) return

        wakeAndLaunchBoard()

        postLaunchCheckRunnable?.let { mainHandler.removeCallbacks(it) }
        val verifyRunnable = Runnable {
            postLaunchCheckRunnable = null
            val latest = SettingsRepository.get(this)
            if (!latest.autoLaunchOnCharge || !latest.autoReturnOnIdle) return@Runnable
            if (!cachedAodEnabled) return@Runnable
            if (!BatteryStateMonitor.isCurrentlyCharging(this)) {
                setIdleWatchersEnabled(false)
                return@Runnable
            }
            if (!ChargingBoardActivity.isForeground) {
                wakeAndLaunchBoard()
            }
        }
        postLaunchCheckRunnable = verifyRunnable
        mainHandler.postDelayed(verifyRunnable, IDLE_VERIFY_DELAY_MS)
    }

    private fun handleSystemAodChanged(aodEnabled: Boolean) {
        if (!aodEnabled) {
            cancelAllPendingRunnables()
            ChargingBoardActivity.finishIfAutoRunning()
            return
        }
        val settings = SettingsRepository.get(this)
        if (settings.autoLaunchOnCharge &&
            BatteryStateMonitor.isCurrentlyCharging(this) &&
            !ChargingBoardActivity.isForeground
        ) {
            wakeAndLaunchBoard()
        }
    }

    private fun handlePowerDisconnected() {
        cancelAllPendingRunnables()
        setIdleWatchersEnabled(false)
    }

    @Suppress("DEPRECATION")
    private fun wakeAndLaunchBoard() {
        if (!cachedAodEnabled) return
        lastLaunchTimeMs = System.currentTimeMillis()
        val powerManager = getSystemService(Context.POWER_SERVICE) as? PowerManager
        runCatching {
            val wakeLock = powerManager?.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                    PowerManager.ACQUIRE_CAUSES_WAKEUP or
                    PowerManager.ON_AFTER_RELEASE,
                "ChargingAOD:PowerScreenWake",
            )
            // Keep wake lock for 4s while the activity renders; auto-releases by timeout
            wakeLock?.acquire(4000L)
        }

        val launchIntent = ChargingBoardActivity.createIntent(this, isPreview = false)
        runCatching { startActivity(launchIntent) }
    }

    private fun cancelAllPendingRunnables() {
        pendingLaunchRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingLaunchRunnable = null
        postLaunchCheckRunnable?.let { mainHandler.removeCallbacks(it) }
        postLaunchCheckRunnable = null
    }

    private fun createNotificationChannels() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val monitorChannel = NotificationChannel(
            CHANNEL_MONITOR_ID,
            getString(R.string.channel_monitor_name),
            NotificationManager.IMPORTANCE_MIN,
        ).apply {
            description = getString(R.string.channel_monitor_desc)
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
            setSound(null, null)
        }

        manager.createNotificationChannel(monitorChannel)
    }

    private fun buildMonitorNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            REQ_OPEN_APP,
            MainActivity.createSettingsIntent(this),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_MONITOR_ID)
            .setSmallIcon(R.drawable.ic_notification_charging)
            .setContentTitle("每日充电看板")
            .setContentText("静默监听充电状态")
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setBadgeIconType(NotificationCompat.BADGE_ICON_NONE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_DEFERRED)
            .setContentIntent(openAppIntent)
            .build()
    }

    companion object {
        private const val CHANNEL_MONITOR_ID = "charging_monitor_channel"
        private const val MONITOR_NOTIFICATION_ID = 1001
        private const val REQ_OPEN_APP = 10
        private const val AUTO_LAUNCH_DELAY_MS = 1500L
        private const val POST_LAUNCH_VERIFY_DELAY_MS = 2500L
        private const val IDLE_VERIFY_DELAY_MS = 800L
        private const val IDLE_DEBOUNCE_MS = 1000L
        private const val EXTRA_CHECK_CHARGING_ON_START = "extra_check_charging_on_start"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun start(context: Context, checkChargingOnStart: Boolean = false) {
            val appContext = context.applicationContext
            val intent = Intent(appContext, ChargingMonitorService::class.java).apply {
                putExtra(EXTRA_CHECK_CHARGING_ON_START, checkChargingOnStart)
            }
            appContext.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val appContext = context.applicationContext
            appContext.stopService(Intent(appContext, ChargingMonitorService::class.java))
            _isRunning.value = false
        }

        fun sync(context: Context, enabled: Boolean) {
            if (enabled) start(context) else stop(context)
        }
    }
}
