package com.capstonebangkit.voishy.components

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import com.capstonebangkit.voishy.ui.theme.Voishy
import com.capstonebangkit.voishy.ui.theme.VoishyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // measures real letters
class SentenceTextTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `talkback hears which words to practise`() {
        compose.setContent {
            VoishyTheme { SentenceText("I think so", marked = listOf(2 until 7)) }
        }
        compose.onNodeWithText("I think so").assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.StateDescription,
                "Perlu dilatih: think"
            )
        )
    }

    @Test
    fun `a place outside the text is left out`() {
        compose.setContent {
            VoishyTheme { SentenceText("I think so", marked = listOf(8 until 40, 50 until 60)) }
        }
        compose.onNodeWithText("I think so").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Perlu dilatih: so")
        )
    }

    @Test
    fun `a long sentence in large text can be scrolled and keeps its button`() {
        compose.setContent {
            val density = LocalDensity.current.density
            CompositionLocalProvider(LocalDensity provides Density(density, 2f)) {
                VoishyTheme {
                    Page(footer = { MainButton("Rekam", onClick = {}) }) {
                        SentenceText(List(30) { "wonderful" }.joinToString(" "))
                        Text("end")
                    }
                }
            }
        }
        compose.onNodeWithText("Rekam").assertIsDisplayed()
        compose.onNodeWithText("end").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Rekam").assertIsDisplayed()
    }

    private fun linesOf(text: String): Pair<Int, Float> {
        compose.setContent {
            VoishyTheme { SentenceText(text, style = Voishy.type.huge) }
        }
        val results = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(text)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        return results[0].lineCount to results[0].layoutInput.style.fontSize.value
    }

    @Test
    @Config(qualifiers = "w312dp-h740dp")
    fun `a short sentence keeps its size`() = assertEquals(42f, linesOf("I think so").second)

    @Test
    @Config(qualifiers = "w312dp-h740dp")
    fun `a sentence of many lines gets smaller, but not tiny`() {
        val (lines, size) = linesOf(List(16) { "wonderful" }.joinToString(" "))
        assertTrue("$lines $size", lines > 6 && size == 28f)
    }

    @Test
    @Config(qualifiers = "w312dp-h740dp")
    fun `a sentence shrinks until it has six lines`() {
        val (lines, size) = linesOf(
            "Could you please say that once again for all of the people who did not hear you"
        )
        assertTrue("$lines $size", lines <= 6 && size in 28f..40f)
    }
}
