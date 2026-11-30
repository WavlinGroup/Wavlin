/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.integration.lyrics

import android.content.Context
import android.util.LruCache
import com.wavlin.music.core.config.LyricsProviderOrderKey
import com.wavlin.music.db.entities.LyricsEntity.Companion.LYRICS_NOT_FOUND
import com.wavlin.music.models.MediaMetadata
import com.wavlin.music.core.util.NetworkConnectivityObserver
import com.wavlin.music.core.util.dataStore
import com.wavlin.music.core.util.reportException
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import javax.inject.Inject

private const val MAX_LYRICS_FETCH_MS = 25000L
private const val PER_PROVIDER_TIMEOUT_MS = 8000L
private const val PROVIDER_NONE = ""

class LyricsHelper
@Inject
constructor(
    @ApplicationContext private val context: Context,
    private val networkConnectivity: NetworkConnectivityObserver,
) {
    val preferred =
        context.dataStore.data
            .map { preferences ->
                resolveLyricsProviders(preferences)
            }.distinctUntilChanged()

    private val cache = LruCache<String, List<LyricsResult>>(MAX_CACHE_SIZE)
    private val bestCache = LruCache<String, LyricsWithProvider>(MAX_CACHE_SIZE * 8)
    private var currentLyricsJob: Job? = null

    /** [forceRefresh] skips the remembered pick, so "refetch lyrics" is not handed back the result it is discarding. */
    suspend fun getLyrics(mediaMetadata: MediaMetadata, forceRefresh: Boolean = false): LyricsWithProvider {
        currentLyricsJob?.cancel()

        if (forceRefresh) bestCache.remove(mediaMetadata.id) else bestCache.get(mediaMetadata.id)?.let { return it }

        val orderedProviders = context.dataStore.data
            .map { preferences -> resolveLyricsProviders(preferences) }
            .first()

        val isNetworkAvailable = try {
            networkConnectivity.isCurrentlyConnected()
        } catch (e: Exception) {
            true
        }

        if (!isNetworkAvailable) {
            return LyricsWithProvider(LYRICS_NOT_FOUND, PROVIDER_NONE)
        }

        val result = withTimeoutOrNull(MAX_LYRICS_FETCH_MS) {
            val cleanedTitle = LyricsUtils.cleanTitleForSearch(mediaMetadata.title)
            val artists = mediaMetadata.artists.joinToString { it.name }
            val enabledProviders = orderedProviders.filter { it.isEnabled(context) }

            Timber.tag("LyricsHelper").d("Asking all at once for: $cleanedTitle by $artists")
            Timber.tag("LyricsHelper").d("Enabled providers in order: ${enabledProviders.joinToString { it.name }}")

            // Every provider is asked at once and each answer is graded, because the first answer
            // is often a translation, a different song or plain text while a better one is still coming.
            val candidates = coroutineScope {
                enabledProviders.mapIndexed { order, provider ->
                    async(Dispatchers.IO) { fetchCandidate(provider, order, mediaMetadata, cleanedTitle, artists) }
                }.awaitAll().filterNotNull()
            }

            val metadataText = listOfNotNull(mediaMetadata.title, artists, mediaMetadata.album?.title).joinToString(" ")
            val best = withContext(Dispatchers.Default) {
                LyricsGrading.pickBest(metadataText, candidates, enabledProviders.size)
            }
            if (best == null) {
                Timber.tag("LyricsHelper").w("No lyrics found after checking all providers")
                LyricsWithProvider(LYRICS_NOT_FOUND, PROVIDER_NONE)
            } else {
                Timber.tag("LyricsHelper").i("Picked ${best.providerName} (${best.sync}) out of ${candidates.size} candidates")
                LyricsWithProvider(best.lyrics, best.providerName).also { bestCache.put(mediaMetadata.id, it) }
            }
        }

        return result ?: LyricsWithProvider(LYRICS_NOT_FOUND, PROVIDER_NONE)
    }

    private suspend fun fetchCandidate(
        provider: LyricsProvider,
        order: Int,
        mediaMetadata: MediaMetadata,
        cleanedTitle: String,
        artists: String,
    ): LyricsCandidate? {
        val providerResult = try {
            withTimeoutOrNull(PER_PROVIDER_TIMEOUT_MS) {
                provider.getLyrics(context, mediaMetadata.id, cleanedTitle, artists, mediaMetadata.duration, mediaMetadata.album?.title)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.tag("LyricsHelper").w("${provider.name} threw: ${e.message}")
            return null
        }
        val lyrics = providerResult?.getOrNull()
        if (lyrics == null) {
            Timber.tag("LyricsHelper").w("${provider.name} failed: ${providerResult?.exceptionOrNull()?.message ?: "timeout"}")
            return null
        }
        if (lyrics.isBlank() || lyrics == LYRICS_NOT_FOUND) return null
        return LyricsGrading.grade(provider.name, LyricsUtils.filterLyricsCreditLines(lyrics), order)
    }

    suspend fun getAllLyrics(
        mediaId: String,
        songTitle: String,
        songArtists: String,
        duration: Int,
        album: String? = null,
        callback: (LyricsResult) -> Unit,
    ) {
        currentLyricsJob?.cancel()

        val cacheKey = "$songArtists-$songTitle".replace(" ", "")
        cache.get(cacheKey)?.let { results ->
            results.forEach { callback(it) }
            return
        }

        val isNetworkAvailable = try {
            networkConnectivity.isCurrentlyConnected()
        } catch (e: Exception) {
            true
        }

        if (!isNetworkAvailable) return

        val allResult = mutableListOf<LyricsResult>()
        currentLyricsJob = CoroutineScope(SupervisorJob()).launch {
            val cleanedTitle = LyricsUtils.cleanTitleForSearch(songTitle)
            val allProviders = context.dataStore.data
                .map { preferences -> resolveLyricsProviders(preferences) }
                .first()
            val enabledProviders = allProviders.filter { it.isEnabled(context) }

            val otherProviders = enabledProviders.filter { it.name != "LyricsPlus" }
            val lyricsPlusProvider = enabledProviders.find { it.name == "LyricsPlus" }

            val callbackMutex = Any()

            val otherJobs = otherProviders.map { provider ->
                launch {
                    try {
                        provider.getAllLyrics(context, mediaId, cleanedTitle, songArtists, duration, album) { lyrics ->
                            val filteredLyrics = LyricsUtils.filterLyricsCreditLines(lyrics)
                            val result = LyricsResult(provider.name, filteredLyrics)
                            synchronized(callbackMutex) {
                                allResult += result
                                callback(result)
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        reportException(e)
                    }
                }
            }
            otherJobs.forEach { it.join() }

            val otherLyricsCount = allResult.count { it.providerName != "LyricsPlus" }
            if (lyricsPlusProvider != null && otherLyricsCount <= 2) {
                launch {
                    try {
                        lyricsPlusProvider.getAllLyrics(context, mediaId, cleanedTitle, songArtists, duration, album) { lyrics ->
                            val filteredLyrics = LyricsUtils.filterLyricsCreditLines(lyrics)
                            val result = LyricsResult(lyricsPlusProvider.name, filteredLyrics)
                            synchronized(callbackMutex) {
                                allResult += result
                                callback(result)
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        reportException(e)
                    }
                }.join()
            }

            cache.put(cacheKey, allResult)
        }

        currentLyricsJob?.join()
    }

    private fun resolveLyricsProviders(preferences: androidx.datastore.preferences.core.Preferences): List<LyricsProvider> {
        val providerOrder = preferences[LyricsProviderOrderKey].orEmpty()
        if (providerOrder.isNotBlank()) {
            return LyricsProviderRegistry.getOrderedProviders(providerOrder)
        }

        return LyricsProviderRegistry.getDefaultProviderOrder()
            .mapNotNull { LyricsProviderRegistry.getProviderByName(it) }
    }

    companion object {
        private const val MAX_CACHE_SIZE = 3
    }
}

data class LyricsResult(
    val providerName: String,
    val lyrics: String,
)

data class LyricsWithProvider(
    val lyrics: String,
    val provider: String,
)
