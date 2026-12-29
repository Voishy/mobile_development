package com.capstonebangkit.voishy.ui.screen.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.MainButton
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.components.SentenceText
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.ui.theme.Voishy

/** Without a [sentence], [trouble] says why. */
data class HomeState(
    val sentence: String?,
    val article: String?,
    val film: String,
    val trouble: Trouble? = null
)

@Composable
fun HomeScreen(state: HomeState, onRecord: () -> Unit, onArticle: () -> Unit, onFilm: () -> Unit) =
    Page(
        header = {
            Text(
                stringResource(R.string.home_title),
                Modifier.semantics { heading() },
                style = Voishy.type.title
            )
        }
    ) {
        if (state.sentence != null) {
            Text(stringResource(R.string.home_sentence))
            SentenceText(state.sentence, Modifier.padding(top = 4.dp, bottom = 20.dp))
            MainButton(stringResource(R.string.record), onRecord)
        }
        state.trouble?.let { Text(stringResource(it.text)) }
        Spacer(Modifier.height(36.dp))
        state.article?.let { Row(stringResource(R.string.article), it, onArticle) }
        Row(stringResource(R.string.film), state.film, onFilm)
    }

@Composable
private fun Row(kind: String, title: String, onClick: () -> Unit) {
    HorizontalDivider(color = Voishy.colors.soft)
    Column(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 12.dp)) {
        Text(kind, style = Voishy.type.strong)
        Text(title)
    }
}
