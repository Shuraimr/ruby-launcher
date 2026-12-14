// Per-widget customization options and pure spoken-clock formatter (Turkish & English).
// Why in core:model: options travel from Room/Backup (core:data) through HomeUiState into
// widget composables (feature:home), and spoken time rules are pure JVM unit-testable functions.
//
// Widget başına özelleştirme ayarları ve saf sözle saat biçimlendiricisi (Türkçe ve İngilizce).
// Neden core:model'da: ayarlar Room/Yedek (core:data) üzerinden HomeUiState ve widget'lara
// (feature:home) taşınır; sözle saat kuralları saf JVM birim testleriyle doğrulanır.
package com.shurai.ruby.core.model

import java.util.Locale

enum class ClockStyle {
    COOKIE,
    DIGITAL,
    WORD,
}

enum class ClockColorMode {
    ACCENT,
    TEXT,
    WALLPAPER,
}

data class ClockWidgetOptions(
    val style: ClockStyle = ClockStyle.COOKIE,
    val showDate: Boolean = true,
    /** null follows the Android system 24-hour preference. / null iken Android sistem 24 saat ayarını izler. */
    val use24Hour: Boolean? = null,
    val colorMode: ClockColorMode = ClockColorMode.ACCENT,
)

enum class BatteryStyle {
    CARD,
    RING,
}

data class BatteryWidgetOptions(
    val style: BatteryStyle = BatteryStyle.CARD,
    val showPercent: Boolean = true,
)

data class MusicWidgetOptions(
    val useArtBackground: Boolean = false,
)

enum class GlanceDateFormat {
    /** Full weekday and month: "Pazartesi, 14 Aralık" / "Monday, December 14". */
    LONG,
    /** Compact date: "14 Ara Pzt" / "14 Dec Mon". */
    SHORT,
}

data class GlanceWidgetOptions(
    val showAlarm: Boolean = true,
    val showWeather: Boolean = false,
    val dateFormat: GlanceDateFormat = GlanceDateFormat.LONG,
)

enum class TemperatureUnit {
    CELSIUS,
    FAHRENHEIT,
}

data class WeatherWidgetOptions(
    val unit: TemperatureUnit = TemperatureUnit.CELSIUS,
)

data class PhotoWidgetOptions(
    /** When true, the photo fills the card edge-to-edge without an inner frame margin. / Doğruysa fotoğraf kenar boşluksuz doldurur. */
    val borderless: Boolean = true,
)

data class NoteWidgetOptions(
    val text: String = "",
)

data class TimerWidgetOptions(
    val durationMinutes: Int = DEFAULT_MINUTES,
) {
    companion object {
        const val DEFAULT_MINUTES = 25
        val PRESET_MINUTES = listOf(15, 25, 45, 60)
    }
}

object WidgetOptionKeys {
    const val CLOCK_STYLE = "clock_style"
    const val CLOCK_SHOW_DATE = "clock_show_date"
    const val CLOCK_24H = "clock_24h"
    const val CLOCK_COLOR = "clock_color"

    const val BATTERY_STYLE = "battery_style"
    const val BATTERY_SHOW_PERCENT = "battery_show_percent"

    const val MUSIC_ART_BACKGROUND = "music_art_bg"

    const val GLANCE_SHOW_ALARM = "glance_show_alarm"
    const val GLANCE_SHOW_WEATHER = "glance_show_weather"
    const val GLANCE_DATE_FORMAT = "glance_date_format"

    const val WEATHER_UNIT = "weather_unit"

    const val PHOTO_BORDERLESS = "photo_borderless"

    const val NOTE_TEXT = "note_text"

    const val TIMER_DURATION_MINUTES = "timer_duration_min"
}

fun Map<String, String>.toClockWidgetOptions(): ClockWidgetOptions = ClockWidgetOptions(
    style = enumOrDefault(this[WidgetOptionKeys.CLOCK_STYLE], ClockStyle.COOKIE),
    showDate = this[WidgetOptionKeys.CLOCK_SHOW_DATE]?.toBooleanStrictOrNull() ?: true,
    use24Hour = this[WidgetOptionKeys.CLOCK_24H]?.toBooleanStrictOrNull(),
    colorMode = enumOrDefault(this[WidgetOptionKeys.CLOCK_COLOR], ClockColorMode.ACCENT),
)

fun ClockWidgetOptions.toOptionsMap(): Map<String, String> = buildMap {
    if (style != ClockStyle.COOKIE) put(WidgetOptionKeys.CLOCK_STYLE, style.name)
    if (!showDate) put(WidgetOptionKeys.CLOCK_SHOW_DATE, "false")
    if (use24Hour != null) put(WidgetOptionKeys.CLOCK_24H, use24Hour.toString())
    if (colorMode != ClockColorMode.ACCENT) put(WidgetOptionKeys.CLOCK_COLOR, colorMode.name)
}

