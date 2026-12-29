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

    private suspend fun sentences() =
        database.content().articles().flatMap { database.content().sentences(it.id) }

    private suspend fun words() =
        sentences().flatMap { sentence -> findWords(sentence.text).map { it.text } }.toSet()

    @Test
    fun `two articles for each level`() = runBlocking {
        val articles = database.content().articles()
        assertEquals(
            listOf("A1", "A1", "A2", "A2", "B1", "B1", "B2", "B2"),
            articles.map { it.level }
        )
        for (article in articles) {
            assertTrue(article.title, database.content().sentences(article.id).size in 5..10)
        }
    }

    @Test
    fun `each sentence can be read in time`() = runBlocking {
        val bad = sentences().filter { findWords(it.text).size !in 3..16 }
        assertEquals(emptyList<Sentence>(), bad)
    }

    @Test
    fun `the model knows every word`() = runBlocking {
        val known = file("voishy-words.txt").lineSequence().map { it.substringBefore(' ') }.toSet()
        assertEquals(emptySet<String>(), words() - known)
    }

    @Test
    fun `every word has a meaning and no meaning is left over`() = runBlocking {
        val type = object : TypeToken<Map<String, String>>() {}
        val meanings = Gson().fromJson(file("meanings.json"), type)
        assertEquals(words(), meanings.filterValues { it.isNotBlank() }.keys)
    }
}
