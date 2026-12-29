package com.capstonebangkit.voishy.ui.screen

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.capstonebangkit.voishy.Show
import com.capstonebangkit.voishy.data.ArticleSource
import com.capstonebangkit.voishy.data.Content
import com.capstonebangkit.voishy.data.Loaded
import com.capstonebangkit.voishy.data.LocalArticles
import com.capstonebangkit.voishy.data.LocalReport
import com.capstonebangkit.voishy.data.Now
import com.capstonebangkit.voishy.data.Region
import com.capstonebangkit.voishy.data.ReportSource
import com.capstonebangkit.voishy.data.SentenceRef
import com.capstonebangkit.voishy.data.VoishyDatabase
import com.capstonebangkit.voishy.di.DataModule
import com.capstonebangkit.voishy.scoring.Attempt
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.ui.screen.articles.ArticleViewModel
import com.capstonebangkit.voishy.ui.screen.articles.ArticlesViewModel
import com.capstonebangkit.voishy.ui.screen.films.Draft
import com.capstonebangkit.voishy.ui.screen.films.EntryViewModel
import com.capstonebangkit.voishy.ui.screen.films.FilmViewModel
import com.capstonebangkit.voishy.ui.screen.films.FilmsViewModel
import com.capstonebangkit.voishy.ui.screen.onboarding.OnboardingViewModel
import com.capstonebangkit.voishy.ui.screen.report.ReportViewModel
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class ViewModelsTest {
    @get:Rule
    val compose = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database =
        Room.inMemoryDatabaseBuilder(context, VoishyDatabase::class.java).build()
    private val content = Content(database, context)
    private val articles = LocalArticles(database, content)
    private val report = LocalReport(database, Now())

    @Before
    fun before() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun after() {
        Dispatchers.resetMain()
        database.close()
    }

    private suspend fun <T : Any> Flow<T?>.value() = withTimeout(10_000) { filterNotNull().first() }

    private suspend fun finishFirstArticle() {
        content.ready()
        repeat(database.content().sentences(11).size) {
            report.remember(SentenceRef(11, it), Attempt.Scored(7.0, emptyList()))
        }
    }

    @Test
    fun `a finished article is marked in the list and named in the report`() = runBlocking {
        finishFirstArticle()
        val list = ArticlesViewModel(articles, report).run {
            load()
            state.value()
        }
        assertEquals(listOf(11), list.articles.filter { it.finished }.map { it.id })
        val state = ReportViewModel(articles, report).run {
            load()
            state.value()
        }
        assertEquals(listOf("Lost in a new city"), state.finished)
    }

    /** A server whose answers come when the test says so. */
    private class Slow :
        ArticleSource,
        ReportSource {
        val answers = Channel<Trouble>()
        var asked = 0
        private suspend fun wait(): Loaded.Not {
            asked++
            return Loaded.Not(answers.receive())
        }

        override suspend fun all() = wait()
        override suspend fun themes(region: Region) = wait()
        override suspend fun one(id: Int) = wait()
        override suspend fun report() = wait()
        override suspend fun remember(from: SentenceRef?, scored: Attempt.Scored) = Unit
        override suspend fun erase() = answers.receive()
    }

    /** Loads twice before the first answer, then tries again after a failure. */
    private suspend fun <T : Any> loads(
        slow: Slow,
        load: () -> Unit,
        state: Flow<T?>,
        why: (T) -> Trouble?
    ) {
        repeat(2) { load() }
        assertEquals(2, slow.asked)
        slow.answers.send(Trouble.BUSY)
        // The first one is cancelled, so nobody takes a second answer.
        assertEquals(false, slow.answers.trySend(Trouble.GENERAL).isSuccess)
        assertEquals(Trouble.BUSY, why(state.value()))
        load()
        assertEquals(null, state.first()?.let(why))
        slow.answers.send(Trouble.LIMIT)
        assertEquals(Trouble.LIMIT, why(state.value()))
    }

    @Test
    fun `a new load ends the one before, and a try after a failure shows that it loads`() =
        runBlocking {
            val slow = Slow()
            ArticlesViewModel(slow, slow).run { loads(slow, ::load, state) { it.trouble } }
            slow.asked = 0
            ReportViewModel(slow, slow).run { loads(slow, ::load, state) { it.trouble } }
            slow.asked = 0
            ArticleViewModel(slow, SavedStateHandle(mapOf("id" to 1)))
                .run { loads(slow, ::load, article) { (it as Loaded.Not).why } }
        }

    @Test
    fun `the user hears why nothing was erased`() = runBlocking {
        val slow = Slow()
        val model = ReportViewModel(slow, slow)
        model.erase { error("not erased") }
        assertEquals(true, model.erasing.value)
        slow.answers.send(Trouble.NO_CONNECTION)
        assertEquals(Trouble.NO_CONNECTION, model.notErased.value())
        assertEquals(false, model.erasing.value)
    }

    @Test
    fun `erasing goes on when the user leaves at once`() = runBlocking {
        finishFirstArticle()
        val model = ReportViewModel(articles, report)
        model.erase {}
        model.viewModelScope.cancel()
        withTimeout(10_000) {
            while (database.practice().practices() > 0) delay(10)
        }
    }

    @Test
    fun `leaving the onboarding is remembered`() = runBlocking {
        val settings = DataModule.settings(context)
        val model = OnboardingViewModel(settings)
        assertEquals(false, model.done.value())
        model.leave()
        withTimeout(10_000) { while (!settings.onboarded()) delay(10) }
        assertEquals(true, OnboardingViewModel(settings).done.value())
    }

    private fun entry(film: String, id: Long) = EntryViewModel(
        content,
        database.journal(),
        Now { ZonedDateTime.parse("2027-01-01T00:10:00+07:00[Asia/Jakarta]") },
        SavedStateHandle(mapOf("slug" to film, "id" to id))
    ).apply { load() }

    @Test
    fun `a new entry starts today and is kept when the user leaves at once`() = runBlocking {
        val model = entry("arrival", 0)
        val state = (model.state.value() as Loaded.Ready).value
        assertEquals(Draft(LocalDate.of(2027, 1, 1), null, ""), state.entry)
        assertEquals(false, state.saved)
        model.save(state.entry.copy(stars = 7, review = "Good.")) {}
        model.viewModelScope.cancel()
        withTimeout(10_000) { while (database.journal().of("arrival").isEmpty()) delay(10) }
        val kept = database.journal().of("arrival").single()
        val again = (entry("arrival", kept.id).state.value() as Loaded.Ready).value
        assertEquals(Draft(LocalDate.of(2027, 1, 1), 7, "Good."), again.entry)
        assertEquals(true, again.saved)
    }

    @Test
    fun `a film or entry that is not there is gone`() = runBlocking {
        assertEquals(Loaded.Not(Trouble.GONE), entry("arrival", 99).state.value())
        assertEquals(Loaded.Not(Trouble.GONE), entry("nothing", 0).state.value())
        val film = FilmViewModel(
            content,
            database.journal(),
            SavedStateHandle(mapOf("slug" to "nothing"))
        )
        film.load()
        assertEquals(Loaded.Not(Trouble.GONE), film.state.value())
    }

    @Test
    fun `films are tried again`() = runBlocking {
        var file = "{"
        val model = FilmsViewModel(Content(database) { if (it == "films.json") file else null })
        model.load()
        assertEquals(Loaded.Not(Trouble.GENERAL), model.films.value())
        file = """{"version": 1, "films": [{"slug": "a", "title": "A", "year": 2000,
            "director": "B", "summary": "C"}]}"""
        model.load()
        val films = withTimeout(10_000) { model.films.first { it is Loaded.Ready } }
        assertEquals("A", (films as Loaded.Ready).value.single().title)
    }

    @Test
    fun `without a value the screen says why`() {
        compose.setContent { Show(MutableStateFlow(Loaded.Not(Trouble.GONE))) { _: String -> } }
        compose.onNodeWithText("Ini sudah tidak tersedia.").assertIsDisplayed()
    }
}
