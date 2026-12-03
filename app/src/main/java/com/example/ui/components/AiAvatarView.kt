package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

enum class AvatarState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING
}

@Composable
fun AiAvatarView(
    state: AvatarState,
    audioLevel: Float,       // 0f to 1f from microphone
    speechAmplitude: Float,  // 0f to 1f from TTS
    onAvatarClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "avatar_anim")

    // 1. Idle breathing float
    val breathOffset by infiniteTransition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath"
    )

    // 2. Halo rotation
    val haloRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "halo_rotation"
    )

    // 3. Counter rotation for inner ring
    val innerRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "inner_rotation"
    )

    // 4. Thinking sparkles & pulse
    val thinkingPulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "thinking_pulse"
    )

    // 5. Eye Blinking state
    var isBlinking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3200 + (0..1800).random().toLong())
            isBlinking = true
            delay(130)
            isBlinking = false
        }
    }

    // Outer glow color depending on avatar state
    val stateColor = when (state) {
        AvatarState.IDLE -> NeonCyan
        AvatarState.LISTENING -> NeonCyan
        AvatarState.THINKING -> NeonViolet
        AvatarState.SPEAKING -> NeonMagenta
    }

    Box(
        modifier = modifier
            .size(240.dp)
            .clickable(onClick = onAvatarClick),
        contentAlignment = Alignment.Center
    ) {
        // Background Holographic Orbit Rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.width / 2f - 16.dp.toPx()

            // State-based dynamic sonic rings
            when (state) {
                AvatarState.LISTENING -> {
                    val expand = (audioLevel * 18.dp.toPx())
                    drawCircle(
                        color = NeonCyan.copy(alpha = 0.45f),
                        radius = baseRadius + expand + 8.dp.toPx(),
                        style = Stroke(width = 3.dp.toPx())
                    )
                    drawCircle(
                        color = NeonCyan.copy(alpha = 0.25f),
                        radius = baseRadius + expand + 16.dp.toPx(),
                        style = Stroke(width = 1.5f.dp.toPx())
                    )
                }
                AvatarState.SPEAKING -> {
                    val expand = (speechAmplitude * 16.dp.toPx())
                    drawCircle(
                        color = NeonMagenta.copy(alpha = 0.5f),
                        radius = baseRadius + expand + 6.dp.toPx(),
                        style = Stroke(width = 3.dp.toPx())
                    )
                    drawCircle(
                        color = NeonViolet.copy(alpha = 0.3f),
                        radius = baseRadius + expand + 14.dp.toPx(),
                        style = Stroke(width = 1.5f.dp.toPx())
                    )
                }
                AvatarState.THINKING -> {
                    val count = 8
                    for (i in 0 until count) {
                        val angle = Math.toRadians((haloRotation + (i * 360f / count)).toDouble())
                        val rad = baseRadius + 10.dp.toPx() * thinkingPulse
                        val x = (center.x + rad * cos(angle)).toFloat()
                        val y = (center.y + rad * sin(angle)).toFloat()
                        drawCircle(
                            color = if (i % 2 == 0) NeonViolet else NeonCyan,
                            radius = 3.5f.dp.toPx(),
                            center = Offset(x, y)
                        )
                    }
                }
                AvatarState.IDLE -> {
                    drawCircle(
                        color = NeonCyan.copy(alpha = 0.2f),
                        radius = baseRadius + 4.dp.toPx(),
                        style = Stroke(width = 1.5f.dp.toPx())
                    )
                }
            }

            // Outer dashed sci-fi cyber ring
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        stateColor.copy(alpha = 0.1f),
                        stateColor,
                        stateColor.copy(alpha = 0.2f),
                        stateColor
                    )
                ),
                radius = baseRadius + 2.dp.toPx(),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // Avatar Image with Breathing Offset & Round Clip
        Box(
            modifier = Modifier
                .size(190.dp)
                .offset(y = breathOffset.dp)
                .clip(CircleShape)
                .border(
                    width = 2.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(stateColor, stateColor.copy(alpha = 0.3f), stateColor)
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_alexa_avatar),
                contentDescription = "ALEXA AI 3D Avatar",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Dynamic Face Overlays (Eye Blink & Lip-Sync Mouth Movements)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // 1. Eye Blinking Layer:
                // Eyes are located around y ~ 0.46 * height, x ~ 0.38 and 0.62
                if (isBlinking) {
                    val eyeY = h * 0.465f
                    val leftEyeX = w * 0.38f
                    val rightEyeX = w * 0.62f
                    val eyeWidth = w * 0.085f

                    // Soft natural eyelid sweep
                    drawLine(
                        color = Color(0xFF1B2338),
                        start = Offset(leftEyeX - eyeWidth, eyeY),
                        end = Offset(leftEyeX + eyeWidth, eyeY),
                        strokeWidth = 5.dp.toPx()
                    )
                    drawLine(
                        color = Color(0xFF1B2338),
                        start = Offset(rightEyeX - eyeWidth, eyeY),
                        end = Offset(rightEyeX + eyeWidth, eyeY),
                        strokeWidth = 5.dp.toPx()
                    )
                }

                // 2. Lip-Sync Speaking Layer:
                // Mouth is located around y ~ 0.64 * height, x ~ 0.5 * width
                if (state == AvatarState.SPEAKING && speechAmplitude > 0.08f) {
                    val mouthY = h * 0.642f
                    val mouthX = w * 0.50f
                    val mouthWidth = (w * 0.11f) + (speechAmplitude * 6.dp.toPx())
                    val mouthHeight = (speechAmplitude * 9.dp.toPx()).coerceAtLeast(2.dp.toPx())

                    // Expressive natural animated lips aperture
                    drawOval(
                        color = Color(0xFFE26D85).copy(alpha = 0.85f),
                        topLeft = Offset(mouthX - mouthWidth / 2f, mouthY - mouthHeight / 2f),
                        size = androidx.compose.ui.geometry.Size(mouthWidth, mouthHeight)
                    )
                    // Inner soft mouth opening shadow
                    drawOval(
                        color = Color(0xFF4A1020).copy(alpha = 0.9f),
                        topLeft = Offset(mouthX - (mouthWidth * 0.7f) / 2f, mouthY - (mouthHeight * 0.65f) / 2f),
                        size = androidx.compose.ui.geometry.Size(mouthWidth * 0.7f, mouthHeight * 0.65f)
                    )
                }
            }
        }
    }
}
