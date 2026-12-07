package com.example.chargingaod.presentation.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.chargingaod.model.ClockStyle
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private data class ClockNumeralMetrics(
    val digitBoxW: Float,
    val boxH: Float,
    val digitGap: Float,
    val colonBoxW: Float,
    val colonGap: Float,
    val targetHeight24hDp: Float,
    val targetHeight12hDp: Float,
) {
    val pairBoxW: Float get() = digitBoxW * 2f + digitGap
}

private val ROUNDED_BOLD_METRICS = ClockNumeralMetrics(
    digitBoxW = 56f,
    boxH = 84f,
    digitGap = 3.5f,
    colonBoxW = 18f,
    colonGap = 4.5f,
    targetHeight24hDp = 46f,
    targetHeight12hDp = 41f,
)

private val HOLLOW_NEON_METRICS = ClockNumeralMetrics(
    digitBoxW = 58f,
    boxH = 84f,
    digitGap = 3.5f,
    colonBoxW = 18f,
    colonGap = 4.5f,
    targetHeight24hDp = 45f,
    targetHeight12hDp = 40f,
)

private val DOT_MATRIX_METRICS = ClockNumeralMetrics(
    digitBoxW = 56f,
    boxH = 82f,
    digitGap = 5.0f,
    colonBoxW = 18f,
    colonGap = 4.5f,
    targetHeight24hDp = 43.5f,
    targetHeight12hDp = 39f,
)

private val DOT_MATRIX_BITMAPS: Map<Char, IntArray> = mapOf(
    '0' to intArrayOf(0b01110, 0b10001, 0b10011, 0b10101, 0b11001, 0b10001, 0b01110),
    '1' to intArrayOf(0b00100, 0b01100, 0b00100, 0b00100, 0b00100, 0b00100, 0b01110),
    '2' to intArrayOf(0b01110, 0b10001, 0b00001, 0b00110, 0b01000, 0b10000, 0b11111),
    '3' to intArrayOf(0b01110, 0b10001, 0b00001, 0b00110, 0b00001, 0b10001, 0b01110),
    '4' to intArrayOf(0b00010, 0b00110, 0b01010, 0b10010, 0b11111, 0b00010, 0b00010),
    '5' to intArrayOf(0b11111, 0b10000, 0b11110, 0b00001, 0b00001, 0b10001, 0b01110),
    '6' to intArrayOf(0b01110, 0b10000, 0b10000, 0b11110, 0b10001, 0b10001, 0b01110),
    '7' to intArrayOf(0b11111, 0b00001, 0b00010, 0b00100, 0b01000, 0b01000, 0b01000),
    '8' to intArrayOf(0b01110, 0b10001, 0b10001, 0b01110, 0b10001, 0b10001, 0b01110),
    '9' to intArrayOf(0b01110, 0b10001, 0b10001, 0b01111, 0b00001, 0b00001, 0b01110),
)

private const val DOT_MATRIX_DIGIT_CELLS = 35
private const val DOT_MATRIX_COLON_CELLS = 7
private const val DOT_MATRIX_TOTAL_CELLS = DOT_MATRIX_DIGIT_CELLS * 4 + DOT_MATRIX_COLON_CELLS

private data class MeasuredContour(
    val androidPath: android.graphics.Path,
    val length: Float,
)

private data class CachedDigitGeometry(
    val fullComposePath: Path,
    val contours: List<MeasuredContour>,
)

private val ROUNDED_STROKE_CACHE: Map<Char, CachedDigitGeometry> by lazy(LazyThreadSafetyMode.NONE) {
    ('0'..'9').associateWith { digit ->
        val composePath = buildSingleGeometricPath(digit = digit, dx = 0f, dy = 0f)
        val androidPath = composePath.asAndroidPath()
        CachedDigitGeometry(
            fullComposePath = composePath,
            contours = extractMeasuredContours(androidPath, minLength = 1f, sortDescending = false),
        )
    }
}

private val HOLLOW_PERIMETER_CACHE: Map<Char, CachedDigitGeometry> by lazy(LazyThreadSafetyMode.NONE) {
    val outlinePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 11.4f
        strokeCap = android.graphics.Paint.Cap.ROUND
        strokeJoin = android.graphics.Paint.Join.ROUND
    }
    ('0'..'9').associateWith { digit ->
        val centerline = buildSingleGeometricPath(digit = digit, dx = 1f, dy = 1f).asAndroidPath()
        val rawOutline = android.graphics.Path()
        outlinePaint.getFillPath(centerline, rawOutline)
        // Dissolve self-intersections (e.g. '4' and '8') into clean outer + inner edge loops
        val simplified = android.graphics.Path()
        simplified.op(rawOutline, android.graphics.Path(), android.graphics.Path.Op.UNION)
        CachedDigitGeometry(
            fullComposePath = simplified.asComposePath(),
            contours = extractMeasuredContours(simplified, minLength = 4f, sortDescending = true),
        )
    }
}

