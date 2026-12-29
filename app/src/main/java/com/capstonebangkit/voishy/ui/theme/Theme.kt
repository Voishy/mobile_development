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
    /** Background, and text on a main button. */
    val snow: Color,
    /** Text and main buttons. */
    val ink: Color,
    /** Small text, and words that are not read yet. */
    val soft: Color,
    /** Cards and second buttons. */
    val mist: Color,
    val sky: Color,
    /** Behind a word that needs practice. */
    val mark: Color,
    /** The mountains from the back to the front, the water and its waves. Never behind text. */
    val far: Color,
    val middle: Color,
    val near: Color,
    val water: Color,
    val wave: Color,
    /** The sun and what needs practice. Text on it is [onSun]. */
    val sun: Color = Color(0xFFF6C453),
    val onSun: Color = Color(0xFF1F2F6B)
)

val LightColors = Colors(
    snow = Color(0xFFFBF8FE),
    ink = Color(0xFF31489A),
    soft = Color(0xFF4C61A8),
    mist = Color(0xFFE3EEFA),
    sky = Color(0xFFC2E6FD),
    mark = Color(0xFFFCE9B9),
    far = Color(0xFF8FB4E3),
    middle = Color(0xFF5A70B6),
    near = Color(0xFF31489A),
    water = Color(0xFFA6D3F5),
    wave = Color(0xFFFBF8FE)
)

val DarkColors = Colors(
    snow = Color(0xFF17234F),
    ink = Color(0xFFDCEFFD),
    soft = Color(0xFFA9BCEB),
    mist = Color(0xFF22316E),
    sky = Color(0xFF2B3F88),
    mark = Color(0xFF5A4A1E),
    far = Color(0xFF4A62B4),
    middle = Color(0xFF33498F),
    near = Color(0xFF0F1838),
    water = Color(0xFF22316E),
    wave = Color(0xFF4A62B4)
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
    val score: TextStyle = style(96, 96, FontWeight.Bold),
    /** The sentence while recording. */
    val huge: TextStyle = style(42, 52, FontWeight.Bold),
    /** Other sentences. */
    val big: TextStyle = style(31, 40, FontWeight.Bold),
    val title: TextStyle = style(30, 35, FontWeight.Bold),
    val strong: TextStyle = style(16, 24, FontWeight.Bold),
    val body: TextStyle = style(16, 24),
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
    onPrimary = snow,
    primaryContainer = mist,
    onPrimaryContainer = ink,
    secondary = ink,
    onSecondary = snow,
    secondaryContainer = mist,
    onSecondaryContainer = ink,
    background = snow,
    onBackground = ink,
    surface = snow,
    onSurface = ink,
    onSurfaceVariant = ink,
    surfaceContainerLowest = mist,
    surfaceContainerLow = mist,
    surfaceContainer = mist,
    surfaceContainerHigh = mist,
    surfaceContainerHighest = mist,
    outline = ink,
    outlineVariant = soft,
    error = ink,
    onError = snow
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
