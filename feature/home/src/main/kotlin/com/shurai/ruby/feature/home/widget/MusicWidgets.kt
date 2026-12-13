// Stateless Music widgets: 4×2 full card and 4×1 compact card.
// Why album-art colors only here: brief specifies deriving dark dominant surface + vibrant light accent
// from cover art, falling back to theme ton/vurgu when artwork is absent.
//
// Durumsuz Müzik widget'ları: 4×2 tam kart ve 4×1 küçük kart.
// Neden albüm kapağı renkleri yalnız burada: brif kapaktan koyu baskın zemin + canlı açık vurgu
// çıkarılmasını, kapak yoksa tema ton/vurgu'ya düşülmesini ister.
package com.shurai.ruby.feature.home.widget

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shurai.ruby.core.designsystem.icon.RubyIcons
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.feature.home.R

/**
 * 4×2 Music widget (344×184 dp): artwork, track/artist, output chip, 1-sec stepped progress bar,
 * and transport controls (shuffle, prev, play/pause, next, like).
 *
 * 4×2 Müzik widget'ı (344×184 dp): kapak, parça/sanatçı, çıkış aygıtı, saniyede bir ilerleyen çubuk
 * ve oynatma denetimleri (karıştır, önceki, oynat/duraklat, sonraki, beğen).
 */
