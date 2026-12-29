package com.capstonebangkit.voishy.components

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.text.findWords
import com.capstonebangkit.voishy.ui.theme.Voishy

/**
 * A sentence in large letters. [read] is how many words are filled with colour, null for all.
 * The words at [marked] need practice: they get a light background and a line below.
 * TalkBack reads the text in [language].
 */
@Composable
fun SentenceText(
    text: String,
    modifier: Modifier = Modifier,
    read: Int? = null,
    marked: List<IntRange> = emptyList(),
    language: String = "en"
) {
    val colors = Voishy.colors
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val filled = read?.let { findWords(text).getOrNull(it)?.start } ?: text.length
    val places = marked.map { it.first.coerceAtLeast(0)..it.last.coerceAtMost(text.lastIndex) }
        .filterNot { it.isEmpty() }
    val spoken = stringResource(
        R.string.to_practise,
        places.joinToString { text.substring(it) }
    )
    BasicText(
        text = buildAnnotatedString {
            append(text)
            addStyle(SpanStyle(localeList = LocaleList(language)), 0, text.length)
            addStyle(SpanStyle(color = colors.soft), filled, text.length)
        },
        style = Voishy.type.big.copy(color = colors.ink),
        onTextLayout = { layout = it },
        modifier = modifier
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
                            colors.ink,
                            Offset(wide.left, wide.bottom - line),
                            Size(wide.width, line)
                        )
                    }
                }
            }
    )
}

/** One box for each line that the letters are on. */
private fun TextLayoutResult.boxes(letters: IntRange): List<Rect> =
    letters.groupBy(::getLineForOffset).values.map {
        val first = getBoundingBox(it.first())
        val last = getBoundingBox(it.last())
        Rect(first.left, first.top, last.right, last.bottom)
    }
