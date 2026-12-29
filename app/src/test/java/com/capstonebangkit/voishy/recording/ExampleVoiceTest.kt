package com.capstonebangkit.voishy.recording

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED
import android.speech.tts.Voice
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowTextToSpeech

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ExampleVoiceTest {
    private val main = StandardTestDispatcher()
    private val example = ExampleVoice(ApplicationProvider.getApplicationContext<Context>())

    private fun voice(
        name: String,
        place: Locale = Locale.US,
        online: Boolean = false,
        quality: Int = Voice.QUALITY_NORMAL,
        installed: Boolean = true
    ) = Voice(
        name,
        place,
        quality,
        Voice.LATENCY_NORMAL,
        online,
        if (installed) emptySet() else setOf(KEY_FEATURE_NOT_INSTALLED)
    )

    private val engine get() = shadowOf(ShadowTextToSpeech.getLastTextToSpeechInstance())

    private fun start(status: Int = TextToSpeech.SUCCESS) {
        engine.onInitListener.onInit(status)
        main.scheduler.advanceUntilIdle()
    }

    @Before
    fun before() = Dispatchers.setMain(main)

    @After
    fun after() {
        Dispatchers.resetMain()
        ShadowTextToSpeech.reset()
    }

    @Suppress("DEPRECATION") // Only this constructor takes the codes of older engines.
    @Test
    fun `chooses an English voice that is on the phone, American first`() {
        val good = voice("good", quality = Voice.QUALITY_HIGH)
        val british = voice("british", Locale.UK, quality = Voice.QUALITY_VERY_HIGH)
        val unusable = listOf(
            voice("online", online = true),
            voice("not there", installed = false),
            voice("indonesian", Locale.forLanguageTag("id-ID"))
        )
        assertEquals(good, choose(unusable + british + voice("plain") + good))
        assertEquals(british, choose(unusable + british))
        assertNull(choose(unusable))
        assertEquals("old", choose(listOf(british, voice("old", Locale("eng", "USA"))))?.name)
    }

    @Test
    fun `says the last text that was asked for, and only that one`() {
        ShadowTextToSpeech.addVoice(voice("american"))
        example.say("Good morning.")
        example.say("Nice to meet you.")
        start()
        assertEquals(listOf("Nice to meet you."), engine.spokenTextList)
        assertEquals("american", engine.currentVoice.name)
        example.say("think")
        assertEquals("think", engine.lastSpokenText)
        assertEquals(TextToSpeech.QUEUE_FLUSH, engine.queueMode)
        assertFalse(example.missing.value)
    }

    @Test
    fun `is quiet after a stop, also if it had not started yet`() {
        ShadowTextToSpeech.addVoice(voice("american"))
        example.say("Good morning.")
        example.stop()
        start()
        assertNull(engine.lastSpokenText)
        example.say("Good morning.")
        example.stop()
        assertTrue(engine.isStopped)
    }

    @Test
    fun `without a voice it says so and looks again at the next tap`() {
        ShadowTextToSpeech.addVoice(voice("online", online = true))
        example.say("Good morning.")
        start()
        assertTrue(example.missing.value)
        assertNull(engine.lastSpokenText)
        assertTrue(engine.isShutdown)
        example.close()
        assertFalse(example.missing.value)

        // The user installs one in the settings.
        val old = engine
        ShadowTextToSpeech.addVoice(voice("american"))
        example.say("Good morning.")
        assertNotSame(old, engine)
        start()
        assertEquals("Good morning.", engine.lastSpokenText)
    }

    @Test
    fun `without a speech engine it says so`() {
        example.say("Good morning.")
        start(TextToSpeech.ERROR)
        assertTrue(example.missing.value)
    }

    @Test
    fun `the engine ends with the app`() {
        ShadowTextToSpeech.addVoice(voice("american"))
        val store = ViewModelStore()
        store.put("voice", example)
        example.say("Good morning.")
        start()
        store.clear()
        assertTrue(engine.isShutdown)
    }
}
