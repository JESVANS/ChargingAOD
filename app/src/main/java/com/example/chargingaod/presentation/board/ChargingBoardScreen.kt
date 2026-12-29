package com.example.chargingaod.presentation.board

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Text
import androidx.wear.tooling.preview.devices.WearDevices
import com.example.chargingaod.model.AtmospherePreviewMode
import com.example.chargingaod.model.BatteryInfo
import com.example.chargingaod.model.BoardSettings
import com.example.chargingaod.model.ClockStyle
import com.example.chargingaod.model.ColorTheme
import com.example.chargingaod.model.RingIndicatorStyle
import com.example.chargingaod.model.RingSecondStyle
import com.example.chargingaod.model.TimeOfDayPeriod
import com.example.chargingaod.model.WeatherCondition
import com.example.chargingaod.model.WeatherInfo
import com.example.chargingaod.presentation.theme.BoardPalette
import com.example.chargingaod.presentation.theme.ChargingAODTheme
import com.example.chargingaod.presentation.theme.resolveBoardPalette
import kotlinx.coroutines.delay
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.TextStyle as JavaTextStyle
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/**
 * 看板入场动画与背景微动效参数配置（修改此处数值后可在 IDE 预览中实时调试效果）
 */
object BoardMotionConfig {
    // 全局动画倍速（1.0f 为原速，0.3f 为 0.3 倍慢速，调大加快、调小放慢）
    const val ANIMATION_SPEED = 0.3f

    // 帧率控制（入场 60fps -> 动态背景 24fps -> 连续扫秒 20fps / 跳秒脉冲 12fps -> 静态跳秒 1fps -> 后台 0fps）
    const val ENTRY_TARGET_FPS = 60
    const val IDLE_BACKGROUND_FPS = 24
    const val IDLE_SECOND_HAND_FPS = 20
    const val IDLE_PULSE_ONLY_FPS = 12

    fun scaledMs(baseMs: Int): Int =
        (baseMs / ANIMATION_SPEED.coerceAtLeast(0.05f)).toInt()

    // 1. 背景天空与外环轨道
    const val BG_FADE_DURATION_MS = 560
    const val RING_TRACK_DURATION_MS = 320
    const val RING_SWEEP_DELAY_MS = 80
    const val RING_SWEEP_DURATION_MS = 780
    const val RING_ENTRY_SECOND_LEAD_MS = 3000L
    const val RING_TICK_DURATION_MS = 220

    // 2. 中心冒号先现 -> 时/分向左右两边弹出
    const val COLON_DELAY_MS = 90
    const val COLON_DURATION_MS = 220
    const val DIGITS_SPREAD_DELAY_MS = 250
    const val DIGITS_SPREAD_DURATION_MS = 420
    const val DIGITS_SPREAD_OFFSET_DP = 24f

    // 3. 底部电量文字淡入
    const val BATTERY_TEXT_DELAY_MS = 430
    const val BATTERY_TEXT_DURATION_MS = 400

    // 4. 时间弹出后：日期从中心向下滑出 + 时间微微上顶 + 顶部天气下滑到位
    const val AFTER_CLOCK_DELAY_MS = 600
    const val CLOCK_NUDGE_DURATION_MS = 360
    const val CLOCK_NUDGE_UP_DP = 9f
    const val DATE_SLIDE_DURATION_MS = 380
    const val DATE_SLIDE_OFFSET_DP = 14f
    const val WEATHER_SLIDE_DURATION_MS = 400
    const val WEATHER_SLIDE_OFFSET_DP = 18f

    // 5. 旋转、呼吸脉冲与背景天气/星点循环周期
    const val ROTATION_DURATION_MS = 350
    const val RING_PULSE_DURATION_MS = 3200
    const val AMBIENT_LOOP_DURATION_MS = 12000

    // 6. 潮流点阵体独立入场与数字切换动画参数
    const val DOT_MATRIX_GRID_DELAY_MS = 40
    const val DOT_MATRIX_GRID_DURATION_MS = 240
    const val DOT_MATRIX_LIT_DELAY_MS = 300
    const val DOT_MATRIX_LIT_DURATION_MS = 620
    const val DOT_MATRIX_DATE_DELAY_MS = 640
    const val DOT_MATRIX_DATE_DURATION_MS = 360
    const val DOT_MATRIX_SWITCH_BASE_MS = 160
    const val DOT_MATRIX_SWITCH_PER_STEP_MS = 42

    // 7. 三星经典 & 极简镂空描边 数字切换（擦除 + 书写）动画参数
    const val STROKE_SWITCH_DURATION_MS = 420
    const val HOLLOW_EDGE_SWITCH_DURATION_MS = 460
}

private enum class BoardEntryState {
    HIDDEN,
    SHOWN,
}

