/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.voice

/** Turns what the person said into the text that gets searched. */
object VoiceCommand {
    private val leadingPhrases =
        listOf(
            "can you please play",
            "could you please play",
            "can you play",
            "could you play",
            "please play",
            "i want to listen to",
            "i wanna listen to",
            "i want to hear",
            "i wanna hear",
            "let me hear",
            "play the song",
            "play me",
            "put on",
            "search for",
            "look up",
            "paki play",
            "pakiplay",
            "patugtugin",
            "tugtugin",
            "play",
        ).sortedByDescending { it.length }

    private val trailingPhrases =
        listOf("please", "for me", "on wavlin", "on youtube music", "on youtube")
            .sortedByDescending { it.length }

    /**
     * Removes a spoken command such as "play" or "can you play" from the start. Politeness and app names
     * are only removed from the end when a command was spoken, so a song called "Please Please Please"
     * said on its own stays intact. Returns an empty string when nothing is left to search.
     */
    fun toSearchQuery(spoken: String): String {
        var text = spoken.trim().trim('.', '!', '?', ',', ' ')
        val command = leadingPhrases.firstOrNull { text.startsWithWord(it) } ?: return text
        text = text.drop(command.length).trim(',', ' ')
        var trimmed = true
        while (trimmed) {
            val phrase = trailingPhrases.firstOrNull { text.endsWithWord(it) }
            trimmed = phrase != null
            if (phrase != null) text = text.dropLast(phrase.length).trim(',', ' ')
        }
        return text
    }

    private fun String.startsWithWord(phrase: String) =
        startsWith(phrase, ignoreCase = true) && (length == phrase.length || !this[phrase.length].isLetterOrDigit())

    private fun String.endsWithWord(phrase: String) =
        length > phrase.length && endsWith(phrase, ignoreCase = true) && !this[length - phrase.length - 1].isLetterOrDigit()
}
