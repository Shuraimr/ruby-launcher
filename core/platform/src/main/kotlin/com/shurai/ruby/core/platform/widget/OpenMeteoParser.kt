// Pure Open-Meteo JSON parser, cache serializer and network-gated weather fetcher.
// Uses Android's built-in org.json and HttpURLConnection (zero external libraries).
//
// Saf Open-Meteo JSON ayrıştırıcısı, önbellek kodlayıcı ve ağ iznine bağlı hava indiricisi.
// Yalnızca Android'in yerleşik org.json ve HttpURLConnection sınıflarını kullanır (ek kütüphane yok).
package com.shurai.ruby.core.platform.widget

import com.shurai.ruby.core.model.WeatherCoordinatePrivacy
import com.shurai.ruby.core.model.WeatherData
import com.shurai.ruby.core.model.WeatherHourlyPoint
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URI
import java.util.Locale

object OpenMeteoParser {
    private const val HOURLY_STRIP_COUNT = 5

    /**
     * Builds the keyless Open-Meteo forecast URL with coordinates rounded to 2 decimal places
     * (~1 km privacy rounding) and no user/device identifiers.
     *
     * Anahtarsız Open-Meteo tahmin adresini 2 ondalık basamağa (~1 km gizlilik yuvarlaması)
     * yuvarlanmış koordinatlarla ve kimliksiz olarak kurar.
     */
    fun buildForecastUrl(latitude: Double, longitude: Double): String {
        val lat = String.format(Locale.US, "%.2f", WeatherCoordinatePrivacy.roundToCoarse(latitude))
        val lon = String.format(Locale.US, "%.2f", WeatherCoordinatePrivacy.roundToCoarse(longitude))
        return "https://api.open-meteo.com/v1/forecast" +
            "?latitude=$lat&longitude=$lon" +
            "&current=temperature_2m,weather_code" +
            "&daily=temperature_2m_max,temperature_2m_min" +
            "&hourly=temperature_2m,weather_code" +
            "&forecast_days=1&timezone=auto"
    }

    /**
     * Pure parser for Open-Meteo forecast JSON. Selects up to 5 hourly slots starting from the
     * current hour (`current.time` or [overrideCurrentHour]). Returns null on malformed payloads.
     *
     * Open-Meteo tahmin JSON'u için saf ayrıştırıcı. Geçerli saatten (`current.time` veya
     * [overrideCurrentHour]) başlayarak en çok 5 saatlik dilim seçer; bozuk JSON'da null döner.
     */
    fun parse(
        json: String,
        fetchedAtEpochMs: Long = 0L,
        cityName: String = "",
        overrideCurrentHour: Int? = null,
    ): WeatherData? {
        if (json.isBlank()) return null
        return try {
            val root = JSONObject(json)
            val current = root.optJSONObject("current") ?: return null
            if (!current.has("temperature_2m") || current.isNull("temperature_2m")) return null
            val tempC = current.getDouble("temperature_2m")
            val weatherCode = current.optInt("weather_code", 0)
            val currentHour = overrideCurrentHour ?: extractHourFromIso(current.optString("time", ""))

            val daily = root.optJSONObject("daily")
            val maxArr = daily?.optJSONArray("temperature_2m_max")
            val minArr = daily?.optJSONArray("temperature_2m_min")
            val highC = if (maxArr != null && maxArr.length() > 0 && !maxArr.isNull(0)) {
                maxArr.getDouble(0)
            } else {
                tempC
            }
            val lowC = if (minArr != null && minArr.length() > 0 && !minArr.isNull(0)) {
                minArr.getDouble(0)
            } else {
                tempC
            }

            val hourlyPoints = parseHourly(root.optJSONObject("hourly"), currentHour)

            WeatherData(
                temperatureC = tempC,
                weatherCode = weatherCode,
                highC = highC,
                lowC = lowC,
                hourly = hourlyPoints,
                cityName = cityName,
                fetchedAtEpochMs = fetchedAtEpochMs,
            )
        } catch (_: JSONException) {
            null
        }
    }

    /** Serializes [WeatherData] for on-device `filesDir` caching. / Cihaz içi önbellek için JSON'a çevirir. */
    fun serializeCache(data: WeatherData): String {
        val obj = JSONObject().apply {
            put("temperatureC", data.temperatureC)
            put("weatherCode", data.weatherCode)
            put("highC", data.highC)
            put("lowC", data.lowC)
            put("cityName", data.cityName)
            put("fetchedAtEpochMs", data.fetchedAtEpochMs)
            val hourlyArr = JSONArray()
            for (h in data.hourly) {
                hourlyArr.put(
                    JSONObject().apply {
                        put("hourLabel", h.hourLabel)
                        put("temperatureC", h.temperatureC)
                        put("weatherCode", h.weatherCode)
                    },
                )
            }
            put("hourly", hourlyArr)
        }
        return obj.toString()
    }

