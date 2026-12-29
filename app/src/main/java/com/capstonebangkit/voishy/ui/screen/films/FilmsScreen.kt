package com.capstonebangkit.voishy.ui.screen.films

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.Cover
import com.capstonebangkit.voishy.components.Covers
import com.capstonebangkit.voishy.components.Heading
import com.capstonebangkit.voishy.components.Page

/** The [place] in the list chooses the pattern of the cover. */
data class Film(
    val slug: String,
    val title: String,
    val year: Int,
    val director: String,
    val place: Int
) {
    val credits get() = "$year, $director"
}

@Composable
fun FilmsScreen(films: List<Film>, onOpen: (slug: String) -> Unit) = Page(
    header = { Heading(stringResource(R.string.films_title)) },
    centred = false,
    widest = 1000.dp
) {
    Covers(films, least = 2) { film ->
        Cover(film.title, film.credits, film.place) { onOpen(film.slug) }
    }
}
