package com.example.chargingaod.presentation.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.chargingaod.model.ColorTheme
import com.example.chargingaod.model.TimeOfDayPeriod
import com.example.chargingaod.model.WeatherCondition

data class BoardPalette(
    val background: Color,
    val skyTopColor: Color,
    val skyHorizonColor: Color,
    val ambientAccentColor: Color,
    val auraColor: Color,
    val auraAlpha: Float,
    val clockPrimary: Color,
    val clockSecondary: Color,
    val dateColor: Color,
    val ringActive: Color,
    val ringGlow: Color,
    val ringTrack: Color,
    val chargingAccent: Color,
    val weatherIconPrimary: Color,
    val weatherIconSecondary: Color,
    val pillSurface: Color,
    val subtleText: Color,
)

fun resolveBoardPalette(
    theme: ColorTheme,
    timeOfDay: TimeOfDayPeriod,
    weather: WeatherCondition,
): BoardPalette {
    val pureBlack = Color(0xFF000000)

    if (theme == ColorTheme.DYNAMIC_ATMOSPHERE) {
        return resolveDynamicAtmospherePalette(
            background = pureBlack,
            timeOfDay = timeOfDay,
            weather = weather,
        )
    }

    val (periodTop, periodAuraAlpha) = when (timeOfDay) {
        TimeOfDayPeriod.DAWN -> Color(0xFF28173A) to 0.30f
        TimeOfDayPeriod.MORNING -> Color(0xFF0C2A45) to 0.32f
        TimeOfDayPeriod.AFTERNOON -> Color(0xFF0F3163) to 0.34f
        TimeOfDayPeriod.SUNSET -> Color(0xFF2D1433) to 0.34f
        TimeOfDayPeriod.NIGHT -> Color(0xFF090E29) to 0.26f
    }

    val weatherTint = when (weather) {
        WeatherCondition.CLEAR -> Color(0xFFFDE68A)
        WeatherCondition.PARTLY_CLOUDY -> Color(0xFFCBD5E1)
        WeatherCondition.OVERCAST, WeatherCondition.FOG -> Color(0xFF94A3B8)
        WeatherCondition.RAIN -> Color(0xFF38BDF8)
        WeatherCondition.STORM -> Color(0xFF818CF8)
        WeatherCondition.SNOW -> Color(0xFFE0F2FE)
    }

    return when (theme) {
        ColorTheme.GLACIER_BLUE -> BoardPalette(
            background = pureBlack,
            skyTopColor = lerp(Color(0xFF0B253E), periodTop, 0.35f),
            skyHorizonColor = lerp(Color(0xFF0EA5E9), weatherTint, 0.25f),
            ambientAccentColor = weatherTint,
            auraColor = Color(0xFF38BDF8),
            auraAlpha = periodAuraAlpha,
            clockPrimary = Color(0xFFEBF7FF),
            clockSecondary = Color(0xFF7DD3FC),
            dateColor = Color(0xFFBAE6FD),
            ringActive = Color(0xFF38BDF8),
            ringGlow = Color(0xFF0284C7),
            ringTrack = Color(0xFF10202C),
            chargingAccent = Color(0xFF67E8F9),
            weatherIconPrimary = Color(0xFF7DD3FC),
            weatherIconSecondary = Color(0xFFE0F2FE),
            pillSurface = Color(0xFF0E2030),
            subtleText = Color(0xFF90B7CE),
        )

        ColorTheme.MINT_EMERALD -> BoardPalette(
            background = pureBlack,
            skyTopColor = lerp(Color(0xFF082C26), periodTop, 0.30f),
            skyHorizonColor = lerp(Color(0xFF10B981), weatherTint, 0.22f),
            ambientAccentColor = weatherTint,
            auraColor = Color(0xFF34D399),
            auraAlpha = periodAuraAlpha,
            clockPrimary = Color(0xFFECFFF7),
            clockSecondary = Color(0xFF6EE7B7),
            dateColor = Color(0xFFA7F3D0),
            ringActive = Color(0xFF34D399),
            ringGlow = Color(0xFF059669),
            ringTrack = Color(0xFF0E231C),
            chargingAccent = Color(0xFF5EEAD4),
            weatherIconPrimary = Color(0xFF6EE7B7),
            weatherIconSecondary = Color(0xFFD1FAE5),
            pillSurface = Color(0xFF0D231C),
            subtleText = Color(0xFF8ABCA8),
        )

        ColorTheme.SUNSET_CORAL -> BoardPalette(
            background = pureBlack,
            skyTopColor = lerp(Color(0xFF2F1426), periodTop, 0.35f),
            skyHorizonColor = lerp(Color(0xFFFB7185), weatherTint, 0.20f),
            ambientAccentColor = Color(0xFFFDBA74),
            auraColor = Color(0xFFFB7185),
            auraAlpha = periodAuraAlpha,
            clockPrimary = Color(0xFFFFF2ED),
            clockSecondary = Color(0xFFFDA4AF),
            dateColor = Color(0xFFFECDD3),
            ringActive = Color(0xFFFB923C),
            ringGlow = Color(0xFFEA580C),
            ringTrack = Color(0xFF261412),
            chargingAccent = Color(0xFFFBBF24),
            weatherIconPrimary = Color(0xFFFDBA74),
            weatherIconSecondary = Color(0xFFFDA4AF),
            pillSurface = Color(0xFF261418),
            subtleText = Color(0xFFD29E97),
        )

        ColorTheme.LAVENDER_MIST -> BoardPalette(
            background = pureBlack,
            skyTopColor = lerp(Color(0xFF1E143B), periodTop, 0.35f),
            skyHorizonColor = lerp(Color(0xFF8B5CF6), weatherTint, 0.22f),
            ambientAccentColor = Color(0xFFDDD6FE),
            auraColor = Color(0xFFA78BFA),
            auraAlpha = periodAuraAlpha,
            clockPrimary = Color(0xFFF5F3FF),
            clockSecondary = Color(0xFFC4B5FD),
            dateColor = Color(0xFFDDD6FE),
            ringActive = Color(0xFFA78BFA),
            ringGlow = Color(0xFF7C3AED),
            ringTrack = Color(0xFF1A152B),
            chargingAccent = Color(0xFFE879F9),
            weatherIconPrimary = Color(0xFFC4B5FD),
            weatherIconSecondary = Color(0xFFEDE9FE),
            pillSurface = Color(0xFF1B152C),
            subtleText = Color(0xFFAC9FD0),
        )

        ColorTheme.WARM_AMBER -> BoardPalette(
            background = pureBlack,
            skyTopColor = lerp(Color(0xFF2B1A08), periodTop, 0.25f),
            skyHorizonColor = lerp(Color(0xFFD97706), weatherTint, 0.18f),
            ambientAccentColor = Color(0xFFFDE68A),
            auraColor = Color(0xFFF59E0B),
            auraAlpha = periodAuraAlpha * 0.90f,
            clockPrimary = Color(0xFFFFF3DC),
            clockSecondary = Color(0xFFFBBF24),
            dateColor = Color(0xFFFDE68A),
            ringActive = Color(0xFFF59E0B),
            ringGlow = Color(0xFFD97706),
            ringTrack = Color(0xFF241A0B),
            chargingAccent = Color(0xFFFCD34D),
            weatherIconPrimary = Color(0xFFFBBF24),
            weatherIconSecondary = Color(0xFFFEF3C7),
            pillSurface = Color(0xFF24190B),
            subtleText = Color(0xFFC8A772),
        )

        ColorTheme.PURE_MONO -> BoardPalette(
            background = pureBlack,
            skyTopColor = lerp(Color(0xFF181A20), periodTop, 0.20f),
            skyHorizonColor = Color(0xFF525866),
            ambientAccentColor = Color(0xFFE4E4E7),
            auraColor = Color(0xFFE4E4E7),
            auraAlpha = 0.20f,
            clockPrimary = Color(0xFFFFFFFF),
            clockSecondary = Color(0xFFD4D4D8),
            dateColor = Color(0xFFE4E4E7),
            ringActive = Color(0xFFF4F4F5),
            ringGlow = Color(0xFFA1A1AA),
            ringTrack = Color(0xFF1F1F23),
            chargingAccent = Color(0xFFFFFFFF),
            weatherIconPrimary = Color(0xFFF4F4F5),
            weatherIconSecondary = Color(0xFFA1A1AA),
            pillSurface = Color(0xFF1A1B20),
            subtleText = Color(0xFFB4B4BD),
        )

        ColorTheme.DYNAMIC_ATMOSPHERE -> resolveDynamicAtmospherePalette(
            background = pureBlack,
            timeOfDay = timeOfDay,
            weather = weather,
        )
    }
}

