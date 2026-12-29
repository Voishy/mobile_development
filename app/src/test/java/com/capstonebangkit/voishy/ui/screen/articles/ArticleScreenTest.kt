package com.capstonebangkit.voishy.ui.screen.articles

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import com.capstonebangkit.voishy.data.ArticleText
import com.capstonebangkit.voishy.data.HardWord
import com.capstonebangkit.voishy.data.Kind
import com.capstonebangkit.voishy.data.ReadSentence
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.ui.theme.VoishyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class ArticleScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `shows level and finished articles`() {
        var opened = 0
        val titles = listOf(
            ArticleTitle(4, "Asking for help", "A1", finished = true, place = 0),
            ArticleTitle(7, "Small talk", "A2", finished = false, place = 1),
            ArticleTitle(9, "Speech", "", finished = false, place = 2, museum = true)
        )
        compose.setContent {
            VoishyTheme { ArticlesScreen(ArticlesState(titles)) { opened = it } }
        }
        compose.onNodeWithText("A1, selesai").assertIsDisplayed()
        compose.onNodeWithText("Museum Voishy").assertExists()
        compose.onNodeWithText("Small talk").performClick()
        assertEquals(7, opened)
    }

    @Test
    fun `says why there are no articles`() {
        compose.setContent {
            VoishyTheme { ArticlesScreen(ArticlesState(emptyList(), Trouble.NO_SERVER)) {} }
        }
        compose.onNodeWithText("Server belum tersedia.").assertIsDisplayed()
    }

    private val article = ArticleText(
        "Lost in a new city",
        "A1",
        listOf(
            ReadSentence("Dina feels shy.", 7.84),
            ReadSentence("She asks a man.", null),
            ReadSentence("He laughs.", null, 1)
        ),
        place = 0,
        hard = listOf(HardWord(1, "shy", "malu", "Untuk orang yang gugup."))
    )
    private val said = mutableListOf<String>()
    private val recorded = mutableListOf<Int>()

    private fun show(article: ArticleText = this.article) = compose.setContent {
        VoishyTheme { ArticleScreen(article, { said += it }, { recorded += it }) }
    }

    private fun openShy() = compose.onNodeWithText("Dina feels shy.", substring = true)
        .performFirstLinkClick()

    @Test
    fun `an article is a text to read`() {
        show()
        compose.onNodeWithText("Dina feels shy. She asks a man.").assertIsDisplayed()
        compose.onNodeWithText("He laughs.").assertIsDisplayed()
        compose.onNodeWithText("A1 · 1 menit baca").assertIsDisplayed()
        compose.onNodeWithText("Belum dibaca").assertDoesNotExist()
    }

    @Test
    fun `a hard word is explained and can be heard`() {
        show()
        openShy()
        compose.onNodeWithText("malu").assertIsDisplayed()
        compose.onNodeWithText("Untuk orang yang gugup.").assertIsDisplayed()
        compose.onNodeWithText("Dengar").performClick()
        assertEquals(listOf("shy"), said.toList())
        compose.onNodeWithText("Tutup").performClick()
        compose.onNodeWithText("malu").assertDoesNotExist()
        compose.onNodeWithText("He laughs.").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "in-rID-w740dp-h360dp-land", fontScale = 2f)
    fun `on a low screen with large text the word can still be heard`() {
        show(
            article.copy(
                hard = listOf(HardWord(1, "shy", "malu", "Untuk orang yang gugup. ".repeat(9)))
            )
        )
        openShy()
        compose.onNodeWithText("Dengar").assertIsDisplayed()
    }

    @Test
    fun `the museum tells its story`() {
        show(article.copy(level = "", kind = Kind.MUSEUM))
        compose.onNodeWithText("Museum Voishy · 1 menit baca").assertIsDisplayed()
        compose.onNodeWithText("Pada 2023,", substring = true).assertIsDisplayed()
    }

    @Test
    fun `practice starts at the first sentence without a score`() {
        show()
        compose.onNodeWithText("Latih per kalimat").performClick()
        assertEquals(listOf(1), recorded.toList())
    }
}
