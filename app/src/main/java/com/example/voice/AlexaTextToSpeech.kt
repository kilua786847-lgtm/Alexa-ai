package com.example.voice

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.random.Random

class AlexaTextToSpeech(
    private val context: Context,
    private val onInitComplete: (Boolean) -> Unit = {}
) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isInitialized = false
    private val scope = CoroutineScope(Dispatchers.Main)
    private var amplitudeJob: Job? = null

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _speechAmplitude = MutableStateFlow(0f)
    val speechAmplitude: StateFlow<Float> = _speechAmplitude.asStateFlow()

    private var speechRate = 1.0f
    private var speechPitch = 1.12f // Brighter friendly female tone
    private var preferredLocale = Locale.US

    init {
        tts = TextToSpeech(context.applicationContext, this)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            setupFemaleVoice(preferredLocale)
            setupProgressListener()
            onInitComplete(true)
        } else {
            isInitialized = false
            onInitComplete(false)
        }
    }

    private fun setupProgressListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
                startSimulatedLipSync()
            }

            override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
                stopSimulatedLipSync()
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
                stopSimulatedLipSync()
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                _isSpeaking.value = false
                stopSimulatedLipSync()
            }
        })
    }

    private fun setupFemaleVoice(targetLocale: Locale) {
        tts?.let { engine ->
            engine.language = targetLocale
            engine.setSpeechRate(speechRate)
            engine.setPitch(speechPitch)

            try {
                val voices = engine.voices
                if (!voices.isNullOrEmpty()) {
                    // Find highest quality female voice for this locale
                    val femaleVoice = voices.firstOrNull { voice ->
                        voice.locale.language == targetLocale.language &&
                                (voice.name.contains("female", ignoreCase = true) ||
                                        voice.name.contains("f00", ignoreCase = true) ||
                                        voice.features?.any { it.contains("female", ignoreCase = true) } == true)
                    } ?: voices.firstOrNull { voice ->
                        voice.locale.language == targetLocale.language &&
                                !voice.isNetworkConnectionRequired
                    } ?: voices.firstOrNull { voice ->
                        voice.locale.language == targetLocale.language
                    }

                    if (femaleVoice != null) {
                        engine.voice = femaleVoice
                    }
                }
            } catch (e: Exception) {
                // Ignore fallback to default voice
            }
        }
    }

    fun setSpeechParameters(rate: Float, pitch: Float) {
        this.speechRate = rate
        this.speechPitch = pitch
        tts?.setSpeechRate(rate)
        tts?.setPitch(pitch)
    }

    fun speak(text: String, languageTag: String = "auto", onFinished: (() -> Unit)? = null) {
        if (!isInitialized || tts == null) return

        stop() // Stop any previous speech for smooth interruption

        val cleanText = text.replace(Regex("[*#_`>]"), "").trim()
        val detectedTag = VoiceLanguageHelper.detectLanguage(cleanText, languageTag)
        preferredLocale = VoiceLanguageHelper.getLocaleForTag(detectedTag)
        setupFemaleVoice(preferredLocale)

        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
        }

        val utteranceId = "alexa_utterance_${System.currentTimeMillis()}"

        // Set one-time listener for this utterance if needed
        if (onFinished != null) {
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {
                    _isSpeaking.value = true
                    startSimulatedLipSync()
                }

                override fun onDone(id: String?) {
                    _isSpeaking.value = false
                    stopSimulatedLipSync()
                    scope.launch { onFinished() }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    _isSpeaking.value = false
                    stopSimulatedLipSync()
                }
            })
        }

        tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
    }

    fun stop() {
        try {
            tts?.stop()
        } catch (e: Exception) {
            // Ignore
        }
        _isSpeaking.value = false
        stopSimulatedLipSync()
    }

    private fun startSimulatedLipSync() {
        amplitudeJob?.cancel()
        amplitudeJob = scope.launch {
            while (isActive && _isSpeaking.value) {
                // Dynamically simulate speech mouth syllable variation
                val base = Random.nextFloat() * 0.7f + 0.3f
                _speechAmplitude.value = base
                delay(65)
                _speechAmplitude.value = (base * 0.4f).coerceAtLeast(0.1f)
                delay(45)
            }
            _speechAmplitude.value = 0f
        }
    }

    private fun stopSimulatedLipSync() {
        amplitudeJob?.cancel()
        _speechAmplitude.value = 0f
    }

    fun shutdown() {
        stop()
        try {
            tts?.shutdown()
        } catch (e: Exception) {
            // Ignore
        }
        tts = null
        isInitialized = false
    }
}
