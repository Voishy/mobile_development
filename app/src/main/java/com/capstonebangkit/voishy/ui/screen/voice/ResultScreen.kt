package com.capstonebangkit.voishy.ui.screen.voice

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.Hills
import com.capstonebangkit.voishy.components.MainButton
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.components.Part
import com.capstonebangkit.voishy.components.SecondButton
import com.capstonebangkit.voishy.components.SentenceText
import com.capstonebangkit.voishy.components.WordCard
import com.capstonebangkit.voishy.components.largeText
import com.capstonebangkit.voishy.components.score
import com.capstonebangkit.voishy.components.twoColumns
import com.capstonebangkit.voishy.data.Region
import com.capstonebangkit.voishy.scoring.Attempt
import com.capstonebangkit.voishy.text.findWords
import com.capstonebangkit.voishy.ui.theme.Voishy

/**
 * [ownText]: the user wrote the sentence and can change it. [meanings] are by word in small
 * letters.
 */
data class ResultState(
    val sentence: String,
    val attempt: Attempt,
    val ownText: Boolean = false,
    val meanings: Map<String, String> = emptyMap(),
    val region: Region = Region.US
)

@Composable
fun ResultScreen(
    state: ResultState,
    onAgain: () -> Unit,
    onNext: () -> Unit,
    onExample: (text: String) -> Unit,
    onYourVoice: (word: Int) -> Unit,
    onChange: () -> Unit
) {
    val scored = state.attempt as? Attempt.Scored
    val words = scored?.words.orEmpty()
    val weak = words.filter { it.needsPractice }
    var chosen by rememberSaveable { mutableIntStateOf(words.indexOfFirst { it.needsPractice }) }
    val beside = twoColumns()
    Page(
        header = { if (beside && scored != null) Score(scored) },
        scene = if (beside || scored == null) {
            null
        } else {
            {
                Column(
                    Modifier.statusBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Part(Modifier.padding(top = 16.dp)) { Score(scored) }
                    WordHills(scored)
                }
            }
        },
        side = if (beside && scored != null) ({ WordHills(scored) }) else null,
        footer = {
            if (state.attempt is Attempt.UnknownWords) {
                // To read it again changes nothing.
                if (state.ownText) {
                    MainButton(stringResource(R.string.change_entry), onClick = onChange)
                }
                SecondButton(
                    stringResource(R.string.skip_sentence),
                    Modifier.fillMaxWidth(),
                    onClick = onNext
                )
            } else {
                Buttons(onAgain, onNext)
            }
        },
        centred = scored == null
    ) {
        SentenceText(
            state.sentence,
            marked = weak.map { it.start until it.end },
            onWord = if (scored == null) {
                null
            } else {
                { number ->
                    val start = findWords(state.sentence)[number].start
                    words.indexOfFirst { it.start == start }.let { if (it >= 0) chosen = it }
                }
            }
        )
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
            Modifier.padding(top = 12.dp)
        )
        // The example can have another voice than the score expects.
        if (scored != null && state.region != Region.US) {
            Text(
                stringResource(R.string.american_score),
                Modifier.padding(top = 4.dp),
                color = Voishy.colors.soft,
                style = Voishy.type.small
            )
        }
        words.getOrNull(chosen)?.let { word ->
            WordCard(
                word,
                state.meanings[word.text.lowercase()],
                onExample = { onExample(word.text) },
                onYourVoice = { onYourVoice(chosen) },
                Modifier.padding(top = 16.dp)
            )
        }
    }
}

@Composable
private fun Score(scored: Attempt.Scored) {
    Text(stringResource(R.string.result), color = Voishy.colors.soft, style = Voishy.type.small)
    Text(score(scored.score), style = Voishy.type.score)
}

/** One hill for each word. They rise once. The sentence says the same to TalkBack. */
@Composable
private fun WordHills(scored: Attempt.Scored) {
    val risen = remember { Animatable(0f) }
    LaunchedEffect(Unit) { risen.animateTo(1f, tween(600)) }
    Hills(
        scored.words.map { (it.score / 10).toFloat() * risen.value },
        Modifier.fillMaxWidth().height(110.dp),
        marked = scored.words.indices.filter { scored.words[it].needsPractice }.toSet()
    )
}

@Composable
private fun Buttons(onAgain: () -> Unit, onNext: () -> Unit) {
    val again = @Composable { place: Modifier ->
        MainButton(
            stringResource(R.string.again),
            place,
            icon = R.drawable.ic_again,
            onClick = onAgain
        )
    }
    val next = @Composable { place: Modifier ->
        SecondButton(stringResource(R.string.next_sentence), place, onClick = onNext)
    }
    if (largeText() || twoColumns()) {
        again(Modifier)
        next(Modifier.fillMaxWidth())
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            again(Modifier.weight(1f))
            next(Modifier.weight(1f))
        }
    }
}
