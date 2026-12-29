package com.capstonebangkit.voishy

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.capstonebangkit.voishy.ui.theme.VoishyTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class VoishyAppTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun open() {
        compose.setContent { VoishyTheme { VoishyApp() } }
        compose.onNodeWithText("Lewati").performClick()
    }

    private fun back() = compose.runOnUiThread {
        compose.activity.onBackPressedDispatcher.onBackPressed()
    }

    @Test
    fun `back from a tab goes to practice`() {
        compose.onNodeWithText("Materi").performClick()
        compose.onNodeWithText("Mau latihan apa?").assertDoesNotExist()
        back()
        compose.onNodeWithText("Mau latihan apa?").assertIsDisplayed()
        compose.onNodeWithText("Latihan").assertIsSelected()
    }

    @Test
    fun `a sentence is read, scored and followed by the next`() {
        compose.onNodeWithText("Rekam").performClick()
        compose.onNodeWithText("Latihan 1 dari 5").assertIsDisplayed()
        compose.onNodeWithText("Selesai").performClick()
        compose.mainClock.advanceTimeBy(3000)
        compose.onNodeWithText("Latih lagi: think").assertIsDisplayed()
        compose.onNodeWithText("Kalimat berikutnya").performClick()
        compose.onNodeWithText("Latihan 2 dari 5").assertIsDisplayed()
        back()
        compose.onNodeWithText("Mau latihan apa?").assertIsDisplayed()
    }
}
