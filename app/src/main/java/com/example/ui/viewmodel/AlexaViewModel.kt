package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AlexaApp
import com.example.ai.AlexaBrain
import com.example.ai.GeminiApiClient
import com.example.automation.PhoneAutomationEngine
import com.example.data.local.ChatMessageEntity
import com.example.data.local.NoteEntity
import com.example.data.preferences.AlexaPreferences
import com.example.data.repository.AlexaRepository
import com.example.service.AlexaWakeWordService
import com.example.ui.components.AvatarState
import com.example.voice.AlexaSpeechRecognizer
import com.example.voice.AlexaTextToSpeech
import com.example.voice.SoundEffectPlayer
import com.example.voice.VoiceLanguageHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class ScreenTab {
    HOME,
    CHAT,
    NOTES,
    SETTINGS
}

data class ConfirmationDialogState(
    val title: String,
    val description: String,
    val onConfirm: () -> Unit
)

class AlexaViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AlexaApp
    val repository: AlexaRepository = app.repository
    val preferences: AlexaPreferences = app.preferences

    private val geminiClient = GeminiApiClient()
    val automationEngine = PhoneAutomationEngine(application, repository)
    private val brain = AlexaBrain(geminiClient, automationEngine, repository, preferences)

    val soundPlayer = SoundEffectPlayer()
    val speechRecognizer = AlexaSpeechRecognizer(application)
    val textToSpeech = AlexaTextToSpeech(application)

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = application.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        application.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    // UI States
    private val _activeTab = MutableStateFlow(ScreenTab.HOME)
    val activeTab: StateFlow<ScreenTab> = _activeTab.asStateFlow()

    private val _avatarState = MutableStateFlow(AvatarState.IDLE)
    val avatarState: StateFlow<AvatarState> = _avatarState.asStateFlow()

    private val _currentPrompt = MutableStateFlow("")
    val currentPrompt: StateFlow<String> = _currentPrompt.asStateFlow()

    private val _currentResponse = MutableStateFlow("Hi! I'm ALEXA. Say \"Hey Alexa\" or tap the button to talk to me.")
    val currentResponse: StateFlow<String> = _currentResponse.asStateFlow()

    private val _actionFeedback = MutableStateFlow<String?>(null)
    val actionFeedback: StateFlow<String?> = _actionFeedback.asStateFlow()

    private val _suggestions = MutableStateFlow(
        listOf("Turn on flashlight", "Open YouTube", "Set an alarm", "Who are you?", "বাংলায় কথা বলো")
    )
    val suggestions: StateFlow<List<String>> = _suggestions.asStateFlow()

    private val _confirmationDialog = MutableStateFlow<ConfirmationDialogState?>(null)
    val confirmationDialog: StateFlow<ConfirmationDialogState?> = _confirmationDialog.asStateFlow()

    private val _apiTestStatus = MutableStateFlow<String?>(null)
    val apiTestStatus: StateFlow<String?> = _apiTestStatus.asStateFlow()

    // Database Flows
    val chatMessages: StateFlow<List<ChatMessageEntity>> = repository.allMessages.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val notes: StateFlow<List<NoteEntity>> = repository.allNotes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Settings Flows
    val geminiApiKey = preferences.geminiApiKey.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "")
    val selectedLanguage = preferences.selectedLanguage.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "auto")
    val speechRate = preferences.speechRate.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1.0f)
    val speechPitch = preferences.speechPitch.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 1.12f)
    val wakeWordEnabled = preferences.wakeWordEnabled.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val backgroundListening = preferences.backgroundListening.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)
    val soundFeedback = preferences.soundFeedback.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)
    val hapticFeedback = preferences.hapticFeedback.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    init {
        // Collect SpeechRecognizer results
        viewModelScope.launch {
            speechRecognizer.finalResult.collect { spokenText ->
                if (spokenText.isNotBlank()) {
                    handleUserSpokenCommand(spokenText)
                }
            }
        }

        // Collect SpeechRecognizer partial text
        viewModelScope.launch {
            speechRecognizer.partialText.collect { partial ->
                if (speechRecognizer.isListening.value && partial.isNotBlank()) {
                    _currentPrompt.value = partial
                }
            }
        }

        // Collect SpeechRecognizer listening state
        viewModelScope.launch {
            speechRecognizer.isListening.collect { listening ->
                if (listening) {
                    _avatarState.value = AvatarState.LISTENING
                } else if (_avatarState.value == AvatarState.LISTENING) {
                    _avatarState.value = AvatarState.THINKING
                }
            }
        }

        // Collect TTS speaking state for Avatar
        viewModelScope.launch {
            textToSpeech.isSpeaking.collect { speaking ->
                if (speaking) {
                    _avatarState.value = AvatarState.SPEAKING
                } else if (_avatarState.value == AvatarState.SPEAKING) {
                    _avatarState.value = AvatarState.IDLE
                }
            }
        }

        // Observe TTS preferences
        viewModelScope.launch {
            preferences.speechRate.collect { rate ->
                textToSpeech.setSpeechParameters(rate, speechPitch.value)
            }
        }
        viewModelScope.launch {
            preferences.speechPitch.collect { pitch ->
                textToSpeech.setSpeechParameters(speechRate.value, pitch)
            }
        }
    }

    fun selectTab(tab: ScreenTab) {
        _activeTab.value = tab
    }

    fun onMainAssistantButtonClicked() {
        triggerHaptic()
        if (textToSpeech.isSpeaking.value) {
            // Voice interruption support
            textToSpeech.stop()
            _avatarState.value = AvatarState.IDLE
            return
        }

        if (speechRecognizer.isListening.value) {
            speechRecognizer.stopListening()
            _avatarState.value = AvatarState.THINKING
        } else {
            startListeningSession()
        }
    }

    fun startListeningSession() {
        textToSpeech.stop()
        if (soundFeedback.value) {
            soundPlayer.playWakeActivationSound()
        }
        triggerHaptic()
        _currentPrompt.value = ""
        _actionFeedback.value = null
        _avatarState.value = AvatarState.LISTENING
        val lang = selectedLanguage.value
        speechRecognizer.startListening(lang)
    }

    fun handleUserSpokenCommand(speech: String) {
        // If the speech starts with wake word (e.g. "Hey Alexa, turn on flashlight"), extract command
        val cleanCommand = VoiceLanguageHelper.extractCommandAfterWakeWord(speech)
        _currentPrompt.value = cleanCommand.ifBlank { speech }
        processQuery(cleanCommand.ifBlank { speech })
    }

    fun sendTextMessage(text: String) {
        if (text.isBlank()) return
        _currentPrompt.value = text.trim()
        processQuery(text.trim())
    }

    private fun processQuery(query: String) {
        _avatarState.value = AvatarState.THINKING
        viewModelScope.launch {
            val result = brain.processUserSpeech(query)

            _currentResponse.value = result.alexaSpokenReply
            _actionFeedback.value = result.actionExecutedMessage
            _suggestions.value = result.suggestions

            if (result.needsConfirmation && result.onConfirm != null) {
                _confirmationDialog.value = ConfirmationDialogState(
                    title = result.confirmationTitle,
                    description = result.confirmationDescription,
                    onConfirm = {
                        val confirmResult = result.onConfirm.invoke()
                        _actionFeedback.value = confirmResult.message
                        dismissConfirmationDialog()
                    }
                )
            }

            if (result.actionSuccess && result.actionExecutedMessage != null) {
                if (soundFeedback.value) {
                    soundPlayer.playSuccessSound()
                }
            }

            // Speak the response using female natural voice in matched language
            _avatarState.value = AvatarState.SPEAKING
            textToSpeech.speak(
                text = result.alexaSpokenReply,
                languageTag = result.language
            )
        }
    }

    fun dismissConfirmationDialog() {
        _confirmationDialog.value = null
    }

    fun stopSpeaking() {
        textToSpeech.stop()
        _avatarState.value = AvatarState.IDLE
    }

    private fun triggerHaptic() {
        if (!hapticFeedback.value) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(40)
            }
        } catch (e: Exception) {
            // Ignore
        }
    }

    // Settings actions
    fun updateApiKey(key: String) {
        viewModelScope.launch {
            preferences.setGeminiApiKey(key)
        }
    }

    fun updateLanguage(langTag: String) {
        viewModelScope.launch {
            preferences.setSelectedLanguage(langTag)
        }
    }

    fun updateSpeechRate(rate: Float) {
        viewModelScope.launch {
            preferences.setSpeechRate(rate)
        }
    }

    fun updateSpeechPitch(pitch: Float) {
        viewModelScope.launch {
            preferences.setSpeechPitch(pitch)
        }
    }

    fun toggleWakeWord(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setWakeWordEnabled(enabled)
        }
    }

    fun toggleBackgroundListening(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            preferences.setBackgroundListening(enabled)
            if (enabled) {
                AlexaWakeWordService.start(context)
            } else {
                AlexaWakeWordService.stop(context)
            }
        }
    }

    fun toggleSoundFeedback(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setSoundFeedback(enabled)
        }
    }

    fun toggleHapticFeedback(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setHapticFeedback(enabled)
        }
    }

    fun testGeminiApiConnection() {
        viewModelScope.launch {
            _apiTestStatus.value = "Testing connection..."
            val key = geminiApiKey.value
            val result = geminiClient.queryGemini(
                prompt = "Hello, please confirm you are working in one short sentence.",
                conversationHistory = emptyList(),
                userApiKey = key
            )
            if (result.isSuccess) {
                _apiTestStatus.value = "Success! Gemini AI Brain is connected."
            } else {
                val err = result.exceptionOrNull()?.localizedMessage ?: "Unknown error"
                _apiTestStatus.value = "Connection failed: $err"
            }
        }
    }

    // Notes Actions
    fun createManualNote(title: String, content: String) {
        viewModelScope.launch {
            repository.saveNote(title, content)
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch {
            repository.deleteNote(id)
        }
    }

    // History Actions
    fun clearChatHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun deleteChatMessage(id: Long) {
        viewModelScope.launch {
            repository.deleteMessage(id)
        }
    }

    override fun onCleared() {
        speechRecognizer.destroy()
        textToSpeech.shutdown()
        soundPlayer.release()
        super.onCleared()
    }
}
