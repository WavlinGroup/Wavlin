/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.kit

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wavlin.music.R
import com.wavlin.music.core.config.MiniPlayerBackgroundStyle

private const val LyricsPreviewScale = 0.62f

/** A flat card with a small label and a dark well that shows a live miniature of the setting being changed. */
@Composable
fun SettingsPreviewFrame(
    label: String,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = isChromeDark()
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(if (dark) Color(0xFF1A1A1A) else scheme.surfaceContainerHigh)
                .padding(14.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
        )
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Black.copy(alpha = if (dark) 0.45f else 0.06f)),
            content = content,
        )
    }
}

/** Three sample lyric lines drawn with the size, line spacing and alignment currently chosen. */
@Composable
fun LyricsPreviewCard(
    textSize: Float,
    lineSpacing: Float,
    textAlign: TextAlign,
    modifier: Modifier = Modifier,
) {
    val spec = spring<Float>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)
    val size by animateFloatAsState(textSize * LyricsPreviewScale, spec, label = "lyricsPreviewSize")
    val spacing by animateFloatAsState(lineSpacing, spec, label = "lyricsPreviewSpacing")
    val onSurface = MaterialTheme.colorScheme.onSurface
    SettingsPreviewFrame(label = stringResource(R.string.lyrics), modifier = modifier) {
        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            listOf(
                R.string.preview_lyric_before to 0.35f,
                R.string.preview_lyric_now to 1f,
                R.string.preview_lyric_after to 0.35f,
            ).forEach { (line, alpha) ->
                Text(
                    text = stringResource(line),
                    textAlign = textAlign,
                    fontSize = size.sp,
                    lineHeight = (size * spacing).sp,
                    fontWeight = FontWeight.Bold,
                    color = onSurface.copy(alpha = alpha),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** A miniature mini player drawn in the chosen background style, over soft color so the glass reads as glass. */
@Composable
fun MiniPlayerStylePreviewCard(
    style: MiniPlayerBackgroundStyle,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    SettingsPreviewFrame(label = stringResource(R.string.mini_player_background_style), modifier = modifier) {
        Box(modifier = Modifier.fillMaxWidth().height(96.dp)) {
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 28.dp, top = 6.dp)
                    .size(64.dp)
                    .background(scheme.primary.copy(alpha = 0.7f), CircleShape),
            )
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 40.dp, bottom = 4.dp)
                    .size(52.dp)
                    .background(scheme.tertiary.copy(alpha = 0.7f), CircleShape),
            )
            Box(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Crossfade(targetState = style, label = "miniPlayerStylePreview") { shown ->
                    MiniPlayerMock(shown)
                }
            }
        }
    }
}

@Composable
private fun MiniPlayerMock(style: MiniPlayerBackgroundStyle) {
    val scheme = MaterialTheme.colorScheme
    val brush: Brush =
        when (style) {
            MiniPlayerBackgroundStyle.DEFAULT -> SolidColor(Color.White.copy(alpha = 0.14f))
            MiniPlayerBackgroundStyle.BLUR ->
                Brush.horizontalGradient(listOf(scheme.primary.copy(alpha = 0.45f), scheme.tertiary.copy(alpha = 0.45f)))
            MiniPlayerBackgroundStyle.GRADIENT ->
                Brush.horizontalGradient(listOf(scheme.primary.copy(alpha = 0.9f), scheme.tertiary.copy(alpha = 0.9f)))
            MiniPlayerBackgroundStyle.PURE_BLACK -> SolidColor(Color.Black)
        }
    val shape = RoundedCornerShape(24.dp)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(shape)
                .background(brush)
                .border(1.dp, Color.White.copy(alpha = 0.22f), shape)
                .padding(horizontal = 8.dp),
    ) {
        Box(Modifier.size(34.dp).clip(RoundedCornerShape(17.dp)).background(Color.White.copy(alpha = 0.28f)))
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(Modifier.width(84.dp).height(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.85f)))
            Box(Modifier.width(56.dp).height(6.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.4f)))
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(28.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.9f)))
    }
}
