// Stateless Material 3 Expressive Music widgets: 4×2 full card and 4×1 compact card.
// Uses unified `yuzey2` 94% cards (corner 28), 80 dp cover art, 6 dp rounded progress bar,
// 48 dp `yuzey3` side controls and a spring-morphing play/pause button (96×48 dp, corner 20).
//
// Durumsuz Material 3 Expressive Müzik widget'ları: 4×2 tam kart ve 4×1 küçük kart.
// Ortak `yuzey2` %94 kart (köşe 28), 80 dp kapak, 6 dp yuvarlak ilerleme çubuğu, 48 dp `yuzey3`
// yan düğmeler ve oynat/duraklat arasında yayla biçim değiştiren büyük düğme (96×48 dp, köşe 20).
package com.shurai.ruby.feature.home.widget

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.runtime.getValue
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
 * 4×2 Material 3 Expressive Music widget (344×184 dp): `yuzey2` 94% card, 80 dp cover art
 * (corner 20), 17 sp SemiBold title + 13 sp `yazi2` artist, 6 dp rounded progress bar (`yazi` 15%
 * track, `vurgu` fill), and 5 bottom controls with a spring-morphing Play/Pause button.
 *
 * 4×2 Material 3 Expressive Müzik widget'ı (344×184 dp): `yuzey2` %94 kart, 80 dp kapak (köşe 20),
 * 17 sp SemiBold başlık + 13 sp `yazi2` sanatçı, 6 dp yuvarlak ilerleme çubuğu (iz `yazi` %15,
 * dolgu `vurgu`) ve alt sırada yayla şekil değiştiren büyük Oynat/Duraklat düğmeli 5 denetim.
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
    val motion = RubyTheme.motion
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

    val animatedProgress by animateFloatAsState(
        targetValue = state.progress,
        animationSpec = motion.springSpec(),
        label = "musicProgress",
    )
    // M3 Expressive play/pause morph: 96×48 dp corner 20 while playing, 78×48 dp full pill when paused.
    // M3 Expressive oynat/duraklat dönüşümü: çalarken 96×48 dp köşe 20, duraklatınca 78×48 dp tam hap.
    val playWidth by animateDpAsState(
        targetValue = if (state.isPlaying) 96.dp else 78.dp,
        animationSpec = motion.springSpec(),
        label = "musicPlayWidth",
    )
    val playCorner by animateDpAsState(
        targetValue = if (state.isPlaying) 20.dp else 24.dp,
        animationSpec = motion.springSpec(),
        label = "musicPlayCorner",
    )

    WidgetCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top row: 80 dp cover art (corner 20) + title/artist + 6 dp rounded progress bar.
            // Üst satır: 80 dp kapak (köşe 20) + başlık/sanatçı + 6 dp yuvarlak ilerleme çubuğu.
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AlbumArtBox(
                    artwork = state.artwork,
                    sourceAppIcon = state.sourceAppIcon,
                    size = 80.dp,
                    cornerRadius = 20.dp,
                    placeholderBg = colors.ton,
                    placeholderTint = colors.tonUstu,
                    badgeBorder = colors.yuzey2,
                    onClick = { onAction(MusicAction.OpenSourceApp) },
                )
                Spacer(Modifier.width(14.dp))
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(vertical = 4.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RubyTheme.corners.shape(10.dp))
                            .clickable(role = Role.Button) { onAction(MusicAction.OpenSourceApp) },
                    ) {
                        Text(
                            text = state.title,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.yazi,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val artistLine = state.artist.ifEmpty { state.album }
                        if (artistLine.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = artistLine,
                                fontSize = 13.sp,
                                color = colors.yazi2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // 6 dp rounded progress bar: track `yazi` 15%, fill `vurgu`.
                    // 6 dp yuvarlak ilerleme çubuğu: iz `yazi` %15, dolgu `vurgu`.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RubyTheme.corners.pill)
                            .background(colors.yazi.copy(alpha = 0.15f)),
                    ) {
                        if (animatedProgress > 0.005f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(animatedProgress)
                                    .clip(RubyTheme.corners.pill)
                                    .background(colors.vurgu),
                            )
                        }
                    }
                }
            }

            // Bottom row: shuffle, previous, BIG play/pause (96×48 dp, corner 20, vurgu), next, like.
            // Side buttons are 48 dp tonal `yuzey3` circles.
            // Alt satır: karıştır, önceki, BÜYÜK oynat/duraklat (96×48 dp, köşe 20, vurgu), sonraki, beğen.
            // Yan düğmeler 48 dp `yuzey3` daireler.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (state.canShuffle) {
                    TonalTransportButton(
                        icon = RubyIcons.Shuffle,
                        contentDescription = stringResource(R.string.widget_music_shuffle),
                        containerColor = if (state.isShuffleOn) colors.ton else colors.yuzey3,
                        tint = if (state.isShuffleOn) colors.tonUstu else colors.yazi2,
                        onClick = { onAction(MusicAction.ToggleShuffle) },
                    )
                } else {
                    Spacer(Modifier.size(48.dp))
                }

                TonalTransportButton(
                    icon = RubyIcons.SkipPrevious,
                    contentDescription = stringResource(R.string.widget_music_previous),
                    containerColor = colors.yuzey3,
                    tint = colors.yazi,
                    onClick = { onAction(MusicAction.Previous) },
                )

                Box(
                    modifier = Modifier
                        .size(width = playWidth, height = 48.dp)
                        .clip(RubyTheme.corners.shape(playCorner))
                        .background(colors.vurgu)
                        .clickable(role = Role.Button) { onAction(MusicAction.PlayPause) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) RubyIcons.Pause else RubyIcons.PlayArrow,
                        contentDescription = stringResource(
                            if (state.isPlaying) R.string.widget_music_pause else R.string.widget_music_play,
                        ),
                        tint = colors.vurguUstu,
                        modifier = Modifier.size(24.dp),
                    )
                }

                TonalTransportButton(
                    icon = RubyIcons.SkipNext,
                    contentDescription = stringResource(R.string.widget_music_next),
                    containerColor = colors.yuzey3,
                    tint = colors.yazi,
                    onClick = { onAction(MusicAction.Next) },
                )

                if (state.hasLikeAction) {
                    TonalTransportButton(
                        icon = if (state.isLiked) RubyIcons.Favorite else RubyIcons.FavoriteBorder,
                        contentDescription = stringResource(R.string.widget_music_like),
                        containerColor = if (state.isLiked) colors.ton else colors.yuzey3,
                        tint = if (state.isLiked) colors.vurgu else colors.yazi2,
                        onClick = { onAction(MusicAction.ToggleLike) },
                    )
                } else {
                    Spacer(Modifier.size(48.dp))
                }
            }
        }
    }
}