@Composable
fun ChargingBoardContent(
    settings: BoardSettings,
    battery: BatteryInfo,
    liveWeather: WeatherInfo,
    now: ZonedDateTime,
    burnInStep: Int,
    rotationDegrees: Float = 0f,
    enterAnimationKey: Int = 0,
    isMiniPreview: Boolean,
    isPreviewMode: Boolean = false,
    isBoardActive: Boolean = true,
    playEntryAnimation: Boolean = !isMiniPreview,
    animateMiniRingSeconds: Boolean = false,
    onTapOverride: (() -> Unit)? = null,
    onOpenSettingsClick: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val previewMode = settings.atmospherePreviewMode
    val effectiveHour = previewMode.demoHour ?: now.hour
    val effectiveWeather = previewMode.demoWeather ?: liveWeather
    val timeOfDay = TimeOfDayPeriod.fromHour(effectiveHour)
    val palette = remember(settings.colorTheme, timeOfDay, effectiveWeather.condition) {
        resolveBoardPalette(
            theme = settings.colorTheme,
            timeOfDay = timeOfDay,
            weather = effectiveWeather.condition,
        )
    }

    var targetRotation by remember { mutableFloatStateOf(rotationDegrees) }
    LaunchedEffect(rotationDegrees) {
        val currentNorm = ((targetRotation % 360f) + 360f) % 360f
        var delta = rotationDegrees - currentNorm
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        targetRotation += delta
    }
    val animatedRotation by animateFloatAsState(
        targetValue = targetRotation,
        animationSpec = tween(
            durationMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.ROTATION_DURATION_MS),
            easing = FastOutSlowInEasing,
        ),
        label = "boardAutoRotation",
    )

    // Choreographed staggered entry animations via rememberTransition (supports IDE Animation Preview!)
    val transitionState = remember(enterAnimationKey, playEntryAnimation) {
        MutableTransitionState(
            if (playEntryAnimation) BoardEntryState.HIDDEN else BoardEntryState.SHOWN,
        ).apply {
            targetState = BoardEntryState.SHOWN
        }
    }
    val entryTransition = rememberTransition(transitionState, label = "看板入场编排")

    val bgProgress by entryTransition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.BG_FADE_DURATION_MS),
                easing = FastOutSlowInEasing,
            )
        },
        label = "1_背景天空淡入",
    ) { if (it == BoardEntryState.SHOWN) 1f else 0f }

    val ringTrackProgress by entryTransition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.RING_TRACK_DURATION_MS),
                easing = FastOutSlowInEasing,
            )
        },
        label = "2_电量底环淡入",
    ) { if (it == BoardEntryState.SHOWN) 1f else 0f }

    val ringSweepProgress by entryTransition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.RING_SWEEP_DURATION_MS),
                delayMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.RING_SWEEP_DELAY_MS),
                easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f),
            )
        },
        label = "3_电量进度环扫出",
    ) { if (it == BoardEntryState.SHOWN) 1f else 0f }

    val colonProgress by entryTransition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.COLON_DURATION_MS),
                delayMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.COLON_DELAY_MS),
                easing = FastOutSlowInEasing,
            )
        },
        label = "4_中心冒号弹出",
    ) { if (it == BoardEntryState.SHOWN) 1f else 0f }

    val digitsSpreadProgress by entryTransition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.DIGITS_SPREAD_DURATION_MS),
                delayMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.DIGITS_SPREAD_DELAY_MS),
                easing = CubicBezierEasing(0.18f, 1.22f, 0.32f, 1f),
            )
        },
        label = "5_时分向左右弹出",
    ) { if (it == BoardEntryState.SHOWN) 1f else 0f }

    val batteryTextProgress by entryTransition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.BATTERY_TEXT_DURATION_MS),
                delayMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.BATTERY_TEXT_DELAY_MS),
                easing = FastOutSlowInEasing,
            )
        },
        label = "6_电量文字淡入",
    ) { if (it == BoardEntryState.SHOWN) 1f else 0f }

    val clockNudgeProgress by entryTransition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.CLOCK_NUDGE_DURATION_MS),
                delayMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.AFTER_CLOCK_DELAY_MS),
                easing = FastOutSlowInEasing,
            )
        },
        label = "7_时间微微上顶",
    ) { if (it == BoardEntryState.SHOWN) 1f else 0f }

    val dateProgress by entryTransition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.DATE_SLIDE_DURATION_MS),
                delayMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.AFTER_CLOCK_DELAY_MS),
                easing = FastOutSlowInEasing,
            )
        },
        label = "8_日期向下滑出",
    ) { if (it == BoardEntryState.SHOWN) 1f else 0f }

    val weatherProgress by entryTransition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.WEATHER_SLIDE_DURATION_MS),
                delayMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.AFTER_CLOCK_DELAY_MS),
                easing = FastOutSlowInEasing,
            )
        },
        label = "9_天气早晚下滑到位",
    ) { if (it == BoardEntryState.SHOWN) 1f else 0f }

    val dotMatrixGridProgress by entryTransition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.DOT_MATRIX_GRID_DURATION_MS),
                delayMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.DOT_MATRIX_GRID_DELAY_MS),
                easing = FastOutSlowInEasing,
            )
        },
        label = "10_点阵暗点到位",
    ) { if (it == BoardEntryState.SHOWN) 1f else 0f }

    val dotMatrixLitProgress by entryTransition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.DOT_MATRIX_LIT_DURATION_MS),
                delayMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.DOT_MATRIX_LIT_DELAY_MS),
                easing = LinearEasing,
            )
        },
        label = "11_点阵亮点随机点亮",
    ) { if (it == BoardEntryState.SHOWN) 1f else 0f }

    val dotMatrixDateProgress by entryTransition.animateFloat(
        transitionSpec = {
            tween(
                durationMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.DOT_MATRIX_DATE_DURATION_MS),
                delayMillis = BoardMotionConfig.scaledMs(BoardMotionConfig.DOT_MATRIX_DATE_DELAY_MS),
                easing = FastOutSlowInEasing,
            )
        },
        label = "12_点阵日期直接淡入",
    ) { if (it == BoardEntryState.SHOWN) 1f else 0f }

    var showTapHint by remember { mutableStateOf(false) }

    if (!isMiniPreview) {
        LaunchedEffect(showTapHint) {
            if (showTapHint) {
                delay(2000L)
                showTapHint = false
            }
        }
    }

    val burnInEnabled = !isMiniPreview && settings.burnInProtection
    val targetOffsetX = if (burnInEnabled) {
        (sin(burnInStep * 0.45) * 4.0f).dp
    } else {
        0.dp
    }
    val targetOffsetY = if (burnInEnabled) {
        (cos(burnInStep * 0.35) * 4.0f).dp
    } else {
        0.dp
    }
    val offsetX by animateDpAsState(
        targetValue = targetOffsetX,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "burnInX",
    )
    val offsetY by animateDpAsState(
        targetValue = targetOffsetY,
        animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
        label = "burnInY",
    )

    val isInspectionMode = LocalInspectionMode.current
    val entryStartWallMs = remember(enterAnimationKey, playEntryAnimation) {
        if (isInspectionMode && !playEntryAnimation) {
            now.toInstant().toEpochMilli()
        } else {
            System.currentTimeMillis()
        }
    }
    val ringEntryAnchorWallMs = remember(entryStartWallMs, playEntryAnimation) {
        if (playEntryAnimation) {
            entryStartWallMs + BoardMotionConfig.RING_ENTRY_SECOND_LEAD_MS
        } else {
            entryStartWallMs
        }
    }
    val firstLiveTickWallMs = remember(ringEntryAnchorWallMs) {
        (Math.floorDiv(ringEntryAnchorWallMs, 1000L) + 1L) * 1000L
    }
    val currentFirstLiveTickWallMs by rememberUpdatedState(firstLiveTickWallMs)
    val currentPlayEntryAnimation by rememberUpdatedState(playEntryAnimation)
    val liveWallMsState = remember(enterAnimationKey, playEntryAnimation) {
        mutableLongStateOf(entryStartWallMs)
    }
    val activeLiveWallMsState by rememberUpdatedState(liveWallMsState)
    val miniPreviewNowMs = if (isMiniPreview) now.toInstant().toEpochMilli() else 0L

    val ringPulseState = remember { mutableFloatStateOf(1.0f) }
    val ambientPhaseState = remember { mutableFloatStateOf(0.35f) }
    val isEntryRunning by rememberUpdatedState(
        playEntryAnimation && entryTransition.currentState != BoardEntryState.SHOWN,
    )
    val shouldPulseRing by rememberUpdatedState(battery.isCharging && !battery.isFull)
    val hasAnimatedBackdrop by rememberUpdatedState(
        effectiveWeather.condition != WeatherCondition.CLEAR || timeOfDay == TimeOfDayPeriod.NIGHT,
    )

    val currentRingSecondStyle by rememberUpdatedState(settings.ringSecondStyle)
    val shouldRunAnimationLoop = (!isMiniPreview || animateMiniRingSeconds) && isBoardActive

    if (shouldRunAnimationLoop) {
        LaunchedEffect(isMiniPreview, animateMiniRingSeconds, isBoardActive, settings.ringSecondStyle) {
            val ambientPeriodMs =
                BoardMotionConfig.scaledMs(BoardMotionConfig.AMBIENT_LOOP_DURATION_MS).coerceAtLeast(1)
            val pulseHalfPeriodMs =
                BoardMotionConfig.scaledMs(BoardMotionConfig.RING_PULSE_DURATION_MS).coerceAtLeast(1)
            val startOffsetMs = (ambientPeriodMs * 0.35f).toLong()
            val startNanos = System.nanoTime()

            while (true) {
                val animatingBackdrop = !isMiniPreview && (isEntryRunning || hasAnimatedBackdrop)
                val pulsingRing = !isMiniPreview && shouldPulseRing
                val secondStyle = currentRingSecondStyle
                val nowWallMs = System.currentTimeMillis()
                val activeMs = (System.nanoTime() - startNanos) / 1_000_000L

                activeLiveWallMsState.longValue = nowWallMs

                if (animatingBackdrop) {
                    val phaseMs = activeMs + startOffsetMs
                    ambientPhaseState.floatValue =
                        (phaseMs % ambientPeriodMs).toFloat() / ambientPeriodMs.toFloat()
                }
                ringPulseState.floatValue = if (pulsingRing) {
                    0.90f + 0.10f * cos(PI * activeMs.toDouble() / pulseHalfPeriodMs).toFloat()
                } else {
                    1.0f
                }

                val delayMs = when {
                    !isMiniPreview && isEntryRunning -> {
                        (1000L / BoardMotionConfig.ENTRY_TARGET_FPS).coerceAtLeast(16L)
                    }

                    secondStyle == RingSecondStyle.SWEEP -> {
                        val targetFps = if (animatingBackdrop) {
                            BoardMotionConfig.IDLE_BACKGROUND_FPS
                        } else {
                            BoardMotionConfig.IDLE_SECOND_HAND_FPS
                        }
                        (1000L / targetFps.coerceAtLeast(1)).coerceAtLeast(16L)
                    }

                    else -> {
                        // TICKING: 60fps during the 220ms mechanical tick swing, then low-power wait to next second (+2ms buffer)
                        val millisInSecond = Math.floorMod(nowWallMs, 1000L)
                        val msToNextSecond = (1000L - millisInSecond) + 2L
                        val inActiveTick = millisInSecond < BoardMotionConfig.RING_TICK_DURATION_MS &&
                            (!currentPlayEntryAnimation || nowWallMs >= currentFirstLiveTickWallMs)
                        when {
                            inActiveTick -> (1000L / BoardMotionConfig.ENTRY_TARGET_FPS).coerceAtLeast(16L)

                            animatingBackdrop -> minOf(
                                (1000L / BoardMotionConfig.IDLE_BACKGROUND_FPS).coerceAtLeast(16L),
                                msToNextSecond,
                            )

                            pulsingRing -> minOf(
                                (1000L / BoardMotionConfig.IDLE_PULSE_ONLY_FPS).coerceAtLeast(16L),
                                msToNextSecond,
                            )

                            else -> msToNextSecond
                        }
                    }
                }
                delay(delayMs)
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        val diameter = min(maxWidth, maxHeight)
        val scale = (diameter / 206.dp).coerceIn(0.45f, 1.35f)
        fun dpS(base: Float): Dp = (base * scale).dp
        fun spS(base: Float): TextUnit = (base * scale).sp

        val gestureModifier = if (!isMiniPreview) {
            Modifier.pointerInput(onTapOverride) {
                detectTapGestures(
                    onTap = {
                        if (onTapOverride != null) {
                            onTapOverride()
                        } else {
                            showTapHint = true
                        }
                    },
                    onLongPress = {
                        showTapHint = false
                        onOpenSettingsClick()
                    },
                )
            }
        } else {
            Modifier
        }

        Box(
            modifier = Modifier
                .size(diameter)
                .clip(CircleShape)
                .graphicsLayer { rotationZ = animatedRotation }
                .then(gestureModifier),
            contentAlignment = Alignment.Center,
        ) {
            // Layer 1 & 2: Time-of-Day × Weather Fused Sky Backdrop + Animated Outer Charging Ring
            BoardBackdropAndRingCanvas(
                palette = palette,
                timeOfDay = timeOfDay,
                weatherCondition = effectiveWeather.condition,
                isDay = effectiveWeather.isDay && timeOfDay != TimeOfDayPeriod.NIGHT,
                batteryLevel = battery.level,
                ringAlphaProvider = { ringPulseState.floatValue },
                ringStartAngleProvider = {
                    val isStaticInspection = isInspectionMode &&
                        !playEntryAnimation &&
                        !animateMiniRingSeconds &&
                        liveWallMsState.longValue == entryStartWallMs
                    when {
                        isMiniPreview && !animateMiniRingSeconds -> {
                            secondHandStartAngleDegrees(
                                epochMillis = miniPreviewNowMs,
                                style = settings.ringSecondStyle,
                                animateTickTransition = false,
                            )
                        }

                        isStaticInspection -> {
                            secondHandStartAngleDegrees(
                                epochMillis = liveWallMsState.longValue,
                                style = settings.ringSecondStyle,
                                animateTickTransition = false,
                            )
                        }

                        playEntryAnimation && settings.ringSecondStyle == RingSecondStyle.TICKING -> {
                            val liveMs = liveWallMsState.longValue
                            if (liveMs < firstLiveTickWallMs) {
                                secondHandStartAngleDegrees(
                                    epochMillis = ringEntryAnchorWallMs,
                                    style = RingSecondStyle.TICKING,
                                    animateTickTransition = false,
                                )
                            } else {
                                secondHandStartAngleDegrees(
                                    epochMillis = liveMs,
                                    style = RingSecondStyle.TICKING,
                                    animateTickTransition = true,
                                )
                            }
                        }

                        playEntryAnimation -> {
                            secondHandStartAngleDegrees(
                                epochMillis = maxOf(liveWallMsState.longValue, ringEntryAnchorWallMs),
                                style = settings.ringSecondStyle,
                                animateTickTransition = false,
                            )
                        }

                        else -> {
                            secondHandStartAngleDegrees(
                                epochMillis = liveWallMsState.longValue,
                                style = settings.ringSecondStyle,
                                animateTickTransition = true,
                            )
                        }
                    }
                },
                ringIndicatorStyle = settings.ringIndicatorStyle,
                bgAlpha = bgProgress,
                ringTrackAlpha = ringTrackProgress,
                ringSweepProgress = ringSweepProgress,
                ambientPhaseProvider = { ambientPhaseState.floatValue },
                ringInset = dpS(6.5f + if (burnInEnabled && burnInStep % 2 == 1) 0.8f else 0f),
                ringStroke = dpS(5.0f),
            )

            // Layer 3: Central Daily Board Content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .offset(x = offsetX, y = offsetY)
                    .padding(horizontal = dpS(20f), vertical = dpS(25f)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                TopWeatherAtmosphereStrip(
                    weather = effectiveWeather,
                    timeOfDay = timeOfDay,
                    isDemo = previewMode != AtmospherePreviewMode.LIVE,
                    palette = palette,
                    scale = scale,
                    progress = weatherProgress,
                )

                CenterClockAndDateBlock(
                    clockStyle = settings.clockStyle,
                    now = now,
                    effectiveHour = effectiveHour,
                    use24Hour = settings.use24Hour,
                    palette = palette,
                    scale = scale,
                    enterAnimationKey = enterAnimationKey,
                    colonProgress = colonProgress,
                    digitsSpreadProgress = digitsSpreadProgress,
                    dateProgress = dateProgress,
                    clockNudgeProgress = clockNudgeProgress,
                    dotMatrixGridProgress = dotMatrixGridProgress,
                    dotMatrixLitProgress = dotMatrixLitProgress,
                    dotMatrixDateProgress = dotMatrixDateProgress,
                )

                BottomChargingTelemetry(
                    battery = battery,
                    isPreviewMode = isPreviewMode,
                    palette = palette,
                    scale = scale,
                    progress = batteryTextProgress,
                )
            }

            if (!isMiniPreview) {
                AnimatedVisibility(
                    visible = showTapHint,
                    enter = fadeIn(tween(200)),
                    exit = fadeOut(tween(300)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = dpS(14f)),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xCC16181D))
                            .padding(horizontal = dpS(10f), vertical = dpS(4f)),
                    ) {
                        Text(
                            text = "长按进入设置",
                            color = Color(0xFFD1D5DB),
                            fontSize = spS(10.5f),
                        )
                    }
                }
            }
        }
    }
}

