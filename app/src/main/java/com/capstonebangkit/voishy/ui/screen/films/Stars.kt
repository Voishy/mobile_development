package com.capstonebangkit.voishy.ui.screen.films

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.language
import com.capstonebangkit.voishy.ui.theme.Voishy
import java.text.NumberFormat
import kotlin.math.roundToInt

private const val STAR =
    "M15 2l4 8.5 9.3 1.2-6.8 6.4 1.7 9.2L15 22.8 6.8 27.3l1.7-9.2L1.7 11.7 11 10.5Z"
private const val STAR_SIZE = 30f

/**
 * [value] counts half stars from 1 to 10, null for none. A tap on a star gives the whole star,
 * a second one the half, a third one none.
 */
@Composable
fun Stars(value: Int?, onChange: ((Int?) -> Unit)? = null) {
    val ink = Voishy.colors.ink
    val star = remember { PathParser().parsePathString(STAR).toPath() }
    val name = stringResource(R.string.stars)
    val state = if (value == null) {
        stringResource(R.string.no_stars)
    } else {
        stringResource(R.string.of_five, NumberFormat.getInstance(language()).format(value / 2.0))
    }
    val now by rememberUpdatedState(value)
    val change by rememberUpdatedState(onChange)
    val canChange = onChange != null
    Canvas(
        Modifier
            .size(if (canChange) 240.dp else 150.dp, if (canChange) 48.dp else 30.dp)
            .semantics {
                contentDescription = name
                stateDescription = state
                if (canChange) {
                    progressBarRangeInfo = ProgressBarRangeInfo((now ?: 0).toFloat(), 0f..10f, 9)
                    setProgress { wanted ->
                        change?.invoke(wanted.roundToInt().coerceIn(0, 10).takeIf { it > 0 })
                        true
                    }
                }
            }
            .pointerInput(canChange) {
                if (!canChange) return@pointerInput
                detectTapGestures { place ->
                    val whole = ((place.x / size.width * 5).toInt() + 1).coerceIn(1, 5) * 2
                    change?.invoke(
                        when (now) {
                            whole -> whole - 1
                            whole - 1 -> null
                            else -> whole
                        }
                    )
                }
            }
    ) {
        val cell = size.width / 5
        val edge = 30.dp.toPx()
        for (number in 0 until 5) {
            translate(number * cell + (cell - edge) / 2, (size.height - edge) / 2) {
                scale(edge / STAR_SIZE, pivot = Offset.Zero) {
                    val filled = ((value ?: 0) - number * 2).coerceIn(0, 2) / 2f
                    clipRect(right = STAR_SIZE * filled) { drawPath(star, ink) }
                    drawPath(star, ink, style = Stroke(1.8f, join = StrokeJoin.Round))
                }
            }
        }
    }
}