private fun extractMeasuredContours(
    source: android.graphics.Path,
    minLength: Float,
    sortDescending: Boolean,
): List<MeasuredContour> {
    val contours = ArrayList<MeasuredContour>(4)
    val pm = android.graphics.PathMeasure(source, false)
    do {
        val len = pm.length
        if (len >= minLength) {
            val contourPath = android.graphics.Path()
            if (pm.getSegment(0f, len, contourPath, true)) {
                contours.add(MeasuredContour(contourPath, len))
            }
        }
    } while (pm.nextContour())
    if (sortDescending && contours.size > 1) {
        contours.sortByDescending { it.length }
    }
    return contours
}

/**
 * Renders the split HH : MM clock display using custom Compose Canvas vector fonts.
 * DOT_MATRIX uses its stationary grid-first random-ignition & per-dot morph engine;
 * SAMSUNG_BOLD and HOLLOW_NEON keep their entry animations while adding stroke/edge erase & write digit transitions.
 */
@Composable
internal fun SplitStyledClockDisplay(
    clockStyle: ClockStyle,
    hourStr: String,
    minStr: String,
    primaryColor: Color,
    colonColor: Color,
    scale: Float,
    compactFor12Hour: Boolean,
    colonProgress: Float,
    digitsSpreadProgress: Float,
    enterAnimationKey: Int = 0,
    dotMatrixGridProgress: Float = 1f,
    dotMatrixLitProgress: Float = 1f,
) {
    val metrics = when (clockStyle) {
        ClockStyle.SAMSUNG_BOLD -> ROUNDED_BOLD_METRICS
        ClockStyle.HOLLOW_NEON -> HOLLOW_NEON_METRICS
        ClockStyle.DOT_MATRIX -> DOT_MATRIX_METRICS
    }

    val targetHeightDp = (if (compactFor12Hour) metrics.targetHeight12hDp else metrics.targetHeight24hDp) * scale
    val unitScaleDp = targetHeightDp / metrics.boxH
    val pairWidthDp = (metrics.pairBoxW * unitScaleDp).dp
    val colonWidthDp = (metrics.colonBoxW * unitScaleDp).dp
    val colonGapDp = (metrics.colonGap * unitScaleDp).dp
    val heightDp = targetHeightDp.dp

    if (clockStyle == ClockStyle.DOT_MATRIX) {
        DotMatrixClockDisplay(
            hourStr = hourStr,
            minStr = minStr,
            primaryColor = primaryColor,
            colonColor = colonColor,
            metrics = metrics,
            pairWidthDp = pairWidthDp,
            colonWidthDp = colonWidthDp,
            colonGapDp = colonGapDp,
            heightDp = heightDp,
            enterAnimationKey = enterAnimationKey,
            gridProgress = dotMatrixGridProgress,
            litProgress = dotMatrixLitProgress,
        )
        return
    }

    val colonC = colonProgress.coerceIn(0f, 1f)
    val spreadAlpha = digitsSpreadProgress.coerceIn(0f, 1f)
    val digitScale = 0.72f + 0.28f * digitsSpreadProgress

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        StyledDigitPairCanvas(
            clockStyle = clockStyle,
            digits = hourStr,
            color = primaryColor,
            metrics = metrics,
            enterAnimationKey = enterAnimationKey,
            modifier = Modifier
                .size(width = pairWidthDp, height = heightDp)
                .graphicsLayer {
                    alpha = spreadAlpha
                    translationX = (BoardMotionConfig.DIGITS_SPREAD_OFFSET_DP * scale).dp.toPx() * (1f - digitsSpreadProgress)
                    scaleX = digitScale
                    scaleY = digitScale
                },
        )

        Spacer(modifier = Modifier.width(colonGapDp))

        StyledColonCanvas(
            clockStyle = clockStyle,
            color = colonColor,
            metrics = metrics,
            modifier = Modifier
                .size(width = colonWidthDp, height = heightDp)
                .graphicsLayer {
                    alpha = colonC
                    val cs = 0.40f + 0.60f * colonC
                    scaleX = cs
                    scaleY = cs
                },
        )

        Spacer(modifier = Modifier.width(colonGapDp))

        StyledDigitPairCanvas(
            clockStyle = clockStyle,
            digits = minStr,
            color = primaryColor,
            metrics = metrics,
            enterAnimationKey = enterAnimationKey,
            modifier = Modifier
                .size(width = pairWidthDp, height = heightDp)
                .graphicsLayer {
                    alpha = spreadAlpha
                    translationX = -(BoardMotionConfig.DIGITS_SPREAD_OFFSET_DP * scale).dp.toPx() * (1f - digitsSpreadProgress)
                    scaleX = digitScale
                    scaleY = digitScale
                },
        )
    }
}

