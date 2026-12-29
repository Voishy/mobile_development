package com.capstonebangkit.voishy.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class Window {
    /** One column, with the tabs at the bottom. In all others they are at the side. */
    NARROW,

    /** A phone on its side: two columns. */
    LOW,
    MEDIUM,

    /** Room for a second column on the first page. */
    WIDE
}

fun windowOf(width: Dp, height: Dp) = when {
    height < 480.dp && width >= 480.dp -> Window.LOW
    width < 600.dp -> Window.NARROW
    width < 840.dp -> Window.MEDIUM
    else -> Window.WIDE
}

@Composable
fun window(): Window {
    val size = LocalWindowInfo.current.containerSize
    return with(LocalDensity.current) { windowOf(size.width.toDp(), size.height.toDp()) }
}

/** Large text has no room beside other things. */
@Composable
fun largeText() = LocalDensity.current.fontScale >= 1.5f

@Composable
fun twoColumns() = window() == Window.LOW && !largeText()
