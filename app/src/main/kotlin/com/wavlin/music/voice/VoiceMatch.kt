/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.voice

import java.text.Normalizer

/** A search hit reduced to the two things that can be compared with what the person said. */
data class VoiceCandidate(
    val title: String,
    val artists: List<String>,
)

/**
 * Picks the hit that best fits a spoken request such as "judas by lady gaga". Search order alone is not
 * trusted, because a search for an artist can put another song of theirs first.
 */
object VoiceMatch {
    private val marks = Regex("""\p{M}+""")
    private val separators = Regex("""[^\p{L}\p{N}]+""")
    private val byWord = Regex("""\s+by\s+""", RegexOption.IGNORE_CASE)
    private val fillerWords = setOf("the", "a", "an", "of", "by", "feat", "ft", "featuring")

    /** What a spoken query asks for: a title, and an artist when the person said "title by artist". */
    data class Request(
        val title: String,
        val artist: String,
    )

    fun parse(query: String): Request {
        val parts = byWord.split(query.trim(), limit = 2)
        return if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
            Request(parts[0], parts[1])
        } else {
            Request(query.trim(), "")
        }
    }

    /** The same request as plain words, for a second search when "by" confuses the first one. */
    fun plainQuery(query: String): String {
        val request = parse(query)
        return if (request.artist.isEmpty()) request.title else "${request.title} ${request.artist}"
    }

    /**
     * Index of the best hit, or -1 when no hit has the spoken title in it. Ties keep the earlier hit, so
     * when scores are equal the search order still decides.
     */
    fun bestIndex(
        query: String,
        candidates: List<VoiceCandidate>,
    ): Int {
        val request = parse(query)
        val wantedTitle = words(request.title)
        if (wantedTitle.isEmpty()) return -1
        val wantedArtist = words(request.artist)
        var best = -1
        var bestScore = 0.0
        candidates.forEachIndexed { index, candidate ->
            val score = score(wantedTitle, wantedArtist, request.artist.isEmpty(), candidate)
            if (score > bestScore) {
                best = index
                bestScore = score
            }
        }
        return best
    }

    private fun score(
        wantedTitle: List<String>,
        wantedArtist: List<String>,
        noArtistSpoken: Boolean,
        candidate: VoiceCandidate,
    ): Double {
        val titleWords = words(candidate.title).toSet()
        val artistWords = candidate.artists.flatMap { words(it) }.toSet()
        // Without "by", the artist may be in the spoken words too ("judas lady gaga"), so look in both.
        val haystack = if (noArtistSpoken) titleWords + artistWords else titleWords
        val titleHit = wantedTitle.count { it in haystack }.toDouble() / wantedTitle.size
        // A title that is only partly said is no match: "judas" must not pick "summerboy".
        if (titleHit < MIN_TITLE_COVERAGE) return 0.0
        if (wantedTitle.none { it in titleWords }) return 0.0
        val extraTitleWords = (titleWords.size - wantedTitle.size).coerceAtLeast(0) * EXTRA_WORD_PENALTY
        val artistHit =
            if (wantedArtist.isEmpty()) {
                0.0
            } else {
                wantedArtist.count { it in artistWords }.toDouble() / wantedArtist.size
            }
        return titleHit * TITLE_WEIGHT + artistHit * ARTIST_WEIGHT - extraTitleWords
    }

    private fun words(text: String): List<String> =
        Normalizer
            .normalize(text.lowercase(), Normalizer.Form.NFD)
            .replace(marks, "")
            .split(separators)
            .filter { it.isNotEmpty() && it !in fillerWords }

    private const val MIN_TITLE_COVERAGE = 0.99
    private const val TITLE_WEIGHT = 10.0
    private const val ARTIST_WEIGHT = 6.0
    private const val EXTRA_WORD_PENALTY = 0.2
}
