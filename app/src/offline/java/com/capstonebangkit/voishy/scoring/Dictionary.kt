package com.capstonebangkit.voishy.scoring

/** Each of the [lines] is a word in small letters and its sounds: `weather W EH1 DH ER0`. */
class Dictionary(lines: Sequence<String>) {
    // The sounds are split when they are asked for: most of the 126,052 words never are.
    private val words = lines.associate { it.substringBefore(' ') to it.substringAfter(' ') }

    /** Null for an unknown word. [word] is written as `findWords` gives it. */
    fun sounds(word: String): List<String>? = words[word]?.split(' ')
}
