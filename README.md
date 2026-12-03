# ALEXA – Advanced Personal AI Voice Assistant for Android

ALEXA is a comprehensive, production-grade Android AI Assistant application powered by Google Gemini API, Jetpack Compose, Android Speech Recognition, Text-to-Speech with natural female vocal tuning, hands-free "Hey Alexa" wake-word detection, and real Android phone automation.

---

## 🌟 Key Features

### 1. 3D Animated Female AI Avatar
- Displayed prominently in the center of the Home screen.
- **Lip-Sync**: Real-time mouth movements synchronized with voice speech audio level.
- **Eye Blinking**: Periodic smooth eyelid animation.
- **Dynamic States**:
  - `IDLE`: Subtle breathing floating motion and soft ambient neon cyan aura.
  - `LISTENING`: Expanding radiant sonic rings responding to live microphone audio level (RMS dB).
  - `THINKING`: Orbiting violet neural particle sparkles and frequency halo.
  - `SPEAKING`: Voice waveform energy ribbons and animated mouth articulation.
- **Interactive**: Tap her face to activate voice listening or interrupt speech.

### 2. Hands-Free Wake Word Detection ("Hey Alexa")
- Recognizes:
  - English: `"Hey Alexa"`, `"Alexa"`, `"Hello Alexa"`
  - Bengali: `"অ্যালেক্সা"`, `"হে অ্যালেক্সা"`
  - Hindi: `"अलेक्सा"`, `"हे अलेक्सा"`
- Plays synthesized activation chime.
- Supports background activation via Android Foreground Service with persistent status notification.

### 3. Voice Assistant & Multilingual Intelligence
- **Multilingual Support**: Fluently understands and responds in **Bengali (বাংলা)**, **Hindi (हिन्दी)**, and **English**.
- **Voice Interruption**: User can tap or speak at any moment to stop assistant speech.
- **Female Voice Tuning**: Prioritizes female TTS voice models with enhanced pitch and cadence.
- **Voice Waveform Visualizer**: Smooth sinusoidal neon waves responding to live speech.

### 4. Android Phone Automation
- **Open Installed Apps**: YouTube, Camera, WhatsApp, Spotify, Chrome, Settings, Calculator, Clock, Calendar, etc.
- **System Settings**: Wi-Fi, Bluetooth, Display, Sound, Battery, Airplane Mode, Date & Time, Accessibility.
- **Flashlight Control**: Real hardware torch toggle (`CameraManager.setTorchMode`).
- **Volume Adjustment**: Media volume up, down, mute, unmute, max, or exact percentage.
- **Alarms & Timers**: Native Android `AlarmClock` and exact `AlarmManager` reminders.
- **Camera & Photos**: Launch camera for quick capture.
- **Dialer & Contacts**: Dial phone numbers with safety confirmation prompt.
- **Web Search**: Google search queries.
- **Voice Notes**: Create and persist voice notes directly in Room database.
- **Media Controls**: Play/pause, next track, previous track via `AudioManager`.
- **Accessibility Automation**: Hands-free system navigation (`AlexaAccessibilityService` for Home, Back, Recents, Notifications) with user permission.

### 5. Gemini AI Brain
- Google Gemini 2.5 Flash / 1.5 Flash integration via OkHttp.
- Natural language NLU parser + conversational context memory from Room database.
- Settings page for entering and updating personal Gemini API keys securely.
- Offline NLU fallback engine for instant device control even without internet or API key.

---

## 🛠️ Tech Stack & Architecture

- **Language**: Kotlin 100%
- **UI Toolkit**: Jetpack Compose with Material Design 3
- **Architecture**: MVVM (Model-View-ViewModel) + Repository Pattern
- **Persistence**: Room Database (Conversations, Notes, Reminders) + DataStore Preferences (Settings)
- **Voice**: Android `SpeechRecognizer` + Android `TextToSpeech`
- **Audio Processing**: Custom synthesized multi-tone audio engine
- **Asynchronous**: Kotlin Coroutines & Flow

---

## 🚀 Build & Installation

### Option 1: Gradle Build via Command Line
```bash
gradle :app:assembleDebug
```
The generated APK will be at:
`app/build/outputs/apk/debug/app-debug.apk`

### Option 2: Cloud CI Build via GitHub Actions
A workflow is configured in `.github/workflows/build-apk.yml` that builds and packages the APK artifact on every push.

---

## 🔑 Gemini API Key Configuration

1. Launch the app and tap **Settings** in the bottom navigation.
2. Enter your Gemini API key from [Google AI Studio](https://aistudio.google.com).
3. Tap **Save Key** and **Test Connection**.
4. (Optional) In development environments, inject `GEMINI_API_KEY` via `.env` file or AI Studio Secrets panel.
