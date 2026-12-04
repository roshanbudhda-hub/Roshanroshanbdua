package com.mahiai.assistant

import com.mahiai.assistant.commands.VoiceCommandParser
import com.mahiai.assistant.data.local.OfflineKnowledgeBase
import com.mahiai.assistant.domain.model.AndroidCommandRequest
import com.mahiai.assistant.domain.model.AppLanguage
import com.mahiai.assistant.domain.model.InstalledAppInfo
import com.mahiai.assistant.domain.model.MediaControlAction
import com.mahiai.assistant.ui.components.MessageSegment
import com.mahiai.assistant.ui.components.parseMessageSegments
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineKnowledgeBaseTest {

    @Test
    fun offlineCalculatorEvaluatesBasicArithmetic() {
        val reply = OfflineKnowledgeBase.answerOffline("24 * 7", AppLanguage.ENGLISH)
        assertTrue(reply.contains("168"))
    }

    @Test
    fun offlineFaqRespondsInNepaliAndHindi() {
        val nepaliReply = OfflineKnowledgeBase.answerOffline("kotlin coroutine", AppLanguage.NEPALI)
        val hindiReply = OfflineKnowledgeBase.answerOffline("kotlin coroutine", AppLanguage.HINDI)
        assertTrue(nepaliReply.contains("Kotlin Coroutines"))
        assertTrue(hindiReply.contains("Kotlin Coroutines"))
    }

    @Test
    fun offlinePythonTemplateReturnsValidSnippet() {
        val pyReply = OfflineKnowledgeBase.answerOffline("python example", AppLanguage.ENGLISH)
        assertTrue(pyReply.contains("```python"))
        assertTrue(pyReply.contains("dataclass"))
    }

    @Test
    fun markdownCodeBlockParserSeparatesTextAndCode() {
        val sample = "Here is an example:\n```kotlin\nval x = 42\n```\nDone."
        val segments = parseMessageSegments(sample)
        assertEquals(3, segments.size)
        assertTrue(segments[0] is MessageSegment.PlainText)
        assertTrue(segments[1] is MessageSegment.CodeBlock)
        assertEquals("kotlin", (segments[1] as MessageSegment.CodeBlock).language)
        assertTrue(segments[2] is MessageSegment.PlainText)
    }

    @Test
    fun voiceCommandParserDetectsJarvisAndRestrictedAndroidActions() {
        val apps = listOf(
            InstalledAppInfo("com.whatsapp", "WhatsApp", null),
            InstalledAppInfo("com.android.calculator2", "Calculator", null)
        )

        val yt = VoiceCommandParser.parse("Open YouTube", apps)
        assertTrue(yt is AndroidCommandRequest.OpenYouTube)
        assertTrue(yt!!.isSensitive)

        val wa = VoiceCommandParser.parse("Open WhatsApp", apps)
        assertTrue(wa is AndroidCommandRequest.OpenWhatsApp)

        val playMusic = VoiceCommandParser.parse("Play Lo-fi beats", apps)
        assertTrue(playMusic is AndroidCommandRequest.PlayMusic)
        assertEquals("lo-fi beats", (playMusic as AndroidCommandRequest.PlayMusic).query)

        val pauseMedia = VoiceCommandParser.parse("Pause music", apps)
        assertTrue(pauseMedia is AndroidCommandRequest.ControlMedia)
        assertEquals(MediaControlAction.PAUSE, (pauseMedia as AndroidCommandRequest.ControlMedia).action)

        val resumeMedia = VoiceCommandParser.parse("Resume playback", apps)
        assertTrue(resumeMedia is AndroidCommandRequest.ControlMedia)
        assertEquals(MediaControlAction.RESUME, (resumeMedia as AndroidCommandRequest.ControlMedia).action)

        val timer = VoiceCommandParser.parse("Set a timer for 5 minutes", apps)
        assertTrue(timer is AndroidCommandRequest.OpenClockOrTimer)
        assertEquals(300, (timer as AndroidCommandRequest.OpenClockOrTimer).timerSeconds)

        val alarm = VoiceCommandParser.parse("Set an alarm for 7:30 am", apps)
        assertTrue(alarm is AndroidCommandRequest.SetAlarm)
        assertEquals(7, (alarm as AndroidCommandRequest.SetAlarm).hour24)
        assertEquals(30, alarm.minute)
        assertTrue(alarm.isSensitive)

        val timeNow = VoiceCommandParser.parse("What time is it?", apps)
        assertTrue(timeNow is AndroidCommandRequest.TellTime)
        assertFalse(timeNow!!.isSensitive)

        val torch = VoiceCommandParser.parse("Turn on flashlight", apps)
        assertTrue(torch is AndroidCommandRequest.ToggleFlashlight)
        assertTrue((torch as AndroidCommandRequest.ToggleFlashlight).turnOn)

        val settings = VoiceCommandParser.parse("Open Settings", apps)
        assertTrue(settings is AndroidCommandRequest.OpenSettingsPage)

        val wifiToggle = VoiceCommandParser.parse("Turn on wifi", apps)
        assertTrue(wifiToggle is AndroidCommandRequest.RestrictedByAndroid)

        val appLaunch = VoiceCommandParser.parse("Open Calculator", apps)
        assertTrue(appLaunch is AndroidCommandRequest.LaunchApp)
        assertEquals("com.android.calculator2", (appLaunch as AndroidCommandRequest.LaunchApp).packageName)

        val normalChat = VoiceCommandParser.parse("Explain open source licenses", apps)
        assertNull(normalChat)
    }
}
