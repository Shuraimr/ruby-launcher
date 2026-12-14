// Pure weather domain models, WMO code mapper, temperature converter and privacy coordinate rounding.
// Why in core:model: shared across platform fetcher, UI widgets and pure JVM unit tests.
//
// Saf hava durumu modelleri, WMO kod eşleyici, sıcaklık dönüştürücü ve gizlilik koordinat yuvarlama.
// Neden core:model'da: platform kaynağı, widget arayüzü ve saf JVM birim testleri paylaşır.
package com.shurai.ruby.core.model

import kotlin.math.round
import kotlin.math.roundToInt

/**
 * Simplified weather categories mapped from WMO Weather interpretation codes (0–99).
 * WMO hava durumu yorumlama kodlarından (0–99) eşlenen sadeleştirilmiş hava kategorileri.
 */
enum class WmoWeatherKind {
    CLEAR,
    PARTLY_CLOUDY,
    OVERCAST,
    FOG,
    DRIZZLE,
    RAIN,
    SNOW,
    SHOWERS,
    THUNDERSTORM,
}

data class WeatherHourlyPoint(
    /** Short hour text like "14:00". / "14:00" gibi kısa saat metni. */
    val hourLabel: String,
    val temperatureC: Double,
    val weatherCode: Int,
) {
    val kind: WmoWeatherKind get() = WmoCodeMapper.map(weatherCode)
}

data class WeatherData(
    val temperatureC: Double,
    val weatherCode: Int,
    val highC: Double,
    val lowC: Double,
    val hourly: List<WeatherHourlyPoint> = emptyList(),
    val cityName: String = "",
    val fetchedAtEpochMs: Long = 0L,
) {
    val kind: WmoWeatherKind get() = WmoCodeMapper.map(weatherCode)
}

object WmoCodeMapper {
    /**
     * Maps an Open-Meteo WMO weather interpretation code (0–99) to a [WmoWeatherKind].
     * Open-Meteo WMO hava kodunu (0–99) [WmoWeatherKind] türüne eşler.
     */
    fun map(code: Int): WmoWeatherKind = when (code) {
        0 -> WmoWeatherKind.CLEAR
        1, 2 -> WmoWeatherKind.PARTLY_CLOUDY
        3 -> WmoWeatherKind.OVERCAST
        45, 48 -> WmoWeatherKind.FOG
        51, 53, 55, 56, 57 -> WmoWeatherKind.DRIZZLE
        61, 63, 65, 66, 67 -> WmoWeatherKind.RAIN
        71, 73, 75, 77, 85, 86 -> WmoWeatherKind.SNOW
        80, 81, 82 -> WmoWeatherKind.SHOWERS
        95, 96, 99 -> WmoWeatherKind.THUNDERSTORM
        else -> WmoWeatherKind.PARTLY_CLOUDY
    }
}

object TemperatureConverter {
    /** Converts Celsius to the rounded integer value for [unit]. / Celsius'u [unit] birimine yuvarlar. */
    fun toDisplayInt(celsius: Double, unit: TemperatureUnit): Int = when (unit) {
        TemperatureUnit.CELSIUS -> celsius.roundToInt()
        TemperatureUnit.FAHRENHEIT -> (celsius * 9.0 / 5.0 + 32.0).roundToInt()
    }
}

object WeatherCoordinatePrivacy {
    /**
     * Rounds latitude/longitude to 2 decimal places (~1.1 km precision) before leaving the device
     * so exact home/street location is never transmitted to Open-Meteo.
     *
     * Cihazdan çıkmadan önce enlem/boylamı 2 ondalık basamağa (~1,1 km) yuvarlar; böylece tam
     * ev/sokak konumu Open-Meteo'ya asla gönderilmez.
     */
    fun roundToCoarse(degrees: Double): Double = round(degrees * 100.0) / 100.0
}
