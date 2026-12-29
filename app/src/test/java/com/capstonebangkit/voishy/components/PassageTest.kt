package com.capstonebangkit.voishy.components

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.text.LinkAnnotation
import com.capstonebangkit.voishy.data.HardWord
import com.capstonebangkit.voishy.data.ReadSentence
import com.capstonebangkit.voishy.ui.theme.VoishyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
class PassageTest {
    @get:Rule
    val compose = createComposeRule()

    private val although = HardWord(1, "although", "meskipun", "Dua hal yang berlawanan.")

    private fun show() = compose.setContent {
        VoishyTheme {
            Passage(
                listOf(
                    ReadSentence("Although, it rained, we went.", null),
                    ReadSentence("I was late, although I ran.", null),
                    ReadSentence("Although I ran.", null, 1)
                ),
                listOf(although)
            )
        }
    }

    /** The linked parts of the paragraph with this [text]. */
    private fun linksOf(text: String) = compose.onNodeWithText(text).fetchSemanticsNode()
        .config[SemanticsProperties.Text].single().let { found ->
        found.getLinkAnnotations(0, found.length).map {
            (it.item as LinkAnnotation.Clickable).tag to found.substring(it.start, it.end)
        }
    }

    private val first = "Although, it rained, we went. I was late, although I ran."

    @Test
    fun `only the first place of a hard word can be opened`() {
        show()
        assertEquals(listOf("although" to "Although"), linksOf(first))
        assertEquals(emptyList<Any>(), linksOf("Although I ran."))
    }

    @Test
    @Config(qualifiers = "en-rUS-w360dp-h740dp")
    fun `a phone in English has no hard words`() {
        show()
        assertEquals(emptyList<Any>(), linksOf(first))
    }

    @Test
    fun `the time to read is rounded up`() =
        assertEquals(listOf(1, 1, 2, 2), listOf(0, 150, 151, 300).map(::minutesToRead))
}
