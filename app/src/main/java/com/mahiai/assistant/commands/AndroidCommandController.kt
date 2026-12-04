package com.mahiai.assistant.commands

import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.SystemClock
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import com.mahiai.assistant.domain.model.AndroidCommandRequest
import com.mahiai.assistant.domain.model.InstalledAppInfo
import com.mahiai.assistant.domain.model.MediaControlAction
import com.mahiai.assistant.domain.model.VoiceCommandOutcome
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class CommandExecutionResult(
    val success: Boolean,
    val message: String,
    val outcome: VoiceCommandOutcome
)

object VoiceCommandParser {

    fun parse(input: String, installedApps: List<InstalledAppInfo>): AndroidCommandRequest? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        val lower = trimmed.lowercase().replace(Regex("\\s+"), " ")

        // 1. Android OS restricted toggles — explain clearly & offer Settings panel fallback
        if (Regex("\\b(turn on|turn off|enable|disable|switch on|switch off)\\s+(wi-?fi|wifi)\\b").containsMatchIn(lower) ||
            lower == "wifi on" || lower == "wifi off"
        ) {
            return AndroidCommandRequest.RestrictedByAndroid(
                requestedAction = "Toggle Wi-Fi",
                explanation = "Android 10 and newer prevent third-party apps from changing Wi-Fi directly for your security. I can open Wi-Fi Settings so you can toggle it in one tap.",
                fallbackSettingsAction = Settings.ACTION_WIFI_SETTINGS,
                fallbackSettingsLabel = "Open Wi-Fi Settings"
            )
        }

        if (Regex("\\b(turn on|turn off|enable|disable|switch on|switch off)\\s+(mobile data|cellular data|data)\\b").containsMatchIn(lower)) {
            return AndroidCommandRequest.RestrictedByAndroid(
                requestedAction = "Toggle Mobile Data",
                explanation = "Android security policy does not allow assistant apps to toggle Mobile Data directly. I can open Network Settings for you.",
                fallbackSettingsAction = Settings.ACTION_WIRELESS_SETTINGS,
                fallbackSettingsLabel = "Open Network Settings"
            )
        }

        if (Regex("\\b(turn on|turn off|enable|disable|open|toggle)\\s+(airplane|flight)\\s*mode\\b").containsMatchIn(lower)) {
            return AndroidCommandRequest.RestrictedByAndroid(
                requestedAction = "Airplane Mode",
                explanation = "Android reserves Airplane Mode switching for system settings. I can open Airplane Settings for you.",
                fallbackSettingsAction = Settings.ACTION_AIRPLANE_MODE_SETTINGS,
                fallbackSettingsLabel = "Open Airplane Settings"
            )
        }

        if (Regex("\\b(turn on|turn off|enable|disable|switch on|switch off)\\s+bluetooth\\b").containsMatchIn(lower)) {
            return AndroidCommandRequest.RestrictedByAndroid(
                requestedAction = "Toggle Bluetooth",
                explanation = "Android requires direct confirmation in system settings to switch Bluetooth on or off. Let's open Bluetooth Settings.",
                fallbackSettingsAction = Settings.ACTION_BLUETOOTH_SETTINGS,
                fallbackSettingsLabel = "Open Bluetooth Settings"
            )
        }

        if (Regex("\\b(restart|reboot|shutdown|shut down|power off)\\s*(phone|device)?\\b").containsMatchIn(lower) ||
            lower.startsWith("uninstall ")
        ) {
            return AndroidCommandRequest.RestrictedByAndroid(
                requestedAction = "System Power / Uninstall",
                explanation = "Android does not permit assistant apps to power off, reboot, or silently uninstall apps without explicit system confirmation."
            )
        }

        // 2. Tell Current Time (fast local response, works offline & online)
        if (Regex("\\b(what time is it|what is the time|tell( me)?( the)?( current)? time|current time|time now)\\b").containsMatchIn(lower) ||
            lower == "time" || lower.contains("कति बज्यो") || lower.contains("कितना बजा") || lower.contains("समय")
        ) {
            return AndroidCommandRequest.TellTime
        }

        // 3. Flashlight control (supported via CameraManager.setTorchMode)
        if (Regex("\\b(turn on|switch on|enable)\\s+(the\\s+)?(flashlight|torch)\\b").containsMatchIn(lower) ||
            lower == "flashlight on" || lower == "torch on" || lower.contains("टर्च अन")
        ) {
            return AndroidCommandRequest.ToggleFlashlight(turnOn = true)
        }

