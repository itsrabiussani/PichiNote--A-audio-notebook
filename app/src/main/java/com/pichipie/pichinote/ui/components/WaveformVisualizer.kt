package com.pichipie.pichinote.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pichipie.pichinote.ui.theme.WaveformActive
import com.pichipie.pichinote.ui.theme.WaveformInactive
import kotlin.math.abs
import kotlin.math.sin

/**
 * Animated live waveform visualizer.
 *
 * [amplitudes] is a sliding window of normalized amplitude values (0f–1f).
 * When amplitudes is empty, draws a flat idle line.
 */
@Composable
fun WaveformVisualizer(
    amplitudes: List<Float>,
    modifier: Modifier = Modifier,
    activeColor: Color = WaveformActive,
    inactiveColor: Color = WaveformInactive,
    barWidth: Dp = 3.dp,
    barSpacing: Dp = 2.dp,
    isRecording: Boolean = false
) {
    // Breathing animation when no amplitudes are provided (idle state)
    val infiniteTransition = rememberInfiniteTransition(label = "waveform_idle")
    val idlePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing)
        ),
        label = "idle_phase"
    )

    Canvas(modifier = modifier) {
        val totalWidth = size.width
        val totalHeight = size.height
        val centerY = totalHeight / 2f
        val barPx = barWidth.toPx()
        val spacePx = barSpacing.toPx()
        val slotWidth = barPx + spacePx
        val maxBars = (totalWidth / slotWidth).toInt().coerceAtLeast(1)

        if (amplitudes.isEmpty()) {
            // Draw idle breathing wave
            val bars = maxBars
            repeat(bars) { i ->
                val fraction = i.toFloat() / bars
                val phase = fraction * 4 * Math.PI.toFloat() + idlePhase
                val height = if (isRecording) {
                    (sin(phase) * 0.3f + 0.1f).coerceAtLeast(0.04f) * totalHeight
                } else {
                    4.dp.toPx()
                }
                val x = i * slotWidth + barPx / 2
                val color = if (isRecording) activeColor.copy(alpha = 0.6f) else inactiveColor.copy(alpha = 0.4f)
                drawLine(
                    color = color,
                    start = Offset(x, centerY - height / 2),
                    end = Offset(x, centerY + height / 2),
                    strokeWidth = barPx,
                    cap = StrokeCap.Round
                )
            }
        } else {
            // Draw actual amplitude bars
            val displayData = if (amplitudes.size > maxBars) {
                amplitudes.takeLast(maxBars)
            } else {
                amplitudes
            }
            displayData.forEachIndexed { i, amp ->
                val height = (amp * totalHeight * 0.9f).coerceAtLeast(4.dp.toPx())
                val x = i * slotWidth + barPx / 2
                val alpha = 0.4f + amp * 0.6f
                drawLine(
                    color = activeColor.copy(alpha = alpha),
                    start = Offset(x, centerY - height / 2),
                    end = Offset(x, centerY + height / 2),
                    strokeWidth = barPx,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

/** Static waveform from serialized amplitude data (for playback/detail view). */
@Composable
fun StaticWaveform(
    waveformData: String?,
    playbackProgress: Float = 0f,  // 0.0 to 1.0
    modifier: Modifier = Modifier,
    playedColor: Color = WaveformActive,
    unplayedColor: Color = WaveformInactive,
    barWidth: Dp = 3.dp,
    barSpacing: Dp = 2.dp,
    onSeek: ((fraction: Float) -> Unit)? = null
) {
    val amplitudes = remember(waveformData) {
        waveformData?.split(",")?.mapNotNull { it.trim().toFloatOrNull() } ?: emptyList()
    }

    val seekModifier = if (onSeek != null) {
        modifier.pointerInput(Unit) {
            detectTapGestures { offset ->
                val fraction = (offset.x / size.width).coerceIn(0f, 1f)
                onSeek(fraction)
            }
        }.pointerInput(Unit) {
            detectDragGestures { change, _ ->
                val fraction = (change.position.x / size.width).coerceIn(0f, 1f)
                onSeek(fraction)
            }
        }
    } else modifier

    Canvas(modifier = seekModifier) {
        val totalWidth = size.width
        val totalHeight = size.height
        val centerY = totalHeight / 2f
        val barPx = barWidth.toPx()
        val spacePx = barSpacing.toPx()
        val slotWidth = barPx + spacePx
        val maxBars = (totalWidth / slotWidth).toInt().coerceAtLeast(1)

        val playedBars = (maxBars * playbackProgress).toInt()

        if (amplitudes.isEmpty()) {
            // Draw uniform bars as placeholder
            repeat(maxBars) { i ->
                val height = 4.dp.toPx() + abs(sin(i * 0.5f)) * totalHeight * 0.3f
                val x = i * slotWidth + barPx / 2
                val color = if (i < playedBars) playedColor else unplayedColor
                drawLine(
                    color = color,
                    start = Offset(x, centerY - height / 2),
                    end = Offset(x, centerY + height / 2),
                    strokeWidth = barPx,
                    cap = StrokeCap.Round
                )
            }
        } else {
            val step = amplitudes.size.toFloat() / maxBars
            repeat(maxBars) { i ->
                val idx = (i * step).toInt().coerceIn(0, amplitudes.lastIndex)
                val amp = amplitudes[idx]
                val height = (amp * totalHeight * 0.9f).coerceAtLeast(4.dp.toPx())
                val x = i * slotWidth + barPx / 2
                val color = if (i < playedBars) playedColor else unplayedColor.copy(alpha = 0.5f)
                drawLine(
                    color = color,
                    start = Offset(x, centerY - height / 2),
                    end = Offset(x, centerY + height / 2),
                    strokeWidth = barPx,
                    cap = StrokeCap.Round
                )
            }
        }

        // Playhead line
        if (onSeek != null) {
            val playheadX = (totalWidth * playbackProgress).coerceIn(0f, totalWidth)
            drawLine(
                color = playedColor,
                start = Offset(playheadX, 0f),
                end   = Offset(playheadX, totalHeight),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

