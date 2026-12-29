package com.capstonebangkit.voishy.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ContentTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database =
        Room.inMemoryDatabaseBuilder(context, VoishyDatabase::class.java).build()
    private val files = mutableMapOf<String, String>()
    private val content = Content(database) { files[it] }

    @After
    fun close() = database.close()

    private fun films(version: Int, vararg titles: String) {
        files["films.json"] = titles.joinToString(
            prefix = """{"version": $version, "films": [""",
            postfix = "]}"
        ) {
            """{"slug": "$it", "title": "$it", "year": 2000, "director": "A", "summary": "B"}"""
        }
    }

    private suspend fun titles() = database.content().films().map { it.title }

    @Test
    fun `the app has the twelve films in their order`() = runBlocking {
        Content(database, context).refresh()
        val films = database.content().films()
        assertEquals(
            listOf(
                "My Fair Lady",
                "The King's Speech",
                "Singin' in the Rain",
                "Arrival",
                "Dead Poets Society",
                "12 Angry Men",
                "Before Sunrise",
                "The Social Network",
                "Good Will Hunting",
                "The Shawshank Redemption",
                "The Truman Show",
                "Paddington 2"
            ),
            films.map { it.title }
        )
        assertEquals((0..11).toList(), films.map { it.place })
        for (film in films) {
            assertTrue(film.title, film.year in 1950..2020)
            assertTrue(film.title, film.director.isNotBlank() && film.summary.isNotBlank())
        }
    }

    @Test
    fun `the same version changes nothing`() = runBlocking {
        films(1, "First", "Second")
        content.refresh()
        films(1, "Third")
        content.refresh()
        assertEquals(listOf("First", "Second"), titles())
    }

    @Test
    fun `a new version replaces all films`() = runBlocking {
        films(1, "First", "Second")
        content.refresh()
        films(2, "Third", "First")
        content.refresh()
        assertEquals(listOf("Third", "First"), titles())
    }

    @Test
    fun `a broken new version keeps the old films`() = runBlocking {
        films(1, "First")
        content.refresh()
        films(2, "Same", "Same")
        assertThrows(Exception::class.java) { runBlocking { content.refresh() } }
        assertEquals(listOf("First"), titles())
        films(2, "Second")
        content.refresh()
        assertEquals(listOf("Second"), titles())
    }

    private fun articles(version: Int, vararg articles: Pair<Int, String>) {
        files["articles.json"] = articles.joinToString(
            prefix = """{"version": $version, "articles": [""",
            postfix = "]}"
        ) { (id, sentence) ->
            """{"id": $id, "title": "T$id", "level": "A1", "paragraphs": [["$sentence"]],
                "hard": [{"word": "w$id", "meaning": "m", "note": "n"}]}"""
        }
    }

    private suspend fun assertOnly(id: Int, sentence: String) {
        assertEquals(listOf(Article(id, "T$id", "A1", 0)), database.content().articles())
        val sentences = (1..3).flatMap { database.content().sentences(it) }
        assertEquals(listOf(Sentence(id, 0, sentence)), sentences)
        val hard = (1..3).flatMap { database.content().hard(it) }
        assertEquals(listOf(HardWord(id, "w$id", "m", "n")), hard)
    }

    @Test
    fun `articles are replaced only by a new version that is whole`() = runBlocking {
        articles(1, 1 to "One.")
        content.refresh()
        articles(1, 2 to "Same version.")
        content.refresh()
        assertOnly(1, "One.")
        articles(2, 3 to "Broken.", 3 to "Broken.")
        assertThrows(Exception::class.java) { runBlocking { content.refresh() } }
        assertOnly(1, "One.")
        articles(2, 2 to "Two.")
        content.refresh()
        assertOnly(2, "Two.")
    }

    private fun themes(version: Int, vararg themes: Pair<Int, String>) {
        files["themes.json"] = themes.joinToString(
            prefix = """{"version": $version, "themes": [""",
            postfix = "]}"
        ) { (id, sentence) -> """{"id": $id, "title": "S$id", "sentences": ["$sentence"]}""" }
    }

    private suspend fun assertThemes(id: Int, sentence: String) {
        assertEquals(
            listOf(Article(id, "S$id", "", 0, Kind.THEME)),
            database.content().themes(Region.US)
        )
        val sentences = (4..6).flatMap { database.content().sentences(it) }
        assertEquals(listOf(Sentence(id, 0, sentence)), sentences)
    }

    @Test
    fun `new articles leave the themes alone, and the other way round`() = runBlocking {
        articles(1, 1 to "One.")
        themes(1, 4 to "Four.")
        content.refresh()
        articles(2, 2 to "Two.")
        content.refresh()
        assertOnly(2, "Two.")
        assertThemes(4, "Four.")
        themes(2, 5 to "Five.")
        content.refresh()
        assertOnly(2, "Two.")
        assertThemes(5, "Five.")
    }

    @Test
    fun `a region has its own themes and those of all`() = runBlocking {
        files["themes.json"] = """{"version": 1, "themes": [
            {"id": 4, "title": "All", "sentences": ["A."]},
            {"id": 5, "title": "British", "region": "UK", "sentences": ["B."]},
            {"id": 6, "title": "American", "region": "US", "sentences": ["C."]}]}"""
        content.refresh()
        assertEquals(listOf(4, 5), database.content().themes(Region.UK).map { it.id })
        assertEquals(listOf(4, 6), database.content().themes(Region.US).map { it.id })
        assertEquals(listOf(4), database.content().themes(Region.AUS).map { it.id })
    }

    @Test
    fun `sentences are counted through all paragraphs`() = runBlocking {
        files["articles.json"] = """{"version": 1, "articles": [{"id": 1, "title": "T",
            "level": "", "kind": "MUSEUM", "paragraphs": [["A.", "B."], ["C.", "D."]],
            "hard": []}]}"""
        content.refresh()
        assertEquals(Kind.MUSEUM, database.content().articles().single().kind)
        assertEquals(
            listOf(0 to 0, 1 to 0, 2 to 1, 3 to 1),
            database.content().sentences(1).map { it.number to it.paragraph }
        )
    }
}
