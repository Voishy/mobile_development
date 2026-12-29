package com.capstonebangkit.voishy.ui.screen.films

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange
import androidx.compose.ui.test.SemanticsMatcher.Companion.keyIsDefined
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.capstonebangkit.voishy.ui.theme.VoishyTheme
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class EntryScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val today = LocalDate.of(2026, 12, 29)
    private var saved: Draft? = null
    private var saves = 0
    private var deleted = 0
    private var left = 0

    private fun show(review: String = "", saved: Boolean = true) = compose.setContent {
        Content(review, saved)
    }

    @Composable
    private fun Content(review: String, isSaved: Boolean) = VoishyTheme {
        EntryScreen(
            EntryState(
                "Arrival",
                "2016, Denis Villeneuve",
                Draft(today, 7, review),
                isSaved,
                today
            ),
            onSave = {
                saved = it
                saves++
            },
            onDelete = { deleted++ },
            onRead = {},
            onLeave = { left++ }
        )
    }

    private fun tap(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    private fun edit(review: String = "") {
        show(review)
        compose.onNodeWithText("Ubah catatan").performClick()
    }

    @Test
    fun `a film cannot be watched tomorrow`() {
        fun canChoose(day: LocalDate) = UntilToday(today)
            .isSelectableDate(day.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
        assertTrue(canChoose(today))
        assertFalse(canChoose(today.plusDays(1)))
        assertFalse(UntilToday(today).isSelectableYear(2027))
    }

    @Test
    fun `a review stops at 2,000 characters and keeps emoji whole`() {
        edit("a".repeat(1999))
        val field = compose.onNode(hasSetTextAction())
        field.performTextInput("😀")
        tap("Simpan")
        assertEquals(1999, saved!!.review.length)
    }

    @Test
    fun `asks before it deletes`() {
        edit()
        tap("Hapus catatan")
        assertEquals(0, deleted)
        compose.onNodeWithText("Hapus").performClick()
        assertEquals(1, deleted)
    }

    @Test
    fun `a review without words cannot be read aloud`() {
        show("😀")
        compose.onNodeWithText("Bacakan").assertIsNotEnabled()
    }

    @Test
    fun `the draft survives turning the phone`() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { Content("Good", false) }
        compose.onNode(hasSetTextAction()).performTextInput("Really ")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Really", substring = true).assertExists()
    }

    @Test
    fun `asks before it drops changes`() {
        show(saved = false)
        compose.onNode(hasSetTextAction()).performTextInput("Good")
        tap("Batal")
        assertEquals(0, left)
        compose.onNodeWithText("Buang").assertIsDisplayed().performClick()
        assertEquals(1, left)
    }

    @Test
    fun `a long paste keeps what fits and the old text`() {
        edit("The end")
        compose.onNode(hasSetTextAction()).performTextInput("b".repeat(3000))
        tap("Simpan")
        assertEquals("b".repeat(1993) + "The end", saved!!.review)
    }

    @Test
    fun `back asks before it drops changes`() {
        show(saved = false)
        compose.onNode(hasSetTextAction()).performTextInput("Good")
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.onNodeWithText("Buang").assertIsDisplayed()
        assertEquals(0, left)
    }

    @Test
    fun `two quick taps save and delete once`() {
        edit()
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        tap("Simpan")
        compose.onNodeWithText("Simpan").performClick()
        assertEquals(1, saves)
        compose.mainClock.autoAdvance = true
        tap("Hapus catatan")
        compose.onNodeWithText("Hapus").performClick()
        compose.onNodeWithText("Hapus").assertDoesNotExist()
    }

    @Test
    fun `the calendar refuses tomorrow`() {
        show(saved = false)
        tap("Ditonton 29 Desember 2026")
        compose.onNodeWithText("30 Desember 2026", substring = true).assertIsNotEnabled()
    }

    @Test
    @Config(qualifiers = "in-rID-w740dp-h360dp-land")
    fun `the calendar can be scrolled in landscape`() {
        show(saved = false)
        tap("Ditonton 29 Desember 2026")
        compose.onNodeWithText("28 Desember 2026", substring = true).assertIsNotDisplayed()
        compose.onNode(
            keyIsDefined(VerticalScrollAxisRange) and hasAnyAncestor(isDialog())
        ).performTouchInput { swipeUp() }
        compose.onNodeWithText("28 Desember 2026", substring = true).assertIsDisplayed()
    }
}
