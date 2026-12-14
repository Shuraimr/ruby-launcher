// Unit tests for WMO weather code mapping, temperature unit conversion and coordinate privacy rounding.
// WMO hava kodu eşleme, sıcaklık birimi dönüşümü ve koordinat gizlilik yuvarlaması birim testleri.
package com.shurai.ruby.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherModelsTest {

    @Test
    fun wmoCodesMapToExpectedWeatherKinds() {
        assertEquals(WmoWeatherKind.CLEAR, WmoCodeMapper.map(0))
        assertEquals(WmoWeatherKind.PARTLY_CLOUDY, WmoCodeMapper.map(1))
        assertEquals(WmoWeatherKind.PARTLY_CLOUDY, WmoCodeMapper.map(2))
        assertEquals(WmoWeatherKind.OVERCAST, WmoCodeMapper.map(3))
        assertEquals(WmoWeatherKind.FOG, WmoCodeMapper.map(45))
        assertEquals(WmoWeatherKind.FOG, WmoCodeMapper.map(48))
        for (code in listOf(51, 53, 55, 56, 57)) {
            assertEquals(WmoWeatherKind.DRIZZLE, WmoCodeMapper.map(code))
        }
        for (code in listOf(61, 63, 65, 66, 67)) {
            assertEquals(WmoWeatherKind.RAIN, WmoCodeMapper.map(code))
        }
        for (code in listOf(71, 73, 75, 77, 85, 86)) {
            assertEquals(WmoWeatherKind.SNOW, WmoCodeMapper.map(code))
        }
        for (code in listOf(80, 81, 82)) {
            assertEquals(WmoWeatherKind.SHOWERS, WmoCodeMapper.map(code))
        }
        for (code in listOf(95, 96, 99)) {
            assertEquals(WmoWeatherKind.THUNDERSTORM, WmoCodeMapper.map(code))
        }
        // Unknown code falls back safely without throwing.
        // Bilinmeyen kod hata atmadan güvenli varsayılana düşer.
        assertEquals(WmoWeatherKind.PARTLY_CLOUDY, WmoCodeMapper.map(123))
    }

    @Test
    fun temperatureConverterRoundsCelsiusAndFahrenheit() {
        assertEquals(0, TemperatureConverter.toDisplayInt(0.0, TemperatureUnit.CELSIUS))
        assertEquals(32, TemperatureConverter.toDisplayInt(0.0, TemperatureUnit.FAHRENHEIT))
        assertEquals(14, TemperatureConverter.toDisplayInt(14.2, TemperatureUnit.CELSIUS))
        assertEquals(58, TemperatureConverter.toDisplayInt(14.2, TemperatureUnit.FAHRENHEIT))
        assertEquals(212, TemperatureConverter.toDisplayInt(100.0, TemperatureUnit.FAHRENHEIT))
    }

    @Test
    fun coordinatePrivacyRoundsToTwoDecimalPlaces() {
        assertEquals(41.01, WeatherCoordinatePrivacy.roundToCoarse(41.0082376), 0.00001)
        assertEquals(28.98, WeatherCoordinatePrivacy.roundToCoarse(28.9783589), 0.00001)
        assertEquals(-33.87, WeatherCoordinatePrivacy.roundToCoarse(-33.86882), 0.00001)
    }
}
