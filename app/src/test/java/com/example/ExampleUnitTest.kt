package com.example

import com.example.flactis.commands.CommandIntent
import com.example.flactis.commands.PersonalityMode
import com.example.flactis.commands.PersonalityResponder
import com.example.flactis.commands.RuleBasedCommandEngine
import com.example.flactis.core.FlactisLanguage
import com.example.flactis.huggingface.BucketInspectionReport
import com.example.flactis.security.FlactisSecurityManager
import com.example.flactis.wakeword.WakePhraseEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    private val engine = RuleBasedCommandEngine()
    private val defaultWake = listOf("Hey Flactis", "Hi Flactis")

    @Test
    fun `wake phrase strips Hey Flactis and Hi Flactis cleanly`() {
        val r1 = WakePhraseEngine.parse("Hey Flactis, open YouTube", defaultWake)
        assertTrue(r1.wakeDetected)
        assertEquals("open YouTube", r1.strippedCommand)

        val r2 = WakePhraseEngine.parse("Hi Flactis call Muhammad", defaultWake)
        assertTrue(r2.wakeDetected)
        assertEquals("call Muhammad", r2.strippedCommand)
    }

    @Test
    fun `command engine matches all core prompt commands deterministically`() {
        val yt = engine.parseCommand("Hey Flactis, open YouTube.", defaultWake, true)
        assertEquals(CommandIntent.YOUTUBE_OPEN, yt.intent)

        val call = engine.parseCommand("Hi Flactis, call Muhammad.", defaultWake, true)
        assertEquals(CommandIntent.CALL_CONTACT, call.intent)
        assertEquals("Muhammad", call.args["contact"])
        assertTrue(call.requiresConfirmation)

        val torch = engine.parseCommand("Flactis, turn on flashlight.", defaultWake, true)
        assertEquals(CommandIntent.FLASHLIGHT_ON, torch.intent)

        val search = engine.parseCommand("Flactis, search Google for today's news.", defaultWake, true)
        assertEquals(CommandIntent.BROWSER_SEARCH, search.intent)
        assertEquals("today's news", search.args["query"])

        val remind = engine.parseCommand("Flactis, remind me tomorrow.", defaultWake, true)
        assertEquals(CommandIntent.REMINDER_CREATE, remind.intent)

        val gallery = engine.parseCommand("Flactis, open my gallery.", defaultWake, true)
        assertEquals(CommandIntent.FILES_OPEN_GALLERY, gallery.intent)

        val msg = engine.parseCommand(
            "Flactis, send Muhammad a message saying I will arrive tomorrow",
            defaultWake,
            true
        )
        assertEquals(CommandIntent.SEND_MESSAGE, msg.intent)
        assertEquals("Muhammad", msg.args["recipient"])
        assertEquals("I will arrive tomorrow", msg.args["body"])
        assertTrue(msg.requiresConfirmation)
    }

    @Test
    fun `command engine distinguishes uncertain vs unknown commands`() {
        val uncertain = engine.parseCommand("something about a youtube maybe", defaultWake, true)
        assertEquals(CommandIntent.UNCERTAIN, uncertain.intent)

        val unknown = engine.parseCommand("xylophone quantum banana", defaultWake, true)
        assertEquals(CommandIntent.UNKNOWN, unknown.intent)
    }

    @Test
    fun `security manager hashes and verifies salted PINs`() {
        val salt = FlactisSecurityManager.generateSalt()
        val hash = FlactisSecurityManager.hashPin("4829", salt)
        assertTrue(FlactisSecurityManager.verifyPin("4829", hash, salt))
        assertFalse(FlactisSecurityManager.verifyPin("0000", hash, salt))
    }

    @Test
    fun `personality responder outputs proper Urdu script and never Devanagari`() {
        val urduResp = PersonalityResponder.formatResponse(
            intent = CommandIntent.FLASHLIGHT_ON,
            rawDetail = "Flashlight enabled.",
            success = true,
            personality = PersonalityMode.FRIENDLY,
            language = FlactisLanguage.URDU
        )
        assertTrue(PersonalityResponder.containsUrduScript(urduResp))
        assertFalse(urduResp.any { it in '\u0900'..'\u097F' })

        assertEquals(
            FlactisLanguage.URDU,
            PersonalityResponder.detectResponseLanguage("ٹارچ آن کرو", FlactisLanguage.AUTO)
        )
        assertEquals(
            FlactisLanguage.ENGLISH,
            PersonalityResponder.detectResponseLanguage("Open YouTube", FlactisLanguage.AUTO)
        )
    }

    @Test
    fun `urdu and mixed urdu-english commands parse cleanly`() {
        val wifi = engine.parseCommand("Hey FLACTIS, Wi-Fi on کرو۔", defaultWake, true)
        assertEquals(CommandIntent.SETTINGS_WIFI, wifi.intent)
        assertEquals("on", wifi.args["action"])

        val bright = engine.parseCommand("میری Brightness آدھی کر دو۔", defaultWake, true)
        assertEquals(CommandIntent.DISPLAY_BRIGHTNESS_SET, bright.intent)
        assertEquals("50", bright.args["percent"])

        val vol = engine.parseCommand("Volume 30 percent کرو۔", defaultWake, true)
        assertEquals(CommandIntent.SOUND_SET_VOLUME, vol.intent)
        assertEquals("30", vol.args["percent"])
    }

    @Test
    fun `multi-command splitter chains valid commands without breaking protected phrases`() {
        val chain = engine.parseCommandChain(
            "Open YouTube, set volume to 40 percent and turn on dark mode.",
            defaultWake,
            true
        )
        assertEquals(3, chain.size)
        assertEquals(CommandIntent.YOUTUBE_OPEN, chain[0].intent)
        assertEquals(CommandIntent.SOUND_SET_VOLUME, chain[1].intent)
        assertEquals("40", chain[1].args["percent"])
        assertEquals(CommandIntent.DISPLAY_DARK_MODE, chain[2].intent)
        assertEquals("true", chain[2].args["enabled"])

        val searchTomAndJerry = engine.parseCommandChain(
            "Search Google for Tom and Jerry",
            defaultWake,
            true
        )
        assertEquals(1, searchTomAndJerry.size)
        assertEquals(CommandIntent.BROWSER_SEARCH, searchTomAndJerry[0].intent)
        assertEquals("Tom and Jerry", searchTomAndJerry[0].args["query"])

        val msgWithAnd = engine.parseCommandChain(
            "Send Ali a message saying bring bread and milk",
            defaultWake,
            true
        )
        assertEquals(1, msgWithAnd.size)
        assertEquals(CommandIntent.SEND_MESSAGE, msgWithAnd[0].intent)
        assertEquals("bring bread and milk", msgWithAnd[0].args["body"])
    }

    @Test
    fun `modules A to I and smart routines parse deterministically`() {
        assertEquals(CommandIntent.DISPLAY_TIMEOUT_SET, engine.parseCommand("Set screen timeout to 2 minutes", defaultWake, true).intent)
        assertEquals("120", engine.parseCommand("Set screen timeout to 2 minutes", defaultWake, true).args["seconds"])

        assertEquals(CommandIntent.SOUND_SILENT_MODE, engine.parseCommand("Enable silent mode", defaultWake, true).intent)
        assertEquals(CommandIntent.SOUND_DND, engine.parseCommand("Turn on do not disturb", defaultWake, true).intent)
        assertEquals(CommandIntent.CAMERA_TAKE_PHOTO, engine.parseCommand("Take a photo", defaultWake, true).intent)
        assertEquals(CommandIntent.DEVICE_SCREENSHOT, engine.parseCommand("Take screenshot", defaultWake, true).intent)
        assertEquals(CommandIntent.MAPS_NAVIGATE, engine.parseCommand("Navigate to Islamabad Airport", defaultWake, true).intent)
        assertEquals(CommandIntent.DEVICE_RAM_INFO, engine.parseCommand("Check available RAM info", defaultWake, true).intent)
        assertEquals(CommandIntent.DEVICE_STORAGE_INFO, engine.parseCommand("Check free storage status", defaultWake, true).intent)
        assertEquals(CommandIntent.RUN_ROUTINE, engine.parseCommand("Good Morning", defaultWake, true).intent)
        assertEquals(CommandIntent.RUN_ROUTINE, engine.parseCommand("Run Sleep Mode routine", defaultWake, true).intent)

        val custom = listOf(
            com.example.flactis.commands.SmartRoutine(
                id = "c1",
                name = "Focus",
                voiceTrigger = "focus mode",
                description = "test",
                commands = listOf("turn on do not disturb", "set brightness to 35 percent"),
                isBuiltIn = false
            )
        )
        assertEquals(
            "routine_good_morning",
            com.example.flactis.commands.RoutinesRegistry.findRoutineByQuery("good morning", custom)?.id
        )
        assertEquals(
            "c1",
            com.example.flactis.commands.RoutinesRegistry.findRoutineByQuery("focus mode", custom)?.id
        )
    }

    @Test
    fun `hugging face bucket manifest reflects honest inspected model metadata`() {
        val report = BucketInspectionReport()
        assertEquals(8, report.files.size)
        assertEquals(32, report.vocabTokens.size)
        assertFalse(report.supportsUrduScript)
        assertFalse(report.canRunNativelyOnAndroid)
        assertEquals(report.totalSizeBytes, report.files.sumOf { it.sizeBytes })
    }
}
