package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AiAvatarView
import com.example.ui.components.AvatarState
import com.example.ui.components.GlowingAssistantButton
import com.example.ui.components.VoiceWaveformVisualizer
import com.example.ui.theme.CyberBackground
import com.example.ui.theme.CyberCardBorder
import com.example.ui.theme.CyberSurface
import com.example.ui.theme.CyberSurfaceVariant
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextMutedSecondary
import com.example.ui.theme.TextWhitePrimary
import com.example.ui.viewmodel.AlexaViewModel
import com.example.ui.viewmodel.ScreenTab

@Composable
fun HomeScreen(
    viewModel: AlexaViewModel,
    modifier: Modifier = Modifier
) {
    val avatarState by viewModel.avatarState.collectAsState()
    val isListening by viewModel.speechRecognizer.isListening.collectAsState()
    val isSpeaking by viewModel.textToSpeech.isSpeaking.collectAsState()
    val audioRms by viewModel.speechRecognizer.audioRms.collectAsState()
    val speechAmplitude by viewModel.textToSpeech.speechAmplitude.collectAsState()
    val currentPrompt by viewModel.currentPrompt.collectAsState()
    val currentResponse by viewModel.currentResponse.collectAsState()
    val actionFeedback by viewModel.actionFeedback.collectAsState()
    val suggestions by viewModel.suggestions.collectAsState()
    val selectedLang by viewModel.selectedLanguage.collectAsState()
    val isFlashlightOn by viewModel.automationEngine.isFlashlightOn.collectAsState()

    var textInput by remember { mutableStateOf("") }
    var showTextInput by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBackground)
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top Futuristic Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Status Pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(CyberSurfaceVariant)
                    .border(1.dp, CyberCardBorder, RoundedCornerShape(20.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val statusDotColor = when (avatarState) {
                    AvatarState.IDLE -> NeonEmerald
                    AvatarState.LISTENING -> NeonCyan
                    AvatarState.THINKING -> NeonViolet
                    AvatarState.SPEAKING -> NeonMagenta
                }
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(statusDotColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                val statusText = when (avatarState) {
                    AvatarState.IDLE -> "ALEXA • ONLINE"
                    AvatarState.LISTENING -> "LISTENING..."
                    AvatarState.THINKING -> "THINKING..."
                    AvatarState.SPEAKING -> "SPEAKING..."
                }
                Text(
                    text = statusText,
                    color = TextWhitePrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp
                )
            }

            // Quick Torch & Chat Buttons
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Torch toggle shortcut
                IconButton(
                    onClick = { viewModel.automationEngine.toggleFlashlight() },
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (isFlashlightOn) NeonCyan else CyberSurfaceVariant)
                ) {
                    Icon(
                        imageVector = if (isFlashlightOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                        contentDescription = "Flashlight",
                        tint = if (isFlashlightOn) TextDark else TextWhitePrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Chat View button
                IconButton(
                    onClick = { viewModel.selectTab(ScreenTab.CHAT) },
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(CyberSurfaceVariant)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Chat,
                        contentDescription = "Open Chat",
                        tint = NeonCyan,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Central Scrollable Section
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // 3D Animated AI Female Avatar
            AiAvatarView(
                state = avatarState,
                audioLevel = audioRms,
                speechAmplitude = speechAmplitude,
                onAvatarClick = { viewModel.onMainAssistantButtonClicked() },
                modifier = Modifier.padding(vertical = 4.dp)
            )

            // Live Audio Waveform Visualizer
            VoiceWaveformVisualizer(
                isListening = isListening,
                isSpeaking = isSpeaking,
                audioLevel = if (isListening) audioRms else speechAmplitude,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            // Conversation / Transcript Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CyberSurface),
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (isListening) NeonCyan.copy(alpha = 0.6f) else CyberCardBorder
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    if (currentPrompt.isNotBlank()) {
                        Text(
                            text = "“$currentPrompt”",
                            color = NeonCyan,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    Text(
                        text = currentResponse,
                        color = TextWhitePrimary,
                        fontSize = 15.sp,
                        lineHeight = 21.sp,
                        textAlign = TextAlign.Start
                    )

                    if (!actionFeedback.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(NeonCyan.copy(alpha = 0.15f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "⚡ $actionFeedback",
                                color = NeonCyan,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Quick Voice Suggestion Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                suggestions.take(5).forEach { suggestion ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(CyberSurfaceVariant)
                            .border(1.dp, CyberCardBorder, RoundedCornerShape(16.dp))
                            .clickable { viewModel.sendTextMessage(suggestion) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = suggestion,
                            color = NeonCyan,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Quick App & Tool Shortcuts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                HomeToolShortcut(
                    icon = Icons.Filled.PlayArrow,
                    label = "YouTube",
                    onClick = { viewModel.automationEngine.openApp("youtube") }
                )
                HomeToolShortcut(
                    icon = Icons.Filled.CameraAlt,
                    label = "Camera",
                    onClick = { viewModel.automationEngine.launchCamera() }
                )
                HomeToolShortcut(
                    icon = Icons.Filled.VolumeUp,
                    label = "Volume",
                    onClick = { viewModel.automationEngine.adjustVolume("up") }
                )
                HomeToolShortcut(
                    icon = Icons.Filled.Alarm,
                    label = "Alarm",
                    onClick = { viewModel.automationEngine.setAlarm(7, 30, "ALEXA Morning Alarm") }
                )
                HomeToolShortcut(
                    icon = Icons.Filled.NoteAdd,
                    label = "Notes",
                    onClick = { viewModel.selectTab(ScreenTab.NOTES) }
                )
            }
        }

        // Bottom Voice Trigger Area
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Text Input Bar Toggle
            AnimatedVisibility(
                visible = showTextInput,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = textInput,
                        onValueChange = { textInput = it },
                        placeholder = { Text("Ask Alexa anything...", color = TextMutedSecondary) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_text_input"),
                        shape = RoundedCornerShape(24.dp),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = CyberCardBorder,
                            focusedTextColor = TextWhitePrimary,
                            unfocusedTextColor = TextWhitePrimary,
                            focusedContainerColor = CyberSurface,
                            unfocusedContainerColor = CyberSurface
                        )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    IconButton(
                        onClick = {
                            if (textInput.isNotBlank()) {
                                viewModel.sendTextMessage(textInput)
                                textInput = ""
                                showTextInput = false
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(NeonCyan)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Send,
                            contentDescription = "Send",
                            tint = TextDark
                        )
                    }
                }
            }

            // Flagship Voice Assistant Button + Keyboard toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Type instead toggle
                IconButton(
                    onClick = { showTextInput = !showTextInput },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(CyberSurfaceVariant)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Chat,
                        contentDescription = "Type with keyboard",
                        tint = if (showTextInput) NeonCyan else TextMutedSecondary
                    )
                }

                // Glowing Assistant Button
                GlowingAssistantButton(
                    isListening = isListening,
                    isSpeaking = isSpeaking,
                    onClick = { viewModel.onMainAssistantButtonClicked() }
                )

                // Settings icon
                IconButton(
                    onClick = { viewModel.selectTab(ScreenTab.SETTINGS) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(CyberSurfaceVariant)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = "Settings",
                        tint = TextMutedSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeToolShortcut(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(CyberSurfaceVariant)
                .border(1.dp, CyberCardBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = NeonCyan,
                modifier = Modifier.size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = TextMutedSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
