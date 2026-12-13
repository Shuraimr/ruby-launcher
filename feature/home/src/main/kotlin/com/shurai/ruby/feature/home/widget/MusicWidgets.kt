// Stateless Material 3 Expressive Music widgets: 4×2 full card and 4×1 compact card.
// Supports active playback, persisted recently-played track fallback (G3), optional album-art
// surface tint (G4), and responsive weighted 5-button controls that never clip on 360 dp screens (Bug 2).
//
// Durumsuz Material 3 Expressive Müzik widget'ları: 4×2 tam kart ve 4×1 küçük kart.
// Canlı oynatma, kalıcı son çalınan parça (G3), kapak renginden zemin seçeneği (G4) ve dar
// 360 dp ekranlarda taşmayan ağırlıklı 5 düğmeli kontrol satırını (Hata 2) destekler.
package com.shurai.ruby.feature.home.widget

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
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
import com.shurai.ruby.core.model.MusicWidgetOptions
import com.shurai.ruby.feature.home.R

private data class ResolvedMusicPalette(
    val cardBg: Color,
    val borderColor: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val accentBg: Color,
    val accentFg: Color,
    val sideBtnBg: Color,
    val activeSideBg: Color,
    val activeSideFg: Color,
    val badgeBorder: Color,
)

@Composable
private fun rememberMusicPalette(
    state: MusicWidgetState,
    useArtBackground: Boolean,
): ResolvedMusicPalette {
    val colors = RubyTheme.colors
    val artSurface = state.artSurfaceColor
    if (useArtBackground && artSurface != null) {
        val onSurface = state.artOnSurfaceColor ?: colors.yazi
        val accent = state.artAccentColor ?: colors.vurgu
        val onAccent = state.artOnAccentColor ?: colors.vurguUstu
        return ResolvedMusicPalette(
            cardBg = artSurface.copy(alpha = 0.94f),
            borderColor = onSurface.copy(alpha = 0.14f),
            primaryText = onSurface,
            secondaryText = onSurface.copy(alpha = 0.72f),
            accentBg = accent,
            accentFg = onAccent,
            sideBtnBg = onSurface.copy(alpha = 0.14f),
            activeSideBg = accent.copy(alpha = 0.24f),
            activeSideFg = accent,
            badgeBorder = artSurface,
        )
    }
    return ResolvedMusicPalette(
        cardBg = colors.yuzey2.copy(alpha = 0.94f),
        borderColor = colors.kenarInce,
        primaryText = colors.yazi,
        secondaryText = colors.yazi2,
        accentBg = colors.vurgu,
        accentFg = colors.vurguUstu,
        sideBtnBg = colors.yuzey3,
        activeSideBg = colors.ton,
        activeSideFg = colors.tonUstu,
        badgeBorder = colors.yuzey2,
    )
}

/**
 * 4×2 Material 3 Expressive Music widget (344×184 dp).
 * Shows active playback or persisted recently-played track (G3) with responsive 5-button controls.
 *
 * 4×2 Material 3 Expressive Müzik widget'ı (344×184 dp).
 * Canlı çalan parçayı ya da kalıcı son çalınan parçayı (G3) dar ekrana sığan 5 düğmeyle gösterir.
 */
