package com.capstonebangkit.voishy.ui.screen.voice

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.test.performScrollTo
import com.capstonebangkit.voishy.data.Region
import com.capstonebangkit.voishy.scoring.Attempt
import com.capstonebangkit.voishy.scoring.SoundScore
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.scoring.WordScore
import com.capstonebangkit.voishy.ui.theme.VoishyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class ResultScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private var again = 0
    private var next = 0

    private val asked = mutableListOf<String>()
    private val so = WordScore("so", 8, 10, 8.4, false, listOf(SoundScore("S", 8.0)))
    private val think = WordScore(
        "think",
        2,
        7,
        5.1,
        true,
        listOf(SoundScore("TH", 3.1), SoundScore("IH", 6.0), SoundScore("QQ", 7.0))
    )
    private val scored =
        Attempt.Scored(7.8, listOf(WordScore("I", 0, 1, 8.0, false, emptyList()), think, so))

    private fun show(
        attempt: Attempt,
        ownText: Boolean = false,
        sentence: String = "I think so",
        region: Region = Region.US
    ) = compose.setContent {
        VoishyTheme {
            ResultScreen(
                ResultState(
                    sentence,
                    attempt,
                    ownText,
                    meanings = mapOf("think" to "berpikir"),
                    region = region
                ),
                onAgain = { again++ },
                onNext = { next++ },
                onExample = { asked += it },
                onYourVoice = { asked += "$it" },
                onChange = { asked += "change" }
            )
        }
    }

    /** Opens the word, as TalkBack does with a link. */
    private fun choose(word: String) = compose.onNodeWithText("I think so")
        .performFirstLinkClick { "I think so".substring(it.start, it.end) == word }

    @Test
    fun `a British sentence is scored as American, and the result says so`() {
        show(scored, region = Region.UK)
        sees("Skor beta memakai pengucapan Amerika.")
    }

    @Test
    fun `an American sentence needs no such note`() {
        show(scored)
        compose.onNodeWithText("pengucapan Amerika", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the card opens with the first marked word`() {
        show(scored)
        sees("5,1")
        sees("berpikir")
        sees("Bunyi yang mungkin perlu dilatih: th")
        compose.onNodeWithText("Contoh").performScrollTo().performClick()
        compose.onNodeWithText("Suara Anda").performScrollTo().performClick()
        assertEquals(listOf("think", "1"), asked)
    }

    @Test
    fun `another word changes the card and has no weak sound`() {
        show(scored)
        choose("so")
        sees("8,4")
        compose.onNodeWithText("berpikir").assertDoesNotExist()
        compose.onNodeWithText("Bunyi", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Contoh").performScrollTo().performClick()
        assertEquals(listOf("so"), asked)
    }

    @Test
    fun `without a marked word the card waits for a tap`() {
        show(Attempt.Scored(8.4, listOf(so)))
        compose.onNodeWithText("Contoh").assertDoesNotExist()
        choose("so")
        compose.onNodeWithText("Contoh").assertExists()
    }

    @Test
    fun `a marked word without sounds names none`() {
        show(Attempt.Scored(5.0, listOf(think.copy(sounds = emptyList()))))
        sees("berpikir")
        compose.onNodeWithText("Bunyi", substring = true).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "in-rID-w740dp-h360dp-land", fontScale = 2f)
    fun `everything can be reached in landscape and large text`() {
        show(scored)
        compose.onNodeWithText("Suara Anda").performScrollTo().assertIsDisplayed()
        sees("Berikutnya")
    }

    private fun sees(text: String) = compose.onNodeWithText(text).assertIsDisplayed()

    @Test
    fun `shows the score and the words to practise`() {
        show(Attempt.Scored(7.84, listOf(WordScore("think", 2, 7, 4.0, true, emptyList()))))
        sees("Hasil (beta)")
        sees("7,8")
        sees("Latih lagi: think")
        compose.onNodeWithText("Ulangi").performClick()
        compose.onNodeWithText("Berikutnya").performClick()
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
        compose.onNodeWithText("Ulangi").assertDoesNotExist()
        compose.onNodeWithText("Ubah catatan").assertDoesNotExist()
        compose.onNodeWithText("Lewati kalimat").performClick()
        assertEquals(1, next)
    }

    @Test
    fun `an own text with unknown words can be changed`() {
        show(Attempt.UnknownWords(listOf("bagus")), ownText = true)
        compose.onNodeWithText("Ubah catatan").performClick()
        assertEquals(listOf("change"), asked)
    }

    @Test
    fun `each trouble has its own text`() {
        assertEquals(Trouble.entries.size, Trouble.entries.map { it.text }.toSet().size)
        show(Attempt.Failed(Trouble.NO_SERVER))
        sees("Server belum tersedia.")
    }

    @Test
    @Config(qualifiers = "in-rID-w740dp-h360dp-land")
    fun `on its side the score, the sentence and the buttons are in view`() {
        show(scored)
        sees("7,8")
        sees("I think so")
        sees("Ulangi")
        sees("Berikutnya")
        compose.onNodeWithText("Suara Anda").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `the sounds of a word can be heard without a judgement`() {
        show(scored)
        compose.onNodeWithContentDescription("Bunyi: th, i").assertExists()
    }
}
