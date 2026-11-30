/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.support

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wavlin.music.LocalDatabase
import com.wavlin.music.LocalPlayerConnection
import com.wavlin.music.R
import com.wavlin.music.db.entities.LyricsEntity
import com.wavlin.music.db.entities.SongEntity
import com.wavlin.music.integration.lyrics.LyricsAutoSync
import com.wavlin.music.integration.lyrics.LyricsGrading
import com.wavlin.music.integration.lyrics.LyricsUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.math.abs
import kotlin.math.roundToInt

/** The slider and the typed value both stop here: 10 seconds either way, shown in ms. */
private const val MaxOffsetMs = 10_000

/** The slider snaps to this many ms, so a drag lands on clean numbers instead of 4137. */
private const val SliderStepMs = 10

/** What the - and + labels above the slider move the offset by. */
private const val NudgeMs = 50

/**
 * Shifts the current song's lyrics earlier (+) or later (-), in ms. Every change is saved to the
 * song right away, so the lyrics move while the sheet is still open and you can judge it by ear.
 * Auto offset works the number out by listening to the song (see [LyricsAutoSync]).
 */
@Composable
fun ShowOffsetDialog(
    songProvider: () -> SongEntity?,
    onDismiss: () -> Unit = {},
) {
    val database = LocalDatabase.current
    val playerConnection = LocalPlayerConnection.current
    val focusManager = LocalFocusManager.current
    val song = songProvider()
    val songId = song?.id

    var offset by rememberSaveable { mutableIntStateOf((song?.lyricsOffset ?: 0).coerceIn(-MaxOffsetMs, MaxOffsetMs)) }
    var draft by rememberSaveable { mutableStateOf(offset.toString()) }

    LaunchedEffect(songId) {
        song?.let {
            offset = it.lyricsOffset.coerceIn(-MaxOffsetMs, MaxOffsetMs)
            draft = offset.toString()
        }
    }

    LaunchedEffect(offset) {
        val current = songProvider() ?: return@LaunchedEffect
        if (current.lyricsOffset == offset) return@LaunchedEffect
        database.query { updateLyricsOffset(current.id, offset) }
    }

    // Moves that don't come from the keyboard also close it, so the box never shows a stale draft.
    fun setOffset(value: Int) {
        focusManager.clearFocus()
        offset = value.coerceIn(-MaxOffsetMs, MaxOffsetMs)
        draft = offset.toString()
    }

    // Auto offset needs lyrics timed by line or word: plain text has no timing to move.
    val lyricsFlow = remember(playerConnection) {
        playerConnection?.currentLyrics ?: MutableStateFlow<LyricsEntity?>(null)
    }
    val lyricsEntity by lyricsFlow.collectAsState()
    val timedLines = remember(lyricsEntity?.lyrics) {
        lyricsEntity?.lyrics
            ?.takeIf { it.isNotBlank() && it != LyricsEntity.LYRICS_NOT_FOUND }
            ?.takeIf { LyricsGrading.syncKind(it) >= LyricsGrading.SyncKind.LINE }
            ?.let(LyricsUtils::parseLyrics)
            ?.takeIf { it.isNotEmpty() }
    }
    val autoSync = remember(playerConnection) { playerConnection?.service?.lyricsAutoSync }
    val autoStateFlow = remember(autoSync) {
        autoSync?.state ?: MutableStateFlow<LyricsAutoSync.State?>(null)
    }
    val autoState by autoStateFlow.collectAsState()
    val autoHere = autoState?.takeIf { it.songId == songId }
    val autoRunning = autoHere is LyricsAutoSync.State.Listening || autoHere is LyricsAutoSync.State.Matching
    // the sync saves the offset itself; the slider and the box catch up with it
    LaunchedEffect(autoHere) {
        (autoHere as? LyricsAutoSync.State.Synced)?.let { setOffset(it.offsetMs) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        Text(
            text = stringResource(R.string.lyrics_offset),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )

        Spacer(modifier = Modifier.height(12.dp))

        OffsetValueBox(
            text = draft,
            onTextChange = { raw ->
                val cleaned = raw.filterIndexed { i, c -> c.isDigit() || (i == 0 && c == '-') }.take(6)
                draft = cleaned
                // "" and "-" are halfway through typing a number, so they change nothing yet.
                cleaned.toIntOrNull()?.let { parsed ->
                    offset = parsed.coerceIn(-MaxOffsetMs, MaxOffsetMs)
                    if (offset != parsed) draft = offset.toString()
                }
            },
            onFocusChange = { focused -> if (!focused) draft = offset.toString() },
        )

        Spacer(modifier = Modifier.height(36.dp))

        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth(),
        ) {
            NudgeLabel("-") { setOffset(offset - NudgeMs) }
            NudgeLabel("+") { setOffset(offset + NudgeMs) }
        }

        Spacer(modifier = Modifier.height(6.dp))

        OffsetTrack(offset = offset, onOffsetChange = ::setOffset)

        Spacer(modifier = Modifier.height(24.dp))

        AutoSyncStatus(
            state = autoHere,
            timed = timedLines != null,
            onUndo = { previous -> setOffset(previous) },
        )

        Spacer(modifier = Modifier.height(16.dp))

        FilledTonalButton(
            onClick = {
                val lines = timedLines
                if (lines != null) {
                    focusManager.clearFocus()
                    playerConnection?.service?.autoSyncLyrics(lines, offset)
                }
            },
            enabled = timedLines != null && !autoRunning && playerConnection != null,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                when (autoHere) {
                    is LyricsAutoSync.State.Listening ->
                        stringResource(R.string.lyrics_offset_listening, (autoHere.progress * 100).roundToInt())
                    is LyricsAutoSync.State.Matching -> stringResource(R.string.lyrics_offset_matching)
                    else -> stringResource(R.string.lyrics_offset_auto)
                },
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Button(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(stringResource(R.string.lyrics_offset_done))
        }
    }
}

/**
 * One or two lines over the auto offset button: what it can do here, what it's doing, or what it
 * found. A finished sync offers Undo, back to the offset from before it.
 */
@Composable
private fun AutoSyncStatus(state: LyricsAutoSync.State?, timed: Boolean, onUndo: (Int) -> Unit) {
    val text = when {
        !timed -> stringResource(R.string.lyrics_offset_needs_timed)
        state is LyricsAutoSync.State.Listening -> stringResource(R.string.lyrics_offset_status_listening)
        state is LyricsAutoSync.State.Matching -> stringResource(R.string.lyrics_offset_status_matching)
        state is LyricsAutoSync.State.Synced -> syncedText(state)
        state is LyricsAutoSync.State.Failed -> state.message
        else -> stringResource(R.string.lyrics_offset_status_idle)
    }
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodySmall,
    )
    if (state is LyricsAutoSync.State.Synced && state.previousOffsetMs != state.offsetMs) {
        TextButton(onClick = { onUndo(state.previousOffsetMs) }) {
            Text(stringResource(R.string.undo))
        }
    }
}