    /** Restores cached [WeatherData] from `filesDir`; returns null if unreadable. / Önbellekten okur. */
    fun deserializeCache(json: String): WeatherData? {
        if (json.isBlank()) return null
        return try {
            val obj = JSONObject(json)
            if (!obj.has("temperatureC")) return null
            val hourlyArr = obj.optJSONArray("hourly")
            val hourly = ArrayList<WeatherHourlyPoint>(hourlyArr?.length() ?: 0)
            if (hourlyArr != null) {
                for (i in 0 until hourlyArr.length()) {
                    val item = hourlyArr.optJSONObject(i) ?: continue
                    val label = item.optString("hourLabel", "")
                    if (label.isNotEmpty()) {
                        hourly += WeatherHourlyPoint(
                            hourLabel = label,
                            temperatureC = item.optDouble("temperatureC", 0.0),
                            weatherCode = item.optInt("weatherCode", 0),
                        )
                    }
                }
            }
            WeatherData(
                temperatureC = obj.getDouble("temperatureC"),
                weatherCode = obj.optInt("weatherCode", 0),
                highC = obj.optDouble("highC", obj.getDouble("temperatureC")),
                lowC = obj.optDouble("lowC", obj.getDouble("temperatureC")),
                hourly = hourly,
                cityName = obj.optString("cityName", ""),
                fetchedAtEpochMs = obj.optLong("fetchedAtEpochMs", 0L),
            )
        } catch (_: JSONException) {
            null
        }
    }

    private fun parseHourly(hourlyObj: JSONObject?, startHour: Int?): List<WeatherHourlyPoint> {
        if (hourlyObj == null) return emptyList()
        val times = hourlyObj.optJSONArray("time") ?: return emptyList()
        val temps = hourlyObj.optJSONArray("temperature_2m") ?: return emptyList()
        val codes = hourlyObj.optJSONArray("weather_code") ?: return emptyList()
        val count = minOf(times.length(), temps.length(), codes.length())
        if (count == 0) return emptyList()

        val all = ArrayList<Pair<Int?, WeatherHourlyPoint>>(count)
        for (i in 0 until count) {
            val iso = times.optString(i, "")
            val hourNum = extractHourFromIso(iso)
            val label = extractHourLabel(iso) ?: continue
            if (temps.isNull(i)) continue
            all += hourNum to WeatherHourlyPoint(
                hourLabel = label,
                temperatureC = temps.getDouble(i),
                weatherCode = codes.optInt(i, 0),
            )
        }
        if (all.isEmpty()) return emptyList()

        val startIndex = if (startHour != null) {
            val idx = all.indexOfFirst { (h, _) -> h != null && h >= startHour }
            if (idx >= 0) idx else (all.size - HOURLY_STRIP_COUNT).coerceAtLeast(0)
        } else {
            0
        }
        // Keep 5 points when available, sliding start backward near midnight so the 4×2 strip stays full.
        // Gece yarısına yakınken bile 4×2 şeridin dolması için mümkünse 5 nokta seç.
        val clampedStart = if (all.size >= HOURLY_STRIP_COUNT) {
            startIndex.coerceAtMost(all.size - HOURLY_STRIP_COUNT)
        } else {
            0
        }
        return all.subList(clampedStart, minOf(clampedStart + HOURLY_STRIP_COUNT, all.size))
            .map { it.second }
    }

    private fun extractHourFromIso(iso: String): Int? {
        val tIndex = iso.indexOf('T')
        if (tIndex < 0 || tIndex + 3 > iso.length) return null
        return iso.substring(tIndex + 1, tIndex + 3).toIntOrNull()
    }

    private fun extractHourLabel(iso: String): String? {
        val tIndex = iso.indexOf('T')
        if (tIndex < 0 || tIndex + 6 > iso.length) return null
        return iso.substring(tIndex + 1, tIndex + 6)
    }
}

/**
 * Network-gated HTTP fetcher for Open-Meteo. Enforces H5 strictly: when [networkEnabled] is false,
 * [httpGet] is never invoked.
 *
 * Open-Meteo için ağ iznine bağlı HTTP indirici. H5 kuralını kesin uygular: [networkEnabled]
 * kapalıyken [httpGet] asla çağrılmaz.
 */
class WeatherFetcher(
    private val httpGet: (String) -> String? = ::defaultHttpGet,
    private val nowMs: () -> Long = System::currentTimeMillis,
) {
    fun fetch(
        networkEnabled: Boolean,
        latitude: Double,
        longitude: Double,
        cityName: String = "",
    ): WeatherData? {
        if (!networkEnabled) return null
        val url = OpenMeteoParser.buildForecastUrl(latitude, longitude)
        val body = httpGet(url) ?: return null
        return OpenMeteoParser.parse(
            json = body,
            fetchedAtEpochMs = nowMs(),
            cityName = cityName,
        )
    }

    companion object {
        private const val TIMEOUT_MS = 8_000
        private const val USER_AGENT = "RUBY-launcher"

        fun defaultHttpGet(urlString: String): String? {
            var connection: HttpURLConnection? = null
            return try {
                val url = URI.create(urlString).toURL()
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", USER_AGENT)
                }
                if (connection.responseCode == HttpURLConnection.HTTP_OK) {
                    connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                } else {
                    null
                }
            } catch (_: IOException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            } finally {
                connection?.disconnect()
            }
        }
    }
}
