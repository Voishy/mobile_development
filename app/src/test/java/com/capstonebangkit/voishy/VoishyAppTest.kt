package com.capstonebangkit.voishy

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.ui.theme.VoishyTheme
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class VoishyAppTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun open() {
        compose.setContent { VoishyTheme { VoishyApp() } }
        compose.onNodeWithText("Lewati").performClick()
        compose.waitForIdle()
    }

    private fun back() = compose.runOnUiThread {
        compose.activity.onBackPressedDispatcher.onBackPressed()
    }

    private fun tab(name: String) = compose.onAllNodesWithText(name).onLast()

    private fun rightEdge(name: String) = tab(name).getUnclippedBoundsInRoot().right

    @Test
    @Config(qualifiers = "in-rID-w360dp-h740dp", fontScale = 2f)
    fun `on a phone the tabs are at the bottom, also in large text`() {
        assertTrue(tab("Latihan").getUnclippedBoundsInRoot().top > 600.dp)
        assertTrue(rightEdge("Rapor") <= 360.dp)
        tab("Rapor").assertIsDisplayed().performClick()
        compose.onNodeWithText("Rapor Anda").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "in-rID-w740dp-h360dp-land", fontScale = 2f)
    fun `on its side the tabs are at the side and all in reach`() {
        assertTrue(rightEdge("Rapor") < 160.dp)
        tab("Rapor").performScrollTo().performClick()
        compose.onNodeWithText("Rapor Anda").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "in-rID-w1040dp-h760dp")
    fun `on a tablet the tabs are at the side, but not while recording`() {
        assertTrue(rightEdge("Rapor") < 120.dp)
        compose.onNodeWithText("Rekam").performClick()
        compose.onNodeWithText("Selesai").assertIsDisplayed()
        compose.onNodeWithText("Rapor").assertDoesNotExist()
    }

    @Test
    fun `a weak word opens a sentence with that word`() {
        compose.onNodeWithText("bread").performScrollTo().performClick()
        compose.onNodeWithText("She sells fresh bread near the river.").assertIsDisplayed()
    }

    @Test
    fun `a weak word of the report can be practised`() {
        tab("Rapor").performClick()
        compose.onNodeWithContentDescription("Latih bread").performScrollTo().performClick()
        compose.onNodeWithText("She sells fresh bread near the river.").assertIsDisplayed()
        back()
        compose.onNodeWithText("Rapor Anda").assertIsDisplayed()
    }

    @Test
    fun `back from a tab goes to practice`() {
        compose.onAllNodesWithText("Artikel").onLast().performClick()
        compose.onNodeWithText("Mau latihan apa?").assertDoesNotExist()
        back()
        compose.onNodeWithText("Mau latihan apa?").assertIsDisplayed()
        compose.onNodeWithText("Latihan").assertIsSelected()
    }

    @Test
    fun `back from an article goes to the list`() {
        compose.onAllNodesWithText("Artikel").onLast().performClick()
        compose.onNodeWithText("Asking for help").performClick()
        compose.onNodeWithText("Can you help me, please?").assertIsDisplayed()
        back()
        compose.onNodeWithText("Asking for help").assertIsDisplayed()
    }

    @Test
    fun `reading a sentence leads back to its article`() {
        compose.onAllNodesWithText("Artikel").onLast().performClick()
        compose.onNodeWithText("Asking for help").performClick()
        compose.onNodeWithText("Can you help me, please?").performClick()
        compose.onNodeWithText("Batal").performClick()
        compose.onNodeWithText("Can you help me, please?").performClick()
        compose.onNodeWithText("Selesai").performClick()
        compose.mainClock.advanceTimeBy(3000)
        compose.onNodeWithText("Hasil (beta)").assertIsDisplayed()
        back()
        compose.onNodeWithText("Can you help me, please?").assertIsDisplayed()
    }

    @Test
    fun `an entry opened while the film fades out can be left`() {
        compose.onAllNodesWithText("Film").onLast().performClick()
        compose.onNodeWithText("Arrival").performClick()
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        back()
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("Tambah catatan").performClick()
        compose.mainClock.autoAdvance = true
        compose.onNodeWithText("Simpan").performScrollTo().performClick()
        compose.onNodeWithText("Simpan").assertDoesNotExist()
        compose.onNodeWithText("Mau tonton apa?").assertIsDisplayed()
    }

    @Test
    fun `from a film to a new entry and back`() {
        compose.onAllNodesWithText("Film").onLast().performClick()
        compose.onNodeWithText("Arrival").performClick()
        compose.onNodeWithText("Tambah catatan").performClick()
        compose.onNodeWithText("Simpan").performScrollTo().performClick()
        compose.onNodeWithText("Tambah catatan").assertIsDisplayed()
    }

    @Test
    fun `a sentence is read, scored and followed by the next`() {
        compose.onNodeWithText("Rekam").performClick()
        compose.onNodeWithText("Latihan 1 dari 5").assertIsDisplayed()
        compose.onNodeWithText("Selesai").performClick()
        compose.mainClock.advanceTimeBy(3000)
        compose.onNodeWithText("Latih lagi: think").assertIsDisplayed()
        compose.onNodeWithText("Berikutnya").performClick()
        compose.onNodeWithText("Latihan 2 dari 5").assertIsDisplayed()
        back()
        compose.onNodeWithText("Mau latihan apa?").assertIsDisplayed()
    }

    @Test
    fun `two quick taps do no harm`() {
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Rekam").performClick()
        compose.mainClock.advanceTimeBy(50)
        compose.onNodeWithText("Rekam").performClick()
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithText("Batal").performClick()
        compose.mainClock.advanceTimeBy(50)
        compose.onNodeWithText("Batal").performClick()
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithText("Mau latihan apa?").assertIsDisplayed()
        compose.onNodeWithText("Batal").assertDoesNotExist()
    }

    @Test
    fun `a score that was given up does not appear`() {
        compose.onNodeWithText("Rekam").performClick()
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Selesai").performClick()
        compose.mainClock.advanceTimeBy(1200)
        compose.onNodeWithText("Batal").performClick()
        compose.mainClock.advanceTimeBy(3000)
        compose.onNodeWithText("Hasil (beta)").assertDoesNotExist()
        compose.onNodeWithText("Mau latihan apa?").assertIsDisplayed()
    }
}
