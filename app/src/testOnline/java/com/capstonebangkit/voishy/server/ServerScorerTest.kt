package com.capstonebangkit.voishy.server

import com.capstonebangkit.voishy.data.SentenceRef
import com.capstonebangkit.voishy.scoring.Attempt
import com.capstonebangkit.voishy.scoring.SoundScore
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.scoring.WordScore
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import okio.ByteString.Companion.toByteString
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val SCORES = """{"score": 7.5, "model": "fake", "words": [{"text": "think",
    "start": 2, "end": 7, "score": 5.0, "needs_practice": true,
    "sounds": [{"sound": "TH", "score": 3.5}]}]}"""

@OptIn(ExperimentalCoroutinesApi::class)
class ServerScorerTest {
    @get:Rule
    val fake = FakeServer()

    private val samples = shortArrayOf(1, -2)

    private suspend fun score(from: SentenceRef? = null) =
        ServerScorer(fake.server()).score(samples, "I think 😀", from)

    private fun sent() = checkNotNull(fake.requests.last().body)

    @Test
    fun `a wav file of two samples`() {
        val header = ByteBuffer.wrap(wav(samples)).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(48, header.capacity())
        assertEquals("RIFF", String(wav(samples), 0, 4))
        assertEquals(40, header.getInt(4))
        assertEquals("WAVEfmt ", String(wav(samples), 8, 8))
        assertEquals(16, header.getInt(16))
        assertEquals(listOf(1, 1), listOf(20, 22).map { header.getShort(it).toInt() })
        assertEquals(16_000, header.getInt(24))
        assertEquals(32_000, header.getInt(28))
        assertEquals(listOf(2, 16), listOf(32, 34).map { header.getShort(it).toInt() })
        assertEquals("data", String(wav(samples), 36, 4))
        assertEquals(4, header.getInt(40))
        assertArrayEquals(samples, ShortArray(2) { header.getShort(44 + it * 2) })
    }

    @Test
    fun `a sentence of an article is sent with its place from 1`() = runBlocking {
        fake.answer = { json(200, SCORES) }
        val sounds = listOf(SoundScore("TH", 3.5))
        assertEquals(
            Attempt.Scored(7.5, listOf(WordScore("think", 2, 7, 5.0, true, sounds))),
            score(SentenceRef(7, 0))
        )
        val body = sent()
        assertTrue(body.indexOf(wav(samples).toByteString()) > 0)
        val text = body.utf8()
        for ((name, value) in listOf("text" to "I think 😀", "article" to "7", "sentence" to "1")) {
            val part = text.substringAfter("name=\"$name\"").substringBefore("\r\n--")
            assertEquals(value, part.substringAfter("\r\n\r\n"))
        }
        assertEquals(body.size.toString(), fake.requests.last().headers["Content-Length"])
    }

    @Test
    fun `a review is sent without a place`() = runBlocking {
        fake.answer = { json(200, SCORES) }
        assertTrue(score() is Attempt.Scored)
        val text = sent().utf8()
        assertTrue("name=\"text\"" in text)
        assertFalse("name=\"article\"" in text || "name=\"sentence\"" in text)
    }

    @Test
    fun `a busy server is asked twice more`() = runTest {
        val waits = ArrayDeque(listOf(problem(503, "server_busy", 3), json(503, "")))
        fake.answer = { waits.removeFirstOrNull() ?: json(200, SCORES) }
        assertTrue(score() is Attempt.Scored)
        // 3 seconds as the server asked, and 10 without a time.
        assertEquals(13_000, currentTime)
        fake.requests.clear()
        fake.answer = { problem(503, "server_busy", 9999) }
        assertEquals(Attempt.Failed(Trouble.BUSY), score())
        assertEquals(3, fake.requests.size)
        assertEquals(73_000, currentTime)
    }

    @Test
    fun `the limit is not waited for`() = runTest {
        fake.answer = { problem(429, "too_many_requests", 5) }
        assertEquals(Attempt.Failed(Trouble.LIMIT), score())
        assertEquals(0, currentTime)
    }

    @Test
    fun `what is wrong with a recording`() = runBlocking {
        for ((code, attempt) in listOf(
            "recording_unclear" to Attempt.Unclear,
            "unknown_words" to Attempt.UnknownWords(listOf("blorpt")),
            "recording_too_long" to Attempt.TooLong,
            "text_empty" to Attempt.Failed(Trouble.GENERAL)
        )) {
            fake.answer = { problem(422, code, words = "[\"blorpt\"]") }
            assertEquals(attempt, score())
        }
        fake.answer = { problem(413, "upload_too_large") }
        assertEquals(Attempt.TooLong, score())
    }

    @Test
    fun `without a server nobody records in vain`() = runBlocking {
        assertNull(ServerScorer(fake.server()).check("I think"))
        assertEquals(
            Attempt.Failed(Trouble.NO_SERVER),
            ServerScorer(fake.server("")).check("I think")
        )
    }
}
