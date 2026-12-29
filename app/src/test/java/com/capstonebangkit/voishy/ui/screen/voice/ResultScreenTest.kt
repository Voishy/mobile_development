package com.capstonebangkit.voishy.ui.screen.voice

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.capstonebangkit.voishy.scoring.Attempt
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.scoring.WordScore
import com.capstonebangkit.voishy.ui.theme.VoishyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ResultScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var again = 0
    private var next = 0

    private fun show(attempt: Attempt, ownText: Boolean = false) = compose.setContent {
        VoishyTheme {
            ResultScreen(
                ResultState("I think so", attempt, ownText),
                onAgain = { again++ },
                onNext = { next++ }
            )
        }
    }

    private fun sees(text: String) = compose.onNodeWithText(text).assertIsDisplayed()

    @Test
    fun `shows the score and the words to practise`() {
        show(Attempt.Scored(7.84, listOf(WordScore("think", 2, 7, 4.0, true, emptyList()))))
        sees("Hasil (beta)")
        sees("7,8")
        sees("Latih lagi: think")
        compose.onNodeWithText("Ulangi").performClick()
        compose.onNodeWithText("Kalimat berikutnya").performClick()
        assertEquals(1 to 1, again to next)
    }

    @Test
    fun `never says that the rest is right`() {
        show(Attempt.Scored(9.0, listOf(WordScore("think", 2, 7, 9.0, false, emptyList()))))
        sees("Tidak ada kata yang ditandai. Model beta ini bisa melewatkan kesalahan.")
    }

    @Test
    fun `says what to do after an unclear recording`() {
        show(Attempt.Unclear)
        sees("Suara belum jelas. Coba lagi di tempat yang lebih tenang.")
    }

    @Test
    fun `says that the time was up`() {
        show(Attempt.TooLong)
        sees("Waktunya habis. Coba baca sedikit lebih cepat.")
    }

    @Test
    fun `an own text can also be made shorter`() {
        show(Attempt.TooLong, ownText = true)
        sees("Waktunya habis. Coba baca sedikit lebih cepat, atau pendekkan kalimatnya.")
    }

    @Test
    fun `names unknown words`() {
        show(Attempt.UnknownWords(listOf("blorpt", "42")))
        sees("Belum bisa menilai: blorpt, 42")
    }

    @Test
    fun `each trouble has its own text`() {
        assertEquals(Trouble.entries.size, Trouble.entries.map { it.text }.toSet().size)
        show(Attempt.Failed(Trouble.NO_SERVER))
        sees("Server belum tersedia.")
    }
}