        if (Regex("\\b(turn off|switch off|disable)\\s+(the\\s+)?(flashlight|torch)\\b").containsMatchIn(lower) ||
            lower == "flashlight off" || lower == "torch off" || lower.contains("टर्च अफ")
        ) {
            return AndroidCommandRequest.ToggleFlashlight(turnOn = false)
        }

        // 4. Media Pause / Resume / Next / Previous via Android Media Controls
        if (Regex("\\b(pause|stop)\\s+(the\\s+)?(music|media|song|track|audio|playback|video)\\b").containsMatchIn(lower) ||
            lower == "pause" || lower == "pause playback"
        ) {
            return AndroidCommandRequest.ControlMedia(MediaControlAction.PAUSE)
        }
        if (Regex("\\b(resume|continue|unpause)\\s+(the\\s+)?(music|media|song|track|audio|playback|video)\\b").containsMatchIn(lower) ||
            lower == "resume" || lower == "resume playback"
        ) {
            return AndroidCommandRequest.ControlMedia(MediaControlAction.RESUME)
        }
        if (Regex("\\b(next|skip)\\s+(the\\s+)?(music|song|track)\\b").containsMatchIn(lower)) {
            return AndroidCommandRequest.ControlMedia(MediaControlAction.NEXT)
        }
        if (Regex("\\b(previous|prev|back)\\s+(the\\s+)?(music|song|track)\\b").containsMatchIn(lower)) {
            return AndroidCommandRequest.ControlMedia(MediaControlAction.PREVIOUS)
        }

        // 5. Set an Alarm with time parsing (always requires user confirmation!)
        if (lower.contains("alarm") && (lower.contains("set") || lower.contains("wake") || lower.contains("create") || lower.contains("add"))) {
            val parsedTime = parseAlarmTime(lower)
            if (parsedTime != null) {
                return AndroidCommandRequest.SetAlarm(
                    hour24 = parsedTime.first,
                    minute = parsedTime.second
                )
            }
            return AndroidCommandRequest.SetAlarm(
                hour24 = 7,
                minute = 0
            )
        }

        // 6. Open Clock & Timers
        val timerDurationMatch = Regex("(?:set|start)\\s+(?:a\\s+)?timer\\s+(?:for\\s+)?(\\d+)\\s*(seconds?|secs?|s|minutes?|mins?|m|hours?|hrs?|h)\\b").find(lower)
        if (timerDurationMatch != null) {
            val amount = timerDurationMatch.groupValues[1].toIntOrNull()?.coerceAtLeast(1) ?: 60
            val unit = timerDurationMatch.groupValues[2]
            val seconds = when {
                unit.startsWith("h") -> amount * 3600
                unit.startsWith("m") -> amount * 60
                else -> amount
            }
            return AndroidCommandRequest.OpenClockOrTimer(
                showTimers = true,
                timerSeconds = seconds,
                timerLabel = "MAHI AI Timer"
            )
        }
        if (Regex("\\b(open|show|start)\\s+(the\\s+)?(timer|timers|stopwatch)\\b").containsMatchIn(lower)) {
            return AndroidCommandRequest.OpenClockOrTimer(showTimers = true)
        }
        if (Regex("\\b(open|show)\\s+(the\\s+)?(alarm|alarms|clock)\\b").containsMatchIn(lower)) {
            return AndroidCommandRequest.OpenClockOrTimer(showTimers = false)
        }

        // 7. YouTube launch / search
        val ytSearchMatch = Regex("(?:search\\s+youtube\\s+(?:for\\s+)?|play\\s+)(.+?)(?:\\s+on\\s+youtube)?$").find(lower)
        if (lower.contains("youtube")) {
            val cleanedQuery = when {
                lower.startsWith("search youtube for ") -> trimmed.substring("search youtube for ".length).trim()
                lower.startsWith("search youtube ") -> trimmed.substring("search youtube ".length).trim()
                ytSearchMatch != null && !lower.startsWith("open youtube") && !lower.startsWith("launch youtube") ->
                    ytSearchMatch.groupValues[1].trim()
                else -> null
            }?.takeIf { it.isNotBlank() && it.lowercase() != "youtube" }

            if (cleanedQuery != null) {
                return AndroidCommandRequest.OpenYouTube(searchQuery = cleanedQuery)
            }
            if (lower.contains("open") || lower.contains("launch") || lower.contains("start") || lower == "youtube") {
                return AndroidCommandRequest.OpenYouTube(searchQuery = null)
            }
        }

