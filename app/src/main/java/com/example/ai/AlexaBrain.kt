package com.example.ai

import com.example.automation.ActionResult
import com.example.automation.PhoneAutomationEngine
import com.example.data.preferences.AlexaPreferences
import com.example.data.repository.AlexaRepository
import com.example.voice.VoiceLanguageHelper
import kotlinx.coroutines.flow.first

data class AssistantTurnResult(
    val userSpeech: String,
    val alexaSpokenReply: String,
    val actionExecutedMessage: String?,
    val actionSuccess: Boolean,
    val suggestions: List<String>,
    val language: String,
    val needsConfirmation: Boolean = false,
    val confirmationTitle: String = "",
    val confirmationDescription: String = "",
    val onConfirm: (() -> ActionResult)? = null
)

class AlexaBrain(
    private val geminiClient: GeminiApiClient,
    private val automationEngine: PhoneAutomationEngine,
    private val repository: AlexaRepository,
    private val preferences: AlexaPreferences
) {

    suspend fun processUserSpeech(userSpeech: String): AssistantTurnResult {
        val trimmedSpeech = userSpeech.trim()
        val detectedLanguage = VoiceLanguageHelper.detectLanguage(trimmedSpeech)

        // 1. First check if there's an instant local device action match (e.g. torch, volume, system nav)
        val localIntent = LocalNluParser.parseLocalIntent(trimmedSpeech)
        if (localIntent != null && localIntent.actionType != "NONE") {
            val actionResult = executeAction(localIntent)

            // Save conversation to Room DB
            repository.saveMessage(
                sender = "user",
                content = trimmedSpeech,
                language = detectedLanguage
            )
            repository.saveMessage(
                sender = "alexa",
                content = localIntent.spokenResponse,
                language = localIntent.detectedLanguage,
                actionType = localIntent.actionType,
                actionPayload = localIntent.actionTarget,
                actionSuccess = actionResult.success
            )

            return AssistantTurnResult(
                userSpeech = trimmedSpeech,
                alexaSpokenReply = localIntent.spokenResponse,
                actionExecutedMessage = actionResult.message,
                actionSuccess = actionResult.success,
                suggestions = localIntent.suggestions.ifEmpty {
                    getDefaultSuggestions(detectedLanguage)
                },
                language = localIntent.detectedLanguage,
                needsConfirmation = actionResult.needsConfirmation,
                confirmationTitle = actionResult.confirmationTitle,
                confirmationDescription = actionResult.confirmationDescription,
                onConfirm = actionResult.onConfirm
            )
        }

        // 2. Fetch conversation context from Room DB (last 6 messages)
        val recentMessages = repository.getRecentMessages(6).first()
        val historyPairs = recentMessages.reversed().map {
            (if (it.sender == "user") "user" else "model") to it.content
        }

        val userApiKey = preferences.geminiApiKey.first()
        val selectedModel = preferences.geminiModel.first()

        // 3. Query Google Gemini AI
        val geminiResult = geminiClient.queryGemini(
            prompt = trimmedSpeech,
            conversationHistory = historyPairs,
            userApiKey = userApiKey,
            modelName = selectedModel
        )

        val finalResponse: GeminiBrainResponse
        var isKeyMissing = false

        if (geminiResult.isSuccess) {
            finalResponse = geminiResult.getOrThrow()
        } else {
            val exception = geminiResult.exceptionOrNull()
            if (exception is IllegalStateException && exception.message == "NO_API_KEY") {
                isKeyMissing = true
                val responseMsg = when (detectedLanguage) {
                    "bn-BD" -> "আপনার জেমিনি এআই এপিআই কি (API Key) এখনো কনফিগার করা হয়নি। দয়া করে সেটিংসে গিয়ে আপনার ফ্রি API Key যোগ করুন, তাহলে আমি যেকোনো জটিল প্রশ্নের উত্তর দিতে পারব।"
                    "hi-IN" -> "आपका जेमिनी एआई एपीआई की (API Key) अभी सेट नहीं है। कृपया सेटिंग्स में जाकर अपनी फ्री एपीआई की दर्ज करें, ताकि मैं हर सवाल का विस्तार से जवाब दे सकूँ।"
                    else -> "Your Gemini API Key is not configured yet. Please open Settings to add your free Gemini key for full AI intelligence, or ask me to control your phone!"
                }
                finalResponse = localIntent ?: GeminiBrainResponse(
                    spokenResponse = responseMsg,
                    actionType = "OPEN_SETTINGS",
                    actionTarget = "general",
                    detectedLanguage = detectedLanguage,
                    suggestions = listOf("Open Settings", "Flashlight on", "Open YouTube", "Who are you?")
                )
            } else {
                // Network error or general failure -> fallback to local intent or friendly error
                val fallbackReply = when (detectedLanguage) {
                    "bn-BD" -> "দুঃখিত, ইন্টারনেট বা সার্ভারে সংযোগে সমস্যা হচ্ছে। তবে আমি আপনার ফোনের সমস্ত লোকাল কমান্ড পরিচালনা করতে পারি।"
                    "hi-IN" -> "माफ़ कीजिए, नेटवर्क कनेक्शन में समस्या आ रही है। लेकिन मैं आपके फ़ोन के सभी कमांड्स चला सकती हूँ।"
                    else -> "I had trouble connecting to the cloud, but I'm ready to control phone features like flashlight, volume, and apps!"
                }
                finalResponse = localIntent ?: GeminiBrainResponse(
                    spokenResponse = fallbackReply,
                    actionType = "NONE",
                    detectedLanguage = detectedLanguage,
                    suggestions = listOf("Flashlight on", "Adjust volume", "Open Camera", "Check notes")
                )
            }
        }

        // 4. Execute detected action if any
        val actionResult = if (finalResponse.actionType != "NONE") {
            executeAction(finalResponse)
        } else {
            ActionResult(true, "", "NONE")
        }

        // 5. Persist to Room
        repository.saveMessage(
            sender = "user",
            content = trimmedSpeech,
            language = detectedLanguage
        )
        repository.saveMessage(
            sender = "alexa",
            content = finalResponse.spokenResponse,
            language = finalResponse.detectedLanguage,
            actionType = finalResponse.actionType,
            actionPayload = finalResponse.actionTarget,
            actionSuccess = actionResult.success
        )

        return AssistantTurnResult(
            userSpeech = trimmedSpeech,
            alexaSpokenReply = finalResponse.spokenResponse,
            actionExecutedMessage = if (finalResponse.actionType != "NONE") actionResult.message else null,
            actionSuccess = actionResult.success,
            suggestions = finalResponse.suggestions.ifEmpty {
                getDefaultSuggestions(finalResponse.detectedLanguage)
            },
            language = finalResponse.detectedLanguage,
            needsConfirmation = actionResult.needsConfirmation,
            confirmationTitle = actionResult.confirmationTitle,
            confirmationDescription = actionResult.confirmationDescription,
            onConfirm = actionResult.onConfirm
        )
    }

    private suspend fun executeAction(intent: GeminiBrainResponse): ActionResult {
        return when (intent.actionType) {
            "OPEN_APP" -> automationEngine.openApp(intent.actionTarget)
            "OPEN_SETTINGS" -> automationEngine.openSettings(intent.actionTarget)
            "FLASHLIGHT" -> {
                val forceState = when (intent.actionTarget.lowercase()) {
                    "on", "enable", "true" -> true
                    "off", "disable", "false" -> false
                    else -> null
                }
                automationEngine.toggleFlashlight(forceState)
            }
            "VOLUME" -> {
                val percent = intent.actionTarget.toIntOrNull()
                automationEngine.adjustVolume(intent.actionTarget, percent)
            }
            "ALARM" -> {
                val hour = intent.actionHour ?: 8
                val min = intent.actionMinute ?: 0
                val title = intent.actionTitle.ifBlank { "ALEXA Alarm" }
                automationEngine.setAlarm(hour, min, title)
            }
            "TIMER" -> {
                val sec = intent.actionSeconds ?: 300
                val title = intent.actionTitle.ifBlank { "ALEXA Timer" }
                automationEngine.setTimer(sec, title)
            }
            "REMINDER" -> {
                val delayMin = ((intent.actionSeconds ?: 600) / 60).coerceAtLeast(1)
                val title = intent.actionTitle.ifBlank { intent.actionTarget.ifBlank { "Reminder" } }
                automationEngine.scheduleReminder(title, delayMin)
            }
            "CAMERA" -> automationEngine.launchCamera()
            "DIAL" -> automationEngine.dialNumber(intent.actionTarget)
            "CONTACTS" -> automationEngine.openContacts()
            "WEB_SEARCH" -> automationEngine.searchInternet(intent.actionTarget)
            "CREATE_NOTE" -> {
                val title = intent.actionTitle.ifBlank { "Note" }
                automationEngine.createNote(title, intent.actionTarget)
            }
            "MEDIA" -> automationEngine.controlMedia(intent.actionTarget)
            "ACCESSIBILITY" -> automationEngine.performAccessibilityAction(intent.actionTarget)
            else -> ActionResult(true, "", "NONE")
        }
    }

    private fun getDefaultSuggestions(language: String): List<String> {
        return when (language) {
            "bn-BD" -> listOf("টর্চ জ্বালাও", "ইউটিউব খোলো", "ভলিউম বাড়াও", "তুমি কে?")
            "hi-IN" -> listOf("टॉर्च जलाओ", "यूट्यूब खोलो", "वॉल्यूम बढ़ाओ", "तुम कौन हो?")
            else -> listOf("Turn on flashlight", "Open YouTube", "Volume up", "Who are you?")
        }
    }
}
