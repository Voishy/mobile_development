package com.capstonebangkit.voishy.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.capstonebangkit.voishy.scoring.Attempt
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.scoring.WordScore
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class LocalReportTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database =
        Room.inMemoryDatabaseBuilder(context, VoishyDatabase::class.java).build()
    private var now = ZonedDateTime.parse("2027-01-06T10:00:00+07:00[Asia/Jakarta]")
    private var file = articles(1, "Fresh bread.", "Good morning.")
    private val themes = """{"version": 1, "themes": [{"id": 107, "title": "Bus", "region": "AUS",
        "sentences": ["Good evening, driver."]}]}"""
    private val content = Content(database) {
        when (it) {
            "articles.json" -> file
            "themes.json" -> themes
            else -> null
        }
    }
    private val articles = LocalArticles(database, content)
    private val source = LocalReport(database, Now { now })

    private fun articles(version: Int, vararg sentences: String) =
        """{"version": $version, "articles": [{"id": 7, "title": "One", "level": "A1",
            "paragraphs": [${sentences.joinToString { "[\"$it\"]" }}],
            "hard": [{"word": "fresh", "meaning": "segar", "note": "Baru."}]}]}"""

    @After
    fun close() = database.close()

    private suspend fun practise(
        number: Int?,
        score: Double,
        vararg words: Pair<String, Double>,
        article: Int = 7
    ) = source.remember(
        number?.let { SentenceRef(article, it) },
        Attempt.Scored(
            score,
            words.map { WordScore(it.first, 0, 1, it.second, false, emptyList()) }
        )
    )

    private suspend fun report() = (source.report() as Loaded.Ready).value

    @Test
    fun `twelve weeks start on Monday, also over New Year`() = runBlocking {
        now = ZonedDateTime.parse("2027-01-03T23:59:00+07:00[Asia/Jakarta]") // a Sunday
        practise(null, 6.0)
        practise(null, 7.0)
        now = now.plusMinutes(2) // Monday here, still Sunday in Greenwich
        practise(null, 9.0)
        val weeks = report().weeks
        assertEquals(
            List(12) { LocalDate.of(2026, 10, 19).plusWeeks(it.toLong()) },
            weeks.map { it.start }
        )
        assertEquals(Week(LocalDate.of(2026, 12, 28), 2, 6.5), weeks[10])
        assertEquals(Week(LocalDate.of(2027, 1, 4), 1, 9.0), weeks[11])
        assertEquals(Week(LocalDate.of(2026, 12, 21), 0, null), weeks[9])
        now = now.plusWeeks(12)
        assertEquals(0, report().weeks.sumOf { it.practices })
        assertEquals(3, report().practices)
    }

    @Test
    fun `a word is listed below six, the lowest first`() = runBlocking {
        content.ready()
        practise(0, 7.0, "Fresh" to 5.8, "bread" to 6.0, "river" to 2.0)
        practise(0, 7.0, "fresh" to 6.0, "bread" to 6.0)
        val words = report().words
        assertEquals(listOf("river", "fresh"), words.map { it.word })
        assertEquals(5.9, words[1].score, 0.001)
        assertEquals(2, words[1].times)
        practise(0, 7.0, *Array(12) { "word$it" to 3.0 })
        assertEquals(10, report().words.size)
    }

    @Test
    fun `a text of the user counts, but its words are not kept`() = runBlocking {
        practise(null, 4.0, "secret" to 1.0)
        assertEquals(1, report().practices)
        assertEquals(emptyList<WeakWord>(), report().words)
    }

    @Test
    fun `an article is finished when each current sentence was scored`() = runBlocking {
        content.ready()
        practise(0, 5.0)
        practise(0, 8.0)
        assertEquals(emptySet<Int>(), report().finished)
        val text = (articles.one(7) as Loaded.Ready).value
        assertEquals(
            listOf(ReadSentence("Fresh bread.", 8.0), ReadSentence("Good morning.", null, 1)),
            text.sentences
        )
        assertEquals(listOf(HardWord(7, "fresh", "segar", "Baru.")), text.hard)
        practise(1, 5.0)
        assertEquals(setOf(7), report().finished)
        file = articles(2, "Good morning.", "Something new.")
        content.refresh()
        assertEquals(emptySet<Int>(), report().finished)
        val changed = (articles.one(7) as Loaded.Ready).value
        assertEquals(listOf(5.0, null), changed.sentences.map { it.score })
    }

    @Test
    fun `erasing keeps the articles`() = runBlocking {
        content.ready()
        practise(0, 5.0, "fresh" to 2.0)
        assertEquals(null, source.erase())
        assertEquals(0, report().practices)
        assertEquals(emptyList<WeakWord>(), report().words)
        assertEquals(1, database.content().articles().size)
    }

    @Test
    fun `broken content is tried again and does not close the app`() = runBlocking {
        val good = file
        file = "{"
        assertEquals(Loaded.Not(Trouble.GENERAL), articles.all())
        assertEquals(Loaded.Not(Trouble.GONE), articles.one(7))
        file = good
        assertEquals("One", (articles.all() as Loaded.Ready).value.single().title)
    }

    @Test
    fun `a theme is practised but is not an article`() = runBlocking {
        assertEquals(listOf(7), (articles.all() as Loaded.Ready).value.map { it.id })
        val theme = (articles.themes(Region.AUS) as Loaded.Ready).value.single()
        assertEquals(107, theme.id)
        assertEquals(Loaded.Not(Trouble.GENERAL), articles.themes(Region.UK))
        practise(0, 5.0, article = 107)
        val text = (articles.one(107) as Loaded.Ready).value
        assertEquals(Kind.THEME, text.kind)
        assertEquals(listOf(ReadSentence("Good evening, driver.", 5.0)), text.sentences)
        assertEquals(1, report().practices)
        assertEquals(emptySet<Int>(), report().finished)
    }

    @Test
    fun `a weak word is practised in a theme of any region first`() = runBlocking {
        val found = articles.sentencesWith(listOf("good", "driver", "bread"))
        assertEquals(
            listOf(
                "good" to SentenceRef(107, 0),
                "driver" to SentenceRef(107, 0),
                "bread" to SentenceRef(7, 0)
            ),
            found.toList()
        )
    }

    @Test
    fun `a weak word without a sentence is left out`() = runBlocking {
        val found = articles.sentencesWith(listOf("morning", "river", "fresh"))
        assertEquals(
            listOf("morning" to SentenceRef(7, 1), "fresh" to SentenceRef(7, 0)),
            found.toList()
        )
    }
}
