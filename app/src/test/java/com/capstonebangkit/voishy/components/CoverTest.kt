package com.capstonebangkit.voishy.components

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import com.capstonebangkit.voishy.data.Film
import com.capstonebangkit.voishy.ui.screen.articles.ArticleTitle
import com.capstonebangkit.voishy.ui.screen.articles.ArticlesScreen
import com.capstonebangkit.voishy.ui.screen.articles.ArticlesState
import com.capstonebangkit.voishy.ui.screen.films.FilmScreen
import com.capstonebangkit.voishy.ui.screen.films.FilmState
import com.capstonebangkit.voishy.ui.screen.films.FilmsScreen
import com.capstonebangkit.voishy.ui.theme.VoishyTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE) // measures real letters
class CoverTest {
    @get:Rule
    val compose = createComposeRule()

    private val names = listOf("One", "Two", "Three", "Four")

    /** How many covers have the same top as the first. */
    private fun inARow() = names.map { compose.onNodeWithText(it).getUnclippedBoundsInRoot().top }
        .let { tops -> tops.count { it == tops[0] } }

    private fun articles(): Int {
        val list = names.mapIndexed { at, name -> ArticleTitle(at, name, "A1", false, at) }
        compose.setContent { VoishyTheme { ArticlesScreen(ArticlesState(list), {}) {} } }
        return inARow()
    }

    private fun films(): Int {
        compose.setContent {
            VoishyTheme { FilmsScreen(names.map { Film(it, it, 2010, "Someone", "", 0) }) {} }
        }
        return inARow()
    }

    @Test
    @Config(qualifiers = "w360dp-h740dp")
    fun `a phone has one article in a row`() = assertEquals(1, articles())

    @Test
    @Config(qualifiers = "w360dp-h740dp")
    fun `a phone has two films in a row`() = assertEquals(2, films())

    @Test
    @Config(qualifiers = "w360dp-h740dp", fontScale = 2f)
    fun `large text has one film in a row`() = assertEquals(1, films())

    @Test
    @Config(qualifiers = "w600dp-h900dp")
    fun `a small tablet has two articles in a row`() = assertEquals(2, articles())

    @Test
    @Config(qualifiers = "w1040dp-h760dp")
    fun `a large tablet has three articles in a row`() = assertEquals(3, articles())

    @Test
    @Config(qualifiers = "w360dp-h740dp", fontScale = 2f)
    fun `a long title is not cut`() {
        val title = "Eternal Sunshine of the Spotless Mind II"
        compose.setContent {
            VoishyTheme { FilmsScreen(listOf(Film("a", title, 2004, "Someone", "", 1))) {} }
        }
        val results = mutableListOf<TextLayoutResult>()
        compose.onNodeWithText(title).performScrollTo()
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(results) }
        assertFalse(results[0].hasVisualOverflow)
    }

    @Test
    @Config(qualifiers = "w360dp-h740dp", fontScale = 1.45f)
    fun `rather large text also has one film in a row`() = assertEquals(1, films())

    @Test
    @Config(qualifiers = "in-rID-w740dp-h360dp-land")
    fun `on its side a film shows its title and the button`() {
        compose.setContent {
            VoishyTheme {
                FilmScreen(FilmState(Film("a", "Arrival", 2016, "A", "B", 1), emptyList()), {}, {})
            }
        }
        compose.onNodeWithText("Arrival").assertIsDisplayed()
        compose.onNodeWithText("Tambah catatan").assertIsDisplayed()
    }
}
