package com.capstonebangkit.voishy.ui.screen.articles

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.Heading
import com.capstonebangkit.voishy.components.ListRow
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.components.Pattern
import com.capstonebangkit.voishy.components.english
import com.capstonebangkit.voishy.components.score
import com.capstonebangkit.voishy.data.ArticleText
import com.capstonebangkit.voishy.ui.theme.Voishy

@Composable
fun ArticleScreen(article: ArticleText, onRead: (number: Int) -> Unit) = Page(
    header = {
        Heading(english(article.title))
        Text(article.level, color = Voishy.colors.soft)
    },
    scene = { Pattern(article.place, Modifier.statusBarsPadding().fillMaxWidth().height(140.dp)) },
    centred = false
) {
    article.sentences.forEachIndexed { number, sentence ->
        val detail = if (sentence.score == null) {
            stringResource(R.string.not_read)
        } else {
            stringResource(R.string.last_score, score(sentence.score))
        }
        ListRow(english(sentence.text), detail) { onRead(number) }
    }
}
