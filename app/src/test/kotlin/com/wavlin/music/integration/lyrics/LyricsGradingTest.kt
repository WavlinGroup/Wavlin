package com.wavlin.music.integration.lyrics

import com.wavlin.music.integration.lyrics.LyricsGrading.Script
import com.wavlin.music.integration.lyrics.LyricsGrading.SyncKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LyricsGradingTest {
    private fun candidate(
        provider: String,
        order: Int,
        sync: SyncKind,
        script: Script,
        language: String? = null,
    ) = LyricsCandidate(provider, lyrics = "", order = order, sync = sync, script = script, language = language)

    @Test
    fun wordTimedBeatsLineTimedInTheSameLanguage() {
        val best = LyricsGrading.pickBest(
            "Shape of You Ed Sheeran",
            listOf(
                candidate("BetterLyrics", 0, SyncKind.LINE, Script.LATIN, "en"),
                candidate("Paxsenix", 1, SyncKind.WORD, Script.LATIN, "en"),
            ),
            providerCount = 2,
        )
        assertEquals("Paxsenix", best?.providerName)
    }

    @Test
    fun aTranslationLosesToTheLanguageMostSourcesAgreeOn() {
        val best = LyricsGrading.pickBest(
            "Shape of You Ed Sheeran",
            listOf(
                candidate("Paxsenix", 0, SyncKind.WORD, Script.HAN),
                candidate("BetterLyrics", 1, SyncKind.LINE, Script.LATIN, "en"),
                candidate("LrcLib", 2, SyncKind.LINE, Script.LATIN, "en"),
            ),
            providerCount = 3,
        )
        assertEquals("BetterLyrics", best?.providerName)
    }

    @Test
    fun aChineseServiceDoesNotWinForANonChineseSong() {
        val best = LyricsGrading.pickBest(
            "Shape of You Ed Sheeran",
            listOf(
                candidate("Kugou", 0, SyncKind.LINE, Script.HAN),
                candidate("LrcLib", 1, SyncKind.LINE, Script.LATIN, "en"),
            ),
            providerCount = 2,
        )
        assertEquals("LrcLib", best?.providerName)
    }

    @Test
    fun theSongsOwnScriptDecidesBeforeTiming() {
        val best = LyricsGrading.pickBest(
            "夜に駆ける YOASOBI",
            listOf(
                candidate("Paxsenix", 0, SyncKind.WORD, Script.LATIN, "en"),
                candidate("BetterLyrics", 1, SyncKind.LINE, Script.KANA),
            ),
            providerCount = 2,
        )
        assertEquals("BetterLyrics", best?.providerName)
    }

    @Test
    fun nothingIsPickedWhenOnlyAChineseServiceAnsweredWithChineseForANonChineseSong() {
        val best = LyricsGrading.pickBest(
            "Shape of You Ed Sheeran",
            listOf(candidate("Kugou", 0, SyncKind.LINE, Script.HAN)),
            providerCount = 1,
        )
        assertNull(best)
    }

    @Test
    fun dominantScriptCallsAnyKanaJapanese() {
        assertEquals(Script.KANA, LyricsGrading.dominantScript("米津玄師 ありがとう"))
        assertEquals(Script.HAN, LyricsGrading.dominantScript("周杰伦"))
        assertEquals(Script.UNKNOWN, LyricsGrading.dominantScript("123 !!"))
    }
}
