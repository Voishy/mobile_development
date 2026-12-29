package com.capstonebangkit.voishy.ui.screen.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capstonebangkit.voishy.data.ArticleSource
import com.capstonebangkit.voishy.data.Loaded
import com.capstonebangkit.voishy.data.ReportSource
import com.capstonebangkit.voishy.data.sentencesWith
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class ReportViewModel @Inject constructor(
    private val articles: ArticleSource,
    private val source: ReportSource
) : ViewModel() {
    private val _state = MutableStateFlow<ReportState?>(null)
    val state: StateFlow<ReportState?> = _state

    fun load() {
        viewModelScope.launch {
            _state.value = when (val report = source.report()) {
                is Loaded.Not -> ReportState(null, trouble = report.why)

                is Loaded.Ready -> ReportState(
                    report.value,
                    (articles.all() as? Loaded.Ready)?.value.orEmpty()
                        .filter { it.id in report.value.finished }.map { it.title },
                    articles.sentencesWith(report.value.words.map { it.word })
                )
            }
        }
    }

    fun erase(onDone: () -> Unit) {
        viewModelScope.launch {
            // Who leaves at once still wants the data gone.
            val trouble = withContext(NonCancellable) { source.erase() }
            if (trouble == null) onDone()
        }
    }
}
