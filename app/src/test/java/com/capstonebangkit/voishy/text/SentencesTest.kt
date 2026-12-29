package com.capstonebangkit.voishy.text

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SentencesTest {
    @Test
    fun `finds words and their places`() {
        assertEquals(
            listOf(
                FoundWord("let's", 0, 5),
                FoundWord("re", 6, 8),
                FoundWord("do", 9, 11),
                FoundWord("it", 12, 14)
            ),
            findWords("Let’s re-do it")
        )
        assertEquals(3, findWords("😀 think")[0].start)
        assertTrue(findWords("  … 😀").isEmpty())
    }

    @Test
    fun `cuts a review into sentences`() {
        assertEquals(
            listOf("Good.", "Really good!", "Yes"),
            cutIntoSentences("Good. Really good!\nYes")
        )
        assertEquals(
            listOf("He said \"Go.\"", "Then he left."),
            cutIntoSentences("He said \"Go.\" Then he left.")
        )
        assertEquals(listOf("I give it 7.5 today."), cutIntoSentences("I give it 7.5 today. 😀"))
    }

    @Test
    fun `cuts a long sentence at a comma or after 20 words`() {
        fun words(count: Int) = List(count) { "word" }.joinToString(" ")
        assertEquals(
            listOf(words(12) + ",", words(13)),
            cutIntoSentences(words(12) + ", " + words(13))
        )
        assertEquals(listOf(words(20), words(5)), cutIntoSentences(words(25)))
    }
}
