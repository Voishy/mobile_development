package com.capstonebangkit.voishy.server

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.capstonebangkit.voishy.data.Loaded
import com.capstonebangkit.voishy.data.Now
import com.capstonebangkit.voishy.data.ReadSentence
import com.capstonebangkit.voishy.data.Region
import com.capstonebangkit.voishy.data.SentenceRef
import com.capstonebangkit.voishy.data.VoishyDatabase
import com.capstonebangkit.voishy.data.WeakWord
import com.capstonebangkit.voishy.data.Week
import com.capstonebangkit.voishy.data.sentencesWith
import com.capstonebangkit.voishy.scoring.Attempt
import com.capstonebangkit.voishy.scoring.Trouble
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val LIST = """[{"id": 7, "title": "A walk", "level": "A1", "author": ""},
    {"id": 9, "title": "Tea", "level": "B1", "author": ""}]"""
private const val WALK = """{"id": 7, "title": "A walk", "level": "A1", "author": "", "source": "",
    "sentences": [{"number": 1, "text": "I walk."}, {"number": 2, "text": "Birds sing."}]}"""
private const val TEA = """{"id": 9, "title": "Tea", "level": "B1", "author": "", "source": "",
    "sentences": [{"number": 1, "text": "Tea is hot."}]}"""
private const val REPORT = """{"beta": true, "practices": 3, "finished_articles": [7],
    "weeks": [{"start": "2026-12-14", "practices": 0, "score": null},
    {"start": "2026-12-21", "practices": 3, "score": 6.5}],
    "words": [{"word": "birds", "score": 4.5, "times": 2}]}"""

@RunWith(RobolectricTestRunner::class)
class ServerSourcesTest {
    @get:Rule
    val fake = FakeServer()

    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Context>(),
        VoishyDatabase::class.java
    ).build()
    private var time = ZonedDateTime.parse("2026-12-29T10:00:00+07:00")
    private val now = Now { time }
    private val server by lazy { fake.server() }
    private val articles by lazy { ServerArticles(server, database, now) }
    private val report by lazy { ServerReport(server, articles, database, now) }

    init {
        fake.answer = {
            when (it) {
                "/v1/articles" -> json(200, LIST)
                "/v1/articles/7" -> json(200, WALK)
                "/v1/articles/9" -> json(200, TEA)
                "/v1/report" -> json(200, REPORT)
                "/v1/device" -> json(204, "")
                else -> problem(404, "not_found")
            }
        }
    }

    @After
    fun after() = database.close()

    private suspend fun walk() = (articles.one(7) as Loaded.Ready).value

    @Test
    fun `reads the articles`() = runBlocking {
        val all = (articles.all() as Loaded.Ready).value
        assertEquals(listOf("A walk", "Tea"), all.map { it.title })
        assertEquals(all, (articles.themes(Region.UK) as Loaded.Ready).value)
        val walk = walk()
        assertEquals("A1", walk.level)
        assertEquals(
            listOf(ReadSentence("I walk.", null), ReadSentence("Birds sing.", null)),
            walk.sentences
        )
        assertEquals(all.first().place, walk.place)
    }

    @Test
    fun `weak words cost one request for each article`() = runBlocking {
        val found = mapOf("tea" to SentenceRef(9, 0), "birds" to SentenceRef(7, 1))
        repeat(2) { assertEquals(found, articles.sentencesWith(listOf("tea", "birds"))) }
        assertEquals(
            listOf("GET /v1/articles", "GET /v1/articles/7", "GET /v1/articles/9"),
            fake.paths.drop(1)
        )
    }

    @Test
    fun `the list is asked again after a minute, and after an article is gone`() = runBlocking {
        fun lists() = fake.paths.count { it == "GET /v1/articles" }
        repeat(2) { articles.all() }
        assertEquals(1, lists())
        time = time.plusMinutes(1)
        articles.all()
        assertEquals(2, lists())
        assertEquals(Loaded.Not(Trouble.GONE), articles.one(8))
        articles.all()
        assertEquals(3, lists())
    }

    @Test
    fun `a server without articles is not an empty screen`() = runBlocking {
        fake.answer = { json(200, "[]") }
        assertEquals(Loaded.Not(Trouble.GENERAL), articles.all())
    }

    @Test
    fun `an error is not kept`() = runBlocking {
        val good = fake.answer
        fake.answer = { problem(503, "server_busy") }
        assertEquals(Loaded.Not(Trouble.BUSY), articles.all())
        assertEquals(Loaded.Not(Trouble.BUSY), articles.one(7))
        assertEquals(Loaded.Not(Trouble.BUSY), report.report())
        fake.answer = good
        assertEquals(2, (articles.all() as Loaded.Ready).value.size)
        assertEquals("A walk", walk().title)
    }

    @Test
    fun `the phone keeps the last score of a sentence`() = runBlocking {
        for (score in listOf(4.0, 8.0)) {
            report.remember(SentenceRef(7, 1), Attempt.Scored(score, emptyList()))
        }
        report.remember(null, Attempt.Scored(1.0, emptyList()))
        assertEquals(listOf(null, 8.0), walk().sentences.map { it.score })
        assertEquals(2, database.practice().practices())
    }

    @Test
    fun `reads the report`() = runBlocking {
        val report = (report.report() as Loaded.Ready).value
        assertEquals(3, report.practices)
        assertEquals(setOf(7), report.finished)
        assertEquals(
            listOf(
                Week(LocalDate.of(2026, 12, 14), 0, null),
                Week(LocalDate.of(2026, 12, 21), 3, 6.5)
            ),
            report.weeks
        )
        assertEquals(listOf(WeakWord("birds", 4.5, 2)), report.words)
    }

    @Test
    fun `erases the server first, then the phone`() = runBlocking {
        report.remember(SentenceRef(7, 1), Attempt.Scored(4.0, emptyList()))
        val good = fake.answer
        fake.answer = { problem(503, "server_busy") }
        assertEquals(Trouble.BUSY, report.erase())
        assertEquals(1, database.practice().practices())
        fake.answer = good
        assertNull(report.erase())
        assertEquals(0, database.practice().practices())
    }

    @Test
    fun `the search for a word ends when the server does not answer`() = runBlocking {
        val good = fake.answer
        suspend fun asked(answer: (String) -> MockResponse): List<String> {
            fake.answer = answer
            articles.all()
            fake.requests.clear()
            assertEquals(emptyMap<String, SentenceRef>(), articles.sentencesWith(listOf("absent")))
            return fake.paths
        }
        assertEquals(listOf("GET /v1/articles"), asked { problem(503, "server_busy") })
        val one = asked { if (it == "/v1/articles") good(it) else problem(503, "server_busy") }
        assertEquals(1, one.size)
        val gone = asked { if (it == "/v1/articles") good(it) else problem(404, "not_found") }
        assertEquals(2, gone.size)
    }
}