@Composable
fun MusicWidget(
    state: MusicWidgetState,
    onAction: (MusicAction) -> Unit,
    modifier: Modifier = Modifier,
    options: MusicWidgetOptions = MusicWidgetOptions(),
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
    val motion = RubyTheme.motion
    val showRecent = !state.hasActiveTrack && state.isRecent && state.title.isNotBlank()

    if (!state.hasActiveTrack && !showRecent) {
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
                                .size(52.dp)
                                .clip(RubyTheme.corners.shape(16.dp))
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
                        containerColor = colors.yuzey3,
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

    val palette = rememberMusicPalette(state, options.useArtBackground)
    val isPlaying = state.hasActiveTrack && state.isPlaying
    val animatedProgress by animateFloatAsState(
        targetValue = state.progress,
        animationSpec = motion.springSpec(),
        label = "musicProgress",
    )
    val playCorner by animateDpAsState(
        targetValue = if (isPlaying) 20.dp else 24.dp,
        animationSpec = motion.springSpec(),
        label = "musicPlayCorner",
    )
    val cardTapAction = if (showRecent) MusicAction.PlayPause else MusicAction.OpenSourceApp

    WidgetCard(
        modifier = modifier,
        containerColor = palette.cardBg,
        borderColor = palette.borderColor,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
        onClick = if (showRecent) {
            { onAction(MusicAction.PlayPause) }
        } else {
            null
        },
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top row: 80 dp cover art (75% opacity in recent mode) + title/artist + progress OR recent chip.
            // Üst satır: 80 dp kapak (son çalınanda %75 opaklık) + başlık/sanatçı + ilerleme veya son çalınan etiketi.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AlbumArtBox(
                    artwork = state.artwork,
                    sourceAppIcon = if (showRecent) null else state.sourceAppIcon,
                    size = 80.dp,
                    cornerRadius = 20.dp,
                    placeholderBg = colors.ton,
                    placeholderTint = colors.tonUstu,
                    badgeBorder = palette.badgeBorder,
                    artAlpha = if (showRecent) 0.75f else 1f,
                    onClick = { onAction(cardTapAction) },
                )
                Spacer(Modifier.width(14.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(vertical = 2.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RubyTheme.corners.shape(10.dp))
                            .clickable(role = Role.Button) { onAction(cardTapAction) },
                    ) {
                        Text(
                            text = state.title,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val artistLine = state.artist.ifEmpty { state.album }
                        if (artistLine.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = artistLine,
                                fontSize = 13.sp,
                                color = palette.secondaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    if (showRecent) {
                        RecentTrackChip(
                            sourceAppLabel = state.sourceAppLabel,
                            sourceAppIcon = state.sourceAppIcon,
                            textColor = palette.secondaryText,
                            backgroundColor = palette.primaryText.copy(alpha = 0.10f),
                            dotColor = palette.accentBg,
                        )
                    } else {
                        // 6 dp rounded progress bar: track `yazi` 15%, fill `vurgu`.
                        // 6 dp yuvarlak ilerleme çubuğu: iz `yazi` %15, dolgu `vurgu`.
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RubyTheme.corners.pill)
                                .background(palette.primaryText.copy(alpha = 0.15f)),
                        ) {
                            if (animatedProgress > 0.005f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(animatedProgress)
                                        .clip(RubyTheme.corners.pill)
                                        .background(palette.accentBg),
                                )
                            }
                        }
                    }
                }
            }

            // Bottom row: weighted responsive 5-button row so narrow (360 dp) screens never clip Heart (Bug 2).
            // Alt satır: dar (360 dp) ekranlarda kalp düğmesi asla kesilmesin diye ağırlıklı 5 düğme düzeni (Hata 2).
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val tight = maxWidth < 292.dp
                val medium = maxWidth < 318.dp
                val sideSize = when {
                    tight -> 40.dp
                    medium -> 44.dp
                    else -> 48.dp
                }
                val iconSize = if (tight) 19.dp else 22.dp
                val playHeight = if (tight) 44.dp else 48.dp
                val targetPlayW = when {
                    tight -> if (isPlaying) 72.dp else 64.dp
                    medium -> if (isPlaying) 84.dp else 72.dp
                    else -> if (isPlaying) 96.dp else 78.dp
                }
                val playWidth by animateDpAsState(
                    targetValue = targetPlayW,
                    animationSpec = motion.springSpec(),
                    label = "musicPlayWidth",
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (state.canShuffle && !showRecent) {
                            TonalTransportButton(
                                icon = RubyIcons.Shuffle,
                                contentDescription = stringResource(R.string.widget_music_shuffle),
                                containerColor = if (state.isShuffleOn) palette.activeSideBg else palette.sideBtnBg,
                                tint = if (state.isShuffleOn) palette.activeSideFg else palette.secondaryText,
                                size = sideSize,
                                iconSize = iconSize,
                                onClick = { onAction(MusicAction.ToggleShuffle) },
                            )
                        } else {
                            Spacer(Modifier.size(sideSize))
                        }
                    }

                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        TonalTransportButton(
                            icon = RubyIcons.SkipPrevious,
                            contentDescription = stringResource(R.string.widget_music_previous),
                            containerColor = palette.sideBtnBg,
                            tint = if (showRecent) palette.secondaryText else palette.primaryText,
                            size = sideSize,
                            iconSize = iconSize,
                            onClick = { onAction(if (showRecent) MusicAction.PlayPause else MusicAction.Previous) },
                        )
                    }

                    Box(modifier = Modifier.weight(1.85f), contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(width = playWidth, height = playHeight)
                                .clip(RubyTheme.corners.shape(playCorner))
                                .background(palette.accentBg)
                                .clickable(role = Role.Button) { onAction(MusicAction.PlayPause) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isPlaying) RubyIcons.Pause else RubyIcons.PlayArrow,
                                contentDescription = stringResource(
                                    if (isPlaying) R.string.widget_music_pause else R.string.widget_music_play,
                                ),
                                tint = palette.accentFg,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        TonalTransportButton(
                            icon = RubyIcons.SkipNext,
                            contentDescription = stringResource(R.string.widget_music_next),
                            containerColor = palette.sideBtnBg,
                            tint = if (showRecent) palette.secondaryText else palette.primaryText,
                            size = sideSize,
                            iconSize = iconSize,
                            onClick = { onAction(if (showRecent) MusicAction.PlayPause else MusicAction.Next) },
                        )
                    }

                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        if (state.hasLikeAction && !showRecent) {
                            TonalTransportButton(
                                icon = if (state.isLiked) RubyIcons.Favorite else RubyIcons.FavoriteBorder,
                                contentDescription = stringResource(R.string.widget_music_like),
                                containerColor = if (state.isLiked) palette.activeSideBg else palette.sideBtnBg,
                                tint = if (state.isLiked) palette.accentBg else palette.secondaryText,
                                size = sideSize,
                                iconSize = iconSize,
                                onClick = { onAction(MusicAction.ToggleLike) },
                            )
                        } else {
                            Spacer(Modifier.size(sideSize))
                        }
                    }
                }
            }
        }
    }
}