private val RING_START_DOT_COLOR = Color(0xFFFF3B30)
private val RING_TICK_EASING = CubicBezierEasing(0.20f, 1.40f, 0.32f, 1.0f)

private fun secondHandStartAngleDegrees(
    epochMillis: Long,
    style: RingSecondStyle,
    animateTickTransition: Boolean = true,
): Float {
    val millisInMinute = Math.floorMod(epochMillis, 60_000L)
    val seconds = when (style) {
        RingSecondStyle.TICKING -> {
            val currentSecond = (millisInMinute / 1000L).toFloat()
            if (!animateTickTransition) {
                currentSecond
            } else {
                val millisInSecond = (millisInMinute % 1000L).toInt()
                val durationMs = BoardMotionConfig.RING_TICK_DURATION_MS
                if (millisInSecond < durationMs) {
                    val fraction = RING_TICK_EASING.transform(
                        millisInSecond.toFloat() / durationMs.toFloat(),
                    )
                    (currentSecond - 1f) + fraction
                } else {
                    currentSecond
                }
            }
        }

        RingSecondStyle.SWEEP -> millisInMinute / 1000f
    }
    return -90f + seconds * 6f
}

// Static primitive coordinate tables to avoid per-frame allocations inside Canvas draw loops
private val STAR_DATA = floatArrayOf(
    0.22f, 0.22f, 0.0f,
    0.32f, 0.14f, 0.25f,
    0.45f, 0.10f, 0.5f,
    0.58f, 0.15f, 0.75f,
    0.80f, 0.28f, 0.35f,
    0.18f, 0.36f, 0.65f,
    0.84f, 0.42f, 0.15f,
    0.26f, 0.76f, 0.85f,
)
private val FOG_Y_RATIOS = floatArrayOf(0.22f, 0.33f, 0.72f)
private val RAIN_X_RATIOS = floatArrayOf(0.20f, 0.29f, 0.39f, 0.61f, 0.71f, 0.80f)
private val SNOW_DATA = floatArrayOf(
    0.22f, 0.0f,
    0.34f, 0.18f,
    0.48f, 0.36f,
    0.62f, 0.52f,
    0.76f, 0.70f,
    0.27f, 0.62f,
    0.70f, 0.28f,
    0.55f, 0.84f,
)

