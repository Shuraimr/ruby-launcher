// Shared visual primitives for Settings and Wallpaper & style screens (Figma 180:894 & 181:945).
// Ayarlar ve Duvar kâğıdı ve stil ekranları için ortak görsel bileşenler (Figma 180:894 ve 181:945).
package com.shurai.ruby.feature.settings.ui

import com.shurai.ruby.core.designsystem.wallpaper.PhotoWallpaper
import com.shurai.ruby.core.designsystem.wallpaper.RubyWallpaper
import com.shurai.ruby.core.model.WallpaperKind
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.R as DesignR
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.model.ColorSchemeId
import com.shurai.ruby.core.model.SearchProviderIds
import com.shurai.ruby.core.model.ThemeMode
import com.shurai.ruby.core.model.WebSearchEngine
import com.shurai.ruby.core.platform.SystemWallpaperColors
import com.shurai.ruby.feature.settings.R

/** 56 dp top bar with a 48 dp back button and 22 sp SemiBold title. / 48 dp geri düğmeli ve 22 sp SemiBold başlıklı 56 dp üst çubuk. */
@Composable
internal fun SettingsTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RubyTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onBack),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = RubyIcons.ArrowBack,
                contentDescription = stringResource(DesignR.string.back),
                tint = colors.yazi,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = title,
            fontSize = 22.sp,
            fontWeight = FontWeight.SemiBold,
            color = colors.yazi,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 13 sp SemiBold accent section label aligned 16 dp from the left. / Soldan 16 dp içeride 13 sp SemiBold vurgu grup başlığı. */
@Composable
internal fun SettingsGroupTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        color = RubyTheme.colors.vurgu,
        modifier = modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
    )
}

/** 24 dp rounded yuzey2 card for grouped settings rows. / Gruplu ayar satırları için 24 dp köşeli yuzey2 kart. */
@Composable
internal fun SettingsGroupCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(RubyTheme.colors.yuzey2),
        content = content,
    )
}

/** 1 dp thin border divider (kenar at 60% alpha) between rows inside a card. / Kart içindeki satırlar arası 1 dp ince ayırıcı. */
@Composable
internal fun SettingsRowDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier,
        thickness = 1.dp,
        color = RubyTheme.colors.kenar.copy(alpha = 0.6f),
    )
}

/**
 * Standard settings row: 24 dp leading icon column (kept even when icon is null so rows align),
 * 16 dp gap, 16 sp title + 13 sp subtitle, optional trailing slot, >=64 dp min height.
 *
 * Standart ayar satırı: sol 24 dp simge sütunu (simge yoksa da hizalama için korunur),
 * 16 dp boşluk, 16 sp başlık + 13 sp alt satır, isteğe bağlı sağ öğe, en az 64 dp yükseklik.
 */
@Composable
internal fun SettingsRow(
    icon: ImageVector?,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    titleColor: Color = RubyTheme.colors.yazi,
    subtitleColor: Color = RubyTheme.colors.yazi2,
    iconTint: Color = RubyTheme.colors.yazi,
    role: Role = Role.Button,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .then(
                if (onClick != null) Modifier.clickable(role = role, onClick = onClick) else Modifier,
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp),
            )
        } else {
            Spacer(Modifier.size(24.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = subtitleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            trailing()
        }
    }
}

/** M3 Switch styled exclusively with RUBY colour tokens. / Yalnız RUBY renk token'larıyla boyanmış M3 Switch. */
@Composable
internal fun RubySwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = RubyTheme.colors
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        enabled = enabled,
        modifier = modifier,
        colors = SwitchDefaults.colors(
            checkedThumbColor = colors.vurguUstu,
            checkedTrackColor = colors.vurgu,
            checkedBorderColor = colors.vurgu,
            uncheckedThumbColor = colors.yazi2,
            uncheckedTrackColor = colors.yuzey3,
            uncheckedBorderColor = colors.kenar,
            disabledCheckedThumbColor = colors.vurguUstu.copy(alpha = 0.85f),
            disabledCheckedTrackColor = colors.vurgu.copy(alpha = 0.45f),
            disabledCheckedBorderColor = colors.vurgu.copy(alpha = 0.45f),
            disabledUncheckedThumbColor = colors.yazi2.copy(alpha = 0.5f),
            disabledUncheckedTrackColor = colors.yuzey3.copy(alpha = 0.5f),
            disabledUncheckedBorderColor = colors.kenar.copy(alpha = 0.5f),
        ),
    )
}

