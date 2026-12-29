package com.capstonebangkit.voishy.ui.screen.voice

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capstonebangkit.voishy.data.ArticleSource
import com.capstonebangkit.voishy.data.Loaded
import com.capstonebangkit.voishy.data.Meanings
import com.capstonebangkit.voishy.data.SentenceRef
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.ui.screen.onboarding.FIRST_SENTENCE
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class PracticeState(val sentence: String, val meanings: Map<String, String>)

/** One sentence of a session. Without an article it is the first sentence of the onboarding. */
@HiltViewModel
class PracticeViewModel @Inject constructor(
    articles: ArticleSource,
    meanings: Meanings,
    place: SavedStateHandle
) : ViewModel() {
    val sentence = SentenceRef(checkNotNull(place["article"]), checkNotNull(place["number"]))

    /** How many sentences the session has. */
    val of: Int = checkNotNull(place["of"])

    private val _state = MutableStateFlow<Loaded<PracticeState>?>(null)
    val state: StateFlow<Loaded<PracticeState>?> = _state

    init {
        viewModelScope.launch {
            val text = if (sentence.article == 0) {
                FIRST_SENTENCE
            } else {
                when (val article = articles.one(sentence.article)) {
                    is Loaded.Not -> {
                        _state.value = article
                        return@launch
                    }

                    is Loaded.Ready -> article.value.sentences.getOrNull(sentence.number)?.text
                }
            }
            _state.value = if (text == null) {
                Loaded.Not(Trouble.GONE)
            } else {
                Loaded.Ready(PracticeState(text, meanings.all()))
            }
        }
    }
}