/**
 * 4×1 compact Material 3 Music widget (344×86 dp), supporting active and recently-played states.
 * 4×1 küçük Material 3 Müzik widget'ı (344×86 dp); canlı ve son çalınan durumlarını destekler.
 */
@Composable
fun MusicCompactWidget(
    state: MusicWidgetState,
    onAction: (MusicAction) -> Unit,
    modifier: Modifier = Modifier,
    options: MusicWidgetOptions = MusicWidgetOptions(),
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
    val motion = RubyTheme.motion
    val showRecent = !state.hasActiveTrack && state.isRecent && state.title.isNotBlank()

    if (!state.hasActiveTrack && !showRecent) {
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

    val palette = rememberMusicPalette(state, options.useArtBackground)
    val isPlaying = state.hasActiveTrack && state.isPlaying
    val animatedProgress by animateFloatAsState(
        targetValue = state.progress,
        animationSpec = motion.springSpec(),
        label = "musicCompactProgress",
    )
    val playWidth by animateDpAsState(
        targetValue = if (isPlaying) 54.dp else 44.dp,
        animationSpec = motion.springSpec(),
        label = "musicCompactPlayWidth",
    )
    val playCorner by animateDpAsState(
        targetValue = if (isPlaying) 16.dp else 22.dp,
        animationSpec = motion.springSpec(),
        label = "musicCompactPlayCorner",
    )
    val cardTapAction = if (showRecent) MusicAction.PlayPause else MusicAction.OpenSourceApp

    WidgetCard(
        modifier = modifier,
        containerColor = palette.cardBg,
        borderColor = palette.borderColor,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        onClick = if (showRecent) {
            { onAction(MusicAction.PlayPause) }
        } else {
            null
        },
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
                    cornerRadius = 14.dp,
                    placeholderBg = colors.ton,
                    placeholderTint = colors.tonUstu,
                    badgeBorder = palette.badgeBorder,
                    artAlpha = if (showRecent) 0.75f else 1f,
                    onClick = { onAction(cardTapAction) },
                )
                Spacer(Modifier.width(10.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RubyTheme.corners.shape(8.dp))
                        .clickable(role = Role.Button) { onAction(cardTapAction) },
                ) {
                    Text(
                        text = state.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = if (showRecent) {
                        if (!state.sourceAppLabel.isNullOrBlank()) {
                            stringResource(R.string.widget_music_recent_label, state.sourceAppLabel)
                        } else {
                            stringResource(R.string.widget_music_recent_unknown)
                        }
                    } else {
                        state.artist
                    }
                    if (subtitle.isNotEmpty()) {
                        Text(
                            text = subtitle,
                            fontSize = 11.sp,
                            color = palette.secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                TonalTransportButton(
                    icon = RubyIcons.SkipPrevious,
                    contentDescription = stringResource(R.string.widget_music_previous),
                    containerColor = palette.sideBtnBg,
                    tint = palette.primaryText,
                    size = 38.dp,
                    iconSize = 20.dp,
                    onClick = { onAction(if (showRecent) MusicAction.PlayPause else MusicAction.Previous) },
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(width = playWidth, height = 38.dp)
                        .clip(RubyTheme.corners.shape(playCorner))
                        .background(palette.accentBg)
                        .clickable(role = Role.Button) { onAction(MusicAction.PlayPause) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isPlaying) RubyIcons.Pause else RubyIcons.PlayArrow,
                        contentDescription = stringResource(
                            if (isPlaying) R.string.widget_music_pause else R.string.widget_music_play,
                        ),
                        tint = palette.accentFg,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(6.dp))
                TonalTransportButton(
                    icon = RubyIcons.SkipNext,
                    contentDescription = stringResource(R.string.widget_music_next),
                    containerColor = palette.sideBtnBg,
                    tint = palette.primaryText,
                    size = 38.dp,
                    iconSize = 20.dp,
                    onClick = { onAction(if (showRecent) MusicAction.PlayPause else MusicAction.Next) },
                )
            }

            if (!showRecent && state.durationMs > 0L) {
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RubyTheme.corners.pill)
                        .background(palette.primaryText.copy(alpha = 0.15f)),
                ) {
                    if (animatedProgress > 0.005f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedProgress)
                                .clip(RubyTheme.corners.pill)
                                .background(palette.accentBg),
                        )
                    }
                }
            }
        }
    }
}

