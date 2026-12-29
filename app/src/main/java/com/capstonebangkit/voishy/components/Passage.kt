package com.capstonebangkit.voishy.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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
import com.capstonebangkit.voishy.text.findWords
import com.capstonebangkit.voishy.ui.theme.Voishy

/**
 * An article as paragraphs. The first place of each [hard] word is a link with a dotted line,
 * but not on a phone in English, which has no meanings.
 * To practise, the sentence [active] is highlighted and in view, a tap on another one gives its
 * number to [onSentence], and hard words are plain text.
 */
@Composable
fun Passage(
    sentences: List<ReadSentence>,
    hard: List<HardWord>,
    active: Int? = null,
    onWord: (HardWord) -> Unit = {},
    onSentence: ((number: Int) -> Unit)? = null
) {
    val explained = active == null && stringResource(R.string.language) == "id"
    val places = remember(sentences, hard) { firstPlaces(sentences, hard) }
    for ((_, numbers) in sentences.indices.groupBy { sentences[it].paragraph }) {
        val links = mutableListOf<Pair<IntRange, LinkAnnotation.Clickable>>()
        var chosen: IntRange? = null
        val text = buildString {
            for (number in numbers) {
                if (isNotEmpty()) append(' ')
                val start = length
                append(sentences[number].text)
                val all = start until length
                if (number == active) chosen = all
                if (onSentence != null) {
                    links += all to LinkAnnotation.Clickable("$number") { onSentence(number) }
                }
                if (explained) {
                    for ((at, word) in places[number].orEmpty()) {
                        links += start + at.start until start + at.end to
                            LinkAnnotation.Clickable(word.word) { onWord(word) }
                    }
                }
            }
        }
        Paragraph(text, links, chosen, underlined = explained, quiet = active != null)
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
    text: String,
    links: List<Pair<IntRange, LinkAnnotation.Clickable>>,
    chosen: IntRange?,
    underlined: Boolean,
    quiet: Boolean
) {
    val colors = Voishy.colors
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val view = remember { BringIntoViewRequester() }
    val margin = with(LocalDensity.current) { 16.dp.toPx() }
    LaunchedEffect(chosen, layout?.size) {
        val boxes = chosen?.let { layout?.boxes(it) } ?: return@LaunchedEffect
        view.bringIntoView(boxes.reduce(::around).inflate(margin))
    }
    val spoken = chosen?.let { stringResource(R.string.chosen, text.substring(it)) }
    BasicText(
        buildAnnotatedString {
            append(text)
            addStyle(SpanStyle(localeList = LocaleList("en")), 0, length)
            chosen?.let { addStyle(SpanStyle(colors.ink), it.first, it.last + 1) }
            for ((at, link) in links) addLink(link, at.first, at.last + 1)
        },
        Modifier.padding(bottom = 20.dp).bringIntoViewRequester(view)
            .semantics { spoken?.let { stateDescription = it } }
            .drawBehind {
                val placed = layout ?: return@drawBehind
                for (box in chosen?.let { placed.boxes(it) }.orEmpty()) {
                    val wide = box.inflate(2.dp.toPx())
                    drawRoundRect(colors.mark, wide.topLeft, wide.size, CornerRadius(6.dp.toPx()))
                }
                if (!underlined) return@drawBehind
                val dots = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 2.dp.toPx()))
                for (box in links.flatMap { (at) -> placed.boxes(at) }) {
                    val y = box.bottom - 2.dp.toPx()
                    val end = Offset(box.right, y)
                    drawLine(colors.ink, Offset(box.left, y), end, 2.dp.toPx(), pathEffect = dots)
                }
            },
        style = Voishy.type.body.copy(
            if (quiet) colors.soft else colors.ink,
            17.sp,
            lineHeight = 29.sp
        ),
        onTextLayout = { layout = it }
    )
}

private fun around(one: Rect, other: Rect) = Rect(
    minOf(one.left, other.left),
    minOf(one.top, other.top),
    maxOf(one.right, other.right),
    maxOf(one.bottom, other.bottom)
)

/** At a calm pace of 150 words in a minute. */
fun minutesToRead(words: Int): Int = (words + 149).div(150).coerceAtLeast(1)
