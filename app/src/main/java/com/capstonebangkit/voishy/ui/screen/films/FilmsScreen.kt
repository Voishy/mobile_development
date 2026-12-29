package com.capstonebangkit.voishy.ui.screen.films

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.Heading
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.ui.theme.Voishy

data class Film(val slug: String, val title: String, val year: Int, val director: String) {
    val credits get() = "$year, $director"
}

@Composable
fun FilmsScreen(films: List<Film>, onOpen: (slug: String) -> Unit) = Page(
    header = { Heading(stringResource(R.string.films_title)) },
    centred = false
) {
    films.forEachIndexed { place, film ->
        Column(
            Modifier.fillMaxWidth().clickable { onOpen(film.slug) }.padding(bottom = 20.dp)
        ) {
            FilmCover(film.title, place)
            Text(film.credits, Modifier.padding(top = 6.dp))
        }
    }
}

/** No pictures of others: the title in large letters, with the colour of its [place]. */
@Composable
private fun FilmCover(title: String, place: Int) {
    val colors = Voishy.colors
    val (back, front) = when (place % 3) {
        0 -> colors.ink to colors.onInk
        1 -> colors.mark to colors.ink
        else -> colors.soft to colors.onInk
    }
    Box(
        Modifier.fillMaxWidth().heightIn(min = 140.dp).background(back).padding(16.dp),
        Alignment.BottomStart
    ) { Text(title, color = front, style = Voishy.type.big) }
}
