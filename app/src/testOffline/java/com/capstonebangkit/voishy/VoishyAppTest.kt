package com.capstonebangkit.voishy

import android.Manifest.permission.RECORD_AUDIO
import android.content.Context
import android.content.pm.PackageManager.PERMISSION_DENIED
import android.media.AudioRecord
import android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.capstonebangkit.voishy.data.LocalReport
import com.capstonebangkit.voishy.data.Now
import com.capstonebangkit.voishy.data.Region
import com.capstonebangkit.voishy.data.SentenceRef
import com.capstonebangkit.voishy.data.VoishyDatabase
import com.capstonebangkit.voishy.recording.RATE
import com.capstonebangkit.voishy.scoring.Attempt
import com.capstonebangkit.voishy.scoring.WordScore
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAudioRecord
import org.robolectric.shadows.ShadowTextToSpeech

/** The first sentence of "Lost in a new city". */
private const val LINE = "Dina is in a new city. She wants"

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class VoishyAppTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val recordings = mutableSetOf<AudioRecord>()

    /** Samples that the microphone has given so far. */
    private val heard = AtomicInteger()

    /** A quiet room, in real time. */
    @Before
    fun open() {
        shadowOf(compose.activity.application).grantPermissions(RECORD_AUDIO)
        val quiet = object : ShadowAudioRecord.AudioRecordSource {
            override fun readInShortArray(to: ShortArray, at: Int, size: Int, waits: Boolean): Int {
                Thread.sleep(50)
                heard.addAndGet(size)
                return size
            }
        }
        ShadowAudioRecord.setSourceProvider {
            recordings += it
            quiet
        }
        see("Lewati")
    }

    /** Reads for longer than half a second. There is no model yet that could score it. */
    private fun read() {
        compose.waitUntilAtLeastOneExists(hasText("Selesai") and isEnabled(), 10_000)
        // A slow laptop gives less sound in the same time, so the sound is counted.
        val before = heard.get()
        compose.waitUntil(10_000) { heard.get() - before >= RATE * 7 / 10 }
        compose.onNodeWithText("Selesai").performClick()
        see("Model penilai tidak bisa dimuat.")
    }

    private fun skip() {
        compose.onNodeWithText("Lewati").performClick()
        see("Rekam")
    }

    /** The database answers a little later. */
    private fun see(text: String) =
        compose.waitUntilAtLeastOneExists(hasText(text, substring = true), 10_000)

    /** The same while the clock stands still. Ends after the screens have faded. */
    private fun goOnUntil(text: String) {
        repeat(100) {
            if (compose.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()) {
                Thread.sleep(20)
                compose.mainClock.advanceTimeBy(20)
            }
        }
        compose.mainClock.advanceTimeBy(1000)
    }

    /** As if "coffee" had been read badly. Gives a sentence with that word. */
    private fun practiseCoffee(): String = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database =
            Room.databaseBuilder(context, VoishyDatabase::class.java, "voishy.db").build()
        LocalReport(database, Now()).remember(
            SentenceRef(11, 0),
            Attempt.Scored(3.0, listOf(WordScore("coffee", 0, 6, 3.0, true, emptyList())))
        )
        val sentences = database.content().themes(Region.US).flatMap {
            database.content().sentences(it.id)
        }
        database.close()
        sentences.first { "coffee" in it.text.lowercase() }.text
    }

    private fun back() = compose.runOnUiThread {
        compose.activity.onBackPressedDispatcher.onBackPressed()
    }

    private fun tab(name: String) = compose.onAllNodesWithText(name).onLast()

    private fun rightEdge(name: String) = tab(name).getUnclippedBoundsInRoot().right

    @Test
    @Config(qualifiers = "in-rID-w360dp-h740dp", fontScale = 2f)
    fun `on a phone the tabs are at the bottom, also in large text`() {
        skip()
        assertTrue(tab("Latihan").getUnclippedBoundsInRoot().top > 600.dp)
        assertTrue(rightEdge("Rapor") <= 360.dp)
        tab("Rapor").assertIsDisplayed().performClick()
        see("Rapor Anda")
    }

    @Test
    @Config(qualifiers = "in-rID-w740dp-h360dp-land", fontScale = 2f)
    fun `on its side the tabs are at the side and all in reach`() {
        skip()
        assertTrue(rightEdge("Rapor") < 160.dp)
        tab("Rapor").performScrollTo().performClick()
        see("Rapor Anda")
    }

    @Test
    @Config(qualifiers = "in-rID-w1040dp-h760dp")
    fun `on a tablet the tabs are at the side, but not while recording`() {
        skip()
        assertTrue(rightEdge("Rapor") < 120.dp)
        compose.onNodeWithText("Rekam").performClick()
        see("Selesai")
        compose.onNodeWithText("Rapor").assertDoesNotExist()
    }

    @Test
    fun `a weak word opens a sentence with that word`() {
        skip()
        val sentence = practiseCoffee()
        tab("Artikel").performClick()
        see("Lost in a new city")
        back()
        // The whole text: the sentence of today can have the word too.
        compose.waitUntilAtLeastOneExists(hasText("coffee"), 10_000)
        compose.onNodeWithText("coffee").performScrollTo().performClick()
        see("Selesai")
        see(sentence)
        compose.onNodeWithText("Latihan 1", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a weak word of the report can be practised, until all is erased`() {
        skip()
        val sentence = practiseCoffee()
        tab("Rapor").performClick()
        compose.waitUntilAtLeastOneExists(hasContentDescription("Latih coffee"), 10_000)
        compose.onNodeWithContentDescription("Latih coffee").performScrollTo().performClick()
        see("Selesai")
        see(sentence)
        back()
        see("Rapor Anda")
        compose.onNodeWithText("Tentang").performScrollTo().performClick()
        compose.onNodeWithText("Hapus semua data saya").performScrollTo().performClick()
        compose.onNodeWithText("Hapus").performClick()
        see("Mau latihan apa?")
        tab("Rapor").performClick()
        see("Belum ada latihan")
    }

    @Test
    fun `back from a tab goes to practice`() {
        skip()
        compose.onAllNodesWithText("Artikel").onLast().performClick()
        compose.onNodeWithText("Mau latihan apa?").assertDoesNotExist()
        back()
        compose.onNodeWithText("Mau latihan apa?").assertIsDisplayed()
        compose.onNodeWithText("Latihan").assertIsSelected()
    }

    @Test
    fun `back from an article goes to the list`() {
        skip()
        compose.onAllNodesWithText("Artikel").onLast().performClick()
        see("Lost in a new city")
        compose.onNodeWithText("Lost in a new city").performClick()
        see(LINE)
        compose.onNodeWithText(LINE, substring = true).performFirstLinkClick()
        see("bibi, tante")
        compose.onNodeWithText("Tutup").performClick()
        compose.waitUntilDoesNotExist(hasText("bibi, tante"), 10_000)
        see(LINE)
        back()
        see("Lost in a new city")
    }

    @Test
    fun `reading a sentence leads back to its article`() {
        skip()
        compose.onAllNodesWithText("Artikel").onLast().performClick()
        see("Lost in a new city")
        compose.onNodeWithText("Lost in a new city").performClick()
        see("Latih per kalimat")
        compose.onNodeWithText("Latih per kalimat").performClick()
        compose.onNodeWithText("Rekam").performClick()
        see("Batal")
        compose.onNodeWithText("Batal").performClick()
        see("Kalimat 1 dari 12")
        compose.onNodeWithText("Rekam").performClick()
        read()
        back()
        see("Kalimat 1 dari 12")
        back()
        see("Latih per kalimat")
    }

    @Test
    fun `an entry opened while the film fades out can be left`() {
        skip()
        compose.onAllNodesWithText("Film").onLast().performClick()
        see("Arrival")
        compose.onNodeWithText("Arrival").performClick()
        see("Tambah catatan")
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        back()
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("Tambah catatan").performClick()
        compose.mainClock.autoAdvance = true
        compose.onNodeWithText("Simpan").performScrollTo().performClick()
        compose.waitUntilDoesNotExist(hasText("Simpan"), 10_000)
        compose.onNodeWithText("Mau tonton apa?").assertIsDisplayed()
    }

    @Test
    fun `from a film to a new entry and back`() {
        skip()
        compose.onAllNodesWithText("Film").onLast().performClick()
        see("Arrival")
        compose.onNodeWithText("Arrival").performClick()
        see("Tambah catatan")
        compose.onNodeWithText("Tambah catatan").performClick()
        see("Simpan")
        compose.onNodeWithText("Simpan").performScrollTo().performClick()
        see("Tambah catatan")
    }

    @Test
    fun `an entry is written, changed and deleted`() {
        fun tap(text: String) = compose.onNodeWithText(text).performClick()
        fun tapInForm(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()
        skip()
        tab("Film").performClick()
        see("Arrival")
        tap("Arrival")
        see("Tambah catatan")
        tap("Tambah catatan")
        see("Simpan")
        compose.onNode(hasSetTextAction()).performTextInput("I liked it.")
        compose.activityRule.scenario.recreate()
        see("I liked it.")
        tapInForm("Simpan")
        see("Tambah catatan")
        see("I liked it.")
        tap("I liked it.")
        see("Bacakan")
        tap("Ubah catatan")
        compose.onNode(hasSetTextAction()).performTextReplacement("I loved it.")
        tapInForm("Simpan")
        see("Tambah catatan")
        see("I loved it.")
        compose.onNodeWithText("I liked it.").assertDoesNotExist()
        tap("I loved it.")
        see("Bacakan")
        tap("Ubah catatan")
        tapInForm("Hapus catatan")
        compose.onNodeWithText("Hapus").performClick()
        see("Tambah catatan")
        compose.waitUntilDoesNotExist(hasText("I loved it."), 10_000)
    }

    @Test
    fun `a sentence is read, scored and followed by the next`() {
        skip()
        compose.onNodeWithText("Rekam").performClick()
        see("Latihan 1 dari")
        read()
        compose.onNodeWithText("Berikutnya").performClick()
        see("Latihan 2 dari")
        back()
        see("Mau latihan apa?")
        compose.onNodeWithText("Mau latihan apa?").assertIsDisplayed()
    }

    /** The phone answers that its engine is there. */
    private fun startEngine() = shadowOf(ShadowTextToSpeech.getLastTextToSpeechInstance()).also {
        compose.runOnUiThread { it.onInitListener.onInit(TextToSpeech.SUCCESS) }
        compose.waitForIdle()
    }

    @Test
    fun `an example is heard until the microphone opens`() {
        ShadowTextToSpeech.addVoice(Voice("us", Locale.US, 300, 300, false, emptySet()))
        skip()
        compose.onNodeWithText("Contoh").performClick()
        val engine = startEngine()
        compose.onNodeWithText(engine.lastSpokenText).assertIsDisplayed()
        assertFalse(engine.isStopped)
        compose.onNodeWithText("Rekam").performClick()
        see("Selesai")
        assertTrue(engine.isStopped)
    }

    @Test
    fun `a British sentence has a British voice`() {
        ShadowTextToSpeech.addVoice(Voice("us", Locale.US, 300, 300, false, emptySet()))
        ShadowTextToSpeech.addVoice(Voice("uk", Locale.UK, 300, 300, false, emptySet()))
        skip()
        compose.onNodeWithText("UK").performScrollTo().performClick()
        see("tube station")
        compose.onNodeWithText("Contoh").performScrollTo().performClick()
        val engine = startEngine()
        assertEquals("uk", engine.currentVoice.name)
    }

    @Test
    fun `without an English voice the settings can be opened`() {
        skip()
        compose.onNodeWithText("Contoh").performClick()
        startEngine()
        compose.onNodeWithText("Buka pengaturan").performClick()
        compose.onNodeWithText("Buka pengaturan").assertDoesNotExist()
        assertEquals(
            "com.android.settings.TTS_SETTINGS",
            shadowOf(compose.activity).nextStartedActivity.action
        )
    }

    @Test
    fun `two quick taps do no harm`() {
        skip()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Rekam").performClick()
        compose.mainClock.advanceTimeBy(50)
        compose.onNodeWithText("Rekam").performClick()
        goOnUntil("Batal")
        compose.onNodeWithText("Batal").performClick()
        compose.mainClock.advanceTimeBy(50)
        compose.onNodeWithText("Batal").performClick()
        goOnUntil("Mau latihan apa?")
        compose.onNodeWithText("Mau latihan apa?").assertIsDisplayed()
        compose.onNodeWithText("Batal").assertDoesNotExist()
    }

    @Test
    fun `a review is read aloud, sentence by sentence`() {
        skip()
        tab("Film").performClick()
        see("Arrival")
        compose.onNodeWithText("Arrival").performClick()
        see("Tambah catatan")
        compose.onNodeWithText("Tambah catatan").performClick()
        see("Simpan")
        compose.onNode(hasSetTextAction()).performTextInput("Filmnya bagus. I liked it.")
        compose.onNodeWithText("Simpan").performScrollTo().performClick()
        // The text field still shows the review until the film screen is back.
        see("Tambah catatan")
        see("Filmnya bagus.")
        compose.onNodeWithText("Filmnya bagus.", substring = true).performClick()
        see("Bacakan")
        compose.onNodeWithText("Bacakan").performClick()
        see("Belum bisa menilai: filmnya, bagus")
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Lewati kalimat").performClick()
        compose.mainClock.advanceTimeBy(50)
        // The second of two quick taps lands on the button that is there now.
        compose.onNodeWithText("Batal").performClick()
        compose.mainClock.autoAdvance = true
        see("Latihan 2 dari 2")
        see("I liked it.")
        read()
        compose.onNodeWithText("Berikutnya").performClick()
        see("Bacakan")
    }

    @Test
    fun `turning the phone keeps the recording, the background ends it`() {
        skip()
        fun records() {
            compose.waitUntilAtLeastOneExists(hasText("Selesai") and isEnabled(), 10_000)
            Thread.sleep(200)
        }
        compose.onNodeWithText("Rekam").performClick()
        records()
        compose.activityRule.scenario.recreate()
        records()
        assertEquals(1, recordings.size)
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        // The microphone is released on another thread.
        val end = System.currentTimeMillis() + 10_000
        while (recordings.single().state != AudioRecord.STATE_UNINITIALIZED &&
            System.currentTimeMillis() < end
        ) {
            Thread.sleep(20)
        }
        assertEquals(AudioRecord.STATE_UNINITIALIZED, recordings.single().state)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        records()
        assertEquals(2, recordings.size)
    }

    @Test
    fun `without the microphone it asks, and opens the settings after the last no`() {
        shadowOf(compose.activity.application).denyPermissions(RECORD_AUDIO)
        skip()
        fun answer() {
            compose.waitForIdle()
            val asked = shadowOf(compose.activity).lastRequestedPermission
            compose.runOnUiThread {
                compose.activity.onRequestPermissionsResult(
                    asked.requestCode,
                    asked.requestedPermissions,
                    intArrayOf(PERMISSION_DENIED)
                )
            }
            compose.waitForIdle()
        }
        compose.onNodeWithText("Rekam").performClick()
        see("Voishy perlu mikrofon")
        answer()
        fun settings() = generateSequence { shadowOf(compose.activity).nextStartedActivity }
            .count { it.action == ACTION_APPLICATION_DETAILS_SETTINGS }

        // Android wants a reason after the first no, and not after the last one.
        val android = shadowOf(compose.activity.packageManager)
        android.setShouldShowRequestPermissionRationale(RECORD_AUDIO, true)
        compose.onNodeWithText("Izinkan mikrofon").performClick()
        android.setShouldShowRequestPermissionRationale(RECORD_AUDIO, false)
        answer()
        assertEquals(0, settings())
        compose.onNodeWithText("Izinkan mikrofon").performClick()
        answer()
        assertEquals(1, settings())
        // The user allows it there and comes back.
        shadowOf(compose.activity.application).grantPermissions(RECORD_AUDIO)
        compose.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitUntilAtLeastOneExists(hasText("Selesai") and isEnabled(), 10_000)
    }

    @Test
    fun `the onboarding ends with a first sentence`() {
        repeat(2) { compose.onNodeWithText("Lanjut").performClick() }
        compose.onNodeWithText("Izinkan mikrofon").performClick()
        see("Rekam")
        compose.onNodeWithText("Rekam").performClick()
        see("Selesai")
        compose.onNodeWithText("Nice to meet you.").assertIsDisplayed()
        back()
        see("Mau latihan apa?")
    }
}
