package com.shurai.ruby.core.designsystem.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.shurai.ruby.core.designsystem.theme.RubyTheme
import com.shurai.ruby.core.designsystem.theme.rememberRubyHaptics

// Shared by Settings and the home long-press menu (Figma E06 "Düzeni kilitle"), so it lives in the design system.
// Ayarlar ve ana ekran uzun basma menüsü (Figma E06 "Düzeni kilitle") ortak kullandığı için tasarım sisteminde.

/**
 * RUBY switch: track follows [RubyTheme.corners.pill] (so sharp UI corners work down to 0 px)
 * while the thumb stays a true [CircleShape].
 *
 * RUBY anahtarı: izi [RubyTheme.corners.pill]'i izler (0 px keskin köşeler çalışır),
 * topuzu ise gerçek [CircleShape] daire olarak kalır.
 */
@Composable
fun RubySwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = RubyTheme.colors
    val motion = RubyTheme.motion
    val haptics = rememberRubyHaptics()
    val trackShape = RubyTheme.corners.pill

    val targetTrack = when {
        !enabled && checked -> colors.vurgu.copy(alpha = 0.45f)
        !enabled -> colors.yuzey3.copy(alpha = 0.5f)
        checked -> colors.vurgu
        else -> colors.yuzey3
    }
    val targetBorder = when {
        !enabled && checked -> colors.vurgu.copy(alpha = 0.45f)
        !enabled -> colors.kenar.copy(alpha = 0.5f)
        checked -> colors.vurgu
        else -> colors.kenar
    }
    val targetThumb = when {
        !enabled && checked -> colors.vurguUstu.copy(alpha = 0.85f)
        !enabled -> colors.yazi2.copy(alpha = 0.5f)
        checked -> colors.vurguUstu
        else -> colors.yazi2
    }

    val trackColor by animateColorAsState(targetTrack, motion.tweenSpec(140), label = "switchTrack")
    val borderColor by animateColorAsState(targetBorder, motion.tweenSpec(140), label = "switchBorder")
    val thumbColor by animateColorAsState(targetThumb, motion.tweenSpec(140), label = "switchThumb")
    val thumbSize by animateDpAsState(if (checked) 24.dp else 16.dp, motion.tweenSpec(140), label = "switchThumbSize")
    val thumbOffsetX by animateDpAsState(if (checked) 24.dp else 8.dp, motion.tweenSpec(140), label = "switchThumbX")

    val interactionModifier = if (onCheckedChange != null) {
        Modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = { next ->
                haptics.tick()
                onCheckedChange(next)
            },
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 52.dp, minHeight = 44.dp)
            .then(interactionModifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 52.dp, height = 32.dp)
                .clip(trackShape)
                .background(trackColor)
                .border(BorderStroke(2.dp, borderColor), trackShape),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffsetX)
                    .size(thumbSize)
                    .clip(CircleShape)
                    .background(thumbColor),
            )
        }
    }
}
