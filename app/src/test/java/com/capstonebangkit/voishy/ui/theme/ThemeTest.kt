package com.capstonebangkit.voishy.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTest {
    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }

    @Test
    fun `text can be read in both modes`() {
        for (colors in listOf(LightColors, DarkColors)) {
            with(colors) {
                for (ground in listOf(snow, mist, sky, mark)) {
                    assertTrue("$ground", contrast(ink, ground) >= 4.5f)
                }
                for (ground in listOf(snow, mist)) {
                    assertTrue("$ground", contrast(soft, ground) >= 4.5f)
                }
                assertTrue(contrast(onSun, sun) >= 4.5f)
            }
        }
    }

    @Test
    fun `material parts use the same colours and font`() {
        for (colors in listOf(LightColors, DarkColors)) {
            val scheme = colors.material()
            assertEquals(colors.ink, scheme.error) // never red
            assertEquals(colors.mist, scheme.surfaceContainerHigh) // dialogs
            assertEquals(colors.mist, scheme.surfaceContainerHighest) // text fields
        }
        with(MaterialType) {
            val used =
                listOf(
                    displaySmall,
                    headlineSmall,
                    titleLarge,
                    titleMedium,
                    bodyLarge,
                    bodyMedium
                ) +
                    listOf(bodySmall, labelLarge, labelMedium, labelSmall)
            assertEquals(setOf(Rubik), used.map { it.fontFamily }.toSet())
        }
    }
}
