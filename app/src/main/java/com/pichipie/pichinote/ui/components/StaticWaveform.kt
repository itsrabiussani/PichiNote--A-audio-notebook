package com.pichipie.pichinote.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pichipie.pichinote.ui.theme.WaveformActive
import com.pichipie.pichinote.ui.theme.WaveformInactive

/**
 * Static waveform display (no animation) for the detail screen.
 * Renders pre-recorded amplitude data as a bar chart.
 *
 * @param waveformData comma-separated float values (0.0–1.0) stored in [Recording.waveformData]
 * @param playbackFraction the fraction of the recording that has been played (0.0–1.0),
 *                         used to color the played portion differently.
 */
@Composable
fun StaticWaveform(
    waveformData: String?,
    playbackFraction: Float = 0f,
    activeColor: Color = WaveformActive,
    inactiveColor: Color = WaveformInactive,
    modifier: Modifier = Modifier
        .fillMaxWidth()
        .height(64.dp)
) {
    val amplitudes = remember(waveformData) {
        waveformData
            ?.split(",")
            ?.mapNotNull { it.trim().toFloatOrNull()?.coerceIn(0f, 1f) }
            ?: listOf(0.5f)
    }

    Canvas(modifier = modifier) {
        val count = amplitudes.size.coerceAtLeast(1)
        val barWidth = size.width / count
        val halfH = size.height / 2f
        val maxBarH = halfH * 0.9f
        val playedUpTo = (playbackFraction * count).toInt()

        amplitudes.forEachIndexed { i, amp ->
            val barH = (amp * maxBarH).coerceAtLeast(2f)
            val x = i * barWidth + barWidth / 2f
            val color = if (i < playedUpTo) activeColor else inactiveColor.copy(alpha = 0.5f)
            drawLine(
                color = color,
                start = Offset(x, halfH - barH),
                end   = Offset(x, halfH + barH),
                strokeWidth = (barWidth * 0.6f).coerceAtLeast(1f)
            )
        }
    }
}
