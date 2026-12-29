package com.capstonebangkit.voishy.ui.screen.films

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capstonebangkit.voishy.data.Content
import com.capstonebangkit.voishy.data.Entry
import com.capstonebangkit.voishy.data.Journal
import com.capstonebangkit.voishy.data.Loaded
import com.capstonebangkit.voishy.data.Now
import com.capstonebangkit.voishy.data.credits
import com.capstonebangkit.voishy.scoring.Trouble
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@HiltViewModel
class EntryViewModel @Inject constructor(
    private val content: Content,
    private val journal: Journal,
    private val now: Now,
    place: SavedStateHandle
) : ViewModel() {
    private val slug: String = checkNotNull(place["slug"])
    private val id: Long = checkNotNull(place["id"])
    private val _state = MutableStateFlow<Loaded<EntryState>?>(null)
    val state: StateFlow<Loaded<EntryState>?> = _state

    fun load() {
        viewModelScope.launch {
            val today = now().toLocalDate()
            val film = content.film(slug)
            val entry = if (id == 0L) Entry(slug, today.toEpochDay(), null, "") else journal.one(id)
            _state.value = if (film == null || entry == null) {
                Loaded.Not(Trouble.GONE)
            } else {
                Loaded.Ready(
                    EntryState(
                        film.title,
                        film.credits,
                        Draft(LocalDate.ofEpochDay(entry.watchedOn), entry.stars, entry.review),
                        saved = id != 0L,
                        today,
                        entry.spokenScore
                    )
                )
            }
        }
    }

    fun save(draft: Draft, onDone: () -> Unit) = change(onDone) {
        journal.save(
            Entry(slug, draft.watchedOn.toEpochDay(), draft.stars, draft.review, id = id)
        )
    }

    fun delete(onDone: () -> Unit) = change(onDone) { journal.delete(id) }

    /** Who leaves at once still wants it done. */
    private fun change(onDone: () -> Unit, how: suspend () -> Unit) {
        viewModelScope.launch {
            withContext(NonCancellable) { how() }
            onDone()
        }
    }
}
