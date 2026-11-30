/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.integration.lyrics

import android.content.Context
import com.wavlin.directlyrics.QQMusic
import com.wavlin.music.core.config.EnableQQMusicKey
import com.wavlin.music.core.util.dataStore
import com.wavlin.music.core.util.get

object QQMusicLyricsProvider : LyricsProvider {
    override val name = "QQMusic"

    override fun isEnabled(context: Context): Boolean = context.dataStore[EnableQQMusicKey] ?: true

    override suspend fun getLyrics(
        context: Context,
        id: String,
        title: String,
        artist: String,
        duration: Int,
        album: String?,
    ): Result<String> = QQMusic.getLyrics(title, artist, duration)
}
