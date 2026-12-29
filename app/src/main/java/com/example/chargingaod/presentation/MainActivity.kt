package com.example.chargingaod.presentation

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.SwitchButton
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import androidx.wear.tooling.preview.devices.WearDevices
import com.example.chargingaod.data.BatteryStateMonitor
import com.example.chargingaod.data.SettingsRepository
import com.example.chargingaod.data.SystemAodMonitor
import com.example.chargingaod.data.WeatherRepository
import com.example.chargingaod.model.AtmospherePreviewMode
import com.example.chargingaod.model.BatteryInfo
import com.example.chargingaod.model.BoardSettings
import com.example.chargingaod.model.ClockStyle
import com.example.chargingaod.model.ColorTheme
import com.example.chargingaod.model.PresetCity
import com.example.chargingaod.model.RingIndicatorStyle
import com.example.chargingaod.model.RingSecondStyle
import com.example.chargingaod.model.WeatherCondition
import com.example.chargingaod.model.WeatherInfo
import com.example.chargingaod.presentation.board.ChargingBoardActivity
import com.example.chargingaod.presentation.board.ChargingBoardContent
import com.example.chargingaod.presentation.theme.ChargingAODTheme
import com.example.chargingaod.service.ChargingMonitorService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.ZoneId
import java.time.ZonedDateTime

private enum class ConfigScreen {
    HOME,
    STYLE_PICKER,
    THEME_PICKER,
    RING_SECOND_PICKER,
    RING_INDICATOR_PICKER,
    ATMOSPHERE_PREVIEW,
    CITY_PICKER,
    PERMISSIONS,
}

class MainActivity : ComponentActivity() {
    private var isStartedState by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SettingsRepository.ensureLoaded(this)
        WeatherRepository.ensureLoaded(this)
        val initialSettings = SettingsRepository.get(this)
        runCatching {
            ChargingMonitorService.sync(this, initialSettings.autoLaunchOnCharge)
        }

        val openSettingsExplicitly = intent?.getBooleanExtra(EXTRA_OPEN_SETTINGS, false) == true
        if (savedInstanceState == null &&
            !openSettingsExplicitly &&
            BatteryStateMonitor.isCurrentlyCharging(this) &&
            SystemAodMonitor.isSystemAodEnabled(this)
        ) {
            startActivity(ChargingBoardActivity.createIntent(this, isPreview = false))
            finish()
            return
        }

