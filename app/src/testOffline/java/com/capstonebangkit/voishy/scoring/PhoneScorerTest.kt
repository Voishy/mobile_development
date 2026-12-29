package com.capstonebangkit.voishy.scoring

import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PhoneScorerTest {
    @Test
    fun `names each unknown word once, before anything is recorded`() = runBlocking {
        val scorer = PhoneScorer(ApplicationProvider.getApplicationContext())
        assertEquals(null, scorer.check("Let’s think!"))
        assertEquals(Attempt.UnknownWords(listOf("42")), scorer.check("42"))
        assertEquals(
            Attempt.UnknownWords(listOf("filmnya", "bagus")),
            scorer.check("Filmnya bagus, bagus.")
        )
    }
}