        // 8. Play music in supported music apps
        if (Regex("^play\\s+.+").containsMatchIn(lower) || lower == "open music") {
            val rawQuery = lower
                .removePrefix("play ")
                .replace(Regex("\\b(in|on)\\s+(spotify|youtube music|music|music app)\\b"), "")
                .trim()
                .takeIf { it.isNotBlank() && it != "music" && it != "some music" && it != "songs" }
            return AndroidCommandRequest.PlayMusic(query = rawQuery)
        }

        // 9. Open WhatsApp explicitly
        if (Regex("\\b(open|launch|start)\\s+whatsapp\\b").containsMatchIn(lower) || lower == "whatsapp") {
            return AndroidCommandRequest.OpenWhatsApp()
        }

        // 10. Web / Google Search
        val googlePrefixes = listOf(
            "search google for ",
            "search the web for ",
            "search web for ",
            "google search for ",
            "google search ",
            "search for ",
            "google "
        )
        for (prefix in googlePrefixes) {
            if (lower.startsWith(prefix)) {
                val query = trimmed.substring(prefix.length).trim()
                if (query.isNotEmpty()) {
                    return AndroidCommandRequest.SearchWeb(query)
                }
            }
        }

        // 11. Android Settings navigation
        if (lower.contains("settings") || lower.contains("सेटिङ") || lower.contains("सेटिंग")) {
            return when {
                lower.contains("wifi") || lower.contains("wi-fi") ->
                    AndroidCommandRequest.OpenSettingsPage("Wi-Fi Settings", Settings.ACTION_WIFI_SETTINGS)
                lower.contains("bluetooth") ->
                    AndroidCommandRequest.OpenSettingsPage("Bluetooth Settings", Settings.ACTION_BLUETOOTH_SETTINGS)
                lower.contains("display") || lower.contains("brightness") ->
                    AndroidCommandRequest.OpenSettingsPage("Display Settings", Settings.ACTION_DISPLAY_SETTINGS)
                lower.contains("battery") ->
                    AndroidCommandRequest.OpenSettingsPage("Battery Settings", Settings.ACTION_BATTERY_SAVER_SETTINGS)
                lower.contains("sound") || lower.contains("volume") ->
                    AndroidCommandRequest.OpenSettingsPage("Sound Settings", Settings.ACTION_SOUND_SETTINGS)
                lower.contains("location") || lower.contains("gps") ->
                    AndroidCommandRequest.OpenSettingsPage("Location Settings", Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                lower.contains("open") || lower.contains("launch") || lower.contains("show") || lower == "settings" ->
                    AndroidCommandRequest.OpenSettingsPage("Android Settings", Settings.ACTION_SETTINGS)
                else -> null
            }
        }

        // 12. Supported Phone Features (Dialer, Camera)
        if (Regex("\\b(open|launch|start)\\s+(the\\s+)?(dialer|phone app|phone)\\b").containsMatchIn(lower)) {
            return AndroidCommandRequest.OpenPhoneFeature("Phone Dialer", Intent.ACTION_DIAL)
        }
        if (Regex("\\b(open|launch|start)\\s+(the\\s+)?camera\\b").containsMatchIn(lower)) {
            return AndroidCommandRequest.OpenPhoneFeature("Camera", MediaStore.ACTION_IMAGE_CAPTURE)
        }

        // 13. Open installed apps by spoken name
        val openVerbs = listOf("open ", "launch ", "start ")
        val matchedVerb = openVerbs.firstOrNull { lower.startsWith(it) }
        if (matchedVerb != null) {
            val targetName = lower.removePrefix(matchedVerb).trim()
            if (targetName.length >= 2) {
                val exactApp = installedApps.firstOrNull { it.label.equals(targetName, ignoreCase = true) }
                val partialApp = exactApp ?: installedApps.firstOrNull {
                    it.label.lowercase().contains(targetName) || targetName.contains(it.label.lowercase())
                }
                if (partialApp != null) {
                    return AndroidCommandRequest.LaunchApp(
                        appName = partialApp.label,
                        packageName = partialApp.packageName
                    )
                }
            }
        }

        return null
    }

