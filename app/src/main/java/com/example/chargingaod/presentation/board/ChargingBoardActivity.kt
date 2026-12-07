package com.example.chargingaod.presentation.board

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.chargingaod.data.BatteryStateMonitor
import com.example.chargingaod.data.SettingsRepository
import com.example.chargingaod.data.SystemAodMonitor
import com.example.chargingaod.data.WeatherRepository
import com.example.chargingaod.model.BatteryInfo
import com.example.chargingaod.presentation.MainActivity
import com.example.chargingaod.presentation.theme.ChargingAODTheme
import kotlinx.coroutines.delay
import java.lang.ref.WeakReference
import java.time.ZonedDateTime
import kotlin.math.abs

class ChargingBoardActivity : ComponentActivity() {

    private var isPreviewState by mutableStateOf(false)
    private var batteryState by mutableStateOf(BatteryInfo())
    private var nowState by mutableStateOf(ZonedDateTime.now())
    private var burnInStepState by mutableIntStateOf(0)
    private var enterAnimationKeyState by mutableIntStateOf(0)
    private var autoRotationDegreesState by mutableFloatStateOf(0f)
    private var filteredAx = 0f
    private var filteredAy = 0f
    private var hasGravitySample = false
    private var receiverRegistered = false
    private var sensorRegistered = false
    private var isStartedState by mutableStateOf(false)
    private var lastRemainingQueryMs: Long = 0L
    private var aodObserver: ContentObserver? = null
    private var activityWakeLock: PowerManager.WakeLock? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private val accelerometerListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent?) {
            if (event == null || event.sensor.type != Sensor.TYPE_ACCELEROMETER) return
            val rawX = event.values[0]
            val rawY = event.values[1]
            if (!hasGravitySample) {
                filteredAx = rawX
                filteredAy = rawY
                hasGravitySample = true
            } else {
                filteredAx = filteredAx * 0.75f + rawX * 0.25f
                filteredAy = filteredAy * 0.75f + rawY * 0.25f
            }

            // Ignore flat placement on a charging puck so current orientation stays stable
            if (abs(filteredAx) < 4.0f && abs(filteredAy) < 4.0f) return

            val nextAngle = when {
                filteredAy > 5.8f && abs(filteredAx) < 3.8f -> 0f
                filteredAx > 5.8f && abs(filteredAy) < 3.8f -> 90f
                filteredAy < -5.8f && abs(filteredAx) < 3.8f -> 180f
                filteredAx < -5.8f && abs(filteredAy) < 3.8f -> 270f
                else -> autoRotationDegreesState
            }
            if (nextAngle != autoRotationDegreesState) {
                autoRotationDegreesState = nextAngle
            }
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val batteryAndPowerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    val rawLevel = intent.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1)
                    val rawScale = intent.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100)
                    val pct = if (rawLevel >= 0 && rawScale > 0) {
                        ((rawLevel * 100f) / rawScale).toInt().coerceIn(0, 100)
                    } else {
                        batteryState.level
                    }
                    val chargingNow = BatteryStateMonitor.isCurrentlyCharging(this@ChargingBoardActivity, intent)
                    val nowMs = System.currentTimeMillis()
                    val shouldQueryRemaining = pct != batteryState.level ||
                        chargingNow != batteryState.isCharging ||
                        (nowMs - lastRemainingQueryMs >= REMAINING_TIME_QUERY_INTERVAL_MS)
                    if (shouldQueryRemaining) {
                        lastRemainingQueryMs = nowMs
                    }
                    val updated = BatteryStateMonitor.readBatteryInfo(
                        context = this@ChargingBoardActivity,
                        batteryIntent = intent,
                        cachedRemainingMinutes = batteryState.chargeTimeRemainingMinutes,
                        skipRemainingQuery = !shouldQueryRemaining,
                    )
                    if (updated != batteryState) {
                        batteryState = updated
                    }
                }

                Intent.ACTION_POWER_DISCONNECTED -> {
                    batteryState = BatteryStateMonitor.readBatteryInfo(this@ChargingBoardActivity)
                    val settings = SettingsRepository.get(this@ChargingBoardActivity)
                    if (!isPreviewState && settings.autoExitOnUnplug) {
                        finish()
                    }
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SettingsRepository.ensureLoaded(this)
        WeatherRepository.ensureLoaded(this)

        isPreviewState = intent?.getBooleanExtra(EXTRA_IS_PREVIEW, false) == true
        if (!isPreviewState && !SystemAodMonitor.isSystemAodEnabled(this)) {
            finish()
            return
        }

        activeInstance = WeakReference(this)
        overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    if (!isPreviewState &&
                        BatteryStateMonitor.readBatteryInfo(this@ChargingBoardActivity).isCharging &&
                        SystemAodMonitor.isSystemAodEnabled(this@ChargingBoardActivity)
                    ) {
                        moveTaskToBack(true)
                    } else {
                        finish()
                    }
                }
            },
        )

        wakeDisplayIfNeeded()
        // Follow system brightness directly
        window.attributes = window.attributes.apply {
            screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        }

        batteryState = BatteryStateMonitor.readBatteryInfo(this)
        lastRemainingQueryMs = System.currentTimeMillis()

        setContent {
            ChargingAODTheme {
                val settings by SettingsRepository.settings.collectAsState()
                val weather by WeatherRepository.weather.collectAsState()

                LaunchedEffect(isStartedState) {
                    if (!isStartedState) return@LaunchedEffect
                    while (true) {
                        val current = ZonedDateTime.now()
                        nowState = current
                        val millisIntoMinute = current.second * 1000L + current.nano / 1_000_000L
                        val delayMs = (60_000L - millisIntoMinute).coerceIn(1000L, 60_000L)
                        delay(delayMs)
                    }
                }

                // Offset OLED burn-in pixel shift to :30 of each minute so it never overlaps :00 digit animations
                LaunchedEffect(isStartedState) {
                    if (!isStartedState) return@LaunchedEffect
                    while (true) {
                        val current = ZonedDateTime.now()
                        val millisIntoMinute = current.second * 1000L + current.nano / 1_000_000L
                        val delayMs = if (millisIntoMinute < 29_500L) {
                            30_000L - millisIntoMinute
                        } else {
                            90_000L - millisIntoMinute
                        }.coerceIn(500L, 60_500L)
                        delay(delayMs)
                        burnInStepState++
                    }
                }

                LaunchedEffect(isStartedState, settings.presetCity) {
                    if (!isStartedState) return@LaunchedEffect
                    while (true) {
                        WeatherRepository.refreshWeather(
                            context = this@ChargingBoardActivity,
                            presetCity = settings.presetCity,
                            force = false,
                        )
                        delay(30L * 60L * 1000L)
                    }
                }

                ChargingBoardContent(
                    settings = settings,
                    battery = batteryState,
                    liveWeather = weather,
                    now = nowState,
                    burnInStep = burnInStepState,
                    rotationDegrees = autoRotationDegreesState,
                    enterAnimationKey = enterAnimationKeyState,
                    isMiniPreview = false,
                    isPreviewMode = isPreviewState,
                    isBoardActive = isStartedState,
                    onOpenSettingsClick = {
                        startActivity(MainActivity.createSettingsIntent(this))
                        if (isPreviewState) {
                            finish()
                        }
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        isPreviewState = intent.getBooleanExtra(EXTRA_IS_PREVIEW, false)
        if (!isPreviewState && !SystemAodMonitor.isSystemAodEnabled(this)) {
            finish()
            return
        }
        wakeDisplayIfNeeded()
        batteryState = BatteryStateMonitor.readBatteryInfo(this)
        nowState = ZonedDateTime.now()
        if (isForeground) {
            enterAnimationKeyState++
        }
    }

    override fun onResume() {
        super.onResume()
        isForeground = true
    }

    override fun onPause() {
        isForeground = false
        super.onPause()
    }

    override fun onStart() {
        super.onStart()
        isStartedState = true
        nowState = ZonedDateTime.now()
        enterAnimationKeyState++
        registerReceivers()
        registerAccelerometer()
        aodObserver = SystemAodMonitor.registerObserver(this, mainHandler) { aodEnabled ->
            if (!isPreviewState && !aodEnabled) {
                finish()
            }
        }
        batteryState = BatteryStateMonitor.readBatteryInfo(this)
        lastRemainingQueryMs = System.currentTimeMillis()
    }

    override fun onStop() {
        isForeground = false
        isStartedState = false
        SystemAodMonitor.unregisterObserver(this, aodObserver)
        aodObserver = null
        unregisterReceivers()
        unregisterAccelerometer()
        super.onStop()
    }

    override fun onDestroy() {
        runCatching {
            if (activityWakeLock?.isHeld == true) {
                activityWakeLock?.release()
            }
        }
        activityWakeLock = null
        if (activeInstance?.get() === this) {
            activeInstance = null
        }
        super.onDestroy()
    }

    @Suppress("DEPRECATION")
    private fun wakeDisplayIfNeeded() {
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(
            WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON,
        )
        val powerManager = getSystemService(PowerManager::class.java)
        if (powerManager != null && !powerManager.isInteractive) {
            runCatching {
                val wakeLock = activityWakeLock ?: powerManager.newWakeLock(
                    PowerManager.SCREEN_DIM_WAKE_LOCK or
                        PowerManager.ACQUIRE_CAUSES_WAKEUP or
                        PowerManager.ON_AFTER_RELEASE,
                    "ChargingAOD:BoardActivityWake",
                ).apply {
                    setReferenceCounted(false)
                    activityWakeLock = this
                }
                if (!wakeLock.isHeld) {
                    wakeLock.acquire(2500L)
                }
            }
        }
    }

    private fun registerReceivers() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        registerReceiver(batteryAndPowerReceiver, filter, RECEIVER_NOT_EXPORTED)
        receiverRegistered = true
    }

    private fun unregisterReceivers() {
        if (!receiverRegistered) return
        runCatching { unregisterReceiver(batteryAndPowerReceiver) }
        receiverRegistered = false
    }

    private fun registerAccelerometer() {
        if (sensorRegistered) return
        val sensorManager = getSystemService(SensorManager::class.java) ?: return
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        // 2 Hz sampling with batching latency lowers accelerometer power while keeping orientation responsive
        sensorRegistered = sensorManager.registerListener(
            accelerometerListener,
            accelerometer,
            ACCELEROMETER_SAMPLING_US,
            ACCELEROMETER_REPORT_LATENCY_US,
        )
    }

    private fun unregisterAccelerometer() {
        if (!sensorRegistered) return
        val sensorManager = getSystemService(SensorManager::class.java)
        runCatching { sensorManager?.unregisterListener(accelerometerListener) }
        sensorRegistered = false
    }

    companion object {
        const val EXTRA_IS_PREVIEW = "extra_is_preview"
        private const val ACCELEROMETER_SAMPLING_US = 500_000
        private const val ACCELEROMETER_REPORT_LATENCY_US = 250_000
        private const val REMAINING_TIME_QUERY_INTERVAL_MS = 30_000L

        @Volatile
        var isForeground: Boolean = false
            private set

        @Volatile
        private var activeInstance: WeakReference<ChargingBoardActivity>? = null

        fun finishIfAutoRunning() {
            val activity = activeInstance?.get() ?: return
            if (!activity.isPreviewState) {
                activity.runOnUiThread {
                    if (!activity.isFinishing && !activity.isDestroyed) {
                        activity.finish()
                    }
                }
            }
        }

        fun createIntent(context: Context, isPreview: Boolean): Intent =
            Intent(context.applicationContext, ChargingBoardActivity::class.java).apply {
                putExtra(EXTRA_IS_PREVIEW, isPreview)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION
            }
    }
}
