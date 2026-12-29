package com.capstonebangkit.voishy.ui.screen.films

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import com.capstonebangkit.voishy.ui.theme.VoishyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class StarsTest {
    @get:Rule
    val compose = createComposeRule()

    private var value by mutableStateOf<Int?>(null)

    private fun show() = compose.setContent {
        VoishyTheme { Stars(value, onChange = { value = it }) }
    }

    private fun tapFourth() {
        compose.onNodeWithContentDescription("Bintang")
            .performTouchInput { click(Offset(width * 0.7f, height / 2f)) }
        compose.waitForIdle()
    }

    @Test
    fun `a tap gives a whole star, then a half, then none`() {
        show()
        tapFourth()
        assertEquals(8, value)
        tapFourth()
        assertEquals(7, value)
        tapFourth()
        assertEquals(null, value)
    }

    @Test
    fun `talkback hears and changes the stars`() {
        value = 7
        show()
        val stars = compose.onNodeWithContentDescription("Bintang")
        stars.assert(state("3,5 dari 5 bintang"))
        stars.performSemanticsAction(SemanticsActions.SetProgress) { it(8f) }
        stars.assert(state("4 dari 5 bintang"))
        stars.performSemanticsAction(SemanticsActions.SetProgress) { it(0f) }
        stars.assert(state("Belum ada bintang"))
    }

    private fun state(text: String) =
        SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, text)
}
