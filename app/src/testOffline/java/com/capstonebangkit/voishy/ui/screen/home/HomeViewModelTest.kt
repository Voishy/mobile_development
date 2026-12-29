package com.capstonebangkit.voishy.ui.screen.home

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.capstonebangkit.voishy.data.Content
import com.capstonebangkit.voishy.data.Days
import com.capstonebangkit.voishy.data.LocalArticles
import com.capstonebangkit.voishy.data.LocalReport
import com.capstonebangkit.voishy.data.Now
import com.capstonebangkit.voishy.data.SentenceRef
import com.capstonebangkit.voishy.data.VoishyDatabase
import com.capstonebangkit.voishy.scoring.Attempt
import com.capstonebangkit.voishy.scoring.WordScore
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class HomeViewModelTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database =
        Room.inMemoryDatabaseBuilder(context, VoishyDatabase::class.java).build()
    private val now = Now { ZonedDateTime.parse("2026-12-29T10:00:00+07:00[Asia/Jakarta]") }
    private val content = Content(database, context)
    private val report = LocalReport(database, now)

    @Before
    fun before() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun after() {
        Dispatchers.resetMain()
        database.close()
    }

    private suspend fun home() = HomeViewModel(
        LocalArticles(database, content),
        report,
        content,
        Days(database, now),
        now
    ).run {
        load()
        state.filterNotNull().first()
    }

    @Test
    fun `a session has the first five sentences of today's article`() = runBlocking {
        content.ready()
        val day = now().toLocalDate().toEpochDay()
        val article = database.content().articles()[(day % 8).toInt()]
        val sentences = database.content().sentences(article.id)
        val home = home()
        assertEquals(sentences[0].text, home.sentence)
        assertEquals(article.title, home.article)
        assertEquals(SentenceRef(article.id, 0), home.first)
        assertEquals(5, home.sentences)
        assertEquals(emptyMap<String, SentenceRef>(), home.again)
    }

    @Test
    fun `at most three weak words with a sentence are shown`() = runBlocking {
        content.ready()
        val words = listOf("zebra", "coffee", "dentist", "manager", "elevator")
        report.remember(
            SentenceRef(11, 0),
            Attempt.Scored(
                3.0,
                words.mapIndexed { at, it -> WordScore(it, 0, 1, 1.0 + at, true, emptyList()) }
            )
        )
        val again = home().again
        assertEquals(listOf("coffee", "dentist", "manager"), again.keys.toList())
        for ((word, place) in again) {
            val text = database.content().sentences(place.article)[place.number].text
            assertEquals(text, true, word in text.lowercase())
        }
    }
}
