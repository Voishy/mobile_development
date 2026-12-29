package com.capstonebangkit.voishy.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.data.HardWord
import com.capstonebangkit.voishy.data.ReadSentence
import com.capstonebangkit.voishy.text.FoundWord
import com.capstonebangkit.voishy.text.findWords
import com.capstonebangkit.voishy.ui.theme.Voishy

/**
 * An article as paragraphs. The first place of each [hard] word is a link with a dotted line,
 * but not on a phone in English, which has no meanings.
 */
@Composable
fun Passage(sentences: List<ReadSentence>, hard: List<HardWord>, onWord: (HardWord) -> Unit = {}) {
    val explained = if (stringResource(R.string.language) == "id") hard else emptyList()
    val places = remember(sentences, explained) { firstPlaces(sentences, explained) }
    for ((_, paragraph) in sentences.indices.groupBy { sentences[it].paragraph }) {
        Paragraph(paragraph.map { sentences[it].text to places[it].orEmpty() }, onWord)
    }
}

/** Where each hard word stands first, by the number of the sentence. */
private fun firstPlaces(sentences: List<ReadSentence>, hard: List<HardWord>) = buildMap {
    val left = hard.associateByTo(mutableMapOf()) { it.word }
    sentences.forEachIndexed { number, sentence ->
        val found = findWords(sentence.text).mapNotNull { at ->
            left.remove(at.text)?.let { at to it }
        }
        put(number, found)
    }
}

@Composable
private fun Paragraph(
    sentences: List<Pair<String, List<Pair<FoundWord, HardWord>>>>,
    onWord: (HardWord) -> Unit
) {
    val colors = Voishy.colors
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val underlined = mutableListOf<IntRange>()
    val text = buildAnnotatedString {
        for ((sentence, hard) in sentences) {
            if (length > 0) append(' ')
            val start = length
            append(sentence)
            for ((at, word) in hard) {
                val open = LinkAnnotation.Clickable(word.word) { onWord(word) }
                addLink(open, start + at.start, start + at.end)
                underlined += start + at.start until start + at.end
            }
        }
        addStyle(SpanStyle(localeList = LocaleList("en")), 0, length)
    }
    BasicText(
        text,
        Modifier.padding(bottom = 20.dp).drawBehind {
            val dots = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 2.dp.toPx()))
            for (box in underlined.flatMap { layout?.boxes(it).orEmpty() }) {
                val y = box.bottom - 2.dp.toPx()
                drawLine(
                    colors.ink,
                    Offset(box.left, y),
                    Offset(box.right, y),
                    2.dp.toPx(),
                    pathEffect = dots
                )
            }
        },
        style = Voishy.type.body.copy(colors.ink, 17.sp, lineHeight = 29.sp),
        onTextLayout = { layout = it }
    )
}

/** At a calm pace of 150 words in a minute. */
fun minutesToRead(words: Int): Int = (words + 149).div(150).coerceAtLeast(1)