@Composable
fun MusicWidget(
    state: MusicWidgetState,
    onAction: (MusicAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!state.hasPermission) {
        WidgetPermissionCard(
            icon = RubyIcons.MusicNote,
            title = stringResource(R.string.widget_music_permission_title),
            description = stringResource(R.string.widget_music_permission_body),
            onAllow = { onAction(MusicAction.RequestPermission) },
            modifier = modifier,
        )
        return
    }

    val colors = RubyTheme.colors
    if (!state.hasActiveTrack) {
        WidgetCard(
            modifier = modifier,
            onClick = if (state.sourceAppLabel != null) {
                { onAction(MusicAction.OpenSourceApp) }
            } else {
                null
            },
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RubyTheme.corners.shape(14.dp))
                                .background(colors.ton),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = RubyIcons.MusicNote,
                                contentDescription = null,
                                tint = colors.tonUstu,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.widget_music_nothing_playing),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.yazi,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            state.sourceAppLabel?.let { appName ->
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = appName,
                                    fontSize = 12.sp,
                                    color = colors.yazi2,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    OutputChip(
                        deviceName = state.outputDeviceName ?: stringResource(R.string.widget_music_output_speaker),
                        isExternal = state.isExternalOutput,
                        containerColor = colors.yuzey2,
                        contentColor = colors.yazi2,
                        onClick = { onAction(MusicAction.OpenOutputSwitcher) },
                    )
                }

                if (state.sourceAppLabel != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        Box(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 44.dp)
                                .clip(RubyTheme.corners.pill)
                                .background(colors.ton)
                                .clickable(role = Role.Button) { onAction(MusicAction.OpenSourceApp) }
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.widget_music_open_app, state.sourceAppLabel),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.tonUstu,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
        return
    }

    val surfaceColor = state.artSurfaceColor ?: colors.ton
    val accentColor = state.artAccentColor ?: colors.vurgu
    val onSurface = state.artOnSurfaceColor ?: colors.tonUstu
    val onSurfaceMuted = onSurface.copy(alpha = 0.72f)
    val onAccent = state.artOnAccentColor ?: colors.vurguUstu
    val borderColor = onSurface.copy(alpha = 0.14f)

    WidgetCard(
        modifier = modifier,
        containerColor = surfaceColor,
        borderColor = borderColor,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top row: cover art, track metadata and output switcher pill.
            // Üst satır: kapak görseli, parça bilgisi ve çıkış değiştirme hapı.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AlbumArtBox(
                    artwork = state.artwork,
                    sourceAppIcon = state.sourceAppIcon,
                    size = 56.dp,
                    placeholderBg = onSurface.copy(alpha = 0.12f),
                    placeholderTint = onSurface,
                    badgeBorder = surfaceColor,
                    onClick = { onAction(MusicAction.OpenSourceApp) },
                )
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RubyTheme.corners.shape(10.dp))
                        .clickable(role = Role.Button) { onAction(MusicAction.OpenSourceApp) }
                        .padding(vertical = 2.dp),
                ) {
                    Text(
                        text = state.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = buildSubtitle(state.artist, state.album)
                    if (subtitle.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            fontSize = 12.sp,
                            color = onSurfaceMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                OutputChip(
                    deviceName = state.outputDeviceName ?: stringResource(R.string.widget_music_output_speaker),
                    isExternal = state.isExternalOutput,
                    containerColor = onSurface.copy(alpha = 0.12f),
                    contentColor = onSurface,
                    onClick = { onAction(MusicAction.OpenOutputSwitcher) },
                )
            }

            // Middle: discrete progress bar (no smooth idle animation) + timestamps.
            // Orta: adım adım ilerleme çubuğu (boşta sürekli animasyon yok) + süreler.
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .clip(RubyTheme.corners.pill)
                        .background(onSurface.copy(alpha = 0.18f)),
                ) {
                    if (state.progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(state.progress)
                                .clip(RubyTheme.corners.pill)
                                .background(accentColor),
                        )
                    }
                }
                if (state.durationMs > 0L) {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = formatDuration(state.positionMs),
                            fontSize = 10.sp,
                            color = onSurfaceMuted,
                            maxLines = 1,
                        )
                        Text(
                            text = formatDuration(state.durationMs),
                            fontSize = 10.sp,
                            color = onSurfaceMuted,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Bottom row: transport controls, every touch target ≥ 44 dp.
            // Alt satır: oynatma denetimleri, her dokunma hedefi ≥ 44 dp.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (state.canShuffle) {
                    TransportIconButton(
                        icon = RubyIcons.Shuffle,
                        contentDescription = stringResource(R.string.widget_music_shuffle),
                        tint = if (state.isShuffleOn) accentColor else onSurfaceMuted,
                        onClick = { onAction(MusicAction.ToggleShuffle) },
                    )
                } else {
                    Spacer(Modifier.size(44.dp))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TransportIconButton(
                        icon = RubyIcons.SkipPrevious,
                        contentDescription = stringResource(R.string.widget_music_previous),
                        tint = onSurface,
                        onClick = { onAction(MusicAction.Previous) },
                    )
                    Box(
                        modifier = Modifier
                            .size(width = 56.dp, height = 44.dp)
                            .clip(RubyTheme.corners.shape(22.dp))
                            .background(accentColor)
                            .clickable(role = Role.Button) { onAction(MusicAction.PlayPause) },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (state.isPlaying) RubyIcons.Pause else RubyIcons.PlayArrow,
                            contentDescription = stringResource(
                                if (state.isPlaying) R.string.widget_music_pause else R.string.widget_music_play,
                            ),
                            tint = onAccent,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    TransportIconButton(
                        icon = RubyIcons.SkipNext,
                        contentDescription = stringResource(R.string.widget_music_next),
                        tint = onSurface,
                        onClick = { onAction(MusicAction.Next) },
                    )
                }

                if (state.hasLikeAction) {
                    TransportIconButton(
                        icon = if (state.isLiked) RubyIcons.Favorite else RubyIcons.FavoriteBorder,
                        contentDescription = stringResource(R.string.widget_music_like),
                        tint = if (state.isLiked) accentColor else onSurfaceMuted,
                        onClick = { onAction(MusicAction.ToggleLike) },
                    )
                } else {
                    Spacer(Modifier.size(44.dp))
                }
            }
        }
    }
}

/**
 * 4×1 compact Music widget (344×86 dp): single horizontal row with cover art, title/artist,
 * transport controls and a thin bottom progress bar.
 *
 * 4×1 küçük Müzik widget'ı (344×86 dp): kapak, parça/sanatçı, oynatma düğmeleri ve altta ince
 * ilerleme çizgisiyle tek yatay satır.
 */
