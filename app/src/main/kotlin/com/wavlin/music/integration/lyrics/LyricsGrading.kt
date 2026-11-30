/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 *
 * Grading and picking of lyrics candidates, adapted from Mochy-Music
 * (github.com/realidkroo/Mochy-Music, GPL-3.0): LyricsHelper.pickBest and the
 * syncKind, script, language and voice helpers in its LyricsUtils.
 */

package com.wavlin.music.integration.lyrics

import java.util.Locale

/** One provider's answer for a song, graded. */
internal data class LyricsCandidate(
    val providerName: String,
    val lyrics: String,
    /** Position in the user's provider order; lower is earlier. */
    val order: Int,
    val sync: LyricsGrading.SyncKind,
    val script: LyricsGrading.Script,
    /** For Latin-script lyrics, the language when it can be told. */
    val language: String? = null,
    val hasDuet: Boolean = false,
    val hasBackground: Boolean = false,
)

internal object LyricsGrading {
    /** How finely a lyrics payload is timed. Ordered worst to best; compared by ordinal. */
    enum class SyncKind { NONE, PLAIN, LINE, WORD }

    enum class Script { LATIN, HAN, KANA, HANGUL, CYRILLIC, ARABIC, DEVANAGARI, THAI, GREEK, HEBREW, UNKNOWN }

    fun grade(providerName: String, lyrics: String, order: Int): LyricsCandidate? {
        val sync = syncKind(lyrics)
        if (sync == SyncKind.NONE) return null
        return LyricsCandidate(
            providerName = providerName,
            lyrics = lyrics,
            order = order,
            sync = sync,
            script = lyricsScript(lyrics),
            language = latinLanguage(lyrics),
            hasDuet = hasDistinctVoices(lyrics),
            hasBackground = hasBackgroundVocals(lyrics),
        )
    }

    fun syncKind(rawLyrics: String): SyncKind {
        if (rawLyrics.isBlank() || rawLyrics == "LYRICS_NOT_FOUND") return SyncKind.NONE
        val entries = try {
            LyricsUtils.parseLyrics(rawLyrics)
        } catch (_: Exception) {
            return SyncKind.NONE
        }
        if (entries.isEmpty()) {
            return if (rawLyrics.any(Char::isLetter)) SyncKind.PLAIN else SyncKind.NONE
        }
        // Every line on one stamp (usually [00:00.00]) is plain text wearing LRC syntax.
        if (entries.size > 1 && entries.all { it.time == entries[0].time }) return SyncKind.PLAIN
        // A stray word timing on one line is noise; word-synced payloads carry them throughout.
        val wordSynced = entries.count { (it.words?.size ?: 0) > 1 }
        if (wordSynced > 0 && wordSynced * 2 >= entries.size) return SyncKind.WORD
        return SyncKind.LINE
    }

    /** Syllable-split word timings read as gibberish word by word, so they do not count as word timing. */
    fun isSyllableSplit(rawLyrics: String): Boolean {
        if (rawLyrics.isBlank()) return false
        val entries = try {
            LyricsUtils.parseLyrics(rawLyrics)
        } catch (_: Exception) {
            return false
        }
        if (entries.size < 4) return false

        var checked = 0
        var flagged = 0
        for (entry in entries) {
            val text = entry.text.trim()
            val letters = text.filter(Char::isLetter)
            if (letters.isEmpty()) continue

            val latin = letters.count { it.code < 0x250 }
            if (latin.toDouble() / letters.length < 0.9) continue

            val tokens = text.split(Regex("\\s+")).filter { it.any(Char::isLetter) }
            if (tokens.size < 4) continue
            checked++

            val lengths = tokens.map { it.count(Char::isLetter) }
            val shortRatio = lengths.count { it <= 3 }.toDouble() / lengths.size
            val mean = lengths.sum().toDouble() / lengths.size
            if (shortRatio >= 0.8 && mean < 2.8) flagged++
        }
        return checked >= 4 && flagged.toDouble() / checked >= 0.65
    }

