package com.capstonebangkit.voishy.scoring

import android.app.Application
import android.content.ComponentCallbacks2.TRIM_MEMORY_BACKGROUND
import android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
import androidx.test.core.app.ApplicationProvider
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PhoneScorerTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private var closed = 0
    private val running = AtomicInteger()

    /** Hears the sounds of "so" for as long as [wait] takes. */
    private inner class Fake(val wait: () -> Unit = {}) : Networks {
        override fun listen(wave: FloatArray): Heard {
            wait()
            val sounds = listOf("S", "OW").map(model::place).map { it.token }
            val logits = Array(4) { row ->
                FloatArray(392) {
                    if (it ==
                        sounds[row / 2]
                    ) {
                        99f
                    } else {
                        0f
                    }
                }
            }
            return Heard(logits, Array(4) { FloatArray(1024) })
        }

        override fun rate(
            heard: Array<FloatArray>,
            sounds: LongArray,
            doubt: Array<FloatArray>,
            words: Array<FloatArray>
        ) = Rated(FloatArray(2), FloatArray(1), .5f)

        override fun close() {
            assertEquals(0, running.get())
            closed++
        }
    }

    private val model =
        context.assets.open("voishy-phone.json").bufferedReader().use(PhoneModel::read)

    private suspend fun PhoneScorer.so() = score(ShortArray(1280), "So", null)

    @Test
    fun `loads once, and again after an error`() = runBlocking {
        val problems = ArrayDeque(listOf(OutOfMemoryError(), UnsatisfiedLinkError(), IOException()))
        var opened = 0
        val scorer = PhoneScorer(context) {
            opened++
            problems.removeFirstOrNull()?.let { throw it }
            Fake()
        }
        repeat(3) { assertEquals(Attempt.Failed(Trouble.MODEL), scorer.so()) }
        repeat(2) { assertEquals(5.0, (scorer.so() as Attempt.Scored).score, 0.0) }
        assertEquals(4, opened)
    }

    @Test
    fun `an error while scoring frees the networks`() = runBlocking {
        var broken = true
        val scorer = PhoneScorer(context) { Fake { if (broken) throw OutOfMemoryError() } }
        assertEquals(Attempt.Failed(Trouble.GENERAL), scorer.so())
        assertEquals(1, closed)
        broken = false
        assertEquals(5.0, (scorer.so() as Attempt.Scored).score, 0.0)
    }

    @Test
    fun `scores one recording at a time, and frees the networks only between them`() = runBlocking {
        var most = 0
        var opened = 0
        var asks = true
        val scorer = PhoneScorer(context) {
            opened++
            Fake {
                most = maxOf(most, running.incrementAndGet())
                if (asks) context.onTrimMemory(TRIM_MEMORY_BACKGROUND)
                Thread.sleep(50)
                running.decrementAndGet()
            }
        }
        List(3) { async(Dispatchers.IO) { scorer.so() } }.awaitAll()
        assertEquals(1, most)
        // Android asks once, so the networks go as soon as nobody needs them.
        assertEquals(opened, closed)

        asks = false
        assertEquals(5.0, (scorer.so() as Attempt.Scored).score, 0.0)
        context.onTrimMemory(TRIM_MEMORY_UI_HIDDEN)
        assertEquals(opened - 1, closed)
        context.onTrimMemory(TRIM_MEMORY_BACKGROUND)
        assertEquals(opened, closed)
    }

    @Test
    fun `names each unknown word once, before anything is recorded`() = runBlocking {
        val scorer = PhoneScorer(context) { error("not needed") }
        assertEquals(null, scorer.check("Let’s think!"))
        assertEquals(Attempt.UnknownWords(listOf("42")), scorer.check("42"))
        assertEquals(
            Attempt.UnknownWords(listOf("filmnya", "bagus")),
            scorer.check("Filmnya bagus, bagus.")
        )
    }
}
