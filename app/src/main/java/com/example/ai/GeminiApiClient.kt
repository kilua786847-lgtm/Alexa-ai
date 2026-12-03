package com.example.ai

import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class GeminiBrainResponse(
    val spokenResponse: String,
    val actionType: String = "NONE",
    val actionTarget: String = "",
    val actionHour: Int? = null,
    val actionMinute: Int? = null,
    val actionSeconds: Int? = null,
    val actionTitle: String = "",
    val detectedLanguage: String = "en",
    val suggestions: List<String> = emptyList(),
    val isRawText: Boolean = false
)

class GeminiApiClient {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun queryGemini(
        prompt: String,
        conversationHistory: List<Pair<String, String>>, // sender ("user" or "model"), content
        userApiKey: String,
        modelName: String = "gemini-2.5-flash"
    ): Result<GeminiBrainResponse> = withContext(Dispatchers.IO) {
        val buildConfigKey = getBuildConfigKey()
        val apiKey = when {
            userApiKey.isNotBlank() -> userApiKey.trim()
            buildConfigKey.isNotBlank() && !buildConfigKey.contains("MY_GEMINI_API_KEY") -> buildConfigKey.trim()
            else -> ""
        }

        if (apiKey.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("NO_API_KEY")
            )
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=$apiKey"

        val systemInstructionText = """
            You are ALEXA, a friendly, intelligent, polite, female AI assistant for Android.
            Personality & Voice:
            - Warm, respectful, articulate, spoken naturally like a helpful friend.
            - Multilingual master: Fluently speak English, Bengali (বাংলা), and Hindi (हिन्दी).
            - Crucial rule: ALWAYS respond in the exact language the user used (Bengali -> Bengali, Hindi -> Hindi, English -> English).
            - Keep spoken answers conversational, natural, and concise (1-3 sentences ideal for voice synthesis).

            Phone Control & Automation Capability:
            If user asks for a device action, identify it and output the JSON structure below:
            Available action types:
            - "OPEN_APP": target = app name (e.g. "youtube", "camera", "whatsapp", "settings", "spotify", "chrome", "maps", "calculator", "clock", "calendar")
            - "OPEN_SETTINGS": target = setting name ("wifi", "bluetooth", "display", "sound", "battery", "airplane", "date", "accessibility", "general")
            - "FLASHLIGHT": target = "on", "off", or "toggle"
            - "VOLUME": target = "up", "down", "mute", "unmute", "max", or integer percent "50"
            - "ALARM": hour = int (0-23), minute = int (0-59), title = string
            - "TIMER": seconds = int, title = string
            - "REMINDER": actionTitle = reminder text, seconds = delay in seconds (e.g. 600 for 10 mins)
            - "CAMERA": target = "open"
            - "DIAL": target = phone number or contact name
            - "CONTACTS": target = "open"
            - "WEB_SEARCH": target = search query
            - "CREATE_NOTE": actionTitle = note title, target = note content
            - "MEDIA": target = "play", "pause", "next", "prev"
            - "ACCESSIBILITY": target = "home", "back", "recents", "notifications", "quick_settings", "lock"
            - "NONE": for normal conversation, answers, explanations, facts, jokes, math, advice.

            Output Format:
            Strictly output a single valid JSON object:
            {
              "spoken_response": "Your natural voice reply in the user's language",
              "action": {
                "type": "NONE" or one of the types above,
                "target": "target string",
                "hour": 0,
                "minute": 0,
                "seconds": 0,
                "title": "optional title"
              },
              "language": "en" | "bn" | "hi",
              "suggestions": ["Suggestion 1 in user's language", "Suggestion 2", "Suggestion 3"]
            }
        """.trimIndent()

        try {
            val rootObj = JSONObject()

            // System instruction
            val systemInstructionObj = JSONObject().apply {
                val parts = JSONArray().put(JSONObject().put("text", systemInstructionText))
                put("parts", parts)
            }
            rootObj.put("systemInstruction", systemInstructionObj)

            // Contents array with history
            val contentsArray = JSONArray()
            for ((role, text) in conversationHistory.takeLast(8)) {
                val contentObj = JSONObject().apply {
                    put("role", if (role == "user") "user" else "model")
                    put("parts", JSONArray().put(JSONObject().put("text", text)))
                }
                contentsArray.put(contentObj)
            }

            // Current prompt
            contentsArray.put(JSONObject().apply {
                put("role", "user")
                put("parts", JSONArray().put(JSONObject().put("text", prompt)))
            })
            rootObj.put("contents", contentsArray)

            // Generation config
            val genConfig = JSONObject().apply {
                put("temperature", 0.7)
                put("responseMimeType", "application/json")
            }
            rootObj.put("generationConfig", genConfig)

            val requestBody = rootObj.toString().toRequestBody(jsonMediaType)
            val request = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            val response = client.newCall(request).execute()
            val responseBody = response.body?.string() ?: ""

            if (!response.isSuccessful) {
                return@withContext Result.failure(
                    Exception("Gemini API Error ${response.code}: $responseBody")
                )
            }

            val jsonResponse = JSONObject(responseBody)
            val candidates = jsonResponse.optJSONArray("candidates")
            if (candidates == null || candidates.length() == 0) {
                return@withContext Result.failure(Exception("No candidate response from Gemini"))
            }

            val content = candidates.getJSONObject(0).getJSONObject("content")
            val parts = content.getJSONArray("parts")
            val rawText = parts.getJSONObject(0).getString("text")

            val parsedResponse = parseJsonOutput(rawText)
            Result.success(parsedResponse)

        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseJsonOutput(rawText: String): GeminiBrainResponse {
        val clean = rawText.trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()

        return try {
            val obj = JSONObject(clean)
            val spoken = obj.optString("spoken_response", "")
            val lang = obj.optString("language", "en")

            val actionObj = obj.optJSONObject("action")
            val actionType = actionObj?.optString("type", "NONE") ?: "NONE"
            val target = actionObj?.optString("target", "") ?: ""
            val hour = if (actionObj?.has("hour") == true) actionObj.optInt("hour") else null
            val minute = if (actionObj?.has("minute") == true) actionObj.optInt("minute") else null
            val seconds = if (actionObj?.has("seconds") == true) actionObj.optInt("seconds") else null
            val title = actionObj?.optString("title", "") ?: ""

            val suggestionsList = mutableListOf<String>()
            val suggArray = obj.optJSONArray("suggestions")
            if (suggArray != null) {
                for (i in 0 until suggArray.length()) {
                    suggestionsList.add(suggArray.getString(i))
                }
            }

            GeminiBrainResponse(
                spokenResponse = spoken.ifBlank { rawText },
                actionType = actionType,
                actionTarget = target,
                actionHour = hour,
                actionMinute = minute,
                actionSeconds = seconds,
                actionTitle = title,
                detectedLanguage = lang,
                suggestions = suggestionsList
            )
        } catch (e: Exception) {
            // If it returned normal conversational text instead of JSON
            GeminiBrainResponse(
                spokenResponse = rawText,
                actionType = "NONE",
                isRawText = true
            )
        }
    }

    private fun getBuildConfigKey(): String {
        return try {
            val field = BuildConfig::class.java.getField("GEMINI_API_KEY")
            (field.get(null) as? String) ?: ""
        } catch (e: Exception) {
            ""
        }
    }
}
