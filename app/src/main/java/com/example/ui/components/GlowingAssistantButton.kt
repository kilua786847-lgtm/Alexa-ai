package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicNone
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextDark

@Composable
fun GlowingAssistantButton(
    isListening: Boolean,
    isSpeaking: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse_anim")

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Box(
        modifier = modifier.size(88.dp),
        contentAlignment = Alignment.Center
    ) {
        // Outer glowing pulse ring when active
        if (isListening || isSpeaking) {
            val ringColor = if (isListening) NeonCyan else NeonMagenta
            Box(
                modifier = Modifier
                    .size(76.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(ringColor.copy(alpha = pulseAlpha))
            )
        }

        // Inner glowing core button
        val gradient = if (isListening) {
            Brush.linearGradient(listOf(NeonCyan, NeonViolet))
        } else if (isSpeaking) {
            Brush.linearGradient(listOf(NeonMagenta, NeonViolet))
        } else {
            Brush.linearGradient(listOf(NeonCyan, NeonCyan.copy(alpha = 0.8f)))
        }

        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(gradient)
                .border(2.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                .testTag("alexa_mic_button")
                .clickable(onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            val icon = when {
                isSpeaking -> Icons.Filled.Stop
                isListening -> Icons.Filled.Mic
                else -> Icons.Filled.MicNone
            }

            Icon(
                imageVector = icon,
                contentDescription = if (isListening) "Listening" else if (isSpeaking) "Stop Speaking" else "Tap to Speak to Alexa",
                tint = TextDark,
                modifier = Modifier.size(34.dp)
            )
        }
    }
}
