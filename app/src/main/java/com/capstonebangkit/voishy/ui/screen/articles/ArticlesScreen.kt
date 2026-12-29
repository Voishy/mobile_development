package com.capstonebangkit.voishy.ui.screen.articles

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.Heading
import com.capstonebangkit.voishy.components.ListRow
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.components.english
import com.capstonebangkit.voishy.scoring.Trouble

data class ArticleTitle(val id: Int, val title: String, val level: String, val finished: Boolean)

/** Without [articles], [trouble] says why. */
data class ArticlesState(val articles: List<ArticleTitle>, val trouble: Trouble? = null)

@Composable
fun ArticlesScreen(state: ArticlesState, onOpen: (id: Int) -> Unit) = Page(
    header = { Heading(stringResource(R.string.articles_title)) },
    centred = false
) {
    state.trouble?.let { Text(stringResource(it.text)) }
    for (article in state.articles) {
        val level =
            if (article.finished) {
                stringResource(
                    R.string.finished,
                    article.level
                )
            } else {
                article.level
            }
        ListRow(english(article.title), level) { onOpen(article.id) }
    }
}
