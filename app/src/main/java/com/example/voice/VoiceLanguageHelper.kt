package com.example.voice

import java.util.Locale

object VoiceLanguageHelper {

    val SUPPORTED_LANGUAGES = listOf(
        LanguageOption("Auto Detect", "auto", "Auto"),
        LanguageOption("English (US)", "en-US", "English"),
        LanguageOption("বাংলা (Bengali)", "bn-BD", "বাংলা"),
        LanguageOption("हिन्दी (Hindi)", "hi-IN", "हिन्दी")
    )

    data class LanguageOption(
        val displayName: String,
        val tag: String,
        val nativeName: String
    )

    fun detectLanguage(text: String, preferredTag: String = "auto"): String {
        if (preferredTag != "auto") return preferredTag

        var bengaliCharCount = 0
        var hindiCharCount = 0
        var latinCharCount = 0

        for (ch in text) {
            when (ch.code) {
                in 0x0980..0x09FF -> bengaliCharCount++ // Bengali Unicode block
                in 0x0900..0x097F -> hindiCharCount++   // Devanagari Unicode block
                in 'a'.code..'z'.code, in 'A'.code..'Z'.code -> latinCharCount++
            }
        }

        return when {
            bengaliCharCount > hindiCharCount && bengaliCharCount > 0 -> "bn-BD"
            hindiCharCount > bengaliCharCount && hindiCharCount > 0 -> "hi-IN"
            else -> "en-US"
        }
    }

    fun getLocaleForTag(tag: String): Locale {
        return when (tag) {
            "bn-BD" -> Locale("bn", "BD")
            "bn-IN" -> Locale("bn", "IN")
            "hi-IN" -> Locale("hi", "IN")
            else -> Locale.US
        }
    }

    fun isWakeWord(text: String): Boolean {
        val clean = text.lowercase(Locale.ROOT).trim()
        val keywords = listOf(
            "hey alexa", "alexa", "hi alexa", "hello alexa", "ok alexa",
            "অ্যালেক্সা", "হে অ্যালেক্সা", "হ্যালো অ্যালেক্সা",
            "अलेक्सा", "हे अलेक्सा", "नमस्ते अलेक्सा"
        )
        return keywords.any { clean.contains(it) }
    }

    fun extractCommandAfterWakeWord(text: String): String {
        val clean = text.trim()
        val lower = clean.lowercase(Locale.ROOT)
        val triggers = listOf(
            "hey alexa", "alexa", "hi alexa", "hello alexa", "ok alexa",
            "অ্যালেক্সা", "হে অ্যালেক্সা", "হ্যালো অ্যালেক্সা",
            "अलेक्सा", "हे अलेक्सा"
        )
        for (trigger in triggers) {
            val idx = lower.indexOf(trigger)
            if (idx != -1) {
                val after = clean.substring(idx + trigger.length).trim()
                if (after.startsWith(",") || after.startsWith(".")) {
                    return after.substring(1).trim()
                }
                return after
            }
        }
        return clean
    }
}