private class StrokeDigitMorphState(initialDigit: Char) {
    var fromDigit by mutableStateOf(initialDigit)
    var toDigit by mutableStateOf(initialDigit)
    val progress = Animatable(1f)
}

@Composable
private fun rememberStrokeDigitMorph(
    digit: Char,
    clockStyle: ClockStyle,
    enterAnimationKey: Int,
): StrokeDigitMorphState {
    val state = remember(enterAnimationKey, clockStyle) { StrokeDigitMorphState(digit) }

    LaunchedEffect(digit, clockStyle, enterAnimationKey) {
        if (digit == state.toDigit) return@LaunchedEffect
        state.fromDigit = state.toDigit
        state.toDigit = digit

        val baseMs = when (clockStyle) {
            ClockStyle.HOLLOW_NEON -> BoardMotionConfig.HOLLOW_EDGE_SWITCH_DURATION_MS
            else -> BoardMotionConfig.STROKE_SWITCH_DURATION_MS
        }
        val durationMs = BoardMotionConfig.scaledMs(baseMs)

        state.progress.snapTo(0f)
        state.progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = LinearEasing),
        )
        state.fromDigit = digit
    }

    return state
}

private class DotMatrixDigitMorphState(initialDigit: Char) {
    var fromDigit by mutableStateOf(initialDigit)
    var toDigit by mutableStateOf(initialDigit)
    var offCount by mutableIntStateOf(0)
    var onCount by mutableIntStateOf(0)
    val offRanks = IntArray(DOT_MATRIX_DIGIT_CELLS) { -1 }
    val onRanks = IntArray(DOT_MATRIX_DIGIT_CELLS) { -1 }
    val progress = Animatable(1f)
}

@Composable
private fun rememberDotMatrixDigitMorph(
    digit: Char,
    enterAnimationKey: Int,
): DotMatrixDigitMorphState {
    val state = remember(enterAnimationKey) { DotMatrixDigitMorphState(digit) }
    val isInspection = LocalInspectionMode.current

    LaunchedEffect(digit, enterAnimationKey) {
        if (digit == state.toDigit) return@LaunchedEffect

        val oldDigit = state.toDigit
        val oldRows = DOT_MATRIX_BITMAPS[oldDigit] ?: DOT_MATRIX_BITMAPS.getValue('0')
        val newRows = DOT_MATRIX_BITMAPS[digit] ?: DOT_MATRIX_BITMAPS.getValue('0')

        val offList = ArrayList<Int>(16)
        val onList = ArrayList<Int>(16)
        for (row in 0 until 7) {
            val oldBits = oldRows[row]
            val newBits = newRows[row]
            for (col in 0 until 5) {
                val mask = 1 shl (4 - col)
                val wasLit = (oldBits and mask) != 0
                val nowLit = (newBits and mask) != 0
                val cellIndex = row * 5 + col
                if (wasLit && !nowLit) {
                    offList.add(cellIndex)
                } else if (!wasLit && nowLit) {
                    onList.add(cellIndex)
                }
            }
        }

        val rng = if (isInspection) {
            Random(oldDigit.code * 131 + digit.code)
        } else {
            Random(System.nanoTime() xor (digit.code.toLong() shl 16))
        }
        offList.shuffle(rng)
        onList.shuffle(rng)

        state.offRanks.fill(-1)
        state.onRanks.fill(-1)
        for (rank in offList.indices) {
            state.offRanks[offList[rank]] = rank
        }
        for (rank in onList.indices) {
            state.onRanks[onList[rank]] = rank
        }

        state.fromDigit = oldDigit
        state.toDigit = digit
        state.offCount = offList.size
        state.onCount = onList.size

        val steps = maxOf(offList.size, onList.size).coerceAtLeast(1)
        val baseMs = (BoardMotionConfig.DOT_MATRIX_SWITCH_BASE_MS +
            steps * BoardMotionConfig.DOT_MATRIX_SWITCH_PER_STEP_MS).coerceIn(220, 460)
        val durationMs = BoardMotionConfig.scaledMs(baseMs)

        state.progress.snapTo(0f)
        state.progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = LinearEasing),
        )
        state.fromDigit = digit
        state.offCount = 0
        state.onCount = 0
    }

    return state
}

