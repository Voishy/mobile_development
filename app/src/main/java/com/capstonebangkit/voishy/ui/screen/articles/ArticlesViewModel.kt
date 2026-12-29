package com.capstonebangkit.voishy.ui.screen.articles

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capstonebangkit.voishy.data.ArticleSource
import com.capstonebangkit.voishy.data.Kind
import com.capstonebangkit.voishy.data.Loaded
import com.capstonebangkit.voishy.data.ReportSource
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class ArticlesViewModel @Inject constructor(
    private val articles: ArticleSource,
    private val report: ReportSource
) : ViewModel() {
    private val _state = MutableStateFlow<ArticlesState?>(null)
    val state: StateFlow<ArticlesState?> = _state

    private var loading: Job? = null

    fun load() {
        loading?.cancel()
        if (_state.value?.trouble != null) _state.value = null
        loading = viewModelScope.launch {
            _state.value = when (val all = articles.all()) {
                is Loaded.Not -> ArticlesState(emptyList(), all.why)

                is Loaded.Ready -> {
                    val finished = (report.report() as? Loaded.Ready)?.value?.finished.orEmpty()
                    ArticlesState(
                        all.value.map {
                            ArticleTitle(
                                it.id,
                                it.title,
                                it.level,
                                it.id in finished,
                                it.place,
                                it.kind == Kind.MUSEUM
                            )
                        }
                    )
                }
            }
        }
    }
}