@Composable
fun MusicCompactWidget(
    state: MusicWidgetState,
    onAction: (MusicAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!state.hasPermission) {
        WidgetCompactPermissionCard(
            icon = RubyIcons.MusicNote,
            message = stringResource(R.string.widget_music_permission_title),
            onAllow = { onAction(MusicAction.RequestPermission) },
            modifier = modifier,
        )
        return
    }

    val colors = RubyTheme.colors
    if (!state.hasActiveTrack) {
        WidgetCard(
            modifier = modifier,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            onClick = if (state.sourceAppLabel != null) {
                { onAction(MusicAction.OpenSourceApp) }
            } else {
                null
            },
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RubyTheme.corners.shape(14.dp))
                        .background(colors.ton),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = RubyIcons.MusicNote,
                        contentDescription = null,
                        tint = colors.tonUstu,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.widget_music_nothing_playing),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.yazi,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    state.sourceAppLabel?.let { appName ->
                        Text(
                            text = appName,
                            fontSize = 12.sp,
                            color = colors.yazi2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        return
    }

    val surfaceColor = state.artSurfaceColor ?: colors.ton
    val accentColor = state.artAccentColor ?: colors.vurgu
    val onSurface = state.artOnSurfaceColor ?: colors.tonUstu
    val onSurfaceMuted = onSurface.copy(alpha = 0.72f)
    val onAccent = state.artOnAccentColor ?: colors.vurguUstu

    WidgetCard(
        modifier = modifier,
        containerColor = surfaceColor,
        borderColor = onSurface.copy(alpha = 0.14f),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AlbumArtBox(
                    artwork = state.artwork,
                    sourceAppIcon = state.sourceAppIcon,
                    size = 48.dp,
                    placeholderBg = onSurface.copy(alpha = 0.12f),
                    placeholderTint = onSurface,
                    badgeBorder = surfaceColor,
                    onClick = { onAction(MusicAction.OpenSourceApp) },
                )
                Spacer(Modifier.width(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RubyTheme.corners.shape(8.dp))
                        .clickable(role = Role.Button) { onAction(MusicAction.OpenSourceApp) },
                ) {
                    Text(
                        text = state.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (state.artist.isNotEmpty()) {
                        Text(
                            text = state.artist,
                            fontSize = 12.sp,
                            color = onSurfaceMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
                TransportIconButton(
                    icon = RubyIcons.SkipPrevious,
                    contentDescription = stringResource(R.string.widget_music_previous),
                    tint = onSurface,
                    onClick = { onAction(MusicAction.Previous) },
                )
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                        .clickable(role = Role.Button) { onAction(MusicAction.PlayPause) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) RubyIcons.Pause else RubyIcons.PlayArrow,
                        contentDescription = stringResource(
                            if (state.isPlaying) R.string.widget_music_pause else R.string.widget_music_play,
                        ),
                        tint = onAccent,
                        modifier = Modifier.size(22.dp),
                    )
                }
                TransportIconButton(
                    icon = RubyIcons.SkipNext,
                    contentDescription = stringResource(R.string.widget_music_next),
                    tint = onSurface,
                    onClick = { onAction(MusicAction.Next) },
                )
            }

            if (state.durationMs > 0L) {
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .clip(RubyTheme.corners.pill)
                        .background(onSurface.copy(alpha = 0.18f)),
                ) {
                    if (state.progress > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(state.progress)
                                .clip(RubyTheme.corners.pill)
                                .background(accentColor),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlbumArtBox(
    artwork: ImageBitmap?,
    sourceAppIcon: ImageBitmap?,
    size: Dp,
    placeholderBg: Color,
    placeholderTint: Color,
    badgeBorder: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RubyTheme.corners.shape(14.dp))
                .background(placeholderBg),
            contentAlignment = Alignment.Center,
        ) {
            if (artwork != null) {
                Image(
                    bitmap = artwork,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = RubyIcons.MusicNote,
                    contentDescription = null,
                    tint = placeholderTint,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        if (sourceAppIcon != null) {
            Image(
                bitmap = sourceAppIcon,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(18.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, badgeBorder, CircleShape),
            )
        }
    }
}

@Composable
private fun OutputChip(
    deviceName: String,
    isExternal: Boolean,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 108.dp)
                .clip(RubyTheme.corners.pill)
                .background(containerColor)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = if (isExternal) RubyIcons.Headphones else RubyIcons.Speaker,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = deviceName,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TransportIconButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(22.dp),
        )
    }
}

private fun buildSubtitle(artist: String, album: String): String = when {
    artist.isNotEmpty() && album.isNotEmpty() -> "$artist · $album"
    artist.isNotEmpty() -> artist
    else -> album
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1_000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return "%d:%02d".format(minutes, seconds)
}