private class BackdropBrushCache {
    var width: Float = -1f
    var height: Float = -1f
    var palette: BoardPalette? = null
    var timeOfDay: TimeOfDayPeriod? = null
    var weatherCondition: WeatherCondition? = null
    var skyBrush: Brush? = null
    var scrimBrush: Brush? = null
    var celestialBrush: Brush? = null
    var celestialCenter: Offset = Offset.Zero
    var celestialRadius: Float = 0f
    var stormFlashBrush: Brush? = null
    var stormFlashCenter: Offset = Offset.Zero
    var stormFlashRadius: Float = 0f

    fun ensureUpdated(
        w: Float,
        h: Float,
        minDim: Float,
        p: BoardPalette,
        tod: TimeOfDayPeriod,
        wc: WeatherCondition,
    ) {
        if (width == w && height == h && palette === p && timeOfDay == tod && weatherCondition == wc) {
            return
        }
        width = w
        height = h
        palette = p
        timeOfDay = tod
        weatherCondition = wc

        val topWeight = when (tod) {
            TimeOfDayPeriod.NIGHT -> 0.56f
            TimeOfDayPeriod.SUNSET, TimeOfDayPeriod.DAWN -> 0.62f
            else -> 0.68f
        }
        skyBrush = Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to p.skyTopColor.copy(alpha = 0.85f),
                0.36f to p.skyHorizonColor.copy(alpha = 0.34f * topWeight),
                0.72f to p.auraColor.copy(alpha = 0.14f),
                1.0f to Color.Transparent,
            ),
            startY = 0f,
            endY = h,
        )

        val scrimCenter = Offset(w * 0.5f, h * 0.52f)
        val scrimRadius = minDim * 0.46f
        scrimBrush = Brush.radialGradient(
            colors = listOf(
                Color.Black.copy(alpha = 0.34f),
                Color.Black.copy(alpha = 0.14f),
                Color.Transparent,
            ),
            center = scrimCenter,
            radius = scrimRadius,
        )

        val overcastDamp = when (wc) {
            WeatherCondition.CLEAR -> 1.0f
            WeatherCondition.PARTLY_CLOUDY -> 0.72f
            WeatherCondition.OVERCAST, WeatherCondition.FOG -> 0.38f
            WeatherCondition.RAIN, WeatherCondition.STORM -> 0.34f
            WeatherCondition.SNOW -> 0.55f
        }
        val auraAlpha = p.auraAlpha
        when (tod) {
            TimeOfDayPeriod.DAWN -> {
                celestialCenter = Offset(w * 0.28f, h * 0.28f)
                celestialRadius = minDim * 0.54f
                celestialBrush = Brush.radialGradient(
                    colors = listOf(
                        p.skyHorizonColor.copy(alpha = auraAlpha * 1.05f * overcastDamp),
                        p.auraColor.copy(alpha = auraAlpha * 0.45f * overcastDamp),
                        Color.Transparent,
                    ),
                    center = celestialCenter,
                    radius = celestialRadius,
                )
            }

            TimeOfDayPeriod.MORNING, TimeOfDayPeriod.AFTERNOON -> {
                val sunX = if (tod == TimeOfDayPeriod.MORNING) 0.34f else 0.64f
                celestialCenter = Offset(w * sunX, h * 0.22f)
                celestialRadius = minDim * 0.58f
                celestialBrush = Brush.radialGradient(
                    colors = listOf(
                        p.ambientAccentColor.copy(alpha = auraAlpha * 0.95f * overcastDamp),
                        p.skyHorizonColor.copy(alpha = auraAlpha * 0.42f * overcastDamp),
                        Color.Transparent,
                    ),
                    center = celestialCenter,
                    radius = celestialRadius,
                )
            }

            TimeOfDayPeriod.SUNSET -> {
                celestialCenter = Offset(w * 0.68f, h * 0.30f)
                celestialRadius = minDim * 0.60f
                celestialBrush = Brush.radialGradient(
                    colors = listOf(
                        p.skyHorizonColor.copy(alpha = auraAlpha * 1.1f * overcastDamp),
                        p.auraColor.copy(alpha = auraAlpha * 0.50f * overcastDamp),
                        Color.Transparent,
                    ),
                    center = celestialCenter,
                    radius = celestialRadius,
                )
            }

            TimeOfDayPeriod.NIGHT -> {
                celestialCenter = Offset(w * 0.72f, h * 0.22f)
                celestialRadius = minDim * 0.50f
                celestialBrush = Brush.radialGradient(
                    colors = listOf(
                        p.ambientAccentColor.copy(alpha = auraAlpha * 0.82f * overcastDamp),
                        p.skyHorizonColor.copy(alpha = auraAlpha * 0.38f * overcastDamp),
                        Color.Transparent,
                    ),
                    center = celestialCenter,
                    radius = celestialRadius,
                )
            }
        }

        stormFlashCenter = Offset(w * 0.5f, h * 0.18f)
        stormFlashRadius = minDim * 0.45f
        stormFlashBrush = if (wc == WeatherCondition.STORM) {
            Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFACC15).copy(alpha = 0.22f),
                    Color.Transparent,
                ),
                center = stormFlashCenter,
                radius = stormFlashRadius,
            )
        } else {
            null
        }
    }
}

