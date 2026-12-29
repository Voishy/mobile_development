package com.capstonebangkit.voishy.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.ui.theme.Voishy

private val Edge = 24.dp

/**
 * The [header] on top, the content in the middle, [below] under it and the buttons of [footer] always in view.
 * [scene] and [side] are pictures over the whole width: [scene] at the very top, [side] above the
 * footer. On a phone on its side, [side] and [footer] are in a second column.
 * Text is at most [widest] wide.
 */
@Composable
fun Page(
    header: @Composable ColumnScope.() -> Unit = {},
    side: (@Composable () -> Unit)? = null,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    below: @Composable ColumnScope.() -> Unit = {},
    centred: Boolean = true,
    scene: (@Composable () -> Unit)? = null,
    widest: Dp = 640.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val inside = if (scene == null) {
        WindowInsets.safeDrawing
    } else {
        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    }
    Row(Modifier.fillMaxSize().windowInsetsPadding(inside)) {
        val columns = twoColumns() && (side != null || footer != null)
        Column(Modifier.weight(1.3f), horizontalAlignment = Alignment.CenterHorizontally) {
            BoxWithConstraints(Modifier.weight(1f)) {
                val scroll = rememberScrollState()
                Column(
                    Modifier.fillMaxWidth().verticalScroll(scroll)
                        .heightIn(min = maxHeight),
                    verticalArrangement =
                        if (centred) Arrangement.SpaceBetween else Arrangement.Top,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    scene?.invoke()
                    Part(Modifier.padding(top = 16.dp), widest = widest, content = header)
                    Part(Modifier.padding(vertical = 20.dp), widest = widest, content = content)
                    Part(content = below)
                    if (!columns) side?.invoke()
                }
                if (scene != null) {
                    // Scrolled content does not run under the clock.
                    val snow = Voishy.colors.snow
                    Spacer(
                        Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.safeDrawing)
                            .drawBehind { if (scroll.value > 0) drawRect(snow) }
                    )
                }
            }
            if (!columns && footer != null) Footer(footer)
        }
        if (columns) {
            Column(Modifier.weight(1f)) {
                Box(Modifier.weight(1f).fillMaxWidth(), Alignment.BottomCenter) { side?.invoke() }
                footer?.let { Footer(it) }
            }
        }
    }
}

/** Lines are not longer than the eye can follow. */
@Composable
fun Part(
    modifier: Modifier = Modifier,
    space: Dp = 0.dp,
    widest: Dp = 640.dp,
    content: @Composable ColumnScope.() -> Unit
) = Column(
    modifier.widthIn(max = widest + Edge * 2).fillMaxWidth().padding(horizontal = Edge),
    Arrangement.spacedBy(space),
    content = content
)

@Composable
private fun Footer(content: @Composable ColumnScope.() -> Unit) =
    Part(Modifier.padding(vertical = 16.dp), 8.dp, content = content)

internal val ButtonShape = RoundedCornerShape(16.dp)
private val ButtonPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)

@Composable
fun MainButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    @DrawableRes icon: Int? = null,
    onClick: () -> Unit
) = Button(
    onClick,
    modifier.fillMaxWidth().heightIn(min = 56.dp),
    enabled,
    ButtonShape,
    contentPadding = ButtonPadding
) { Label(text, icon) }

@Composable
fun SecondButton(
    text: String,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    onClick: () -> Unit
) = FilledTonalButton(
    onClick,
    modifier.heightIn(min = 56.dp),
    shape = ButtonShape,
    contentPadding = ButtonPadding
) { Label(text, icon) }

/** For leaving without doing anything. */
@Composable
fun QuietButton(text: String, onClick: () -> Unit) = TextButton(
    onClick,
    Modifier.fillMaxWidth().heightIn(min = 48.dp),
    shape = ButtonShape
) { Label(text) }

@Composable
internal fun Label(text: String, @DrawableRes icon: Int? = null) {
    icon?.let { Icon(painterResource(it), null, Modifier.padding(end = 8.dp).size(22.dp)) }
    Text(text, style = Voishy.type.body.copy(fontWeight = FontWeight.Medium))
}
