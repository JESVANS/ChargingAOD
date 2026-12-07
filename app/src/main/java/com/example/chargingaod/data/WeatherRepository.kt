package com.example.chargingaod.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.example.chargingaod.model.PresetCity
import com.example.chargingaod.model.WeatherCondition
import com.example.chargingaod.model.WeatherInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.zip.GZIPInputStream
import kotlin.math.roundToInt

object WeatherRepository {
    private const val PREFS_NAME = "charging_aod_weather_cache"
    private const val KEY_TEMP = "temp_c"
    private const val KEY_HAS_TEMP = "has_temp"
    private const val KEY_CONDITION = "condition"
    private const val KEY_DESC = "description"
    private const val KEY_CITY = "city"
    private const val KEY_IS_DAY = "is_day"
    private const val KEY_UPDATED_AT = "updated_at"
    private const val CACHE_TTL_MS = 30L * 60L * 1000L

    @Volatile
    private var loaded = false
    private val refreshMutex = Mutex()
    private val _weather = MutableStateFlow(WeatherInfo())
    val weather: StateFlow<WeatherInfo> = _weather.asStateFlow()

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val hasTemp = prefs.getBoolean(KEY_HAS_TEMP, false)
            val condRaw = prefs.getString(KEY_CONDITION, null)
            val condition = condRaw?.let {
                runCatching { WeatherCondition.valueOf(it) }.getOrNull()
            } ?: WeatherCondition.CLEAR
            _weather.value = WeatherInfo(
                temperatureC = if (hasTemp) prefs.getInt(KEY_TEMP, 22) else null,
                condition = condition,
                description = prefs.getString(KEY_DESC, null) ?: condition.displayName,
                cityName = prefs.getString(KEY_CITY, null) ?: "本地",
                isDay = prefs.getBoolean(KEY_IS_DAY, true),
                updatedAtMillis = prefs.getLong(KEY_UPDATED_AT, 0L),
            )
            loaded = true
        }
    }

    suspend fun refreshWeather(
        context: Context,
        presetCity: PresetCity,
        force: Boolean = false,
    ): Result<WeatherInfo> = withContext(Dispatchers.IO) {
        refreshMutex.withLock {
            val appContext = context.applicationContext
            ensureLoaded(appContext)
            val current = _weather.value
            val now = System.currentTimeMillis()
            if (!force && current.updatedAtMillis > 0L && now - current.updatedAtMillis < CACHE_TTL_MS) {
                return@withLock Result.success(current)
            }

            val (lat, lon, cityLabel) = resolveCoordinates(appContext, presetCity)
            val endpoint = String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code,is_day&timezone=auto",
                lat,
                lon,
            )

            runCatching {
                val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    requestMethod = "GET"
                    setRequestProperty("Accept-Encoding", "gzip")
                }
                try {
                    val code = connection.responseCode
                    if (code !in 200..299) {
                        error("Weather HTTP $code")
                    }
                    val rawStream = if (connection.contentEncoding?.contains("gzip", ignoreCase = true) == true) {
                        GZIPInputStream(connection.inputStream)
                    } else {
                        connection.inputStream
                    }
                    val body = rawStream.bufferedReader().use { it.readText() }
                    val root = JSONObject(body)
                    val currentObj = root.getJSONObject("current")
                    val tempC = currentObj.getDouble("temperature_2m").roundToInt()
                    val weatherCode = currentObj.getInt("weather_code")
                    val isDay = currentObj.optInt("is_day", 1) == 1
                    val (condition, description) = mapWmoWeatherCode(weatherCode)
                    val info = WeatherInfo(
                        temperatureC = tempC,
                        condition = condition,
                        description = description,
                        cityName = cityLabel,
                        isDay = isDay,
                        updatedAtMillis = System.currentTimeMillis(),
                    )
                    _weather.value = info
                    saveCache(appContext, info)
                    info
                } finally {
                    connection.disconnect()
                }
            }
        }
    }

    private fun resolveCoordinates(
        context: Context,
        presetCity: PresetCity,
    ): Triple<Double, Double, String> {
        if (presetCity != PresetCity.AUTO) {
            return Triple(presetCity.latitude, presetCity.longitude, presetCity.displayName)
        }
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        if (hasCoarse) {
            val location = findBestLastLocation(context)
            if (location != null) {
                return Triple(location.latitude, location.longitude, "当前位置")
            }
        }
        return Triple(PresetCity.BEIJING.latitude, PresetCity.BEIJING.longitude, "默认·北京")
    }

    @Suppress("MissingPermission")
    private fun findBestLastLocation(context: Context): Location? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
            LocationManager.GPS_PROVIDER,
        )
        var best: Location? = null
        for (provider in providers) {
            val candidate = runCatching { manager.getLastKnownLocation(provider) }.getOrNull() ?: continue
            if (best == null || candidate.time > best.time) {
                best = candidate
            }
        }
        return best
    }

    private fun saveCache(context: Context, info: WeatherInfo) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_HAS_TEMP, info.temperatureC != null)
            .putInt(KEY_TEMP, info.temperatureC ?: 0)
            .putString(KEY_CONDITION, info.condition.name)
            .putString(KEY_DESC, info.description)
            .putString(KEY_CITY, info.cityName)
            .putBoolean(KEY_IS_DAY, info.isDay)
            .putLong(KEY_UPDATED_AT, info.updatedAtMillis)
            .apply()
    }

    private fun mapWmoWeatherCode(code: Int): Pair<WeatherCondition, String> = when (code) {
        0 -> WeatherCondition.CLEAR to "晴"
        1 -> WeatherCondition.PARTLY_CLOUDY to "少云"
        2 -> WeatherCondition.PARTLY_CLOUDY to "多云"
        3 -> WeatherCondition.OVERCAST to "阴"
        45, 48 -> WeatherCondition.FOG to "有雾"
        51, 53, 55, 56, 57 -> WeatherCondition.RAIN to "毛毛雨"
        61, 66 -> WeatherCondition.RAIN to "小雨"
        63, 65, 67 -> WeatherCondition.RAIN to "中大雨"
        71, 73, 75, 77, 85, 86 -> WeatherCondition.SNOW to "降雪"
        80, 81, 82 -> WeatherCondition.RAIN to "阵雨"
        95, 96, 99 -> WeatherCondition.STORM to "雷阵雨"
        else -> WeatherCondition.PARTLY_CLOUDY to "多云"
    }
}
