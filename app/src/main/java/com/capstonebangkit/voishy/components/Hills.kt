package com.capstonebangkit.voishy.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.ui.theme.Colors
import com.capstonebangkit.voishy.ui.theme.Voishy

/** One hill above the water for each of [heights], from 0 to 1. The [marked] ones are yellow. */
@Composable
fun Hills(heights: List<Float>, modifier: Modifier = Modifier, marked: Set<Int> = emptySet()) =
    Hills(modifier, marked) { heights }

/** The same for [heights] that change often: only the drawing is made again. */
@Composable
fun Hills(modifier: Modifier, marked: Set<Int> = emptySet(), heights: () -> List<Float>) {
    val colors = Voishy.colors
    Canvas(modifier.clipToBounds()) {
        val now = heights()
        val shore = size.height - 16.dp.toPx()
        val step = size.width / now.size.coerceAtLeast(1)
        now.forEachIndexed { index, height ->
            drawPath(
                hill(step * (index + .5f), step * .95f, shore, shore * height.coerceIn(0f, 1f)),
                when {
                    index in marked -> colors.sun
                    index % 2 == 0 -> colors.soft
                    else -> colors.ink
                }
            )
        }
        water(shore, colors)
    }
}

/** A soft hill around [x] that stands on [ground]. */
internal fun hill(x: Float, half: Float, ground: Float, height: Float) = Path().apply {
    moveTo(x - half, ground)
    cubicTo(x - half * .45f, ground, x - half * .42f, ground - height, x, ground - height)
    cubicTo(x + half * .42f, ground - height, x + half * .45f, ground, x + half, ground)
    close()
}

internal fun DrawScope.water(shore: Float, colors: Colors) {
    drawRect(colors.water, Offset(0f, shore), Size(size.width, size.height - shore))
    val middle = (shore + size.height) / 2
    for ((from, to) in listOf(.1f to .3f, .55f to .8f)) {
        drawLine(
            colors.wave,
            Offset(size.width * from, middle),
            Offset(size.width * to, middle),
            2.5.dp.toPx(),
            StrokeCap.Round
        )
    }
}
