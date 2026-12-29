package com.capstonebangkit.voishy.ui.screen.voice

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.capstonebangkit.voishy.ui.theme.VoishyTheme
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private class Scale(override val scaleFactor: Float) : MotionDurationScale

@RunWith(RobolectricTestRunner::class)
class RecordScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private fun pace(scale: Float): () -> Int {
        var read by mutableIntStateOf(0)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            LaunchedEffect(Unit) { withContext(Scale(scale)) { guide(words = 4) { read = it } } }
        }
        return { read }
    }

    @Test
    fun `fills one word after the other`() {
        val read = pace(scale = 1f)
        compose.mainClock.advanceTimeBy(1000)
        assertEquals(2, read())
        compose.mainClock.advanceTimeBy(1000)
        assertEquals(4, read())
    }

    @Test
    fun `without animations the whole sentence has one colour`() {
        val read = pace(scale = 0f)
        compose.mainClock.advanceTimeBy(100)
        assertEquals(4, read())
    }

    @Test
    fun `says that the score is being made`() {
        compose.setContent {
            VoishyTheme {
                RecordScreen(
                    RecordState("I think so", number = 1, of = 5, scoring = true),
                    onDone = {},
                    onCancel = {}
                )
            }
        }
        compose.onNodeWithText("Latihan 1 dari 5").assertIsDisplayed()
        compose.onNodeWithText("Sedang menilai…").assertIsDisplayed()
        compose.onNodeWithText("Selesai").assertDoesNotExist()
    }
}
