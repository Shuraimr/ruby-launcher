// JSON backup & restore repository using Android's built-in org.json (no extra libraries).
// Exports settings, home items (apps with package/class/cell, folders, widgets) and hidden apps;
// validates schema version on restore and skips uninstalled apps while counting them.
//
// Android'in yerleşik org.json paketini kullanan JSON yedekleme ve geri yükleme deposu (ek kütüphane yok).
// Ayarları, ana ekran öğelerini (paket/sınıf/hücre, klasörler, widget'lar) ve gizli uygulamaları dışa aktarır;
// geri yüklerken sürüm alanını denetler, kurulu olmayan uygulamaları atlar ve sayısını bildirir.
package com.shurai.ruby.core.data

import android.content.Context
import android.net.Uri
import com.shurai.ruby.core.model.AnimationSpeed
import com.shurai.ruby.core.model.AppEntry
import com.shurai.ruby.core.model.AppKey
import com.shurai.ruby.core.model.ButtonColorRole
import com.shurai.ruby.core.model.CatppuccinFlavor
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.core.model.CornerStyle
import com.shurai.ruby.core.model.DoubleTapAction
import com.shurai.ruby.core.model.DrawerSort
import com.shurai.ruby.core.model.FontChoice
import com.shurai.ruby.core.model.HapticsLevel
import com.shurai.ruby.core.model.HomeCell
import com.shurai.ruby.core.model.HomeItem
import com.shurai.ruby.core.model.HomeLayout
import com.shurai.ruby.core.model.IconLabels
import com.shurai.ruby.core.model.IconShape
import com.shurai.ruby.core.model.IconSize
import com.shurai.ruby.core.model.SearchProviderIds
import com.shurai.ruby.core.model.Settings
import com.shurai.ruby.core.model.ShadowDirection
import com.shurai.ruby.core.model.SwipeDownAction
import com.shurai.ruby.core.model.SwipeUpAction
import com.shurai.ruby.core.model.ThemeMode
import com.shurai.ruby.core.model.ThemePalette
import com.shurai.ruby.core.model.UiBorderColor
import com.shurai.ruby.core.model.UiDensity
import com.shurai.ruby.core.model.UiStyle
import com.shurai.ruby.core.model.WallpaperKind
import com.shurai.ruby.core.model.WallpaperScrollMode
import com.shurai.ruby.core.model.WebSearchEngine
import com.shurai.ruby.core.model.WidgetKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class BackupAppRef(
    val packageName: String,
    val className: String,
    val userSerial: Long,
)

data class BackupHomeApp(
    val app: BackupAppRef,
    val cell: HomeCell,
)

data class BackupHomeFolder(
    val name: String,
    val cell: HomeCell,
    val apps: List<BackupAppRef>,
    val spanX: Int = 1,
    val spanY: Int = 1,
)

data class BackupHomeWidget(
    val kind: WidgetKind,
    val cell: HomeCell,
    val spanX: Int = kind.spanX,
    val spanY: Int = kind.spanY,
    val options: Map<String, String> = emptyMap(),
)

data class ParsedBackup(
    val schemaVersion: Int,
    val settings: Settings,
    val apps: List<BackupHomeApp>,
    val folders: List<BackupHomeFolder>,
    val widgets: List<BackupHomeWidget>,
    val hiddenApps: Set<String>,
    val installedMatchCount: Int,
    val skippedAppsCount: Int,
)

sealed interface BackupInspectResult {
    data class Valid(val backup: ParsedBackup) : BackupInspectResult
    data class UnsupportedVersion(val foundVersion: Int) : BackupInspectResult
    data object InvalidFormat : BackupInspectResult
    data object ReadError : BackupInspectResult
}

sealed interface BackupExportResult {
    data object Success : BackupExportResult
    data object WriteError : BackupExportResult
}

sealed interface BackupRestoreResult {
    data class Success(val skippedAppsCount: Int) : BackupRestoreResult
    data object Failed : BackupRestoreResult
}

