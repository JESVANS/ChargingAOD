package com.example.chargingaod.presentation.board

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.chargingaod.model.WeatherCondition
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun WeatherGlyph(
    condition: WeatherCondition,
    isDay: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier,
) {
    val reusablePath = remember { Path() }
    Canvas(modifier = modifier) {
        when (condition) {
            WeatherCondition.CLEAR -> {
                if (isDay) {
                    drawSun(
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = size.minDimension * 0.22f,
                        rayInner = size.minDimension * 0.31f,
                        rayOuter = size.minDimension * 0.44f,
                        color = primaryColor,
                    )
                } else {
                    drawCrescentMoon(
                        path = reusablePath,
                        center = Offset(size.width * 0.48f, size.height * 0.52f),
                        radius = size.minDimension * 0.30f,
                        color = primaryColor,
                    )
                    drawCircle(
                        color = secondaryColor,
                        radius = size.minDimension * 0.045f,
                        center = Offset(size.width * 0.78f, size.height * 0.26f),
                    )
                    drawCircle(
                        color = secondaryColor.copy(alpha = 0.7f),
                        radius = size.minDimension * 0.032f,
                        center = Offset(size.width * 0.84f, size.height * 0.48f),
                    )
                }
            }

            WeatherCondition.PARTLY_CLOUDY -> {
                if (isDay) {
                    drawSun(
                        center = Offset(size.width * 0.34f, size.height * 0.36f),
                        radius = size.minDimension * 0.14f,
                        rayInner = size.minDimension * 0.20f,
                        rayOuter = size.minDimension * 0.27f,
                        color = primaryColor,
                    )
                } else {
                    drawCrescentMoon(
                        path = reusablePath,
                        center = Offset(size.width * 0.34f, size.height * 0.35f),
                        radius = size.minDimension * 0.18f,
                        color = primaryColor,
                    )
                }
                drawCloud(
                    left = size.width * 0.22f,
                    top = size.height * 0.42f,
                    width = size.width * 0.68f,
                    height = size.height * 0.38f,
                    color = secondaryColor,
                )
            }

            WeatherCondition.OVERCAST -> {
                drawCloud(
                    left = size.width * 0.22f,
                    top = size.height * 0.24f,
                    width = size.width * 0.58f,
                    height = size.height * 0.34f,
                    color = secondaryColor.copy(alpha = 0.65f),
                )
                drawCloud(
                    left = size.width * 0.12f,
                    top = size.height * 0.40f,
                    width = size.width * 0.72f,
                    height = size.height * 0.40f,
                    color = primaryColor,
                )
            }

            WeatherCondition.FOG -> {
                val strokeWidth = size.minDimension * 0.09f
                drawLine(
                    color = secondaryColor,
                    start = Offset(size.width * 0.16f, size.height * 0.30f),
                    end = Offset(size.width * 0.84f, size.height * 0.30f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = primaryColor,
                    start = Offset(size.width * 0.10f, size.height * 0.52f),
                    end = Offset(size.width * 0.90f, size.height * 0.52f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = secondaryColor,
                    start = Offset(size.width * 0.20f, size.height * 0.74f),
                    end = Offset(size.width * 0.78f, size.height * 0.74f),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
            }

            WeatherCondition.RAIN -> {
                drawCloud(
                    left = size.width * 0.14f,
                    top = size.height * 0.16f,
                    width = size.width * 0.72f,
                    height = size.height * 0.40f,
                    color = primaryColor,
                )
                val dropStroke = size.minDimension * 0.085f
                drawRainDrop(0.32f, dropStroke, secondaryColor)
                drawRainDrop(0.52f, dropStroke, secondaryColor)
                drawRainDrop(0.72f, dropStroke, secondaryColor)
            }

            WeatherCondition.STORM -> {
                drawCloud(
                    left = size.width * 0.14f,
                    top = size.height * 0.14f,
                    width = size.width * 0.72f,
                    height = size.height * 0.40f,
                    color = primaryColor,
                )
                reusablePath.rewind()
                reusablePath.apply {
                    moveTo(size.width * 0.54f, size.height * 0.54f)
                    lineTo(size.width * 0.41f, size.height * 0.73f)
                    lineTo(size.width * 0.53f, size.height * 0.73f)
                    lineTo(size.width * 0.46f, size.height * 0.93f)
                    lineTo(size.width * 0.64f, size.height * 0.68f)
                    lineTo(size.width * 0.51f, size.height * 0.68f)
                    close()
                }
                drawPath(path = reusablePath, color = secondaryColor)
            }

            WeatherCondition.SNOW -> {
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val arm = size.minDimension * 0.36f
                val stroke = size.minDimension * 0.075f
                for (i in 0 until 3) {
                    val angle = i * (PI / 3.0)
                    val dx = (cos(angle) * arm).toFloat()
                    val dy = (sin(angle) * arm).toFloat()
                    drawLine(
                        color = if (i == 0) primaryColor else secondaryColor,
                        start = Offset(center.x - dx, center.y - dy),
                        end = Offset(center.x + dx, center.y + dy),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                }
                drawCircle(
                    color = primaryColor,
                    radius = size.minDimension * 0.09f,
                    center = center,
                )
            }
        }
    }
}

@Composable
fun ChargingBoltGlyph(
    color: Color,
    modifier: Modifier = Modifier,
) {
    val boltPath = remember { Path() }
    Canvas(modifier = modifier) {
        boltPath.rewind()
        boltPath.apply {
            moveTo(size.width * 0.58f, size.height * 0.06f)
            lineTo(size.width * 0.20f, size.height * 0.55f)
            lineTo(size.width * 0.48f, size.height * 0.55f)
            lineTo(size.width * 0.38f, size.height * 0.94f)
            lineTo(size.width * 0.80f, size.height * 0.44f)
            lineTo(size.width * 0.51f, size.height * 0.44f)
            close()
        }
        drawPath(path = boltPath, color = color)
    }
}

@Composable
fun NightMoonGlyph(
    color: Color,
    modifier: Modifier = Modifier,
) {
    val moonPath = remember { Path() }
    Canvas(modifier = modifier) {
        drawCrescentMoon(
            path = moonPath,
            center = Offset(size.width * 0.5f, size.height * 0.5f),
            radius = size.minDimension * 0.38f,
            color = color,
        )
    }
}

@Composable
fun RotateGlyph(
    color: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.11f
        val pad = size.minDimension * 0.18f
        drawArc(
            color = color,
            startAngle = -60f,
            sweepAngle = 270f,
            useCenter = false,
            topLeft = Offset(pad, pad),
            size = Size(size.width - pad * 2f, size.height - pad * 2f),
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        val tip = Offset(size.width * 0.78f, size.height * 0.25f)
        drawLine(
            color = color,
            start = tip,
            end = Offset(tip.x - size.width * 0.18f, tip.y - size.height * 0.05f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = tip,
            end = Offset(tip.x + size.width * 0.04f, tip.y + size.height * 0.18f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawSun(
    center: Offset,
    radius: Float,
    rayInner: Float,
    rayOuter: Float,
    color: Color,
) {
    drawCircle(color = color, radius = radius, center = center)
    val stroke = size.minDimension * 0.075f
    for (i in 0 until 8) {
        val angle = i * (PI / 4.0)
        val cosA = cos(angle).toFloat()
        val sinA = sin(angle).toFloat()
        drawLine(
            color = color,
            start = Offset(center.x + cosA * rayInner, center.y + sinA * rayInner),
            end = Offset(center.x + cosA * rayOuter, center.y + sinA * rayOuter),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawRainDrop(
    xRatio: Float,
    strokeWidth: Float,
    color: Color,
) {
    drawLine(
        color = color,
        start = Offset(size.width * xRatio, size.height * 0.66f),
        end = Offset(size.width * (xRatio - 0.07f), size.height * 0.86f),
        strokeWidth = strokeWidth,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawCrescentMoon(
    path: Path,
    center: Offset,
    radius: Float,
    color: Color,
) {
    val outer = Rect(
        left = center.x - radius,
        top = center.y - radius,
        right = center.x + radius,
        bottom = center.y + radius,
    )
    path.rewind()
    path.apply {
        arcTo(outer, startAngleDegrees = -45f, sweepAngleDegrees = 250f, forceMoveTo = true)
        val innerCenter = Offset(center.x + radius * 0.42f, center.y - radius * 0.22f)
        val innerR = radius * 0.78f
        val inner = Rect(
            left = innerCenter.x - innerR,
            top = innerCenter.y - innerR,
            right = innerCenter.x + innerR,
            bottom = innerCenter.y + innerR,
        )
        arcTo(inner, startAngleDegrees = 195f, sweepAngleDegrees = -215f, forceMoveTo = false)
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawCloud(
    left: Float,
    top: Float,
    width: Float,
    height: Float,
    color: Color,
) {
    val baseHeight = height * 0.52f
    drawRoundRect(
        color = color,
        topLeft = Offset(left, top + height - baseHeight),
        size = Size(width, baseHeight),
        cornerRadius = CornerRadius(baseHeight * 0.5f, baseHeight * 0.5f),
    )
    drawCircle(
        color = color,
        radius = width * 0.25f,
        center = Offset(left + width * 0.36f, top + height * 0.42f),
    )
    drawCircle(
        color = color,
        radius = width * 0.20f,
        center = Offset(left + width * 0.64f, top + height * 0.48f),
    )
}
