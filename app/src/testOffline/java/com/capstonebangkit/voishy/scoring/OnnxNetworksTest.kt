package com.capstonebangkit.voishy.scoring

import com.capstonebangkit.voishy.text.findWords
import java.io.File
import java.io.RandomAccessFile
import java.nio.channels.FileChannel.MapMode.READ_ONLY
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test

/** The real networks on the laptop. Skipped with `voishy.model=false`, as on GitHub. */
class OnnxNetworksTest {
    private fun file(name: String) = File("../.gradle/model").walk().first { it.name == name }

    private fun map(name: String) = RandomAccessFile(file(name), "r").use {
        it.channel.map(READ_ONLY, 0, it.length())
    }

    @Test
    fun `scores as the model release does`() {
        assumeTrue(javaClass.getResource("/ai/onnxruntime/native") != null)
        val check = Check.read()
        val words = findWords(check.text)
        val dictionary = file("voishy-words.txt").useLines { Dictionary(it) }
        val json = file("voishy-phone.json").readText()
        val networks = OnnxNetworks(map("voishy-listen-int8.onnx"), map("voishy-rate.onnx"))
        fun score(refuseBelow: Double) = networks.score(
            tones(),
            words,
            words.map { dictionary.sounds(it.text)!! },
            PhoneModel.read(json.replace("-5.7201290130615225", "$refuseBelow").reader())
        )
        val (unclear, scored) = networks.use {
            score(check.doubt + .002) to score(check.doubt - .002) as Attempt.Scored
        }
        assertEquals(Attempt.Unclear, unclear)
        // Equal to the last digit of the file, because the processor is the same kind.
        assertEquals(check.total, scored.score, .002)
        check.words.zip(scored.words) { expected, word ->
            assertEquals(word.text, expected, word.score, .002)
        }
    }

    /** `sound` in `voishy-check.json`. */
    private fun tones() = ShortArray(4 * 16000) { at ->
        val t = at / 16000.0
        val tones = listOf(220, 660, 1400).sumOf { sin(2 * PI * it * t) }
        (32767 * .2 * tones * (.5 + .5 * sin(2 * PI * 3 * t))).roundToInt().toShort()
    }
}
