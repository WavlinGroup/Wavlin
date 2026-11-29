/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.voice

/** Turns song details into words that sound natural when read aloud. */
object VoiceSpeech {
    private val trailingBrackets = Regex("""(\s*[(\[][^)\]]*[)\]])+\s*$""")
    private val spaces = Regex("""\s+""")

    /**
     * Drops bracketed tails such as "(feat. X)" or "[Official Video]" that sound odd when spoken.
     * Brackets at the start stay, and the original title is used when nothing else would be left.
     */
    fun spokenTitle(title: String): String {
        val cleaned = title.replace(trailingBrackets, "").replace(spaces, " ").trim()
        return cleaned.ifEmpty { title.trim() }
    }

    /** Reads at most two artists, joined with "and". Blank names are skipped. */
    fun spokenArtists(names: List<String>): String =
        names
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString(" and ")
}
