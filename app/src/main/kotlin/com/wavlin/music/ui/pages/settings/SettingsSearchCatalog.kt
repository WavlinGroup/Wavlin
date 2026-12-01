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
 * Pages are listed for every settings screen. Rows are listed only for pages that use SettingsScaffold
 * (so the row can be scrolled into view). Rows whose title is hardcoded English, and rows that only exist in some flavors or states, may open the page without a highlight.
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
    page(R.string.lyrics_romanize_title, "settings/content/romanization")
    page(R.string.ai_lyrics_translation, "settings/ai", R.string.settings_desc_ai)
    page(R.string.integrations, "settings/integrations")
    page(R.string.discord_integration, "settings/integrations/discord")
    page(R.string.lastfm_integration, "settings/integrations/lastfm")
    page(R.string.spotify_integration, "settings/integrations/spotify")
    page(R.string.privacy, "settings/privacy", R.string.settings_desc_privacy)
    page(R.string.storage, "settings/storage", R.string.settings_desc_storage)
    page(R.string.backup_restore, "settings/backup_restore", R.string.settings_desc_backup)
    if (updaterAvailable) page(R.string.updater, "settings/updater", R.string.settings_desc_updater)
    page(R.string.about, "settings/about", R.string.settings_desc_about)

        row(R.string.enable_high_refresh_rate, R.string.appearance, "settings/appearance", R.string.enable_high_refresh_rate_desc)
        row(R.string.enable_landscape_scaling, R.string.appearance, "settings/appearance", R.string.enable_landscape_scaling_desc)
        row(R.string.theme, R.string.appearance, "settings/appearance", R.string.theme_desc)
        row(R.string.dynamic_island, R.string.appearance, "settings/appearance")
        row(R.string.dynamic_island_camera, R.string.appearance, "settings/appearance")
        row(R.string.dynamic_island_hide_landscape, R.string.appearance, "settings/appearance", R.string.dynamic_island_hide_landscape_desc)
        row(R.string.dynamic_island_earbuds, R.string.appearance, "settings/appearance", R.string.dynamic_island_earbuds_desc)
        row(R.string.mini_player_background_style, R.string.appearance, "settings/appearance")
        row(R.string.new_player_design, R.string.appearance, "settings/appearance")
        row(R.string.player_background_style, R.string.appearance, "settings/appearance")
        row(R.string.artwork_aura, R.string.appearance, "settings/appearance", R.string.artwork_aura_desc)
        row(R.string.hide_player_thumbnail, R.string.appearance, "settings/appearance", R.string.hide_player_thumbnail_desc)
        row(R.string.crop_album_art, R.string.appearance, "settings/appearance", R.string.crop_album_art_desc)
        row(R.string.video_canvas, R.string.appearance, "settings/appearance", R.string.video_canvas_desc)
        row(R.string.player_buttons_style, R.string.appearance, "settings/appearance")
        row(R.string.player_slider_style, R.string.appearance, "settings/appearance")
        row(R.string.enable_swipe_thumbnail, R.string.appearance, "settings/appearance")
        row(R.string.swipe_sensitivity, R.string.appearance, "settings/appearance")
        row(R.string.experimental_lyrics, R.string.appearance, "settings/appearance", R.string.experimental_lyrics_desc)
        row(R.string.lyrics_glow_effect, R.string.appearance, "settings/appearance", R.string.lyrics_glow_effect_desc)
        row(R.string.lyrics_animation_style_title, R.string.appearance, "settings/appearance")
        row(R.string.lyrics_text_size, R.string.appearance, "settings/appearance")
        row(R.string.lyrics_line_spacing, R.string.appearance, "settings/appearance")
        row(R.string.lyrics_text_position, R.string.appearance, "settings/appearance")
        row(R.string.respect_agent_positioning, R.string.appearance, "settings/appearance", R.string.respect_agent_positioning_desc)
        row(R.string.lyrics_click_change, R.string.appearance, "settings/appearance")
        row(R.string.lyrics_auto_scroll, R.string.appearance, "settings/appearance")
        row(R.string.hide_status_bar_fullscreen, R.string.appearance, "settings/appearance", R.string.hide_status_bar_fullscreen_desc)
        row(R.string.default_open_tab, R.string.appearance, "settings/appearance")
        row(R.string.default_lib_chips, R.string.appearance, "settings/appearance")
        row(R.string.swipe_song_to_add, R.string.appearance, "settings/appearance")
        row(R.string.swipe_song_to_remove, R.string.appearance, "settings/appearance")
        row(R.string.slim_navbar, R.string.appearance, "settings/appearance")
        row(R.string.listen_together_in_top_bar, R.string.appearance, "settings/appearance", R.string.listen_together_in_top_bar_desc)
        row(R.string.grid_cell_size, R.string.appearance, "settings/appearance")
        row(R.string.display_density, R.string.appearance, "settings/appearance")
        row(R.string.show_liked_playlist, R.string.appearance, "settings/appearance")
        row(R.string.show_downloaded_playlist, R.string.appearance, "settings/appearance")
        row(R.string.show_top_playlist, R.string.appearance, "settings/appearance")
        row(R.string.show_cached_playlist, R.string.appearance, "settings/appearance")
        row(R.string.show_uploaded_playlist, R.string.appearance, "settings/appearance")
        row(R.string.content_language, R.string.content, "settings/content")
        row(R.string.content_country, R.string.content, "settings/content")
        row(R.string.hide_explicit, R.string.content, "settings/content")
        row(R.string.hide_video_songs, R.string.content, "settings/content")
        row(R.string.hide_youtube_shorts, R.string.content, "settings/content")
        row(R.string.show_artist_description, R.string.content, "settings/content")
        row(R.string.show_artist_subscriber_count, R.string.content, "settings/content")
        row(R.string.show_artist_monthly_listeners, R.string.content, "settings/content")
        row(R.string.app_language, R.string.content, "settings/content")
        row(R.string.enable_proxy, R.string.content, "settings/content")
        row(R.string.config_proxy, R.string.content, "settings/content")
        row(R.string.lyrics_provider_selection, R.string.content, "settings/content", R.string.lyrics_provider_selection_desc)
        row(R.string.lyrics_provider_priority, R.string.content, "settings/content", R.string.lyrics_provider_priority_desc)
        row(R.string.lyrics_romanization, R.string.content, "settings/content")
        row(R.string.show_most_stats_playlists, R.string.content, "settings/content", R.string.show_most_stats_playlists_desc)
        row(R.string.show_wrapped_card, R.string.content, "settings/content")
        row(R.string.randomize_home_order, R.string.content, "settings/content", R.string.randomize_home_order_desc)
        row(R.string.top_length, R.string.content, "settings/content")
        row(R.string.set_quick_picks, R.string.content, "settings/content")
        row(R.string.lyrics_romanize_as_main, R.string.lyrics_romanize_title, "settings/content/romanization")
        row(R.string.line_by_line_option_title, R.string.lyrics_romanize_title, "settings/content/romanization")
        row(R.string.ai_provider, R.string.ai_lyrics_translation, "settings/ai")
        row(R.string.ai_base_url, R.string.ai_lyrics_translation, "settings/ai", R.string.not_set)
        row(R.string.ai_deepl_formality, R.string.ai_lyrics_translation, "settings/ai")
        row(R.string.ai_api_key, R.string.ai_lyrics_translation, "settings/ai")
        row(R.string.ai_model, R.string.ai_lyrics_translation, "settings/ai", R.string.not_set)
        row(R.string.ai_translation_mode, R.string.ai_lyrics_translation, "settings/ai")
        row(R.string.ai_system_prompt, R.string.ai_lyrics_translation, "settings/ai")
        row(R.string.ai_target_language, R.string.ai_lyrics_translation, "settings/ai")
        row(R.string.downloaded_songs, R.string.storage, "settings/storage")
        row(R.string.view_downloaded_songs, R.string.storage, "settings/storage")
        row(R.string.clear_all_downloads, R.string.storage, "settings/storage")
        row(R.string.enable_song_cache, R.string.storage, "settings/storage", R.string.enable_song_cache_desc)
        row(R.string.max_song_cache_size, R.string.storage, "settings/storage")
        row(R.string.clear_song_cache, R.string.storage, "settings/storage")
        row(R.string.max_image_cache_size, R.string.storage, "settings/storage")
        row(R.string.clear_image_cache, R.string.storage, "settings/storage")
        row(R.string.pause_listen_history, R.string.privacy, "settings/privacy")
        row(R.string.clear_listen_history, R.string.privacy, "settings/privacy")
        row(R.string.pause_search_history, R.string.privacy, "settings/privacy")
        row(R.string.clear_search_history, R.string.privacy, "settings/privacy")
        row(R.string.disable_screenshot, R.string.privacy, "settings/privacy", R.string.disable_screenshot_desc)
        row(R.string.action_backup, R.string.backup_restore, "settings/backup_restore")
        row(R.string.action_restore, R.string.backup_restore, "settings/backup_restore")
        row(R.string.import_online, R.string.backup_restore, "settings/backup_restore")
        row(R.string.import_csv, R.string.backup_restore, "settings/backup_restore")
        if (updaterAvailable) row(R.string.check_for_updates, R.string.updater, "settings/updater")
        if (updaterAvailable) row(R.string.update_notifications, R.string.updater, "settings/updater")
        row(R.string.enable_discord_rpc, R.string.discord_integration, "settings/integrations/discord")
        row(R.string.discord_advanced_mode, R.string.discord_integration, "settings/integrations/discord", R.string.discord_advanced_mode_description)
        row(R.string.discord_activity_type, R.string.discord_integration, "settings/integrations/discord")
        row(R.string.discord_activity_name, R.string.discord_integration, "settings/integrations/discord")
        row(R.string.discord_state, R.string.discord_integration, "settings/integrations/discord")
        row(R.string.discord_details, R.string.discord_integration, "settings/integrations/discord")
        row(R.string.discord_enable_button_1, R.string.discord_integration, "settings/integrations/discord")
        row(R.string.discord_enable_button_2, R.string.discord_integration, "settings/integrations/discord")
        row(R.string.discord_status, R.string.discord_integration, "settings/integrations/discord")
        row(R.string.enable_scrobbling, R.string.lastfm_integration, "settings/integrations/lastfm")
        row(R.string.lastfm_now_playing, R.string.lastfm_integration, "settings/integrations/lastfm")
        row(R.string.last_fm_send_likes, R.string.lastfm_integration, "settings/integrations/lastfm", R.string.last_fm_send_likes_description)
        row(R.string.scrobble_min_track_duration, R.string.lastfm_integration, "settings/integrations/lastfm")
        row(R.string.scrobble_delay_percent, R.string.lastfm_integration, "settings/integrations/lastfm", R.string.sensitivity_percentage)
        row(R.string.scrobble_delay_minutes, R.string.lastfm_integration, "settings/integrations/lastfm")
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
