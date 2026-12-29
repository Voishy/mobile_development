package com.capstonebangkit.voishy.ui.screen.films

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.Heading
import com.capstonebangkit.voishy.components.ListRow
import com.capstonebangkit.voishy.components.MainButton
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.components.english
import com.capstonebangkit.voishy.components.language
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class EntryTitle(val id: Long, val watchedOn: LocalDate, val stars: Int?, val review: String)

data class FilmState(val film: Film, val summary: String, val entries: List<EntryTitle>)

@Composable
fun FilmScreen(state: FilmState, onAdd: () -> Unit, onOpen: (id: Long) -> Unit) = Page(
    header = {
        Heading(state.film.title)
        Text(state.film.credits)
        Text(english(state.summary), Modifier.padding(top = 20.dp))
    },
    footer = { MainButton(stringResource(R.string.add_entry), onClick = onAdd) },
    centred = false
) {
    for (entry in state.entries) {
        val stars = entry.stars?.let {
            val number = NumberFormat.getInstance(language()).format(it / 2.0)
            stringResource(R.string.of_five, number)
        }
        val detail = listOfNotNull(stars, entry.review.ifBlank { null }).joinToString("\n")
        ListRow(date(entry.watchedOn), detail) { onOpen(entry.id) }
    }
}

@Composable
internal fun date(day: LocalDate): String =
    DateTimeFormatter.ofPattern("d MMMM yyyy", language()).format(day)
