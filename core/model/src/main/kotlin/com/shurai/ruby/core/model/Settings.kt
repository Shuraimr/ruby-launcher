// User settings model (stored in DataStore by core:data).
// Kullanıcı ayarları modeli (core:data DataStore'da saklar).
package com.shurai.ruby.core.model

enum class ThemeMode { SYSTEM, DARK, LIGHT }

/** New colour schemes are added here and in core:designsystem's scheme map. / Yeni renk şemaları buraya ve core:designsystem şema haritasına eklenir. */
enum class ColorSchemeId { TELA }

data class Settings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorScheme: ColorSchemeId = ColorSchemeId.TELA,
    val themedIcons: Boolean = true,
    val rubyWallpaper: Boolean = true,
    val gridColumns: Int = 4,
    /** AppKey.id values. / AppKey.id değerleri. */
    val hiddenApps: Set<String> = emptySet(),
    /** The "make RUBY default" card was closed by the user. / "RUBY'yi varsayılan yap" kartı kullanıcı tarafından kapatıldı. */
    val defaultHomePromptDismissed: Boolean = false,
) {
    companion object {
        val GRID_COLUMN_OPTIONS = listOf(4, 5)
    }
}
