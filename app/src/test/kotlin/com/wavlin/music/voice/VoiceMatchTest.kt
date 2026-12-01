/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.voice

import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceMatchTest {
    private val summerboy = VoiceCandidate("Summerboy", listOf("Lady Gaga"))
    private val judas = VoiceCandidate("Judas", listOf("Lady Gaga"))

    @Test
    fun picksTheSpokenTitleOverTheFirstHit() = assertEquals(1, VoiceMatch.bestIndex("judas by lady gaga", listOf(summerboy, judas)))

    @Test
    fun worksWithoutByWord() = assertEquals(1, VoiceMatch.bestIndex("judas lady gaga", listOf(summerboy, judas)))

    @Test
    fun noHitWithTheTitleGivesMinusOne() = assertEquals(-1, VoiceMatch.bestIndex("judas by lady gaga", listOf(summerboy)))

    @Test
    fun spokenArtistBreaksATie() {
        val other = VoiceCandidate("Stay", listOf("Rihanna"))
        val cueshe = VoiceCandidate("Stay", listOf("Cueshé"))
        assertEquals(1, VoiceMatch.bestIndex("Stay by Cueshe", listOf(other, cueshe)))
    }

    @Test
    fun equalScoresKeepSearchOrder() {
        val first = VoiceCandidate("Closer", listOf("A"))
        val second = VoiceCandidate("Closer", listOf("B"))
        assertEquals(0, VoiceMatch.bestIndex("closer", listOf(first, second)))
    }

    @Test
    fun emptyQueryGivesMinusOne() = assertEquals(-1, VoiceMatch.bestIndex("", listOf(judas)))

    @Test
    fun plainQueryDropsBy() = assertEquals("judas lady gaga", VoiceMatch.plainQuery("judas by lady gaga"))

    @Test
    fun plainQueryKeepsTitleOnly() = assertEquals("Closer", VoiceMatch.plainQuery("Closer"))
}
