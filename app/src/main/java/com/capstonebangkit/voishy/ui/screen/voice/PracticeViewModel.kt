package com.capstonebangkit.voishy.ui.screen.voice

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capstonebangkit.voishy.data.ArticleSource
import com.capstonebangkit.voishy.data.Days
import com.capstonebangkit.voishy.data.HardWord
import com.capstonebangkit.voishy.data.Journal
import com.capstonebangkit.voishy.data.Kind
import com.capstonebangkit.voishy.data.Loaded
import com.capstonebangkit.voishy.data.Meanings
import com.capstonebangkit.voishy.data.ReadSentence
import com.capstonebangkit.voishy.data.Region
import com.capstonebangkit.voishy.data.ReportSource
import com.capstonebangkit.voishy.data.SentenceRef
import com.capstonebangkit.voishy.data.Settings
import com.capstonebangkit.voishy.recording.MicrophoneBusy
import com.capstonebangkit.voishy.recording.Player
import com.capstonebangkit.voishy.recording.RATE
import com.capstonebangkit.voishy.recording.Recorder
import com.capstonebangkit.voishy.scoring.Attempt
import com.capstonebangkit.voishy.scoring.Scorer
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.text.cutIntoSentences
import com.capstonebangkit.voishy.ui.screen.onboarding.FIRST_SENTENCE
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val LONGEST = 14 * RATE
private const val SHORTEST = RATE / 2

sealed interface Step {
    /** The microphone is not open yet. */
    data object Waiting : Step
    data object Recording : Step
    data object Scoring : Step
    data class Done(val attempt: Attempt) : Step
}

/** [number] starts at 0. Each recording is another [take]. Only an article has a [passage]. */
data class PracticeState(
    val sentence: String,
    val number: Int,
    val of: Int,
    val ownText: Boolean,
    val meanings: Map<String, String>,
    val passage: List<ReadSentence> = emptyList(),
    val region: Region = Region.US,
    val step: Step = Step.Waiting,
    val take: Int = 0
)

/**
 * One visit in which sentences are read, one after the other: of an article, of a review in the
 * journal, or the first sentence of the onboarding. The recording is kept only here.
 */