        setContent {
            ChargingAODTheme {
                ChargingConfigApp(isStarted = isStartedState)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        isStartedState = true
    }

    override fun onStop() {
        isStartedState = false
        super.onStop()
    }

    companion object {
        const val EXTRA_OPEN_SETTINGS = "extra_open_settings"

        fun createSettingsIntent(context: Context): Intent =
            Intent(context.applicationContext, MainActivity::class.java).apply {
                putExtra(EXTRA_OPEN_SETTINGS, true)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
    }
}

@Composable
private fun ChargingConfigApp(isStarted: Boolean = true) {
    val context = LocalContext.current
    val settings by SettingsRepository.settings.collectAsState()
    val weather by WeatherRepository.weather.collectAsState()
    val serviceRunning by ChargingMonitorService.isRunning.collectAsState()

    var currentScreen by remember { mutableStateOf(ConfigScreen.HOME) }
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    var battery by remember { mutableStateOf(BatteryStateMonitor.readBatteryInfo(context)) }
    var systemAodEnabled by remember { mutableStateOf(SystemAodMonitor.isSystemAodEnabled(context)) }

    DisposableEffect(context) {
        val observer = SystemAodMonitor.registerObserver(
            context = context,
            handler = Handler(Looper.getMainLooper()),
        ) { enabled ->
            systemAodEnabled = enabled
        }
        onDispose {
            SystemAodMonitor.unregisterObserver(context, observer)
        }
    }

    BackHandler(enabled = currentScreen != ConfigScreen.HOME) {
        currentScreen = ConfigScreen.HOME
    }

    LaunchedEffect(isStarted) {
        if (!isStarted) return@LaunchedEffect
        while (true) {
            now = ZonedDateTime.now()
            battery = BatteryStateMonitor.readBatteryInfo(context)
            delay(15_000L)
        }
    }

    LaunchedEffect(settings.presetCity) {
        WeatherRepository.refreshWeather(context, settings.presetCity, force = false)
    }

    AppScaffold {
        when (currentScreen) {
            ConfigScreen.HOME -> HomeConfigScreen(
                settings = settings,
                weather = weather,
                battery = battery,
                now = now,
                onLaunchFullPreview = {
                    context.startActivity(ChargingBoardActivity.createIntent(context, isPreview = true))
                },
                onOpenStylePicker = { currentScreen = ConfigScreen.STYLE_PICKER },
                onOpenThemePicker = { currentScreen = ConfigScreen.THEME_PICKER },
                onOpenRingSecondPicker = { currentScreen = ConfigScreen.RING_SECOND_PICKER },
                onOpenRingIndicatorPicker = { currentScreen = ConfigScreen.RING_INDICATOR_PICKER },
                onOpenAtmospherePreview = { currentScreen = ConfigScreen.ATMOSPHERE_PREVIEW },
                onToggleBurnIn = { enabled ->
                    SettingsRepository.update(context) { it.copy(burnInProtection = enabled) }
                },
                onToggle24Hour = { enabled ->
                    SettingsRepository.update(context) { it.copy(use24Hour = enabled) }
                },
                onToggleAutoLaunch = { enabled ->
                    SettingsRepository.update(context) { it.copy(autoLaunchOnCharge = enabled) }
                    runCatching { ChargingMonitorService.sync(context, enabled) }
                },
                onToggleAutoExit = { enabled ->
                    SettingsRepository.update(context) { it.copy(autoExitOnUnplug = enabled) }
                },
                onToggleAutoReturnIdle = { enabled ->
                    SettingsRepository.update(context) { it.copy(autoReturnOnIdle = enabled) }
                },
                systemAodEnabled = systemAodEnabled,
                onOpenPermissions = { currentScreen = ConfigScreen.PERMISSIONS },
            )

            ConfigScreen.STYLE_PICKER -> StylePickerScreen(
                settings = settings,
                weather = weather,
                battery = battery,
                now = now,
                onSelectStyle = { style ->
                    SettingsRepository.update(context) { it.copy(clockStyle = style) }
                },
                onBack = { currentScreen = ConfigScreen.HOME },
            )

            ConfigScreen.THEME_PICKER -> ThemePickerScreen(
                settings = settings,
                weather = weather,
                battery = battery,
                now = now,
                onSelectTheme = { theme ->
                    SettingsRepository.update(context) { it.copy(colorTheme = theme) }
                },
                onBack = { currentScreen = ConfigScreen.HOME },
            )

            ConfigScreen.RING_SECOND_PICKER -> RingSecondStylePickerScreen(
                settings = settings,
                weather = weather,
                battery = battery,
                now = now,
                isActive = isStarted,
                onSelectStyle = { style ->
                    SettingsRepository.update(context) { it.copy(ringSecondStyle = style) }
                },
                onBack = { currentScreen = ConfigScreen.HOME },
            )

            ConfigScreen.RING_INDICATOR_PICKER -> RingIndicatorStylePickerScreen(
                settings = settings,
                weather = weather,
                battery = battery,
                now = now,
                isActive = isStarted,
                onSelectStyle = { style ->
                    SettingsRepository.update(context) { it.copy(ringIndicatorStyle = style) }
                },
                onBack = { currentScreen = ConfigScreen.HOME },
            )

            ConfigScreen.ATMOSPHERE_PREVIEW -> AtmospherePreviewScreen(
                settings = settings,
                weather = weather,
                battery = battery,
                now = now,
                onSelectMode = { mode ->
                    SettingsRepository.update(context) { it.copy(atmospherePreviewMode = mode) }
                },
                onBack = { currentScreen = ConfigScreen.HOME },
            )

            ConfigScreen.CITY_PICKER -> CityPickerScreen(
                currentCity = settings.presetCity,
                onSelectCity = { city ->
                    SettingsRepository.update(context) { it.copy(presetCity = city) }
                    currentScreen = ConfigScreen.PERMISSIONS
                },
                onBack = { currentScreen = ConfigScreen.PERMISSIONS },
            )

            ConfigScreen.PERMISSIONS -> PermissionsAndWeatherScreen(
                settings = settings,
                weather = weather,
                serviceRunning = serviceRunning,
                systemAodEnabled = systemAodEnabled,
                onOpenCityPicker = { currentScreen = ConfigScreen.CITY_PICKER },
                onBack = { currentScreen = ConfigScreen.HOME },
            )
        }
    }
}

@Composable
private fun LiveMiniBoardPreview(
    settings: BoardSettings,
    battery: BatteryInfo,
    weather: WeatherInfo,
    now: ZonedDateTime,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(134.dp)
                .clip(CircleShape)
                .border(1.5.dp, Color(0xFF2B3545), CircleShape)
                .background(Color.Black)
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            ChargingBoardContent(
                settings = settings,
                battery = battery,
                liveWeather = weather,
                now = now,
                burnInStep = 0,
                isMiniPreview = true,
                isPreviewMode = true,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "点击表盘全屏预览",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun HomeConfigScreen(
    settings: BoardSettings,
    weather: WeatherInfo,
    battery: BatteryInfo,
    now: ZonedDateTime,
    onLaunchFullPreview: () -> Unit,
    onOpenStylePicker: () -> Unit,
    onOpenThemePicker: () -> Unit,
    onOpenRingSecondPicker: () -> Unit,
    onOpenRingIndicatorPicker: () -> Unit,
    onOpenAtmospherePreview: () -> Unit,
    onToggleBurnIn: (Boolean) -> Unit,
    onToggle24Hour: (Boolean) -> Unit,
    onToggleAutoLaunch: (Boolean) -> Unit,
    onToggleAutoExit: (Boolean) -> Unit,
    onToggleAutoReturnIdle: (Boolean) -> Unit,
    systemAodEnabled: Boolean,
    onOpenPermissions: () -> Unit,
) {
    val context = LocalContext.current
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()

    ScreenScaffold(scrollState = listState) { contentPadding ->
        TransformingLazyColumn(
            contentPadding = contentPadding,
            state = listState,
        ) {
            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                ) {
                    Text(text = "每日充电看板", fontWeight = FontWeight.Bold)
                }
            }

            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    LiveMiniBoardPreview(
                        settings = settings,
                        battery = battery,
                        weather = weather,
                        now = now,
                        onClick = onLaunchFullPreview,
                    )
                }
            }

            item {
                Button(
                    onClick = onLaunchFullPreview,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        secondaryContentColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                    ),
                    label = { Text("全屏预览看板") },
                    secondaryLabel = { Text("长按看板进入设置", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }

            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                ) {
                    Text("外观与动态主题")
                }
            }

            item {
                SettingItemButton(
                    title = "字体风格",
                    subtitle = settings.clockStyle.displayName,
                    spec = spec,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    onClick = onOpenStylePicker,
                )
            }

            item {
                SettingItemButton(
                    title = "配色方案",
                    subtitle = settings.colorTheme.displayName,
                    spec = spec,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    onClick = onOpenThemePicker,
                )
            }

            item {
                SettingItemButton(
                    title = "电量环秒针风格",
                    subtitle = settings.ringSecondStyle.displayName,
                    spec = spec,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    onClick = onOpenRingSecondPicker,
                )
            }

            item {
                SettingItemButton(
                    title = "电量环指针样式",
                    subtitle = settings.ringIndicatorStyle.displayName,
                    spec = spec,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    onClick = onOpenRingIndicatorPicker,
                )
            }

            item {
                SettingItemButton(
                    title = "早晚与天气演示",
                    subtitle = settings.atmospherePreviewMode.displayName,
                    spec = spec,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    onClick = onOpenAtmospherePreview,
                )
            }

            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                ) {
                    Text("显示与防烧屏")
                }
            }

