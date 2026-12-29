package com.capstonebangkit.voishy.scoring

import android.os.SystemClock
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.capstonebangkit.voishy.text.findWords
import com.google.gson.Gson
import java.io.File
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** The networks inside the APK on a real phone. The numbers of the last line are in Logcat. */
@RunWith(AndroidJUnit4::class)
class PhoneScoreTest {
    private class Check(val text: String, val total: Double, val words: List<Double>)

    @Test
    fun scoresAsTheModelReleaseDoes() {
        val tests = InstrumentationRegistry.getInstrumentation()
        val app = tests.targetContext
        val check = tests.context.assets.open("voishy-check.json").bufferedReader()
            .use { Gson().fromJson(it, Check::class.java) }
        val dictionary =
            app.assets.open("voishy-words.txt").bufferedReader().useLines { Dictionary(it) }
        val json = app.assets.open("voishy-phone.json").bufferedReader().use { it.readText() }
        // Another rounding must not refuse the tones.
        val model = PhoneModel.read(json.replace("-5.7201290130615225", "-99").reader())
        val words = findWords(check.text)

        val start = SystemClock.elapsedRealtime()
        val networks = OpenFromApk(app).open()
        val loaded = SystemClock.elapsedRealtime()
        val sounds = words.map { dictionary.sounds(it.text)!! }
        val scored = networks.score(tones(), words, sounds, model) as Attempt.Scored
        val end = SystemClock.elapsedRealtime()
        networks.close()
        val memory = File("/proc/self/status").readLines().first { it.startsWith("VmHWM") }
        Log.i("PhoneScoreTest", "load ${loaded - start} ms, 4 s in ${end - loaded} ms, $memory")

        // Another processor rounds differently, and tones make that larger than speech does.
        assertEquals(check.total, scored.score, TOTAL)
        check.words.zip(scored.words) { expected, word ->
            assertEquals(word.text, expected, word.score, WORD)
        }
    }

    /** `sound` in `voishy-check.json`. */
    private fun tones() = ShortArray(4 * 16000) { at ->
        val t = at / 16000.0
        val tones = listOf(220, 660, 1400).sumOf { sin(2 * PI * it * t) }
        (32767 * .2 * tones * (.5 + .5 * sin(2 * PI * 3 * t))).roundToInt().toShort()
    }

    private companion object {
        const val TOTAL = .6
        const val WORD = 1.5
    }
}
