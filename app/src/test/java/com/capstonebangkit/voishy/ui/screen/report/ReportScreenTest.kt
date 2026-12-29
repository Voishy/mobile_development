package com.capstonebangkit.voishy.ui.screen.report

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.capstonebangkit.voishy.data.Report
import com.capstonebangkit.voishy.data.SentenceRef
import com.capstonebangkit.voishy.data.WeakWord
import com.capstonebangkit.voishy.data.Week
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.ui.theme.VoishyTheme
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ReportScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private fun show(report: Report) = compose.setContent {
        VoishyTheme {
            ReportScreen(
                ReportState(report, listOf("Asking for help"), mapOf("bread" to sentence)),
                {},
                {},
                { practised = it },
                {}
            )
        }
    }

    private val sentence = SentenceRef(1, 2)
    private var practised: SentenceRef? = null

    private fun sees(text: String) = compose.onNodeWithText(text).performScrollTo()

    @Test
    fun `a week without practice has no score`() {
        show(
            Report(
                5,
                setOf(1),
                listOf(
                    Week(LocalDate.of(2026, 12, 14), 0, null),
                    Week(LocalDate.of(2026, 12, 21), 5, 7.84)
                ),
                listOf(WeakWord("bread", 4.2, 3), WeakWord("river", 5.0, 1))
            )
        )
        for (week in listOf(
            "21 Desember: 5 latihan, rata-rata 7,8",
            "14 Desember: tidak ada latihan"
        )) {
            compose.onNodeWithContentDescription(week).assertIsDisplayed()
        }
        sees("bread")
        sees("Rata-rata 4,2, dibaca 3 kali")
        sees("Asking for help")
        compose.onNodeWithContentDescription("Latih bread").performScrollTo().performClick()
        assertEquals(sentence, practised)
        // No article has this word.
        compose.onNodeWithContentDescription("Latih river").assertDoesNotExist()
        compose.onNodeWithText("0,0", substring = true).assertDoesNotExist()
    }

    @Test
    fun `an empty report invites to practise`() {
        show(Report(0, emptySet(), listOf(Week(LocalDate.of(2026, 12, 21), 0, null)), emptyList()))
        compose.onNodeWithText("Mulai latihan").assertIsDisplayed()
        compose.onNodeWithText("21 Desember", substring = true).assertDoesNotExist()
    }

    @Test
    fun `about is honest and names its sources`() {
        var erased = 0
        compose.setContent { VoishyTheme { AboutScreen(offline = true) { erased++ } } }
        for (text in listOf(
            "tempat ramai",
            "Mellon University, lisensi BSD",
            "Rubik, SIL Open Font License 1.1",
            "wav2vec2-lv-60-espeak-cv-ft dari Facebook, Apache 2.0",
            "speechocean762, Zhang dkk., CC BY 4.0"
        )) {
            compose.onNodeWithText(text, substring = true).performScrollTo().assertIsDisplayed()
        }
        compose.onNodeWithText("Hapus semua data saya").performScrollTo().performClick()
        assertEquals(0, erased)
        compose.onNodeWithText("akun ponsel ini di server", substring = true).assertDoesNotExist()
        compose.onNodeWithText("Hapus").performClick()
        assertEquals(1, erased)
    }

    @Test
    fun `about says what goes to the server`() {
        compose.setContent { VoishyTheme { AboutScreen(offline = false) {} } }
        compose.onNodeWithText("teks kesannya dikirim ke server", substring = true)
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("hanya disimpan", substring = true).assertDoesNotExist()
    }

    @Test
    fun `erasing names the account and says why nothing is gone`() {
        compose.setContent {
            VoishyTheme {
                AboutScreen(offline = false, account = true, trouble = Trouble.NO_CONNECTION) {}
            }
        }
        compose.onNodeWithText("Data belum dihapus. Tidak bisa menghubungi server.")
            .performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Hapus semua data saya").performScrollTo().performClick()
        compose.onNodeWithText("akun ponsel ini di server", substring = true).assertIsDisplayed()
        compose.onNodeWithText("akun baru yang kosong", substring = true).assertIsDisplayed()
    }

    @Test
    fun `while erasing the user waits and cannot leave`() {
        var left = 0
        var erasing by mutableStateOf(true)
        lateinit var back: OnBackPressedDispatcher
        compose.setContent {
            back = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
            BackHandler { left++ }
            VoishyTheme { AboutScreen(offline = false, account = true, erasing = erasing) {} }
        }
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithText("Menghapus…").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Hapus semua data saya").assertDoesNotExist()
        compose.runOnUiThread { back.onBackPressed() }
        assertEquals(0, left)
        erasing = false
        compose.waitForIdle()
        compose.runOnUiThread { back.onBackPressed() }
        assertEquals(1, left)
    }

    @Test
    fun `without a report the user can try again`() {
        var tries = 0
        compose.setContent {
            VoishyTheme {
                ReportScreen(ReportState(null, trouble = Trouble.BUSY), { tries++ }, {}, {}, {})
            }
        }
        compose.onNodeWithText("Coba lagi").performClick()
        assertEquals(1, tries)
    }

    @Test
    fun `each of the twelve weeks can be heard`() {
        val last = LocalDate.of(2026, 12, 21)
        show(Report(12, emptySet(), List(12) { Week(last.minusWeeks(11L - it), 1, 7.0) }, listOf()))
        compose.onAllNodesWithContentDescription(": 1 latihan", substring = true)
            .assertCountEquals(12)
    }
}