            item {
                SwitchButton(
                    checked = settings.burnInProtection,
                    onCheckedChange = onToggleBurnIn,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                    label = { Text("防烧屏像素位移") },
                    secondaryLabel = { Text("每分钟微移防残影", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }

            item {
                SwitchButton(
                    checked = settings.use24Hour,
                    onCheckedChange = onToggle24Hour,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                    label = { Text("24 小时制") },
                )
            }

            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                ) {
                    Text("充电自动弹出")
                }
            }

            item {
                SwitchButton(
                    checked = settings.autoLaunchOnCharge,
                    onCheckedChange = onToggleAutoLaunch,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                    label = { Text("充电自动启动") },
                    secondaryLabel = { Text("插上充电器自动显示", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }

            item {
                SwitchButton(
                    checked = settings.autoExitOnUnplug,
                    onCheckedChange = onToggleAutoExit,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                    label = { Text("拔电自动退出") },
                    secondaryLabel = { Text("取下手表恢复正常", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }

            item {
                SwitchButton(
                    checked = settings.autoReturnOnIdle,
                    onCheckedChange = onToggleAutoReturnIdle,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                    label = { Text("返回桌面后自动恢复") },
                    secondaryLabel = { Text("回到表盘息屏后自动切回看板", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }

            item {
                SettingItemButton(
                    title = "系统息屏显示 (AOD)",
                    subtitle = if (systemAodEnabled) "已开启 · 充电时正常显示" else "已关闭 · 充电时不运行显示",
                    spec = spec,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    onClick = {
                        val intent = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(intent) }
                    },
                )
            }

            item {
                SettingItemButton(
                    title = "权限、城市与诊断",
                    subtitle = "${weather.cityName} · ${weather.temperatureC?.let { "${it}° " } ?: ""}${weather.description}",
                    spec = spec,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    onClick = onOpenPermissions,
                )
            }
        }
    }
}

@Composable
private fun StylePickerScreen(
    settings: BoardSettings,
    weather: WeatherInfo,
    battery: BatteryInfo,
    now: ZonedDateTime,
    onSelectStyle: (ClockStyle) -> Unit,
    onBack: () -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()

    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            EdgeButton(onClick = onBack) { Text("返回") }
        },
    ) { contentPadding ->
        TransformingLazyColumn(contentPadding = contentPadding, state = listState) {
            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                ) {
                    Text("选择字体风格")
                }
            }

            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(124.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, Color(0xFF2B3545), CircleShape),
                    ) {
                        ChargingBoardContent(
                            settings = settings,
                            battery = battery,
                            liveWeather = weather,
                            now = now,
                            burnInStep = 0,
                            isMiniPreview = true,
                            isPreviewMode = true,
                        )
                    }
                }
            }

            items(ClockStyle.entries.size) { index ->
                val style = ClockStyle.entries[index]
                val selected = style == settings.clockStyle
                SelectableOptionButton(
                    title = style.displayName,
                    subtitle = style.description,
                    selected = selected,
                    spec = spec,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    onClick = { onSelectStyle(style) },
                )
            }
        }
    }
}