@Composable
private fun BoardBackdropAndRingCanvas(
    palette: BoardPalette,
    timeOfDay: TimeOfDayPeriod,
    weatherCondition: WeatherCondition,
    isDay: Boolean,
    batteryLevel: Int,
    ringAlphaProvider: () -> Float,
    ringStartAngleProvider: () -> Float,
    ringIndicatorStyle: RingIndicatorStyle,
    bgAlpha: Float,
    ringTrackAlpha: Float,
    ringSweepProgress: Float,
    ambientPhaseProvider: () -> Float,
    ringInset: Dp,
    ringStroke: Dp,
) {
    val brushCache = remember { BackdropBrushCache() }
    val pointerPath = remember { Path() }

    Canvas(modifier = Modifier.fillMaxSize()) {
        drawRect(color = palette.background)

        val alphaMul = bgAlpha.coerceIn(0f, 1f)
        if (alphaMul > 0.01f) {
            brushCache.ensureUpdated(
                w = size.width,
                h = size.height,
                minDim = size.minDimension,
                p = palette,
                tod = timeOfDay,
                wc = weatherCondition,
            )
            val ambientPhase = ambientPhaseProvider()

            // 1. Multi-stop sky dome gradient fusing time-of-day zenith & horizon
            brushCache.skyBrush?.let { brush ->
                drawRect(brush = brush, alpha = alphaMul)
            }

            // 2. Time-of-day celestial halo (sun / sunset horizon / moon & stars)
            drawCelestialLayer(
                brushCache = brushCache,
                palette = palette,
                timeOfDay = timeOfDay,
                weatherCondition = weatherCondition,
                isDay = isDay,
                ambientPhase = ambientPhase,
                alphaMul = alphaMul,
            )

            // 3. Weather fusion layer (clouds / fog / rain / storm / snow)
            drawWeatherFusionLayer(
                brushCache = brushCache,
                palette = palette,
                weatherCondition = weatherCondition,
                ambientPhase = ambientPhase,
                alphaMul = alphaMul,
            )

            // 4. Center dark scrim preserving crisp contrast behind enlarged numerals
            brushCache.scrimBrush?.let { scrim ->
                drawCircle(
                    brush = scrim,
                    radius = size.minDimension * 0.46f,
                    center = Offset(size.width * 0.5f, size.height * 0.52f),
                    alpha = alphaMul,
                )
            }
        }

        val ringAlpha = ringAlphaProvider()
        val insetPx = ringInset.toPx()
        val strokePx = ringStroke.toPx()
        val arcTopLeft = Offset(insetPx, insetPx)
        val arcSize = Size(size.width - insetPx * 2f, size.height - insetPx * 2f)

        // Track ring
        drawArc(
            color = palette.ringTrack.copy(alpha = ringTrackAlpha.coerceIn(0f, 1f)),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = strokePx),
        )

        val clampedLevel = batteryLevel.coerceIn(0, 100)
        val fullSweep = (360f * (clampedLevel / 100f))
            .coerceAtLeast(if (clampedLevel > 0) 3f else 0f)
        val animatedSweep = fullSweep * ringSweepProgress.coerceIn(0f, 1f)
        if (animatedSweep > 0.5f) {
            val startAngle = ringStartAngleProvider()
            drawArc(
                color = palette.ringGlow.copy(alpha = 0.32f * ringAlpha),
                startAngle = startAngle,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokePx * 2.0f, cap = StrokeCap.Round),
            )

            drawArc(
                color = palette.ringActive.copy(alpha = ringAlpha),
                startAngle = startAngle,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )

            val ringRadius = (size.minDimension - insetPx * 2f) / 2f
            val dotRadius = strokePx * 0.42f
            val startAngleRad = startAngle * (PI / 180.0)
            val startCenter = Offset(
                x = size.width / 2f + cos(startAngleRad).toFloat() * ringRadius,
                y = size.height / 2f + sin(startAngleRad).toFloat() * ringRadius,
            )
            val isEndpointsOverlapping = clampedLevel >= 100 && animatedSweep >= 359f

            if (isEndpointsOverlapping) {
                // Full battery overlap on the second hand position: match percentage text accent color
                when (ringIndicatorStyle) {
                    RingIndicatorStyle.DOT -> {
                        drawCircle(
                            color = palette.chargingAccent.copy(alpha = ringAlpha),
                            radius = dotRadius,
                            center = startCenter,
                        )
                    }

                    RingIndicatorStyle.POINTER -> {
                        drawCompassHalfPointer(
                            pointerPath = pointerPath,
                            anchorCenter = startCenter,
                            angleRad = startAngleRad,
                            strokePx = strokePx,
                            color = palette.chargingAccent,
                            alpha = ringAlpha,
                        )
                    }
                }
            } else {
                // Start indicator following the current second
                when (ringIndicatorStyle) {
                    RingIndicatorStyle.DOT -> {
                        drawCircle(
                            color = RING_START_DOT_COLOR.copy(alpha = 0.92f * ringAlpha),
                            radius = dotRadius,
                            center = startCenter,
                        )
                    }

                    RingIndicatorStyle.POINTER -> {
                        drawCompassHalfPointer(
                            pointerPath = pointerPath,
                            anchorCenter = startCenter,
                            angleRad = startAngleRad,
                            strokePx = strokePx,
                            color = RING_START_DOT_COLOR,
                            alpha = 0.96f * ringAlpha,
                        )
                    }
                }

                // Leading spark dot on the charging arc tip (white)
                val tipAngleRad = (startAngle + animatedSweep) * (PI / 180.0)
                val tipCenter = Offset(
                    x = size.width / 2f + cos(tipAngleRad).toFloat() * ringRadius,
                    y = size.height / 2f + sin(tipAngleRad).toFloat() * ringRadius,
                )
                drawCircle(
                    color = palette.clockPrimary.copy(alpha = 0.85f * ringAlpha),
                    radius = dotRadius,
                    center = tipCenter,
                )
            }
        }
    }
}

private fun DrawScope.drawCompassHalfPointer(
    pointerPath: Path,
    anchorCenter: Offset,
    angleRad: Double,
    strokePx: Float,
    color: Color,
    alpha: Float,
) {
    val radialX = cos(angleRad).toFloat()
    val radialY = sin(angleRad).toFloat()
    val tangentX = -radialY
    val tangentY = radialX

    val totalLength = strokePx * 2.50f
    val tipExtent = strokePx * 1.10f
    val wingExtent = totalLength - tipExtent
    val notchExtent = wingExtent - totalLength * 0.20f
    val halfBaseWidth = totalLength * 0.45f

    val tipX = anchorCenter.x + radialX * tipExtent
    val tipY = anchorCenter.y + radialY * tipExtent
    val wingBaseMidX = anchorCenter.x - radialX * wingExtent
    val wingBaseMidY = anchorCenter.y - radialY * wingExtent
    val leftWingX = wingBaseMidX - tangentX * halfBaseWidth
    val leftWingY = wingBaseMidY - tangentY * halfBaseWidth
    val rightWingX = wingBaseMidX + tangentX * halfBaseWidth
    val rightWingY = wingBaseMidY + tangentY * halfBaseWidth
    val notchX = anchorCenter.x - radialX * notchExtent
    val notchY = anchorCenter.y - radialY * notchExtent

    val holeRadialOffset = tipExtent - totalLength * 0.55f
    val holeCenter = Offset(
        x = anchorCenter.x + radialX * holeRadialOffset,
        y = anchorCenter.y + radialY * holeRadialOffset,
    )
    val holeRadius = totalLength * 0.12f

    // Subtle luminous highlight glow behind the pointer
    drawCircle(
        color = color.copy(alpha = 0.22f * alpha),
        radius = strokePx * 1.45f,
        center = holeCenter,
    )

    pointerPath.rewind()
    pointerPath.moveTo(tipX, tipY)
    pointerPath.lineTo(leftWingX, leftWingY)
    pointerPath.lineTo(notchX, notchY)
    pointerPath.lineTo(rightWingX, rightWingY)
    pointerPath.close()

    // Thin dark separation rim so the silhouette pops cleanly on any ring color
    drawPath(
        path = pointerPath,
        color = Color.Black.copy(alpha = 0.55f * alpha),
        style = Stroke(width = strokePx * 0.22f, join = StrokeJoin.Round),
    )

    // Clean flat solid chevron-dart fill matching the reference image
    drawPath(
        path = pointerPath,
        color = color.copy(alpha = alpha),
    )

    // Center circular pivot hole (white on colored pointers, dark on pure-white mono)
    val holeColor = if (color.luminance() > 0.88f) Color(0xFF111318) else Color.White
    drawCircle(
        color = holeColor.copy(alpha = 0.96f * alpha),
        radius = holeRadius,
        center = holeCenter,
    )
}

