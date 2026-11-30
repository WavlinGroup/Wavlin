/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.integration.lyrics

import com.wavlin.directlyrics.models.UnisonLyrics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class UnisonLyricsProviderTest {
    private fun unison(lyrics: String, format: String) = UnisonLyrics(
        lyrics = lyrics,
        format = format,
        videoId = null,
        submitterKeyId = null,
        submitterName = null,
    )

    @Test
    fun lrcPassesThroughTrimmed() {
        val body = UnisonLyricsProvider.formatBody(unison("  [00:01.00]hello\n[00:02.00]world  ", "lrc"))
        assertEquals("[00:01.00]hello\n[00:02.00]world", body)
    }

    @Test
    fun ttmlWithoutTimedLinesIsRejected() {
        assertThrows(IllegalStateException::class.java) {
            UnisonLyricsProvider.formatBody(unison("<tt xmlns=\"http://www.w3.org/ns/ttml\"><body></body></tt>", "ttml"))
        }
    }

    @Test
    fun savedOrderGetsNewSourcesAppended() {
        val order = LyricsProviderRegistry.deserializeProviderOrder("LrcLib,KuGou")
        assertEquals(listOf("LrcLib", "KuGou"), order.take(2))
        assertEquals(LyricsProviderRegistry.providerNames.toSet(), order.toSet())
    }

    @Test
    fun savedOrderWithOnlyUnknownNamesFallsBackToDefault() {
        assertEquals(
            LyricsProviderRegistry.getDefaultProviderOrder(),
            LyricsProviderRegistry.deserializeProviderOrder("GoneProvider,Other"),
        )
    }
}
