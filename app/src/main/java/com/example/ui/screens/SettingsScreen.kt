package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.service.AlexaAccessibilityService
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
import com.example.voice.VoiceLanguageHelper

@Composable
fun SettingsScreen(
    viewModel: AlexaViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val apiKey by viewModel.geminiApiKey.collectAsState()
    val selectedLang by viewModel.selectedLanguage.collectAsState()
    val speechRate by viewModel.speechRate.collectAsState()
    val speechPitch by viewModel.speechPitch.collectAsState()
    val wakeWordEnabled by viewModel.wakeWordEnabled.collectAsState()
    val backgroundListening by viewModel.backgroundListening.collectAsState()
    val soundFeedback by viewModel.soundFeedback.collectAsState()
    val hapticFeedback by viewModel.hapticFeedback.collectAsState()
    val apiTestStatus by viewModel.apiTestStatus.collectAsState()

    var tempApiKey by remember(apiKey) { mutableStateOf(apiKey) }
    var isAccessibilityActive by remember {
        mutableStateOf(AlexaAccessibilityService.isAccessibilityEnabled(context))
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(CyberBackground)
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = { viewModel.selectTab(ScreenTab.HOME) },
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = NeonCyan
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Column {
                Text(
                    text = "ALEXA Settings",
                    color = TextWhitePrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "AI Brain, Voice, and Device Control",
                    color = TextMutedSecondary,
                    fontSize = 12.sp
                )
            }
        }

        // Section 1: Google Gemini API Brain
        SettingsSectionHeader(title = "GOOGLE GEMINI AI BRAIN", icon = Icons.Filled.Key)

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CyberSurface),
            border = androidx.compose.foundation.BorderStroke(1.dp, CyberCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Gemini API Key",
                    color = TextWhitePrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Enter your Google Gemini API Key. Never hardcoded into the app. Free keys can be created at Google AI Studio.",
                    color = TextMutedSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = tempApiKey,
                    onValueChange = { tempApiKey = it },
                    placeholder = { Text("AIzaSy...", color = TextMutedSecondary) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NeonCyan,
                        unfocusedBorderColor = CyberCardBorder,
                        focusedTextColor = TextWhitePrimary,
                        unfocusedTextColor = TextWhitePrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("gemini_api_key_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.updateApiKey(tempApiKey) },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = TextDark),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_api_key_button")
                    ) {
                        Icon(imageVector = Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save Key")
                    }

                    Button(
                        onClick = { viewModel.testGeminiApiConnection() },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberSurfaceVariant, contentColor = NeonCyan),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("test_api_key_button")
                    ) {
                        Text("Test Connection")
                    }
                }

                if (!apiTestStatus.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = apiTestStatus ?: "",
                        color = if (apiTestStatus?.contains("Success") == true) NeonEmerald else NeonMagenta,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Get a free Gemini API key: aistudio.google.com",
                    color = NeonCyan,
                    fontSize = 12.sp,
                    modifier = Modifier.clickable {
                        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/app/apikey"))
                        context.startActivity(browserIntent)
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Section 2: Voice & Language
        SettingsSectionHeader(title = "VOICE & MULTILINGUAL SETTINGS", icon = Icons.Filled.RecordVoiceOver)

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CyberSurface),
            border = androidx.compose.foundation.BorderStroke(1.dp, CyberCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Primary Language",
                    color = TextWhitePrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(8.dp))

                VoiceLanguageHelper.SUPPORTED_LANGUAGES.forEach { lang ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { viewModel.updateLanguage(lang.tag) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(text = lang.displayName, color = TextWhitePrimary, fontSize = 14.sp)
                            Text(text = lang.nativeName, color = TextMutedSecondary, fontSize = 11.sp)
                        }
                        if (selectedLang == lang.tag) {
                            Icon(imageVector = Icons.Filled.Check, contentDescription = "Selected", tint = NeonCyan)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                // Speech Rate
                Text(
                    text = "Speaking Rate: ${String.format("%.2fx", speechRate)}",
                    color = TextWhitePrimary,
                    fontSize = 13.sp
                )
                Slider(
                    value = speechRate,
                    onValueChange = { viewModel.updateSpeechRate(it) },
                    valueRange = 0.6f..1.5f,
                    colors = SliderDefaults.colors(thumbColor = NeonCyan, activeTrackColor = NeonCyan)
                )

                // Speech Pitch
                Text(
                    text = "Female Voice Pitch: ${String.format("%.2fx", speechPitch)}",
                    color = TextWhitePrimary,
                    fontSize = 13.sp
                )
                Slider(
                    value = speechPitch,
                    onValueChange = { viewModel.updateSpeechPitch(it) },
                    valueRange = 0.8f..1.6f,
                    colors = SliderDefaults.colors(thumbColor = NeonViolet, activeTrackColor = NeonViolet)
                )

                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = {
                        val testMsg = when (selectedLang) {
                            "bn-BD" -> "হ্যালো! আমি অ্যালেক্সা, আপনার পার্সোনাল এআই অ্যাসিস্ট্যান্ট।"
                            "hi-IN" -> "नमस्ते! मैं अलेक्सा हूँ, आपकी पर्सनल एआई असिस्टेंट।"
                            else -> "Hello! I'm Alexa, your personal AI voice assistant."
                        }
                        viewModel.textToSpeech.speak(testMsg, selectedLang)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberSurfaceVariant, contentColor = NeonCyan),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Test Female Voice")
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Section 3: Wake Word & Background Service
        SettingsSectionHeader(title = "HANDS-FREE WAKE WORD & BACKGROUND", icon = Icons.Filled.Mic)

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CyberSurface),
            border = androidx.compose.foundation.BorderStroke(1.dp, CyberCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                // Wake word toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Wake Phrase \"Hey Alexa\"", color = TextWhitePrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(text = "Recognizes \"Hey Alexa\" to activate voice assistant automatically", color = TextMutedSecondary, fontSize = 12.sp)
                    }
                    Switch(
                        checked = wakeWordEnabled,
                        onCheckedChange = { viewModel.toggleWakeWord(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = NeonCyan, checkedTrackColor = CyberSurfaceVariant)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Background listening foreground service
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Background Voice Activation", color = TextWhitePrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text(text = "Runs a foreground service with persistent notification so Alexa can hear \"Hey Alexa\" even when screen is outside the app.", color = TextMutedSecondary, fontSize = 12.sp)
                    }
                    Switch(
                        checked = backgroundListening,
                        onCheckedChange = { viewModel.toggleBackgroundListening(context, it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = NeonMagenta, checkedTrackColor = CyberSurfaceVariant)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Audio Chime Feedback
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Activation & Success Sounds", color = TextWhitePrimary, fontSize = 14.sp)
                    Switch(
                        checked = soundFeedback,
                        onCheckedChange = { viewModel.toggleSoundFeedback(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = NeonCyan, checkedTrackColor = CyberSurfaceVariant)
                    )
                }

                // Haptic Feedback
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = "Vibration & Haptic Feedback", color = TextWhitePrimary, fontSize = 14.sp)
                    Switch(
                        checked = hapticFeedback,
                        onCheckedChange = { viewModel.toggleHapticFeedback(it) },
                        colors = SwitchDefaults.colors(checkedThumbColor = NeonCyan, checkedTrackColor = CyberSurfaceVariant)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Section 4: Accessibility Automation & Permissions
        SettingsSectionHeader(title = "SYSTEM AUTOMATION & ACCESSIBILITY", icon = Icons.Filled.AccessibilityNew)

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = CyberSurface),
            border = androidx.compose.foundation.BorderStroke(1.dp, CyberCardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Hands-Free Navigation Service",
                    color = TextWhitePrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Allows Alexa to perform hands-free navigation (Home, Back, Recents, Notifications) using Android AccessibilityService with your explicit permission.",
                    color = TextMutedSecondary,
                    fontSize = 12.sp,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isAccessibilityActive) "Status: ACTIVE" else "Status: INACTIVE",
                        color = if (isAccessibilityActive) NeonEmerald else NeonMagenta,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = {
                            AlexaAccessibilityService.openAccessibilitySettings(context)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CyberSurfaceVariant, contentColor = NeonCyan)
                    ) {
                        Text(if (isAccessibilityActive) "Manage" else "Enable in Settings")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        val appDetailIntent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(appDetailIntent)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CyberSurfaceVariant, contentColor = TextWhitePrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(imageVector = Icons.Filled.Security, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("App Permissions & Privacy")
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SettingsSectionHeader(title: String, icon: ImageVector) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            color = NeonCyan,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp
        )
    }
}
