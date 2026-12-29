package com.capstonebangkit.voishy.ui.screen.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capstonebangkit.voishy.data.ArticleSource
import com.capstonebangkit.voishy.data.Content
import com.capstonebangkit.voishy.data.Days
import com.capstonebangkit.voishy.data.Kind
import com.capstonebangkit.voishy.data.Loaded
import com.capstonebangkit.voishy.data.Now
import com.capstonebangkit.voishy.data.ReportSource
import com.capstonebangkit.voishy.data.SentenceRef
import com.capstonebangkit.voishy.data.ofDay
import com.capstonebangkit.voishy.data.sentencesWith
import com.capstonebangkit.voishy.scoring.Trouble
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** A session has the first sentences of the article of today. */
private const val SESSION = 5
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

    fun load() {
        viewModelScope.launch { _state.value = state() }
    }

    private suspend fun state(): HomeState {
        val today = now().toLocalDate()
        val home = HomeState(
            sentence = null,
            article = null,
            film = content.films().ofDay(today)?.title,
            week = days.week(),
            again = again(),
            today = today
        )
        val article = when (val all = articles.all()) {
            is Loaded.Not -> return home.copy(trouble = all.why)

            is Loaded.Ready -> all.value.filter { it.kind == Kind.ARTICLE }.ofDay(today)
                ?: return home.copy(trouble = Trouble.GENERAL)
        }
        return when (val text = articles.one(article.id)) {
            is Loaded.Not -> home.copy(trouble = text.why)

            is Loaded.Ready -> home.copy(
                sentence = text.value.sentences.firstOrNull()?.text,
                article = article.title,
                first = SentenceRef(article.id, 0),
                sentences = text.value.sentences.size.coerceAtMost(SESSION)
            )
        }
    }

    private suspend fun again(): Map<String, SentenceRef> {
        val words = (report.report() as? Loaded.Ready)?.value?.words.orEmpty().map { it.word }
        val sentences = articles.sentencesWith(words)
        return sentences.keys.take(AGAIN).associateWith(sentences::getValue)
    }
}
