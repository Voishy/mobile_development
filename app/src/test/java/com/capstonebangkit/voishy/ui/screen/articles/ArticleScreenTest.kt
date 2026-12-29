package com.capstonebangkit.voishy.ui.screen.articles

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performFirstLinkClick
import androidx.compose.ui.text.LinkAnnotation
import com.capstonebangkit.voishy.data.ArticleText
import com.capstonebangkit.voishy.data.HardWord
import com.capstonebangkit.voishy.data.Kind
import com.capstonebangkit.voishy.data.ReadSentence
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.ui.theme.VoishyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
            VoishyTheme { ArticlesScreen(ArticlesState(titles), {}) { opened = it } }
        }
        compose.onNodeWithText("A1, selesai").assertIsDisplayed()
        compose.onNodeWithText("Museum Voishy").assertExists()
        compose.onNodeWithText("Small talk").performClick()
        assertEquals(7, opened)
    }

    @Test
    fun `says why there are no articles`() {
        compose.setContent {
            VoishyTheme { ArticlesScreen(ArticlesState(emptyList(), Trouble.NO_SERVER), {}) {} }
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

    private lateinit var back: OnBackPressedDispatcher

    private fun show(article: ArticleText = this.article) = compose.setContent {
        back = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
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

    private fun tap(button: String) = compose.onNodeWithText(button).performClick()

    /** TalkBack hears it, and it has the colour. */
    private fun assertChosen(sentence: String) = compose.onNode(
        SemanticsMatcher.expectValue(
            SemanticsProperties.StateDescription,
            "Kalimat terpilih: $sentence"
        )
    ).assertIsDisplayed()

    @Test
    fun `practice starts at the first sentence without a score`() {
        show()
        tap("Latih per kalimat")
        assertChosen("She asks a man.")
        compose.onNodeWithText("Kalimat 2 dari 3").assertIsDisplayed()
        tap("Contoh")
        assertEquals(listOf("She asks a man."), said.toList())
        tap("Rekam")
        assertEquals(listOf(1), recorded.toList())
    }

    @Test
    fun `practice starts again if all sentences have a score`() {
        show(article.copy(sentences = article.sentences.map { it.copy(score = 7.0) }))
        tap("Latih per kalimat")
        assertChosen("Dina feels shy.")
    }

    @Test
    fun `another sentence can be chosen, also one with a score`() {
        show()
        tap("Latih per kalimat")
        compose.onNodeWithText("Dina feels shy.", substring = true)
            .performFirstLinkClick { (it.item as LinkAnnotation.Clickable).tag == "0" }
        assertChosen("Dina feels shy.")
        compose.onNodeWithText("Kalimat 1 dari 3 · Terakhir 7,8 (beta)").assertIsDisplayed()
        tap("Rekam")
        assertEquals(listOf(0), recorded.toList())
    }

    @Test
    fun `practice goes on after the sentences that were recorded`() {
        var now by mutableStateOf(article)
        val saved = StateRestorationTester(compose)
        saved.setContent { VoishyTheme { ArticleScreen(now, {}, {}) } }
        tap("Latih per kalimat")
        tap("Rekam")
        saved.emulateSavedInstanceStateRestore()
        now = article.copy(
            sentences = article.sentences.mapIndexed { at, it ->
                if (at == 1) it.copy(score = 5.0) else it
            }
        )
        assertChosen("He laughs.")
    }

    @Test
    fun `a chosen sentence stays until it has a new score`() {
        var now by mutableStateOf(article)
        compose.setContent { VoishyTheme { ArticleScreen(now, {}, {}) } }
        tap("Latih per kalimat")
        compose.onNodeWithText("Dina feels shy.", substring = true)
            .performFirstLinkClick { (it.item as LinkAnnotation.Clickable).tag == "0" }
        tap("Rekam")
        assertChosen("Dina feels shy.")
        now = article.copy(sentences = article.sentences.map { it.copy(score = it.score?.plus(1)) })
        assertChosen("She asks a man.")
    }

    @Test
    fun `an article that has become shorter can still be practised`() {
        var now by mutableStateOf(article)
        compose.setContent { VoishyTheme { ArticleScreen(now, {}, {}) } }
        tap("Latih per kalimat")
        compose.onNodeWithText("He laughs.").performFirstLinkClick()
        now = article.copy(sentences = article.sentences.take(1))
        assertChosen("Dina feels shy.")
        now = article.copy(sentences = emptyList())
        compose.onNodeWithText("Rekam").assertDoesNotExist()
        compose.onNodeWithText("Latih per kalimat").assertDoesNotExist()
    }

    @Test
    fun `turning the phone keeps the word open`() {
        val saved = StateRestorationTester(compose)
        saved.setContent { VoishyTheme { ArticleScreen(article, {}, {}) } }
        openShy()
        saved.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Untuk orang yang gugup.").assertIsDisplayed()
    }

    @Test
    fun `back leads from practice to reading`() {
        show()
        tap("Latih per kalimat")
        compose.onNodeWithText("Dengar").assertDoesNotExist()
        tap("Kembali baca")
        openShy()
        tap("Tutup")
        tap("Latih per kalimat")
        compose.runOnIdle { back.onBackPressed() }
        compose.onNodeWithText("Latih per kalimat").assertIsDisplayed()
        assertFalse(back.hasEnabledCallbacks())
    }
}
