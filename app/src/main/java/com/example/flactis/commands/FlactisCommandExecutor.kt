package com.example.flactis.commands

import android.content.Context
import android.media.AudioManager
import com.example.flactis.accessibility.FlactisAccessibilityService
import com.example.flactis.applications.InstalledAppsManager
import com.example.flactis.browser.BrowserControlManager
import com.example.flactis.calls.CallsContactsManager
import com.example.flactis.core.FlactisSettingsState
import com.example.flactis.files.CameraMediaManager
import com.example.flactis.files.FilesGalleryManager
import com.example.flactis.memory.MemoryCategory
import com.example.flactis.memory.MemoryRepository
import com.example.flactis.memory.ReminderEntity
import com.example.flactis.messaging.MessagingChannel
import com.example.flactis.messaging.MessagingManager
import com.example.flactis.music.MusicManager
import com.example.flactis.notifications.FlactisNotificationListenerService
import com.example.flactis.reminders.ReminderScheduler
import com.example.flactis.settings.SystemControlManager
import com.example.flactis.social.SocialControlManager
import com.example.flactis.youtube.YouTubeControlManager
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class FlactisCommandExecutor(
    private val context: Context,
    private val engine: RuleBasedCommandEngine,
    private val appsManager: InstalledAppsManager,
    private val systemControlManager: SystemControlManager,
    private val callsManager: CallsContactsManager,
    private val messagingManager: MessagingManager,
    private val browserManager: BrowserControlManager,
    private val youTubeManager: YouTubeControlManager,
    private val musicManager: MusicManager,
    private val socialManager: SocialControlManager,
    private val filesManager: FilesGalleryManager,
    private val cameraMediaManager: CameraMediaManager,
    private val memoryRepository: MemoryRepository,
    private val onStartTimer: (Long, String) -> Unit,
    private val onSetDarkModePreference: (Boolean) -> Unit,
    private val onLockAssistant: () -> Unit,
    private val onStopSpeaking: () -> Unit
) {
    suspend fun processInput(
        rawInput: String,
        settings: FlactisSettingsState,
        bypassConfirmation: Boolean = false
    ): CommandExecutionResult {
        // Step 3: Language Detection
        val respLang = PersonalityResponder.detectResponseLanguage(rawInput, settings.language)

        // Check if whole input matches a Smart Routine first (built-in or custom)
        val customRoutines = RoutinesRegistry.parseCustomRoutines(settings.customRoutinesJson)
        val directRoutine = RoutinesRegistry.findRoutineByQuery(rawInput, customRoutines)

        // Step 4 & 5: Intent Recognition & Classification (single or multi-command chain)
        val chain = if (directRoutine != null) {
            listOf(
                ParsedCommand(
                    rawInput = rawInput,
                    normalizedCommand = directRoutine.name,
                    intent = CommandIntent.RUN_ROUTINE,
                    confidence = 0.96f,
                    args = mapOf("routineName" to directRoutine.name),
                    category = CommandCategory.AUTOMATION_MEMORY
                )
            )
        } else {
            engine.parseCommandChain(
                rawInput = rawInput,
                customWakePhrases = settings.customWakePhrases,
                confirmSensitiveCommands = settings.confirmSensitiveCommands
            )
        }

        val first = chain.first()
        if (chain.size == 1 && (first.intent == CommandIntent.UNCERTAIN || first.intent == CommandIntent.UNKNOWN)) {
            val rawMsg = first.suggestionHint ?: "Please repeat your command clearly."
            val formatted = PersonalityResponder.formatResponse(
                intent = first.intent,
                rawDetail = rawMsg,
                success = false,
                personality = settings.personalityMode,
                language = respLang
            )
            if (settings.saveConversationHistory) {
                memoryRepository.logCommand(rawInput, first.intent.name, first.confidence, "UNCERTAIN", formatted)
            }
            return CommandExecutionResult(
                success = false,
                spokenResponse = formatted,
                detailMessage = formatted,
                pipelineTrace = CommandPipelineTrace(
                    rawInput = rawInput,
                    detectedLanguage = respLang,
                    subCommandCount = 1,
                    primaryIntent = first.intent.displayName,
                    category = first.category.label,
                    permissionCheckNote = "No action executed",
                    executionVerified = false
                )
            )
        }

        // Single command vs Multi-command execution
        if (chain.size == 1) {
            return executeSingleWithGuards(first, rawInput, settings, respLang, bypassConfirmation)
        }

        val results = mutableListOf<String>()
        var allSuccess = true
        for (sub in chain) {
            if (sub.intent == CommandIntent.UNKNOWN || sub.intent == CommandIntent.UNCERTAIN) continue
            if (settings.guestModeEnabled && sub.intent.guestCapabilityKey !in settings.guestAllowedActions) {
                allSuccess = false
                results += "Guest blocked: ${sub.intent.displayName}"
                continue
            }
            if (sub.requiresConfirmation && !bypassConfirmation) {
                val pending = buildConfirmation(sub)
                return CommandExecutionResult(
                    success = true,
                    spokenResponse = "Please confirm: ${pending.description}",
                    detailMessage = pending.description,
                    pendingConfirmation = pending
                )
            }
            val subRes = executeParsed(sub, settings)
            if (!subRes.success) allSuccess = false
            results += subRes.detailMessage
        }

        val combined = results.joinToString(" • ").ifBlank { "No executable commands detected." }
        val spoken = if (results.isEmpty()) combined else results.joinToString(" ")
        if (settings.saveConversationHistory) {
            memoryRepository.logCommand(
                rawInput = rawInput,
                matchedIntent = "MULTI_COMMAND(${chain.size})",
                confidence = chain.maxOfOrNull { it.confidence } ?: 0.9f,
                status = if (allSuccess) "EXECUTED" else "PARTIAL",
                responseText = combined
            )
        }
        return CommandExecutionResult(
            success = results.isNotEmpty() && allSuccess,
            spokenResponse = spoken,
            detailMessage = combined,
            pipelineTrace = CommandPipelineTrace(
                rawInput = rawInput,
                detectedLanguage = respLang,
                subCommandCount = chain.size,
                primaryIntent = chain.joinToString(" + ") { it.intent.displayName },
                category = chain.first().category.label,
                permissionCheckNote = "Multi-command verified",
                executionVerified = allSuccess
            )
        )
    }

    private suspend fun executeSingleWithGuards(
        parsed: ParsedCommand,
        rawInput: String,
        settings: FlactisSettingsState,
        respLang: com.example.flactis.core.FlactisLanguage,
        bypassConfirmation: Boolean
    ): CommandExecutionResult {
        // Step 6: Guest Mode & Sensitive Confirmation Permission Verification
        if (settings.guestModeEnabled && parsed.intent.guestCapabilityKey !in settings.guestAllowedActions) {
            val rawDenied = "Guest Mode is active. Action '${parsed.intent.displayName}' is restricted by owner rules."
            val formatted = PersonalityResponder.formatResponse(
                intent = parsed.intent,
                rawDetail = rawDenied,
                success = false,
                personality = settings.personalityMode,
                language = respLang
            )
            if (settings.saveConversationHistory) {
                memoryRepository.logCommand(rawInput, parsed.intent.name, parsed.confidence, "GUEST_BLOCKED", formatted)
            }
            return CommandExecutionResult(
                success = false,
                spokenResponse = formatted,
                detailMessage = formatted,
                pipelineTrace = CommandPipelineTrace(
                    rawInput = rawInput,
                    detectedLanguage = respLang,
                    primaryIntent = parsed.intent.displayName,
                    category = parsed.category.label,
                    permissionCheckNote = "Blocked by Guest Mode",
                    executionVerified = false
                )
            )
        }

        if (parsed.requiresConfirmation && !bypassConfirmation) {
            val pending = buildConfirmation(parsed)
            return CommandExecutionResult(
                success = true,
                spokenResponse = "Please confirm: ${pending.description}",
                detailMessage = pending.description,
                pendingConfirmation = pending
            )
        }

        // Step 7 & 8: Execute & Verify
        val rawResult = executeParsed(parsed, settings)

        // Step 9: Voice Response Formatting
        val spoken = PersonalityResponder.formatResponse(
            intent = parsed.intent,
            rawDetail = rawResult.spokenResponse,
            success = rawResult.success,
            personality = settings.personalityMode,
            language = respLang,
            args = parsed.args
        )
        val finalResult = rawResult.copy(
            spokenResponse = spoken,
            pipelineTrace = CommandPipelineTrace(
                rawInput = rawInput,
                detectedLanguage = respLang,
                subCommandCount = 1,
                primaryIntent = parsed.intent.displayName,
                category = parsed.category.label,
                permissionCheckNote = if (rawResult.success) "Verified" else "Permission/OS Guard",
                executionVerified = rawResult.success
            )
        )
        if (settings.saveConversationHistory) {
            memoryRepository.logCommand(
                rawInput = rawInput,
                matchedIntent = parsed.intent.name,
                confidence = parsed.confidence,
                status = if (finalResult.success) "EXECUTED" else "FAILED",
                responseText = finalResult.detailMessage
            )
        }
        return finalResult
    }

    suspend fun executeConfirmed(
        parsed: ParsedCommand,
        settings: FlactisSettingsState = FlactisSettingsState()
    ): CommandExecutionResult {
        val rawResult = executeParsed(parsed, settings)
        val respLang = PersonalityResponder.detectResponseLanguage(parsed.rawInput, settings.language)
        val spoken = PersonalityResponder.formatResponse(
            intent = parsed.intent,
            rawDetail = rawResult.spokenResponse,
            success = rawResult.success,
            personality = settings.personalityMode,
            language = respLang,
            args = parsed.args
        )
        val finalResult = rawResult.copy(spokenResponse = spoken)
        if (settings.saveConversationHistory) {
            memoryRepository.logCommand(
                rawInput = parsed.rawInput,
                matchedIntent = parsed.intent.name,
                confidence = parsed.confidence,
                status = if (finalResult.success) "EXECUTED" else "FAILED",
                responseText = finalResult.detailMessage
            )
        }
        return finalResult
    }

    private fun buildConfirmation(parsed: ParsedCommand): PendingCommandConfirmation {
        return when (parsed.intent) {
            CommandIntent.SEND_MESSAGE -> {
                val ch = parsed.args["channel"] ?: "SMS"
                val recipient = parsed.args["recipient"].orEmpty()
                val body = parsed.args["body"].orEmpty()
                PendingCommandConfirmation(
                    title = "Confirm $ch Message",
                    description = "Send via $ch to $recipient: \"$body\"",
                    parsedCommand = parsed,
                    editablePayload = body
                )
            }
            CommandIntent.CALL_CONTACT, CommandIntent.CALL_NUMBER -> {
                val target = parsed.args["contact"] ?: parsed.args["number"] ?: "contact"
                PendingCommandConfirmation("Confirm Phone Call", "Call $target?", parsed)
            }
            CommandIntent.REDIAL -> PendingCommandConfirmation("Confirm Redial", "Redial your most recent call?", parsed)
            CommandIntent.DEVICE_POWER_MENU -> PendingCommandConfirmation(
                "Confirm System Power Menu",
                "Open Android's Restart / Power Off menu?",
                parsed
            )
            CommandIntent.UNINSTALL_APP -> PendingCommandConfirmation(
                title = "Confirm Uninstall Request",
                description = "Open Android uninstall confirmation for ${parsed.args["appName"]}?",
                parsedCommand = parsed
            )
            CommandIntent.YOUTUBE_COMMENT, CommandIntent.SOCIAL_COMMENT -> PendingCommandConfirmation(
                title = "Confirm Public Comment",
                description = "Post comment: \"${parsed.args["comment"]}\"?",
                parsedCommand = parsed,
                editablePayload = parsed.args["comment"]
            )
            CommandIntent.YOUTUBE_SUBSCRIBE, CommandIntent.SOCIAL_FOLLOW -> PendingCommandConfirmation(
                title = "Confirm Action",
                description = "Perform ${parsed.args["action"] ?: "action"} on the currently open profile/channel?",
                parsedCommand = parsed
            )
            else -> PendingCommandConfirmation("Confirm Command", "Execute ${parsed.intent.displayName}?", parsed)
        }
    }

    private suspend fun executeParsed(parsed: ParsedCommand, settings: FlactisSettingsState): CommandExecutionResult {
        val (ok, msg) = when (parsed.intent) {
            CommandIntent.STOP_SPEAKING -> {
                onStopSpeaking()
                true to "Voice output silenced."
            }
            CommandIntent.LOCK_ASSISTANT -> {
                onLockAssistant()
                true to "FLACTIS locked."
            }
            CommandIntent.RUN_ROUTINE -> runRoutineByName(parsed.args["routineName"].orEmpty(), settings)

            // Info & Telemetry
            CommandIntent.TIME_DATE -> {
                val timeStr = SimpleDateFormat("h:mm a, EEEE MMM d", Locale.getDefault()).format(Date())
                true to "It is $timeStr."
            }
            CommandIntent.BATTERY_STATUS -> {
                val b = systemControlManager.getBatterySnapshot()
                val status = if (b.isCharging) "charging via ${b.pluggedSource}" else "on battery"
                true to "Battery is at ${b.levelPercent}% (${b.healthLabel}), $status, temperature ${b.temperatureCelsius}°C."
            }
            CommandIntent.DEVICE_STORAGE_INFO -> {
                val h = systemControlManager.getDeviceHealthSnapshot()
                true to "Storage: ${"%.1f".format(h.freeStorageGb)} GB free out of ${"%.1f".format(h.totalStorageGb)} GB."
            }
            CommandIntent.DEVICE_RAM_INFO -> {
                val h = systemControlManager.getDeviceHealthSnapshot()
                true to "Memory: ${h.availableRamMb} MB free out of ${h.totalRamMb} MB total RAM."
            }
            CommandIntent.WEATHER_SHORTCUT -> systemControlManager.openWeatherShortcut()

            // Flashlight
            CommandIntent.FLASHLIGHT_ON -> systemControlManager.setFlashlight(true)
            CommandIntent.FLASHLIGHT_OFF -> systemControlManager.setFlashlight(false)
            CommandIntent.FLASHLIGHT_TOGGLE -> systemControlManager.toggleFlashlight()

            // Sound (C)
            CommandIntent.SOUND_SET_VOLUME -> {
                val pct = parsed.args["percent"]?.toIntOrNull() ?: 50
                val (stream, label) = when (parsed.args["stream"]) {
                    "CALL" -> AudioManager.STREAM_VOICE_CALL to "Call"
                    "ALARM" -> AudioManager.STREAM_ALARM to "Alarm"
                    "NOTIFICATION" -> AudioManager.STREAM_NOTIFICATION to "Notification"
                    "RING" -> AudioManager.STREAM_RING to "Ringtone"
                    else -> AudioManager.STREAM_MUSIC to "Media"
                }
                systemControlManager.setVolumePercent(pct, stream, label)
            }
            CommandIntent.VOLUME_UP -> systemControlManager.adjustVolume(AudioManager.ADJUST_RAISE)
            CommandIntent.VOLUME_DOWN -> systemControlManager.adjustVolume(AudioManager.ADJUST_LOWER)
            CommandIntent.VOLUME_MUTE -> systemControlManager.adjustVolume(AudioManager.ADJUST_MUTE)
            CommandIntent.SOUND_SILENT_MODE -> systemControlManager.setRingerMode(AudioManager.RINGER_MODE_SILENT)
            CommandIntent.SOUND_VIBRATE_MODE -> systemControlManager.setRingerMode(AudioManager.RINGER_MODE_VIBRATE)
            CommandIntent.SOUND_NORMAL_MODE -> systemControlManager.setRingerMode(AudioManager.RINGER_MODE_NORMAL)
            CommandIntent.SOUND_DND -> systemControlManager.setDoNotDisturb(parsed.args["enabled"] != "false")
            CommandIntent.SETTINGS_RINGTONE -> systemControlManager.openRingtoneSettings()
            CommandIntent.SETTINGS_SOUND -> systemControlManager.openSoundSettings()

            // Connectivity (A)
            CommandIntent.SETTINGS_WIFI -> {
                val desired = when (parsed.args["action"]) {
                    "on" -> true
                    "off" -> false
                    else -> null
                }
                systemControlManager.handleWifiCommand(desired)
            }
            CommandIntent.SETTINGS_BLUETOOTH -> systemControlManager.openBluetoothSettings()
            CommandIntent.SETTINGS_HOTSPOT -> systemControlManager.openHotspotSettings()
            CommandIntent.SETTINGS_MOBILE_NETWORK -> systemControlManager.openMobileNetworkSettings()
            CommandIntent.SETTINGS_AIRPLANE -> systemControlManager.openAirplaneModeSettings()
            CommandIntent.SETTINGS_NFC -> systemControlManager.openNfcSettings()
            CommandIntent.SETTINGS_NETWORK -> systemControlManager.openNetworkSettings()
            CommandIntent.SETTINGS_SIM -> systemControlManager.openSimSettings()

            // Display (B)
            CommandIntent.DISPLAY_BRIGHTNESS_SET -> {
                val pct = parsed.args["percent"]?.toIntOrNull() ?: 50
                systemControlManager.setBrightnessPercent(pct)
            }
            CommandIntent.DISPLAY_BRIGHTNESS_ADJUST -> {
                val delta = parsed.args["delta"]?.toIntOrNull() ?: 20
                systemControlManager.adjustBrightness(delta)
            }
            CommandIntent.DISPLAY_AUTO_BRIGHTNESS -> {
                val enable = parsed.args["enabled"] != "false"
                systemControlManager.setAutoBrightness(enable)
            }
            CommandIntent.DISPLAY_TIMEOUT_SET -> {
                val sec = parsed.args["seconds"]?.toIntOrNull()
                if (sec != null) systemControlManager.setScreenTimeoutSeconds(sec)
                else systemControlManager.openDisplaySettings()
            }
            CommandIntent.DISPLAY_ROTATION -> {
                val enable = parsed.args["enabled"] != "false"
                systemControlManager.setAutoRotation(enable)
            }
            CommandIntent.DISPLAY_DARK_MODE -> {
                val enable = parsed.args["enabled"] != "false"
                onSetDarkModePreference(enable)
                systemControlManager.openDarkModeSettings()
                true to if (enable) "Switched FLACTIS to Dark Mode & opened Display settings." else "Switched FLACTIS to Light Mode & opened Display settings."
            }
            CommandIntent.SETTINGS_WALLPAPER -> systemControlManager.openWallpaperSettings()
            CommandIntent.SETTINGS_DISPLAY_SIZE -> systemControlManager.openDisplaySizeSettings()
            CommandIntent.SETTINGS_FONT_SIZE -> {
                val scale = parsed.args["scale"]?.toFloatOrNull()
                if (scale != null) systemControlManager.setFontScale(scale)
                else systemControlManager.openDisplaySizeSettings()
            }
            CommandIntent.SETTINGS_DISPLAY -> systemControlManager.openDisplaySettings()

            // Device Management (F)
            CommandIntent.SETTINGS_BATTERY -> systemControlManager.openBatterySettings()
            CommandIntent.SETTINGS_BATTERY_SAVER -> systemControlManager.openBatterySaverSettings()
            CommandIntent.SETTINGS_LOCATION -> systemControlManager.openLocationSettings()
            CommandIntent.SETTINGS_DATE_TIME -> systemControlManager.openDateTimeSettings()
            CommandIntent.SETTINGS_APP_PERMISSIONS -> return CommandExecutionResult(
                success = true,
                spokenResponse = "Opening FLACTIS Permission Center.",
                detailMessage = "Opened Permission Center.",
                navigateToRoute = "permission_center"
            )
            CommandIntent.DEVICE_SETTINGS -> systemControlManager.openDeviceSettings()
            CommandIntent.SETTINGS_ALARMS -> systemControlManager.openAlarmsApp()
            CommandIntent.DEVICE_LOCK_SCREEN -> {
                val svc = FlactisAccessibilityService.getInstance()
                    ?: return CommandExecutionResult(false, "Enable FLACTIS Accessibility Service to lock the phone screen.", "Accessibility required for screen lock.")
                if (svc.lockScreen()) true to "Screen locked." else false to "Android prevented locking screen."
            }
            CommandIntent.DEVICE_POWER_MENU -> {
                val svc = FlactisAccessibilityService.getInstance()
                    ?: return CommandExecutionResult(false, "Enable FLACTIS Accessibility Service to open the Android Restart / Power menu.", "Accessibility required for power menu.")
                if (svc.openPowerDialog()) true to "Opened Android Power / Restart menu." else false to "Power menu unavailable."
            }

            // Camera & Screenshots (G)
            CommandIntent.CAMERA_OPEN -> cameraMediaManager.openCamera()
            CommandIntent.CAMERA_TAKE_PHOTO -> cameraMediaManager.takePhoto()
            CommandIntent.CAMERA_RECORD_VIDEO -> cameraMediaManager.recordVideo()
            CommandIntent.DEVICE_SCREENSHOT -> cameraMediaManager.takeScreenshot()
            CommandIntent.DEVICE_SCREEN_RECORD -> cameraMediaManager.triggerScreenRecording()

            // Accessibility (H)
            CommandIntent.ACCESS_GO_HOME -> {
                val svc = FlactisAccessibilityService.getInstance()
                    ?: return CommandExecutionResult(false, "Enable FLACTIS Accessibility Service to navigate Home.", "Accessibility required.")
                if (svc.goHome()) true to "Navigated to Home screen." else false to "Home action failed."
            }
            CommandIntent.ACCESS_RECENTS -> {
                val svc = FlactisAccessibilityService.getInstance()
                    ?: return CommandExecutionResult(false, "Enable FLACTIS Accessibility Service to switch recent apps.", "Accessibility required.")
                if (svc.openRecentApps()) true to "Opened Recent Apps switcher." else false to "Could not open Recent Apps."
            }
            CommandIntent.ACCESS_NOTIFICATIONS_SHADE -> {
                val svc = FlactisAccessibilityService.getInstance()
                    ?: return CommandExecutionResult(false, "Enable FLACTIS Accessibility Service to open the Notifications panel.", "Accessibility required.")
                if (svc.openNotificationsPanel()) true to "Opened Notifications panel." else false to "Could not expand notifications."
            }
            CommandIntent.ACCESS_QUICK_SETTINGS -> {
                val svc = FlactisAccessibilityService.getInstance()
                    ?: return CommandExecutionResult(false, "Enable FLACTIS Accessibility Service to open Quick Settings.", "Accessibility required.")
                if (svc.openQuickSettings()) true to "Opened Quick Settings." else false to "Could not open Quick Settings."
            }
            CommandIntent.ACCESS_SELECT_TEXT -> browserManager.selectScreenText()

            // Application Control (E)
            CommandIntent.SEARCH_APPS -> return CommandExecutionResult(
                success = true,
                spokenResponse = "Opening Installed Apps search.",
                detailMessage = "Navigated to Apps Manager.",
                navigateToRoute = "apps"
            )
            CommandIntent.OPEN_APP -> appsManager.launchAppByName(parsed.args["appName"].orEmpty())
            CommandIntent.OPEN_APP_SETTINGS, CommandIntent.CLOSE_APP_INFO -> {
                val app = appsManager.findBestMatch(parsed.args["appName"].orEmpty())
                if (app != null) {
                    val infoResult = appsManager.openAppSettings(app.packageName)
                    if (parsed.intent == CommandIntent.CLOSE_APP_INFO && infoResult.first) {
                        true to "Opened App Info for ${app.label}. Android requires tapping Force Stop manually for security."
                    } else infoResult
                } else false to "App \"${parsed.args["appName"]}\" not found."
            }
            CommandIntent.UNINSTALL_APP -> {
                val app = appsManager.findBestMatch(parsed.args["appName"].orEmpty())
                if (app != null) appsManager.requestUninstall(app.packageName, app.label)
                else false to "App \"${parsed.args["appName"]}\" not found."
            }

            // Communication (D)
            CommandIntent.CALL_NUMBER -> callsManager.placeCall(parsed.args["number"].orEmpty())
            CommandIntent.CALL_CONTACT -> {
                val name = parsed.args["contact"].orEmpty()
                if (!callsManager.hasContactsPermission()) {
                    false to "Contacts permission is needed to find \"$name\". Grant Contacts access in Permission Center."
                } else {
                    val contact = callsManager.findContactByName(name)
                    if (contact != null) callsManager.placeCall(contact.phoneNumber, contact.name)
                    else false to "No contact named \"$name\" found."
                }
            }
            CommandIntent.OPEN_CONTACT_DETAILS -> callsManager.openContactDetails(parsed.args["contact"].orEmpty())
            CommandIntent.ADD_CONTACT -> callsManager.openAddOrEditContact(parsed.args["name"].orEmpty())
            CommandIntent.REDIAL -> callsManager.redialLastNumber()
            CommandIntent.SHOW_CALL_LOG -> return CommandExecutionResult(true, "Opening your Calls and Contacts hub.", "Navigated to Calls & Contacts.", navigateToRoute = "calls")
            CommandIntent.SEND_MESSAGE -> {
                val chName = parsed.args["channel"] ?: "SMS"
                val channel = MessagingChannel.entries.firstOrNull { it.name == chName } ?: MessagingChannel.SMS
                val recipientInput = parsed.args["recipient"].orEmpty()
                val body = parsed.args["body"].orEmpty()
                val resolvedTarget = if (recipientInput.any { it.isDigit() }) recipientInput
                else callsManager.findContactByName(recipientInput)?.phoneNumber ?: recipientInput
                messagingManager.sendOrLaunchMessage(channel, resolvedTarget, body)
            }
            CommandIntent.READ_SMS -> messagingManager.readRecentSmsOrNotifications()
            CommandIntent.OPEN_MESSAGING_APP -> messagingManager.openMessagingApp(MessagingChannel.SMS)
            CommandIntent.OPEN_WHATSAPP -> messagingManager.openMessagingApp(MessagingChannel.WHATSAPP)
            CommandIntent.READ_NOTIFICATIONS -> {
                val list = FlactisNotificationListenerService.notifications.value
                if (!FlactisNotificationListenerService.isPermissionGranted(context)) {
                    false to "Notification Access is not enabled. Enable it in Permission Center."
                } else if (list.isEmpty()) {
                    true to "You have no active unread notifications."
                } else {
                    true to list.take(3).joinToString(". ") { "${it.appLabel}: ${it.title} — ${it.text}" }
                }
            }

            // Browser, Maps & Share (I)
            CommandIntent.BROWSER_OPEN_CHROME -> browserManager.openChrome()
            CommandIntent.BROWSER_SEARCH -> browserManager.searchGoogle(parsed.args["query"].orEmpty())
            CommandIntent.BROWSER_OPEN_URL -> browserManager.openUrl(parsed.args["url"].orEmpty())
            CommandIntent.BROWSER_SCROLL -> browserManager.scroll(parsed.args["direction"] != "up")
            CommandIntent.BROWSER_CLICK -> browserManager.clickTarget(parsed.args["target"].orEmpty())
            CommandIntent.BROWSER_TYPE -> browserManager.typeText(parsed.args["text"].orEmpty())
            CommandIntent.BROWSER_NEW_TAB -> browserManager.openNewTab()
            CommandIntent.BROWSER_READ_PAGE -> browserManager.readAccessiblePageText()
            CommandIntent.BROWSER_BACK -> browserManager.goBack()
            CommandIntent.MAPS_OPEN -> browserManager.openGoogleMaps(parsed.args["query"].orEmpty())
            CommandIntent.MAPS_NAVIGATE -> browserManager.navigateToDestination(parsed.args["destination"].orEmpty())
            CommandIntent.SHARE_CONTENT -> browserManager.shareTextContent(parsed.args["content"].orEmpty())

            // YouTube
            CommandIntent.YOUTUBE_OPEN -> youTubeManager.openYouTube()
            CommandIntent.YOUTUBE_SEARCH -> youTubeManager.searchYouTube(parsed.args["query"].orEmpty())
            CommandIntent.YOUTUBE_PLAY_PAUSE -> musicManager.togglePlayPause()
            CommandIntent.YOUTUBE_NEXT -> musicManager.nextTrack()
            CommandIntent.YOUTUBE_PREV -> musicManager.previousTrack()
            CommandIntent.YOUTUBE_SCROLL -> youTubeManager.scrollVideosOrShorts(true)
            CommandIntent.YOUTUBE_LIKE -> youTubeManager.likeOrDislike(true)
            CommandIntent.YOUTUBE_DISLIKE -> youTubeManager.likeOrDislike(false)
            CommandIntent.YOUTUBE_COMMENT -> youTubeManager.commentOnVideo(parsed.args["comment"].orEmpty())
            CommandIntent.YOUTUBE_SUBSCRIBE -> youTubeManager.subscribeOrUnsubscribe(parsed.args["action"] ?: "subscribe")

            // Music
            CommandIntent.MUSIC_PLAY -> musicManager.togglePlayPause()
            CommandIntent.MUSIC_PAUSE -> musicManager.pause()
            CommandIntent.MUSIC_NEXT -> musicManager.nextTrack()
            CommandIntent.MUSIC_PREV -> musicManager.previousTrack()
            CommandIntent.MUSIC_SEARCH -> musicManager.searchAndPlay(parsed.args["query"].orEmpty())

            // Social
            CommandIntent.SOCIAL_OPEN_INSTAGRAM -> socialManager.openInstagram()
            CommandIntent.SOCIAL_OPEN_FACEBOOK -> socialManager.openFacebook()
            CommandIntent.SOCIAL_SEARCH_PROFILE -> socialManager.searchProfile("instagram", parsed.args["profile"].orEmpty())
            CommandIntent.SOCIAL_SCROLL -> socialManager.scrollFeedOrReels(true)
            CommandIntent.SOCIAL_LIKE -> socialManager.likePost()
            CommandIntent.SOCIAL_SHARE -> socialManager.sharePost()
            CommandIntent.SOCIAL_COMMENT -> socialManager.commentWithConfirmation(parsed.args["comment"].orEmpty())
            CommandIntent.SOCIAL_FOLLOW -> socialManager.followOrUnfollow(parsed.args["action"] ?: "follow")

            // Files & Gallery
            CommandIntent.FILES_OPEN_GALLERY -> return CommandExecutionResult(true, "Opening your Files and Gallery manager.", "Opened Files & Gallery.", navigateToRoute = "files")
            CommandIntent.FILES_OPEN_DOWNLOADS -> filesManager.openSystemDownloads()
            CommandIntent.FILES_OPEN_DOCUMENTS -> filesManager.openSystemDocuments()

            // Memory & Productivity
            CommandIntent.MEMORY_ADD_NOTE -> {
                val text = parsed.args["content"].orEmpty()
                memoryRepository.addMemory(MemoryCategory.NOTE, text.take(42), text)
                true to "Saved local note: \"$text\"."
            }
            CommandIntent.MEMORY_SEARCH -> return CommandExecutionResult(true, "Opening Local Memory.", "Opening Memory search.", navigateToRoute = "memory")
            CommandIntent.REMINDER_CREATE -> {
                val rawTitle = parsed.args["title"].orEmpty().ifBlank { "Personal Reminder" }
                val trigger = parseReminderMillis(rawTitle)
                val rem = ReminderEntity(title = rawTitle, triggerAtMillis = trigger)
                val id = memoryRepository.addReminder(rem)
                ReminderScheduler.scheduleReminder(context, rem.copy(id = id))
                val formatted = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(trigger))
                true to "Reminder saved: \"$rawTitle\" scheduled for $formatted."
            }
            CommandIntent.ALARM_CREATE -> {
                val timeText = parsed.args["timeText"].orEmpty()
                val match = Regex("(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?", RegexOption.IGNORE_CASE).find(timeText)
                if (match != null) {
                    var hr = match.groupValues[1].toIntOrNull() ?: 8
                    val min = match.groupValues[2].toIntOrNull() ?: 0
                    val ampm = match.groupValues[3].lowercase()
                    if (ampm == "pm" && hr < 12) hr += 12
                    if (ampm == "am" && hr == 12) hr = 0
                    ReminderScheduler.createSystemClockAlarm(context, hr, min, "FLACTIS Alarm")
                } else {
                    systemControlManager.openAlarmsApp()
                }
            }
            CommandIntent.TIMER_START -> {
                val amount = parsed.args["amount"]?.toLongOrNull() ?: 1L
                val unit = parsed.args["unit"].orEmpty()
                val millis = when {
                    unit.startsWith("h") -> amount * 3600_000L
                    unit.startsWith("m") -> amount * 60_000L
                    else -> amount * 1_000L
                }
                onStartTimer(millis, "$amount $unit timer")
                true to "Started $amount $unit timer."
            }
            CommandIntent.UNCERTAIN, CommandIntent.UNKNOWN -> false to "Command not recognized."
        }

        return CommandExecutionResult(success = ok, spokenResponse = msg, detailMessage = msg)
    }

    private suspend fun runRoutineByName(nameQuery: String, settings: FlactisSettingsState): Pair<Boolean, String> {
        val customRoutines = RoutinesRegistry.parseCustomRoutines(settings.customRoutinesJson)
        val routine = RoutinesRegistry.findRoutineByQuery(nameQuery, customRoutines)
            ?: return false to "Routine \"$nameQuery\" not found."
        val stepOutputs = mutableListOf<String>()
        for (cmdText in routine.commands) {
            val parsedSub = engine.parseCommand(cmdText, settings.customWakePhrases, false)
            if (parsedSub.intent != CommandIntent.UNKNOWN && parsedSub.intent != CommandIntent.UNCERTAIN) {
                val res = executeParsed(parsedSub, settings)
                stepOutputs += res.detailMessage
            }
        }
        return true to "Routine ${routine.name}: ${stepOutputs.joinToString(" • ")}"
    }

    private fun parseReminderMillis(title: String): Long {
        val cal = Calendar.getInstance()
        return if (title.contains("tomorrow", ignoreCase = true)) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
            cal.set(Calendar.HOUR_OF_DAY, 9)
            cal.set(Calendar.MINUTE, 0)
            cal.timeInMillis
        } else {
            System.currentTimeMillis() + 3600_000L
        }
    }
}
