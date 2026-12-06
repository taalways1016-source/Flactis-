package com.example.flactis.commands

import com.example.flactis.core.FlactisLanguage

enum class CommandIntent(
    val displayName: String,
    val guestCapabilityKey: String,
    val isSensitiveByDefault: Boolean = false
) {
    // Applications (E)
    OPEN_APP("Open App", "OPEN_APP"),
    SEARCH_APPS("Search Installed Apps", "OPEN_APP"),
    OPEN_APP_SETTINGS("Open App Settings", "SETTINGS_CHANGE"),
    CLOSE_APP_INFO("Close App / App Info", "SETTINGS_CHANGE"),
    UNINSTALL_APP("Uninstall App", "SETTINGS_CHANGE", isSensitiveByDefault = true),

    // Communication (D)
    CALL_CONTACT("Call Contact", "PHONE_CALLS", isSensitiveByDefault = true),
    CALL_NUMBER("Dial Number", "PHONE_CALLS", isSensitiveByDefault = true),
    REDIAL("Redial Last Call", "PHONE_CALLS", isSensitiveByDefault = true),
    SHOW_CALL_LOG("Recent Calls", "PHONE_CALLS"),
    OPEN_CONTACT_DETAILS("Open Contact Details", "PHONE_CALLS"),
    ADD_CONTACT("Add / Edit Contact", "PHONE_CALLS"),
    SEND_MESSAGE("Send Message", "MESSAGING", isSensitiveByDefault = true),
    READ_SMS("Read Recent SMS", "MESSAGING"),
    OPEN_MESSAGING_APP("Open Messaging App", "OPEN_APP"),
    OPEN_WHATSAPP("Open WhatsApp", "OPEN_APP"),
    READ_NOTIFICATIONS("Read Notifications", "MESSAGING"),

    // Internet, Browser & Navigation (I)
    BROWSER_OPEN_CHROME("Open Chrome", "OPEN_APP"),
    BROWSER_SEARCH("Search Google", "SEARCH_WEB"),
    BROWSER_OPEN_URL("Open Website", "SEARCH_WEB"),
    BROWSER_SCROLL("Scroll Page", "SEARCH_WEB"),
    BROWSER_CLICK("Click Link/Button", "SEARCH_WEB"),
    BROWSER_TYPE("Type Into Field", "SEARCH_WEB"),
    BROWSER_READ_PAGE("Read Page Aloud", "SEARCH_WEB"),
    BROWSER_BACK("Browser Back", "SEARCH_WEB"),
    BROWSER_NEW_TAB("Open New Tab", "SEARCH_WEB"),
    MAPS_OPEN("Open Google Maps", "SEARCH_WEB"),
    MAPS_NAVIGATE("Navigate to Destination", "SEARCH_WEB"),
    SHARE_CONTENT("Share Content", "MESSAGING"),

    // YouTube
    YOUTUBE_OPEN("Open YouTube", "OPEN_APP"),
    YOUTUBE_SEARCH("Search YouTube", "MEDIA_PLAYBACK"),
    YOUTUBE_PLAY_PAUSE("YouTube Play/Pause", "MEDIA_PLAYBACK"),
    YOUTUBE_NEXT("Next Video", "MEDIA_PLAYBACK"),
    YOUTUBE_PREV("Previous Video", "MEDIA_PLAYBACK"),
    YOUTUBE_SCROLL("Scroll Videos/Shorts", "MEDIA_PLAYBACK"),
    YOUTUBE_LIKE("Like Video", "MEDIA_PLAYBACK"),
    YOUTUBE_DISLIKE("Dislike Video", "MEDIA_PLAYBACK"),
    YOUTUBE_COMMENT("Comment on Video", "MESSAGING", isSensitiveByDefault = true),
    YOUTUBE_SUBSCRIBE("Subscribe Channel", "SETTINGS_CHANGE", isSensitiveByDefault = true),

    // Camera & Media (G)
    CAMERA_OPEN("Open Camera", "OPEN_APP"),
    CAMERA_TAKE_PHOTO("Take Photo", "OPEN_APP"),
    CAMERA_RECORD_VIDEO("Record Video", "OPEN_APP"),
    MUSIC_PLAY("Play Music", "MEDIA_PLAYBACK"),
    MUSIC_PAUSE("Pause Music", "MEDIA_PLAYBACK"),
    MUSIC_NEXT("Next Track", "MEDIA_PLAYBACK"),
    MUSIC_PREV("Previous Track", "MEDIA_PLAYBACK"),
    MUSIC_SEARCH("Search Song/Artist", "MEDIA_PLAYBACK"),
    DEVICE_SCREENSHOT("Take Screenshot", "SETTINGS_CHANGE"),
    DEVICE_SCREEN_RECORD("Screen Recording", "SETTINGS_CHANGE"),

    // Social
    SOCIAL_OPEN_INSTAGRAM("Open Instagram", "OPEN_APP"),
    SOCIAL_OPEN_FACEBOOK("Open Facebook", "OPEN_APP"),
    SOCIAL_SEARCH_PROFILE("Search Social Profile", "SEARCH_WEB"),
    SOCIAL_SCROLL("Scroll Social Feed", "SEARCH_WEB"),
    SOCIAL_LIKE("Like Post", "MEDIA_PLAYBACK"),
    SOCIAL_COMMENT("Comment on Post", "MESSAGING", isSensitiveByDefault = true),
    SOCIAL_SHARE("Share Post", "MESSAGING", isSensitiveByDefault = true),
    SOCIAL_FOLLOW("Follow/Unfollow", "SETTINGS_CHANGE", isSensitiveByDefault = true),

    // Connectivity (A)
    SETTINGS_WIFI("Wi-Fi Control", "SETTINGS_CHANGE"),
    SETTINGS_BLUETOOTH("Bluetooth Control", "SETTINGS_CHANGE"),
    SETTINGS_HOTSPOT("Hotspot Settings", "SETTINGS_CHANGE"),
    SETTINGS_MOBILE_NETWORK("Mobile Network Control", "SETTINGS_CHANGE"),
    SETTINGS_AIRPLANE("Airplane Mode Settings", "SETTINGS_CHANGE"),
    SETTINGS_NFC("NFC Settings", "SETTINGS_CHANGE"),
    SETTINGS_NETWORK("Network Settings", "SETTINGS_CHANGE"),
    SETTINGS_SIM("SIM Settings", "SETTINGS_CHANGE"),

    // Display (B)
    DISPLAY_BRIGHTNESS_SET("Set Brightness Level", "SETTINGS_CHANGE"),
    DISPLAY_BRIGHTNESS_ADJUST("Adjust Brightness", "SETTINGS_CHANGE"),
    DISPLAY_AUTO_BRIGHTNESS("Auto Brightness", "SETTINGS_CHANGE"),
    DISPLAY_TIMEOUT_SET("Set Screen Timeout", "SETTINGS_CHANGE"),
    DISPLAY_ROTATION("Auto Rotation", "SETTINGS_CHANGE"),
    DISPLAY_DARK_MODE("Dark Mode Control", "SETTINGS_CHANGE"),
    SETTINGS_WALLPAPER("Wallpaper Settings", "SETTINGS_CHANGE"),
    SETTINGS_DISPLAY_SIZE("Display Size Settings", "SETTINGS_CHANGE"),
    SETTINGS_FONT_SIZE("Font Size Control", "SETTINGS_CHANGE"),
    SETTINGS_DISPLAY("Display Settings", "SETTINGS_CHANGE"),

    // Sound (C)
    SOUND_SET_VOLUME("Set Stream Volume", "MEDIA_PLAYBACK"),
    VOLUME_UP("Volume Up", "MEDIA_PLAYBACK"),
    VOLUME_DOWN("Volume Down", "MEDIA_PLAYBACK"),
    VOLUME_MUTE("Mute Volume", "MEDIA_PLAYBACK"),
    SOUND_SILENT_MODE("Silent Mode", "SETTINGS_CHANGE"),
    SOUND_VIBRATE_MODE("Vibrate Mode", "SETTINGS_CHANGE"),
    SOUND_NORMAL_MODE("Normal Sound Mode", "SETTINGS_CHANGE"),
    SOUND_DND("Do Not Disturb", "SETTINGS_CHANGE"),
    SETTINGS_RINGTONE("Ringtone Settings", "SETTINGS_CHANGE"),
    SETTINGS_SOUND("Sound Settings", "SETTINGS_CHANGE"),

    // Device Management (F) & Flashlight
    FLASHLIGHT_ON("Flashlight On", "FLASHLIGHT"),
    FLASHLIGHT_OFF("Flashlight Off", "FLASHLIGHT"),
    FLASHLIGHT_TOGGLE("Toggle Flashlight", "FLASHLIGHT"),
    SETTINGS_BATTERY("Battery Settings", "TIME_DATE"),
    SETTINGS_BATTERY_SAVER("Battery Saver", "SETTINGS_CHANGE"),
    DEVICE_STORAGE_INFO("Storage Information", "TIME_DATE"),
    DEVICE_RAM_INFO("RAM Information", "TIME_DATE"),
    DEVICE_LOCK_SCREEN("Lock Phone Screen", "SETTINGS_CHANGE"),
    DEVICE_SETTINGS("Device Settings", "SETTINGS_CHANGE"),
    SETTINGS_APP_PERMISSIONS("App Permissions", "SETTINGS_CHANGE"),
    SETTINGS_LOCATION("Location Settings", "SETTINGS_CHANGE"),
    SETTINGS_DATE_TIME("Date & Time Settings", "SETTINGS_CHANGE"),
    DEVICE_POWER_MENU("Power / Restart Menu", "SETTINGS_CHANGE", isSensitiveByDefault = true),
    SETTINGS_ALARMS("Alarms Settings", "MEMORY_READ_WRITE"),

    // Accessibility & Screen Interaction (H)
    ACCESS_GO_HOME("Navigate Home", "OPEN_APP"),
    ACCESS_RECENTS("Switch Apps / Recents", "OPEN_APP"),
    ACCESS_NOTIFICATIONS_SHADE("Open Notifications Panel", "OPEN_APP"),
    ACCESS_QUICK_SETTINGS("Open Quick Settings", "SETTINGS_CHANGE"),
    ACCESS_SELECT_TEXT("Select Screen Text", "SEARCH_WEB"),

    // Files & Gallery
    FILES_OPEN_GALLERY("Open Gallery", "OPEN_APP"),
    FILES_OPEN_DOWNLOADS("Open Downloads", "OPEN_APP"),
    FILES_OPEN_DOCUMENTS("Open Documents", "OPEN_APP"),

    // Memory & Productivity
    MEMORY_ADD_NOTE("Save Note", "MEMORY_READ_WRITE"),
    MEMORY_SEARCH("Search Memory", "MEMORY_READ_WRITE"),
    REMINDER_CREATE("Create Reminder", "MEMORY_READ_WRITE"),
    ALARM_CREATE("Create Alarm", "MEMORY_READ_WRITE"),
    TIMER_START("Start Timer", "MEMORY_READ_WRITE"),

    // Core Info, Security & Routines
    WEATHER_SHORTCUT("Weather Shortcut", "WEATHER_SHORTCUT"),
    TIME_DATE("Time & Date", "TIME_DATE"),
    BATTERY_STATUS("Battery Status", "TIME_DATE"),
    LOCK_ASSISTANT("Lock Assistant", "SETTINGS_CHANGE"),
    STOP_SPEAKING("Stop Speaking", "TIME_DATE"),
    RUN_ROUTINE("Run Smart Routine", "SETTINGS_CHANGE"),

    UNCERTAIN("Uncertain Command", "TIME_DATE"),
    UNKNOWN("Unrecognized Command", "TIME_DATE")
}

