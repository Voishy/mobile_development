package com.capstonebangkit.voishy.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DaysTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database =
        Room.inMemoryDatabaseBuilder(context, VoishyDatabase::class.java).build()
    private var now = ZonedDateTime.parse("2026-12-31T23:59:00+07:00[Asia/Jakarta]")
    private val days = Days(database, Now { now })

    @After
    fun close() = database.close()

    @Test
    fun `a new day starts at midnight on this phone`() = runBlocking {
        days.count()
        days.count()
        now = now.plusMinutes(2)
        assertEquals(listOf(0, 0, 0, 0, 0, 2, 0), days.week())
        days.count()
        assertEquals(listOf(0, 0, 0, 0, 0, 2, 1), days.week())
    }

    @Test
    fun `older days are forgotten`() = runBlocking {
        days.count()
        now = now.plusDays(6)
        days.count()
        assertEquals(listOf(1, 0, 0, 0, 0, 0, 1), days.week())
        now = now.plusDays(1)
        days.count()
        assertEquals(listOf(0, 0, 0, 0, 0, 1, 1), days.week())
        assertEquals(2, database.practice().days().size)
    }

    @Test
    fun `erasing empties the days`() = runBlocking {
        days.count()
        database.practice().erase()
        assertEquals(List(7) { 0 }, days.week())
    }

    @Test
    fun `the article changes each day and starts again`() {
        val day = LocalDate.of(1970, 1, 1)
        val shown = List(4) { listOf("a", "b", "c").ofDay(day.plusDays(it.toLong())) }
        assertEquals(listOf("a", "b", "c", "a"), shown)
        assertEquals("c", listOf("a", "b", "c").ofDay(day.minusDays(1)))
        assertEquals(null, emptyList<String>().ofDay(day))
    }
}