@Composable
private fun ThemePickerScreen(
    settings: BoardSettings,
    weather: WeatherInfo,
    battery: BatteryInfo,
    now: ZonedDateTime,
    onSelectTheme: (ColorTheme) -> Unit,
    onBack: () -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()

    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            EdgeButton(onClick = onBack) { Text("返回") }
        },
    ) { contentPadding ->
        TransformingLazyColumn(contentPadding = contentPadding, state = listState) {
            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                ) {
                    Text("选择配色方案")
                }
            }

            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(124.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, Color(0xFF2B3545), CircleShape),
                    ) {
                        ChargingBoardContent(
                            settings = settings,
                            battery = battery,
                            liveWeather = weather,
                            now = now,
                            burnInStep = 0,
                            isMiniPreview = true,
                            isPreviewMode = true,
                        )
                    }
                }
            }

            items(ColorTheme.entries.size) { index ->
                val theme = ColorTheme.entries[index]
                val selected = theme == settings.colorTheme
                SelectableOptionButton(
                    title = theme.displayName,
                    subtitle = theme.description,
                    selected = selected,
                    spec = spec,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    onClick = { onSelectTheme(theme) },
                )
            }
        }
    }
}

@Composable
private fun RingSecondStylePickerScreen(
    settings: BoardSettings,
    weather: WeatherInfo,
    battery: BatteryInfo,
    now: ZonedDateTime,
    isActive: Boolean,
    onSelectStyle: (RingSecondStyle) -> Unit,
    onBack: () -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()

    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            EdgeButton(onClick = onBack) { Text("返回") }
        },
    ) { contentPadding ->
        TransformingLazyColumn(contentPadding = contentPadding, state = listState) {
            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                ) {
                    Text("选择秒针风格")
                }
            }

            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(124.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, Color(0xFF2B3545), CircleShape),
                    ) {
                        ChargingBoardContent(
                            settings = settings,
                            battery = battery,
                            liveWeather = weather,
                            now = now,
                            burnInStep = 0,
                            isMiniPreview = true,
                            isPreviewMode = true,
                            isBoardActive = isActive,
                            animateMiniRingSeconds = true,
                        )
                    }
                }
            }

            items(RingSecondStyle.entries.size) { index ->
                val style = RingSecondStyle.entries[index]
                val selected = style == settings.ringSecondStyle
                SelectableOptionButton(
                    title = style.displayName,
                    subtitle = style.description,
                    selected = selected,
                    spec = spec,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    onClick = { onSelectStyle(style) },
                )
            }
        }
    }
}

