package com.capstonebangkit.voishy

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
class VoishyAppTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private fun see(text: String) = compose.waitUntilAtLeastOneExists(hasText(text), 10_000)

    @Test
    fun `without a server the films still work`() {
        see("Lanjut")
        repeat(2) { compose.onNodeWithText("Lanjut").performClick() }
        compose.onNodeWithText("Lewati").performClick()
        see("Mau latihan apa?")
        compose.onNodeWithText("Server belum tersedia.").assertIsDisplayed()
        compose.onNodeWithText("Rekam").assertDoesNotExist()
        for (tab in listOf("Artikel", "Rapor")) {
            compose.onAllNodesWithText(tab).onLast().performClick()
            see("Server belum tersedia.")
        }
        compose.onAllNodesWithText("Film").onLast().performClick()
        see("Arrival")
    }
}
