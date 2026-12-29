package com.capstonebangkit.voishy.ui.screen.voice

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.MainButton
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.components.SecondButton
import com.capstonebangkit.voishy.components.SentenceText
import com.capstonebangkit.voishy.components.score
import com.capstonebangkit.voishy.scoring.Attempt
import com.capstonebangkit.voishy.ui.theme.Voishy

/** [ownText]: the user wrote the sentence and can change it. */
data class ResultState(val sentence: String, val attempt: Attempt, val ownText: Boolean = false)

@Composable
fun ResultScreen(state: ResultState, onAgain: () -> Unit, onNext: () -> Unit) {
    val scored = state.attempt as? Attempt.Scored
    val weak = scored?.words.orEmpty().filter { it.needsPractice }
    Page(
        header = {
            if (scored != null) {
                Text(stringResource(R.string.result))
                Text(score(scored.score), style = Voishy.type.score)
            }
        },
        footer = {
            MainButton(stringResource(R.string.again), onClick = onAgain)
            SecondButton(
                stringResource(R.string.next_sentence),
                Modifier.fillMaxWidth(),
                onClick = onNext
            )
        }
    ) {
        SentenceText(state.sentence, marked = weak.map { it.start until it.end })
        Text(
            when (val attempt = state.attempt) {
                is Attempt.Scored -> if (weak.isEmpty()) {
                    stringResource(R.string.nothing_marked)
                } else {
                    stringResource(
                        R.string.practise_again,
                        weak.map { it.text }.distinct().joinToString()
                    )
                }

                Attempt.Unclear -> stringResource(R.string.unclear)

                Attempt.TooLong -> stringResource(
                    if (state.ownText) R.string.too_long_own else R.string.too_long
                )

                is Attempt.UnknownWords ->
                    stringResource(R.string.unknown_words, attempt.words.joinToString())

                is Attempt.Failed -> stringResource(attempt.why.text)
            },
            Modifier.padding(top = 20.dp)
        )
    }
}
