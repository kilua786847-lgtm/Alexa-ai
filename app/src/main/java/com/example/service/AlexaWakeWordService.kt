package com.example.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.app.NotificationCompat
import com.example.AlexaApp
import com.example.MainActivity
import com.example.R
import com.example.voice.SoundEffectPlayer
import com.example.voice.VoiceLanguageHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AlexaWakeWordService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.Main)
    private var restartListeningJob: Job? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var soundPlayer: SoundEffectPlayer? = null
    private var isServiceRunning = false

    companion object {
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "com.example.alexa.ACTION_START_WAKE_SERVICE"
        const val ACTION_STOP = "com.example.alexa.ACTION_STOP_WAKE_SERVICE"
        const val ACTION_WAKE_WORD_DETECTED = "com.example.alexa.ACTION_WAKE_WORD_DETECTED"
        const val EXTRA_DETECTED_COMMAND = "extra_detected_command"

        fun start(context: Context) {
            val intent = Intent(context, AlexaWakeWordService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, AlexaWakeWordService::class.java).apply {
                action = ACTION_STOP
            }
            context.stopService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        soundPlayer = SoundEffectPlayer()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundServiceWithNotification()
        if (!isServiceRunning) {
            isServiceRunning = true
            initContinuousListening()
        }

        return START_STICKY
    }

    private fun startForegroundServiceWithNotification() {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingOpenApp = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val stopIntent = Intent(this, AlexaWakeWordService::class.java).apply {
            action = ACTION_STOP
        }
        val pendingStop = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification: Notification = NotificationCompat.Builder(this, AlexaApp.CHANNEL_VOICE_SERVICE)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.wake_word_notification_title))
            .setContentText(getString(R.string.wake_word_notification_text))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setContentIntent(pendingOpenApp)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop Listening", pendingStop)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                )
            } else {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                )
            }
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun initContinuousListening() {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return

        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}

                override fun onError(error: Int) {
                    scheduleNextListeningCycle(delayMs = 1200)
                }

                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        checkWakeWordAndTrigger(matches[0])
                    }
                    scheduleNextListeningCycle(delayMs = 600)
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    if (!matches.isNullOrEmpty()) {
                        val text = matches[0]
                        if (VoiceLanguageHelper.isWakeWord(text)) {
                            checkWakeWordAndTrigger(text)
                        }
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        startListeningLoop()
    }

    private fun startListeningLoop() {
        if (!isServiceRunning) return
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            scheduleNextListeningCycle(delayMs = 1500)
        }
    }

    private fun scheduleNextListeningCycle(delayMs: Long) {
        restartListeningJob?.cancel()
        if (!isServiceRunning) return

        restartListeningJob = serviceScope.launch {
            delay(delayMs)
            if (isActive && isServiceRunning) {
                startListeningLoop()
            }
        }
    }

    private fun checkWakeWordAndTrigger(speechText: String) {
        if (VoiceLanguageHelper.isWakeWord(speechText)) {
            soundPlayer?.playWakeActivationSound()

            val extractedCommand = VoiceLanguageHelper.extractCommandAfterWakeWord(speechText)

            // Open or bring MainActivity to front
            val launchIntent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                action = ACTION_WAKE_WORD_DETECTED
                putExtra(EXTRA_DETECTED_COMMAND, extractedCommand)
            }
            startActivity(launchIntent)
        }
    }

    override fun onDestroy() {
        isServiceRunning = false
        restartListeningJob?.cancel()
        try {
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            // Ignore
        }
        soundPlayer?.release()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