fun Map<String, String>.toBatteryWidgetOptions(): BatteryWidgetOptions = BatteryWidgetOptions(
    style = enumOrDefault(this[WidgetOptionKeys.BATTERY_STYLE], BatteryStyle.CARD),
    showPercent = this[WidgetOptionKeys.BATTERY_SHOW_PERCENT]?.toBooleanStrictOrNull() ?: true,
)

fun BatteryWidgetOptions.toOptionsMap(): Map<String, String> = buildMap {
    if (style != BatteryStyle.CARD) put(WidgetOptionKeys.BATTERY_STYLE, style.name)
    if (!showPercent) put(WidgetOptionKeys.BATTERY_SHOW_PERCENT, "false")
}

fun Map<String, String>.toMusicWidgetOptions(): MusicWidgetOptions = MusicWidgetOptions(
    useArtBackground = this[WidgetOptionKeys.MUSIC_ART_BACKGROUND]?.toBooleanStrictOrNull() ?: false,
)

fun MusicWidgetOptions.toOptionsMap(): Map<String, String> = buildMap {
    if (useArtBackground) put(WidgetOptionKeys.MUSIC_ART_BACKGROUND, "true")
}

fun Map<String, String>.toGlanceWidgetOptions(): GlanceWidgetOptions = GlanceWidgetOptions(
    showAlarm = this[WidgetOptionKeys.GLANCE_SHOW_ALARM]?.toBooleanStrictOrNull() ?: true,
    showWeather = this[WidgetOptionKeys.GLANCE_SHOW_WEATHER]?.toBooleanStrictOrNull() ?: false,
    dateFormat = enumOrDefault(this[WidgetOptionKeys.GLANCE_DATE_FORMAT], GlanceDateFormat.LONG),
)

fun GlanceWidgetOptions.toOptionsMap(): Map<String, String> = buildMap {
    if (!showAlarm) put(WidgetOptionKeys.GLANCE_SHOW_ALARM, "false")
    if (showWeather) put(WidgetOptionKeys.GLANCE_SHOW_WEATHER, "true")
    if (dateFormat != GlanceDateFormat.LONG) put(WidgetOptionKeys.GLANCE_DATE_FORMAT, dateFormat.name)
}

fun Map<String, String>.toWeatherWidgetOptions(): WeatherWidgetOptions = WeatherWidgetOptions(
    unit = enumOrDefault(this[WidgetOptionKeys.WEATHER_UNIT], TemperatureUnit.CELSIUS),
)

fun WeatherWidgetOptions.toOptionsMap(): Map<String, String> = buildMap {
    if (unit != TemperatureUnit.CELSIUS) put(WidgetOptionKeys.WEATHER_UNIT, unit.name)
}

fun Map<String, String>.toPhotoWidgetOptions(): PhotoWidgetOptions = PhotoWidgetOptions(
    borderless = this[WidgetOptionKeys.PHOTO_BORDERLESS]?.toBooleanStrictOrNull() ?: true,
)

fun PhotoWidgetOptions.toOptionsMap(): Map<String, String> = buildMap {
    if (!borderless) put(WidgetOptionKeys.PHOTO_BORDERLESS, "false")
}

fun Map<String, String>.toNoteWidgetOptions(): NoteWidgetOptions = NoteWidgetOptions(
    text = this[WidgetOptionKeys.NOTE_TEXT].orEmpty(),
)

fun NoteWidgetOptions.toOptionsMap(): Map<String, String> = buildMap {
    if (text.isNotEmpty()) put(WidgetOptionKeys.NOTE_TEXT, text)
}

fun Map<String, String>.toTimerWidgetOptions(): TimerWidgetOptions {
    val raw = this[WidgetOptionKeys.TIMER_DURATION_MINUTES]?.toIntOrNull()
    val valid = if (raw != null && raw in TimerWidgetOptions.PRESET_MINUTES) {
        raw
    } else {
        TimerWidgetOptions.DEFAULT_MINUTES
    }
    return TimerWidgetOptions(durationMinutes = valid)
}

fun TimerWidgetOptions.toOptionsMap(): Map<String, String> = buildMap {
    if (durationMinutes != TimerWidgetOptions.DEFAULT_MINUTES) {
        put(WidgetOptionKeys.TIMER_DURATION_MINUTES, durationMinutes.toString())
    }
}

private inline fun <reified E : Enum<E>> enumOrDefault(raw: String?, default: E): E =
    raw?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default

/**
 * Formats a clock time in natural spoken words at 5-minute steps (Turkish & English).
 * Turkish follows vowel harmony and consonant mutation (`dört → dördü / dörde`) for every hour.
 *
 * Saati 5 dakikalık adımlarla doğal sözlü ifadeye çevirir (Türkçe ve İngilizce).
 * Türkçede tüm saatler için ünlü uyumu ve ünsüz yumuşaması (`dört → dördü / dörde`) uygulanır.
 */
