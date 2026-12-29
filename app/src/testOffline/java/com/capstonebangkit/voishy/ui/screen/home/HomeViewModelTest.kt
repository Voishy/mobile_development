package com.capstonebangkit.voishy.ui.screen.home

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.capstonebangkit.voishy.data.Article
import com.capstonebangkit.voishy.data.Content
import com.capstonebangkit.voishy.data.Days
import com.capstonebangkit.voishy.data.Kind
import com.capstonebangkit.voishy.data.LocalArticles
import com.capstonebangkit.voishy.data.LocalReport
import com.capstonebangkit.voishy.data.Now
import com.capstonebangkit.voishy.data.Region
import com.capstonebangkit.voishy.data.SentenceRef
import com.capstonebangkit.voishy.data.VoishyDatabase
import com.capstonebangkit.voishy.data.ofDay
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
import kotlinx.coroutines.withTimeout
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
    private var today = ZonedDateTime.parse("2026-12-29T10:00:00+07:00[Asia/Jakarta]")
    private val now = Now { today }
    private val content = Content(database, context)
    private val report = LocalReport(database, now)

    @Before
    fun before() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun after() {
        Dispatchers.resetMain()
        database.close()
    }

    private val model by lazy {
        val articles = LocalArticles(database, content)
        HomeViewModel(articles, report, content, Days(database, now), now)
    }

    /** What is on the screen after [action]. */
    private suspend fun home(action: HomeViewModel.() -> Unit = HomeViewModel::load): HomeState {
        val before = model.state.value
        model.action()
        return withTimeout(10_000) { model.state.filterNotNull().first { it !== before } }
    }

    private suspend fun themes(): List<Article> {
        content.ready()
        return database.content().themes(Region.US)
    }

    private suspend fun assertShown(theme: Article, number: Int, home: HomeState) {
        val sentences = database.content().sentences(theme.id)
        assertEquals(sentences[number].text, home.sentence)
        assertEquals(theme.title, home.theme)
        assertEquals(SentenceRef(theme.id, number), home.first)
        assertEquals(sentences.size, home.sentences)
    }

    @Test
    fun `starts with the theme of today`() = runBlocking {
        val home = home()
        assertShown(themes().ofDay(today.toLocalDate())!!, 0, home)
        val articles = database.content().articles().filter { it.kind == Kind.ARTICLE }
        assertEquals(articles.ofDay(today.toLocalDate())!!.title, home.article)
        assertEquals(emptyMap<String, SentenceRef>(), home.again)
    }

    @Test
    fun `another sentence goes through this theme and all others`() = runBlocking {
        val themes = themes()
        val start = themes.indexOf(themes.ofDay(today.toLocalDate()))
        var home = home()
        for (theme in themes.drop(start) + themes.take(start)) {
            for (number in database.content().sentences(theme.id).indices) {
                assertShown(theme, number, home)
                home = home(HomeViewModel::another)
            }
        }
        assertShown(themes[start], 0, home)
    }

    @Test
    fun `the chosen sentence stays for the day`() = runBlocking {
        val themes = themes()
        home()
        val chosen = home(HomeViewModel::another)
        report.remember(chosen.first, Attempt.Scored(3.0, emptyList()))
        Days(database, now).count()
        assertShown(themes.ofDay(today.toLocalDate())!!, 1, home())
        today = today.plusDays(1)
        assertShown(themes.ofDay(today.toLocalDate())!!, 0, home())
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
