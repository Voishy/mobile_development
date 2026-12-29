package com.capstonebangkit.voishy.ui.screen.voice

import android.animation.ValueAnimator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.ui.theme.VoishyTheme
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter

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
    @Config(qualifiers = "in-rID-w740dp-h360dp-land", fontScale = 2f)
    fun `the sentence can be read in landscape and large text`() {
        compose.setContent {
            VoishyTheme { RecordScreen(RecordState("I think so", 1, 5), { emptyList() }, {}, {}) }
        }
        val sentence = compose.onNodeWithText("I think so").getUnclippedBoundsInRoot()
        val done = compose.onNodeWithText("Selesai").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertTrue("$sentence $done", sentence.top >= 0.dp && sentence.bottom <= done.top)
    }

    @Test
    fun `says that the score is being made`() {
        compose.setContent {
            VoishyTheme {
                RecordScreen(
                    RecordState("I think so", number = 1, of = 5, step = Step.Scoring),
                    loudness = { emptyList() },
                    onDone = {},
                    onCancel = {}
                )
            }
        }
        compose.onNodeWithText("Latihan 1 dari 5").assertIsDisplayed()
        compose.onNodeWithText("Sedang menilai…").assertIsDisplayed()
        compose.onNodeWithText("Selesai").assertDoesNotExist()
    }

    @Test
    fun `cannot be finished before the microphone is open`() {
        compose.setContent {
            VoishyTheme {
                RecordScreen(
                    RecordState("I think so", 1, 5, Step.Waiting),
                    { emptyList() },
                    {},
                    {}
                )
            }
        }
        compose.onNodeWithText("Selesai").assertIsNotEnabled()
        compose.onNodeWithText("Batal").assertIsEnabled()
    }

    @Test
    @Config(qualifiers = "in-rID-w740dp-h360dp-land")
    fun `on its side the sentence stands beside the button`() {
        compose.setContent {
            VoishyTheme { RecordScreen(RecordState("I think so", 1, 5), { emptyList() }, {}, {}) }
        }
        val sentence = compose.onNodeWithText("I think so").assertIsDisplayed()
        val done = compose.onNodeWithText("Selesai").assertIsDisplayed()
        val end = sentence.getUnclippedBoundsInRoot().right
        assertTrue(end <= done.getUnclippedBoundsInRoot().left)
    }

    /** Draws a silent and a loud voice. True if they look the same. */
    private fun looksStill(scale: Float): Boolean {
        val set = ClassParameter.from(Float::class.java, scale)
        ReflectionHelpers.callStaticMethod<Any>(ValueAnimator::class.java, "setDurationScale", set)
        var loudness by mutableStateOf(List(12) { 0f })
        compose.setContent {
            VoishyTheme { RecordScreen(RecordState("I", 1, 1), { loudness }, {}, {}) }
        }
        compose.mainClock.advanceTimeBy(2000)
        fun picture() = compose.onRoot().captureToImage().toPixelMap().buffer
        val silent = picture()
        loudness = List(12) { .9f }
        compose.waitForIdle()
        return silent.contentEquals(picture())
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `the voice draws hills`() = assertFalse(looksStill(scale = 1f))

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `without animations the hills stay still`() = assertTrue(looksStill(scale = 0f))
}
