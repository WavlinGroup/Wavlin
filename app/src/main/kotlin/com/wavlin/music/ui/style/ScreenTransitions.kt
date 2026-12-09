/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.style

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.IntOffset

/**
 * Screen changes of the Wavlin design. Tabs move sideways in the direction of the tapped tab. Opening a
 * detail screen brings it in over the current one, which steps back slightly; going back reverses that.
 */
object WavlinTransitions {
    private const val PushedBackScale = 0.96f

    // Album and playlist pages: the page you leave sinks back on a soft spring while the cover page opens over it, and it
    // comes back on a slower ease. The motion follows Mochy Music (GPL-3.0, realidkroo/Mochy-Music).
    private val coverOpen = spring<Float>(dampingRatio = 0.88f, stiffness = 150f, visibilityThreshold = 0.001f)
    private val coverCloseEasing = CubicBezierEasing(0.4f, 0f, 0.1f, 1f)
    private val coverClose = tween<Float>(560, easing = coverCloseEasing)
    private val coverRoutePrefixes = listOf("album/", "online_playlist/", "local_playlist/", "spotify_playlist/")

    fun isCoverRoute(route: String?): Boolean = route != null && coverRoutePrefixes.any { route.startsWith(it) }

    /** The cover page opening over the page it was tapped on. */
    fun coverEnter(): EnterTransition =
        scaleIn(coverOpen, initialScale = 0.9f) + fadeIn(tween(220))

    /** The page a cover page opens from, sinking back while the cover page is open. */
    fun coverSourceExit(): ExitTransition =
        scaleOut(coverOpen, targetScale = 0.92f) + fadeOut(coverOpen, targetAlpha = 0.45f)

    /** Coming back from a cover page: the page below rises again on the slower ease. */
    fun coverReturn(): EnterTransition =
        scaleIn(coverClose, initialScale = 0.92f) + fadeIn(coverClose, initialAlpha = 0.45f)

    /** The cover page closing. */
    fun coverExit(): ExitTransition =
        scaleOut(tween<Float>(420, easing = coverCloseEasing), targetScale = 0.94f) + fadeOut(tween(300))

    // Same stiffness as the tab indicator, so the page and the dock pill move together.
    private val slide = spring(
        dampingRatio = 1f,
        stiffness = Spring.StiffnessMediumLow,
        visibilityThreshold = IntOffset(1, 1),
    )

    /** @param direction 1 when the target tab is right of the current one, -1 when it is left. */
    // The old tab fades out first and the new one fades in right after, so the two pages never show through each other.
    private const val TabFadeOutMs = 90
    private const val TabFadeInMs = 210
    private val tabFadeOut = tween<Float>(TabFadeOutMs, easing = LinearEasing)
    private val tabFadeIn = tween<Float>(TabFadeInMs, delayMillis = TabFadeOutMs, easing = LinearOutSlowInEasing)

    fun tabEnter(direction: Int): EnterTransition =
        slideInHorizontally(slide) { direction * it / 6 } + fadeIn(tabFadeIn)

    fun tabExit(direction: Int): ExitTransition =
        slideOutHorizontally(slide) { -direction * it / 6 } + fadeOut(tabFadeOut)

    fun pushEnter(): EnterTransition =
        slideInHorizontally(slide) { it / 5 } + fadeIn(WavlinMotion.screenEnter())

    fun pushExit(): ExitTransition =
        scaleOut(WavlinMotion.screenExit(), targetScale = PushedBackScale) + fadeOut(WavlinMotion.screenExit())

    fun popEnter(): EnterTransition =
        scaleIn(WavlinMotion.screenEnter(), initialScale = PushedBackScale) + fadeIn(WavlinMotion.screenEnter())

    fun popExit(): ExitTransition =
        slideOutHorizontally(slide) { it / 5 } + fadeOut(WavlinMotion.screenExit())
}