/**
 * 4×1 compact Material 3 Music widget (344×86 dp): `yuzey2` 94% card, cover art, title/artist,
 * tonal controls with spring-morphing play/pause button, and a rounded bottom progress bar.
 *
 * 4×1 küçük Material 3 Müzik widget'ı (344×86 dp): `yuzey2` %94 kart, kapak, parça/sanatçı,
 * tonlu düğmeler, yayla şekil değiştiren oynat/duraklat düğmesi ve altta yuvarlak ilerleme çubuğu.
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
    val motion = RubyTheme.motion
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

    val animatedProgress by animateFloatAsState(
        targetValue = state.progress,
        animationSpec = motion.springSpec(),
        label = "musicCompactProgress",
    )
    val playWidth by animateDpAsState(
        targetValue = if (state.isPlaying) 54.dp else 44.dp,
        animationSpec = motion.springSpec(),
        label = "musicCompactPlayWidth",
    )
    val playCorner by animateDpAsState(
        targetValue = if (state.isPlaying) 16.dp else 22.dp,
        animationSpec = motion.springSpec(),
        label = "musicCompactPlayCorner",
    )

    WidgetCard(
        modifier = modifier,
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
                    cornerRadius = 14.dp,
                    placeholderBg = colors.ton,
                    placeholderTint = colors.tonUstu,
                    badgeBorder = colors.yuzey2,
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
                        color = colors.yazi,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (state.artist.isNotEmpty()) {
                        Text(
                            text = state.artist,
                            fontSize = 12.sp,
                            color = colors.yazi2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(6.dp))
                TonalTransportButton(
                    icon = RubyIcons.SkipPrevious,
                    contentDescription = stringResource(R.string.widget_music_previous),
                    containerColor = colors.yuzey3,
                    tint = colors.yazi,
                    size = 40.dp,
                    onClick = { onAction(MusicAction.Previous) },
                )
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(width = playWidth, height = 40.dp)
                        .clip(RubyTheme.corners.shape(playCorner))
                        .background(colors.vurgu)
                        .clickable(role = Role.Button) { onAction(MusicAction.PlayPause) },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) RubyIcons.Pause else RubyIcons.PlayArrow,
                        contentDescription = stringResource(
                            if (state.isPlaying) R.string.widget_music_pause else R.string.widget_music_play,
                        ),
                        tint = colors.vurguUstu,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(6.dp))
                TonalTransportButton(
                    icon = RubyIcons.SkipNext,
                    contentDescription = stringResource(R.string.widget_music_next),
                    containerColor = colors.yuzey3,
                    tint = colors.yazi,
                    size = 40.dp,
                    onClick = { onAction(MusicAction.Next) },
                )
            }

            if (state.durationMs > 0L) {
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RubyTheme.corners.pill)
                        .background(colors.yazi.copy(alpha = 0.15f)),
                ) {
                    if (animatedProgress > 0.005f) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedProgress)
                                .clip(RubyTheme.corners.pill)
                                .background(colors.vurgu),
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
    cornerRadius: Dp,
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
                .clip(RubyTheme.corners.shape(cornerRadius))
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
            modifier = Modifier.size(22.dp),
        )
    }
}