    private fun parseAlarmTime(lower: String): Pair<Int, Int>? {
        val match = Regex("\\b(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm|a\\.m\\.|p\\.m\\.)?\\b").find(lower) ?: return null
        val rawHour = match.groupValues[1].toIntOrNull() ?: return null
        val minute = (match.groupValues[2].toIntOrNull() ?: 0).coerceIn(0, 59)
        val meridiem = match.groupValues[3].replace(".", "")

        val hour24 = when {
            meridiem == "pm" && rawHour in 1..11 -> rawHour + 12
            meridiem == "am" && rawHour == 12 -> 0
            meridiem == "pm" && rawHour == 12 -> 12
            else -> rawHour.coerceIn(0, 23)
        }
        return hour24 to minute
    }
}

class AndroidCommandController(private val context: Context) {

    fun execute(request: AndroidCommandRequest): CommandExecutionResult {
        return when (request) {
            is AndroidCommandRequest.LaunchApp -> launchPackage(request.appName, request.packageName)
            is AndroidCommandRequest.OpenYouTube -> openYouTube(request.searchQuery)
            is AndroidCommandRequest.OpenWhatsApp -> openWhatsApp()
            is AndroidCommandRequest.SearchWeb -> searchWeb(request.query)
            is AndroidCommandRequest.OpenSettingsPage -> openSettingsPage(request.pageLabel, request.settingsAction)
            is AndroidCommandRequest.ToggleFlashlight -> toggleFlashlight(request.turnOn)
            is AndroidCommandRequest.PlayMusic -> playMusic(request.query)
            is AndroidCommandRequest.ControlMedia -> controlMedia(request.action)
            is AndroidCommandRequest.OpenClockOrTimer -> openClockOrTimer(request)
            is AndroidCommandRequest.SetAlarm -> setAlarm(request.hour24, request.minute, request.label)
            is AndroidCommandRequest.TellTime -> tellCurrentTime()
            is AndroidCommandRequest.OpenPhoneFeature -> openPhoneFeature(request.featureLabel, request.intentAction)
            is AndroidCommandRequest.RestrictedByAndroid -> CommandExecutionResult(
                success = false,
                message = request.explanation,
                outcome = VoiceCommandOutcome.RESTRICTED
            )
        }
    }

    fun openFallbackSettings(settingsAction: String): Boolean {
        return runCatching {
            val intent = Intent(settingsAction).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrElse {
            runCatching {
                val fallback = Intent(Settings.ACTION_SETTINGS).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
                true
            }.getOrDefault(false)
        }
    }

    private fun tellCurrentTime(): CommandExecutionResult {
        val timeText = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
        val dateText = SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Date())
        return CommandExecutionResult(
            success = true,
            message = "The current time is $timeText on $dateText.",
            outcome = VoiceCommandOutcome.EXECUTED
        )
    }

    private fun openWhatsApp(): CommandExecutionResult {
        val whatsappPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
        for (pkg in whatsappPackages) {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(pkg)
            if (launchIntent != null) {
                return runCatching {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(launchIntent)
                    CommandExecutionResult(
                        success = true,
                        message = "Opening WhatsApp now.",
                        outcome = VoiceCommandOutcome.EXECUTED
                    )
                }.getOrElse {
                    CommandExecutionResult(
                        success = false,
                        message = "WhatsApp could not be opened due to device permission settings.",
                        outcome = VoiceCommandOutcome.FAILED
                    )
                }
            }
        }
        return CommandExecutionResult(
            success = false,
            message = "WhatsApp does not appear to be installed on this device.",
            outcome = VoiceCommandOutcome.FAILED
        )
    }