@HiltViewModel
class PracticeViewModel @Inject constructor(
    private val articles: ArticleSource,
    private val journal: Journal,
    private val report: ReportSource,
    private val days: Days,
    private val meanings: Meanings,
    private val scorer: Scorer,
    private val recorder: Recorder,
    private val player: Player,
    private val settings: Settings,
    private val place: SavedStateHandle
) : ViewModel() {
    /** 0 is the sentence of the onboarding, null a review. */
    private val article: Int? = place["article"]
    private val entry: Long? = place["entry"]
    private var number: Int
        get() = place["number"] ?: 0
        set(value) = place.set("number", value)

    private var texts = emptyList<String>()
    private var hard = emptyList<HardWord>()
    private var passage = emptyList<ReadSentence>()

    /** Whose voice reads the example. */
    private var region = Region.US
    private var review = ""

    private val _state = MutableStateFlow<Loaded<PracticeState>?>(null)
    val state: StateFlow<Loaded<PracticeState>?> = _state

    private val _loudness = MutableStateFlow(emptyList<Float>())

    /** Changes many times a second. */
    val loudness: StateFlow<List<Float>> = _loudness

    private val samples = ShortArray(LONGEST)
    private var length = 0

    /** Records or scores. */
    private var job: Job? = null
    private var visible = false

    /** The last score of each sentence in this visit, and the sentences with unknown words. */
    private val scores = mutableMapOf<Int, Double>()
    private val skipped = mutableSetOf<Int>()

    private var loading: Job? = null

    init {
        load()
    }

    fun load() {
        loading?.cancel()
        _state.value = null
        loading = viewModelScope.launch {
            // The scores of a review are gone if Android has closed the app.
            if (entry != null) number = 0
            val found = find()
            if (found is Loaded.Ready) texts = found.value
            val text = texts.getOrNull(number)
            _state.value = when {
                found is Loaded.Not -> found

                text == null -> Loaded.Not(Trouble.GONE)

                else -> Loaded.Ready(
                    PracticeState(
                        text,
                        number,
                        // An article can have become shorter.
                        minOf(place["of"] ?: texts.size, texts.size),
                        ownText = entry != null,
                        meanings.all(hard),
                        passage,
                        region
                    )
                )
            }
            if (visible) open()
        }
    }

    private suspend fun find(): Loaded<List<String>> = when {
        entry != null -> {
            review = journal.one(entry)?.review.orEmpty()
            Loaded.Ready(cutIntoSentences(review))
        }

        article == 0 -> Loaded.Ready(listOf(FIRST_SENTENCE))

        else -> when (val text = articles.one(checkNotNull(article))) {
            is Loaded.Not -> text

            is Loaded.Ready -> {
                hard = text.value.hard
                if (text.value.kind == Kind.THEME) {
                    region = settings.region()
                } else {
                    passage = text.value.sentences
                }
                Loaded.Ready(text.value.sentences.map { it.text })
            }
        }
    }

    private val now get() = (_state.value as? Loaded.Ready)?.value

    private fun change(change: (PracticeState) -> PracticeState) {
        now?.let { _state.value = Loaded.Ready(change(it)) }
    }

    private fun go(step: Step) = change { it.copy(step = step) }

    /** The screen is in view. Starts to record, unless there is something to see already. */
    fun start() {
        visible = true
        if (now?.step == Step.Waiting) open()
    }

    /** The app is in the background, where it must not record. */
    fun pause() {
        visible = false
        player.stop()
        if (now?.step == Step.Waiting || now?.step == Step.Recording) {
            job?.cancel()
            go(Step.Waiting)
        }
    }

    private fun open() {
        val text = now?.sentence ?: return
        player.stop()
        length = 0
        _loudness.value = emptyList()
        change { it.copy(step = Step.Waiting, take = it.take + 1) }
        val before = job
        job = viewModelScope.launch {
            before?.cancelAndJoin()
            scorer.check(text)?.let { return@launch go(Step.Done(it)) }
            go(Step.Recording)
            val end = try {
                recorder.record().first { piece ->
                    val fits = minOf(piece.samples.size, LONGEST - length)
                    piece.samples.copyInto(samples, length, 0, fits)
                    length += fits
                    _loudness.value = (_loudness.value + piece.loudness).takeLast(HILLS)
                    length == LONGEST
                }
                Attempt.TooLong
            } catch (_: MicrophoneBusy) {
                Attempt.Failed(Trouble.MICROPHONE)
            }
            go(Step.Done(end))
        }
    }

    /** The user has read the sentence. */
    fun stop() {
        if (now?.step != Step.Recording) return
        val text = checkNotNull(now).sentence
        val at = number
        val from = article?.takeIf { it > 0 }?.let { SentenceRef(it, at) }
        val recorded = samples.copyOf(length)
        go(if (length < SHORTEST) Step.Done(Attempt.Unclear) else Step.Scoring)
        val before = job
        job = viewModelScope.launch {
            before?.cancelAndJoin()
            if (recorded.size < SHORTEST) return@launch
            val attempt = scorer.score(recorded, text, from)
            // Who left in the meantime gave the score up.
            ensureActive()
            go(Step.Done(attempt))
            if (attempt is Attempt.Scored) {
                withContext(NonCancellable) {
                    report.remember(from, attempt)
                    days.count()
                    scores[at] = attempt.score
                    keepAverage()
                }
            }
        }
    }

    fun again() {
        if (now?.step is Step.Done) open()
    }

    /** False after the last sentence. */
    fun next(): Boolean {
        val step = now?.step as? Step.Done ?: return true
        if (step.attempt is Attempt.UnknownWords) {
            skipped += number
            viewModelScope.launch { withContext(NonCancellable) { keepAverage() } }
        }
        if (number + 1 >= checkNotNull(now).of) return false
        number++
        change { it.copy(sentence = texts[number], number = number) }
        open()
        return true
    }

    /** Only a complete reading counts: each sentence was scored or cannot be. */
    private suspend fun keepAverage() {
        if (entry == null || scores.isEmpty() || (scores.keys + skipped).size < texts.size) return
        journal.spoken(entry, review, scores.values.average())
    }

    /** Plays a word of the last recording, or all of it if the place is not known. */
    fun play(word: Int) {
        val scored = (now?.step as? Step.Done)?.attempt as? Attempt.Scored ?: return
        val from = scored.words[word].samples ?: (0 until length)
        player.play(samples.copyOfRange(from.first, minOf(from.last + 1, length)))
    }

    fun quiet() = player.stop()

    /** At once, and not only when the screen has faded out. */
    fun leave() {
        job?.cancel()
        player.stop()
    }

    override fun onCleared() = leave()
}
