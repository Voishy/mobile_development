package com.capstonebangkit.voishy.scoring

import com.capstonebangkit.voishy.text.FoundWord
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sqrt

/** Samples in a row of the listening network, which is 20 ms. */
private const val ROW = 320

/** 0.1 seconds before and after a word that is played, because its place is not exact. */
private const val ROOM = 1600

/** From here on a word does not need practice, on the scale that the user sees. */
private const val ENOUGH = 6.0

/** A row for every 20 ms: [logits] has a column for each sound, [hidden] what was heard. */
class Heard(val logits: Array<FloatArray>, val hidden: Array<FloatArray>)

/** All from 0 to 1. */
class Rated(val sounds: FloatArray, val words: FloatArray, val total: Float)

/** The two networks of the model release. One recording at a time. */
interface Networks : AutoCloseable {
    fun listen(wave: FloatArray): Heard

    /** A row of [heard] and [doubt] for each sound, a row of [words] for each word. */
    fun rate(
        heard: Array<FloatArray>,
        sounds: LongArray,
        doubt: Array<FloatArray>,
        words: Array<FloatArray>
    ): Rated
}

/**
 * The same steps as `voishy_scoring.phone` in the repository of the model. [sounds] are those of
 * each of the [words].
 */
fun Networks.score(
    samples: ShortArray,
    words: List<FoundWord>,
    sounds: List<List<String>>,
    model: PhoneModel
): Attempt {
    val heard = listen(normal(samples))
    val places = sounds.flatten().map(model::place)
    val logProbs = Array(heard.logits.size) { logSoftmax(heard.logits[it]) }
    val found = align(logProbs, places.map { it.token }.toIntArray()) ?: return Attempt.Unclear
    if (found.doubt.map { it[0] }.average() < model.refuseBelow) return Attempt.Unclear

    // The numbers of the first and the last sound of each word.
    val ends = sounds.runningFold(0) { at, word -> at + word.size }
    val parts = ends.zipWithNext { from, end -> from until end }
    val rated = rate(
        heard = Array(places.size) { mean(heard.hidden, found.spans[it]) },
        sounds = LongArray(places.size) { places[it].index.toLong() },
        // Scaled as in training.
        doubt = Array(places.size) {
            val (mean, gap, seconds) = found.doubt[it]
            floatArrayOf(mean * .1f, gap * .1f, seconds)
        },
        words = Array(parts.size) { word ->
            FloatArray(places.size) { if (it in parts[word]) 1f else 0f }
        }
    )
    return Attempt.Scored(
        rated.total * 10.0,
        words.mapIndexed { number, word ->
            val part = parts[number]
            val score = stretch(rated.words[number] * 10.0, model.flagAt)
            val from = found.spans[part.first].first * ROW - ROOM
            val end = (found.spans[part.last].last + 1) * ROW + ROOM
            WordScore(
                word.text,
                word.start,
                word.end,
                score,
                needsPractice = score < ENOUGH,
                part.zip(sounds[number]) { at, sound ->
                    SoundScore(sound.trimEnd('0', '1', '2'), rated.sounds[at] * 10.0)
                },
                from.coerceAtLeast(0) until end.coerceAtMost(samples.size)
            )
        }
    )
}

/** Mean 0 and variance 1. With 32 bits in each step, as the model release does it. */
private fun normal(samples: ShortArray): FloatArray {
    val wave = FloatArray(samples.size) { samples[it] / 32768f }
    val mean = wave.average().toFloat()
    val variance = wave.map { (it - mean) * (it - mean) }.average().toFloat()
    val spread = sqrt(variance + 1e-7f)
    return FloatArray(wave.size) { (wave[it] - mean) / spread }
}

private fun logSoftmax(row: FloatArray): FloatArray {
    val most = row.max()
    val sum = most + ln(row.sumOf { exp((it - most).toDouble()) })
    return FloatArray(row.size) { (row[it] - sum).toFloat() }
}

private fun mean(rows: Array<FloatArray>, span: IntRange) =
    FloatArray(rows[0].size) { column -> span.map { rows[it][column] }.average().toFloat() }

/** The model marks a word below [flagAt]. The user sees that as [ENOUGH]; 0 and 10 stay. */
private fun stretch(rating: Double, flagAt: Double) = if (rating < flagAt) {
    rating * ENOUGH / flagAt
} else {
    ENOUGH + (rating - flagAt) * (10 - ENOUGH) / (10 - flagAt)
}
