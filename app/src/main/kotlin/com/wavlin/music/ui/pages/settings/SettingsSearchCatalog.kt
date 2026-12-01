/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.pages.settings

import androidx.annotation.StringRes
import com.wavlin.music.R
import com.wavlin.music.ui.kit.settingsKey
import java.util.Locale

/**
 * One searchable settings destination. [highlightKey] is null for a whole page and set for a row inside it, matching the
 * `highlightKey` of that row's Material3SettingsItem.
 */
data class SettingsSearchEntry(
    @StringRes val titleRes: Int,
    @StringRes val pageRes: Int,
    val route: String,
    @StringRes val descriptionRes: Int? = null,
    val highlightKey: String? = null,
)

/** An entry with its strings resolved for the current language. */
data class SettingsSearchHit(
    val entry: SettingsSearchEntry,
    val title: String,
    val page: String,
    val description: String?,
)

/**
 * Pages are listed for every settings screen on the home list. Rows are listed only for pages that use SettingsScaffold
 * (so the row can be scrolled into view): currently Player and audio. Rows whose title is hardcoded English are not listed.
 */
fun settingsSearchEntries(updaterAvailable: Boolean): List<SettingsSearchEntry> = buildList {
    fun page(@StringRes title: Int, route: String, @StringRes desc: Int? = null) =
        add(SettingsSearchEntry(title, title, route, desc))
    fun row(@StringRes title: Int, @StringRes pageRes: Int, route: String, @StringRes desc: Int? = null) =
        add(SettingsSearchEntry(title, pageRes, route, desc, settingsKey(title)))

    page(R.string.appearance, "settings/appearance", R.string.settings_desc_appearance)
    page(R.string.app_icon, "settings/app_icon", R.string.settings_desc_app_icon)
    page(R.string.player_and_audio, "settings/player", R.string.settings_desc_player)
    page(R.string.stream_sources, "settings/stream_sources", R.string.settings_desc_stream_sources)
    page(R.string.content, "settings/content", R.string.settings_desc_content)
    page(R.string.ai_lyrics_translation, "settings/ai", R.string.settings_desc_ai)
    page(R.string.integrations, "settings/integrations")
    page(R.string.privacy, "settings/privacy", R.string.settings_desc_privacy)
    page(R.string.storage, "settings/storage", R.string.settings_desc_storage)
    page(R.string.backup_restore, "settings/backup_restore", R.string.settings_desc_backup)
    if (updaterAvailable) page(R.string.updater, "settings/updater", R.string.settings_desc_updater)
    page(R.string.about, "settings/about", R.string.settings_desc_about)

        row(R.string.audio_quality, R.string.player_and_audio, "settings/player")
        row(R.string.crossfade, R.string.player_and_audio, "settings/player", R.string.crossfade_desc)
        row(R.string.crossfade_duration, R.string.player_and_audio, "settings/player")
        row(R.string.crossfade_gapless, R.string.player_and_audio, "settings/player", R.string.crossfade_gapless_desc)
        row(R.string.history_duration, R.string.player_and_audio, "settings/player")
        row(R.string.skip_silence, R.string.player_and_audio, "settings/player", R.string.skip_silence_desc)
        row(R.string.double_tap_to_skip_next, R.string.player_and_audio, "settings/player", R.string.double_tap_to_skip_next_desc)
        row(R.string.skip_silence_instant, R.string.player_and_audio, "settings/player", R.string.skip_silence_instant_desc)
        row(R.string.audio_normalization, R.string.player_and_audio, "settings/player")
        row(R.string.loudness_level, R.string.player_and_audio, "settings/player")
        row(R.string.audio_offload, R.string.player_and_audio, "settings/player")
        row(R.string.varispeed, R.string.player_and_audio, "settings/player")
        row(R.string.audio_track_playback_params, R.string.player_and_audio, "settings/player")
        row(R.string.seek_seconds_addup, R.string.player_and_audio, "settings/player", R.string.seek_seconds_addup_description)
        row(R.string.enable_automatic_sleeptimer, R.string.player_and_audio, "settings/player", R.string.sleeptimer_description)
        row(R.string.sleep_timer_repeat, R.string.player_and_audio, "settings/player")
        row(R.string.sleep_timer_stop_after_current_song_title, R.string.player_and_audio, "settings/player", R.string.sleep_timer_stop_after_current_song_description)
        row(R.string.sleep_timer_fade_out_title, R.string.player_and_audio, "settings/player", R.string.sleep_timer_fade_out_description)
        row(R.string.keep_playing_over_other_apps, R.string.player_and_audio, "settings/player", R.string.keep_playing_over_other_apps_desc)
        row(R.string.persistent_queue, R.string.player_and_audio, "settings/player", R.string.persistent_queue_desc)
        row(R.string.auto_load_more, R.string.player_and_audio, "settings/player", R.string.auto_load_more_desc)
        row(R.string.auto_radio_queue, R.string.player_and_audio, "settings/player", R.string.auto_radio_queue_desc)
        row(R.string.autoplay, R.string.player_and_audio, "settings/player", R.string.autoplay_desc)
        row(R.string.disable_load_more_when_repeat_all, R.string.player_and_audio, "settings/player", R.string.disable_load_more_when_repeat_all_desc)
        row(R.string.auto_download_on_like, R.string.player_and_audio, "settings/player", R.string.auto_download_on_like_desc)
        row(R.string.enable_similar_content, R.string.player_and_audio, "settings/player", R.string.similar_content_desc)
        row(R.string.persistent_shuffle_title, R.string.player_and_audio, "settings/player", R.string.persistent_shuffle_desc)
        row(R.string.remember_shuffle_and_repeat, R.string.player_and_audio, "settings/player", R.string.remember_shuffle_and_repeat_desc)
        row(R.string.shuffle_playlist_first, R.string.player_and_audio, "settings/player", R.string.shuffle_playlist_first_desc)
        row(R.string.prevent_duplicate_tracks_in_queue, R.string.player_and_audio, "settings/player", R.string.prevent_duplicate_tracks_in_queue_desc)
        row(R.string.auto_skip_next_on_error, R.string.player_and_audio, "settings/player", R.string.auto_skip_next_on_error_desc)
        row(R.string.stop_music_on_task_clear, R.string.player_and_audio, "settings/player")
        row(R.string.pause_music_when_media_is_muted, R.string.player_and_audio, "settings/player")
        row(R.string.resume_on_bluetooth_connect, R.string.player_and_audio, "settings/player")
        row(R.string.keep_screen_on_when_player_is_expanded, R.string.player_and_audio, "settings/player")
}

/**
 * Score of [query] against one entry; 0 means no match. Every whitespace-separated word of the query must appear in the
 * title, page name or description. Title matches rank above page and description matches.
 */
fun settingsMatchScore(title: String, page: String, description: String?, query: String): Int {
    val q = query.trim().lowercase(Locale.getDefault())
    if (q.isEmpty()) return 0
    val t = title.lowercase(Locale.getDefault())
    val p = page.lowercase(Locale.getDefault())
    val d = description?.lowercase(Locale.getDefault()).orEmpty()
    val words = q.split(Regex("\\s+"))
    if (!words.all { it in t || it in p || it in d }) return 0
    return when {
        t.startsWith(q) -> 100
        q in t -> 80
        words.all { it in t } -> 60
        q in p -> 40
        words.all { it in t || it in p } -> 30
        else -> 20
    }
}

/** Matching hits, best first; entries with equal scores keep catalog order. */
fun searchSettings(hits: List<SettingsSearchHit>, query: String, limit: Int = 20): List<SettingsSearchHit> =
    hits.map { it to settingsMatchScore(it.title, it.page, it.description, query) }
        .filter { it.second > 0 }
        .sortedByDescending { it.second }
        .take(limit)
        .map { it.first }