    private fun playMusic(query: String?): CommandExecutionResult {
        return runCatching {
            val mediaSearchIntent = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (!query.isNullOrBlank()) {
                    putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
                    putExtra(android.app.SearchManager.QUERY, query)
                }
            }
            if (mediaSearchIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(mediaSearchIntent)
                val msg = if (query.isNullOrBlank()) {
                    "Opening your music app to start playback."
                } else {
                    "Playing \"$query\" in your supported music app."
                }
                return CommandExecutionResult(true, msg, VoiceCommandOutcome.EXECUTED)
            }

            // Try common supported music apps if generic search intent has no handler
            val musicPackages = listOf(
                "com.google.android.apps.youtube.music",
                "com.spotify.music",
                "com.sec.android.app.music"
            )
            for (pkg in musicPackages) {
                val appIntent = context.packageManager.getLaunchIntentForPackage(pkg)
                if (appIntent != null) {
                    appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(appIntent)
                    return CommandExecutionResult(
                        true,
                        "Opened your installed music player.",
                        VoiceCommandOutcome.EXECUTED
                    )
                }
            }

            CommandExecutionResult(
                false,
                "No supported music player app was found on this device.",
                VoiceCommandOutcome.FAILED
            )
        }.getOrElse {
            CommandExecutionResult(
                false,
                "Unable to start music playback right now.",
                VoiceCommandOutcome.FAILED
            )
        }
    }

    private fun controlMedia(action: MediaControlAction): CommandExecutionResult {
        return runCatching {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                ?: return CommandExecutionResult(
                    false,
                    "Android audio controls are unavailable on this device.",
                    VoiceCommandOutcome.FAILED
                )

            val keyCode = when (action) {
                MediaControlAction.PLAY -> KeyEvent.KEYCODE_MEDIA_PLAY
                MediaControlAction.PAUSE -> KeyEvent.KEYCODE_MEDIA_PAUSE
                MediaControlAction.RESUME -> KeyEvent.KEYCODE_MEDIA_PLAY
                MediaControlAction.NEXT -> KeyEvent.KEYCODE_MEDIA_NEXT
                MediaControlAction.PREVIOUS -> KeyEvent.KEYCODE_MEDIA_PREVIOUS
            }

            val eventTime = SystemClock.uptimeMillis()
            val downEvent = KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, keyCode, 0)
            val upEvent = KeyEvent(eventTime, eventTime, KeyEvent.ACTION_UP, keyCode, 0)
            audioManager.dispatchMediaKeyEvent(downEvent)
            audioManager.dispatchMediaKeyEvent(upEvent)

            val reply = when (action) {
                MediaControlAction.PAUSE ->
                    if (audioManager.isMusicActive) "Paused active media playback."
                    else "Sent pause signal to your active media session."
                MediaControlAction.PLAY,
                MediaControlAction.RESUME -> "Resumed media playback."
                MediaControlAction.NEXT -> "Skipped to the next track."
                MediaControlAction.PREVIOUS -> "Returned to the previous track."
            }
            CommandExecutionResult(true, reply, VoiceCommandOutcome.EXECUTED)
        }.getOrElse {
            CommandExecutionResult(
                false,
                "Android did not allow controlling background playback because no active media session responded.",
                VoiceCommandOutcome.RESTRICTED
            )
        }
    }

    private fun openClockOrTimer(request: AndroidCommandRequest.OpenClockOrTimer): CommandExecutionResult {
        return runCatching {
            val intent = when {
                request.timerSeconds != null -> Intent(AlarmClock.ACTION_SET_TIMER).apply {
                    putExtra(AlarmClock.EXTRA_LENGTH, request.timerSeconds)
                    putExtra(AlarmClock.EXTRA_MESSAGE, request.timerLabel ?: "MAHI AI Timer")
                    putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                }
                request.showTimers -> Intent(AlarmClock.ACTION_SHOW_TIMERS)
                else -> Intent(AlarmClock.ACTION_SHOW_ALARMS)
            }.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }

            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                val msg = when {
                    request.timerSeconds != null -> "Opened Clock to start your timer."
                    request.showTimers -> "Opening Timers now."
                    else -> "Opening Clock & Alarms now."
                }
                CommandExecutionResult(true, msg, VoiceCommandOutcome.EXECUTED)
            } else {
                CommandExecutionResult(
                    false,
                    "Clock or Timer app is unavailable on this device.",
                    VoiceCommandOutcome.FAILED
                )
            }
        }.getOrElse {
            CommandExecutionResult(
                false,
                "Unable to open Clock or Timer on this device.",
                VoiceCommandOutcome.FAILED
            )
        }
    }

    private fun setAlarm(hour24: Int, minute: Int, label: String): CommandExecutionResult {
        return runCatching {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra(AlarmClock.EXTRA_HOUR, hour24)
                putExtra(AlarmClock.EXTRA_MINUTES, minute)
                putExtra(AlarmClock.EXTRA_MESSAGE, label)
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
            }
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                CommandExecutionResult(
                    true,
                    "Opening Clock to confirm your alarm.",
                    VoiceCommandOutcome.EXECUTED
                )
            } else {
                CommandExecutionResult(
                    false,
                    "No Clock app found to set this alarm.",
                    VoiceCommandOutcome.FAILED
                )
            }
        }.getOrElse {
            CommandExecutionResult(
                false,
                "Alarm permission or Clock app is unavailable on this device.",
                VoiceCommandOutcome.FAILED
            )
        }
    }

    private fun launchPackage(appName: String, packageName: String): CommandExecutionResult {
        return runCatching {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
                ?: return CommandExecutionResult(
                    success = false,
                    message = "$appName could not be launched on this device.",
                    outcome = VoiceCommandOutcome.FAILED
                )
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            CommandExecutionResult(
                success = true,
                message = "Opening $appName now.",
                outcome = VoiceCommandOutcome.EXECUTED
            )
        }.getOrElse {
            CommandExecutionResult(
                success = false,
                message = "Unable to open $appName right now.",
                outcome = VoiceCommandOutcome.FAILED
            )
        }
    }

    private fun openYouTube(query: String?): CommandExecutionResult {
        val url = if (query.isNullOrBlank()) {
            "https://www.youtube.com"
        } else {
            "https://www.youtube.com/results?search_query=${Uri.encode(query)}"
        }
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            val msg = if (query.isNullOrBlank()) {
                "Opening YouTube now."
            } else {
                "Searching YouTube for \"$query\"."
            }
            CommandExecutionResult(true, msg, VoiceCommandOutcome.EXECUTED)
        }.getOrElse {
            CommandExecutionResult(
                false,
                "Could not open YouTube. Please make sure YouTube or a browser is installed.",
                VoiceCommandOutcome.FAILED
            )
        }
    }

    private fun searchWeb(query: String): CommandExecutionResult {
        val url = "https://www.google.com/search?q=${Uri.encode(query)}"
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            CommandExecutionResult(
                true,
                "Searching the web for \"$query\".",
                VoiceCommandOutcome.EXECUTED
            )
        }.getOrElse {
            CommandExecutionResult(
                false,
                "Could not open web search because no browser is available.",
                VoiceCommandOutcome.FAILED
            )
        }
    }

    private fun openSettingsPage(label: String, action: String): CommandExecutionResult {
        val opened = openFallbackSettings(action)
        return if (opened) {
            CommandExecutionResult(true, "Opening $label.", VoiceCommandOutcome.EXECUTED)
        } else {
            CommandExecutionResult(false, "Unable to open $label on this device.", VoiceCommandOutcome.FAILED)
        }
    }

    private fun toggleFlashlight(turnOn: Boolean): CommandExecutionResult {
        return runCatching {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
                ?: return CommandExecutionResult(
                    false,
                    "Flashlight service is unavailable on this device.",
                    VoiceCommandOutcome.FAILED
                )
            val torchCameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
            } ?: cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }

            if (torchCameraId == null) {
                CommandExecutionResult(
                    false,
                    "No camera flash hardware detected on this device.",
                    VoiceCommandOutcome.FAILED
                )
            } else {
                cameraManager.setTorchMode(torchCameraId, turnOn)
                CommandExecutionResult(
                    true,
                    if (turnOn) "Flashlight turned on." else "Flashlight turned off.",
                    VoiceCommandOutcome.EXECUTED
                )
            }
        }.getOrElse {
            CommandExecutionResult(
                false,
                "Could not control the flashlight because the camera hardware is busy.",
                VoiceCommandOutcome.FAILED
            )
        }
    }

    private fun openPhoneFeature(label: String, action: String): CommandExecutionResult {
        return runCatching {
            val intent = Intent(action).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(context.packageManager) == null) {
                CommandExecutionResult(
                    false,
                    "$label is not available on this device.",
                    VoiceCommandOutcome.FAILED
                )
            } else {
                context.startActivity(intent)
                CommandExecutionResult(true, "Opening $label now.", VoiceCommandOutcome.EXECUTED)
            }
        }.getOrElse {
            CommandExecutionResult(
                false,
                "Could not open $label on this device.",
                VoiceCommandOutcome.FAILED
            )
        }
    }
}
