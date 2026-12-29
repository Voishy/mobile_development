package com.capstonebangkit.voishy.ui.screen.films

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.components.Heading
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.components.english

data class FilmState(val film: Film, val summary: String)

@Composable
fun FilmScreen(state: FilmState) = Page(
    header = {
        Heading(state.film.title)
        Text(state.film.credits)
        Text(english(state.summary), Modifier.padding(top = 20.dp))
    },
    centred = false
) {}
