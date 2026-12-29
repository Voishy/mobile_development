package com.capstonebangkit.voishy.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class JournalTest {
    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext<Context>(),
        VoishyDatabase::class.java
    ).build()
    private val journal = database.journal()

    @After
    fun close() = database.close()

    private suspend fun reviews(film: String = "arrival") = journal.of(film).map { it.review }

    private suspend fun only() = journal.of("arrival").single()

    @Test
    fun `a film has several entries, the newest day first`() = runBlocking {
        journal.save(Entry("arrival", 100, 7, "Second"))
        journal.save(Entry("arrival", 90, null, "First"))
        journal.save(Entry("arrival", 100, 8, "Third, on the same day"))
        journal.save(Entry("paddington-2", 95, 10, "Another film"))
        assertEquals(listOf("Third, on the same day", "Second", "First"), reviews())
        assertEquals(listOf("Another film"), reviews("paddington-2"))
    }

    @Test
    fun `any review can be kept`() = runBlocking {
        val all = listOf("   ", "😀", "42", "Filmnya bagus sekali", "")
        all.forEach { journal.save(Entry("arrival", 100, null, it)) }
        assertEquals(all.reversed(), reviews())
    }

    @Test
    fun `a new version of the films leaves the entries alone`() = runBlocking {
        fun films(version: Int, slug: String) = """{"version": $version, "films": [{"slug": "$slug",
            "title": "A", "year": 2000, "director": "B", "summary": "C"}]}"""
        var file = films(1, "arrival")
        val content = Content(database) { if (it == "films.json") file else null }
        content.refresh()
        journal.save(Entry("arrival", 100, 7, "Good."))
        file = films(2, "paddington-2")
        content.refresh()
        assertEquals(listOf("Good."), reviews())
    }

    @Test
    fun `only a changed review loses its score`() = runBlocking {
        journal.save(Entry("arrival", 100, 7, "Good."))
        journal.spoken(only().id, "Good.", 7.5)
        journal.save(only().copy(watchedOn = 99, stars = null, spokenScore = null))
        assertEquals(Entry("arrival", 99, null, "Good.", 7.5, only().id), only())
        journal.save(only().copy(review = "Very good."))
        assertEquals("Very good.", only().review)
        assertNull(only().spokenScore)
    }

    @Test
    fun `a score of an older review is not kept`() = runBlocking {
        journal.save(Entry("arrival", 100, 7, "Good."))
        journal.save(only().copy(review = "Very good."))
        journal.spoken(only().id, "Good.", 7.5)
        assertNull(only().spokenScore)
    }

    @Test
    fun `one entry is deleted, or all with the rest of the data`() = runBlocking {
        repeat(3) { journal.save(Entry("arrival", 100L + it, 7, "$it")) }
        journal.delete(journal.of("arrival").first().id)
        assertEquals(listOf("1", "0"), reviews())
        database.practice().erase()
        assertEquals(emptyList<String>(), reviews())
    }
}