class BackupRepository(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val homeRepository: HomeRepository,
    private val appsRepository: AppsRepository,
) {
    /** Suggested filename: `ruby-yedek-YYYY-MM-DD.json`. / Önerilen dosya adı: `ruby-yedek-YYYY-MM-DD.json`. */
    fun suggestedFileName(): String {
        val date = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        return "ruby-yedek-$date.json"
    }

    /** Writes the current settings, home layout and hidden apps to a SAF document URI on IO. */
    suspend fun exportToUri(uri: Uri, appVersion: String): BackupExportResult = withContext(Dispatchers.IO) {
        runCatching {
            val settings = settingsRepository.settings.first()
            val layout = homeRepository.currentLayoutSnapshot()
            val json = serialize(settings, layout, appVersion)
            context.contentResolver.openOutputStream(uri)?.use { stream ->
                stream.write(json.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: return@withContext BackupExportResult.WriteError
            BackupExportResult.Success
        }.getOrElse { BackupExportResult.WriteError }
    }

    /** Reads and validates a backup JSON from a SAF document URI on IO before confirming restore. */
    suspend fun inspectFromUri(uri: Uri): BackupInspectResult = withContext(Dispatchers.IO) {
        val raw = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        }.getOrNull() ?: return@withContext BackupInspectResult.ReadError

        parseAndInspect(raw, appsRepository.allApps.value)
    }

    /** Applies a validated backup, skipping uninstalled apps and reporting how many were skipped. */
    suspend fun restore(backup: ParsedBackup): BackupRestoreResult = withContext(Dispatchers.IO) {
        runCatching {
            val installed = appsRepository.allApps.value
            val resolved = resolveAgainstInstalled(backup, installed)

            val installedIds = installed.mapTo(HashSet()) { it.key.id }
            val validHidden = backup.hiddenApps.filterTo(HashSet()) { id ->
                id in installedIds || installed.any { entry ->
                    // Match package/class even if userSerial differs across devices.
                    // Cihazlar arasında userSerial farklı olsa bile paket/sınıf eşleşmesini koru.
                    id.startsWith("${entry.key.packageName}/${entry.key.className}#")
                }
            }.mapTo(HashSet()) { rawId ->
                if (rawId in installedIds) {
                    rawId
                } else {
                    installed.firstOrNull { rawId.startsWith("${it.key.packageName}/${it.key.className}#") }
                        ?.key?.id ?: rawId
                }
            }

            settingsRepository.restoreSettings(backup.settings.copy(hiddenApps = validHidden))
            homeRepository.replaceLayoutFromBackup(
                standaloneApps = resolved.apps,
                widgets = resolved.widgets,
                folders = resolved.folders,
            )
            BackupRestoreResult.Success(skippedAppsCount = resolved.skippedCount)
        }.getOrElse { BackupRestoreResult.Failed }
    }

    internal fun serialize(settings: Settings, layout: HomeLayout, appVersion: String): String =
        serializeBackup(settings, layout, appVersion)

    internal fun parseAndInspect(rawJson: String, installed: List<AppEntry>): BackupInspectResult =
        parseAndInspectBackup(rawJson, installed)

    private data class ResolvedLayout(
        val apps: List<Pair<AppKey, HomeCell>>,
        val widgets: List<DefaultWidgetPlan>,
        val folders: List<DefaultFolderPlan>,
        val skippedCount: Int,
    )

    companion object {
        const val SCHEMA_VERSION = 1
        private const val KEY_VERSION = "version"
        private const val KEY_APP_VERSION = "appVersion"
        private const val KEY_EXPORTED_AT = "exportedAt"
        private const val KEY_SETTINGS = "settings"
        private const val KEY_HOME_ITEMS = "homeItems"
        private const val KEY_HIDDEN_APPS = "hiddenApps"

        internal fun serializeBackup(settings: Settings, layout: HomeLayout, appVersion: String): String {
            val root = JSONObject()
            root.put(KEY_VERSION, SCHEMA_VERSION)
            root.put(KEY_APP_VERSION, appVersion)
            root.put(KEY_EXPORTED_AT, Instant.now().toString())

            val settingsObj = JSONObject().apply {
                put("themeMode", settings.themeMode.name)
                put("colorScheme", settings.colorScheme.name)
                put("themePalette", settings.themePalette.name)
                put("catppuccinFlavor", settings.catppuccinFlavor.name)
                put("autoPaletteFromWallpaper", settings.autoPaletteFromWallpaper)
                put("manualThemePalette", settings.manualThemePalette.name)
                put("manualColorScheme", settings.manualColorScheme.name)
                put("manualCatppuccinFlavor", settings.manualCatppuccinFlavor.name)
                put("iconStyle", settings.iconStyle.name)
                put("iconCornerPercent", settings.iconCornerPercent)
                put("uiStyle", settings.uiStyle.name)
                put("density", settings.density.name)
                put("surfaceOpacity", settings.surfaceOpacity)
                put("foregroundLayersEnabled", settings.foregroundLayersEnabled)
                put("foregroundOpacity", settings.foregroundOpacity)
                put("layerOutline", settings.layerOutline)
                put("borderEnabled", settings.borderEnabled)
                put("borderColor", settings.borderColor.name)
                put("borderWidthDp", settings.borderWidthDp.toDouble())
                put("backgroundBlurEnabled", settings.backgroundBlurEnabled)
                put("backgroundBlur", settings.backgroundBlur)
                put("shadowEnabled", settings.shadowEnabled)
                put("shadowStrength", settings.shadowStrength)
                put("shadowDirection", settings.shadowDirection.name)
                put("cornerStyle", settings.cornerStyle.name)
                put("cornerStrength", settings.cornerStrength)
                put("buttonColor", settings.buttonColor.name)
                put("containerSaturation", settings.containerSaturation)
                put("menuOpacity", settings.menuOpacity)
                put("sheetOpacity", settings.sheetOpacity)
                put("scrimEnabled", settings.scrimEnabled)
                put("scrimAmount", settings.scrimAmount)
                put("font", settings.font.name)
                put("wallpaperKind", settings.wallpaperKind.name)
                put("wallpaperOffsetX", settings.wallpaperOffsetX.toDouble())
                put("wallpaperOffsetY", settings.wallpaperOffsetY.toDouble())
                put("wallpaperZoom", settings.wallpaperZoom.toDouble())
                put("wallpaperBlur", settings.wallpaperBlur)
                put("wallpaperDim", settings.wallpaperDim)
                put("wallpaperSaturation", settings.wallpaperSaturation)
                put("wallpaperScrollMode", settings.wallpaperScrollMode.name)
                put("wallpaperAutoDimDark", settings.wallpaperAutoDimDark)
                put("syncSystemWallpaper", settings.syncSystemWallpaper)
                put("iconShape", settings.iconShape.name)
                put("iconSize", settings.iconSize.name)
                put("labels", settings.labels.name)
                put("gridColumns", settings.gridColumns)
                put("gridRows", settings.gridRows)
                put("glanceEnabled", settings.glanceEnabled)
                put("layoutLocked", settings.layoutLocked)
                put("drawerSort", settings.drawerSort.name)
                put("drawerFrequent", settings.drawerFrequent)
                put("swipeUp", settings.swipeUp.name)
                put("swipeDown", settings.swipeDown.name)
                put("doubleTap", settings.doubleTap.name)
                put("disabledSearchProviders", JSONArray(settings.disabledSearchProviders.sorted()))
                put("searchProviderOrder", JSONArray(settings.searchProviderOrder))
                put("webSearchEngine", settings.webSearchEngine.name)
                put("searchWebSuggestions", settings.searchWebSuggestions)
                put("searchShowRecentFiles", settings.searchShowRecentFiles)
                put("searchAutoKeyboard", settings.searchAutoKeyboard)
                put("searchEnterOpensTop", settings.searchEnterOpensTop)
                put("searchLiveMotion", settings.searchLiveMotion)
                put("searchSaveHistory", settings.searchSaveHistory)
                put("notificationDots", settings.notificationDots)
                put("networkWeatherEnabled", settings.networkWeatherEnabled)
                put("networkWeatherNoticed", settings.networkWeatherNoticed)
                put("networkSearchSuggestionsNoticed", settings.networkSearchSuggestionsNoticed)
                put("networkUpdatesEnabled", settings.networkUpdatesEnabled)
                put("animationSpeed", settings.animationSpeed.name)
                put("haptics", settings.haptics.name)
            }
            root.put(KEY_SETTINGS, settingsObj)

            val homeArray = JSONArray()
            for (placed in layout.items) {
                val cell = placed.cell
                when (val item = placed.item) {
                    is HomeItem.App -> {
                        homeArray.put(
                            JSONObject().apply {
                                put("type", "APP")
                                put("page", cell.page)
                                put("x", cell.x)
                                put("y", cell.y)
                                put("packageName", item.key.packageName)
                                put("className", item.key.className)
                                put("userSerial", item.key.userSerial)
                            },
                        )
                    }

                    is HomeItem.Folder -> {
                        val memberArray = JSONArray()
                        for (appKey in item.apps) {
                            memberArray.put(
                                JSONObject().apply {
                                    put("packageName", appKey.packageName)
                                    put("className", appKey.className)
                                    put("userSerial", appKey.userSerial)
                                },
                            )
                        }
                        homeArray.put(
                            JSONObject().apply {
                                put("type", "FOLDER")
                                put("page", cell.page)
                                put("x", cell.x)
                                put("y", cell.y)
                                put("name", item.name)
                                put("spanX", item.spanX)
                                put("spanY", item.spanY)
                                put("apps", memberArray)
                            },
                        )
                    }

                    is HomeItem.Widget -> {
                        homeArray.put(
                            JSONObject().apply {
                                put("type", "WIDGET")
                                put("page", cell.page)
                                put("x", cell.x)
                                put("y", cell.y)
                                put("widgetKind", item.kind.name)
                                put("spanX", item.spanX)
                                put("spanY", item.spanY)
                                if (item.options.isNotEmpty()) {
                                    val optsObj = JSONObject()
                                    for ((k, v) in item.options) {
                                        optsObj.put(k, v)
                                    }
                                    put("options", optsObj)
                                }
                            },
                        )
                    }
                }
            }
            root.put(KEY_HOME_ITEMS, homeArray)
            root.put(KEY_HIDDEN_APPS, JSONArray(settings.hiddenApps.sorted()))
            return root.toString(2)
        }

        internal fun parseAndInspectBackup(rawJson: String, installed: List<AppEntry>): BackupInspectResult {
            val root = runCatching { JSONObject(rawJson) }.getOrNull()
                ?: return BackupInspectResult.InvalidFormat

            if (!root.has(KEY_VERSION)) return BackupInspectResult.InvalidFormat
            val version = root.optInt(KEY_VERSION, -1)
            if (version <= 0) return BackupInspectResult.InvalidFormat
            if (version > SCHEMA_VERSION) return BackupInspectResult.UnsupportedVersion(version)

            val settingsObj = root.optJSONObject(KEY_SETTINGS) ?: return BackupInspectResult.InvalidFormat
            val defaults = Settings()

            val hiddenSet = HashSet<String>()
            val hiddenArr = root.optJSONArray(KEY_HIDDEN_APPS)
            if (hiddenArr != null) {
                for (i in 0 until hiddenArr.length()) {
                    val id = hiddenArr.optString(i).trim()
                    if (id.isNotEmpty()) hiddenSet += id
                }
            }

            val disabledProviders = HashSet<String>()
            val disabledArr = settingsObj.optJSONArray("disabledSearchProviders")
            if (disabledArr != null) {
                for (i in 0 until disabledArr.length()) {
                    val id = disabledArr.optString(i).trim()
                    if (id.isNotEmpty() && id != SearchProviderIds.APPS) disabledProviders += id
                }
            }

            val rawIconStyle = if (settingsObj.has("iconStyle") && !settingsObj.isNull("iconStyle")) {
                settingsObj.optString("iconStyle").takeIf { it.isNotEmpty() }
            } else {
                null
            }
            val legacyThemedIcons = if (settingsObj.has("themedIcons") && !settingsObj.isNull("themedIcons")) {
                settingsObj.optBoolean("themedIcons")
            } else {
                null
            }
            val rawIconShape = if (settingsObj.has("iconShape") && !settingsObj.isNull("iconShape")) {
                settingsObj.optString("iconShape").takeIf { it.isNotEmpty() }
            } else {
                null
            }
            val rawIconCorner = if (settingsObj.has("iconCornerPercent") && !settingsObj.isNull("iconCornerPercent")) {
                settingsObj.optInt("iconCornerPercent", Settings.DEFAULT_ICON_CORNER_PERCENT)
            } else {
                null
            }
            val rawCornerStrength = if (settingsObj.has("cornerStrength") && !settingsObj.isNull("cornerStrength")) {
                settingsObj.optInt("cornerStrength", Settings.DEFAULT_CORNER_STRENGTH)
            } else {
                null
            }
            val rawLegacyUiCorner = if (settingsObj.has("uiCornerPercent") && !settingsObj.isNull("uiCornerPercent")) {
                settingsObj.optInt("uiCornerPercent", 100)
            } else {
                null
            }

            val iconStyle = SettingsMigration.resolveIconStyle(rawIconStyle, legacyThemedIcons)
            val (iconShape, iconCornerPercent) = SettingsMigration.resolveIconShapeAndCorner(
                rawShape = rawIconShape,
                rawCornerPercent = rawIconCorner,
            )
            val cornerStrength = SettingsMigration.resolveCornerStrength(
                rawCornerStrength = rawCornerStrength,
                legacyUiCornerPercent = rawLegacyUiCorner,
            )

            val rawOrderList = settingsObj.optJSONArray("searchProviderOrder")?.let { arr ->
                List(arr.length()) { idx -> arr.optString(idx) }
            }
            val searchProviderOrder = SettingsMigration.resolveSearchProviderOrder(rawOrderList)

            val parsedScheme = enumOrNull<ColorSchemeId>(settingsObj.optString("colorScheme")) ?: defaults.colorScheme
            val parsedPalette = enumOrNull<ThemePalette>(settingsObj.optString("themePalette")) ?: defaults.themePalette
            val parsedFlavor = enumOrNull<CatppuccinFlavor>(settingsObj.optString("catppuccinFlavor"))
                ?: defaults.catppuccinFlavor

            val parsedSettings = Settings(
                themeMode = enumOrNull<ThemeMode>(settingsObj.optString("themeMode")) ?: defaults.themeMode,
                colorScheme = parsedScheme,
                themePalette = parsedPalette,
                catppuccinFlavor = parsedFlavor,
                autoPaletteFromWallpaper = settingsObj.optBoolean(
                    "autoPaletteFromWallpaper",
                    defaults.autoPaletteFromWallpaper,
                ),
                manualThemePalette = enumOrNull<ThemePalette>(settingsObj.optString("manualThemePalette"))
                    ?: parsedPalette,
                manualColorScheme = enumOrNull<ColorSchemeId>(settingsObj.optString("manualColorScheme"))
                    ?: parsedScheme,
                manualCatppuccinFlavor = enumOrNull<CatppuccinFlavor>(settingsObj.optString("manualCatppuccinFlavor"))
                    ?: parsedFlavor,
                iconStyle = iconStyle,
                iconCornerPercent = iconCornerPercent,
                uiStyle = enumOrNull<UiStyle>(settingsObj.optString("uiStyle")) ?: defaults.uiStyle,
                density = enumOrNull<UiDensity>(settingsObj.optString("density")) ?: defaults.density,
                surfaceOpacity = settingsObj.optInt("surfaceOpacity", defaults.surfaceOpacity)
                    .coerceIn(Settings.MIN_OPACITY, Settings.MAX_OPACITY),
                foregroundLayersEnabled = settingsObj.optBoolean(
                    "foregroundLayersEnabled",
                    defaults.foregroundLayersEnabled,
                ),
                foregroundOpacity = settingsObj.optInt("foregroundOpacity", defaults.foregroundOpacity)
                    .coerceIn(Settings.MIN_OPACITY, Settings.MAX_OPACITY),
                layerOutline = settingsObj.optBoolean("layerOutline", defaults.layerOutline),
                borderEnabled = settingsObj.optBoolean("borderEnabled", defaults.borderEnabled),
                borderColor = enumOrNull<UiBorderColor>(settingsObj.optString("borderColor")) ?: defaults.borderColor,
                borderWidthDp = settingsObj.optDouble("borderWidthDp", defaults.borderWidthDp.toDouble())
                    .toFloat().coerceIn(Settings.MIN_BORDER_WIDTH_DP, Settings.MAX_BORDER_WIDTH_DP),
                backgroundBlurEnabled = settingsObj.optBoolean(
                    "backgroundBlurEnabled",
                    defaults.backgroundBlurEnabled,
                ),
                backgroundBlur = settingsObj.optInt("backgroundBlur", defaults.backgroundBlur)
                    .coerceIn(Settings.MIN_BACKGROUND_BLUR, Settings.MAX_BACKGROUND_BLUR),
                shadowEnabled = settingsObj.optBoolean("shadowEnabled", defaults.shadowEnabled),
                shadowStrength = settingsObj.optInt("shadowStrength", defaults.shadowStrength)
                    .coerceIn(Settings.MIN_SHADOW_STRENGTH, Settings.MAX_SHADOW_STRENGTH),
                shadowDirection = enumOrNull<ShadowDirection>(settingsObj.optString("shadowDirection"))
                    ?: defaults.shadowDirection,
                cornerStyle = enumOrNull<CornerStyle>(settingsObj.optString("cornerStyle")) ?: defaults.cornerStyle,
                cornerStrength = cornerStrength,
                buttonColor = enumOrNull<ButtonColorRole>(settingsObj.optString("buttonColor")) ?: defaults.buttonColor,
                containerSaturation = settingsObj.optInt("containerSaturation", defaults.containerSaturation)
                    .coerceIn(Settings.MIN_CONTAINER_SATURATION, Settings.MAX_CONTAINER_SATURATION),
                menuOpacity = settingsObj.optInt("menuOpacity", defaults.menuOpacity)
                    .coerceIn(Settings.MIN_OPACITY, Settings.MAX_OPACITY),
                sheetOpacity = settingsObj.optInt("sheetOpacity", defaults.sheetOpacity)
                    .coerceIn(Settings.MIN_OPACITY, Settings.MAX_OPACITY),
                scrimEnabled = settingsObj.optBoolean("scrimEnabled", defaults.scrimEnabled),
                scrimAmount = settingsObj.optInt("scrimAmount", defaults.scrimAmount)
                    .coerceIn(Settings.MIN_SCRIM_AMOUNT, Settings.MAX_SCRIM_AMOUNT),
                font = enumOrNull<FontChoice>(settingsObj.optString("font")) ?: defaults.font,
                wallpaperKind = enumOrNull<WallpaperKind>(settingsObj.optString("wallpaperKind")) ?: defaults.wallpaperKind,
                wallpaperOffsetX = settingsObj.optDouble("wallpaperOffsetX", defaults.wallpaperOffsetX.toDouble())
                    .toFloat().coerceIn(Settings.MIN_WALLPAPER_OFFSET, Settings.MAX_WALLPAPER_OFFSET),
                wallpaperOffsetY = settingsObj.optDouble("wallpaperOffsetY", defaults.wallpaperOffsetY.toDouble())
                    .toFloat().coerceIn(Settings.MIN_WALLPAPER_OFFSET, Settings.MAX_WALLPAPER_OFFSET),
                wallpaperZoom = settingsObj.optDouble("wallpaperZoom", defaults.wallpaperZoom.toDouble())
                    .toFloat().coerceIn(Settings.MIN_WALLPAPER_ZOOM, Settings.MAX_WALLPAPER_ZOOM),
                wallpaperBlur = settingsObj.optInt("wallpaperBlur", defaults.wallpaperBlur)
                    .coerceIn(Settings.MIN_WALLPAPER_BLUR, Settings.MAX_WALLPAPER_BLUR),
                wallpaperDim = settingsObj.optInt("wallpaperDim", defaults.wallpaperDim)
                    .coerceIn(Settings.MIN_WALLPAPER_DIM, Settings.MAX_WALLPAPER_DIM),
                wallpaperSaturation = settingsObj.optInt("wallpaperSaturation", defaults.wallpaperSaturation)
                    .coerceIn(Settings.MIN_WALLPAPER_SATURATION, Settings.MAX_WALLPAPER_SATURATION),
                wallpaperScrollMode = enumOrNull<WallpaperScrollMode>(settingsObj.optString("wallpaperScrollMode"))
                    ?: defaults.wallpaperScrollMode,
                wallpaperAutoDimDark = settingsObj.optBoolean("wallpaperAutoDimDark", defaults.wallpaperAutoDimDark),
                syncSystemWallpaper = settingsObj.optBoolean("syncSystemWallpaper", defaults.syncSystemWallpaper),
                iconShape = iconShape,
                iconSize = enumOrNull<IconSize>(settingsObj.optString("iconSize")) ?: defaults.iconSize,
                labels = enumOrNull<IconLabels>(settingsObj.optString("labels")) ?: defaults.labels,
                gridColumns = settingsObj.optInt("gridColumns", defaults.gridColumns)
                    .coerceIn(Settings.GRID_COLUMN_OPTIONS.min(), Settings.GRID_COLUMN_OPTIONS.max()),
                gridRows = settingsObj.optInt("gridRows", defaults.gridRows)
                    .coerceIn(Settings.GRID_ROW_OPTIONS.min(), Settings.GRID_ROW_OPTIONS.max()),
                glanceEnabled = settingsObj.optBoolean("glanceEnabled", defaults.glanceEnabled),
                layoutLocked = settingsObj.optBoolean("layoutLocked", defaults.layoutLocked),
                drawerSort = enumOrNull<DrawerSort>(settingsObj.optString("drawerSort")) ?: defaults.drawerSort,
                drawerFrequent = settingsObj.optBoolean("drawerFrequent", defaults.drawerFrequent),
                hiddenApps = hiddenSet,
                swipeUp = enumOrNull<SwipeUpAction>(settingsObj.optString("swipeUp")) ?: defaults.swipeUp,
                swipeDown = enumOrNull<SwipeDownAction>(settingsObj.optString("swipeDown")) ?: defaults.swipeDown,
                doubleTap = enumOrNull<DoubleTapAction>(settingsObj.optString("doubleTap")) ?: defaults.doubleTap,
                disabledSearchProviders = disabledProviders,
                searchProviderOrder = searchProviderOrder,
                webSearchEngine = enumOrNull<WebSearchEngine>(settingsObj.optString("webSearchEngine")) ?: defaults.webSearchEngine,
                searchWebSuggestions = settingsObj.optBoolean("searchWebSuggestions", defaults.searchWebSuggestions),
                searchShowRecentFiles = settingsObj.optBoolean("searchShowRecentFiles", defaults.searchShowRecentFiles),
                searchAutoKeyboard = settingsObj.optBoolean("searchAutoKeyboard", defaults.searchAutoKeyboard),
                searchEnterOpensTop = settingsObj.optBoolean("searchEnterOpensTop", defaults.searchEnterOpensTop),
                searchLiveMotion = settingsObj.optBoolean("searchLiveMotion", defaults.searchLiveMotion),
                searchSaveHistory = settingsObj.optBoolean("searchSaveHistory", defaults.searchSaveHistory),
                notificationDots = settingsObj.optBoolean("notificationDots", defaults.notificationDots),
                networkWeatherEnabled = settingsObj.optBoolean("networkWeatherEnabled", defaults.networkWeatherEnabled),
                networkWeatherNoticed = settingsObj.optBoolean("networkWeatherNoticed", defaults.networkWeatherNoticed),
                networkSearchSuggestionsNoticed = settingsObj.optBoolean(
                    "networkSearchSuggestionsNoticed",
                    defaults.networkSearchSuggestionsNoticed,
                ),
                networkUpdatesEnabled = settingsObj.optBoolean("networkUpdatesEnabled", defaults.networkUpdatesEnabled),
                animationSpeed = enumOrNull<AnimationSpeed>(settingsObj.optString("animationSpeed")) ?: defaults.animationSpeed,
                haptics = enumOrNull<HapticsLevel>(settingsObj.optString("haptics")) ?: defaults.haptics,
            )

            val apps = ArrayList<BackupHomeApp>()
            val folders = ArrayList<BackupHomeFolder>()
            val widgets = ArrayList<BackupHomeWidget>()

            val homeArray = root.optJSONArray(KEY_HOME_ITEMS) ?: JSONArray()
            for (i in 0 until homeArray.length()) {
                val item = homeArray.optJSONObject(i) ?: continue
                val type = item.optString("type")
                val cell = HomeCell(
                    page = item.optInt("page", 0),
                    x = item.optInt("x", 0),
                    y = item.optInt("y", 0),
                )
                when (type) {
                    "APP" -> {
                        val pkg = item.optString("packageName").trim()
                        val cls = item.optString("className").trim()
                        if (pkg.isEmpty() || cls.isEmpty()) continue
                        val serial = item.optLong("userSerial", 0L)
                        apps += BackupHomeApp(BackupAppRef(pkg, cls, serial), cell)
                    }

                    "FOLDER" -> {
                        val name = item.optString("name").orEmpty()
                        val spanX = item.optInt("spanX", 1).coerceAtLeast(1)
                        val spanY = item.optInt("spanY", 1).coerceAtLeast(1)
                        val memberArr = item.optJSONArray("apps") ?: JSONArray()
                        val members = ArrayList<BackupAppRef>()
                        for (j in 0 until memberArr.length()) {
                            val m = memberArr.optJSONObject(j) ?: continue
                            val pkg = m.optString("packageName").trim()
                            val cls = m.optString("className").trim()
                            if (pkg.isEmpty() || cls.isEmpty()) continue
                            members += BackupAppRef(pkg, cls, m.optLong("userSerial", 0L))
                        }
                        if (members.isNotEmpty()) {
                            folders += BackupHomeFolder(name, cell, members, spanX, spanY)
                        }
                    }

                    "WIDGET" -> {
                        val kind = enumOrNull<WidgetKind>(item.optString("widgetKind")) ?: continue
                        val spanX = item.optInt("spanX", kind.spanX).coerceAtLeast(1)
                        val spanY = item.optInt("spanY", kind.spanY).coerceAtLeast(1)
                        val options = LinkedHashMap<String, String>()
                        val optsObj = item.optJSONObject("options")
                        if (optsObj != null) {
                            val keys = optsObj.keys()
                            while (keys.hasNext()) {
                                val k = keys.next()
                                if (!optsObj.isNull(k)) {
                                    options[k] = optsObj.optString(k)
                                }
                            }
                        }
                        widgets += BackupHomeWidget(kind, cell, spanX, spanY, options)
                    }
                }
            }

            val draft = ParsedBackup(
                schemaVersion = version,
                settings = parsedSettings,
                apps = apps,
                folders = folders,
                widgets = widgets,
                hiddenApps = hiddenSet,
                installedMatchCount = 0,
                skippedAppsCount = 0,
            )
            val preview = resolveAgainstInstalled(draft, installed)
            return BackupInspectResult.Valid(
                draft.copy(
                    installedMatchCount = preview.apps.size + preview.folders.sumOf { it.apps.size },
                    skippedAppsCount = preview.skippedCount,
                ),
            )
        }

        private fun resolveAgainstInstalled(backup: ParsedBackup, installed: List<AppEntry>): ResolvedLayout {
            val exactByKey = installed.associateBy { it.key }
            val byComponent = installed.groupBy { it.key.packageName to it.key.className }

            fun findInstalled(ref: BackupAppRef): AppKey? {
                val exact = AppKey(ref.packageName, ref.className, ref.userSerial)
                if (exact in exactByKey) return exact
                // Fall back to matching package + class in the primary profile if userSerial changed across devices.
                // Başka cihazda userSerial değiştiyse ana profildeki aynı paket + sınıf eşleşmesine düş.
                val candidates = byComponent[ref.packageName to ref.className].orEmpty()
                return (candidates.firstOrNull { !it.isWork } ?: candidates.firstOrNull())?.key
            }

            var skipped = 0
            val resolvedApps = ArrayList<Pair<AppKey, HomeCell>>()
            for (app in backup.apps) {
                val match = findInstalled(app.app)
                if (match != null) {
                    resolvedApps += match to app.cell
                } else {
                    skipped++
                }
            }

            val resolvedFolders = ArrayList<DefaultFolderPlan>()
            for (folder in backup.folders) {
                val members = ArrayList<AppKey>()
                for (ref in folder.apps) {
                    val match = findInstalled(ref)
                    if (match != null) {
                        members += match
                    } else {
                        skipped++
                    }
                }
                if (members.isNotEmpty()) {
                    resolvedFolders += DefaultFolderPlan(
                        name = folder.name,
                        cell = folder.cell,
                        spanX = folder.spanX,
                        spanY = folder.spanY,
                        apps = members,
                    )
                }
            }

            val resolvedWidgets = backup.widgets.map {
                DefaultWidgetPlan(it.kind, it.cell, it.spanX, it.spanY, it.options)
            }
            return ResolvedLayout(resolvedApps, resolvedWidgets, resolvedFolders, skipped)
        }

        private inline fun <reified E : Enum<E>> enumOrNull(name: String?): E? =
            name?.takeIf { it.isNotEmpty() }?.let { v -> enumValues<E>().firstOrNull { it.name == v } }
    }
}
