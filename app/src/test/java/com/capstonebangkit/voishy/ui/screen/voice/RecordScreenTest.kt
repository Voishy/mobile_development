package com.capstonebangkit.voishy.ui.screen.voice

import android.animation.ValueAnimator
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.data.ReadSentence
import com.capstonebangkit.voishy.ui.theme.Voishy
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

    private fun record(passage: List<ReadSentence>, number: Int) = compose.setContent {
        val state = RecordState(passage[number - 1].text, number, passage.size, passage = passage)
        VoishyTheme { RecordScreen(state, { emptyList() }, {}, {}) }
    }

    @Test
    fun `says that it records, and no longer while it scores`() {
        var step by mutableStateOf<Step>(Step.Recording)
        compose.setContent {
            VoishyTheme {
                RecordScreen(RecordState("I came.", 1, 1, step), { emptyList() }, {}, {})
            }
        }
        compose.onNodeWithText("Merekam").assertIsDisplayed()
        step = Step.Scoring
        compose.onNodeWithText("Merekam").assertDoesNotExist()
    }

    @Test
    fun `a sentence of an article stays in its text`() {
        record(listOf(ReadSentence("I came.", 7.0), ReadSentence("I saw.", null)), 2)
        compose.onNodeWithText("I came. I saw.").assertIsDisplayed().assert(
            SemanticsMatcher.expectValue(
                SemanticsProperties.StateDescription,
                "Kalimat terpilih: I saw."
            )
        )
    }

    @Test
    @Config(qualifiers = "in-rID-w740dp-h360dp-land", fontScale = 2f)
    fun `the last sentence of a long article is in view`() {
        record(List(30) { ReadSentence("This is sentence $it.", null, paragraph = it) }, 30)
        compose.onNodeWithText("This is sentence 29.").assertIsDisplayed()
        compose.onNodeWithText("This is sentence 0.").assertIsNotDisplayed()
    }

    /** Where the last sentence of a long paragraph and the button end up. */
    private fun assertAboveButton() {
        val last = "Thank you for uniting in this momentous occasion, where possibi" +
            "lities become realities and visions transform into achievements."
        record(
            List(20) {
                ReadSentence("This is sentence $it.", null)
            } + ReadSentence(last, null),
            21
        )
        val text = compose.onNodeWithText(last, substring = true)
        val layouts = mutableListOf<TextLayoutResult>()
        text.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        val shown = layouts.single()
        val line = shown.getLineForOffset(shown.layoutInput.text.length - 1)
        val top = text.fetchSemanticsNode().positionInRoot.y
        val first = shown.getLineForOffset(shown.layoutInput.text.indexOf(last))
        val button = compose.onNodeWithText("Selesai").fetchSemanticsNode().positionInRoot.y
        assertTrue(
            "${top + shown.getLineBottom(line)} $button",
            top + shown.getLineBottom(line) <= button
        )
        assertTrue("${top + shown.getLineTop(first)}", top + shown.getLineTop(first) >= 0)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `a sentence deep in a paragraph is above the button`() = assertAboveButton()

    @Test
    @Config(qualifiers = "in-rID-w740dp-h360dp-land", fontScale = 2f)
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `a sentence deep in a paragraph is above the button in large text`() = assertAboveButton()

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `the sentence has its colour in the text`() {
        var mark = 0
        compose.setContent {
            val state =
                RecordState(
                    "I saw.",
                    2,
                    2,
                    passage = listOf("I came.", "I saw.").map {
                        ReadSentence(it, null)
                    }
                )
            VoishyTheme {
                mark = Voishy.colors.mark.toArgb()
                RecordScreen(state, { emptyList() }, {}, {})
            }
        }
        val pixels = compose.onNodeWithText("I came. I saw.").captureToImage().toPixelMap()
        val row = List(pixels.width) { pixels[it, pixels.height / 4].toArgb() }
        assertTrue(mark in row)
        assertTrue(row.indexOf(mark) > 20)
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
    private fun looksStill(scale: Float, passage: List<ReadSentence> = emptyList()): Boolean {
        val set = ClassParameter.from(Float::class.java, scale)
        ReflectionHelpers.callStaticMethod<Any>(ValueAnimator::class.java, "setDurationScale", set)
        var loudness by mutableStateOf(List(12) { 0f })
        compose.setContent {
            val state = RecordState("I", 1, 1, passage = passage)
            VoishyTheme { RecordScreen(state, { loudness }, {}, {}) }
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
    fun `a long article does not push the hills away`() =
        assertFalse(looksStill(1f, List(30) { ReadSentence("I saw.", null, paragraph = it) }))

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun `without animations the hills stay still`() = assertTrue(looksStill(scale = 0f))
}
