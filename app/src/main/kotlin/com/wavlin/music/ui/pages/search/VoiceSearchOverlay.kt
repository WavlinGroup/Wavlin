/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.pages.search

import androidx.annotation.StringRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.wavlin.music.R
import com.wavlin.music.ui.state.VoiceSearchFailure
import com.wavlin.music.ui.state.VoiceSearchState

/** Shows what voice search is doing: listening with the words so far, searching, or why it stopped. */
@Composable
fun VoiceSearchOverlay(
    state: VoiceSearchState,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (state is VoiceSearchState.Idle || state is VoiceSearchState.Found) return

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(36.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier.padding(horizontal = 28.dp).fillMaxWidth(),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
            ) {
                MicPulse(level = (state as? VoiceSearchState.Listening)?.level ?: 0f)
                Spacer(Modifier.height(20.dp))
                Text(
                    text = stringResource(state.titleRes()),
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                )
                val body = state.body()
                Spacer(Modifier.height(8.dp))
                Text(
                    text = body ?: stringResource(R.string.voice_search_hint),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (body == null) 0.7f else 1f),
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                    if (state is VoiceSearchState.Failed && state.reason.canRetry()) {
                        Button(onClick = onRetry) { Text(stringResource(R.string.try_again)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun MicPulse(level: Float) {
    val scale by animateFloatAsState(
        targetValue = 1f + level * 0.5f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "voiceLevel",
    )
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(104.dp)) {
        Box(
            Modifier
                .size(72.dp)
                .scale(scale)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f), CircleShape),
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(64.dp).background(MaterialTheme.colorScheme.primary, CircleShape),
        ) {
            Icon(
                painter = painterResource(R.drawable.mic),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(30.dp),
            )
        }
    }
}

@StringRes
private fun VoiceSearchState.titleRes(): Int =
    when (this) {
        is VoiceSearchState.Searching -> R.string.voice_search_searching
        is VoiceSearchState.Speaking -> R.string.voice_search_found
        is VoiceSearchState.Failed -> reason.messageRes()
        else -> R.string.voice_search_listening
    }

/** The words heard or searched, or null when there are none to show yet. */
private fun VoiceSearchState.body(): String? =
    when (this) {
        is VoiceSearchState.Listening -> transcript.takeIf { it.isNotBlank() }
        is VoiceSearchState.Searching -> query
        is VoiceSearchState.Speaking -> song.title
        is VoiceSearchState.Failed -> heard.takeIf { it.isNotBlank() }
        else -> null
    }

@StringRes
internal fun VoiceSearchFailure.messageRes(): Int =
    when (this) {
        VoiceSearchFailure.Unavailable -> R.string.voice_search_unavailable
        VoiceSearchFailure.Permission -> R.string.voice_search_permission
        VoiceSearchFailure.NoSpeech -> R.string.voice_search_no_speech
        VoiceSearchFailure.Network -> R.string.voice_search_network
        VoiceSearchFailure.NoResult -> R.string.voice_search_no_result
        VoiceSearchFailure.Generic -> R.string.voice_search_failed
    }

internal fun VoiceSearchFailure.canRetry(): Boolean = this != VoiceSearchFailure.Unavailable && this != VoiceSearchFailure.Permission
