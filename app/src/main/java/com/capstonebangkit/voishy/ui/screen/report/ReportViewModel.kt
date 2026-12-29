package com.capstonebangkit.voishy.ui.screen.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capstonebangkit.voishy.data.ArticleSource
import com.capstonebangkit.voishy.data.Loaded
import com.capstonebangkit.voishy.data.ReportSource
import com.capstonebangkit.voishy.data.sentencesWith
import com.capstonebangkit.voishy.scoring.Trouble
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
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

    private var loading: Job? = null

    fun load() {
        loading?.cancel()
        if (_state.value?.trouble != null) _state.value = null
        loading = viewModelScope.launch {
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

    private val _notErased = MutableStateFlow<Trouble?>(null)

    /** Why the last try to erase failed. */
    val notErased: StateFlow<Trouble?> = _notErased

    private val _erasing = MutableStateFlow(false)
    val erasing: StateFlow<Boolean> = _erasing

    fun erase(onDone: () -> Unit) {
        _notErased.value = null
        _erasing.value = true
        viewModelScope.launch {
            // Who leaves at once still wants the data gone.
            val trouble = withContext(NonCancellable) { source.erase() }
            _erasing.value = false
            if (trouble == null) onDone() else _notErased.value = trouble
        }
    }
}
