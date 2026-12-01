/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.pages.settings

import com.wavlin.music.ui.kit.LocalReduceGlass
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalFocusManager
import com.wavlin.music.ui.kit.SettingsHighlight
import com.wavlin.music.ui.kit.SettingsScaffold
import com.wavlin.music.ui.kit.SettingsSearchField
import com.wavlin.music.ui.kit.SettingsArt
import com.wavlin.music.ui.kit.Material3SettingsTiles
import com.wavlin.music.ui.kit.pinkTopBarColors
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.navigation.NavController
import com.wavlin.music.BuildConfig
import com.wavlin.music.LocalPlayerAwareWindowInsets
import com.wavlin.music.R
import com.wavlin.music.ui.kit.IconButton
import com.wavlin.music.ui.kit.Material3SettingsGroup
import com.wavlin.music.ui.kit.Material3SettingsItem
import com.wavlin.music.ui.kit.ReleaseNotesCard
import com.wavlin.music.ui.support.backToMain
import com.wavlin.music.core.util.Updater
import androidx.compose.runtime.remember

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    latestVersionName: String,
) {
    val uriHandler = LocalUriHandler.current
    val context = LocalContext.current
    val isAndroid12OrLater = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val hasAndroidAuto = remember {
        try {
            context.packageManager.getPackageInfo(
                "com.google.android.projection.gearhead", 0
            )
            true
        } catch (e: Exception) {
            false
        }
    }

    var query by rememberSaveable { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    val searchHits = rememberSettingsSearchHits(BuildConfig.UPDATER_AVAILABLE)
    BackHandler(enabled = query.isNotBlank()) {
        query = ""
        focusManager.clearFocus()
    }

    SettingsScaffold(
        title = stringResource(R.string.settings),
        onBack = navController::navigateUp,
        onBackLongClick = navController::backToMain,
        searchField = { SettingsSearchField(query = query, onQueryChange = { query = it }) },
    ) {
        Crossfade(
            targetState = query.isNotBlank(),
            animationSpec = tween(durationMillis = if (LocalReduceGlass.current) 0 else 180, easing = FastOutSlowInEasing),
            label = "settingsSearch",
        ) { searching ->
            if (searching) {
                SettingsSearchResults(
                    query = query,
                    hits = searchHits,
                    onOpen = { hit ->
                        focusManager.clearFocus()
                        SettingsHighlight.pending = hit.entry.highlightKey
                        navController.navigate(hit.entry.route)
                    },
                )
            } else {
                Column {
                SettingsRecommendedCard(navController)

                SettingsHeroCard(onClick = { navController.navigate("settings/about") })

                Spacer(modifier = Modifier.height(8.dp))

                // User Interface Section
                Material3SettingsTiles(
                    title = stringResource(R.string.settings_section_ui),
                    items = listOf(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.palette),
                            title = { Text(stringResource(R.string.appearance)) },
                            description = { Text(stringResource(R.string.settings_desc_appearance)) },
                            art = SettingsArt.PALETTE,
                            onClick = { navController.navigate("settings/appearance") }
                        ),
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.grid_view),
                            title = { Text(stringResource(R.string.app_icon)) },
                            description = { Text(stringResource(R.string.settings_desc_app_icon)) },
                            art = SettingsArt.APPS,
                            onClick = { navController.navigate("settings/app_icon") }
                        )
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Player & Content Section (Android Auto is only listed when it is installed)
                Material3SettingsTiles(
                    title = stringResource(R.string.settings_section_player_content),
                    items = buildList {
                        add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.play),
                            title = { Text(stringResource(R.string.player_and_audio)) },
                            description = { Text(stringResource(R.string.settings_desc_player)) },
                            art = SettingsArt.EQUALIZER,
                            onClick = { navController.navigate("settings/player") }
                        )
                        )
                        add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.radio),
                            title = { Text(stringResource(R.string.stream_sources)) },
                            description = { Text(stringResource(R.string.settings_desc_stream_sources)) },
                            art = SettingsArt.RADIO,
                            onClick = { navController.navigate("settings/stream_sources") }
                        )
                        )
                        add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.language),
                            title = { Text(stringResource(R.string.content)) },
                            description = { Text(stringResource(R.string.settings_desc_content)) },
                            art = SettingsArt.GLOBE,
                            onClick = { navController.navigate("settings/content") }
                        )
                        )
                        add(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.translate),
                            title = { Text(stringResource(R.string.ai_lyrics_translation)) },
                            description = { Text(stringResource(R.string.settings_desc_ai)) },
                            art = SettingsArt.TRANSLATE,
                            onClick = { navController.navigate("settings/ai") }
                        )
                        )
                        if (hasAndroidAuto) {
                            add(
                            Material3SettingsItem(
                            icon = painterResource(R.drawable.ic_android_auto),
                            title = { Text(stringResource(R.string.android_auto)) },
                            description = { Text(stringResource(R.string.settings_desc_android_auto)) },
                            art = SettingsArt.STEERING,
                            onClick = { navController.navigate("settings/android_auto") }
                        )
                            )
                        }
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Privacy & Data Section
                Material3SettingsGroup(
                    title = stringResource(R.string.settings_section_privacy_data),
                    items = listOf(
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.security),
                            title = { Text(stringResource(R.string.privacy)) },
                            description = { Text(stringResource(R.string.settings_desc_privacy)) },
                            onClick = { navController.navigate("settings/privacy") }
                        ),
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.storage),
                            title = { Text(stringResource(R.string.storage)) },
                            description = { Text(stringResource(R.string.settings_desc_storage)) },
                            onClick = { navController.navigate("settings/storage") }
                        ),
                        Material3SettingsItem(
                            icon = painterResource(R.drawable.restore),
                            title = { Text(stringResource(R.string.backup_restore)) },
                            description = { Text(stringResource(R.string.settings_desc_backup)) },
                            onClick = { navController.navigate("settings/backup_restore") }
                        )
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))

                // System & About Section
                Material3SettingsGroup(
                    title = stringResource(R.string.settings_section_system),
                    items = buildList {
                        if (isAndroid12OrLater) {
                            add(
                                Material3SettingsItem(
                                    icon = painterResource(R.drawable.link),
                                    title = { Text(stringResource(R.string.default_links)) },
                                    description = { Text(stringResource(R.string.settings_desc_links)) },
                                    onClick = {
                                        try {
                                            val intent = Intent(
                                                Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS,
                                                "package:${context.packageName}".toUri()
                                            )
                                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            context.startActivity(intent)
                                        } catch (e: Exception) {
                                            when (e) {
                                                is ActivityNotFoundException -> {
                                                    Toast.makeText(
                                                        context,
                                                        R.string.open_app_settings_error,
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }

                                                is SecurityException -> {
                                                    Toast.makeText(
                                                        context,
                                                        R.string.open_app_settings_error,
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }

                                                else -> {
                                                    Toast.makeText(
                                                        context,
                                                        R.string.open_app_settings_error,
                                                        Toast.LENGTH_LONG
                                                    ).show()
                                                }
                                            }
                                        }
                                    }
                                )
                            )
                        }
                        if (BuildConfig.UPDATER_AVAILABLE) {
                            add(
                                Material3SettingsItem(
                                    icon = painterResource(R.drawable.update),
                                    title = { Text(stringResource(R.string.updater)) },
                                    description = { Text(stringResource(R.string.settings_desc_updater)) },
                                    onClick = { navController.navigate("settings/updater") }
                                )
                            )
                        }
                        val showChangelog = com.wavlin.music.LocalChangelogState.current
                        add(
                            Material3SettingsItem(
                                icon = painterResource(R.drawable.newspaper),
                                title = { Text(stringResource(R.string.changelog)) },
                                    description = { Text(stringResource(R.string.settings_desc_changelog)) },
                                onClick = { showChangelog.value = true }
                            )
                        )
                        add(
                            Material3SettingsItem(
                                icon = painterResource(R.drawable.info),
                                title = { Text(stringResource(R.string.about)) },
                                    description = { Text(stringResource(R.string.settings_desc_about)) },
                                onClick = { navController.navigate("settings/about") }
                            )
                        )
                        if (BuildConfig.UPDATER_AVAILABLE && latestVersionName != BuildConfig.VERSION_NAME) {
                            val releaseInfo = Updater.getCachedLatestRelease()
                            val downloadUrl = releaseInfo?.let { Updater.getDownloadUrlForCurrentVariant(it) }

                            if (downloadUrl != null) {
                                add(
                                    Material3SettingsItem(
                                        icon = painterResource(R.drawable.update),
                                        title = { 
                                            Text(
                                                text = stringResource(R.string.new_version_available),
                                            )
                                        },
                                        description = {
                                            Text(
                                                text = latestVersionName,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        },
                                        showBadge = true,
                                        onClick = { uriHandler.openUri(downloadUrl) }
                                    )
                                )
                            }
                        }
                    }
                )
            if (BuildConfig.UPDATER_AVAILABLE && latestVersionName != BuildConfig.VERSION_NAME) {
                    Spacer(modifier = Modifier.height(16.dp))
                    ReleaseNotesCard()
                }

                Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
