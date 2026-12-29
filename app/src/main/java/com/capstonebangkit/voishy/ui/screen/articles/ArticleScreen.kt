package com.capstonebangkit.voishy.ui.screen.articles

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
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
import com.capstonebangkit.voishy.components.english
import com.capstonebangkit.voishy.components.minutesToRead
import com.capstonebangkit.voishy.data.ArticleText
import com.capstonebangkit.voishy.data.HardWord
import com.capstonebangkit.voishy.data.Kind
import com.capstonebangkit.voishy.text.findWords
import com.capstonebangkit.voishy.ui.theme.Voishy

@Composable
fun ArticleScreen(
    article: ArticleText,
    onSay: (text: String) -> Unit,
    onRecord: (number: Int) -> Unit
) = Box {
    val museum = article.kind == Kind.MUSEUM
    var word by remember { mutableStateOf<HardWord?>(null) }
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
            MainButton(stringResource(R.string.practise_sentences)) {
                // All have a score: starts again.
                onRecord(article.sentences.indexOfFirst { it.score == null }.coerceAtLeast(0))
            }
        },
        centred = false
    ) { Passage(article.sentences, article.hard) { word = it } }
    word?.let { Explained(it, { onSay(it.word) }) { word = null } }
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
