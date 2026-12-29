package com.capstonebangkit.voishy.ui.screen.films

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capstonebangkit.voishy.data.Content
import com.capstonebangkit.voishy.data.Film
import com.capstonebangkit.voishy.data.Loaded
import com.capstonebangkit.voishy.scoring.Trouble
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class FilmsViewModel @Inject constructor(private val content: Content) : ViewModel() {
    private val _films = MutableStateFlow<Loaded<List<Film>>?>(null)
    val films: StateFlow<Loaded<List<Film>>?> = _films

    fun load() {
        viewModelScope.launch {
            val films = content.films()
            _films.value =
                if (films.isEmpty()) Loaded.Not(Trouble.GENERAL) else Loaded.Ready(films)
        }
    }
}
