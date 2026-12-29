package com.capstonebangkit.voishy.ui.screen.films

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.Heading
import com.capstonebangkit.voishy.components.ListRow
import com.capstonebangkit.voishy.components.MainButton
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.components.Pattern
import com.capstonebangkit.voishy.components.english
import com.capstonebangkit.voishy.components.language
import com.capstonebangkit.voishy.components.twoColumns
import com.capstonebangkit.voishy.data.Film
import com.capstonebangkit.voishy.data.credits
import com.capstonebangkit.voishy.ui.theme.Voishy
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class EntryTitle(val id: Long, val watchedOn: LocalDate, val stars: Int?, val review: String)

data class FilmState(val film: Film, val entries: List<EntryTitle>)

@Composable
fun FilmScreen(state: FilmState, onAdd: () -> Unit, onOpen: (id: Long) -> Unit) = Page(
    scene = if (twoColumns()) {
        null
    } else {
        { Pattern(state.film.place, Modifier.statusBarsPadding().fillMaxWidth().height(180.dp)) }
    },
    side = if (twoColumns()) {
        { Pattern(state.film.place, Modifier.fillMaxSize()) }
    } else {
        null
    },
    header = {
        Heading(english(state.film.title))
        Text(state.film.credits, color = Voishy.colors.soft)
        Text(english(state.film.summary), Modifier.padding(top = 20.dp))
    },
    footer = { MainButton(stringResource(R.string.add_entry), onClick = onAdd) },
    centred = false
) {
    for (entry in state.entries) {
        val stars = entry.stars?.let {
            val number = NumberFormat.getInstance(language()).format(it / 2.0)
            stringResource(R.string.of_five, number)
        }
        val detail = buildAnnotatedString {
            stars?.let { append(it) }
            if (stars != null && entry.review.isNotBlank()) append("\n")
            if (entry.review.isNotBlank()) append(english(entry.review))
        }
        ListRow(date(entry.watchedOn), detail) { onOpen(entry.id) }
    }
}

@Composable
internal fun date(day: LocalDate): String =
    DateTimeFormatter.ofPattern("d MMMM yyyy", language()).format(day)
