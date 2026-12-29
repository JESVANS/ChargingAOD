package com.example.chargingaod.model

enum class ClockStyle(
    val displayName: String,
    val description: String,
) {
    SAMSUNG_BOLD("三星经典", "圆润旗舰几何数字"),
    HOLLOW_NEON("极简镂空描边", "透底描边 · 省电防烧屏"),
    DOT_MATRIX("潮流点阵体", "5×7 精密圆点矩阵"),
}

enum class ColorTheme(
    val displayName: String,
    val description: String,
) {
    DYNAMIC_ATMOSPHERE("动态氛围", "随早晚与天气自动变化"),
    GLACIER_BLUE("冰川蓝", "清透科技冷色调"),
    MINT_EMERALD("薄荷翠", "柔和充能青绿色"),
    SUNSET_CORAL("落日珊瑚", "温暖霞光渐变色"),
    LAVENDER_MIST("暮光紫", "静谧夜空淡紫色"),
    WARM_AMBER("暖光琥珀", "柔和低蓝光琥珀色"),
    PURE_MONO("极简纯白", "高对比纯黑白风格"),
}

enum class RingSecondStyle(
    val displayName: String,
    val description: String,
) {
    TICKING("逐秒跳动", "每秒精准跳格 · 更低功耗"),
    SWEEP("连续扫秒", "丝滑连续匀速转动"),
}

enum class RingIndicatorStyle(
    val displayName: String,
    val description: String,
) {
    DOT("点状", "精致圆点标记秒针起点"),
    POINTER("指针", "半截指南针指针 · 醒目亮点"),
}

enum class TimeOfDayPeriod(
    val displayName: String,
) {
    DAWN("清晨"),
    MORNING("上午"),
    AFTERNOON("午后"),
    SUNSET("傍晚"),
    NIGHT("深夜"),
    ;

    companion object {
        fun fromHour(hour: Int): TimeOfDayPeriod = when (hour) {
            in 5..7 -> DAWN
            in 8..11 -> MORNING
            in 12..16 -> AFTERNOON
            in 17..19 -> SUNSET
            else -> NIGHT
        }
    }
}

enum class WeatherCondition(
    val displayName: String,
) {
    CLEAR("晴"),
    PARTLY_CLOUDY("多云"),
    OVERCAST("阴"),
    FOG("雾"),
    RAIN("雨"),
    STORM("雷雨"),
    SNOW("雪"),
}

enum class PresetCity(
    val displayName: String,
    val latitude: Double,
    val longitude: Double,
) {
    AUTO("自动定位", 39.9042, 116.4074),
    BEIJING("北京", 39.9042, 116.4074),
    SHANGHAI("上海", 31.2304, 121.4737),
    GUANGZHOU("广州", 23.1291, 113.2644),
    SHENZHEN("深圳", 22.5431, 114.0579),
    HANGZHOU("杭州", 30.2741, 120.1551),
    CHENGDU("成都", 30.5728, 104.0668),
}

enum class AtmospherePreviewMode(
    val displayName: String,
    val demoHour: Int?,
    val demoWeather: WeatherInfo?,
) {
    LIVE("实时天气与时间", null, null),
    DAWN_CLEAR(
        "演示 · 清晨晴朗",
        6,
        WeatherInfo(
            temperatureC = 16,
            condition = WeatherCondition.CLEAR,
            description = "晴",
            cityName = "晨间演示",
            isDay = true,
            updatedAtMillis = 0L,
        ),
    ),
    DAY_CLOUDY(
        "演示 · 午后多云",
        14,
        WeatherInfo(
            temperatureC = 24,
            condition = WeatherCondition.PARTLY_CLOUDY,
            description = "多云",
            cityName = "午后演示",
            isDay = true,
            updatedAtMillis = 0L,
        ),
    ),
    SUNSET_CLEAR(
        "演示 · 傍晚霞光",
        18,
        WeatherInfo(
            temperatureC = 21,
            condition = WeatherCondition.CLEAR,
            description = "晴",
            cityName = "傍晚演示",
            isDay = true,
            updatedAtMillis = 0L,
        ),
    ),
    NIGHT_RAIN(
        "演示 · 深夜细雨",
        23,
        WeatherInfo(
            temperatureC = 14,
            condition = WeatherCondition.RAIN,
            description = "小雨",
            cityName = "夜间演示",
            isDay = false,
            updatedAtMillis = 0L,
        ),
    ),
    WINTER_SNOW(
        "演示 · 冬日飘雪",
        9,
        WeatherInfo(
            temperatureC = -2,
            condition = WeatherCondition.SNOW,
            description = "小雪",
            cityName = "雪天演示",
            isDay = true,
            updatedAtMillis = 0L,
        ),
    ),
}

data class BoardSettings(
    val clockStyle: ClockStyle = ClockStyle.SAMSUNG_BOLD,
    val colorTheme: ColorTheme = ColorTheme.DYNAMIC_ATMOSPHERE,
    val ringSecondStyle: RingSecondStyle = RingSecondStyle.TICKING,
    val ringIndicatorStyle: RingIndicatorStyle = RingIndicatorStyle.DOT,
    val burnInProtection: Boolean = true,
    val use24Hour: Boolean = true,
    val autoLaunchOnCharge: Boolean = true,
    val autoExitOnUnplug: Boolean = true,
    val autoReturnOnIdle: Boolean = true,
    val presetCity: PresetCity = PresetCity.AUTO,
    val atmospherePreviewMode: AtmospherePreviewMode = AtmospherePreviewMode.LIVE,
)

data class BatteryInfo(
    val level: Int = 72,
    val isCharging: Boolean = true,
    val isFull: Boolean = false,
    val chargeTimeRemainingMinutes: Int? = null,
)

data class WeatherInfo(
    val temperatureC: Int? = null,
    val condition: WeatherCondition = WeatherCondition.CLEAR,
    val description: String = "晴",
    val cityName: String = "本地",
    val isDay: Boolean = true,
    val updatedAtMillis: Long = 0L,
)
