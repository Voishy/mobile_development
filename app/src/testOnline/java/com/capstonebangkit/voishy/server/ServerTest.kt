package com.capstonebangkit.voishy.server

import androidx.datastore.preferences.core.edit
import com.capstonebangkit.voishy.scoring.Trouble
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
class ServerTest {
    @get:Rule
    val fake = FakeServer()

    private suspend fun Server.titles() = ask({ articles(it) }) { checkNotNull(it).size }

    private suspend fun Server.why() = (titles() as Answer.Bad).problem.why

    @Test
    fun `without an address nothing is sent`() = runBlocking {
        assertEquals(Trouble.NO_SERVER, fake.server("").why())
        assertNull(fake.server("").erase())
        assertTrue(fake.requests.isEmpty())
    }

    @Test
    fun `the phone registers once and keeps its key`() = runBlocking {
        assertTrue(fake.server().titles() is Answer.Good)
        assertTrue(fake.server().titles() is Answer.Good)
        assertEquals(listOf("POST /v1/devices", "GET /v1/articles", "GET /v1/articles"), fake.paths)
        assertEquals(listOf("android-id"), fake.numbers)
    }

    @Test
    fun `two first requests at once register once`() = runBlocking {
        val server = fake.server()
        List(8) { async(Dispatchers.IO) { server.titles() } }.awaitAll()
            .forEach { assertTrue(it is Answer.Good) }
        assertEquals(1, fake.numbers.size)
    }

    @Test
    fun `an unknown phone registers again and repeats once`() = runBlocking {
        val server = fake.server()
        server.titles()
        fake.numbers += "someone else"
        assertTrue(server.titles() is Answer.Good)
        assertEquals("android-id", fake.numbers.last())
        fake.requests.clear()
        fake.answer = { problem(401, "device_unknown") }
        assertEquals(Trouble.GENERAL, server.why())
        assertEquals(listOf("GET /v1/articles", "POST /v1/devices", "GET /v1/articles"), fake.paths)
    }

    @Test
    fun `a faulty number is replaced by a random one that stays`() = runBlocking {
        fake.faulty = "android-id"
        val server = fake.server()
        assertTrue(server.titles() is Answer.Good)
        fake.numbers += "someone else"
        server.titles()
        assertEquals(fake.numbers.first(), fake.numbers.last())
        UUID.fromString(fake.numbers.first())
        Unit
    }

    @Test
    fun `each problem has its message`() = runBlocking {
        val server = fake.server()
        for ((status, code, why) in listOf(
            Triple(403, "device_blocked", Trouble.BLOCKED),
            Triple(404, "not_found", Trouble.GONE),
            Triple(429, "too_many_requests", Trouble.LIMIT),
            Triple(503, "server_busy", Trouble.BUSY),
            Triple(500, "internal_error", Trouble.GENERAL),
            // Not about this phone or this article.
            Triple(403, "invalid_request", Trouble.GENERAL),
            Triple(404, "invalid_request", Trouble.GENERAL)
        )) {
            fake.answer = { problem(status, code) }
            assertEquals(why, server.why())
        }
    }

    @Test
    fun `answers that are not from the server do not close the app`() = runBlocking {
        val server = fake.server()
        fake.answer = { json(503, "<html>down</html>") }
        assertEquals(Trouble.BUSY, server.why())
        fake.answer = { json(502, "") }
        assertEquals(Trouble.GENERAL, server.why())
        fake.answer = { json(200, "\"a page\"") }
        assertEquals(Trouble.GENERAL, server.why())
        fake.answer = { json(200, "<html>log in to the wifi</html>") }
        assertTrue(server.titles() is Answer.Bad)
    }

    @Test
    fun `no connection`() = runBlocking {
        val server = fake.server()
        server.titles()
        fake.web.close()
        assertEquals(Trouble.NO_CONNECTION, server.why())
        assertEquals(Trouble.NO_CONNECTION, server.erase())
        // The account is still there for another try.
        assertEquals(Trouble.NO_CONNECTION, server.erase())
    }

    @Test
    fun `erases the account and forgets the key`() = runBlocking {
        val server = fake.server()
        server.titles()
        fake.requests.clear()
        fake.answer = { json(204, "") }
        assertNull(server.erase())
        assertEquals(listOf("DELETE /v1/device"), fake.paths)
        assertTrue(fake.store.data.value.asMap().isEmpty())
    }

    /** After a new installation the key is gone, but the server still knows the phone. */
    @Test
    fun `an account without a key on the phone is erased too`() = runBlocking {
        fake.server().titles()
        fake.store.edit { it.clear() }
        fake.requests.clear()
        fake.answer = { json(204, "") }
        assertNull(fake.server().erase())
        assertEquals(listOf("POST /v1/devices", "DELETE /v1/device"), fake.paths)
        fake.web.close()
        assertEquals(Trouble.NO_CONNECTION, fake.server().erase())
    }

    @Test
    fun `the key and the number are never logged`() = runBlocking {
        fake.answer = { json(200, """[{"id": "key1 android-id"}]""") }
        fake.server().titles()
        val lines = ShadowLog.getLogs().map { "${it.msg} ${it.throwable}" }
        assertTrue(lines.any { "not understood" in it })
        assertTrue(lines.none { "key1" in it || "android-id" in it })
    }
}
