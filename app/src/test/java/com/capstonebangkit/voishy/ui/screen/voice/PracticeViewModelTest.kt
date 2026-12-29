package com.capstonebangkit.voishy.ui.screen.voice

import android.content.Context
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.capstonebangkit.voishy.data.Article
import com.capstonebangkit.voishy.data.ArticleSource
import com.capstonebangkit.voishy.data.ArticleText
import com.capstonebangkit.voishy.data.Days
import com.capstonebangkit.voishy.data.Entry
import com.capstonebangkit.voishy.data.HardWord
import com.capstonebangkit.voishy.data.Kind
import com.capstonebangkit.voishy.data.Loaded
import com.capstonebangkit.voishy.data.Meanings
import com.capstonebangkit.voishy.data.Now
import com.capstonebangkit.voishy.data.ReadSentence
import com.capstonebangkit.voishy.data.Region
import com.capstonebangkit.voishy.data.Report
import com.capstonebangkit.voishy.data.ReportSource
import com.capstonebangkit.voishy.data.SentenceRef
import com.capstonebangkit.voishy.data.VoishyDatabase
import com.capstonebangkit.voishy.di.DataModule
import com.capstonebangkit.voishy.recording.MicrophoneBusy
import com.capstonebangkit.voishy.recording.Piece
import com.capstonebangkit.voishy.recording.Player
import com.capstonebangkit.voishy.recording.RATE
import com.capstonebangkit.voishy.recording.Recorder
import com.capstonebangkit.voishy.scoring.Attempt
import com.capstonebangkit.voishy.scoring.Scorer
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.scoring.WordScore
import java.util.concurrent.Executors
import kotlin.coroutines.CoroutineContext
import kotlin.math.roundToInt
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class PracticeViewModelTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database =
        Room.inMemoryDatabaseBuilder(context, VoishyDatabase::class.java).build()
    private val journal = database.journal()
    private val days = Days(database, Now())

    private val settings = DataModule.settings(context)
    private var kind = Kind.ARTICLE
    private var trouble: Trouble? = null
    private val articles = object : ArticleSource {
        override suspend fun all() = Loaded.Ready(emptyList<Article>())
        override suspend fun themes(region: Region) = all()
        override suspend fun one(id: Int): Loaded<ArticleText> =
            trouble?.let { Loaded.Not(it) } ?: if (id == 7) {
                val texts = listOf("One.", "Two.", "Three.").map { ReadSentence(it, null) }
                val hard = listOf(HardWord(7, "answer", "menjawab", "Di sini kata kerja."))
                Loaded.Ready(ArticleText("A", "A1", texts, 0, kind, hard))
            } else {
                Loaded.Not(Trouble.GONE)
            }
    }

    private val remembered = mutableListOf<SentenceRef?>()
    private val report = object : ReportSource {
        override suspend fun remember(from: SentenceRef?, scored: Attempt.Scored) {
            remembered += from
        }

        override suspend fun report(): Loaded<Report> = Loaded.Not(Trouble.GENERAL)
        override suspend fun erase(): Trouble? = null
    }

    /** What the microphone hears. Opened and closed as often as [opened] and [closed] say. */
    private var voice = Channel<Piece>(Channel.UNLIMITED)
    private var opened = 0

    @Volatile
    private var heard = 0
    private var said = 0
    private var closed = 0
    private var busy = false
    private val recorder = object : Recorder {
        override fun record() = flow {
            if (busy) throw MicrophoneBusy()
            opened++
            try {
                for (piece in voice) {
                    emit(piece)
                    heard++
                }
            } finally {
                closed++
            }
        }
    }

    private val played = mutableListOf<List<Short>>()
    private var stops = 0
    private val player = object : Player {
        override fun play(samples: ShortArray) {
            played += samples.toList()
        }

        override fun stop() {
            stops++
        }
    }

    /** The answer to each text. A slow scorer waits for [slow] and does not notice a cancel. */
    private val answers = mutableMapOf<String, Attempt>()
    private val unknown = mutableSetOf<String>()
    private val scored = mutableListOf<Pair<String, Int>>()
    private var slow: CompletableDeferred<Unit>? = null
    private val scorer = object : Scorer {
        override suspend fun check(text: String) =
            if (text in unknown) Attempt.UnknownWords(listOf(text)) else null

        override suspend fun score(samples: ShortArray, text: String, from: SentenceRef?): Attempt {
            scored += text to samples.size
            withContext(NonCancellable) { slow?.await() }
            return answers[text] ?: score(7.0)
        }
    }

    private fun score(value: Double) = Attempt.Scored(value, emptyList())

    /**
     * One thread, as on the phone: the tests and the model run on it, and what returns from
     * another thread waits for its turn. With an unconfined one the two run next to each other.
     */
    private val thread = Executors.newSingleThreadExecutor()
    private val main = object : CoroutineDispatcher() {
        private lateinit var it: Thread

        init {
            thread.submit { it = Thread.currentThread() }.get()
        }

        override fun isDispatchNeeded(context: CoroutineContext) = Thread.currentThread() != it
        override fun dispatch(context: CoroutineContext, block: Runnable) = thread.execute(block)
    }

    @Before
    fun before() = Dispatchers.setMain(main)

    /** Each step of a test waits for its turn, as a tap does. */
    private fun onMain(test: suspend CoroutineScope.() -> Unit): Unit =
        runBlocking(thread.asCoroutineDispatcher(), test)

    @After
    fun after() {
        // What a model still writes must not meet a closed database.
        runBlocking { models.forEach { it.viewModelScope.coroutineContext.job.cancelAndJoin() } }
        Dispatchers.resetMain()
        thread.shutdown()
        database.close()
    }

    private val models = mutableListOf<PracticeViewModel>()

    private suspend fun model(vararg place: Pair<String, Any>) = PracticeViewModel(
        articles,
        journal,
        report,
        days,
        Meanings(context),
        scorer,
        recorder,
        player,
        settings,
        SavedStateHandle(mapOf(*place))
    ).also {
        models += it
        // Loaded, as when the screen comes into view.
        it.viewModelScope.coroutineContext.job.children.forEach { job -> job.join() }
    }

    @Test
    fun `a sentence that did not load is tried again and then recorded`() = onMain {
        trouble = Trouble.NO_CONNECTION
        val model = article(1)
        model.start()
        withTimeout(10_000) { model.state.first { it == Loaded.Not(Trouble.NO_CONNECTION) } }
        assertEquals(0, opened)
        trouble = null
        repeat(2) { model.load() }
        model.recording()
        assertEquals("Two.", model.now.sentence)
        // The first retry may have recorded already, if its load ended at once.
        assertEquals(1, opened - closed)
    }

    private suspend fun article(number: Int = 0, of: Int = 3) =
        model("article" to 7, "number" to number, "of" to of)

    private val PracticeViewModel.now get() = (state.value as Loaded.Ready).value

    private suspend fun PracticeViewModel.await(step: (Step) -> Boolean) = withTimeout(10_000) {
        state.first { it is Loaded.Ready && step(it.value.step) }
    }

    private suspend fun PracticeViewModel.recording() = await { it == Step.Recording }
    private suspend fun PracticeViewModel.done(): Attempt {
        await { it is Step.Done }
        return (now.step as Step.Done).attempt
    }

    private fun say(pieces: Int) = repeat(pieces) {
        voice.trySend(Piece(ShortArray(RATE / 20) { at -> at.toShort() }, .5f))
        said++
    }

    private suspend fun speak(seconds: Double) {
        say((seconds * 20).roundToInt())
        until { heard == said }
    }

    private suspend fun PracticeViewModel.read(seconds: Double = 1.0): Attempt {
        recording()
        speak(seconds)
        stop()
        return done()
    }

    private suspend fun until(what: suspend () -> Boolean) =
        withTimeout(10_000) { while (!what()) delay(10) }

    @Test
    fun `reads, scores and remembers a sentence, then goes on`() = onMain {
        val model = article()
        model.start()
        assertEquals(score(7.0), model.read(1.5))
        assertEquals(listOf("One." to 24_000), scored)
        assertEquals(1 to 1, opened to closed)
        until { days.week().last() == 1 }
        assertEquals(listOf(SentenceRef(7, 0)), remembered.toList())
        assertTrue(model.next())
        model.recording()
        assertEquals("Two." to 1, model.now.sentence to model.now.number)
        // The other file says "jawaban".
        assertEquals("menjawab", model.now.meanings["answer"])
        assertEquals(listOf("One.", "Two.", "Three."), model.now.passage.map { it.text })
        assertEquals(emptyList<Float>(), model.loudness.value)
    }

    @Test
    fun `ends after the last sentence of the session`() = onMain {
        val model = article(number = 1, of = 2)
        model.start()
        model.read()
        assertFalse(model.next())
        // The article has become shorter since it was opened.
        val shorter = article(number = 2, of = 9)
        shorter.start()
        shorter.read()
        assertFalse(shorter.next())
        val word = article(number = 2, of = 1)
        word.start()
        word.read()
        assertFalse(word.next())
    }

    @Test
    fun `stops by itself after 14 seconds, without a score`() = onMain {
        val model = article()
        model.start()
        model.recording()
        speak(13.95)
        assertEquals(Step.Recording, model.now.step)
        say(1)
        assertEquals(Attempt.TooLong, model.done())
        assertEquals(1, closed)
        assertEquals(emptyList<Any>(), scored)
        assertEquals(emptyList<Any>(), remembered)
    }

    @Test
    fun `less than half a second is unclear, without a score`() = onMain {
        val model = article()
        model.start()
        assertEquals(Attempt.Unclear, model.read(0.45))
        assertEquals(emptyList<Any>(), scored)
    }

    @Test
    fun `only a score is remembered`() = onMain {
        for (attempt in listOf(Attempt.Unclear, Attempt.Failed(Trouble.MODEL))) {
            answers["One."] = attempt
            val model = article()
            model.start()
            assertEquals(attempt, model.read())
        }
        assertEquals(emptyList<Any>(), remembered)
        assertEquals(0, days.week().last())
    }

    @Test
    fun `leaving ends the recording and gives the score up`() = onMain {
        val model = article()
        model.start()
        model.recording()
        model.leave()
        assertEquals(1, closed)

        slow = CompletableDeferred()
        val late = article()
        late.start()
        late.recording()
        speak(1.0)
        late.stop()
        late.await { it == Step.Scoring }
        until { scored.isNotEmpty() }
        late.leave()
        slow!!.complete(Unit)
        delay(50)
        assertEquals(Step.Scoring, late.now.step)
        assertEquals(emptyList<Any>(), remembered)
    }

    @Test
    fun `the background ends a recording but not a score`() = onMain {
        val model = article()
        model.start()
        model.recording()
        speak(2.0)
        model.pause()
        assertEquals(Step.Waiting to 1, model.now.step to closed)
        model.start()
        model.read(1.0)
        // Nothing is left of the first try.
        assertEquals(listOf("One." to 16_000), scored)

        slow = CompletableDeferred()
        model.again()
        model.recording()
        speak(1.0)
        model.stop()
        model.pause()
        slow!!.complete(Unit)
        assertEquals(score(7.0), model.done())
    }

    @Test
    fun `turning the phone keeps the recording`() = onMain {
        val model = article()
        model.start()
        model.recording()
        speak(1.0)
        model.start()
        speak(1.0)
        model.stop()
        model.done()
        assertEquals(1, opened)
        assertEquals(listOf("One." to 32_000), scored)
    }

    @Test
    fun `says that another app has the microphone, and tries again`() = onMain {
        busy = true
        val model = article()
        model.start()
        assertEquals(Attempt.Failed(Trouble.MICROPHONE), model.done())
        busy = false
        model.again()
        assertEquals(score(7.0), model.read())
    }

    @Test
    fun `quick taps count once`() = onMain {
        val model = article()
        model.start()
        model.recording()
        speak(1.0)
        model.stop()
        model.stop()
        model.done()
        assertEquals(1, scored.size)
        model.next()
        model.next()
        model.recording()
        assertEquals(1, model.now.number)
    }

    @Test
    fun `plays the word, or all of the recording`() = onMain {
        val word = WordScore("one", 0, 3, 5.0, true, emptyList())
        answers["One."] = Attempt.Scored(5.0, listOf(word.copy(samples = 100..299), word))
        val model = article()
        model.start()
        model.read()
        model.play(0)
        assertEquals(List(200) { (100 + it).toShort() }, played.single())
        model.play(1)
        assertEquals(16_000, played.last().size)
        val before = stops
        model.again()
        assertTrue(stops > before)
    }

    @Test
    fun `a sentence that is not there is gone, and the first one needs no article`() = onMain {
        for (model in listOf(article(number = 9), model("article" to 8, "number" to 0))) {
            assertEquals(
                Loaded.Not(Trouble.GONE),
                withTimeout(10_000) { model.state.first { it != null } }
            )
        }
        val first = model("article" to 0, "number" to 0, "of" to 1)
        first.start()
        first.read()
        assertEquals("Nice to meet you.", first.now.sentence)
        until { remembered.isNotEmpty() }
        assertEquals(listOf(null), remembered.toList())
    }

    @Test
    fun `only an article is shown as a text`() = onMain {
        kind = Kind.THEME
        settings.saveRegion(Region.AUS)
        assertEquals(Region.US, review("One.").apply { recording() }.now.region)
        val model = article(number = 1)
        model.start()
        model.recording()
        assertEquals("Two.", model.now.sentence)
        assertEquals(Region.AUS, model.now.region)
        assertEquals(emptyList<ReadSentence>(), model.now.passage)
    }

    private suspend fun review(text: String): PracticeViewModel {
        journal.save(Entry("arrival", 1, null, text))
        return model("entry" to entry().id).apply { start() }
    }

    private suspend fun entry() = journal.of("arrival").first()

    @Test
    fun `a complete reading of a review keeps the average of the last scores`() = onMain {
        unknown += "Bagus sekali."
        val model = review("One. Bagus sekali. Two.")
        answers["One."] = score(4.0)
        model.read()
        assertTrue(model.now.ownText)
        answers["One."] = score(6.0)
        model.again()
        model.read()
        model.next()
        assertEquals(Attempt.UnknownWords(listOf("Bagus sekali.")), model.done())
        assertEquals(2, opened)
        model.next()
        until { remembered.size == 2 }
        assertNull(entry().spokenScore)
        answers["Two."] = score(9.0)
        model.read()
        until { entry().spokenScore != null }
        assertEquals(7.5, entry().spokenScore!!, 0.001)
        assertFalse(model.next())
        assertEquals(listOf(null, null, null), remembered.toList())
    }

    @Test
    fun `a sentence with unknown words can be the last one`() = onMain {
        unknown += "Bagus."
        val model = review("One. Bagus.")
        model.read()
        model.next()
        model.done()
        assertNull(entry().spokenScore)
        assertFalse(model.next())
        until { entry().spokenScore == 7.0 }
    }

    @Test
    fun `a review starts again after Android has closed the app`() = onMain {
        review("One. Two.").leave()
        val model = model("entry" to entry().id, "number" to 1)
        model.start()
        model.recording()
        assertEquals("One.", model.now.sentence)
    }

    @Test
    fun `an incomplete reading keeps nothing`() = onMain {
        answers["One."] = Attempt.Unclear
        val model = review("One. Two.")
        model.read()
        model.next()
        model.read()
        model.next()
        until { days.week().last() == 1 }
        delay(50)
        assertNull(entry().spokenScore)

        unknown += "42"
        val nothing = review("42")
        assertEquals(Attempt.UnknownWords(listOf("42")), nothing.done())
        assertFalse(nothing.next())
        delay(50)
        assertNull(entry().spokenScore)
    }
}