private fun resolveDynamicAtmospherePalette(
    background: Color,
    timeOfDay: TimeOfDayPeriod,
    weather: WeatherCondition,
): BoardPalette {
    val base = when (timeOfDay) {
        TimeOfDayPeriod.DAWN -> BaseAtmosphere(
            skyTop = Color(0xFF24163D),
            skyHorizon = Color(0xFFFF8C61),
            ambientAccent = Color(0xFFFDBA74),
            aura = Color(0xFFFB923C),
            auraAlpha = 0.36f,
            primary = Color(0xFFFFF5EC),
            secondary = Color(0xFFFDBA74),
            ring = Color(0xFFFB7185),
            ringGlow = Color(0xFFF97316),
            accent = Color(0xFFFDE047),
        )

        TimeOfDayPeriod.MORNING -> BaseAtmosphere(
            skyTop = Color(0xFF0B3B5E),
            skyHorizon = Color(0xFF38BDF8),
            ambientAccent = Color(0xFF67E8F9),
            aura = Color(0xFF38BDF8),
            auraAlpha = 0.36f,
            primary = Color(0xFFF0FAFF),
            secondary = Color(0xFF67E8F9),
            ring = Color(0xFF22D3EE),
            ringGlow = Color(0xFF0284C7),
            accent = Color(0xFF6EE7B7),
        )

        TimeOfDayPeriod.AFTERNOON -> BaseAtmosphere(
            skyTop = Color(0xFF0E3A7A),
            skyHorizon = Color(0xFF60A5FA),
            ambientAccent = Color(0xFFBAE6FD),
            aura = Color(0xFF60A5FA),
            auraAlpha = 0.38f,
            primary = Color(0xFFFFFFFF),
            secondary = Color(0xFF93C5FD),
            ring = Color(0xFF3B82F6),
            ringGlow = Color(0xFF2563EB),
            accent = Color(0xFF34D399),
        )

        TimeOfDayPeriod.SUNSET -> BaseAtmosphere(
            skyTop = Color(0xFF26133B),
            skyHorizon = Color(0xFFF97316),
            ambientAccent = Color(0xFFFDA4AF),
            aura = Color(0xFFFB7185),
            auraAlpha = 0.40f,
            primary = Color(0xFFFFF2E8),
            secondary = Color(0xFFFDA4AF),
            ring = Color(0xFFFB7185),
            ringGlow = Color(0xFFEA580C),
            accent = Color(0xFFFBBF24),
        )

        TimeOfDayPeriod.NIGHT -> BaseAtmosphere(
            skyTop = Color(0xFF0B1033),
            skyHorizon = Color(0xFF4F46E5),
            ambientAccent = Color(0xFF7DD3FC),
            aura = Color(0xFF6366F1),
            auraAlpha = 0.30f,
            primary = Color(0xFFE6ECFF),
            secondary = Color(0xFF818CF8),
            ring = Color(0xFF6366F1),
            ringGlow = Color(0xFF4338CA),
            accent = Color(0xFF5EEAD4),
        )
    }

    return when (weather) {
        WeatherCondition.CLEAR -> BoardPalette(
            background = background,
            skyTopColor = base.skyTop,
            skyHorizonColor = base.skyHorizon,
            ambientAccentColor = base.ambientAccent,
            auraColor = base.aura,
            auraAlpha = base.auraAlpha,
            clockPrimary = base.primary,
            clockSecondary = base.secondary,
            dateColor = lerp(base.primary, base.secondary, 0.35f),
            ringActive = base.ring,
            ringGlow = base.ringGlow,
            ringTrack = lerp(background, base.ring, 0.16f),
            chargingAccent = base.accent,
            weatherIconPrimary = base.accent,
            weatherIconSecondary = base.secondary,
            pillSurface = lerp(background, base.skyHorizon, 0.20f),
            subtleText = lerp(base.secondary, Color(0xFFCBD5E1), 0.35f),
        )

        WeatherCondition.PARTLY_CLOUDY -> BoardPalette(
            background = background,
            skyTopColor = lerp(base.skyTop, Color(0xFF273449), 0.25f),
            skyHorizonColor = lerp(base.skyHorizon, Color(0xFF94A3B8), 0.30f),
            ambientAccentColor = lerp(base.ambientAccent, Color(0xFFE2E8F0), 0.40f),
            auraColor = lerp(base.aura, Color(0xFF94A3B8), 0.25f),
            auraAlpha = base.auraAlpha * 0.90f,
            clockPrimary = base.primary,
            clockSecondary = lerp(base.secondary, Color(0xFFE2E8F0), 0.25f),
            dateColor = Color(0xFFE2E8F0),
            ringActive = lerp(base.ring, Color(0xFF60A5FA), 0.25f),
            ringGlow = base.ringGlow,
            ringTrack = lerp(background, base.ring, 0.15f),
            chargingAccent = base.accent,
            weatherIconPrimary = base.secondary,
            weatherIconSecondary = Color(0xFFE2E8F0),
            pillSurface = lerp(background, base.skyHorizon, 0.18f),
            subtleText = Color(0xFFAAB8C8),
        )

        WeatherCondition.OVERCAST, WeatherCondition.FOG -> BoardPalette(
            background = background,
            skyTopColor = lerp(base.skyTop, Color(0xFF283240), 0.50f),
            skyHorizonColor = lerp(base.skyHorizon, Color(0xFF64748B), 0.55f),
            ambientAccentColor = lerp(base.ambientAccent, Color(0xFFCBD5E1), 0.55f),
            auraColor = lerp(base.aura, Color(0xFF94A3B8), 0.55f),
            auraAlpha = 0.28f,
            clockPrimary = Color(0xFFF1F5F9),
            clockSecondary = lerp(base.secondary, Color(0xFFCBD5E1), 0.45f),
            dateColor = Color(0xFFD8E1EB),
            ringActive = lerp(base.ring, Color(0xFF94A3B8), 0.42f),
            ringGlow = Color(0xFF64748B),
            ringTrack = Color(0xFF171D26),
            chargingAccent = lerp(base.accent, Color(0xFF5EEAD4), 0.40f),
            weatherIconPrimary = Color(0xFFDDE5EE),
            weatherIconSecondary = Color(0xFF94A3B8),
            pillSurface = Color(0xFF1A212B),
            subtleText = Color(0xFF9EACC0),
        )

        WeatherCondition.RAIN -> BoardPalette(
            background = background,
            skyTopColor = lerp(base.skyTop, Color(0xFF0A243B), 0.60f),
            skyHorizonColor = lerp(base.skyHorizon, Color(0xFF0EA5E9), 0.65f),
            ambientAccentColor = Color(0xFF7DD3FC),
            auraColor = Color(0xFF0EA5E9),
            auraAlpha = 0.34f,
            clockPrimary = Color(0xFFEAF6FF),
            clockSecondary = Color(0xFF38BDF8),
            dateColor = Color(0xFFBAE6FD),
            ringActive = Color(0xFF0EA5E9),
            ringGlow = Color(0xFF0369A1),
            ringTrack = Color(0xFF0E1D29),
            chargingAccent = Color(0xFF5EEAD4),
            weatherIconPrimary = Color(0xFF7DD3FC),
            weatherIconSecondary = Color(0xFF38BDF8),
            pillSurface = Color(0xFF0F2231),
            subtleText = Color(0xFF8CB4CF),
        )

        WeatherCondition.STORM -> BoardPalette(
            background = background,
            skyTopColor = lerp(base.skyTop, Color(0xFF151238), 0.65f),
            skyHorizonColor = lerp(base.skyHorizon, Color(0xFF6366F1), 0.65f),
            ambientAccentColor = Color(0xFFFACC15),
            auraColor = Color(0xFF818CF8),
            auraAlpha = 0.36f,
            clockPrimary = Color(0xFFF1EEFF),
            clockSecondary = Color(0xFF818CF8),
            dateColor = Color(0xFFC7D2FE),
            ringActive = Color(0xFF818CF8),
            ringGlow = Color(0xFF4F46E5),
            ringTrack = Color(0xFF15162B),
            chargingAccent = Color(0xFFFACC15),
            weatherIconPrimary = Color(0xFFC7D2FE),
            weatherIconSecondary = Color(0xFFFACC15),
            pillSurface = Color(0xFF181A33),
            subtleText = Color(0xFFA0A5D0),
        )

        WeatherCondition.SNOW -> BoardPalette(
            background = background,
            skyTopColor = lerp(base.skyTop, Color(0xFF16324E), 0.55f),
            skyHorizonColor = lerp(base.skyHorizon, Color(0xFF93C5FD), 0.60f),
            ambientAccentColor = Color(0xFFE0F2FE),
            auraColor = Color(0xFFBAE6FD),
            auraAlpha = 0.34f,
            clockPrimary = Color(0xFFFFFFFF),
            clockSecondary = Color(0xFFBAE6FD),
            dateColor = Color(0xFFE0F2FE),
            ringActive = Color(0xFF93C5FD),
            ringGlow = Color(0xFF60A5FA),
            ringTrack = Color(0xFF14202E),
            chargingAccent = Color(0xFF7DD3FC),
            weatherIconPrimary = Color(0xFFFFFFFF),
            weatherIconSecondary = Color(0xFFBAE6FD),
            pillSurface = Color(0xFF152231),
            subtleText = Color(0xFFA9C0D6),
        )
    }
}

private data class BaseAtmosphere(
    val skyTop: Color,
    val skyHorizon: Color,
    val ambientAccent: Color,
    val aura: Color,
    val auraAlpha: Float,
    val primary: Color,
    val secondary: Color,
    val ring: Color,
    val ringGlow: Color,
    val accent: Color,
)
