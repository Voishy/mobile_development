package com.capstonebangkit.voishy.scoring

import androidx.annotation.StringRes
import com.capstonebangkit.voishy.R

data class SoundScore(val sound: String, val score: Double)

/**
 * [start] and [end] count UTF-16 units of the text that was read. [samples] is the place of the
 * word in the recording, null if it is not known.
 */
data class WordScore(
    val text: String,
    val start: Int,
    val end: Int,
    val score: Double,
    val needsPractice: Boolean,
    val sounds: List<SoundScore>,
    val samples: IntRange? = null
)

enum class Trouble(@StringRes val text: Int) {
    NO_SERVER(R.string.trouble_no_server),
    NO_CONNECTION(R.string.trouble_no_connection),
    BUSY(R.string.trouble_busy),
    LIMIT(R.string.trouble_limit),
    BLOCKED(R.string.trouble_blocked),
    GONE(R.string.trouble_gone),
    MICROPHONE(R.string.trouble_microphone),
    MODEL(R.string.trouble_model),
    GENERAL(R.string.trouble_general);

    val canTryAgain get() = this in setOf(NO_CONNECTION, BUSY, LIMIT, GENERAL)
}

/** What came out of one recording. */
sealed interface Attempt {
    data class Scored(val score: Double, val words: List<WordScore>) : Attempt
    data object Unclear : Attempt
    data object TooLong : Attempt
    data class UnknownWords(val words: List<String>) : Attempt
    data class Failed(val why: Trouble) : Attempt
}