/**
 * Flat colour blocks previewing the current system wallpaper from WallpaperManager.getWallpaperColors.
 * No storage permission is needed because we only draw the system-reported primary/secondary/tertiary swatches.
 *
 * WallpaperManager.getWallpaperColors'tan gelen renklerle sistem duvar kâğıdını düz bloklar halinde gösterir.
 * Depolama izni gerekmez; yalnızca sistemin bildirdiği birincil/ikincil/üçüncül renkler çizilir.
 */
@Composable
internal fun SystemWallpaperSwatch(
    wallpaperColors: SystemWallpaperColors,
    modifier: Modifier = Modifier,
) {
    val tokens = RubyTheme.colors
    val primary = wallpaperColors.primary?.let(::Color) ?: tokens.ton
    val secondary = wallpaperColors.secondary?.let(::Color) ?: tokens.yuzey3
    val tertiary = wallpaperColors.tertiary?.let(::Color) ?: tokens.yuzey2

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val topH = h * 0.56f
        val bottomH = h - topH
        val splitX = w * 0.55f

        drawRect(color = primary, topLeft = Offset.Zero, size = Size(w, topH))
        drawRect(color = secondary, topLeft = Offset(0f, topH), size = Size(splitX, bottomH))
        drawRect(color = tertiary, topLeft = Offset(splitX, topH), size = Size(w - splitX, bottomH))
    }
}

internal fun themeModeLabelRes(mode: ThemeMode): Int = when (mode) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.DARK -> R.string.settings_theme_dark
    ThemeMode.LIGHT -> R.string.settings_theme_light
}

internal fun colorSchemeLabelRes(scheme: ColorSchemeId): Int = when (scheme) {
    ColorSchemeId.TELA -> R.string.settings_scheme_tela
    ColorSchemeId.YAKUT -> R.string.settings_scheme_yakut
    ColorSchemeId.GECE -> R.string.settings_scheme_gece
    ColorSchemeId.LAVANTA -> R.string.settings_scheme_lavanta
    ColorSchemeId.KEHRIBAR -> R.string.settings_scheme_kehribar
    ColorSchemeId.DINAMIK -> R.string.settings_scheme_dinamik
}

internal fun webSearchEngineLabelRes(engine: WebSearchEngine): Int = when (engine) {
    WebSearchEngine.GOOGLE -> R.string.settings_engine_google
    WebSearchEngine.DUCKDUCKGO -> R.string.settings_engine_duckduckgo
    WebSearchEngine.STARTPAGE -> R.string.settings_engine_startpage
    WebSearchEngine.BING -> R.string.settings_engine_bing
}

internal fun searchProviderLabelRes(providerId: String): Int = when (providerId) {
    SearchProviderIds.APPS -> R.string.settings_search_source_apps
    SearchProviderIds.SHORTCUTS -> R.string.settings_search_source_shortcuts
    SearchProviderIds.CONTACTS -> R.string.settings_search_source_contacts
    SearchProviderIds.SETTINGS -> R.string.settings_search_source_settings
    SearchProviderIds.CALCULATOR -> R.string.settings_search_source_calculator
    SearchProviderIds.WEB -> R.string.settings_search_source_web
    else -> R.string.settings_search_source_apps
}

/**
 * Draws the chosen RUBY wallpaper kind at any size (settings hero, live preview, option tiles).
 * Seçilen RUBY duvar kâğıdı türünü her boyutta çizer (ayar kartı, canlı önizleme, seçenek kutuları).
 */
@Composable
internal fun WallpaperKindPreview(
    kind: WallpaperKind,
    photoVersion: Long,
    systemWallpaperColors: SystemWallpaperColors,
    modifier: Modifier = Modifier,
) {
    when (kind) {
        WallpaperKind.RUBY -> RubyWallpaper(dark = RubyTheme.isDark, modifier = modifier)
        WallpaperKind.SYSTEM -> SystemWallpaperSwatch(wallpaperColors = systemWallpaperColors, modifier = modifier)
        WallpaperKind.PHOTO -> PhotoWallpaper(version = photoVersion, modifier = modifier)
    }
}

