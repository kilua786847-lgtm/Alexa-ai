package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import kotlin.math.sin

@Composable
fun VoiceWaveformVisualizer(
    isListening: Boolean,
    isSpeaking: Boolean,
    audioLevel: Float, // 0.0 to 1.0
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "waveform_anim")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
    ) {
        val width = size.width
        val height = size.height
        val centerY = height / 2f
        val barCount = 28
        val spacing = width / barCount
        val barWidth = spacing * 0.55f

        val effectiveLevel = when {
            isListening -> audioLevel.coerceIn(0.12f, 1f)
            isSpeaking -> (audioLevel * 0.9f).coerceIn(0.18f, 0.95f)
            else -> 0.08f
        }

        val brush = Brush.horizontalGradient(
            colors = listOf(
                NeonCyan.copy(alpha = 0.5f),
                NeonCyan,
                NeonViolet,
                NeonMagenta,
                NeonCyan
            )
        )

        for (i in 0 until barCount) {
            val normalizedX = i.toFloat() / barCount
            // Bell curve window so the center bars are taller
            val window = sin(normalizedX * Math.PI).toFloat()

            // Dynamic oscillating height factor
            val wave = (sin(normalizedX * 4 * Math.PI + phase).toFloat() + 1f) / 2f
            val dynamicScale = (0.35f + 0.65f * wave)

            val barHeight = (height * 0.9f * effectiveLevel * window * dynamicScale).coerceAtLeast(4.dp.toPx())
            val x = i * spacing + (spacing - barWidth) / 2f
            val top = centerY - barHeight / 2f

            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
