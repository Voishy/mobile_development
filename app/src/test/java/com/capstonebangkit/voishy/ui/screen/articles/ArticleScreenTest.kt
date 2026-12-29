package com.capstonebangkit.voishy.ui.screen.articles

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.capstonebangkit.voishy.data.ArticleText
import com.capstonebangkit.voishy.data.ReadSentence
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.ui.theme.VoishyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ArticleScreenTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun `shows level and finished articles`() {
        var opened = 0
        val titles = listOf(
            ArticleTitle(4, "Asking for help", "A1", finished = true, place = 0),
            ArticleTitle(7, "Small talk", "A2", finished = false, place = 1)
        )
        compose.setContent {
            VoishyTheme { ArticlesScreen(ArticlesState(titles)) { opened = it } }
        }
        compose.onNodeWithText("A1, selesai").assertIsDisplayed()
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

    @Test
    fun `a sentence keeps its last score and can be read`() {
        var read = -1
        val article = ArticleText(
            "Asking for help",
            "A1",
            listOf(ReadSentence("Can you help me?", 7.84), ReadSentence("I am lost.", null)),
            place = 0
        )
        compose.setContent { VoishyTheme { ArticleScreen(article) { read = it } } }
        compose.onNodeWithText("Terakhir 7,8 (beta)").assertIsDisplayed()
        compose.onNodeWithText("I am lost.").performClick()
        assertEquals(1, read)
    }
}