/**
 * "Son çalınan · <app>" pill shown beneath track title/artist when no live media session is active (G3).
 * Etkin medya oturumu yokken başlık/sanatçı altında gösterilen "Son çalınan · <uygulama>" hapı (G3).
 */
@Composable
private fun RecentTrackChip(
    sourceAppLabel: String?,
    sourceAppIcon: ImageBitmap?,
    textColor: Color,
    backgroundColor: Color,
    dotColor: Color,
) {
    val label = if (!sourceAppLabel.isNullOrBlank()) {
        stringResource(R.string.widget_music_recent_label, sourceAppLabel)
    } else {
        stringResource(R.string.widget_music_recent_unknown)
    }
    Row(
        modifier = Modifier
            .clip(RubyTheme.corners.pill)
            .background(backgroundColor)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        if (sourceAppIcon != null) {
            Image(
                bitmap = sourceAppIcon,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
        }
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = textColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun AlbumArtBox(
    artwork: ImageBitmap?,
    sourceAppIcon: ImageBitmap?,
    size: Dp,
    cornerRadius: Dp,
    placeholderBg: Color,
    placeholderTint: Color,
    badgeBorder: Color,
    onClick: () -> Unit,
    artAlpha: Float = 1f,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clickable(role = Role.Button, onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RubyTheme.corners.shape(cornerRadius))
                .background(placeholderBg),
            contentAlignment = Alignment.Center,
        ) {
            if (artwork != null) {
                Image(
                    bitmap = artwork,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(artAlpha),
                )
            } else {
                Icon(
                    imageVector = RubyIcons.MusicNote,
                    contentDescription = null,
                    tint = placeholderTint.copy(alpha = artAlpha),
                    modifier = Modifier.size(28.dp),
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
private fun TonalTransportButton(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    tint: Color,
    onClick: () -> Unit,
    size: Dp = 48.dp,
    iconSize: Dp = 22.dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(containerColor)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(iconSize),
        )
    }
}
