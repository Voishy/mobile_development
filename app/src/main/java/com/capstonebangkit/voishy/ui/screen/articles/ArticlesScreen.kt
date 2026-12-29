package com.capstonebangkit.voishy.ui.screen.articles

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.Cover
import com.capstonebangkit.voishy.components.Covers
import com.capstonebangkit.voishy.components.Heading
import com.capstonebangkit.voishy.components.Missing
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.scoring.Trouble

data class ArticleTitle(
    val id: Int,
    val title: String,
    val level: String,
    val finished: Boolean,
    val place: Int,
    val museum: Boolean = false
)

/** Without [articles], [trouble] says why. */
data class ArticlesState(val articles: List<ArticleTitle>, val trouble: Trouble? = null)

@Composable
fun ArticlesScreen(state: ArticlesState, onRetry: () -> Unit, onOpen: (id: Int) -> Unit) = Page(
    header = { Heading(stringResource(R.string.articles_title)) },
    centred = false,
    widest = 1000.dp
) {
    state.trouble?.let { Missing(it, onRetry) }
    Covers(state.articles, least = 1) { article ->
        val kind = if (article.museum) stringResource(R.string.museum) else article.level
        val detail = if (article.finished) stringResource(R.string.finished, kind) else kind
        Cover(article.title, detail, article.place) { onOpen(article.id) }
    }
}