private fun DrawScope.drawCelestialLayer(
    brushCache: BackdropBrushCache,
    palette: BoardPalette,
    timeOfDay: TimeOfDayPeriod,
    weatherCondition: WeatherCondition,
    isDay: Boolean,
    ambientPhase: Float,
    alphaMul: Float,
) {
    brushCache.celestialBrush?.let { halo ->
        drawCircle(
            brush = halo,
            radius = brushCache.celestialRadius,
            center = brushCache.celestialCenter,
            alpha = alphaMul,
        )
    }

    if (timeOfDay == TimeOfDayPeriod.NIGHT &&
        (weatherCondition == WeatherCondition.CLEAR || weatherCondition == WeatherCondition.PARTLY_CLOUDY)
    ) {
        val overcastDamp = if (weatherCondition == WeatherCondition.CLEAR) 1.0f else 0.72f
        val starRadius = 1.3f.dp.toPx()
        var idx = 0
        while (idx < STAR_DATA.size) {
            val sx = STAR_DATA[idx]
            val sy = STAR_DATA[idx + 1]
            val phaseOffset = STAR_DATA[idx + 2]
            val twinkle = 0.22f + 0.38f * (0.5f + 0.5f * sin((ambientPhase + phaseOffset) * 2f * PI).toFloat())
            drawCircle(
                color = palette.ambientAccentColor.copy(alpha = twinkle * alphaMul * overcastDamp),
                radius = starRadius,
                center = Offset(size.width * sx, size.height * sy),
            )
            idx += 3
        }
    }

    if (isDay && weatherCondition == WeatherCondition.CLEAR) {
        val arcInset = size.minDimension * 0.105f
        drawArc(
            color = palette.ambientAccentColor.copy(alpha = 0.16f * alphaMul),
            startAngle = -130f,
            sweepAngle = 80f,
            useCenter = false,
            topLeft = Offset(arcInset, arcInset),
            size = Size(size.width - arcInset * 2f, size.height - arcInset * 2f),
            style = Stroke(width = 1.6f.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

private fun DrawScope.drawWeatherFusionLayer(
    brushCache: BackdropBrushCache,
    palette: BoardPalette,
    weatherCondition: WeatherCondition,
    ambientPhase: Float,
    alphaMul: Float,
) {
    val drift = sin(ambientPhase * 2f * PI).toFloat() * size.width * 0.03f
    when (weatherCondition) {
        WeatherCondition.PARTLY_CLOUDY, WeatherCondition.OVERCAST -> {
            val cloudAlpha = if (weatherCondition == WeatherCondition.OVERCAST) 0.18f else 0.12f
            drawSoftCloudBand(
                centerX = size.width * 0.34f + drift,
                centerY = size.height * 0.23f,
                width = size.width * 0.42f,
                height = size.height * 0.12f,
                color = palette.ambientAccentColor.copy(alpha = cloudAlpha * alphaMul),
            )
            drawSoftCloudBand(
                centerX = size.width * 0.68f - drift * 0.8f,
                centerY = size.height * 0.28f,
                width = size.width * 0.36f,
                height = size.height * 0.10f,
                color = palette.skyHorizonColor.copy(alpha = (cloudAlpha + 0.04f) * alphaMul),
            )
        }

        WeatherCondition.FOG -> {
            val fogWidth = size.width * 0.68f
            val fogHeight = 6.dp.toPx()
            val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            val fogColor = palette.ambientAccentColor.copy(alpha = 0.12f * alphaMul)
            for (idx in FOG_Y_RATIOS.indices) {
                val xShift = if (idx % 2 == 0) drift else -drift
                drawRoundRect(
                    color = fogColor,
                    topLeft = Offset(size.width * 0.16f + xShift, size.height * FOG_Y_RATIOS[idx]),
                    size = Size(fogWidth, fogHeight),
                    cornerRadius = corner,
                )
            }
        }

        WeatherCondition.RAIN, WeatherCondition.STORM -> {
            val dropColor = palette.ambientAccentColor.copy(alpha = 0.22f * alphaMul)
            val dropStroke = 1.5f.dp.toPx()
            val dropDx = size.width * 0.025f
            val dropDy = size.height * 0.07f
            for (idx in RAIN_X_RATIOS.indices) {
                val cx = RAIN_X_RATIOS[idx]
                val loopY = ((ambientPhase * 2f + idx * 0.23f) % 1f)
                val startY = size.height * (0.08f + loopY * 0.68f)
                val startX = size.width * cx - loopY * size.width * 0.06f
                drawLine(
                    color = dropColor,
                    start = Offset(startX, startY),
                    end = Offset(startX - dropDx, startY + dropDy),
                    strokeWidth = dropStroke,
                    cap = StrokeCap.Round,
                )
            }
            if (weatherCondition == WeatherCondition.STORM) {
                val pulse = max(0f, sin(ambientPhase * 4f * PI).toFloat()).pow(6)
                if (pulse > 0.01f) {
                    brushCache.stormFlashBrush?.let { flashBrush ->
                        drawCircle(
                            brush = flashBrush,
                            radius = brushCache.stormFlashRadius,
                            center = brushCache.stormFlashCenter,
                            alpha = pulse * alphaMul,
                        )
                    }
                }
            }
        }

        WeatherCondition.SNOW -> {
            val flakeColor = palette.ambientAccentColor.copy(alpha = 0.28f * alphaMul)
            val rEven = 2.0f.dp.toPx()
            val rOdd = 1.4f.dp.toPx()
            var idx = 0
            while (idx < SNOW_DATA.size) {
                val flakeIndex = idx / 2
                val fx = SNOW_DATA[idx]
                val offset = SNOW_DATA[idx + 1]
                val fall = (ambientPhase + offset) % 1f
                val sway = sin((ambientPhase + flakeIndex * 0.2f) * 2f * PI).toFloat() * size.width * 0.022f
                drawCircle(
                    color = flakeColor,
                    radius = if (flakeIndex % 2 == 0) rEven else rOdd,
                    center = Offset(
                        x = size.width * fx + sway,
                        y = size.height * (0.08f + fall * 0.76f),
                    ),
                )
                idx += 2
            }
        }

        WeatherCondition.CLEAR -> Unit
    }
}

private fun DrawScope.drawSoftCloudBand(
    centerX: Float,
    centerY: Float,
    width: Float,
    height: Float,
    color: Color,
) {
    drawRoundRect(
        color = color,
        topLeft = Offset(centerX - width / 2f, centerY),
        size = Size(width, height * 0.65f),
        cornerRadius = CornerRadius(height * 0.35f, height * 0.35f),
    )
    drawCircle(
        color = color,
        radius = width * 0.22f,
        center = Offset(centerX - width * 0.14f, centerY),
    )
    drawCircle(
        color = color,
        radius = width * 0.17f,
        center = Offset(centerX + width * 0.16f, centerY + height * 0.08f),
    )
}

@Composable
private fun TopWeatherAtmosphereStrip(
    weather: WeatherInfo,
    timeOfDay: TimeOfDayPeriod,
    isDemo: Boolean,
    palette: BoardPalette,
    scale: Float,
    progress: Float,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val tempText = weather.temperatureC?.let { "${it}°" } ?: "--°"
    val suffix = if (isDemo) "${weather.description}·${timeOfDay.displayName}(演)" else "${weather.description} · ${timeOfDay.displayName}"

    Row(
        modifier = Modifier
            .graphicsLayer {
                alpha = clamped
                translationY = -(BoardMotionConfig.WEATHER_SLIDE_OFFSET_DP * scale).dp.toPx() * (1f - clamped)
                val s = 0.94f + 0.06f * clamped
                scaleX = s
                scaleY = s
            }
            .padding(horizontal = (6f * scale).dp, vertical = (2f * scale).dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        WeatherGlyph(
            condition = weather.condition,
            isDay = weather.isDay && timeOfDay != TimeOfDayPeriod.NIGHT,
            primaryColor = palette.weatherIconPrimary,
            secondaryColor = palette.weatherIconSecondary,
            modifier = Modifier.size((16f * scale).dp),
        )
        Spacer(modifier = Modifier.width((5f * scale).dp))
        Text(
            text = "$tempText $suffix",
            color = palette.dateColor,
            fontSize = (13.5f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CenterClockAndDateBlock(
    clockStyle: ClockStyle,
    now: ZonedDateTime,
    effectiveHour: Int,
    use24Hour: Boolean,
    palette: BoardPalette,
    scale: Float,
    enterAnimationKey: Int,
    colonProgress: Float,
    digitsSpreadProgress: Float,
    dateProgress: Float,
    clockNudgeProgress: Float,
    dotMatrixGridProgress: Float,
    dotMatrixLitProgress: Float,
    dotMatrixDateProgress: Float,
) {
    val displayHour = if (use24Hour) {
        effectiveHour
    } else {
        val h = effectiveHour % 12
        if (h == 0) 12 else h
    }
    val hourStr = displayHour.toString().padStart(2, '0')
    val minStr = now.minute.toString().padStart(2, '0')
    val amPmStr = if (effectiveHour < 12) "AM" else "PM"

    val weekdayStr = now.dayOfWeek.getDisplayName(JavaTextStyle.SHORT, Locale.CHINA)
    val dateStr = "${now.monthValue}月${now.dayOfMonth}日 $weekdayStr"

    val isDotMatrix = clockStyle == ClockStyle.DOT_MATRIX
    val nudgeClamped = clockNudgeProgress.coerceIn(0f, 1f)
    val dateClamped = dateProgress.coerceIn(0f, 1f)
    val dotDateAlpha = dotMatrixDateProgress.coerceIn(0f, 1f)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            modifier = Modifier.graphicsLayer {
                translationY = if (isDotMatrix) {
                    0f
                } else {
                    (BoardMotionConfig.CLOCK_NUDGE_UP_DP * scale).dp.toPx() * (1f - nudgeClamped)
                }
            },
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.Center,
        ) {
            SplitStyledClockDisplay(
                clockStyle = clockStyle,
                hourStr = hourStr,
                minStr = minStr,
                primaryColor = palette.clockPrimary,
                colonColor = palette.clockSecondary,
                scale = scale,
                compactFor12Hour = !use24Hour,
                colonProgress = colonProgress,
                digitsSpreadProgress = digitsSpreadProgress,
                enterAnimationKey = enterAnimationKey,
                dotMatrixGridProgress = dotMatrixGridProgress,
                dotMatrixLitProgress = dotMatrixLitProgress,
            )
            if (!use24Hour) {
                Spacer(modifier = Modifier.width((3f * scale).dp))
                Text(
                    text = amPmStr,
                    color = palette.clockSecondary,
                    fontSize = (11.5f * scale).sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier
                        .padding(bottom = (6f * scale).dp)
                        .graphicsLayer {
                            alpha = if (isDotMatrix) {
                                dotMatrixLitProgress.coerceIn(0f, 1f)
                            } else {
                                digitsSpreadProgress.coerceIn(0f, 1f)
                            }
                        },
                )
            }
        }
        Spacer(modifier = Modifier.height((3f * scale).dp))
        Text(
            text = dateStr,
            color = palette.dateColor,
            fontSize = (13.5f * scale).sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            modifier = Modifier.graphicsLayer {
                if (isDotMatrix) {
                    alpha = dotDateAlpha
                } else {
                    alpha = dateClamped
                    translationY = -(BoardMotionConfig.DATE_SLIDE_OFFSET_DP * scale).dp.toPx() * (1f - dateClamped)
                    val s = 0.88f + 0.12f * dateClamped
                    scaleX = s
                    scaleY = s
                }
            },
        )
    }
}

@Composable
private fun BottomChargingTelemetry(
    battery: BatteryInfo,
    isPreviewMode: Boolean,
    palette: BoardPalette,
    scale: Float,
    progress: Float,
) {
    val clamped = progress.coerceIn(0f, 1f)
    val statusText = when {
        battery.isFull -> "已充满"
        battery.isCharging -> "充电中"
        isPreviewMode -> "预览模式"
        else -> "未充电"
    }

    Column(
        modifier = Modifier.graphicsLayer {
            alpha = clamped
            translationY = (6f * scale).dp.toPx() * (1f - clamped)
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (battery.isCharging || battery.isFull) {
                ChargingBoltGlyph(
                    color = palette.chargingAccent,
                    modifier = Modifier.size((14.5f * scale).dp),
                )
                Spacer(modifier = Modifier.width((4f * scale).dp))
            }
            Text(
                text = "${battery.level}%",
                style = TextStyle(
                    color = palette.chargingAccent,
                    fontSize = (16f * scale).sp,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                maxLines = 1,
            )
//            Text(
//                text = " · $statusText",
//                color = palette.subtleText,
//                fontSize = (13f * scale).sp,
//                fontWeight = FontWeight.Medium,
//                maxLines = 1,
//            )
        }

        val remaining = battery.chargeTimeRemainingMinutes
        if (remaining != null && battery.isCharging && !battery.isFull) {
            Text(
                text = formatRemainingMinutes(remaining),
                color = palette.subtleText.copy(alpha = 0.90f),
                fontSize = (10.5f * scale).sp,
                maxLines = 1,
            )
        }
    }
}

private fun formatRemainingMinutes(minutes: Int): String {
    val hours = minutes / 60
    val mins = minutes % 60
    return if (hours > 0) {
        "约 ${hours}小时${mins}分充满"
    } else {
        "约 ${mins}分钟充满"
    }
}

private fun previewDateTime(hour: Int, minute: Int, second: Int = 0): ZonedDateTime =
    ZonedDateTime.of(2026, 12, 7, hour, minute, second, 0, ZoneId.systemDefault())

@Preview(
    name = "完整入场动画（点交互/动画预览，轻触重播）",
    device = WearDevices.LARGE_ROUND,
    showSystemUi = true,
)
@Composable
private fun PreviewBoardEntryAnimation() {
    var replayKey by remember { mutableIntStateOf(0) }
    ChargingAODTheme {
        ChargingBoardContent(
            settings = BoardSettings(
                clockStyle = ClockStyle.SAMSUNG_BOLD,
                colorTheme = ColorTheme.DYNAMIC_ATMOSPHERE,
                atmospherePreviewMode = AtmospherePreviewMode.SUNSET_CLEAR,
            ),
            battery = BatteryInfo(
                level = 78,
                isCharging = true,
                isFull = false,
                chargeTimeRemainingMinutes = 25,
            ),
            liveWeather = WeatherInfo(),
            now = previewDateTime(hour = 18, minute = 25),
            burnInStep = 0,
            enterAnimationKey = replayKey,
            isMiniPreview = false,
            isPreviewMode = true,
            playEntryAnimation = true,
            onTapOverride = { replayKey++ },
        )
    }
}

@Preview(
    name = "静态 · 傍晚晴朗 · 三星经典",
    device = WearDevices.LARGE_ROUND,
    showSystemUi = true,
)
@Composable
private fun PreviewBoardSunset() {
    ChargingAODTheme {
        ChargingBoardContent(
            settings = BoardSettings(
                clockStyle = ClockStyle.SAMSUNG_BOLD,
                colorTheme = ColorTheme.DYNAMIC_ATMOSPHERE,
                atmospherePreviewMode = AtmospherePreviewMode.SUNSET_CLEAR,
            ),
            battery = BatteryInfo(level = 78, isCharging = true, chargeTimeRemainingMinutes = 25),
            liveWeather = WeatherInfo(),
            now = previewDateTime(hour = 18, minute = 25),
            burnInStep = 0,
            isMiniPreview = false,
            playEntryAnimation = false,
        )
    }
}

@Preview(
    name = "静态 · 深夜细雨 · 极简镂空描边",
    device = WearDevices.LARGE_ROUND,
    showSystemUi = true,
)
@Composable
private fun PreviewBoardNightRain() {
    ChargingAODTheme {
        ChargingBoardContent(
            settings = BoardSettings(
                clockStyle = ClockStyle.HOLLOW_NEON,
                colorTheme = ColorTheme.DYNAMIC_ATMOSPHERE,
                atmospherePreviewMode = AtmospherePreviewMode.NIGHT_RAIN,
            ),
            battery = BatteryInfo(level = 64, isCharging = true),
            liveWeather = WeatherInfo(),
            now = previewDateTime(hour = 23, minute = 12),
            burnInStep = 0,
            isMiniPreview = false,
            playEntryAnimation = false,
        )
    }
}

@Preview(
    name = "静态 · 清晨晴朗 · 潮流点阵体",
    device = WearDevices.LARGE_ROUND,
    showSystemUi = true,
)
@Composable
private fun PreviewBoardDawnDotMatrix() {
    ChargingAODTheme {
        ChargingBoardContent(
            settings = BoardSettings(
                clockStyle = ClockStyle.DOT_MATRIX,
                colorTheme = ColorTheme.DYNAMIC_ATMOSPHERE,
                atmospherePreviewMode = AtmospherePreviewMode.DAWN_CLEAR,
            ),
            battery = BatteryInfo(level = 92, isCharging = true),
            liveWeather = WeatherInfo(),
            now = previewDateTime(hour = 6, minute = 45),
            burnInStep = 0,
            isMiniPreview = false,
            playEntryAnimation = false,
        )
    }
}

@Preview(
    name = "点阵入场动画（点交互/动画预览，轻触重播）",
    device = WearDevices.LARGE_ROUND,
    showSystemUi = true,
)
@Composable
private fun PreviewBoardDotMatrixEntry() {
    var replayKey by remember { mutableIntStateOf(0) }
    ChargingAODTheme {
        ChargingBoardContent(
            settings = BoardSettings(
                clockStyle = ClockStyle.DOT_MATRIX,
                colorTheme = ColorTheme.DYNAMIC_ATMOSPHERE,
                atmospherePreviewMode = AtmospherePreviewMode.DAWN_CLEAR,
            ),
            battery = BatteryInfo(
                level = 92,
                isCharging = true,
                isFull = false,
                chargeTimeRemainingMinutes = 12,
            ),
            liveWeather = WeatherInfo(),
            now = previewDateTime(hour = 6, minute = 45),
            burnInStep = 0,
            enterAnimationKey = replayKey,
            isMiniPreview = false,
            isPreviewMode = true,
            playEntryAnimation = true,
            onTapOverride = { replayKey++ },
        )
    }
}

@Preview(
    name = "点阵数字切换（点交互预览，轻触+1分钟）",
    device = WearDevices.LARGE_ROUND,
    showSystemUi = true,
)
@Composable
private fun PreviewBoardDotMatrixDigitSwitch() {
    var minuteOffset by remember { mutableIntStateOf(4) }
    ChargingAODTheme {
        ChargingBoardContent(
            settings = BoardSettings(
                clockStyle = ClockStyle.DOT_MATRIX,
                colorTheme = ColorTheme.PURE_MONO,
                atmospherePreviewMode = AtmospherePreviewMode.LIVE,
            ),
            battery = BatteryInfo(
                level = 86,
                isCharging = true,
                isFull = false,
                chargeTimeRemainingMinutes = 15,
            ),
            liveWeather = WeatherInfo(temperatureC = 20, condition = WeatherCondition.CLEAR, description = "晴"),
            now = previewDateTime(hour = 12, minute = minuteOffset % 60),
            burnInStep = 0,
            isMiniPreview = false,
            isPreviewMode = true,
            playEntryAnimation = false,
            onTapOverride = { minuteOffset = (minuteOffset + 1) % 60 },
        )
    }
}

@Preview(
    name = "三星经典数字切换（点交互预览，轻触+1分钟）",
    device = WearDevices.LARGE_ROUND,
    showSystemUi = true,
)
@Composable
private fun PreviewBoardSamsungDigitSwitch() {
    var minuteOffset by remember { mutableIntStateOf(25) }
    ChargingAODTheme {
        ChargingBoardContent(
            settings = BoardSettings(
                clockStyle = ClockStyle.SAMSUNG_BOLD,
                colorTheme = ColorTheme.DYNAMIC_ATMOSPHERE,
                atmospherePreviewMode = AtmospherePreviewMode.SUNSET_CLEAR,
            ),
            battery = BatteryInfo(
                level = 78,
                isCharging = true,
                isFull = false,
                chargeTimeRemainingMinutes = 25,
            ),
            liveWeather = WeatherInfo(),
            now = previewDateTime(hour = 18, minute = minuteOffset % 60),
            burnInStep = 0,
            isMiniPreview = false,
            isPreviewMode = true,
            playEntryAnimation = false,
            onTapOverride = { minuteOffset = (minuteOffset + 1) % 60 },
        )
    }
}

@Preview(
    name = "镂空沿边缘切换（点交互预览，轻触+1分钟）",
    device = WearDevices.LARGE_ROUND,
    showSystemUi = true,
)
@Composable
private fun PreviewBoardHollowEdgeSwitch() {
    var minuteOffset by remember { mutableIntStateOf(48) }
    ChargingAODTheme {
        ChargingBoardContent(
            settings = BoardSettings(
                clockStyle = ClockStyle.HOLLOW_NEON,
                colorTheme = ColorTheme.DYNAMIC_ATMOSPHERE,
                atmospherePreviewMode = AtmospherePreviewMode.NIGHT_RAIN,
            ),
            battery = BatteryInfo(
                level = 64,
                isCharging = true,
                isFull = false,
                chargeTimeRemainingMinutes = 38,
            ),
            liveWeather = WeatherInfo(),
            now = previewDateTime(hour = 23, minute = minuteOffset % 60),
            burnInStep = 0,
            isMiniPreview = false,
            isPreviewMode = true,
            playEntryAnimation = false,
            onTapOverride = { minuteOffset = (minuteOffset + 1) % 60 },
        )
    }
}

@Preview(
    name = "静态 · 冬日飘雪 · 极简镂空描边",
    device = WearDevices.LARGE_ROUND,
    showSystemUi = true,
)
@Composable
private fun PreviewBoardWinterSnow() {
    ChargingAODTheme {
        ChargingBoardContent(
            settings = BoardSettings(
                clockStyle = ClockStyle.HOLLOW_NEON,
                colorTheme = ColorTheme.DYNAMIC_ATMOSPHERE,
                atmospherePreviewMode = AtmospherePreviewMode.WINTER_SNOW,
            ),
            battery = BatteryInfo(level = 45, isCharging = true),
            liveWeather = WeatherInfo(),
            now = previewDateTime(hour = 9, minute = 15),
            burnInStep = 0,
            isMiniPreview = false,
            playEntryAnimation = false,
        )
    }
}

@Preview(
    name = "静态 · 午后多云 · 满电重合绿点",
    device = WearDevices.LARGE_ROUND,
    showSystemUi = true,
)
@Composable
private fun PreviewBoardFullBattery() {
    ChargingAODTheme {
        ChargingBoardContent(
            settings = BoardSettings(
                clockStyle = ClockStyle.SAMSUNG_BOLD,
                colorTheme = ColorTheme.DYNAMIC_ATMOSPHERE,
                atmospherePreviewMode = AtmospherePreviewMode.DAY_CLOUDY,
            ),
            battery = BatteryInfo(level = 100, isCharging = true, isFull = true),
            liveWeather = WeatherInfo(),
            now = previewDateTime(hour = 14, minute = 0, second = 15),
            burnInStep = 0,
            isMiniPreview = false,
            playEntryAnimation = false,
        )
    }
}

@Preview(
    name = "静态 · 深夜细雨 · 指针样式",
    device = WearDevices.LARGE_ROUND,
    showSystemUi = true,
)
@Composable
private fun PreviewBoardPointerStyle() {
    ChargingAODTheme {
        ChargingBoardContent(
            settings = BoardSettings(
                clockStyle = ClockStyle.SAMSUNG_BOLD,
                colorTheme = ColorTheme.DYNAMIC_ATMOSPHERE,
                ringIndicatorStyle = RingIndicatorStyle.POINTER,
                atmospherePreviewMode = AtmospherePreviewMode.NIGHT_RAIN,
            ),
            battery = BatteryInfo(level = 78, isCharging = true, isFull = false),
            liveWeather = WeatherInfo(),
            now = previewDateTime(hour = 23, minute = 12, second = 10),
            burnInStep = 0,
            isMiniPreview = false,
            playEntryAnimation = false,
        )
    }
}

