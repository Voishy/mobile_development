package com.capstonebangkit.voishy

import com.capstonebangkit.voishy.scoring.Attempt
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.scoring.WordScore
import com.capstonebangkit.voishy.text.findWords

/** Results that nobody measured, until the app can score. They are not kept. */
object Samples {
    val loudness = listOf(.15f, .45f, .8f, .4f, .65f, 1f, .4f, .6f, .2f)

    /** Another kind of result for each sentence, to see them all. */
    fun attempt(number: Int, sentence: String): Attempt = when (number % 5) {
        0 -> scored(sentence, 7.8, weak = 1)
        1 -> scored(sentence, 5.4, weak = 3)
        2 -> scored(sentence, 8.6, weak = 0)
        3 -> Attempt.Unclear
        else -> Attempt.Failed(Trouble.GENERAL)
    }

    /** The longest words are the [weak] ones. */
    private fun scored(sentence: String, score: Double, weak: Int): Attempt.Scored {
        val words = findWords(sentence)
        val marked = words.sortedByDescending { it.text.length }.take(weak)
        return Attempt.Scored(
            score,
            words.mapIndexed { at, word ->
                WordScore(
                    word.text,
                    word.start,
                    word.end,
                    if (word in marked) 5.1 else (score + at * 7 % 5 * 0.3).coerceIn(6.0, 10.0),
                    word in marked,
                    sounds = emptyList()
                )
            }
        )
    }
}