@Composable
private fun RingIndicatorStylePickerScreen(
    settings: BoardSettings,
    weather: WeatherInfo,
    battery: BatteryInfo,
    now: ZonedDateTime,
    isActive: Boolean,
    onSelectStyle: (RingIndicatorStyle) -> Unit,
    onBack: () -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()

    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            EdgeButton(onClick = onBack) { Text("返回") }
        },
    ) { contentPadding ->
        TransformingLazyColumn(contentPadding = contentPadding, state = listState) {
            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                ) {
                    Text("选择指针样式")
                }
            }

            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(124.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, Color(0xFF2B3545), CircleShape),
                    ) {
                        ChargingBoardContent(
                            settings = settings,
                            battery = battery,
                            liveWeather = weather,
                            now = now,
                            burnInStep = 0,
                            isMiniPreview = true,
                            isPreviewMode = true,
                            isBoardActive = isActive,
                            animateMiniRingSeconds = true,
                        )
                    }
                }
            }

            items(RingIndicatorStyle.entries.size) { index ->
                val style = RingIndicatorStyle.entries[index]
                val selected = style == settings.ringIndicatorStyle
                SelectableOptionButton(
                    title = style.displayName,
                    subtitle = style.description,
                    selected = selected,
                    spec = spec,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    onClick = { onSelectStyle(style) },
                )
            }
        }
    }
}

