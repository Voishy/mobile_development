package com.capstonebangkit.voishy.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.ui.theme.Colors
import com.capstonebangkit.voishy.ui.theme.Voishy
import kotlin.math.min

private val FAR = listOf(.50f, .72f, .58f, .84f, .60f, .74f, .52f)
private val MIDDLE = listOf(.42f, .50f, .76f, .47f, .42f, .64f, .84f)
private val NEAR = listOf(.47f, .28f, .14f, .22f, .16f, .28f, .44f)

/** A fjord at the bottom, [ground] high. Above it is only sky, so that text can stand there. */
@Composable
fun Landscape(ground: Dp, modifier: Modifier = Modifier) {
    val colors = Voishy.colors
    Canvas(modifier) {
        drawRect(colors.sky)
        // Room for the sun, also in a low window.
        val high = min(ground.toPx(), size.height / 1.2f)
        val shore = size.height - high * .22f
        val top = size.height - high
        drawCircle(colors.sun, high * .17f, Offset(size.width * .82f, top - high * .02f))
        for ((heights, color) in listOf(
            FAR to colors.far,
            MIDDLE to colors.middle,
            NEAR to colors.near
        )) {
            drawPath(ridge(heights, shore, shore - top), color)
        }
        for ((x, y) in listOf(.06f to .24f, .12f to .16f, .93f to .24f, .86f to .14f)) {
            fir(Offset(size.width * x, shore - high * y), high * .2f, colors)
        }
        house(Offset(size.width * .52f, shore - high * .15f), high / 170, colors)
        water(shore, colors)
    }
}

private fun DrawScope.ridge(heights: List<Float>, shore: Float, high: Float) = Path().apply {
    val step = size.width / heights.lastIndex
    moveTo(0f, shore)
    lineTo(0f, shore - heights[0] * high)
    for (index in 1..heights.lastIndex) {
        val middle = step * (index - .5f)
        val y = shore - heights[index] * high
        cubicTo(middle, shore - heights[index - 1] * high, middle, y, step * index, y)
    }
    lineTo(size.width, shore)
    close()
}

private fun DrawScope.fir(foot: Offset, high: Float, colors: Colors) {
    val color = if (colors.near == colors.ink) colors.onSun else colors.near
    val tree = Path().apply {
        moveTo(foot.x, foot.y - high)
        lineTo(foot.x + high * .3f, foot.y - high * .15f)
        lineTo(foot.x - high * .3f, foot.y - high * .15f)
        close()
    }
    drawPath(tree, color)
    drawLine(color, foot.copy(y = foot.y - high * .2f), foot, high * .07f)
}

private fun DrawScope.house(place: Offset, scale: Float, colors: Colors) =
    translate(place.x, place.y) {
        scale(scale, Offset.Zero) {
            val wall = Path().apply {
                moveTo(0f, 0f)
                lineTo(13f, -11f)
                lineTo(26f, 0f)
                lineTo(26f, 13f)
                lineTo(0f, 13f)
                close()
            }
            val roof = Path().apply {
                moveTo(-3f, 1f)
                lineTo(13f, -13f)
                lineTo(29f, 1f)
            }
            drawPath(wall, Color(0xFFFBF8FE))
            drawPath(
                roof,
                colors.onSun,
                style = Stroke(3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawRect(colors.sun, Offset(10f, 4f), Size(6f, 9f))
        }
    }
