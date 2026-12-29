package com.capstonebangkit.voishy.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.text.intl.LocaleList
import com.capstonebangkit.voishy.data.ArticleText
import com.capstonebangkit.voishy.data.Film
import com.capstonebangkit.voishy.ui.screen.articles.ArticleScreen
import com.capstonebangkit.voishy.ui.screen.films.Draft
import com.capstonebangkit.voishy.ui.screen.films.EntryScreen
import com.capstonebangkit.voishy.ui.screen.films.EntryState
import com.capstonebangkit.voishy.ui.screen.films.EntryTitle
import com.capstonebangkit.voishy.ui.screen.films.FilmScreen
import com.capstonebangkit.voishy.ui.screen.films.FilmState
import com.capstonebangkit.voishy.ui.screen.home.HomeScreen
import com.capstonebangkit.voishy.ui.screen.home.HomeState
import com.capstonebangkit.voishy.ui.theme.VoishyTheme
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** TalkBack has to read English texts with an English voice. */
@RunWith(RobolectricTestRunner::class)
class EnglishTest {
    @get:Rule
    val compose = createComposeRule()

    private val day = LocalDate.of(2026, 12, 29)

    private fun show(content: @Composable () -> Unit) =
        compose.setContent { VoishyTheme(content = content) }

    private fun isEnglish(part: String) = compose.onNode(
        SemanticsMatcher("$part is English") { node ->
            node.config.getOrElse(SemanticsProperties.Text) { emptyList() }.any { text ->
                text.spanStyles.any {
                    it.item.localeList == LocaleList("en") &&
                        text.substring(it.start, it.end) == part
                }
            }
        }
    ).assertExists()

    @Test
    fun `the title of an article`() {
        show { ArticleScreen(ArticleText("Asking for help", "A1", emptyList(), 0), {}) {} }
        isEnglish("Asking for help")
    }

    @Test
    fun `a film and what was written about it`() {
        show {
            FilmScreen(
                FilmState(
                    Film("arrival", "Arrival", 2016, "Denis Villeneuve", "A visit.", 1),
                    listOf(EntryTitle(1, day, 7, "I liked it."))
                ),
                {},
                {}
            )
        }
        isEnglish("Arrival")
        isEnglish("I liked it.")
    }

    private fun entry(saved: Boolean) = show {
        val state = EntryState("Arrival", "2016", Draft(day, 7, "I liked it."), saved, day)
        EntryScreen(state, {}, {}, {}, {})
    }

    @Test
    fun `a saved entry`() {
        entry(saved = true)
        isEnglish("Arrival")
        isEnglish("I liked it.")
    }

    @Test
    fun `a new entry`() {
        entry(saved = false)
        isEnglish("Arrival")
    }

    @Test
    @Config(qualifiers = "in-rID-w1040dp-h760dp")
    fun `the article and the film on the home screen of a tablet`() {
        show {
            HomeScreen(
                HomeState(
                    "I think so",
                    "Small talk",
                    "Rain on Monday",
                    "Arrival",
                    List(7) { 0 },
                    emptyMap()
                ),
                {},
                {},
                {},
                {},
                {},
                {},
                {},
                {}
            )
        }
        isEnglish("Small talk")
        isEnglish("Rain on Monday")
        isEnglish("Arrival")
    }
}