    fun hasBackgroundVocals(rawLyrics: String): Boolean = rawLyrics.contains("{bg}")

    /** Two or more voices among the lead lines, untagged lines counting as the lead voice. */
    fun hasDistinctVoices(rawLyrics: String): Boolean {
        if (!rawLyrics.contains("{agent:")) return false
        val lines = try {
            LyricsUtils.parseLyrics(rawLyrics)
        } catch (_: Exception) {
            return false
        }
        return lines.filter { !it.isBackground }.map { it.agent ?: "v1" }.distinct().size > 1
    }

    private fun scriptOf(ch: Char): Script? {
        if (!ch.isLetter()) return null
        return when (ch.code) {
            in 0x0041..0x024F -> Script.LATIN
            in 0x0370..0x03FF -> Script.GREEK
            in 0x0400..0x052F -> Script.CYRILLIC
            in 0x0590..0x05FF -> Script.HEBREW
            in 0x0600..0x06FF, in 0x0750..0x077F -> Script.ARABIC
            in 0x0900..0x097F -> Script.DEVANAGARI
            in 0x0E00..0x0E7F -> Script.THAI
            in 0x3040..0x30FF -> Script.KANA
            in 0xAC00..0xD7AF, in 0x1100..0x11FF -> Script.HANGUL
            in 0x3400..0x4DBF, in 0x4E00..0x9FFF, in 0xF900..0xFAFF -> Script.HAN
            else -> null
        }
    }

    /** Kana wins over Han whenever any kana is present: a Japanese song is not a Chinese one. */
    fun dominantScript(text: String): Script {
        val counts = HashMap<Script, Int>()
        var total = 0
        for (ch in text) {
            val s = scriptOf(ch) ?: continue
            counts[s] = (counts[s] ?: 0) + 1
            total++
        }
        if (total == 0) return Script.UNKNOWN
        if ((counts[Script.KANA] ?: 0) > 0) return Script.KANA
        if ((counts[Script.HANGUL] ?: 0) * 4 >= total) return Script.HANGUL
        return counts.maxByOrNull { it.value }?.key ?: Script.UNKNOWN
    }

    /** The script of the lyric text only, timestamps and markup stripped. */
    fun lyricsScript(rawLyrics: String): Script =
        dominantScript(rawLyrics.replace(Regex("\\[[^\\]]*\\]"), " ").replace(Regex("<[^>]*>"), " "))

    // Every closing bracket and brace is escaped: Android's regex engine (ICU) rejects a bare "}".
    private val MarkupRegex = Regex("""\[[^\]]*\]|<[^>]*>|\{[^}]*\}""")
    private val NonWordRegex = Regex("""[^\p{L}'’]+""")

    /**
     * Which language Latin-script lyrics are in, told by how often each language's commonest small
     * words turn up. Null for another script, too few words, or no clear winner.
     */
    fun latinLanguage(rawLyrics: String): String? {
        if (lyricsScript(rawLyrics) != Script.LATIN) return null
        val tokens = rawLyrics
            .replace(MarkupRegex, " ")
            .lowercase(Locale.ROOT)
            .split(NonWordRegex)
            .map { it.trim('\'', '’') }
            .filter { it.isNotEmpty() }
        if (tokens.size < 12) return null
        val ranked = LanguageMarkers
            .map { (language, markers) -> language to tokens.count { it in markers } }
            .sortedByDescending { it.second }
        val (best, hits) = ranked.first()
        val runnerUp = ranked.getOrNull(1)?.second ?: 0
        return best.takeIf { hits * 10 >= tokens.size && hits * 2 >= runnerUp * 3 }
    }