@Composable
private fun AtmospherePreviewScreen(
    settings: BoardSettings,
    weather: WeatherInfo,
    battery: BatteryInfo,
    now: ZonedDateTime,
    onSelectMode: (AtmospherePreviewMode) -> Unit,
    onBack: () -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()

    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            EdgeButton(onClick = onBack) { Text("返回") }
        },
    ) { contentPadding ->
        TransformingLazyColumn(contentPadding = contentPadding, state = listState) {
            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                ) {
                    Text("早晚与天气演示")
                }
            }

            item {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(124.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, Color(0xFF2B3545), CircleShape),
                    ) {
                        ChargingBoardContent(
                            settings = settings,
                            battery = battery,
                            liveWeather = weather,
                            now = now,
                            burnInStep = 0,
                            isMiniPreview = true,
                            isPreviewMode = true,
                        )
                    }
                }
            }

            items(AtmospherePreviewMode.entries.size) { index ->
                val mode = AtmospherePreviewMode.entries[index]
                val selected = mode == settings.atmospherePreviewMode
                SelectableOptionButton(
                    title = mode.displayName,
                    subtitle = if (mode == AtmospherePreviewMode.LIVE) "恢复跟随手表当前时间与天气" else "模拟该时段与天气的主题氛围",
                    selected = selected,
                    spec = spec,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    onClick = { onSelectMode(mode) },
                )
            }
        }
    }
}

@Composable
private fun CityPickerScreen(
    currentCity: PresetCity,
    onSelectCity: (PresetCity) -> Unit,
    onBack: () -> Unit,
) {
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()

    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            EdgeButton(onClick = onBack) { Text("返回") }
        },
    ) { contentPadding ->
        TransformingLazyColumn(contentPadding = contentPadding, state = listState) {
            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                ) {
                    Text("选择天气城市")
                }
            }
            items(PresetCity.entries.size) { index ->
                val city = PresetCity.entries[index]
                SelectableOptionButton(
                    title = city.displayName,
                    subtitle = if (city == PresetCity.AUTO) "优先使用手表定位" else "固定获取该城市天气",
                    selected = city == currentCity,
                    spec = spec,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    onClick = { onSelectCity(city) },
                )
            }
        }
    }
}