@Composable
private fun syncedText(state: LyricsAutoSync.State.Synced): String {
    val moved = state.offsetMs - state.previousOffsetMs
    val change = when {
        abs(moved) < 20 -> stringResource(R.string.lyrics_offset_already_in_time)
        moved > 0 -> stringResource(R.string.lyrics_offset_moved_earlier, moved)
        else -> stringResource(R.string.lyrics_offset_moved_later, -moved)
    }
    val guess = if (state.sure) "" else " " + stringResource(R.string.lyrics_offset_best_guess)
    val drift = state.driftMs?.let {
        " " + stringResource(R.string.lyrics_offset_drift, "%.1f".format(abs(it) / 1_000f))
    }.orEmpty()
    return change + guess + drift
}

/** The "0 ms" box. Tap it to type an exact number. */
@Composable
private fun OffsetValueBox(
    text: String,
    onTextChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 22.dp, vertical = 12.dp),
    ) {
        BasicTextField(
            value = text,
            onValueChange = onTextChange,
            singleLine = true,
            textStyle = TextStyle(
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 44.sp,
                fontWeight = FontWeight.Bold,
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.onSurface),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            // Sized to the digits, otherwise the box jumps around as numbers come and go.
            modifier = Modifier
                .width((text.length.coerceAtLeast(1) * 27 + 4).dp)
                .onFocusChanged { onFocusChange(it.isFocused) },
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "ms",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 6.dp),
        )
    }
}

@Composable
private fun NudgeLabel(symbol: String, onClick: () -> Unit) {
    Text(
        text = symbol,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
    )
}

/**
 * A thin bar, filled up to the current value, where the middle of the bar is 0. A Material slider
 * can't be this flat and always draws a handle, so this one is drawn by hand.
 */
@Composable
private fun OffsetTrack(offset: Int, onOffsetChange: (Int) -> Unit) {
    var widthPx by remember { mutableIntStateOf(0) }
    val fraction = ((offset + MaxOffsetMs) / (2f * MaxOffsetMs)).coerceIn(0f, 1f)

    fun valueAt(x: Float): Int {
        if (widthPx <= 0) return offset
        val raw = (x / widthPx).coerceIn(0f, 1f) * 2f * MaxOffsetMs - MaxOffsetMs
        return (raw / SliderStepMs).roundToInt() * SliderStepMs
    }

    // The touch area is taller than the bar so it is easy to grab with a thumb.
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = Modifier
            .fillMaxWidth()
            .height(36.dp)
            .onSizeChanged { widthPx = it.width }
            .pointerInput(Unit) { detectTapGestures { onOffsetChange(valueAt(it.x)) } }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onOffsetChange(valueAt(change.position.x))
                }
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.primary),
            )
        }
    }
}
