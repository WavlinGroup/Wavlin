/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.integration.lyrics

import android.content.Context
import com.wavlin.directlyrics.NetEase
import com.wavlin.music.core.config.EnableNetEaseKey
import com.wavlin.music.core.util.dataStore
import com.wavlin.music.core.util.get

object NetEaseLyricsProvider : LyricsProvider {
    override val name = "NetEase"

    override fun isEnabled(context: Context): Boolean = context.dataStore[EnableNetEaseKey] ?: true

    override suspend fun getLyrics(
        context: Context,
        id: String,
        title: String,
        artist: String,
        duration: Int,
        album: String?,
    ): Result<String> = NetEase.getLyrics(title, artist, duration)
}
