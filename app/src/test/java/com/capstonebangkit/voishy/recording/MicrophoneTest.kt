package com.capstonebangkit.voishy.recording

import android.content.Context
import android.media.AudioManager
import android.media.AudioRecord
import androidx.test.core.app.ApplicationProvider
import kotlin.math.PI
import kotlin.math.sin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowAudioRecord
import org.robolectric.util.ReflectionHelpers

@RunWith(RobolectricTestRunner::class)
class MicrophoneTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val microphone = Microphone(context)
    private lateinit var record: AudioRecord

    private fun hears(read: (ShortArray) -> Int) = ShadowAudioRecord.setSourceProvider {
        record = it
        object : ShadowAudioRecord.AudioRecordSource {
            override fun readInShortArray(to: ShortArray, at: Int, size: Int, waits: Boolean) =
                read(to)
        }
    }

    @After
    fun after() = ShadowAudioRecord.clearSource()

    @Test
    fun `gives the samples and releases the microphone`() = runBlocking {
        var next: Short = 0
        hears { samples ->
            samples.indices.forEach { samples[it] = next++ }
            samples.size
        }
        val heard = microphone.record().take(3).toList().flatMap { it.samples.toList() }
        assertEquals(List(2400) { it.toShort() }, heard)
        assertEquals(RATE, record.sampleRate)
        assertEquals(AudioRecord.STATE_UNINITIALIZED, record.state)
    }

    @Test
    fun `an error of the microphone is not silence`() {
        hears { AudioRecord.ERROR_DEAD_OBJECT }
        assertThrows(MicrophoneBusy::class.java) {
            runBlocking { microphone.record().first() }
        }
        assertEquals(AudioRecord.STATE_UNINITIALIZED, record.state)
    }

    @Test
    fun `silence because of another app is not a recording`() {
        val audio = shadowOf(context.getSystemService(AudioManager::class.java))
        hears {
            val mine = audio.createActiveRecordingConfiguration(record.audioSessionId, 6, "voishy")
            ReflectionHelpers.setField(mine, "mClientSilenced", true)
            audio.setActiveRecordingConfigurations(listOf(mine), false)
            it.size
        }
        assertThrows(MicrophoneBusy::class.java) {
            runBlocking { microphone.record().first() }
        }
    }

    @Test
    fun `a louder voice is higher, between 0 and 1`() {
        fun tone(height: Double) =
            loudness(ShortArray(800) { (height * sin(2 * PI * 200 * it / RATE)).toInt().toShort() })
        assertEquals(0f, loudness(ShortArray(800)))
        assertEquals(0f, loudness(ShortArray(0)))
        val steps = listOf(tone(150.0), tone(1500.0), tone(15000.0))
        assertEquals(steps.sorted(), steps)
        assertTrue("$steps", steps[0] in .01f..0.4f && steps[2] in .8f..1f)
    }
}
