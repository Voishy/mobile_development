package com.capstonebangkit.voishy.text

/** [start] and [end] count UTF-16 units, as `substring` does. [text] is in lower case. */
data class FoundWord(val text: String, val start: Int, val end: Int)

// The same rule as in the model and the server.
private val WORD = Regex("""[\p{L}\p{N}]+(?:['’][\p{L}\p{N}]+)*""")
private val END = Regex("""(?<=[.!?]|[.!?]["”’)])\s+|\n+""")
private const val MOST_WORDS = 20

fun findWords(text: String): List<FoundWord> = WORD.findAll(text).map {
    FoundWord(it.value.replace('’', '\'').lowercase(), it.range.first, it.range.last + 1)
}.toList()

/** Sentences of at most 20 words, so that each can be read in 14 seconds. */
fun cutIntoSentences(review: String): List<String> =
    review.split(END).flatMap(::cutLong).filter { findWords(it).isNotEmpty() }

private fun cutLong(sentence: String): List<String> {
    val next = findWords(sentence).getOrNull(MOST_WORDS) ?: return listOf(sentence.trim())
    val comma = sentence.lastIndexOf(", ", next.start - 1)
    val at = if (comma > 0) comma + 1 else next.start
    return listOf(sentence.take(at).trim()) + cutLong(sentence.drop(at))
}
