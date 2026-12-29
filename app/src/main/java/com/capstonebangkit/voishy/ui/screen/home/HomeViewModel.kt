package com.capstonebangkit.voishy.ui.screen.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capstonebangkit.voishy.data.ArticleSource
import com.capstonebangkit.voishy.data.Content
import com.capstonebangkit.voishy.data.Days
import com.capstonebangkit.voishy.data.Kind
import com.capstonebangkit.voishy.data.Loaded
import com.capstonebangkit.voishy.data.Now
import com.capstonebangkit.voishy.data.Region
import com.capstonebangkit.voishy.data.ReportSource
import com.capstonebangkit.voishy.data.SentenceRef
import com.capstonebangkit.voishy.data.ofDay
import com.capstonebangkit.voishy.data.sentencesWith
import com.capstonebangkit.voishy.scoring.Trouble
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val AGAIN = 3

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val articles: ArticleSource,
    private val report: ReportSource,
    private val content: Content,
    private val days: Days,
    private val now: Now
) : ViewModel() {
    private val _state = MutableStateFlow<HomeState?>(null)
    val state: StateFlow<HomeState?> = _state

    /** The sentence that is shown, on the day of [chosenOn]. */
    private var chosen: SentenceRef? = null
    private var chosenOn: LocalDate? = null

    /** Quick taps wait for each other. */
    private val turn = Mutex()

    fun load() = change {
        val today = now().toLocalDate()
        if (chosenOn != today) chosen = null
        chosenOn = today
        val home = HomeState(
            sentence = null,
            theme = null,
            article = (articles.all() as? Loaded.Ready)?.value.orEmpty()
                .filter { it.kind == Kind.ARTICLE }.ofDay(today)?.title,
            film = content.films().ofDay(today)?.title,
            week = days.week(),
            again = again(),
            today = today
        )
        practice(home, step = 0)
    }

    /** The next sentence, after the last one the first of the next theme. */
    fun another() = change { _state.value?.let { practice(it, step = 1) } }

    private fun change(new: suspend () -> HomeState?) {
        viewModelScope.launch { turn.withLock { new()?.let { _state.value = it } } }
    }

    /** [home] with the sentence that is [step] after the chosen one. */
    private suspend fun practice(home: HomeState, step: Int): HomeState {
        val themes = when (val all = articles.themes(Region.US)) {
            is Loaded.Not -> return home.copy(trouble = all.why)
            is Loaded.Ready -> all.value
        }
        val old = chosen?.takeIf { old -> themes.any { it.id == old.article } }
        var theme = themes.firstOrNull { it.id == old?.article } ?: themes.ofDay(home.today)
            ?: return home.copy(trouble = Trouble.GENERAL)
        var number = if (old == null) 0 else old.number + step
        var text = articles.one(theme.id)
        if (text is Loaded.Ready && number >= text.value.sentences.size) {
            number = 0
            theme = themes[(themes.indexOf(theme) + 1) % themes.size]
            text = articles.one(theme.id)
        }
        return when (text) {
            is Loaded.Not -> home.copy(trouble = text.why)

            is Loaded.Ready -> home.copy(
                sentence = text.value.sentences.getOrNull(number)?.text,
                theme = theme.title,
                trouble = null,
                first = SentenceRef(theme.id, number).also { chosen = it },
                sentences = text.value.sentences.size
            )
        }
    }

    private suspend fun again(): Map<String, SentenceRef> {
        val words = (report.report() as? Loaded.Ready)?.value?.words.orEmpty().map { it.word }
        val sentences = articles.sentencesWith(words)
        return sentences.keys.take(AGAIN).associateWith(sentences::getValue)
    }
}