    private val LanguageMarkers: Map<String, Set<String>> = mapOf(
        "en" to setOf(
            "the", "and", "you", "i", "i'm", "my", "it's", "don't", "your", "that", "what", "with",
            "this", "be", "just", "can't", "won't", "when", "all", "for", "of", "we", "but", "now",
            "never", "you're", "i'll", "was", "are", "can", "know", "like", "want", "she", "he",
        ),
        "id" to setOf(
            "yang", "dan", "aku", "kau", "kamu", "ini", "itu", "tak", "tidak", "dengan", "untuk",
            "akan", "ada", "dalam", "hati", "saja", "bisa", "tapi", "jangan", "sudah", "lagi",
            "karena", "selalu", "engkau", "dia", "kita", "cinta", "ku", "mu", "dari", "pun",
            "pernah", "hanya", "semua", "takkan", "denganmu", "padamu", "diriku", "dirimu",
        ),
        "es" to setOf(
            "que", "y", "el", "los", "las", "yo", "pero", "porque", "quiero", "eres", "estoy",
            "cuando", "para", "del", "como", "más", "qué", "nada", "todo", "tú", "mí", "sí", "esta",
            "está", "contigo", "corazón", "vida", "siempre", "nunca", "puedo",
        ),
        "pt" to setOf(
            "você", "não", "eu", "meu", "minha", "é", "um", "pra", "tudo", "nao", "voce", "também",
            "mais", "quando", "sem", "isso", "ela", "ele", "só", "vou", "seu", "sua", "nós", "estou",
            "coração", "agora", "sempre", "nunca",
        ),
        "fr" to setOf(
            "je", "les", "et", "est", "pas", "pour", "dans", "moi", "toi", "mon", "c'est", "j'ai",
            "qui", "sur", "une", "des", "du", "au", "ne", "plus", "tout", "elle", "nous", "vous",
            "suis", "ça", "avec", "mais",
        ),
        "de" to setOf(
            "der", "die", "das", "und", "ich", "nicht", "ist", "ein", "eine", "mich", "mir", "dich",
            "dir", "wir", "mein", "auf", "mit", "wie", "nur", "auch", "sich", "noch", "bin", "bist",
            "kein", "immer", "zu",
        ),
        "it" to setOf(
            "il", "che", "non", "sono", "sei", "io", "per", "mio", "mia", "più", "cosa", "ancora",
            "questo", "della", "nel", "perché", "tutto", "anche", "gli", "voglio", "amore",
        ),
        "tl" to setOf(
            "ang", "ng", "sa", "ko", "mo", "na", "ka", "ako", "ikaw", "hindi", "lang", "mga",
            "kita", "ay", "naman", "pa", "sana", "akin", "ito", "iyong", "natin", "tayo", "puso",
        ),
        "nl" to setOf(
            "het", "een", "ik", "niet", "van", "dat", "mijn", "jij", "wij", "voor", "maar", "zijn",
            "wat", "wel", "nog", "ook", "geen", "heb", "ben",
        ),
        "tr" to setOf(
            "bir", "ve", "ben", "sen", "bu", "için", "çok", "gibi", "beni", "seni", "var", "yok",
            "değil", "olan", "her", "ama", "daha", "şey", "kadar",
        ),
        "vi" to setOf(
            "anh", "em", "và", "không", "là", "của", "một", "người", "yêu", "có", "những", "cho",
            "đã", "mình", "trong", "như", "tôi", "thì", "này",
        ),
        "ja-Latn" to setOf(
            "wa", "ga", "wo", "ni", "mo", "kimi", "boku", "watashi", "anata", "dake", "kara",
            "made", "kokoro", "demo", "itsumo", "nai", "koto", "toki", "naka", "sora",
        ),
        "ko-Latn" to setOf(
            "naega", "neol", "neoreul", "nan", "nae", "neon", "geu", "nal", "naneun", "neoui",
            "uri", "saranghae", "jigeum", "modeun", "ije", "geurae", "eonjena",
        ),
        "hi-Latn" to setOf(
            "hai", "hain", "mein", "main", "tera", "teri", "tere", "mera", "meri", "mere",
            "dil", "pyaar", "pyar", "ishq", "nahi", "nahin", "nhi", "bhi", "toh", "kya",
            "koi", "hum", "tum", "tujhe", "tujhko", "mujhe", "mujhko", "aur", "tha", "thi",
            "yeh", "woh", "kaise", "kyun", "kabhi", "apna", "apni", "apne", "saath", "zindagi",
        ),
    )

