package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "alexa_settings")

class AlexaPreferences(private val context: Context) {

    companion object {
        val KEY_GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val KEY_SELECTED_LANGUAGE = stringPreferencesKey("selected_language")
        val KEY_SPEECH_RATE = floatPreferencesKey("speech_rate")
        val KEY_SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val KEY_WAKE_WORD_ENABLED = booleanPreferencesKey("wake_word_enabled")
        val KEY_BACKGROUND_LISTENING = booleanPreferencesKey("background_listening")
        val KEY_CONTINUOUS_CONVERSATION = booleanPreferencesKey("continuous_conversation")
        val KEY_SOUND_FEEDBACK = booleanPreferencesKey("sound_feedback")
        val KEY_HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val KEY_AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val KEY_GEMINI_MODEL = stringPreferencesKey("gemini_model")
    }

    val geminiApiKey: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_GEMINI_API_KEY] ?: ""
    }

    val selectedLanguage: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_SELECTED_LANGUAGE] ?: "en-US"
    }

    val speechRate: Flow<Float> = context.dataStore.data.map { prefs ->
        prefs[KEY_SPEECH_RATE] ?: 1.0f
    }

    val speechPitch: Flow<Float> = context.dataStore.data.map { prefs ->
        prefs[KEY_SPEECH_PITCH] ?: 1.12f // Female pitch enhancement
    }

    val wakeWordEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_WAKE_WORD_ENABLED] ?: true
    }

    val backgroundListening: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_BACKGROUND_LISTENING] ?: false
    }

    val continuousConversation: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_CONTINUOUS_CONVERSATION] ?: true
    }

    val soundFeedback: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_SOUND_FEEDBACK] ?: true
    }

    val hapticFeedback: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_HAPTIC_FEEDBACK] ?: true
    }

    val autoSpeak: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_AUTO_SPEAK] ?: true
    }

    val geminiModel: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_GEMINI_MODEL] ?: "gemini-2.5-flash"
    }

    suspend fun setGeminiApiKey(key: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_GEMINI_API_KEY] = key.trim()
        }
    }

    suspend fun setSelectedLanguage(lang: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SELECTED_LANGUAGE] = lang
        }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SPEECH_RATE] = rate
        }
    }

    suspend fun setSpeechPitch(pitch: Float) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SPEECH_PITCH] = pitch
        }
    }

    suspend fun setWakeWordEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_WAKE_WORD_ENABLED] = enabled
        }
    }

    suspend fun setBackgroundListening(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_BACKGROUND_LISTENING] = enabled
        }
    }

    suspend fun setContinuousConversation(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CONTINUOUS_CONVERSATION] = enabled
        }
    }

    suspend fun setSoundFeedback(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SOUND_FEEDBACK] = enabled
        }
    }

    suspend fun setHapticFeedback(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_HAPTIC_FEEDBACK] = enabled
        }
    }

    suspend fun setAutoSpeak(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AUTO_SPEAK] = enabled
        }
    }

    suspend fun setGeminiModel(model: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_GEMINI_MODEL] = model
        }
    }
}
