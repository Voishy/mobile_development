package com.capstonebangkit.voishy.ui.screen.onboarding

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.capstonebangkit.voishy.ui.theme.VoishyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val STAYS = "Suara tetap di ponsel Anda."

@RunWith(RobolectricTestRunner::class)
class OnboardingScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var asked = 0
    private var tried = 0
    private var left = 0

    private fun show(offline: Boolean = true, canScore: Boolean = true) = compose.setContent {
        VoishyTheme {
            OnboardingScreen(
                offline = offline,
                canScore = canScore,
                onTry = { tried++ },
                onLeave = { left++ },
                microphone = { onAnswer ->
                    {
                        asked++
                        onAnswer()
                    }
                }
            )
        }
    }

    private fun tap(text: String) = compose.onNodeWithText(text).performClick()

    private fun sees(text: String) =
        compose.onNodeWithText(text, substring = true).assertIsDisplayed()

    @Test
    fun `has four pages and ends with a real sentence`() {
        show()
        sees("Berani bicara")
        tap("Lanjut")
        sees("tempat yang tenang")
        sees("bukan nilai")
        sees(STAYS)
        tap("Lanjut")
        tap("Izinkan mikrofon")
        assertEquals(1, asked)
        sees("Nice to meet you.")
        tap("Rekam")
        assertEquals(1 to 0, tried to left)
    }

    @Test
    fun `each page can be skipped`() {
        show()
        tap("Lewati")
        tap("Lanjut")
        tap("Lewati")
        tap("Lanjut")
        tap("Lewati")
        tap("Izinkan mikrofon")
        tap("Lewati")
        assertEquals(4, left)
    }

    @Test
    fun `two answers about the microphone open one page`() {
        var answer = {}
        compose.setContent {
            VoishyTheme {
                OnboardingScreen(true, true, onTry = {}, onLeave = {}) { onAnswer ->
                    { answer = onAnswer }
                }
            }
        }
        tap("Lanjut")
        tap("Lanjut")
        tap("Izinkan mikrofon")
        compose.runOnIdle {
            answer()
            answer()
        }
        sees("Nice to meet you.")
    }

    @Test
    fun `without a server there are three pages`() {
        show(offline = false, canScore = false)
        tap("Lanjut")
        compose.onNodeWithText(STAYS, substring = true).assertDoesNotExist()
        sees("dikirim ke server")
        tap("Lanjut")
        tap("Izinkan mikrofon")
        assertEquals(1, left)
    }

    @Test
    @Config(qualifiers = "in-rID-w740dp-h360dp-land")
    fun `on its side the text and the buttons are in view`() {
        show()
        sees("Berani bicara")
        sees("Lanjut")
        sees("Lewati")
        tap("Lanjut")
        sees("tempat yang tenang")
    }
}