object WordClockFormatter {
    private val TR_LOCALE: Locale = Locale.forLanguageTag("tr")

    private val TR_BASE = arrayOf(
        "on iki", "bir", "iki", "üç", "dört", "beş",
        "altı", "yedi", "sekiz", "dokuz", "on", "on bir",
    )

    // Accusative case (-i/-ı/-u/-ü) used with "geçiyor" (past).
    // "geçiyor" ile kullanılan belirtme durumu (-i/-ı/-u/-ü).
    private val TR_ACCUSATIVE = arrayOf(
        "on ikiyi", "biri", "ikiyi", "üçü", "dördü", "beşi",
        "altıyı", "yediyi", "sekizi", "dokuzu", "onu", "on biri",
    )

    // Dative case (-e/-a) used with "var" (to).
    // "var" ile kullanılan yönelme durumu (-e/-a).
    private val TR_DATIVE = arrayOf(
        "on ikiye", "bire", "ikiye", "üçe", "dörde", "beşe",
        "altıya", "yediye", "sekize", "dokuza", "ona", "on bire",
    )

    private val EN_HOURS = arrayOf(
        "twelve", "one", "two", "three", "four", "five",
        "six", "seven", "eight", "nine", "ten", "eleven",
    )

    /** Formats [hour]:[minute] using [locale] (Turkish for `tr`, English otherwise). / [locale]'e göre sözle saat döner. */
    fun format(hour: Int, minute: Int, locale: Locale = Locale.getDefault()): String =
        if (locale.language.equals("tr", ignoreCase = true)) {
            formatTurkish(hour, minute)
        } else {
            formatEnglish(hour, minute)
        }

    /**
     * Turkish 5-minute spoken clock:
     * - 07:00 → "Saat yedi"
     * - 07:10 → "Yediyi on geçiyor"
     * - 07:30 → "Yedi buçuk"
     * - 07:45 → "Sekize çeyrek var"
     */
    fun formatTurkish(hour: Int, minute: Int): String {
        val safeMin = minute.coerceIn(0, 59)
        val rounded = ((safeMin + 2) / 5) * 5
        val effectiveHour = if (rounded == 60) hour + 1 else hour
        val step = if (rounded == 60) 0 else rounded
        val h12 = ((effectiveHour % 12) + 12) % 12
        val nextH12 = (h12 + 1) % 12

        val phrase = when (step) {
            0 -> "Saat ${TR_BASE[h12]}"
            5 -> "${TR_ACCUSATIVE[h12]} beş geçiyor"
            10 -> "${TR_ACCUSATIVE[h12]} on geçiyor"
            15 -> "${TR_ACCUSATIVE[h12]} çeyrek geçiyor"
            20 -> "${TR_ACCUSATIVE[h12]} yirmi geçiyor"
            25 -> "${TR_ACCUSATIVE[h12]} yirmi beş geçiyor"
            30 -> "${TR_BASE[h12]} buçuk"
            35 -> "${TR_DATIVE[nextH12]} yirmi beş var"
            40 -> "${TR_DATIVE[nextH12]} yirmi var"
            45 -> "${TR_DATIVE[nextH12]} çeyrek var"
            50 -> "${TR_DATIVE[nextH12]} on var"
            55 -> "${TR_DATIVE[nextH12]} beş var"
            else -> "Saat ${TR_BASE[h12]}"
        }
        return phrase.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(TR_LOCALE) else ch.toString()
        }
    }

    /** English 5-minute spoken clock (e.g. "Seven o'clock", "Ten past seven", "Quarter to eight"). */
    fun formatEnglish(hour: Int, minute: Int): String {
        val safeMin = minute.coerceIn(0, 59)
        val rounded = ((safeMin + 2) / 5) * 5
        val effectiveHour = if (rounded == 60) hour + 1 else hour
        val step = if (rounded == 60) 0 else rounded
        val h12 = ((effectiveHour % 12) + 12) % 12
        val nextH12 = (h12 + 1) % 12

        val phrase = when (step) {
            0 -> "${EN_HOURS[h12]} o\u2019clock"
            5 -> "Five past ${EN_HOURS[h12]}"
            10 -> "Ten past ${EN_HOURS[h12]}"
            15 -> "Quarter past ${EN_HOURS[h12]}"
            20 -> "Twenty past ${EN_HOURS[h12]}"
            25 -> "Twenty-five past ${EN_HOURS[h12]}"
            30 -> "Half past ${EN_HOURS[h12]}"
            35 -> "Twenty-five to ${EN_HOURS[nextH12]}"
            40 -> "Twenty to ${EN_HOURS[nextH12]}"
            45 -> "Quarter to ${EN_HOURS[nextH12]}"
            50 -> "Ten to ${EN_HOURS[nextH12]}"
            55 -> "Five to ${EN_HOURS[nextH12]}"
            else -> "${EN_HOURS[h12]} o\u2019clock"
        }
        return phrase.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString()
        }
    }
}
