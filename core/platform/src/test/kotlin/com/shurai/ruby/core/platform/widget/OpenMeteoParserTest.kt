// Unit tests for Open-Meteo JSON parsing, cache round-trip, coarse URL privacy and H5 network gating.
// Open-Meteo JSON ayrıştırma, önbellek gidiş-dönüşü, kaba konum gizliliği ve H5 ağ kapısı birim testleri.
package com.shurai.ruby.core.platform.widget

import com.shurai.ruby.core.model.WmoWeatherKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OpenMeteoParserTest {

    private fun readSampleJson(): String {
        val stream = checkNotNull(javaClass.classLoader?.getResourceAsStream("open_meteo_sample.json")) {
            "Missing test resource open_meteo_sample.json"
        }
        return stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
    }

    @Test
    fun parsesSampleOpenMeteoPayloadWithHourlyStripFromCurrentHour() {
        val sample = readSampleJson()
        val parsed = OpenMeteoParser.parse(
            json = sample,
            fetchedAtEpochMs = 1_765_720_800_000L,
            cityName = "İstanbul",
        )
        assertNotNull(parsed)
        val data = parsed!!
        assertEquals(14.2, data.temperatureC, 0.001)
        assertEquals(2, data.weatherCode)
        assertEquals(WmoWeatherKind.PARTLY_CLOUDY, data.kind)
        assertEquals(17.1, data.highC, 0.001)
        assertEquals(9.4, data.lowC, 0.001)
        assertEquals("İstanbul", data.cityName)
        assertEquals(1_765_720_800_000L, data.fetchedAtEpochMs)

        // current.time is 14:00 -> hourly strip should hold 14:00..18:00 (5 entries).
        // current.time 14:00 olduğundan saatlik şerit 14:00..18:00 (5 öğe) olmalı.
        assertEquals(5, data.hourly.size)
        assertEquals(listOf("14:00", "15:00", "16:00", "17:00", "18:00"), data.hourly.map { it.hourLabel })
        assertEquals(14.2, data.hourly[0].temperatureC, 0.001)
        assertEquals(12.8, data.hourly[4].temperatureC, 0.001)
        assertEquals(WmoWeatherKind.RAIN, data.hourly[4].kind)
    }

    @Test
    fun lateNightHourSlidesWindowBackwardToKeepFiveHourlyPoints() {
        val parsed = OpenMeteoParser.parse(
            json = readSampleJson(),
            overrideCurrentHour = 22,
        )
        assertNotNull(parsed)
        assertEquals(
            listOf("19:00", "20:00", "21:00", "22:00", "23:00"),
            parsed!!.hourly.map { it.hourLabel },
        )
    }

    @Test
    fun malformedOrIncompleteJsonReturnsNull() {
        assertNull(OpenMeteoParser.parse(""))
        assertNull(OpenMeteoParser.parse("not json"))
        assertNull(OpenMeteoParser.parse("{}"))
        assertNull(OpenMeteoParser.parse("""{"current":{"weather_code":1}}"""))
    }

    @Test
    fun cacheSerializationRoundTripsLosslessly() {
        val original = OpenMeteoParser.parse(
            json = readSampleJson(),
            fetchedAtEpochMs = 1_765_720_800_000L,
            cityName = "Kadıköy",
        )!!
        val encoded = OpenMeteoParser.serializeCache(original)
        val restored = OpenMeteoParser.deserializeCache(encoded)
        assertEquals(original, restored)
    }

    @Test
    fun forecastUrlRoundsCoordinatesToTwoDecimalsForPrivacy() {
        val url = OpenMeteoParser.buildForecastUrl(41.0082376, 28.9783589)
        assertTrue(url.contains("latitude=41.01"))
        assertTrue(url.contains("longitude=28.98"))
        assertTrue(url.startsWith("https://api.open-meteo.com/v1/forecast?"))
    }

    @Test
    fun weatherFetcherMakesZeroRequestsWhenNetworkFeatureIsDisabled() {
        var requestCount = 0
        val sample = readSampleJson()
        val fetcher = WeatherFetcher(
            httpGet = {
                requestCount += 1
                sample
            },
            nowMs = { 123_456L },
        )

        // H5 guarantee: when weather network switch is OFF, httpGet is never called.
        // H5 garantisi: hava ağ anahtarı kapalıyken httpGet hiç çağrılmaz.
        val blocked = fetcher.fetch(
            networkEnabled = false,
            latitude = 41.0082,
            longitude = 28.9784,
            cityName = "İstanbul",
        )
        assertNull(blocked)
        assertEquals(0, requestCount)

        // When enabled, exactly one request is made and parsed.
        // Açıkken tam bir istek atılır ve ayrıştırılır.
        val fetched = fetcher.fetch(
            networkEnabled = true,
            latitude = 41.0082,
            longitude = 28.9784,
            cityName = "İstanbul",
        )
        assertNotNull(fetched)
        assertEquals(1, requestCount)
        assertEquals(123_456L, fetched!!.fetchedAtEpochMs)
        assertEquals(14.2, fetched.temperatureC, 0.001)
    }
}
