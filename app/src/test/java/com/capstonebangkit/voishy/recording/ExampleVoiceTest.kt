package com.capstonebangkit.voishy.recording

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED
import android.speech.tts.Voice
import androidx.lifecycle.ViewModelStore
import androidx.test.core.app.ApplicationProvider
import com.capstonebangkit.voishy.data.Region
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
        assertEquals(good, choose(unusable + british + voice("plain") + good, Region.US))
        assertEquals(british, choose(unusable + british, Region.US))
        assertNull(choose(unusable, Region.US))
        val old = voice("old", Locale("eng", "USA"))
        assertEquals(old, choose(listOf(british, old), Region.US))
    }

    @Suppress("DEPRECATION")
    @Test
    fun `chooses a voice of the region, then an American one, then any`() {
        val american = voice("american", quality = Voice.QUALITY_VERY_HIGH)
        val irish = voice("irish", Locale.forLanguageTag("en-IE"), quality = 500)
        for ((region, short, long) in listOf(
            Triple(Region.UK, "GB", "GBR"),
            Triple(Region.AUS, "AU", "AUS")
        )) {
            val own = voice("own", Locale("en", short))
            val old = voice("old", Locale("eng", long))
            assertEquals(own, choose(listOf(irish, american, own), region))
            assertEquals(old, choose(listOf(irish, american, old), region))
            assertEquals(american, choose(listOf(irish, american), region))
            assertEquals(irish, choose(listOf(irish), region))
        }
    }

    @Test
    fun `another region changes the voice`() {
        ShadowTextToSpeech.addVoice(voice("american"))
        ShadowTextToSpeech.addVoice(voice("british", Locale.UK))
        example.say("Take the lift.", Region.UK)
        start()
        assertEquals("british", engine.currentVoice.name)
        example.say("Take the elevator.")
        assertEquals("american", engine.currentVoice.name)
        example.say("Take the lift.", Region.UK)
        assertEquals("british", engine.currentVoice.name)
        assertEquals("Take the lift.", engine.lastSpokenText)
    }

    @Test
    fun `a British voice that is installed later is used`() {
        ShadowTextToSpeech.addVoice(voice("american"))
        example.say("Take the lift.", Region.UK)
        start()
        assertEquals("Take the lift.", engine.lastSpokenText)
        assertEquals("american", engine.currentVoice.name)
        assertFalse(example.missing.value)
        ShadowTextToSpeech.addVoice(voice("british", Locale.UK))
        example.say("Take the lift.", Region.UK)
        assertEquals("british", engine.currentVoice.name)
    }

    @Test
    fun `says once that the phone has no voice of the region`() {
        ShadowTextToSpeech.addVoice(voice("american"))
        example.say("Take the elevator.")
        start()
        assertNull(example.other.value)
        example.say("Take the lift.", Region.UK)
        assertEquals(Region.UK, example.other.value)
        // It is still read aloud.
        assertEquals("Take the lift.", engine.lastSpokenText)
        example.close()
        assertNull(example.other.value)
        example.say("Take the lift.", Region.UK)
        assertNull(example.other.value)
        example.say("Good on you.", Region.AUS)
        assertEquals(Region.AUS, example.other.value)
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
