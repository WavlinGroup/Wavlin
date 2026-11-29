/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.voice

import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceSpeechTest {
    @Test
    fun dropsTrailingBrackets() = assertEquals("Closer", VoiceSpeech.spokenTitle("Closer (feat. Gehlee) [Official Video]"))

    @Test
    fun keepsLeadingBrackets() =
        assertEquals("(Everything I Do) I Do It for You", VoiceSpeech.spokenTitle("(Everything I Do) I Do It for You"))

    @Test
    fun keepsTitleThatIsOnlyBrackets() = assertEquals("(Intro)", VoiceSpeech.spokenTitle("(Intro)"))

    @Test
    fun keepsPlainTitle() = assertEquals("Stay", VoiceSpeech.spokenTitle("Stay"))

    @Test
    fun readsTwoArtists() = assertEquals("A and B", VoiceSpeech.spokenArtists(listOf("A", " B ", "C")))

    @Test
    fun skipsBlankArtists() = assertEquals("A", VoiceSpeech.spokenArtists(listOf("", "A", "  ")))

    @Test
    fun noArtistsIsEmpty() = assertEquals("", VoiceSpeech.spokenArtists(emptyList()))
}
