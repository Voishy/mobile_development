package com.capstonebangkit.voishy.ui.screen.home

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.capstonebangkit.voishy.data.Region
import com.capstonebangkit.voishy.data.SentenceRef
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.ui.theme.VoishyTheme
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class HomeScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val tapped = mutableListOf<String>()
    private val full = HomeState(
        "I think the weather is nice today",
        theme = "Small talk",
        article = "Speaking up in class",
        film = "Arrival",
        week = listOf(2, 0, 3, 1, 0, 5, 1),
        again = mapOf("bread" to SentenceRef(1, 0), "think" to SentenceRef(2, 3)),
        today = LocalDate.of(2026, 12, 27), // a Sunday
        region = Region.UK
    )

    private fun show(state: HomeState = full) = compose.setContent {
        VoishyTheme {
            HomeScreen(
                state,
                onRetry = { tapped += "retry" },
                onRecord = { tapped += "record" },
                onExample = { tapped += "example" },
                onAnother = { tapped += "another" },
                onRegion = { tapped += it.name },
                onAgain = { tapped += "${it.article}.${it.number}" },
                onArticle = { tapped += "article" },
                onFilm = { tapped += "film" }
            )
        }
    }

    private fun tap(text: String) = compose.onNodeWithText(text).performScrollTo().performClick()

    @Test
    fun `each of the last seven days can be heard`() {
        show()
        for (day in listOf("Senin, 2 latihan", "Selasa, tidak ada latihan", "Sabtu, 5 latihan")) {
            compose.onNodeWithContentDescription(day).performScrollTo().assertIsDisplayed()
        }
        compose.onNodeWithContentDescription("Minggu, 1 latihan").assertExists()
    }

    @Test
    fun `without weak words nothing is said about them`() {
        show(full.copy(again = emptyMap()))
        compose.onNodeWithText("Latih lagi").assertDoesNotExist()
    }

    @Test
    fun `without a sentence there is nothing to record or hear`() {
        show(full.copy(sentence = null, trouble = Trouble.NO_SERVER))
        compose.onNodeWithText("Server belum tersedia.").assertIsDisplayed()
        compose.onNodeWithText("Rekam").assertDoesNotExist()
        compose.onNodeWithText("Contoh").assertDoesNotExist()
        compose.onNodeWithText("Kalimat lain").assertDoesNotExist()
        // To try again changes nothing.
        compose.onNodeWithText("Coba lagi").assertDoesNotExist()
    }

    @Test
    fun `without a connection the user can try again`() {
        show(full.copy(sentence = null, trouble = Trouble.NO_CONNECTION))
        compose.onNodeWithText("Tidak bisa menghubungi server.").assertIsDisplayed()
        tap("Coba lagi")
        assertEquals(listOf("retry"), tapped)
    }

    @Test
    fun `a slow answer is waited for`() {
        compose.mainClock.autoAdvance = false
        show(full.copy(sentence = null))
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("Memuat…").assertDoesNotExist()
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithText("Memuat…").assertIsDisplayed()
    }

    @Test
    fun `another sentence is told to TalkBack`() {
        show()
        compose.onNodeWithText("I think the weather is nice today").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)
        )
    }

    @Test
    fun `one of three regions is chosen`() {
        show()
        compose.onNodeWithContentDescription("Inggris Britania").assertIsSelected()
        compose.onNodeWithContentDescription("Inggris Amerika").assertIsNotSelected()
        compose.onNodeWithContentDescription("Inggris Australia").assertIsNotSelected()
        compose.onNodeWithText("Skor beta memakai pengucapan Amerika.").assertExists()
    }

    @Test
    fun `without sentences of a region there is no choice`() {
        show(full.copy(region = null))
        compose.onNodeWithText("UK").assertDoesNotExist()
        compose.onNodeWithText("Skor beta", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the theme stands above its sentence`() {
        show()
        val theme = compose.onNodeWithText("Small talk").getUnclippedBoundsInRoot()
        val sentence = compose.onNodeWithText("I think the weather is nice today")
        assertTrue(theme.bottom <= sentence.getUnclippedBoundsInRoot().top)
    }

    private fun reachesAll() {
        show()
        val names = listOf("Rekam", "Contoh", "Kalimat lain", "AUS", "bread", "think")
        names.forEach(::tap)
        assertEquals(listOf("record", "example", "another", "AUS", "1.0", "2.3"), tapped)
    }

    @Test
    fun `all buttons work on a phone`() = reachesAll()

    @Test
    @Config(qualifiers = "in-rID-w360dp-h740dp", fontScale = 2f)
    fun `all buttons can be reached in large text`() = reachesAll()

    @Test
    @Config(qualifiers = "in-rID-w740dp-h360dp-land")
    fun `on its side the sentence and the button are in view`() {
        show()
        compose.onNodeWithText("I think the weather is nice today").assertIsDisplayed()
        compose.onNodeWithText("Rekam").assertIsDisplayed()
        compose.onNodeWithText("Contoh").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "in-rID-w1040dp-h760dp")
    fun `a tablet also shows the article and the film`() {
        show()
        tap("Speaking up in class")
        tap("Arrival")
        assertEquals(listOf("article", "film"), tapped)
    }
}
