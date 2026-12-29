package com.capstonebangkit.voishy.ui.screen.articles

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.Heading
import com.capstonebangkit.voishy.components.MainButton
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.components.Passage
import com.capstonebangkit.voishy.components.Pattern
import com.capstonebangkit.voishy.components.SecondButton
import com.capstonebangkit.voishy.components.Window
import com.capstonebangkit.voishy.components.english
import com.capstonebangkit.voishy.components.largeText
import com.capstonebangkit.voishy.components.minutesToRead
import com.capstonebangkit.voishy.components.score
import com.capstonebangkit.voishy.components.window
import com.capstonebangkit.voishy.data.ArticleText
import com.capstonebangkit.voishy.data.HardWord
import com.capstonebangkit.voishy.data.Kind
import com.capstonebangkit.voishy.data.ReadSentence
import com.capstonebangkit.voishy.text.findWords
import com.capstonebangkit.voishy.ui.theme.Voishy

@Composable
fun ArticleScreen(
    article: ArticleText,
    onSay: (text: String) -> Unit,
    onRecord: (number: Int) -> Unit
) = Box {
    val museum = article.kind == Kind.MUSEUM
    var word by rememberSaveable { mutableStateOf<String?>(null) }
    var practises by rememberSaveable { mutableStateOf(false) }
    // The [chosen] sentence stays until its score is another one than [before].
    var from by rememberSaveable { mutableIntStateOf(0) }
    var chosen by rememberSaveable { mutableStateOf(false) }
    var before by rememberSaveable { mutableStateOf<Double?>(null) }
    val stays = chosen && article.sentences.getOrNull(from)?.score == before
    // The article can have become shorter.
    val at = (if (stays) from else article.sentences.withoutScore(from))
        .coerceIn(0, article.sentences.lastIndex.coerceAtLeast(0))
    val choose = { number: Int ->
        from = number
        chosen = true
        before = article.sentences[number].score
    }
    BackHandler(practises) { practises = false }
    Page(
        header = {
            Heading(english(article.title))
            Text(
                stringResource(
                    R.string.time_to_read,
                    if (museum) stringResource(R.string.museum) else article.level,
                    minutesToRead(article.sentences.sumOf { findWords(it.text).size })
                ),
                color = Voishy.colors.soft
            )
            if (museum) {
                Text(stringResource(R.string.museum_story), Modifier.padding(top = 12.dp))
            }
        },
        scene = {
            Pattern(article.place, Modifier.statusBarsPadding().fillMaxWidth().height(140.dp))
        },
        footer = {
            if (article.sentences.isEmpty()) {
                // Nothing to practise.
            } else if (practises) {
                Practise(
                    article.sentences,
                    at,
                    onSay = { onSay(article.sentences[at].text) },
                    onRecord = {
                        choose(at)
                        onRecord(at)
                    },
                    onRead = { practises = false }
                )
            } else {
                MainButton(stringResource(R.string.practise_sentences)) {
                    from = 0
                    chosen = false
                    practises = true
                }
            }
        },
        centred = false
    ) {
        if (practises) {
            Passage(article.sentences, emptyList(), at, onSentence = choose)
        } else {
            Passage(article.sentences, article.hard, onWord = { word = it.word })
        }
    }
    article.hard.firstOrNull { it.word == word }?.let {
        Explained(it, { onSay(it.word) }) {
            word =
                null
        }
    }
}

/** The first sentence without a score, from [start] and then from the top. */
private fun List<ReadSentence>.withoutScore(start: Int) =
    (indices.drop(start) + indices).firstOrNull { this[it].score == null } ?: start

@Composable
private fun ColumnScope.Practise(
    sentences: List<ReadSentence>,
    at: Int,
    onSay: () -> Unit,
    onRecord: () -> Unit,
    onRead: () -> Unit
) {
    val number = stringResource(R.string.sentence_of, at + 1, sentences.size)
    val last = sentences[at].score?.let { stringResource(R.string.last_score, score(it)) }
    Text(
        listOfNotNull(number, last).joinToString(" · "),
        Modifier.align(Alignment.CenterHorizontally)
            .semantics { liveRegion = LiveRegionMode.Polite },
        color = Voishy.colors.soft,
        style = Voishy.type.small
    )
    MainButton(
        stringResource(R.string.record),
        icon = R.drawable.ic_practice,
        onClick = onRecord
    )
    val example = stringResource(R.string.example)
    val read = stringResource(R.string.read_on)
    if (largeText() && window() == Window.NARROW) {
        SecondButton(example, Modifier.fillMaxWidth(), R.drawable.ic_listen, onSay)
        SecondButton(read, Modifier.fillMaxWidth(), onClick = onRead)
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SecondButton(example, Modifier.weight(1f), R.drawable.ic_listen, onSay)
            SecondButton(read, Modifier.weight(1f), onClick = onRead)
        }
    }
}

/** Back and a tap beside it close it too. */
@Composable
private fun Explained(word: HardWord, onSay: () -> Unit, onClose: () -> Unit) = Popup(
    Alignment.BottomCenter,
    onDismissRequest = onClose,
    properties = PopupProperties(focusable = true)
) {
    val colors = Voishy.colors
    Column(
        Modifier.safeDrawingPadding().padding(12.dp).widthIn(max = 640.dp).fillMaxWidth()
            .background(colors.ink, RoundedCornerShape(18.dp)).padding(16.dp),
        Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            Text(english(word.word), color = colors.snow, style = Voishy.type.strong)
            Text(word.meaning, color = colors.snow)
            Text(word.note, color = colors.snow, style = Voishy.type.small)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SecondButton(stringResource(R.string.listen), icon = R.drawable.ic_listen) { onSay() }
            SecondButton(stringResource(R.string.close), onClick = onClose)
        }
    }
}
