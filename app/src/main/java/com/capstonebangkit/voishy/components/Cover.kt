package com.capstonebangkit.voishy.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.ui.theme.LightColors
import com.capstonebangkit.voishy.ui.theme.Voishy
import kotlin.math.ceil

private class Cloth(val ground: Color, val shape: Color, val accent: Color, val onAccent: Color)

private val Cloths = with(LightColors) {
    listOf(
        Cloth(sky, ink, sun, onSun),
        Cloth(ink, sky, mist, ink),
        Cloth(mist, soft, onSun, snow),
        Cloth(sun, ink, mist, ink),
        Cloth(onSun, far, sun, onSun)
    )
}

/** As many covers in a row as there is room for, but at least [least] unless the text is large. */
@Composable
fun <T> Covers(all: List<T>, least: Int, cover: @Composable (T) -> Unit) = BoxWithConstraints {
    val text = LocalDensity.current.fontScale
    val columns = (maxWidth / (230.dp * text.coerceAtLeast(1f))).toInt()
        .coerceIn(if (text > 1.3f) 1 else least, 3)
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        for (row in all.chunked(columns)) {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                row.forEach { Box(Modifier.weight(1f)) { cover(it) } }
                if (row.size < columns) Spacer(Modifier.weight((columns - row.size).toFloat()))
            }
        }
    }
}

/** No pictures of others: a pattern of our own that belongs to the [place] in the list. */
@Composable
fun Cover(title: String, detail: String, place: Int, onClick: () -> Unit) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick)
) {
    val cloth = Cloths[place % Cloths.size]
    Column(Modifier.clip(RoundedCornerShape(16.dp))) {
        Pattern(place, Modifier.fillMaxWidth().height(128.dp))
        Box(
            Modifier.fillMaxWidth().background(cloth.accent).heightIn(min = 72.dp).padding(12.dp),
            Alignment.CenterStart
        ) { Text(english(title), color = cloth.onAccent, style = Voishy.type.strong) }
    }
    Text(
        detail,
        Modifier.padding(vertical = 8.dp),
        color = Voishy.colors.soft,
        style = Voishy.type.small
    )
}

/** A Nordic print: leaves, half circles or quarter circles. The same [place] is always the same. */
@Composable
fun Pattern(place: Int, modifier: Modifier = Modifier) {
    val cloth = Cloths[place % Cloths.size]
    Canvas(modifier.clipToBounds()) {
        drawRect(cloth.ground)
        val unit = size.width / ceil(size.width / 56.dp.toPx())
        for (row in 0 until ceil(size.height / unit).toInt()) {
            for (column in 0 until ceil(size.width / unit).toInt()) {
                val color = if ((row * 2 + column) % 5 == 1) cloth.accent else cloth.shape
                val corner = Offset(column * unit, row * unit)
                when (place % 3) {
                    0 -> leaf(corner, unit, color, cloth.ground)
                    1 -> half(corner, unit, color, up = (row + column) % 2 == 0)
                    else -> quarter(corner, unit, color, turn = row * 3 + column)
                }
            }
        }
    }
}

private fun DrawScope.leaf(corner: Offset, unit: Float, color: Color, vein: Color) {
    val x = corner.x + unit / 2
    val top = corner.y + unit * .06f
    val end = corner.y + unit * .94f
    val shape = Path().apply {
        moveTo(x, top)
        cubicTo(x + unit * .42f, top + unit * .26f, x + unit * .42f, end - unit * .26f, x, end)
        cubicTo(x - unit * .42f, end - unit * .26f, x - unit * .42f, top + unit * .26f, x, top)
    }
    drawPath(shape, color)
    drawLine(vein, Offset(x, top + unit * .16f), Offset(x, end), 2.dp.toPx())
}

private fun DrawScope.half(corner: Offset, unit: Float, color: Color, up: Boolean) = drawArc(
    color,
    if (up) 180f else 0f,
    180f,
    useCenter = true,
    topLeft = corner + Offset(0f, if (up) unit / 2 else -unit / 2),
    size = Size(unit, unit)
)

private fun DrawScope.quarter(corner: Offset, unit: Float, color: Color, turn: Int) {
    val centre = listOf(0f to 0f, unit to 0f, unit to unit, 0f to unit)[turn % 4]
    drawArc(
        color,
        turn % 4 * 90f,
        90f,
        useCenter = true,
        topLeft = corner + Offset(centre.first - unit, centre.second - unit),
        size = Size(unit * 2, unit * 2)
    )
}