@Composable
private fun PermissionsAndWeatherScreen(
    settings: BoardSettings,
    weather: WeatherInfo,
    serviceRunning: Boolean,
    systemAodEnabled: Boolean,
    onOpenCityPicker: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberTransformingLazyColumnState()
    val spec = rememberTransformationSpec()

    var hasLocation by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION,
            ) == PackageManager.PERMISSION_GRANTED,
        )
    }
    var hasOverlay by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    val powerManager = remember { context.getSystemService(PowerManager::class.java) }
    var ignoringBatteryOpt by remember {
        mutableStateOf(powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true)
    }
    var weatherRefreshStatus by remember { mutableStateOf<String?>(null) }

    val locationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasLocation = granted
        if (granted) {
            scope.launch {
                WeatherRepository.refreshWeather(context, settings.presetCity, force = true)
            }
        }
    }

    LaunchedEffect(Unit) {
        hasOverlay = Settings.canDrawOverlays(context)
        ignoringBatteryOpt = powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
    }

    ScreenScaffold(
        scrollState = listState,
        edgeButton = {
            EdgeButton(onClick = onBack) { Text("返回") }
        },
    ) { contentPadding ->
        TransformingLazyColumn(contentPadding = contentPadding, state = listState) {
            item {
                ListHeader(
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    transformation = SurfaceTransformation(spec),
                ) {
                    Text("权限与状态诊断")
                }
            }

            item {
                SettingItemButton(
                    title = "后台充电监听",
                    subtitle = if (serviceRunning) "运行中 · 插电自动唤起" else "未运行（已关闭自动启动）",
                    spec = spec,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    onClick = {
                        ChargingMonitorService.sync(context, settings.autoLaunchOnCharge)
                    },
                )
            }

            item {
                SettingItemButton(
                    title = "系统息屏显示 (AOD)",
                    subtitle = if (systemAodEnabled) "已开启 · 充电时正常运行显示" else "已关闭 · 充电时不运行显示",
                    spec = spec,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    onClick = {
                        val intent = Intent(Settings.ACTION_DISPLAY_SETTINGS).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(intent) }
                    },
                )
            }

            item {
                SettingItemButton(
                    title = "悬浮窗弹出权限",
                    subtitle = if (hasOverlay) "已授权（插电直接全屏弹出）" else "未授权 · 点击尝试打开设置",
                    spec = spec,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    onClick = {
                        val intent = Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:${context.packageName}"),
                        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                        runCatching { context.startActivity(intent) }
                        hasOverlay = Settings.canDrawOverlays(context)
                    },
                )
            }

            item {
                SettingItemButton(
                    title = "忽略电池优化",
                    subtitle = if (ignoringBatteryOpt) "已加入白名单（后台保活）" else "未忽略 · 点击申请不受限",
                    spec = spec,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    onClick = {
                        val intent = Intent(
                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:${context.packageName}"),
                        ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                        runCatching { context.startActivity(intent) }
                        ignoringBatteryOpt =
                            powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
                    },
                )
            }

            item {
                SettingItemButton(
                    title = "天气城市设置",
                    subtitle = settings.presetCity.displayName,
                    spec = spec,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    onClick = onOpenCityPicker,
                )
            }

            item {
                SettingItemButton(
                    title = "位置权限（自动天气）",
                    subtitle = if (hasLocation) "已授权" else "未授权 · 点击申请或改选固定城市",
                    spec = spec,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    onClick = {
                        locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                    },
                )
            }

            item {
                SettingItemButton(
                    title = "立即刷新天气",
                    subtitle = weatherRefreshStatus
                        ?: "${weather.cityName} · ${weather.temperatureC?.let { "${it}° " } ?: "暂无温度"}${weather.description}",
                    spec = spec,
                    modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                    onClick = {
                        weatherRefreshStatus = "正在获取实时天气..."
                        scope.launch {
                            val result = WeatherRepository.refreshWeather(
                                context = context,
                                presetCity = settings.presetCity,
                                force = true,
                            )
                            weatherRefreshStatus = result.fold(
                                onSuccess = { info ->
                                    "${info.cityName} ${info.temperatureC ?: "--"}° ${info.description}（已更新）"
                                },
                                onFailure = { "刷新失败，请检查网络连接" },
                            )
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun TransformingLazyColumnItemScope.SettingItemButton(
    title: String,
    subtitle: String,
    spec: TransformationSpec,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier,
        transformation = SurfaceTransformation(spec),
        label = {
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        secondaryLabel = {
            Text(
                text = subtitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    )
}

@Composable
private fun TransformingLazyColumnItemScope.SelectableOptionButton(
    title: String,
    subtitle: String,
    selected: Boolean,
    spec: TransformationSpec,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        transformation = SurfaceTransformation(spec),
        colors = if (selected) {
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                secondaryContentColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
            )
        } else {
            ButtonDefaults.filledTonalButtonColors()
        },
        label = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (selected) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "✓",
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        },
        secondaryLabel = {
            Text(
                text = subtitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
    )
}

@Preview(
    name = "设置首页",
    device = WearDevices.LARGE_ROUND,
    showSystemUi = true,
)
@Composable
private fun HomeConfigPreview() {
    ChargingAODTheme {
        AppScaffold {
            HomeConfigScreen(
                settings = BoardSettings(),
                weather = WeatherInfo(
                    temperatureC = 22,
                    condition = WeatherCondition.PARTLY_CLOUDY,
                    description = "多云",
                    cityName = "上海",
                    isDay = true,
                ),
                battery = BatteryInfo(level = 76, isCharging = true),
                now = ZonedDateTime.of(2026, 12, 7, 18, 25, 0, 0, ZoneId.systemDefault()),
                onLaunchFullPreview = {},
                onOpenStylePicker = {},
                onOpenThemePicker = {},
                onOpenRingSecondPicker = {},
                onOpenRingIndicatorPicker = {},
                onOpenAtmospherePreview = {},
                onToggleBurnIn = {},
                onToggle24Hour = {},
                onToggleAutoLaunch = {},
                onToggleAutoExit = {},
                onToggleAutoReturnIdle = {},
                systemAodEnabled = true,
                onOpenPermissions = {},
            )
        }
    }
}
