/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.pages.collection

import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wavlin.music.ui.state.LibraryMixViewModel
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.wavlin.music.LocalNavController
import com.wavlin.music.R
import com.wavlin.music.core.config.ChipSortTypeKey
import com.wavlin.music.core.config.LibraryFilter
import com.wavlin.music.core.util.rememberEnumPreference
@Composable
fun LibraryScreen() {
    val navController = LocalNavController.current
    var filterType by rememberEnumPreference(ChipSortTypeKey, LibraryFilter.LIBRARY)

    val categories = listOf(
        LibraryCategory(LibraryFilter.PLAYLISTS, R.drawable.playlist_play, stringResource(R.string.filter_playlists)),
        LibraryCategory(LibraryFilter.SPOTIFY, R.drawable.ic_spotify_logo, stringResource(R.string.spotify)),
        LibraryCategory(LibraryFilter.SONGS, R.drawable.music_note, stringResource(R.string.filter_songs)),
        LibraryCategory(LibraryFilter.ALBUMS, R.drawable.album, stringResource(R.string.filter_albums)),
        LibraryCategory(LibraryFilter.ARTISTS, R.drawable.artist, stringResource(R.string.filter_artists)),
        LibraryCategory(LibraryFilter.PODCASTS, R.drawable.mic, stringResource(R.string.filter_podcasts)),
    )

    val mixViewModel: LibraryMixViewModel = hiltViewModel()
    val albums by mixViewModel.albums.collectAsStateWithLifecycle()
    val artists by mixViewModel.artists.collectAsStateWithLifecycle()
    val songs by mixViewModel.songs.collectAsStateWithLifecycle()
    val playlists by mixViewModel.playlists.collectAsStateWithLifecycle()
    val counts = mapOf(
        LibraryFilter.ALBUMS to albums.size,
        LibraryFilter.ARTISTS to artists.size,
        LibraryFilter.SONGS to songs.size,
        LibraryFilter.PLAYLISTS to playlists.size,
    )

    val filterContent = @Composable {
        if (filterType == LibraryFilter.LIBRARY) {
            LibraryCategoryGrid(
                categories = categories,
                onSelect = { filterType = it },
                counts = counts,
            )
        } else {
            LibrarySectionHeader(
                title = categories.firstOrNull { it.filter == filterType }?.label.orEmpty(),
                onClose = { filterType = LibraryFilter.LIBRARY },
                iconRes = categories.firstOrNull { it.filter == filterType }?.iconRes,
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (filterType) {
            LibraryFilter.LIBRARY -> LibraryMixScreen(navController, filterContent)
            LibraryFilter.PLAYLISTS -> LibraryPlaylistsScreen(navController, filterContent)
            LibraryFilter.SPOTIFY -> LibrarySpotifyScreen(navController, filterContent)
            LibraryFilter.SONGS -> LibrarySongsScreen(
                navController,
                { filterType = LibraryFilter.LIBRARY },
            )
            LibraryFilter.ALBUMS -> LibraryAlbumsScreen(
                navController,
                { filterType = LibraryFilter.LIBRARY },
            )
            LibraryFilter.ARTISTS -> LibraryArtistsScreen(
                navController,
                { filterType = LibraryFilter.LIBRARY },
            )
            LibraryFilter.PODCASTS -> LibraryPodcastsScreen(
                navController,
                { filterType = LibraryFilter.LIBRARY },
            )
        }
    }
}