enum class CommandCategory(val label: String) {
    CONNECTIVITY("Connectivity"),
    DISPLAY("Display"),
    SOUND("Sound"),
    COMMUNICATION("Communication"),
    APPS("Application Control"),
    DEVICE_MANAGEMENT("Device Management"),
    CAMERA_MEDIA("Camera & Media"),
    ACCESSIBILITY("Accessibility & Screen"),
    INTERNET_NAV("Internet & Navigation"),
    AUTOMATION_MEMORY("Automation & Memory"),
    GENERAL("General")
}

enum class PipelineStage(val stepNumber: Int, val label: String) {
    VOICE_INPUT(1, "Voice / Text Input"),
    SPEECH_TO_TEXT(2, "Speech-to-Text"),
    LANGUAGE_DETECTION(3, "Language Detection"),
    INTENT_RECOGNITION(4, "Intent Recognition"),
    COMMAND_CLASSIFICATION(5, "Command Classification"),
    PERMISSION_VERIFICATION(6, "Permission Verification"),
    EXECUTION(7, "Android API / Accessibility Execution"),
    RESULT_VERIFICATION(8, "Execution Result Verification"),
    VOICE_RESPONSE(9, "Voice Response")
}

data class CommandPipelineTrace(
    val rawInput: String = "",
    val detectedLanguage: FlactisLanguage = FlactisLanguage.ENGLISH,
    val subCommandCount: Int = 1,
    val primaryIntent: String = "",
    val category: String = "",
    val permissionCheckNote: String = "Passed",
    val executionVerified: Boolean = true,
    val stageCompleted: PipelineStage = PipelineStage.VOICE_RESPONSE
)

data class ParsedCommand(
    val rawInput: String,
    val normalizedCommand: String,
    val intent: CommandIntent,
    val confidence: Float,
    val args: Map<String, String> = emptyMap(),
    val requiresConfirmation: Boolean = false,
    val suggestionHint: String? = null,
    val category: CommandCategory = CommandCategory.GENERAL
)

data class CommandExecutionResult(
    val success: Boolean,
    val spokenResponse: String,
    val detailMessage: String,
    val pendingConfirmation: PendingCommandConfirmation? = null,
    val navigateToRoute: String? = null,
    val pipelineTrace: CommandPipelineTrace? = null
)

data class PendingCommandConfirmation(
    val title: String,
    val description: String,
    val parsedCommand: ParsedCommand,
    val editablePayload: String? = null
)
