package com.capstonebangkit.voishy.ui.screen.voice

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.MainButton
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.components.SecondButton
import com.capstonebangkit.voishy.components.SentenceText
import com.capstonebangkit.voishy.text.findWords
import com.capstonebangkit.voishy.ui.theme.Voishy
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay

/** [loudness] has values from 0 to 1, the newest last. */
data class RecordState(
    val sentence: String,
    val number: Int,
    val of: Int,
    val loudness: List<Float> = emptyList(),
    val scoring: Boolean = false
)

@Composable
fun RecordScreen(state: RecordState, onDone: () -> Unit, onCancel: () -> Unit) {
    var read by rememberSaveable(state.sentence) { mutableIntStateOf(0) }
    LaunchedEffect(state.sentence, state.scoring) {
        if (!state.scoring) guide(findWords(state.sentence).size, read) { read = it }
    }
    Page(
        header = {
            if (state.of > 1) {
                Text(stringResource(R.string.practice_of, state.number, state.of))
            }
        },
        footer = {
            if (state.scoring) {
                Text(
                    stringResource(R.string.scoring),
                    Modifier.padding(vertical = 14.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                )
            } else {
                MainButton(stringResource(R.string.done), onClick = onDone)
            }
            SecondButton(stringResource(R.string.cancel), onCancel)
        },
        below = { if (!state.scoring) Loudness(state.loudness) }
    ) { SentenceText(state.sentence, read = read) }
}

/** Shows a steady pace for reading. It does not listen. */
internal suspend fun guide(words: Int, from: Int = 0, onRead: (Int) -> Unit) {
    if (currentCoroutineContext()[MotionDurationScale]?.scaleFactor == 0f) return onRead(words)
    for (read in from + 1..words) {
        delay(450)
        onRead(read)
    }
}

private const val BARS = 19

@Composable
private fun Loudness(values: List<Float>) {
    val colors = Voishy.colors
    Canvas(Modifier.fillMaxWidth().height(60.dp).padding(bottom = 16.dp)) {
        val shown = values.takeLast(BARS)
        val width = 5.dp.toPx()
        val step = (size.width - width) / (BARS - 1)
        for (bar in 0 until BARS) {
            val value = shown.getOrNull(bar)
            val half = (value ?: 0f) * (size.height - width) / 2
            val x = width / 2 + bar * step
            drawLine(
                if (value == null) colors.soft else colors.ink,
                Offset(x, center.y - half),
                Offset(x, center.y + half),
                if (value == null) width / 2 else width,
                StrokeCap.Round
            )
        }
    }
}
