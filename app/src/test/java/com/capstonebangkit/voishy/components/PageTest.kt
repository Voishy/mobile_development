package com.capstonebangkit.voishy.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import com.capstonebangkit.voishy.data.ArticleText
import com.capstonebangkit.voishy.data.Film
import com.capstonebangkit.voishy.ui.screen.articles.ArticleScreen
import com.capstonebangkit.voishy.ui.screen.films.FilmScreen
import com.capstonebangkit.voishy.ui.screen.films.FilmState
import com.capstonebangkit.voishy.ui.theme.LightColors
import com.capstonebangkit.voishy.ui.theme.VoishyTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/** With a status bar of 40 pixels. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PageTest {
    @get:Rule
    val compose = createComposeRule()

    private val bar = WindowInsetsCompat.Builder()
        .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 40, 0, 0)).build()

    private fun show(content: @Composable () -> Unit) = compose.setContent {
        DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(bar)) {
            VoishyTheme { Surface(content = content) } // as in the app
        }
    }

    private fun pixel(y: Int) = compose.onRoot().captureToImage().toPixelMap()[30, y]

    @Test
    fun `a picture reaches behind the clock, but scrolled content does not`() {
        show {
            Page(scene = { Box(Modifier.fillMaxWidth().height(900.dp).background(Color.Red)) }) {
                Spacer(Modifier.height(100.dp))
                Text("end")
            }
        }
        assertEquals(Color.Red, pixel(5))
        compose.onNodeWithText("end").performScrollTo()
        compose.waitForIdle()
        assertEquals(LightColors.snow, pixel(5))
        assertEquals(Color.Red, pixel(45))
    }

    @Test
    fun `the clock can be read above the pattern of an article`() {
        show { ArticleScreen(ArticleText("One", "A1", emptyList(), 0), {}) {} }
        assertEquals(LightColors.snow, pixel(5))
    }

    @Test
    fun `the clock can be read above the pattern of a film`() {
        show {
            FilmScreen(
                FilmState(Film("a", "Arrival", 2016, "A", "B", 1), emptyList()),
                {},
                {}
            )
        }
        assertEquals(LightColors.snow, pixel(5))
    }
}
