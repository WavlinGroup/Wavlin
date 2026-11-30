/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.integration.lyrics

object LyricsProviderRegistry {
    private val providerMap = mapOf(
        "BetterLyrics" to BetterLyricsProvider,
        "Unison" to UnisonLyricsProvider,
        "LyricsPlus" to LyricsPlusProvider,
        "Paxsenix" to PaxsenixLyricsProvider,
        "LrcRed" to LrcRedLyricsProvider,
        "SimpMusic" to SimpMusicLyricsProvider,
        "LrcLib" to LrcLibLyricsProvider,
        "Deezer" to DeezerLyricsProvider,
        "YouTubeSubtitle" to YouTubeSubtitleLyricsProvider,
        "YouTube" to YouTubeLyricsProvider,
        "NetEase" to NetEaseLyricsProvider,
        "QQMusic" to QQMusicLyricsProvider,
        "KuGou" to KuGouLyricsProvider,
    )

    val providerNames = providerMap.keys.toList()

    fun getProviderByName(name: String): LyricsProvider? = providerMap[name]

    fun getProviderName(provider: LyricsProvider): String? =
        providerMap.entries.find { it.value == provider }?.key

    /**
     * A saved order, with any source added since it was saved appended in default order.
     * A saved order that names no known provider falls back to the default instead of asking nobody.
     */
    fun deserializeProviderOrder(orderString: String): List<String> {
        val saved = orderString.split(",").map { it.trim() }.filter { it in providerNames }.distinct()
        if (saved.isEmpty()) return getDefaultProviderOrder()
        return saved + getDefaultProviderOrder().filter { it !in saved }
    }

    fun serializeProviderOrder(providers: List<String>): String {
        return providers.filter { it in providerNames }.joinToString(",")
    }

    // Same order Mochy asks in. The Chinese services sit near the end because the grading only
    // believes them first-hand for Chinese songs, and YouTube's own lyrics come after the
    // community sources.
    fun getDefaultProviderOrder(): List<String> = listOf(
        "BetterLyrics",
        "Unison",
        "LyricsPlus",
        "Paxsenix",
        "LrcRed",
        "SimpMusic",
        "LrcLib",
        "Deezer",
        "YouTubeSubtitle",
        "YouTube",
        "NetEase",
        "QQMusic",
        "KuGou",
    )

    fun getOrderedProviders(orderString: String): List<LyricsProvider> {
        val order = deserializeProviderOrder(orderString)
        return order.mapNotNull { getProviderByName(it) }
    }
}
