package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.voice.VoiceLanguageHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("ALEXA", appName)
  }

  @Test
  fun `wake word detection works for English, Bengali, and Hindi`() {
    assertTrue(VoiceLanguageHelper.isWakeWord("Hey Alexa turn on flashlight"))
    assertTrue(VoiceLanguageHelper.isWakeWord("অ্যালেক্সা আলো জ্বালাও"))
    assertTrue(VoiceLanguageHelper.isWakeWord("अलेक्सा गाना बजाओ"))
  }

  @Test
  fun `language detector detects Bengali and Hindi accurately`() {
    assertEquals("bn-BD", VoiceLanguageHelper.detectLanguage("তুমি কেমন আছো"))
    assertEquals("hi-IN", VoiceLanguageHelper.detectLanguage("आप कैसे हैं"))
    assertEquals("en-US", VoiceLanguageHelper.detectLanguage("How are you today"))
  }
}
