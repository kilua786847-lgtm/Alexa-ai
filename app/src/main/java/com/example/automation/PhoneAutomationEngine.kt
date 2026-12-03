package com.example.automation

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import com.example.data.repository.AlexaRepository
import com.example.service.AlexaAccessibilityService
import com.example.service.AlexaReminderReceiver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar
import java.util.Locale

data class ActionResult(
    val success: Boolean,
    val message: String,
    val actionType: String,
    val needsConfirmation: Boolean = false,
    val confirmationTitle: String = "",
    val confirmationDescription: String = "",
    val onConfirm: (() -> ActionResult)? = null
)

class PhoneAutomationEngine(
    private val context: Context,
    private val repository: AlexaRepository
) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private val _isFlashlightOn = MutableStateFlow(false)
    val isFlashlightOn: StateFlow<Boolean> = _isFlashlightOn.asStateFlow()

    init {
        // Register camera torch callback if supported
        try {
            cameraManager.registerTorchCallback(object : CameraManager.TorchCallback() {
                override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
                    _isFlashlightOn.value = enabled
                }
            }, null)
        } catch (e: Exception) {
            // Ignore
        }
    }

    // 1. App Opener
    fun openApp(appNameQuery: String): ActionResult {
        val query = appNameQuery.lowercase(Locale.ROOT).trim()

        val knownPackages = mapOf(
            "youtube" to "com.google.android.youtube",
            "chrome" to "com.android.chrome",
            "whatsapp" to "com.whatsapp",
            "camera" to "com.google.android.GoogleCamera",
            "maps" to "com.google.android.apps.maps",
            "spotify" to "com.spotify.music",
            "calculator" to "com.google.android.calculator",
            "clock" to "com.google.android.deskclock",
            "calendar" to "com.google.android.calendar",
            "play store" to "com.android.vending",
            "settings" to "com.android.settings",
            "gmail" to "com.google.android.gm"
        )

        val pm = context.packageManager

        // Try direct match from known packages
        val packageFromKnown = knownPackages[query]
        if (packageFromKnown != null) {
            val launchIntent = pm.getLaunchIntentForPackage(packageFromKnown)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                return ActionResult(true, "Opening $query", "OPEN_APP")
            }
        }

        // Search through all installed applications
        try {
            val installedApps = pm.getInstalledApplications(PackageManager.GET_META_DATA)
            for (app in installedApps) {
                val label = pm.getApplicationLabel(app).toString().lowercase(Locale.ROOT)
                if (label.contains(query) || query.contains(label)) {
                    val launchIntent = pm.getLaunchIntentForPackage(app.packageName)
                    if (launchIntent != null) {
                        launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(launchIntent)
                        val actualName = pm.getApplicationLabel(app).toString()
                        return ActionResult(true, "Opening $actualName", "OPEN_APP")
                    }
                }
            }
        } catch (e: Exception) {
            // Ignore
        }

        // Fallback for camera
        if (query.contains("camera")) {
            return launchCamera()
        }

        return ActionResult(false, "Could not find an installed app matching \"$appNameQuery\"", "OPEN_APP")
    }

    // 2. Settings Navigator
    fun openSettings(target: String): ActionResult {
        val clean = target.lowercase(Locale.ROOT).trim()
        val action = when {
            clean.contains("wifi") || clean.contains("wi-fi") || clean.contains("internet") -> Settings.ACTION_WIFI_SETTINGS
            clean.contains("bluetooth") -> Settings.ACTION_BLUETOOTH_SETTINGS
            clean.contains("display") || clean.contains("screen") || clean.contains("brightness") -> Settings.ACTION_DISPLAY_SETTINGS
            clean.contains("sound") || clean.contains("volume") || clean.contains("audio") -> Settings.ACTION_SOUND_SETTINGS
            clean.contains("battery") || clean.contains("power") -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            clean.contains("airplane") || clean.contains("aeroplane") -> Settings.ACTION_AIRPLANE_MODE_SETTINGS
            clean.contains("date") || clean.contains("time") -> Settings.ACTION_DATE_SETTINGS
            clean.contains("accessibility") -> Settings.ACTION_ACCESSIBILITY_SETTINGS
            clean.contains("app") || clean.contains("application") -> Settings.ACTION_APPLICATION_SETTINGS
            clean.contains("location") || clean.contains("gps") -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }

        try {
            val intent = Intent(action).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            return ActionResult(true, "Navigating to settings", "OPEN_SETTINGS")
        } catch (e: Exception) {
            val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(fallback)
            return ActionResult(true, "Opening Settings", "OPEN_SETTINGS")
        }
    }

    // 3. Flashlight / Torch Control
    fun toggleFlashlight(forceState: Boolean? = null): ActionResult {
        return try {
            val cameraIdList = cameraManager.cameraIdList
            var backCameraId: String? = null
            for (id in cameraIdList) {
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                if (hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK) {
                    backCameraId = id
                    break
                }
            }

            if (backCameraId == null && cameraIdList.isNotEmpty()) {
                backCameraId = cameraIdList[0]
            }

            if (backCameraId != null) {
                val newState = forceState ?: !_isFlashlightOn.value
                cameraManager.setTorchMode(backCameraId, newState)
                _isFlashlightOn.value = newState
                val statusText = if (newState) "turned on" else "turned off"
                ActionResult(true, "Flashlight $statusText", "FLASHLIGHT")
            } else {
                ActionResult(false, "Flashlight hardware not available on this device", "FLASHLIGHT")
            }
        } catch (e: Exception) {
            ActionResult(false, "Flashlight error: ${e.localizedMessage}", "FLASHLIGHT")
        }
    }

    // 4. Volume Adjustment
    fun adjustVolume(command: String, percent: Int? = null): ActionResult {
        return try {
            val stream = AudioManager.STREAM_MUSIC
            val maxVol = audioManager.getStreamMaxVolume(stream)
            val currentVol = audioManager.getStreamVolume(stream)

            when {
                percent != null -> {
                    val target = ((percent / 100f) * maxVol).toInt().coerceIn(0, maxVol)
                    audioManager.setStreamVolume(stream, target, AudioManager.FLAG_SHOW_UI)
                    ActionResult(true, "Volume set to $percent%", "VOLUME")
                }
                command.contains("mute") || command.contains("silence") -> {
                    audioManager.setStreamVolume(stream, 0, AudioManager.FLAG_SHOW_UI)
                    ActionResult(true, "Media volume muted", "VOLUME")
                }
                command.contains("unmute") || command.contains("restore") -> {
                    val target = (maxVol * 0.4f).toInt()
                    audioManager.setStreamVolume(stream, target, AudioManager.FLAG_SHOW_UI)
                    ActionResult(true, "Media volume unmuted", "VOLUME")
                }
                command.contains("max") || command.contains("full") -> {
                    audioManager.setStreamVolume(stream, maxVol, AudioManager.FLAG_SHOW_UI)
                    ActionResult(true, "Volume set to maximum", "VOLUME")
                }
                command.contains("up") || command.contains("increase") || command.contains("louder") -> {
                    audioManager.adjustStreamVolume(stream, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                    ActionResult(true, "Volume raised", "VOLUME")
                }
                command.contains("down") || command.contains("decrease") || command.contains("lower") || command.contains("quieter") -> {
                    audioManager.adjustStreamVolume(stream, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                    ActionResult(true, "Volume lowered", "VOLUME")
                }
                else -> {
                    audioManager.adjustStreamVolume(stream, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                    ActionResult(true, "Volume adjusted", "VOLUME")
                }
            }
        } catch (e: Exception) {
            ActionResult(false, "Could not adjust volume: ${e.localizedMessage}", "VOLUME")
        }
    }

    // 5. Alarms & Timers
    fun setAlarm(hour: Int, minute: Int, message: String = "ALEXA Alarm"): ActionResult {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour)
                putExtra(AlarmClock.EXTRA_MINUTES, minute)
                putExtra(AlarmClock.EXTRA_MESSAGE, message)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            val timeString = String.format(Locale.getDefault(), "%02d:%02d", hour, minute)
            ActionResult(true, "Alarm scheduled for $timeString", "ALARM")
        } catch (e: Exception) {
            ActionResult(false, "Could not schedule alarm: ${e.localizedMessage}", "ALARM")
        }
    }

    fun setTimer(seconds: Int, message: String = "ALEXA Timer"): ActionResult {
        return try {
            val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
                putExtra(AlarmClock.EXTRA_LENGTH, seconds)
                putExtra(AlarmClock.EXTRA_MESSAGE, message)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            ActionResult(true, "Timer set for ${seconds / 60} minutes", "TIMER")
        } catch (e: Exception) {
            ActionResult(false, "Could not set timer: ${e.localizedMessage}", "TIMER")
        }
    }

    // 6. Reminders
    suspend fun scheduleReminder(title: String, delayMinutes: Int = 10): ActionResult {
        return try {
            val dueTime = System.currentTimeMillis() + (delayMinutes * 60 * 1000L)
            val reminderId = repository.saveReminder(title, dueTime).toInt()

            val intent = Intent(context, AlexaReminderReceiver::class.java).apply {
                putExtra(AlexaReminderReceiver.EXTRA_REMINDER_ID, reminderId)
                putExtra(AlexaReminderReceiver.EXTRA_REMINDER_TITLE, title)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                reminderId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, dueTime, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, dueTime, pendingIntent)
            }

            ActionResult(true, "Reminder set for \"$title\" in $delayMinutes minutes", "REMINDER")
        } catch (e: Exception) {
            ActionResult(false, "Could not set reminder: ${e.localizedMessage}", "REMINDER")
        }
    }

    // 7. Camera Launch
    fun launchCamera(): ActionResult {
        return try {
            val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            ActionResult(true, "Camera opened", "CAMERA")
        } catch (e: Exception) {
            val fallback = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(fallback)
            ActionResult(true, "Opening camera", "CAMERA")
        }
    }

    // 8. Dialer / Contacts (With Security Confirmation)
    fun dialNumber(phoneNumber: String, contactName: String? = null): ActionResult {
        val cleanNumber = phoneNumber.replace(Regex("[^0-9+*#]"), "")
        val target = contactName ?: cleanNumber

        // Ask for confirmation before calling per requirement #4:
        // "Ask for confirmation before sending messages, making calls, deleting files, making purchases or performing sensitive actions."
        return ActionResult(
            success = true,
            message = "Please confirm: do you want to dial $target?",
            actionType = "DIAL",
            needsConfirmation = true,
            confirmationTitle = "Confirm Phone Call",
            confirmationDescription = "Call $target ($cleanNumber)?",
            onConfirm = {
                try {
                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanNumber")).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK
                    }
                    context.startActivity(intent)
                    ActionResult(true, "Dialing $target", "DIAL")
                } catch (e: Exception) {
                    ActionResult(false, "Could not open dialer: ${e.localizedMessage}", "DIAL")
                }
            }
        )
    }

    fun openContacts(): ActionResult {
        return try {
            val intent = Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            ActionResult(true, "Opening Contacts", "CONTACTS")
        } catch (e: Exception) {
            ActionResult(false, "Could not open contacts: ${e.localizedMessage}", "CONTACTS")
        }
    }

    // 9. Internet Search
    fun searchInternet(query: String): ActionResult {
        return try {
            val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra(SearchManager.QUERY, query)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            ActionResult(true, "Searching Google for \"$query\"", "WEB_SEARCH")
        } catch (e: Exception) {
            val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(browserIntent)
            ActionResult(true, "Searching web for \"$query\"", "WEB_SEARCH")
        }
    }

    // 10. Notes Creation
    suspend fun createNote(title: String, content: String): ActionResult {
        return try {
            val finalTitle = title.ifBlank { "Voice Note - ${Calendar.getInstance().time}" }
            repository.saveNote(finalTitle, content, "Voice Note")
            ActionResult(true, "Note \"$finalTitle\" saved successfully", "NOTE")
        } catch (e: Exception) {
            ActionResult(false, "Could not save note: ${e.localizedMessage}", "NOTE")
        }
    }

    // 11. Media Playback Controls
    fun controlMedia(command: String): ActionResult {
        val keyCode = when {
            command.contains("next") || command.contains("skip") -> KeyEvent.KEYCODE_MEDIA_NEXT
            command.contains("prev") || command.contains("previous") || command.contains("back") -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
            command.contains("stop") -> KeyEvent.KEYCODE_MEDIA_STOP
            else -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
        }

        return try {
            audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
            val actionName = when (keyCode) {
                KeyEvent.KEYCODE_MEDIA_NEXT -> "Playing next track"
                KeyEvent.KEYCODE_MEDIA_PREVIOUS -> "Playing previous track"
                KeyEvent.KEYCODE_MEDIA_STOP -> "Media stopped"
                else -> "Play / Pause media toggled"
            }
            ActionResult(true, actionName, "MEDIA_CONTROL")
        } catch (e: Exception) {
            ActionResult(false, "Media control failed: ${e.localizedMessage}", "MEDIA_CONTROL")
        }
    }

    // 12. Accessibility System Navigation
    fun performAccessibilityAction(actionType: String): ActionResult {
        val service = AlexaAccessibilityService.instance
        if (service == null) {
            return ActionResult(
                success = false,
                message = "Alexa Accessibility Service is not enabled. Please enable it in Settings > Accessibility to allow hands-free navigation.",
                actionType = "ACCESSIBILITY"
            )
        }

        val success = when (actionType.lowercase(Locale.ROOT)) {
            "home" -> service.goHome()
            "back" -> service.goBack()
            "recents", "recent" -> service.showRecents()
            "notifications", "notification" -> service.openNotifications()
            "quick_settings" -> service.openQuickSettings()
            "lock" -> service.lockScreen()
            else -> false
        }

        return if (success) {
            ActionResult(true, "Action executed", "ACCESSIBILITY")
        } else {
            ActionResult(false, "Could not perform navigation gesture", "ACCESSIBILITY")
        }
    }
}
