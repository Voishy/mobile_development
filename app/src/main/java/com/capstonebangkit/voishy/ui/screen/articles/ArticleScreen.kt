package com.capstonebangkit.voishy.ui.screen.articles

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.Heading
import com.capstonebangkit.voishy.components.ListRow
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.components.english
import com.capstonebangkit.voishy.components.score

/** [score] is the last one, null if the sentence was never scored. */
data class ReadSentence(val text: String, val score: Double?)

data class ArticleState(val title: String, val level: String, val sentences: List<ReadSentence>)

@Composable
fun ArticleScreen(state: ArticleState, onRead: (number: Int) -> Unit) = Page(
    header = {
        Heading(state.title)
        Text(state.level)
    },
    centred = false
) {
    state.sentences.forEachIndexed { number, sentence ->
        val detail = if (sentence.score == null) {
            stringResource(R.string.not_read)
        } else {
            stringResource(R.string.last_score, score(sentence.score))
        }
        ListRow(english(sentence.text), detail) { onRead(number) }
    }
}
