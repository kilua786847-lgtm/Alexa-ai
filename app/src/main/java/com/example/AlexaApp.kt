package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.example.data.local.AlexaDatabase
import com.example.data.preferences.AlexaPreferences
import com.example.data.repository.AlexaRepository

class AlexaApp : Application() {

    lateinit var database: AlexaDatabase
        private set
    lateinit var repository: AlexaRepository
        private set
    lateinit var preferences: AlexaPreferences
        private set

    companion object {
        const val CHANNEL_VOICE_SERVICE = "channel_alexa_voice_service"
        const val CHANNEL_REMINDERS = "channel_alexa_reminders"
        lateinit var instance: AlexaApp
            private set
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        database = AlexaDatabase.getDatabase(this)
        repository = AlexaRepository(database.alexaDao())
        preferences = AlexaPreferences(this)

        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val voiceChannel = NotificationChannel(
                CHANNEL_VOICE_SERVICE,
                getString(R.string.channel_voice_service),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shows when background voice wake word listening is running"
                setShowBadge(false)
            }

            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                getString(R.string.channel_reminders),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for ALARM and Reminders set with ALEXA"
                enableVibration(true)
            }

            notificationManager.createNotificationChannel(voiceChannel)
            notificationManager.createNotificationChannel(reminderChannel)
        }
    }
}
