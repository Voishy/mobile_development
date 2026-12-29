package com.capstonebangkit.voishy.ui.screen.voice

import android.Manifest.permission.RECORD_AUDIO
import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.capstonebangkit.voishy.data.Article
import com.capstonebangkit.voishy.data.ArticleSource
import com.capstonebangkit.voishy.data.Days
import com.capstonebangkit.voishy.data.Loaded
import com.capstonebangkit.voishy.data.Meanings
import com.capstonebangkit.voishy.data.Now
import com.capstonebangkit.voishy.data.Region
import com.capstonebangkit.voishy.data.ReportSource
import com.capstonebangkit.voishy.data.SentenceRef
import com.capstonebangkit.voishy.data.VoishyDatabase
import com.capstonebangkit.voishy.di.DataModule
import com.capstonebangkit.voishy.recording.Piece
import com.capstonebangkit.voishy.recording.Player
import com.capstonebangkit.voishy.recording.RATE
import com.capstonebangkit.voishy.recording.Recorder
import com.capstonebangkit.voishy.scoring.Attempt
import com.capstonebangkit.voishy.scoring.Scorer
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.scoring.WordScore
import com.capstonebangkit.voishy.ui.theme.VoishyTheme
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "in-rID")
class PracticeScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val database =
        Room.inMemoryDatabaseBuilder(context, VoishyDatabase::class.java).build()

    @After
    fun after() = database.close()

    /** What is heard: the microphone, the example, the own voice, and when they end. */
    private val heard = mutableListOf<String>()

    private val recorder = object : Recorder {
        override fun record() = flow {
            heard += "microphone"
            emit(Piece(ShortArray(RATE), .5f))
            awaitCancellation()
        }
    }
    private val player = object : Player {
        override fun play(samples: ShortArray) {
            heard += "own voice ${samples.size}"
        }

        override fun stop() {
            heard += "own voice off"
        }
    }
    private val scorer = object : Scorer {
        override suspend fun check(text: String): Attempt? = null
        override suspend fun score(samples: ShortArray, text: String, from: SentenceRef?) =
            Attempt.Scored(
                5.0,
                listOf(WordScore("nice", 0, 4, 3.0, true, emptyList(), 100 until 900))
            )
    }
    private val articles = object : ArticleSource {
        override suspend fun all() = Loaded.Ready(emptyList<Article>())
        override suspend fun themes(region: Region) = all()
        override suspend fun one(id: Int) = Loaded.Not(Trouble.GONE)
    }
    private val report = object : ReportSource {
        override suspend fun remember(from: SentenceRef?, scored: Attempt.Scored) = Unit
        override suspend fun report() = Loaded.Not(Trouble.GENERAL)
        override suspend fun erase(): Trouble? = null
    }

    @Test
    fun `the example, the own voice and the microphone are never heard together`() {
        shadowOf(context).grantPermissions(RECORD_AUDIO)
        val model = PracticeViewModel(
            articles,
            database.journal(),
            report,
            Days(database, Now()),
            Meanings(context),
            scorer,
            recorder,
            player,
            DataModule.settings(context),
            SavedStateHandle(mapOf("article" to 0, "number" to 0, "of" to 1))
        )
        compose.setContent {
            VoishyTheme {
                PracticeScreen(model, { text, region -> heard += "example $text $region" }, {
                    heard +=
                        "example off"
                }, {})
            }
        }
        fun tap(text: String, wanted: List<String>) {
            heard.clear()
            compose.waitUntilAtLeastOneExists(hasText(text) and isEnabled(), 10_000)
            compose.onNodeWithText(text).performClick()
            compose.waitUntil(10_000) { heard.size >= wanted.size }
            assertEquals(wanted, heard.toList())
        }
        compose.waitUntilAtLeastOneExists(hasText("Selesai") and isEnabled(), 10_000)
        assertEquals("microphone", heard.last())
        compose.onNodeWithText("Selesai").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Contoh"), 10_000)
        // The model writes this last. The database must not be closed before.
        compose.waitUntil(10_000) { runBlocking { database.practice().days().isNotEmpty() } }
        compose.onNodeWithText("Contoh").performScrollTo()
        tap("Contoh", listOf("own voice off", "example nice US"))
        tap("Suara Anda", listOf("example off", "own voice 800"))
        tap("Ulangi", listOf("example off", "own voice off", "microphone"))
    }
}
