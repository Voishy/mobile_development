package com.capstonebangkit.voishy.ui.screen.articles

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capstonebangkit.voishy.data.ArticleSource
import com.capstonebangkit.voishy.data.ArticleText
import com.capstonebangkit.voishy.data.Loaded
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class ArticleViewModel @Inject constructor(
    private val articles: ArticleSource,
    place: SavedStateHandle
) : ViewModel() {
    val id: Int = checkNotNull(place["id"])
    private val _article = MutableStateFlow<Loaded<ArticleText>?>(null)
    val article: StateFlow<Loaded<ArticleText>?> = _article

    private var loading: Job? = null

    fun load() {
        loading?.cancel()
        if (_article.value is Loaded.Not) _article.value = null
        loading = viewModelScope.launch { _article.value = articles.one(id) }
    }
}
