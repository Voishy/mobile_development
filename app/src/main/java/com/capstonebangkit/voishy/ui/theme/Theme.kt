package com.capstonebangkit.voishy.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.capstonebangkit.voishy.R

@Immutable
data class Colors(
    val background: Color,
    /** Text and buttons. */
    val ink: Color,
    /** Words that are not read yet. Only for large text. */
    val soft: Color,
    /** Behind a word that needs practice. */
    val mark: Color,
    /** Text on a button. */
    val onInk: Color
)

val LightColors = Colors(
    background = Color(0xFFC2E6FD),
    ink = Color(0xFF31489A),
    soft = Color(0xFF5A70B6),
    mark = Color(0xFFF7EEFC),
    onInk = Color(0xFFF7EEFC)
)

val DarkColors = Colors(
    background = Color(0xFF1F2F6B),
    ink = Color(0xFFC2E6FD),
    soft = Color(0xFF8FA5DE),
    mark = Color(0xFF31489A),
    onInk = Color(0xFF1F2F6B)
)

@OptIn(ExperimentalTextApi::class)
private fun rubik(weight: FontWeight) = Font(
    R.font.rubik,
    weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight))
)

internal val Rubik =
    FontFamily(rubik(FontWeight.Normal), rubik(FontWeight.Medium), rubik(FontWeight.Bold))

private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Rubik, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

@Immutable
data class Type(
    val score: TextStyle = style(70, 74, FontWeight.Bold),
    /** The sentence to read. */
    val big: TextStyle = style(34, 44, FontWeight.Bold),
    val title: TextStyle = style(28, 33, FontWeight.Bold),
    val strong: TextStyle = style(17, 25, FontWeight.Bold),
    val body: TextStyle = style(17, 25),
    val small: TextStyle = style(14, 20)
)

private val LocalColors = staticCompositionLocalOf { LightColors }
private val LocalType = staticCompositionLocalOf { Type() }

object Voishy {
    val colors: Colors
        @Composable @ReadOnlyComposable
        get() = LocalColors.current
    val type: Type
        @Composable @ReadOnlyComposable
        get() = LocalType.current
}

/** Material parts, such as dialogs and text fields, get the same few colours. */
internal fun Colors.material() = lightColorScheme(
    primary = ink,
    onPrimary = onInk,
    primaryContainer = mark,
    onPrimaryContainer = ink,
    secondary = ink,
    onSecondary = onInk,
    secondaryContainer = mark,
    onSecondaryContainer = ink,
    background = background,
    onBackground = ink,
    surface = background,
    onSurface = ink,
    onSurfaceVariant = ink,
    surfaceContainerLowest = mark,
    surfaceContainerLow = mark,
    surfaceContainer = mark,
    surfaceContainerHigh = mark,
    surfaceContainerHighest = mark,
    outline = ink,
    outlineVariant = soft,
    error = ink,
    onError = onInk
)

internal val MaterialType = with(Typography()) {
    copy(
        displaySmall = displaySmall.copy(fontFamily = Rubik),
        headlineSmall = headlineSmall.copy(fontFamily = Rubik),
        titleLarge = titleLarge.copy(fontFamily = Rubik),
        titleMedium = titleMedium.copy(fontFamily = Rubik),
        bodyLarge = bodyLarge.copy(fontFamily = Rubik),
        bodyMedium = bodyMedium.copy(fontFamily = Rubik),
        bodySmall = bodySmall.copy(fontFamily = Rubik),
        labelLarge = labelLarge.copy(fontFamily = Rubik),
        labelMedium = labelMedium.copy(fontFamily = Rubik),
        labelSmall = labelSmall.copy(fontFamily = Rubik)
    )
}

@Composable
fun VoishyTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) DarkColors else LightColors
    MaterialTheme(colorScheme = colors.material(), typography = MaterialType) {
        CompositionLocalProvider(
            LocalColors provides colors,
            LocalType provides Type(),
            LocalContentColor provides colors.ink,
            LocalTextStyle provides Type().body,
            content = content
        )
    }
}
