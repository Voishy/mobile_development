package com.capstonebangkit.voishy.ui.screen.films

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capstonebangkit.voishy.data.Content
import com.capstonebangkit.voishy.data.Journal
import com.capstonebangkit.voishy.data.Loaded
import com.capstonebangkit.voishy.scoring.Trouble
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** One film with what the user wrote about it. */
@HiltViewModel
class FilmViewModel @Inject constructor(
    private val content: Content,
    private val journal: Journal,
    place: SavedStateHandle
) : ViewModel() {
    private val slug: String = checkNotNull(place["slug"])
    private val _state = MutableStateFlow<Loaded<FilmState>?>(null)
    val state: StateFlow<Loaded<FilmState>?> = _state

    fun load() {
        viewModelScope.launch {
            val film = content.film(slug)
            _state.value = if (film == null) {
                Loaded.Not(Trouble.GONE)
            } else {
                Loaded.Ready(
                    FilmState(
                        film,
                        journal.of(slug).map {
                            EntryTitle(
                                it.id,
                                LocalDate.ofEpochDay(it.watchedOn),
                                it.stars,
                                it.review
                            )
                        }
                    )
                )
            }
        }
    }
}
