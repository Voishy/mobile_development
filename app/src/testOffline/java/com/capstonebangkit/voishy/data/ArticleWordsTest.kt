package com.capstonebangkit.voishy.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.capstonebangkit.voishy.text.findWords
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Checks the articles that are in the APK. */
@RunWith(RobolectricTestRunner::class)
class ArticleWordsTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database =
        Room.inMemoryDatabaseBuilder(context, VoishyDatabase::class.java).build()

    @Before
    fun fill() = runBlocking { Content(database, context).refresh() }

    @After
    fun close() = database.close()

    private fun file(name: String) = context.assets.open(name).bufferedReader().use {
        it.readText()
    }

    private suspend fun themes() =
        Region.entries.flatMap { database.content().themes(it) }.distinct()

    private fun words(texts: List<String>) =
        texts.flatMap { text -> findWords(text).map { it.text } }

    private suspend fun texts(article: Article) =
        database.content().sentences(article.id).map { it.text }

    private suspend fun allTexts() = database.content().articles().flatMap { texts(it) } +
        themes().flatMap { texts(it) }

    @Test
    fun `two articles for each level, and the museum`() = runBlocking {
        val lengths = mapOf("A1" to 70..100, "A2" to 100..140, "B1" to 140..200, "B2" to 200..260)
        val all = database.content().articles()
        val articles = all.filter { it.kind == Kind.ARTICLE }
        assertEquals(
            listOf("A1", "A1", "A2", "A2", "B1", "B1", "B2", "B2"),
            articles.map { it.level }
        )
        for (article in articles) {
            val length = words(texts(article)).size
            assertTrue("${article.title}: $length", length in lengths.getValue(article.level))
        }
        for (article in all) {
            val paragraphs = database.content().sentences(article.id).map { it.paragraph }
            assertTrue(article.title, paragraphs.toSet().size >= 2)
        }
        val museum = all.single { it.kind == Kind.MUSEUM }
        assertEquals(SPEECH, texts(museum).joinToString(" "))
    }

    @Test
    fun `each region has five sentences on the same two situations`() = runBlocking {
        val own = themes().filter { it.region != null }.groupBy { it.region }
        assertEquals(Region.entries.toSet(), own.keys)
        // The regions say these in another way, or write them in another way.
        val regional = setOf("elevator", "neighbor", "practiced", "schedule", "tomato", "bath")
        val shared = themes().filter { it.region == null }.flatMap { words(texts(it)) }
        assertEquals(emptySet<String>(), shared.toSet() intersect regional)
        for ((region, themes) in own) {
            assertEquals(listOf("Finding your way", "Ordering food"), themes.map { it.title })
            for (theme in themes) assertEquals("$region", 5, texts(theme).size)
        }
    }

    @Test
    fun `hard words are in their article and are explained`() = runBlocking {
        for (article in database.content().articles()) {
            val hard = database.content().hard(article.id)
            assertTrue(article.title, hard.size in 5..10)
            val missing = hard.map { it.word } - words(texts(article)).toSet()
            assertEquals(article.title, emptyList<String>(), missing)
            assertTrue(article.title, hard.none { it.meaning.isBlank() || it.note.isBlank() })
        }
    }

    @Test
    fun `each sentence can be read in time`() = runBlocking {
        val bad = allTexts().filter { findWords(it).size !in 3..20 }
        assertEquals(emptyList<String>(), bad)
    }

    @Test
    fun `the model knows every word`() = runBlocking {
        val known = file("voishy-words.txt").lineSequence().map { it.substringBefore(' ') }.toSet()
        assertEquals(emptySet<String>(), words(allTexts()).toSet() - known)
    }

    @Test
    fun `every word of the themes has a meaning and no meaning is left over`() = runBlocking {
        val type = object : TypeToken<Map<String, String>>() {}
        val meanings = Gson().fromJson(file("meanings.json"), type)
        val words = words(themes().flatMap { texts(it) })
        assertEquals(words.toSet(), meanings.filterValues { it.isNotBlank() }.keys)
    }
}

/** The text that every user of the app of 2023 read. */
private const val SPEECH =
    "Ladies and gentlemen, welcome. Today, we embark on a journey unlike any other, " +
        "exploring innovations, fostering creativity, and celebrating diversity. " +
        "Together, our collaboration shapes futures, inspires dreams, and achieves the " +
        "extraordinary. Thank you for uniting in this momentous occasion, where " +
        "possibilities become realities and visions transform into achievements. Let's " +
        "forge ahead with optimism, determination, and unparalleled zeal. Embrace this " +
        "adventure wholeheartedly. Onward to success!"
