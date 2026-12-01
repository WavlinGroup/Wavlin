/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.style

import androidx.compose.ui.graphics.Color
import androidx.core.graphics.ColorUtils
import androidx.palette.graphics.Palette

private const val DarkMinLightness = 0.58f
private const val DarkMaxLightness = 0.78f
private const val LightMinLightness = 0.30f
private const val LightMaxLightness = 0.50f

/** The cover's strongest colour, with its lightness pulled into a range that stays visible on the current surface. */
fun Palette.ringAccent(onDarkSurface: Boolean): Color? {
    val swatch = vibrantSwatch ?: lightVibrantSwatch ?: dominantSwatch ?: mutedSwatch ?: return null
    val hsl = swatch.hsl.copyOf()
    hsl[2] =
        if (onDarkSurface) {
            hsl[2].coerceIn(DarkMinLightness, DarkMaxLightness)
        } else {
            hsl[2].coerceIn(LightMinLightness, LightMaxLightness)
        }
    return Color(ColorUtils.HSLToColor(hsl))
}
