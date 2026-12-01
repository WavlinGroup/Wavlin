/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.pages.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.wavlin.music.R
import com.wavlin.music.core.config.DiscordUsernameKey
import com.wavlin.music.core.config.LastFMSessionKey
import com.wavlin.music.core.util.rememberPreference
import com.wavlin.music.ui.kit.Material3SettingsGroup
import com.wavlin.music.ui.kit.Material3SettingsItem

/** Integrations worth turning on: only the ones that are not connected yet, so the card disappears once there is nothing to suggest. */
@Composable
fun SettingsRecommendedCard(navController: NavController) {
    val discordUsername by rememberPreference(DiscordUsernameKey, "")
    val lastfmSession by rememberPreference(LastFMSessionKey, "")
    val items = buildList {
        if (discordUsername.isBlank()) {
            add(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.discord),
                    title = { Text(stringResource(R.string.settings_rec_discord)) },
                    description = { Text(stringResource(R.string.discord_integration)) },
                    onClick = { navController.navigate("settings/integrations/discord") },
                ),
            )
        }
        if (lastfmSession.isBlank()) {
            add(
                Material3SettingsItem(
                    icon = painterResource(R.drawable.music_note),
                    title = { Text(stringResource(R.string.settings_rec_lastfm)) },
                    description = { Text(stringResource(R.string.lastfm_integration)) },
                    onClick = { navController.navigate("settings/integrations/lastfm") },
                ),
            )
        }
    }
    if (items.isEmpty()) return
    Material3SettingsGroup(title = stringResource(R.string.settings_recommended), items = items)
    Spacer(modifier = Modifier.height(12.dp))
}

private class RelatedLink(@StringRes val titleRes: Int, val route: String)

private val relatedLinks: Map<String, List<RelatedLink>> = mapOf(
    "settings/player" to listOf(
        RelatedLink(R.string.stream_sources, "settings/stream_sources"),
        RelatedLink(R.string.storage, "settings/storage"),
    ),
    "settings/stream_sources" to listOf(
        RelatedLink(R.string.player_and_audio, "settings/player"),
        RelatedLink(R.string.content, "settings/content"),
    ),
    "settings/appearance" to listOf(
        RelatedLink(R.string.app_icon, "settings/app_icon"),
        RelatedLink(R.string.player_and_audio, "settings/player"),
    ),
    "settings/content" to listOf(
        RelatedLink(R.string.lyrics_romanize_title, "settings/content/romanization"),
        RelatedLink(R.string.ai_lyrics_translation, "settings/ai"),
    ),
    "settings/content/romanization" to listOf(
        RelatedLink(R.string.ai_lyrics_translation, "settings/ai"),
        RelatedLink(R.string.content, "settings/content"),
    ),
    "settings/ai" to listOf(
        RelatedLink(R.string.lyrics_romanize_title, "settings/content/romanization"),
        RelatedLink(R.string.content, "settings/content"),
    ),
    "settings/storage" to listOf(
        RelatedLink(R.string.backup_restore, "settings/backup_restore"),
        RelatedLink(R.string.privacy, "settings/privacy"),
    ),
    "settings/backup_restore" to listOf(
        RelatedLink(R.string.storage, "settings/storage"),
        RelatedLink(R.string.privacy, "settings/privacy"),
    ),
    "settings/privacy" to listOf(
        RelatedLink(R.string.storage, "settings/storage"),
        RelatedLink(R.string.integrations, "settings/integrations"),
    ),
    "settings/updater" to listOf(
        RelatedLink(R.string.about, "settings/about"),
    ),
    "settings/integrations/discord" to listOf(
        RelatedLink(R.string.lastfm_integration, "settings/integrations/lastfm"),
        RelatedLink(R.string.spotify_integration, "settings/integrations/spotify"),
    ),
    "settings/integrations/lastfm" to listOf(
        RelatedLink(R.string.discord_integration, "settings/integrations/discord"),
        RelatedLink(R.string.spotify_integration, "settings/integrations/spotify"),
    ),
    "settings/integrations/spotify" to listOf(
        RelatedLink(R.string.discord_integration, "settings/integrations/discord"),
        RelatedLink(R.string.lastfm_integration, "settings/integrations/lastfm"),
    ),
)

/** Links to neighbouring pages at the bottom of a settings page; nothing is drawn for a route without neighbours. */
@Composable
fun SettingsRelated(navController: NavController, route: String) {
    val links = relatedLinks[route] ?: return
    Spacer(modifier = Modifier.height(16.dp))
    Material3SettingsGroup(
        title = stringResource(R.string.settings_related),
        items = links.map { link ->
            Material3SettingsItem(
                title = { Text(stringResource(link.titleRes)) },
                trailingContent = { Icon(painterResource(R.drawable.navigate_next), contentDescription = null) },
                onClick = { navController.navigate(link.route) },
            )
        },
    )
    Spacer(modifier = Modifier.height(16.dp))
}
