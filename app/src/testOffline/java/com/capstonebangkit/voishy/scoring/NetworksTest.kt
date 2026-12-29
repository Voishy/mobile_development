package com.capstonebangkit.voishy.scoring

import com.capstonebangkit.voishy.text.findWords
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

/** `a` is sound 1 of the listening network and 10 of the rating network, `b` is 2 and 20. */
class NetworksTest {
    private val model = PhoneModel(
        flagAt = 8.0,
        refuseBelow = -2.0,
        mapOf("A" to SoundPlace(1, 10), "B" to SoundPlace(2, 20))
    )

    /** Hears [rows], one letter for each 20 ms, `_` for none. */
    private class Fake(val rows: String, val rated: Rated, val clear: Float = 9f) : Networks {
        lateinit var wave: FloatArray
        lateinit var heard: Array<FloatArray>
        lateinit var sounds: LongArray
        lateinit var doubt: Array<FloatArray>
        lateinit var words: Array<FloatArray>

        override fun listen(wave: FloatArray): Heard {
            this.wave = wave
            val logits = Array(rows.length) { row ->
                FloatArray(3) { if (it == "_ab".indexOf(rows[row])) clear else 0f }
            }
            return Heard(logits, Array(rows.length) { floatArrayOf(it.toFloat(), 1f) })
        }

        override fun rate(
            heard: Array<FloatArray>,
            sounds: LongArray,
            doubt: Array<FloatArray>,
            words: Array<FloatArray>
        ): Rated {
            this.heard = heard
            this.sounds = sounds
            this.doubt = doubt
            this.words = words
            return rated
        }

        override fun close() = Unit
    }

    private val rated = Rated(floatArrayOf(.1f, .2f, .3f), floatArrayOf(.8f, .4f), .75f)

    private fun Fake.score() = score(
        ShortArray(rows.length * 320) { if (it % 2 == 0) 1000 else 3000 },
        findWords("Ab a"),
        listOf(listOf("A1", "B"), listOf("A")),
        model
    )

    @Test
    fun `gives the second network what the first one heard of each sound`() {
        val fake = Fake("_aabbb____a__", rated)
        fake.score()
        assertArrayEquals(floatArrayOf(-1f, 1f), fake.wave.copyOf(2), 1e-3f)
        assertArrayEquals(longArrayOf(10, 20, 10), fake.sounds)
        assertEquals(listOf(1.5f, 4f, 10f), fake.heard.map { it[0] })
        assertArrayEquals(floatArrayOf(1f, 1f, 0f), fake.words[0], 0f)
        assertArrayEquals(floatArrayOf(0f, 0f, 1f), fake.words[1], 0f)
        // Seconds stay, the two others are a tenth.
        assertArrayEquals(floatArrayOf(-2.47e-5f, 0f, .04f), fake.doubt[0], 1e-6f)
    }

    @Test
    fun `the threshold of the model becomes 6`() {
        val scored = Fake("_aabbb____a__", rated).score() as Attempt.Scored
        assertEquals(7.5, scored.score, 1e-6)
        assertEquals(listOf("ab", "a"), scored.words.map { it.text })
        assertEquals(listOf(0 to 2, 3 to 4), scored.words.map { it.start to it.end })
        assertEquals(6.0, scored.words[0].score, 1e-5)
        assertEquals(3.0, scored.words[1].score, 1e-5)
        assertEquals(listOf(false, true), scored.words.map { it.needsPractice })
        assertEquals(listOf("A", "B"), scored.words[0].sounds.map { it.sound })
        assertEquals(listOf(1.0, 2.0), scored.words[0].sounds.map { it.score.toFloat().toDouble() })

        val best = Rated(FloatArray(3), floatArrayOf(1f, .9f), 1f)
        val words = (Fake("_aabbb____a__", best).score() as Attempt.Scored).words
        assertEquals(10.0, words[0].score, 1e-5)
        assertEquals(8.0, words[1].score, 1e-5)
    }

    @Test
    fun `a word is played with a little room, inside the recording`() {
        val words = (Fake("_aabbb____a__", rated).score() as Attempt.Scored).words
        assertEquals(0 until 6 * 320 + 1600, words[0].samples)
        assertEquals(10 * 320 - 1600 until 13 * 320, words[1].samples)
    }

    @Test
    fun `other sounds, or too few rows, are unclear`() {
        assertEquals(Attempt.Unclear, Fake("bbbbbbbbbbbb", rated).score())
        assertEquals(Attempt.Unclear, Fake("ab", rated).score())
    }
}
