/**
 * Wavlin Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.wavlin.music.ui.island

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wavlin.music.R
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** Room under the camera for the earbuds card. The window is this much taller than the pill. */
internal val EarbudsBodyHeight = 92.dp

/** Headsets report the battery a moment after they connect, so it is asked for a few times. */
private const val BatteryTries = 8
private const val BatteryRetryMs = 600L

private val BatteryGreen = Color(0xFF30D158)
private val BatteryRed = Color(0xFFFF453A)

private val AudioDeviceInfo.isBluetoothOutput: Boolean
    get() = isSink && (type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP || type == AudioDeviceInfo.TYPE_BLE_HEADSET)

/**
 * Emits the name of a Bluetooth audio output when one connects, and null when it goes away.
 * Devices already connected when collection starts are not reported. Needs no permission.
 */
internal fun earbudsConnections(context: Context): Flow<String?> =
    callbackFlow {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val connected = mutableMapOf<Int, String>()
        audio
            .getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .filter { it.isBluetoothOutput }
            .forEach { connected[it.id] = it.productName.toString() }
        val callback =
            object : AudioDeviceCallback() {
                override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) {
                    added.filter { it.isBluetoothOutput && it.id !in connected }.forEach { device ->
                        val name = device.productName.toString()
                        // One headset can appear as two outputs; report it once.
                        val known = name in connected.values
                        connected[device.id] = name
                        if (!known) trySend(name)
                    }
                }

                override fun onAudioDevicesRemoved(removed: Array<out AudioDeviceInfo>) {
                    removed.forEach { device ->
                        val name = connected.remove(device.id) ?: return@forEach
                        if (name !in connected.values) trySend(null)
                    }
                }
            }
        audio.registerAudioDeviceCallback(callback, Handler(Looper.getMainLooper()))
        awaitClose { audio.unregisterAudioDeviceCallback(callback) }
    }

/**
 * Battery percent of the paired device called [name], or null when it is not known.
 * Android has no public call for this, so it goes through the hidden getBatteryLevel method,
 * which a phone may block and a headset may not report.
 */
@SuppressLint("MissingPermission", "DiscouragedPrivateApi")
private fun earbudsBattery(
    context: Context,
    name: String,
): Int? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        context.checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
    ) {
        return null
    }
    return runCatching {
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
        val device =
            adapter?.bondedDevices?.firstOrNull {
                it.name == name || (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && it.alias == name)
            } ?: return null
        val level = BluetoothDevice::class.java.getMethod("getBatteryLevel").invoke(device) as? Int
        level?.takeIf { it in 0..100 }
    }.getOrNull()
}

/** The card that drops from the camera when earbuds connect: picture, name and battery ring. */
@Composable
internal fun EarbudsIsland(
    layout: IslandLayout,
    name: String,
    open: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val battery by produceState<Int?>(null, name) {
        repeat(BatteryTries) {
            value = earbudsBattery(context, name) ?: value
            delay(BatteryRetryMs)
        }
    }

    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    val shown = appeared && open

    val settle = spring<androidx.compose.ui.unit.Dp>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    val width by animateDpAsState(if (shown) layout.expandedWidth else layout.compactWidth, settle, label = "earbudsWidth")
    val height by animateDpAsState(
        if (shown) layout.compactHeight + EarbudsBodyHeight else layout.compactHeight,
        settle,
        label = "earbudsHeight",
    )
    val corner by animateDpAsState(if (shown) 30.dp else layout.compactHeight / 2, settle, label = "earbudsCorner")
    val contentAlpha by animateFloatAsState(if (shown) 1f else 0f, tween(if (shown) 320 else 120), label = "earbudsAlpha")
    val topCorner = if (layout.notch) 0.dp else layout.compactHeight / 2
    val shape = RoundedCornerShape(topStart = topCorner, topEnd = topCorner, bottomEnd = corner, bottomStart = corner)

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(
            contentAlignment = Alignment.BottomCenter,
            modifier =
                Modifier
                    .width(width)
                    .height(height)
                    .islandSurface(Color.White, shape)
                    .clickable(onClick = onDismiss),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                    Modifier
                        .requiredWidth(layout.expandedWidth)
                        .height(EarbudsBodyHeight)
                        .graphicsLayer { alpha = contentAlpha }
                        .padding(start = 18.dp, end = 20.dp, bottom = 8.dp),
            ) {
                FloatingEarbuds(Modifier.size(64.dp))
                Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text(
                        text = name,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(R.string.dynamic_island_earbuds_connected),
                        color = Color.White.copy(alpha = 0.65f),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                    )
                }
                battery?.let { BatteryRing(it) }
            }
        }
    }
}

@Composable
private fun BatteryRing(percent: Int) {
    var started by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { started = true }
    val filled by animateFloatAsState(
        if (started) percent / 100f else 0f,
        tween(900, easing = FastOutSlowInEasing),
        label = "earbudsBattery",
    )
    val color = if (percent <= 20) BatteryRed else BatteryGreen
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 3.5.dp.toPx()
            val topLeft = Offset(stroke / 2, stroke / 2)
            val arc = Size(size.width - stroke, size.height - stroke)
            drawArc(Color.White.copy(alpha = 0.18f), 0f, 360f, useCenter = false, topLeft = topLeft, size = arc, style = Stroke(stroke))
            drawArc(
                color = color,
                startAngle = -90f,
                sweepAngle = 360f * filled,
                useCenter = false,
                topLeft = topLeft,
                size = arc,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        Text(text = "$percent", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

/** A pair of earbuds that bob and lean in turn, so a still drawing reads like a short clip. */
@Composable
private fun FloatingEarbuds(modifier: Modifier = Modifier) {
    val motion = rememberInfiniteTransition(label = "earbuds")
    val phase by motion.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "earbudsPhase",
    )
    Canvas(modifier) {
        val lift = size.height * 0.06f * phase
        earbud(Offset(size.width * 0.30f, size.height * 0.40f + lift), lean = 14f + 6f * phase)
        earbud(Offset(size.width * 0.70f, size.height * 0.44f - lift), lean = -14f + 6f * phase)
    }
}

private fun DrawScope.earbud(
    head: Offset,
    lean: Float,
) {
    val radius = size.width * 0.17f
    val shade = Brush.linearGradient(listOf(Color.White, Color(0xFFB9BDC6)), head - Offset(radius, radius), head + Offset(radius, radius * 3))
    rotate(degrees = lean, pivot = head) {
        val stem = Size(radius * 0.8f, radius * 2.6f)
        drawRoundRect(
            brush = shade,
            topLeft = Offset(head.x - stem.width / 2, head.y),
            size = stem,
            cornerRadius = CornerRadius(stem.width / 2),
        )
        drawCircle(brush = shade, radius = radius, center = head)
        drawOval(
            color = Color(0xFF2B2D31),
            topLeft = Offset(head.x - radius * 0.45f, head.y - radius * 0.6f),
            size = Size(radius * 0.9f, radius * 0.5f),
        )
    }
}
