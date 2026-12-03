package com.example.ai

import com.example.voice.VoiceLanguageHelper
import java.util.Locale

object LocalNluParser {

    fun parseLocalIntent(rawInput: String): GeminiBrainResponse? {
        val query = rawInput.lowercase(Locale.ROOT).trim()
        val detectedLang = VoiceLanguageHelper.detectLanguage(rawInput)

        // 1. Flashlight
        if (query.contains("flashlight") || query.contains("torch") ||
            query.contains("টর্চ") || query.contains("আলো") ||
            query.contains("टॉर्च") || query.contains("फ्लैशलाइट")
        ) {
            val isOff = query.contains("off") || query.contains("বন্ধ") || query.contains("নিভিয়ে") || query.contains("बंद")
            val target = if (isOff) "off" else "on"
            val response = when (detectedLang) {
                "bn-BD" -> if (isOff) "টর্চ বন্ধ করছি।" else "টর্চ জ্বালিয়ে দিচ্ছি।"
                "hi-IN" -> if (isOff) "फ्लैशलाइट बंद कर दी है।" else "फ्लैशलाइट चालू कर दी है।"
                else -> if (isOff) "Turning off the flashlight." else "Turning on the flashlight."
            }
            return GeminiBrainResponse(
                spokenResponse = response,
                actionType = "FLASHLIGHT",
                actionTarget = target,
                detectedLanguage = detectedLang,
                suggestions = listOf("Adjust volume", "Open camera", "Check notes")
            )
        }

        // 2. Volume
        if (query.contains("volume") || query.contains("sound") ||
            query.contains("ভলিউম") || query.contains("আওয়াজ") || query.contains("সাউন্ড") ||
            query.contains("वॉल्यूम") || query.contains("आवाज़")
        ) {
            val direction = when {
                query.contains("mute") || query.contains("মিউট") || query.contains("म्यूट") -> "mute"
                query.contains("unmute") || query.contains("अनम्यूट") -> "unmute"
                query.contains("max") || query.contains("ফুল") || query.contains("फुल") -> "max"
                query.contains("down") || query.contains("low") || query.contains("কমাও") || query.contains("कम") -> "down"
                else -> "up"
            }
            val response = when (detectedLang) {
                "bn-BD" -> "ভলিউম পরিবর্তন করছি।"
                "hi-IN" -> "वॉल्यूम एडजस्ट कर दिया है।"
                else -> "Adjusting volume for you."
            }
            return GeminiBrainResponse(
                spokenResponse = response,
                actionType = "VOLUME",
                actionTarget = direction,
                detectedLanguage = detectedLang
            )
        }

        // 3. Camera
        if (query.contains("camera") || query.contains("take photo") || query.contains("take a picture") ||
            query.contains("ক্যামেরা") || query.contains("ছবি তোলো") ||
            query.contains("कैमरा") || query.contains("फोटो खींचो")
        ) {
            val response = when (detectedLang) {
                "bn-BD" -> "ক্যামেরা খুলে দিচ্ছি।"
                "hi-IN" -> "कैमरा खोल रही हूँ।"
                else -> "Opening camera for you."
            }
            return GeminiBrainResponse(
                spokenResponse = response,
                actionType = "CAMERA",
                actionTarget = "open",
                detectedLanguage = detectedLang
            )
        }

        // 4. Open Apps
        val appMatches = listOf(
            "youtube" to listOf("youtube", "ইউটিউব", "यूट्यूब"),
            "chrome" to listOf("chrome", "browser", "ক্রোম", "ব্রাউজার", "क्रोम"),
            "whatsapp" to listOf("whatsapp", "হোয়াটসঅ্যাপ", "व्हाट्सएप"),
            "spotify" to listOf("spotify", "স্পটিফাই", "स्पॉटीफाई"),
            "settings" to listOf("settings", "সেটিংস", "सेटिंग्स"),
            "calculator" to listOf("calculator", "ক্যালকুলেটর", "कैलकुलेटर"),
            "clock" to listOf("clock", "ঘড়ি", "घड़ी"),
            "maps" to listOf("maps", "গুগল ম্যাপ", "ম্যাপ", "मैप")
        )

        for ((appName, triggers) in appMatches) {
            if (triggers.any { query.contains(it) }) {
                val response = when (detectedLang) {
                    "bn-BD" -> "$appName খুলে দিচ্ছি।"
                    "hi-IN" -> "$appName खोल रही हूँ।"
                    else -> "Opening $appName now."
                }
                return GeminiBrainResponse(
                    spokenResponse = response,
                    actionType = "OPEN_APP",
                    actionTarget = appName,
                    detectedLanguage = detectedLang
                )
            }
        }

        // 5. System Navigation
        if (query.contains("go home") || query.contains("home screen") || query.contains("হোমে যাও") || query.contains("होम जाओ")) {
            return GeminiBrainResponse(
                spokenResponse = if (detectedLang == "bn-BD") "হোম স্ক্রিনে যাচ্ছি।" else if (detectedLang == "hi-IN") "होम स्क्रीन पर जा रही हूँ।" else "Going to home screen.",
                actionType = "ACCESSIBILITY",
                actionTarget = "home",
                detectedLanguage = detectedLang
            )
        }
        if (query.contains("go back") || query.contains("ব্যাক যাও") || query.contains("पीछे जाओ")) {
            return GeminiBrainResponse(
                spokenResponse = if (detectedLang == "bn-BD") "ফিরে যাচ্ছি।" else if (detectedLang == "hi-IN") "वापस जा रही हूँ।" else "Going back.",
                actionType = "ACCESSIBILITY",
                actionTarget = "back",
                detectedLanguage = detectedLang
            )
        }
        if (query.contains("recent apps") || query.contains("recents") || query.contains("রিসেন্ট অ্যাপস") || query.contains("हाल के ऐप्स")) {
            return GeminiBrainResponse(
                spokenResponse = if (detectedLang == "bn-BD") "রিসেন্ট অ্যাপস দেখাচ্ছি।" else if (detectedLang == "hi-IN") "हाल के ऐप्स दिखा रही हूँ।" else "Showing recent apps.",
                actionType = "ACCESSIBILITY",
                actionTarget = "recents",
                detectedLanguage = detectedLang
            )
        }

        // 6. Media Playback
        if (query.contains("play music") || query.contains("pause music") || query.contains("next song") ||
            query.contains("গান চালাও") || query.contains("গান বন্ধ") ||
            query.contains("गाना बजाओ") || query.contains("गाना रोको")
        ) {
            val cmd = when {
                query.contains("next") || query.contains("পরের") || query.contains("अगला") -> "next"
                query.contains("pause") || query.contains("stop") || query.contains("বন্ধ") || query.contains("रोको") -> "pause"
                else -> "play"
            }
            val response = when (detectedLang) {
                "bn-BD" -> "মিডিয়া নিয়ন্ত্রণ করছি।"
                "hi-IN" -> "म्यूजिक कंट्रोल कर रही हूँ।"
                else -> "Controlling media playback."
            }
            return GeminiBrainResponse(
                spokenResponse = response,
                actionType = "MEDIA",
                actionTarget = cmd,
                detectedLanguage = detectedLang
            )
        }

        // 7. Identity & Self Introduction
        if (query.contains("who are you") || query.contains("your name") ||
            query.contains("তুমি কে") || query.contains("তোমার নাম") ||
            query.contains("तुम कौन हो") || query.contains("तुम्हारा नाम")
        ) {
            val response = when (detectedLang) {
                "bn-BD" -> "আমি অ্যালেক্সা, আপনার নিজস্ব ভয়েস-নিয়ন্ত্রিত এআই সহকারী। আমি আপনার ফোন কন্ট্রোল করতে, প্রশ্নের উত্তর দিতে এবং দৈনন্দিন কাজে সাহায্য করতে প্রস্তুত।"
                "hi-IN" -> "मैं अलेक्सा हूँ, आपकी पर्सनल वॉयस-कंट्रोल्ड एआई असिस्टेंट। मैं आपके फोन को कंट्रोल करने, सवालों के जवाब देने और मदद के लिए हमेशा तैयार हूँ।"
                else -> "I am ALEXA, your personal AI voice assistant. I can control your phone, answer questions, take notes, and help manage your daily tasks!"
            }
            return GeminiBrainResponse(
                spokenResponse = response,
                actionType = "NONE",
                detectedLanguage = detectedLang,
                suggestions = listOf("Turn on flashlight", "Open YouTube", "Set an alarm", "Show settings")
            )
        }

        // 8. Help & Capabilities
        if (query.contains("help") || query.contains("what can you do") ||
            query.contains("সাহায্য") || query.contains("কি করতে পারো") ||
            query.contains("मदद") || query.contains("क्या कर सकती हो")
        ) {
            val response = when (detectedLang) {
                "bn-BD" -> "আমি ইউটিউব, ক্যামেরা সহ যেকোনো অ্যাপ খুলতে পারি, টর্চ ও ভলিউম নিয়ন্ত্রণ করতে পারি, অ্যালার্ম দিতে পারি এবং বুদ্ধিমান কথোপকথন চালাতে পারি।"
                "hi-IN" -> "मैं यूट्यूब, कैमरा और कोई भी ऐप खोल सकती हूँ, फ्लैशलाइट और वॉल्यूम कंट्रोल कर सकती हूँ, अलार्म लगा सकती हूँ और आपके सवालों के जवाब दे सकती हूँ।"
                else -> "I can open apps, control your flashlight and volume, set alarms, take voice notes, search the web, and answer questions using Google Gemini AI!"
            }
            return GeminiBrainResponse(
                spokenResponse = response,
                actionType = "NONE",
                detectedLanguage = detectedLang,
                suggestions = listOf("Flashlight on", "Set 5 minute timer", "Open Chrome", "Who created you?")
            )
        }

        // If no local offline command matches
        return null
    }
}
