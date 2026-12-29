package com.capstonebangkit.voishy.ui.screen.voice

import android.animation.ValueAnimator
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.Hills
import com.capstonebangkit.voishy.components.MainButton
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.components.Passage
import com.capstonebangkit.voishy.components.QuietButton
import com.capstonebangkit.voishy.components.SentenceText
import com.capstonebangkit.voishy.data.ReadSentence
import com.capstonebangkit.voishy.text.findWords
import com.capstonebangkit.voishy.ui.theme.Voishy
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay

/** [number] starts at 1. A sentence of an article is shown in its [passage]. */
data class RecordState(
    val sentence: String,
    val number: Int,
    val of: Int,
    val step: Step = Step.Recording,
    val passage: List<ReadSentence> = emptyList()
)

/** [loudness] gives values from 0 to 1, the newest last. It is read only to draw them. */
@Composable
fun RecordScreen(
    state: RecordState,
    loudness: () -> List<Float>,
    onDone: () -> Unit,
    onCancel: () -> Unit
) {
    var read by rememberSaveable(state.sentence) { mutableIntStateOf(0) }
    LaunchedEffect(state.sentence, state.step) {
        if (state.step == Step.Recording) guide(findWords(state.sentence).size, read) { read = it }
    }
    Page(
        header = {
            if (state.of > 1) {
                LinearProgressIndicator(
                    { state.number / state.of.toFloat() },
                    // The text below says the same.
                    Modifier.fillMaxWidth().padding(bottom = 8.dp).clearAndSetSemantics {},
                    trackColor = Voishy.colors.mist,
                    drawStopIndicator = {}
                )
                Text(
                    stringResource(R.string.practice_of, state.number, state.of),
                    color = Voishy.colors.soft,
                    style = Voishy.type.small
                )
            }
        },
        footer = {
            // Below a long text nobody would see it.
            if (state.passage.isNotEmpty()) Loudness(loudness, 48.dp)
            if (state.step == Step.Recording) Recording()
            if (state.step == Step.Scoring) {
                Text(
                    stringResource(R.string.scoring),
                    Modifier.padding(vertical = 14.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                )
            } else {
                MainButton(
                    stringResource(R.string.done),
                    enabled = state.step == Step.Recording,
                    onClick = onDone
                )
            }
            QuietButton(stringResource(R.string.cancel), onCancel)
        },
        side = if (state.passage.isEmpty()) ({ Loudness(loudness, 150.dp) }) else null
    ) {
        if (state.passage.isEmpty()) {
            SentenceText(state.sentence, read = read, style = Voishy.type.huge)
        } else {
            Passage(state.passage, emptyList(), active = state.number - 1)
        }
    }
}

/** Shows a steady pace for reading. It does not listen. */
internal suspend fun guide(words: Int, from: Int = 0, onRead: (Int) -> Unit) {
    if (currentCoroutineContext()[MotionDurationScale]?.scaleFactor == 0f) return onRead(words)
    for (read in from + 1..words) {
        delay(450)
        onRead(read)
    }
}

internal const val HILLS = 12

/** A blinking dot, because the moving hills alone are easy to miss. TalkBack does not speak it
 * by itself, or the microphone would record it. */
@Composable
private fun Recording() {
    val moves = ValueAnimator.areAnimatorsEnabled()
    val blink = rememberInfiniteTransition().animateFloat(
        1f,
        if (moves) .2f else 1f,
        infiniteRepeatable(tween(600), RepeatMode.Reverse)
    )
    val color = MaterialTheme.colorScheme.primary
    Row(
        Modifier.padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Canvas(Modifier.size(12.dp).graphicsLayer { alpha = blink.value }) { drawCircle(color) }
        Text(stringResource(R.string.recording_now), style = Voishy.type.small)
    }
}

@Composable
private fun Loudness(values: () -> List<Float>, height: Dp) {
    // Without animations nothing moves.
    val moves = ValueAnimator.areAnimatorsEnabled()
    Hills(Modifier.fillMaxWidth().height(height)) {
        val shown = if (moves) values().takeLast(HILLS) else emptyList()
        List(HILLS) { (shown.getOrNull(it) ?: 0f).coerceAtLeast(.04f) }
    }
}
