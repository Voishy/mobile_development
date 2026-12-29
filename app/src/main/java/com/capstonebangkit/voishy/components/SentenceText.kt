package com.capstonebangkit.voishy.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.text.findWords
import com.capstonebangkit.voishy.ui.theme.Voishy

/**
 * A sentence in large letters. [read] is how many words are filled with colour, null for all.
 * The words at [marked] need practice: they get a light background and a line below.
 * A tap on a word gives its number to [onWord]. TalkBack reads the text in [language].
 * A sentence of more than six lines gets smaller than [style], but not below 28 sp.
 */
@Composable
fun SentenceText(
    text: String,
    modifier: Modifier = Modifier,
    read: Int? = null,
    marked: List<IntRange> = emptyList(),
    language: String = "en",
    style: TextStyle = Voishy.type.big,
    onWord: ((number: Int) -> Unit)? = null
) = BoxWithConstraints(modifier) {
    val colors = Voishy.colors
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val filled = read?.let { findWords(text).getOrNull(it)?.start } ?: text.length
    val places = marked.map { it.first.coerceAtLeast(0)..it.last.coerceAtMost(text.lastIndex) }
        .filterNot { it.isEmpty() }
    val spoken = stringResource(
        R.string.to_practise,
        places.joinToString { text.substring(it) }
    )
    val measurer = rememberTextMeasurer()
    val fitting = remember(text, style, constraints, LocalDensity.current) {
        val width = Constraints(maxWidth = constraints.maxWidth)
        generateSequence(style.fontSize.value) { it - 2 }.takeWhile { it > 28 }
            .map { style.copy(fontSize = it.sp, lineHeight = (it * 1.27f).sp) }
            .firstOrNull {
                val lines = measurer.measure(text, it, constraints = width).multiParagraph
                lines.lineCount <= 6 && lines.minIntrinsicWidth <= width.maxWidth
            } ?: style.copy(fontSize = 28.sp, lineHeight = 36.sp)
    }
    BasicText(
        text = buildAnnotatedString {
            append(text)
            addStyle(SpanStyle(localeList = LocaleList(language)), 0, text.length)
            addStyle(SpanStyle(color = colors.soft), filled, text.length)
            if (onWord != null) {
                findWords(text).forEachIndexed { number, word ->
                    val open = LinkAnnotation.Clickable("$number") { onWord(number) }
                    addLink(open, word.start, word.end)
                }
            }
        },
        style = fitting.copy(color = colors.ink),
        onTextLayout = { layout = it },
        modifier = Modifier
            .semantics { if (places.isNotEmpty()) stateDescription = spoken }
            .drawBehind {
                val placed = layout ?: return@drawBehind
                for (box in places.flatMap { placed.boxes(it) }) {
                    val wide = Rect(
                        box.left - 5.dp.toPx(),
                        box.top + 2.dp.toPx(),
                        box.right + 5.dp.toPx(),
                        box.bottom + 2.dp.toPx()
                    )
                    val shape = Path().apply {
                        addRoundRect(RoundRect(wide, CornerRadius(10.dp.toPx())))
                    }
                    drawPath(shape, colors.mark)
                    clipPath(shape) {
                        val line = 4.dp.toPx()
                        drawRect(
                            colors.sun,
                            Offset(wide.left, wide.bottom - line),
                            Size(wide.width, line)
                        )
                    }
                }
            }
    )
}

/** One box for each line that the letters are on. */
internal fun TextLayoutResult.boxes(letters: IntRange): List<Rect> =
    letters.groupBy(::getLineForOffset).values.map {
        val first = getBoundingBox(it.first())
        val last = getBoundingBox(it.last())
        Rect(first.left, first.top, last.right, last.bottom)
    }
