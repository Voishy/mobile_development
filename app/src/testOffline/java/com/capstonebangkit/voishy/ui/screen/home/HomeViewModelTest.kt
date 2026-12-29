package com.capstonebangkit.voishy.ui.screen.home

import android.content.Context
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.capstonebangkit.voishy.data.Article
import com.capstonebangkit.voishy.data.ArticleSource
import com.capstonebangkit.voishy.data.Content
import com.capstonebangkit.voishy.data.Days
import com.capstonebangkit.voishy.data.Kind
import com.capstonebangkit.voishy.data.Loaded
import com.capstonebangkit.voishy.data.LocalArticles
import com.capstonebangkit.voishy.data.LocalReport
import com.capstonebangkit.voishy.data.Now
import com.capstonebangkit.voishy.data.Region
import com.capstonebangkit.voishy.data.SentenceRef
import com.capstonebangkit.voishy.data.VoishyDatabase
import com.capstonebangkit.voishy.data.ofDay
import com.capstonebangkit.voishy.di.DataModule
import com.capstonebangkit.voishy.scoring.Attempt
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.scoring.WordScore
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.job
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

    private val settings = DataModule.settings(context)
    private val model by lazy {
        val articles = LocalArticles(database, content)
        HomeViewModel(articles, report, content, Days(database, now), settings, now)
    }

    /** What is on the screen after [action]. */
    private suspend fun home(action: HomeViewModel.() -> Unit = HomeViewModel::load): HomeState {
        model.action()
        withTimeout(10_000) {
            model.viewModelScope.coroutineContext.job.children.forEach { it.join() }
        }
        return model.state.value!!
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
    fun `without the list nothing more is asked, and a try can bring it`() = runBlocking {
        val local = LocalArticles(database, content)
        var asked = 0
        var there = false
        val articles = object : ArticleSource by local {
            override suspend fun all() =
                if (there) local.all() else Loaded.Not(Trouble.NO_CONNECTION).also { asked++ }

            override suspend fun themes(region: Region) = local.themes(region).also { asked++ }
        }
        val model = HomeViewModel(articles, report, content, Days(database, now), settings, now)
        suspend fun loaded(): HomeState {
            model.load()
            assertEquals(null, model.state.value?.trouble)
            model.viewModelScope.coroutineContext.job.children.forEach { it.join() }
            return model.state.value!!
        }
        val home = loaded()
        assertEquals(Trouble.NO_CONNECTION, home.trouble)
        assertEquals(1, asked)
        assertEquals(content.films().ofDay(home.today)!!.title, home.film)
        there = true
        assertShown(themes().ofDay(today.toLocalDate())!!, 0, loaded())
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
    fun `a region has its own sentences, which come at once`() = runBlocking {
        assertEquals(Region.US, home().region)
        val british = database.content().themes(Region.UK)
        val first = home { choose(Region.UK) }
        assertEquals(Region.UK, first.region)
        assertEquals(Region.UK, settings.region())
        assertShown(british.first { it.region == Region.UK }, 0, first)
        val seen = mutableSetOf(first.first!!.article)
        repeat(british.size * 8) { seen += home(HomeViewModel::another).first!!.article }
        assertEquals(british.map { it.id }.toSet(), seen)
    }

    private suspend fun score(place: SentenceRef) =
        report.remember(place, Attempt.Scored(3.0, emptyList()))

    @Test
    fun `the chosen sentence stays for the day`() = runBlocking {
        val theme = themes().ofDay(today.toLocalDate())!!
        home()
        home(HomeViewModel::another)
        assertShown(theme, 1, home())
        today = today.plusDays(1)
        assertShown(themes().ofDay(today.toLocalDate())!!, 0, home())
    }

    @Test
    fun `goes on after the last sentence that was read`() = runBlocking {
        val themes = themes()
        val theme = themes.ofDay(today.toLocalDate())!!
        home()
        home(HomeViewModel::another)
        score(SentenceRef(theme.id, 1))
        score(SentenceRef(theme.id, 2))
        assertShown(theme, 3, home())
        assertShown(theme, 3, home())
        score(SentenceRef(theme.id, database.content().sentences(theme.id).lastIndex))
        assertShown(themes[(themes.indexOf(theme) + 1) % themes.size], 0, home())
    }

    @Test
    fun `the chosen region again keeps the sentence`() = runBlocking {
        home()
        val shown = home(HomeViewModel::another)
        assertEquals(shown.first, home { choose(Region.US) }.first)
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