    // Providers whose answer comes from this exact video, so their language is the song's language.
    private val LanguageReferenceProviders = setOf("YouTube Music", "YouTube Subtitle")
    private val PreferredHindiProviders = setOf("BetterLyrics", "LyricsPlus")

    // Chinese services: believed first-hand only for Chinese songs.
    private val ChineseSources = setOf("Kugou", "NetEase", "QQMusic")

    private const val LatinPrefix = "latin:"
    private const val DuetPoints = 4
    private const val WordPoints = 3
    private const val BackgroundPoints = 2

    // Spread so language beats timing, timing beats features, and features beat provider order.
    private const val FeatureWeight = 1_000
    private const val HindiBonus = 10_000
    private const val TimedWeight = 100_000
    private const val ScriptWeight = 1_000_000

    /**
     * Picks the lyrics most likely to be the song as sung. Language comes first, decided from the
     * song's own title, artist and album and from what most sources agree on, so a translation
     * never wins on timing alone. Then timed beats plain, then features (duet, word timing,
     * backing vocals), then the user's provider order. Null when nothing is left to pick from.
     *
     * [metadataText] is the song's title, artists and album joined with spaces.
     */
    fun pickBest(metadataText: String, candidates: List<LyricsCandidate>, providerCount: Int): LyricsCandidate? {
        val metadataScript = dominantScript(metadataText)
        val referenceScript = (
            metadataScript.takeIf(::isNative)
                ?: candidates
                    .filter { it.providerName in LanguageReferenceProviders }
                    .map { it.script }
                    .firstOrNull(::isNative)
            )?.let { script ->
            // Any kana in any result makes an all-kanji song Japanese, not Chinese.
            if (script == Script.HAN && candidates.any { it.script == Script.KANA }) Script.KANA else script
        }

        val chineseSong = isChineseSong(referenceScript, candidates)
        val hindiSong = referenceScript == Script.DEVANAGARI ||
            candidates.any { it.script == Script.DEVANAGARI || it.language == "hi-Latn" }
        val songLanguage = songLanguage(referenceScript, candidates)
        val pool = eligible(candidates, chineseSong, songLanguage)
        if (pool.isEmpty()) return null

        val languages = languageKeys(pool)
        val majority = if (referenceScript == null) majorityLanguage(languages, minVotes = 2) else null

        val trustedNative: Set<Script> = if (referenceScript != null || majority != null) {
            emptySet()
        } else {
            pool.map { it.script }
                .filter(::isNative)
                .groupingBy { it }
                .eachCount()
                .filter { (script, count) -> count >= 2 || script == Script.KANA || script == Script.HANGUL }
                .keys
        }

        return pool.withIndex().maxByOrNull { (index, c) ->
            val hindiMatch = hindiSong && (
                c.script == Script.DEVANAGARI ||
                    c.language == "hi-Latn" ||
                    (c.script == Script.LATIN && c.language == null)
                )
            val scriptScore = when {
                hindiMatch -> 3
                referenceScript != null -> when {
                    c.script == referenceScript -> 3
                    sameLanguageFamily(c.script, referenceScript) -> 2
                    c.script == Script.UNKNOWN -> 1
                    else -> 0
                }
                majority != null -> when {
                    languages[index] == majority -> 3
                    c.script == Script.UNKNOWN -> 1
                    else -> 0
                }
                trustedNative.isNotEmpty() -> when {
                    c.script in trustedNative -> 2
                    c.script == Script.UNKNOWN -> 1
                    else -> 0
                }
                isNative(c.script) -> 0
                else -> 1
            }
            val timedScore = if (c.sync >= SyncKind.LINE) 1 else 0
            val base = scriptScore * ScriptWeight + timedScore * TimedWeight
            val preferredBonus = if (hindiMatch && c.providerName in PreferredHindiProviders) HindiBonus else 0
            val orderScore = if (chineseSong && c.providerName in ChineseSources) {
                providerCount * 2 - c.order
            } else {
                providerCount - c.order
            }
            base + preferredBonus + featureScore(c) * FeatureWeight + orderScore
        }?.value
    }