@Composable
private fun DotMatrixClockDisplay(
    hourStr: String,
    minStr: String,
    primaryColor: Color,
    colonColor: Color,
    metrics: ClockNumeralMetrics,
    pairWidthDp: Dp,
    colonWidthDp: Dp,
    colonGapDp: Dp,
    heightDp: Dp,
    enterAnimationKey: Int,
    gridProgress: Float,
    litProgress: Float,
) {
    val isInspection = LocalInspectionMode.current
    val entryRanks = remember(enterAnimationKey, isInspection) {
        val seed = if (isInspection) {
            enterAnimationKey.toLong() * 7919L + 42L
        } else {
            enterAnimationKey.toLong() * 7919L + System.nanoTime()
        }
        val order = IntArray(DOT_MATRIX_TOTAL_CELLS) { it }
        val rng = Random(seed)
        for (i in order.lastIndex downTo 1) {
            val j = rng.nextInt(i + 1)
            val tmp = order[i]
            order[i] = order[j]
            order[j] = tmp
        }
        FloatArray(DOT_MATRIX_TOTAL_CELLS).apply {
            val maxIndex = (DOT_MATRIX_TOTAL_CELLS - 1).toFloat()
            for (rank in order.indices) {
                this[order[rank]] = rank / maxIndex
            }
        }
    }

    val h1Morph = rememberDotMatrixDigitMorph(hourStr.getOrElse(0) { '0' }, enterAnimationKey)
    val h2Morph = rememberDotMatrixDigitMorph(hourStr.getOrElse(1) { '0' }, enterAnimationKey)
    val m1Morph = rememberDotMatrixDigitMorph(minStr.getOrElse(0) { '0' }, enterAnimationKey)
    val m2Morph = rememberDotMatrixDigitMorph(minStr.getOrElse(1) { '0' }, enterAnimationKey)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Canvas(modifier = Modifier.size(width = pairWidthDp, height = heightDp)) {
            val uniformScale = size.height / metrics.boxH
            scale(scaleX = uniformScale, scaleY = uniformScale, pivot = Offset.Zero) {
                drawAnimatedDotMatrixDigit(
                    morph = h1Morph,
                    originX = 0f,
                    color = primaryColor,
                    entryRanks = entryRanks,
                    entryOffset = 0,
                    gridProgress = gridProgress,
                    litProgress = litProgress,
                )
                drawAnimatedDotMatrixDigit(
                    morph = h2Morph,
                    originX = metrics.digitBoxW + metrics.digitGap,
                    color = primaryColor,
                    entryRanks = entryRanks,
                    entryOffset = DOT_MATRIX_DIGIT_CELLS,
                    gridProgress = gridProgress,
                    litProgress = litProgress,
                )
            }
        }

        Spacer(modifier = Modifier.width(colonGapDp))

        Canvas(modifier = Modifier.size(width = colonWidthDp, height = heightDp)) {
            val uniformScale = size.height / metrics.boxH
            scale(scaleX = uniformScale, scaleY = uniformScale, pivot = Offset.Zero) {
                val colonOffset = DOT_MATRIX_DIGIT_CELLS * 4
                val gridAlpha = gridProgress.coerceIn(0f, 1f)
                val baseDimAlpha = 0.09f * gridAlpha
                for (row in 0 until 7) {
                    val active = row == 2 || row == 4
                    val brightness = if (active) {
                        dotEntryReveal(entryRanks[colonOffset + row], litProgress)
                    } else {
                        0f
                    }
                    drawMatrixDot(
                        center = Offset(9f, 9f + row * 10.6f),
                        color = colonColor,
                        baseDimAlpha = baseDimAlpha,
                        brightness = brightness,
                        activeRadius = 3.9f,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(colonGapDp))

        Canvas(modifier = Modifier.size(width = pairWidthDp, height = heightDp)) {
            val uniformScale = size.height / metrics.boxH
            scale(scaleX = uniformScale, scaleY = uniformScale, pivot = Offset.Zero) {
                drawAnimatedDotMatrixDigit(
                    morph = m1Morph,
                    originX = 0f,
                    color = primaryColor,
                    entryRanks = entryRanks,
                    entryOffset = DOT_MATRIX_DIGIT_CELLS * 2,
                    gridProgress = gridProgress,
                    litProgress = litProgress,
                )
                drawAnimatedDotMatrixDigit(
                    morph = m2Morph,
                    originX = metrics.digitBoxW + metrics.digitGap,
                    color = primaryColor,
                    entryRanks = entryRanks,
                    entryOffset = DOT_MATRIX_DIGIT_CELLS * 3,
                    gridProgress = gridProgress,
                    litProgress = litProgress,
                )
            }
        }
    }
}

private fun DrawScope.drawAnimatedDotMatrixDigit(
    morph: DotMatrixDigitMorphState,
    originX: Float,
    color: Color,
    entryRanks: FloatArray,
    entryOffset: Int,
    gridProgress: Float,
    litProgress: Float,
) {
    val gridAlpha = gridProgress.coerceIn(0f, 1f)
    val baseDimAlpha = 0.09f * gridAlpha
    val morphP = morph.progress.value.coerceIn(0f, 1f)
    val isMorphing = morph.fromDigit != morph.toDigit && morphP < 0.999f
    val fromRows = DOT_MATRIX_BITMAPS[morph.fromDigit] ?: DOT_MATRIX_BITMAPS.getValue('0')
    val toRows = DOT_MATRIX_BITMAPS[morph.toDigit] ?: DOT_MATRIX_BITMAPS.getValue('0')

    for (row in 0 until 7) {
        val fromBits = fromRows[row]
        val toBits = toRows[row]
        val cy = 9f + row * 10.6f
        for (col in 0 until 5) {
            val mask = 1 shl (4 - col)
            val cellIndex = row * 5 + col
            val wasLit = (fromBits and mask) != 0
            val nowLit = (toBits and mask) != 0

            val morphBrightness = if (!isMorphing) {
                if (nowLit) 1f else 0f
            } else {
                when {
                    // Shared lit dots remain completely steady
                    wasLit && nowLit -> 1f
                    // Extinguished dots cascade off one by one
                    wasLit -> 1f - sequentialCascade(morph.offRanks[cellIndex], morph.offCount, morphP)
                    // Newly illuminated dots cascade on one by one concurrently
                    nowLit -> sequentialCascade(morph.onRanks[cellIndex], morph.onCount, morphP)
                    else -> 0f
                }
            }

            val entryGate = dotEntryReveal(entryRanks[entryOffset + cellIndex], litProgress)
            val brightness = (morphBrightness * entryGate).coerceIn(0f, 1f)

            drawMatrixDot(
                center = Offset(originX + 7f + col * 10.5f, cy),
                color = color,
                baseDimAlpha = baseDimAlpha,
                brightness = brightness,
                activeRadius = 3.85f,
            )
        }
    }
}

private fun DrawScope.drawMatrixDot(
    center: Offset,
    color: Color,
    baseDimAlpha: Float,
    brightness: Float,
    activeRadius: Float,
) {
    val dotAlpha = baseDimAlpha + (1f - baseDimAlpha) * brightness
    val dotRadius = 3.1f + (activeRadius - 3.1f) * brightness
    if (brightness in 0.04f..0.96f) {
        val haloAlpha = 0.18f * sin(brightness * PI).toFloat()
        drawCircle(
            color = color.copy(alpha = haloAlpha),
            radius = 5.1f,
            center = center,
        )
    }
    drawCircle(
        color = color.copy(alpha = dotAlpha),
        radius = dotRadius,
        center = center,
    )
}

private fun smoothStep(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

private fun dotEntryReveal(rankNorm: Float, litProgress: Float): Float {
    val p = litProgress.coerceIn(0f, 1f)
    if (p >= 0.999f) return 1f
    if (p <= 0.001f) return 0f
    val window = 0.28f
    val start = rankNorm * (1f - window)
    return smoothStep((p - start) / window)
}

private fun sequentialCascade(rank: Int, count: Int, progress: Float): Float {
    if (rank < 0 || count <= 0) return progress
    if (count == 1) return smoothStep(progress)
    val window = (1.5f / count).coerceIn(0.24f, 0.55f)
    val start = (rank.toFloat() / (count - 1).toFloat()) * (1f - window)
    return smoothStep((progress - start) / window)
}

@Composable
private fun StyledDigitPairCanvas(
    clockStyle: ClockStyle,
    digits: String,
    color: Color,
    metrics: ClockNumeralMetrics,
    enterAnimationKey: Int,
    modifier: Modifier,
) {
    val firstDigit = digits.getOrElse(0) { '0' }
    val secondDigit = digits.getOrElse(1) { '0' }

    val firstMorph = rememberStrokeDigitMorph(firstDigit, clockStyle, enterAnimationKey)
    val secondMorph = rememberStrokeDigitMorph(secondDigit, clockStyle, enterAnimationKey)

    val scratchAndroidPath = remember { android.graphics.Path() }
    val scratchComposePath = remember { scratchAndroidPath.asComposePath() }
    val pathMeasure = remember { android.graphics.PathMeasure() }
    val posTanBuffer = remember { FloatArray(2) }

    Canvas(modifier = modifier) {
        val uniformScale = size.height / metrics.boxH
        val cache = when (clockStyle) {
            ClockStyle.SAMSUNG_BOLD -> ROUNDED_STROKE_CACHE
            ClockStyle.HOLLOW_NEON -> HOLLOW_PERIMETER_CACHE
            ClockStyle.DOT_MATRIX -> return@Canvas
        }

        scale(scaleX = uniformScale, scaleY = uniformScale, pivot = Offset.Zero) {
            drawAnimatedVectorDigit(
                clockStyle = clockStyle,
                morph = firstMorph,
                cache = cache,
                color = color,
                scratchAndroidPath = scratchAndroidPath,
                scratchComposePath = scratchComposePath,
                pathMeasure = pathMeasure,
                posBuffer = posTanBuffer,
            )
            translate(left = metrics.digitBoxW + metrics.digitGap) {
                drawAnimatedVectorDigit(
                    clockStyle = clockStyle,
                    morph = secondMorph,
                    cache = cache,
                    color = color,
                    scratchAndroidPath = scratchAndroidPath,
                    scratchComposePath = scratchComposePath,
                    pathMeasure = pathMeasure,
                    posBuffer = posTanBuffer,
                )
            }
        }
    }
}

private fun DrawScope.drawAnimatedVectorDigit(
    clockStyle: ClockStyle,
    morph: StrokeDigitMorphState,
    cache: Map<Char, CachedDigitGeometry>,
    color: Color,
    scratchAndroidPath: android.graphics.Path,
    scratchComposePath: Path,
    pathMeasure: android.graphics.PathMeasure,
    posBuffer: FloatArray,
) {
    val p = morph.progress.value.coerceIn(0f, 1f)
    val isMorphing = morph.fromDigit != morph.toDigit && p < 0.999f

    if (!isMorphing) {
        val geom = cache[morph.toDigit] ?: cache.getValue('0')
        drawStaticVectorPath(clockStyle = clockStyle, path = geom.fullComposePath, color = color, alpha = 1f)
        return
    }

    // Phase 1: Erase old digit along stroke / perimeter edge
    if (p < 0.44f) {
        val oldGeom = cache[morph.fromDigit] ?: cache.getValue('0')
        val eraseT = smoothStep(p / 0.44f)
        val fadeOut = 1f - ((eraseT - 0.82f) / 0.18f).coerceIn(0f, 1f)
        for (contour in oldGeom.contours) {
            val startD = contour.length * eraseT
            val stopD = contour.length
            if (stopD - startD <= 0.5f) continue

            pathMeasure.setPath(contour.androidPath, false)
            scratchAndroidPath.rewind()
            if (pathMeasure.getSegment(startD, stopD, scratchAndroidPath, true)) {
                drawStaticVectorPath(
                    clockStyle = clockStyle,
                    path = scratchComposePath,
                    color = color,
                    alpha = fadeOut,
                )
                if (clockStyle == ClockStyle.HOLLOW_NEON && eraseT in 0.04f..0.90f) {
                    if (pathMeasure.getPosTan(startD, posBuffer, null)) {
                        val tip = Offset(posBuffer[0], posBuffer[1])
                        drawCircle(
                            color = color.copy(alpha = 0.30f * fadeOut),
                            radius = 4.5f,
                            center = tip,
                        )
                        drawCircle(
                            color = color.copy(alpha = 0.90f * fadeOut),
                            radius = 2.0f,
                            center = tip,
                        )
                    }
                }
            }
        }
    }

    // Phase 2: Handwrite / edge-trace new digit smoothly into place
    if (p > 0.38f) {
        val newGeom = cache[morph.toDigit] ?: cache.getValue('0')
        val writeMaster = ((p - 0.38f) / 0.62f).coerceIn(0f, 1f)
        for (index in newGeom.contours.indices) {
            val contour = newGeom.contours[index]
            val localRaw = if (clockStyle == ClockStyle.HOLLOW_NEON && index > 0) {
                ((writeMaster - 0.14f) / 0.86f).coerceIn(0f, 1f)
            } else {
                writeMaster
            }
            val writeT = smoothStep(localRaw)
            val stopD = contour.length * writeT
            if (stopD <= 0.5f) continue

            val fadeIn = (writeT / 0.10f).coerceIn(0f, 1f)
            pathMeasure.setPath(contour.androidPath, false)
            scratchAndroidPath.rewind()
            if (pathMeasure.getSegment(0f, stopD, scratchAndroidPath, true)) {
                drawStaticVectorPath(
                    clockStyle = clockStyle,
                    path = scratchComposePath,
                    color = color,
                    alpha = fadeIn,
                )
                if (pathMeasure.getPosTan(stopD, posBuffer, null)) {
                    val tip = Offset(posBuffer[0], posBuffer[1])
                    val spark = sin(writeT * PI).toFloat()
                    if (clockStyle == ClockStyle.HOLLOW_NEON && writeT in 0.03f..0.97f) {
                        drawCircle(
                            color = color.copy(alpha = 0.38f * spark),
                            radius = 5.2f,
                            center = tip,
                        )
                        drawCircle(
                            color = color.copy(alpha = 0.95f * spark),
                            radius = 2.2f,
                            center = tip,
                        )
                    } else if (clockStyle == ClockStyle.SAMSUNG_BOLD && writeT in 0.04f..0.96f) {
                        drawCircle(
                            color = color.copy(alpha = 0.26f * spark),
                            radius = 8.4f,
                            center = tip,
                        )
                        drawCircle(
                            color = color.copy(alpha = 0.55f * spark),
                            radius = 5.7f,
                            center = tip,
                        )
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawStaticVectorPath(
    clockStyle: ClockStyle,
    path: Path,
    color: Color,
    alpha: Float,
) {
    when (clockStyle) {
        ClockStyle.SAMSUNG_BOLD -> {
            drawPath(
                path = path,
                color = color.copy(alpha = color.alpha * alpha),
                style = Stroke(
                    width = 11.4f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }

        ClockStyle.HOLLOW_NEON -> {
            drawPath(
                path = path,
                color = color.copy(alpha = color.alpha * 0.22f * alpha),
                style = Stroke(
                    width = 5.4f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
            drawPath(
                path = path,
                color = color.copy(alpha = color.alpha * alpha),
                style = Stroke(
                    width = 2.8f,
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
        }

        ClockStyle.DOT_MATRIX -> Unit
    }
}

@Composable
private fun StyledColonCanvas(
    clockStyle: ClockStyle,
    color: Color,
    metrics: ClockNumeralMetrics,
    modifier: Modifier,
) {
    Canvas(modifier = modifier) {
        val uniformScale = size.height / metrics.boxH
        scale(scaleX = uniformScale, scaleY = uniformScale, pivot = Offset.Zero) {
            when (clockStyle) {
                ClockStyle.SAMSUNG_BOLD -> {
                    drawCircle(color = color, radius = 5.3f, center = Offset(9f, 29f))
                    drawCircle(color = color, radius = 5.3f, center = Offset(9f, 56f))
                }

                ClockStyle.HOLLOW_NEON -> {
                    drawHollowColonDot(cy = 29f, color = color)
                    drawHollowColonDot(cy = 56f, color = color)
                }

                ClockStyle.DOT_MATRIX -> Unit
            }
        }
    }
}

private fun DrawScope.drawHollowColonDot(cy: Float, color: Color) {
    drawCircle(
        color = color.copy(alpha = 0.24f),
        radius = 6.0f,
        center = Offset(9f, cy),
    )
    drawCircle(
        color = color,
        radius = 4.8f,
        center = Offset(9f, cy),
        style = Stroke(width = 2.2f),
    )
}

private fun buildSingleGeometricPath(
    digit: Char,
    dx: Float,
    dy: Float,
): Path = Path().apply {
    val top = 10f + dy
    val bottom = 74f - dy
    val left = 9f + dx
    val right = 47f + dx

    when (digit) {
        '0' -> {
            moveTo(28f + dx, top)
            cubicTo(42f + dx, top, right, 20f, right, 42f)
            cubicTo(right, 64f, 42f + dx, bottom, 28f + dx, bottom)
            cubicTo(14f + dx, bottom, left, 64f, left, 42f)
            cubicTo(left, 20f, 14f + dx, top, 28f + dx, top)
            close()
        }

        '1' -> {
            moveTo(17f + dx, 22f)
            lineTo(31f + dx, top)
            lineTo(31f + dx, bottom)
        }

        '2' -> {
            moveTo(12f + dx, 24f)
            cubicTo(12f + dx, 14f + dy * 0.5f, 19f + dx, top, 28f + dx, top)
            cubicTo(39f + dx, top, 46f + dx, 16f + dy * 0.5f, 46f + dx, 26f + dy * 0.5f)
            cubicTo(46f + dx, 37f, 36f + dx, 46f, 12f + dx, bottom)
            lineTo(46f + dx, bottom)
        }

        '3' -> {
            moveTo(13f + dx, 19f)
            cubicTo(17f + dx, 12f + dy * 0.5f, 22f + dx, top, 29f + dx, top)
            cubicTo(39f + dx, top, 45f + dx, 16f + dy * 0.5f, 45f + dx, 25f + dy * 0.5f)
            cubicTo(45f + dx, 34f, 39f + dx, 40f, 27f + dx, 41f)
            cubicTo(40f + dx, 42f, right, 48f, right, 59f - dy * 0.5f)
            cubicTo(right, 69f - dy * 0.5f, 39f + dx, bottom, 28f + dx, bottom)
            cubicTo(19f + dx, bottom, 13f + dx, 70f - dy * 0.5f, 11f + dx, 65f - dy * 0.5f)
        }

        '4' -> {
            moveTo(37f + dx, bottom)
            lineTo(37f + dx, top)
            lineTo(10f + dx, 53f)
            lineTo(48f + dx, 53f)
        }

        '5' -> {
            moveTo(44f + dx, top)
            lineTo(17f + dx, top)
            lineTo(14f + dx, 38f)
            cubicTo(19f + dx, 34f, 24f + dx, 33f, 30f + dx, 33f)
            cubicTo(40f + dx, 33f, right, 40f, right, 54f - dy * 0.5f)
            cubicTo(right, 67f - dy * 0.5f, 39f + dx, bottom, 27f + dx, bottom)
            cubicTo(18f + dx, bottom, 13f + dx, 70f - dy * 0.5f, 11f + dx, 64f - dy * 0.5f)
        }

        '6' -> {
            moveTo(40f + dx, 12f + dy * 0.5f)
            cubicTo(31f + dx, 9f + dy * 0.5f, 23f + dx, 12f + dy * 0.5f, 16f + dx, 21f)
            cubicTo(11f + dx, 29f, 10f + dx, 42f, 10f + dx, 53f)
            cubicTo(10f + dx, 67f - dy * 0.5f, 18f + dx, bottom, 29f + dx, bottom)
            cubicTo(40f + dx, bottom, right, 66f - dy * 0.5f, right, 55f)
            cubicTo(right, 44f, 39f + dx, 37f, 29f + dx, 37f)
            cubicTo(20f + dx, 37f, 13f + dx, 42f, 11f + dx, 50f)
        }

        '7' -> {
            moveTo(12f + dx, top)
            lineTo(45f + dx, top)
            cubicTo(37f + dx, 31f, 28f + dx, 52f, 24f + dx, bottom)
        }

        // Single continuous figure-8 contour for smooth single-stroke handwriting
        '8' -> {
            moveTo(28f + dx, 40f)
            cubicTo(17f + dx, 40f, 11f + dx, 33f, 11f + dx, 24f)
            cubicTo(11f + dx, 15f + dy * 0.5f, 18f + dx, top, 28f + dx, top)
            cubicTo(38f + dx, top, 45f + dx, 15f + dy * 0.5f, 45f + dx, 24f)
            cubicTo(45f + dx, 33f, 39f + dx, 40f, 28f + dx, 40f)
            cubicTo(16f + dx, 40f, left, 47f, left, 58f - dy * 0.5f)
            cubicTo(left, 68f - dy * 0.5f, 17f + dx, bottom, 28f + dx, bottom)
            cubicTo(39f + dx, bottom, right, 68f - dy * 0.5f, right, 58f - dy * 0.5f)
            cubicTo(right, 47f, 40f + dx, 40f, 28f + dx, 40f)
        }

        // Start from bowl toward stem so handwriting flows naturally
        '9' -> {
            moveTo(45f + dx, 34f)
            cubicTo(43f + dx, 42f, 36f + dx, 47f, 27f + dx, 47f)
            cubicTo(17f + dx, 47f, left, 40f, left, 29f)
            cubicTo(left, 18f + dy * 0.5f, 16f + dx, top, 27f + dx, top)
            cubicTo(38f + dx, top, 46f + dx, 17f + dy * 0.5f, 46f + dx, 31f)
            cubicTo(46f + dx, 42f, 45f + dx, 55f, 40f + dx, 63f)
            cubicTo(33f + dx, 72f - dy * 0.5f, 25f + dx, 75f - dy * 0.5f, 16f + dx, 72f - dy * 0.5f)
        }

        else -> {
            moveTo(28f + dx, top)
            cubicTo(42f + dx, top, right, 20f, right, 42f)
            cubicTo(right, 64f, 42f + dx, bottom, 28f + dx, bottom)
            cubicTo(14f + dx, bottom, left, 64f, left, 42f)
            cubicTo(left, 20f, 14f + dx, top, 28f + dx, top)
            close()
        }
    }
}
