/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.voice

import org.junit.Assert.assertEquals
import org.junit.Test

class VoiceCommandTest {
    @Test
    fun stripsPlay() = assertEquals("Closer by Gehlee", VoiceCommand.toSearchQuery("Play Closer by Gehlee"))

    @Test
    fun stripsPolitePhrases() =
        assertEquals("Stay by Cueshé", VoiceCommand.toSearchQuery("Can you please play Stay by Cueshé?"))

    @Test
    fun stripsTrailingPlease() =
        assertEquals("closer by gehlee", VoiceCommand.toSearchQuery("play closer by gehlee please"))

    @Test
    fun stripsListenPhrase() = assertEquals("Closer", VoiceCommand.toSearchQuery("I want to listen to Closer"))

    @Test
    fun stripsPlayTheSong() = assertEquals("Stay", VoiceCommand.toSearchQuery("Play the song Stay"))

    @Test
    fun keepsPlainSongName() = assertEquals("Stay by Cueshé", VoiceCommand.toSearchQuery("Stay by Cueshé"))

    @Test
    fun keepsTrailingWordsWithoutCommand() =
        assertEquals("Please Please Please", VoiceCommand.toSearchQuery("Please Please Please"))

    @Test
    fun keepsWordsThatOnlyStartLikeACommand() = assertEquals("Playlist ideas", VoiceCommand.toSearchQuery("Playlist ideas"))

    @Test
    fun commandAloneLeavesNothing() = assertEquals("", VoiceCommand.toSearchQuery("play"))
}