    // duet 4, word timing 3, backing vocals 2: two features always beat one, and among equals the duet wins
    private fun featureScore(c: LyricsCandidate): Int {
        val wordTimed = c.sync == SyncKind.WORD && !isSyllableSplit(c.lyrics)
        return (if (c.hasDuet) DuetPoints else 0) +
            (if (wordTimed) WordPoints else 0) +
            (if (c.hasBackground) BackgroundPoints else 0)
    }

    private fun languageKeys(candidates: List<LyricsCandidate>): List<String> {
        val keys = candidates.map { c ->
            if (c.script == Script.LATIN) c.language?.let { LatinPrefix + it } ?: Script.LATIN.name else c.script.name
        }
        val commonLatin = keys.filter { it.startsWith(LatinPrefix) }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key
        return keys.map { if (it == Script.LATIN.name && commonLatin != null) commonLatin else it }
    }

    private fun majorityLanguage(keys: List<String>, minVotes: Int): String? {
        val ranked = keys.filter { it != Script.UNKNOWN.name }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
        val top = ranked.firstOrNull() ?: return null
        val runnerUp = ranked.getOrNull(1)?.value ?: 0
        return top.key.takeIf { top.value >= minVotes && top.value > runnerUp }
    }

    private fun isChineseSong(referenceScript: Script?, candidates: List<LyricsCandidate>): Boolean =
        if (referenceScript != null) {
            referenceScript == Script.HAN
        } else {
            val others = candidates.filter { it.providerName !in ChineseSources }
            candidates.none { it.script == Script.KANA } &&
                majorityLanguage(languageKeys(others), minVotes = 1) == Script.HAN.name
        }

    // Chinese services only count for a Chinese song, or with word-timed lyrics in the song's own
    // language, or when nothing else has lyrics (and then not in Chinese).
    private fun eligible(
        candidates: List<LyricsCandidate>,
        chineseSong: Boolean,
        songLanguage: String?,
    ): List<LyricsCandidate> {
        val (chinese, main) = candidates.partition { it.providerName in ChineseSources }
        val wordTimedOriginals = chinese.filter { c ->
            c.sync == SyncKind.WORD && c.script != Script.HAN &&
                songLanguage != null && languageKey(c, songLanguage) == songLanguage
        }
        return (if (chineseSong) main + chinese else main + wordTimedOriginals)
            .ifEmpty { chinese.filter { it.script != Script.HAN } }
    }

    private fun songLanguage(referenceScript: Script?, candidates: List<LyricsCandidate>): String? {
        if (referenceScript != null) return referenceScript.name
        val others = candidates.filter { it.providerName !in ChineseSources }
        return majorityLanguage(languageKeys(others), minVotes = 1)
    }

    private fun languageKey(candidate: LyricsCandidate, songLanguage: String): String = when {
        candidate.script == Script.LATIN ->
            candidate.language?.let { LatinPrefix + it }
                ?: songLanguage.takeIf { it.startsWith(LatinPrefix) || it == Script.LATIN.name }
                ?: Script.LATIN.name
        candidate.script == Script.KANA && songLanguage == Script.HAN.name -> songLanguage
        else -> candidate.script.name
    }

    private fun isNative(script: Script) = script != Script.LATIN && script != Script.UNKNOWN

    private fun sameLanguageFamily(a: Script, b: Script): Boolean {
        val cjk = setOf(Script.HAN, Script.KANA)
        return a in cjk && b in cjk
    }
}
