package com.capstonebangkit.voishy.scoring

private const val BLANK = 0
private const val SECONDS_PER_ROW = 0.02f

/**
 * [spans] are the rows of each sound. [doubt] has three numbers for each: the mean
 * log-probability, the mean gap to the likeliest sound, and seconds.
 */
class Aligned(val spans: List<IntRange>, val doubt: List<FloatArray>)

/**
 * Finds the likeliest place of each of the [targets] in [logProbs], a row for every 20 ms and a
 * column for every sound. Null if there are too few rows for the text.
 *
 * It gives the same places as `torchaudio.functional.forced_align`, with which the model learned.
 */
fun align(logProbs: Array<FloatArray>, targets: IntArray): Aligned? {
    // The same sound twice in a row needs a blank row between the two.
    val needed = targets.size + (1 until targets.size).count { targets[it] == targets[it - 1] }
    if (targets.isEmpty() || logProbs.size < needed) return null

    val states = path(logProbs, targets)
    val spans = targets.indices.map { states.indexOf(2 * it + 1)..states.lastIndexOf(2 * it + 1) }
    val doubt = spans.mapIndexed { sound, rows ->
        val expected = rows.map { logProbs[it][targets[sound]] }
        val likeliest = rows.map { row ->
            logProbs[row].filterIndexed { column, _ -> column != BLANK }.max()
        }
        val mean = expected.average().toFloat()
        floatArrayOf(mean, mean - likeliest.average().toFloat(), rows.count() * SECONDS_PER_ROW)
    }
    return Aligned(spans, doubt)
}

/** The state of each row. State 0 is a blank, 1 the first target, 2 a blank, 3 the second. */
private fun path(logProbs: Array<FloatArray>, targets: IntArray): IntArray {
    val states = 2 * targets.size + 1
    fun column(state: Int) = if (state % 2 == 0) BLANK else targets[state / 2]

    /** From one sound straight to the next, if they differ. */
    fun canSkip(state: Int) =
        state % 2 == 1 && state > 1 && targets[state / 2] != targets[state / 2 - 1]

    var best = FloatArray(states) {
        if (it < 2) logProbs[0][column(it)] else Float.NEGATIVE_INFINITY
    }
    // How many states back the best way came from.
    val steps = Array(logProbs.size) { ByteArray(states) }
    for (row in 1 until logProbs.size) {
        best = FloatArray(states) { state ->
            val stay = best[state]
            val next = if (state > 0) best[state - 1] else Float.NEGATIVE_INFINITY
            val skip = if (canSkip(state)) best[state - 2] else Float.NEGATIVE_INFINITY
            val step = when {
                skip > next && skip > stay -> 2
                next > stay && next > skip -> 1
                else -> 0
            }
            steps[row][state] = step.toByte()
            logProbs[row][column(state)] + when (step) {
                2 -> skip
                1 -> next
                else -> stay
            }
        }
    }

    var state = if (best[states - 1] > best[states - 2]) states - 1 else states - 2
    val path = IntArray(logProbs.size)
    for (row in logProbs.indices.reversed()) {
        path[row] = state
        state -= steps[row][state]
    }
    return path
}
