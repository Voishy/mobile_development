package com.capstonebangkit.voishy

import com.capstonebangkit.voishy.scoring.Attempt
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.scoring.WordScore
import com.capstonebangkit.voishy.text.findWords
import com.capstonebangkit.voishy.ui.screen.onboarding.FIRST_SENTENCE

/** Fixed data for screens that have no real source yet. Goes with the last of them. */
object Samples {
    val sentences = listOf(
        FIRST_SENTENCE,
        "I think the weather is nice today",
        "Could you say that again, please?",
        "She sells fresh bread near the river.",
        "I would rather walk than take the bus.",
        "Thank you for listening to my story."
    )
    val loudness = listOf(.15f, .45f, .8f, .4f, .65f, 1f, .4f, .6f, .2f)

    /** Another kind of result for each sentence, to see them all. */
    fun attempt(number: Int): Attempt = when (number) {
        1 -> scored(number, 7.8, "think")
        3 -> scored(number, 5.4, "fresh", "bread", "river")
        4 -> Attempt.Unclear
        5 -> Attempt.Failed(Trouble.NO_SERVER)
        else -> scored(number, 8.6)
    }

    private fun scored(number: Int, score: Double, vararg weak: String) = Attempt.Scored(
        score,
        findWords(sentences[number]).map {
            WordScore(it.text, it.start, it.end, score, it.text in weak, emptyList())
        }
    )
}
