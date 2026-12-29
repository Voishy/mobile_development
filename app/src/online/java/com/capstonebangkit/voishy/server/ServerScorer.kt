package com.capstonebangkit.voishy.server

import com.capstonebangkit.voishy.data.SentenceRef
import com.capstonebangkit.voishy.scoring.Attempt
import com.capstonebangkit.voishy.scoring.Scorer
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.scoring.WordScore
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody

private const val MORE_TRIES = 2

class ServerScorer @Inject constructor(private val server: Server) : Scorer {
    /** The server names unknown words only after a recording. */
    override suspend fun check(text: String): Attempt? =
        if (server.exists) null else Attempt.Failed(Trouble.NO_SERVER)

    override suspend fun score(samples: ShortArray, text: String, from: SentenceRef?): Attempt {
        val audio = MultipartBody.Part.createFormData(
            "audio",
            "recording.wav",
            wav(samples).toRequestBody("audio/wav".toMediaType())
        )
        var tries = 0
        while (true) {
            val answer = server.ask({
                score(
                    it,
                    audio,
                    part(text),
                    from?.let { part(it.article) },
                    from?.let { part(it.number + 1) }
                )
            }) { checkNotNull(it).scored() }
            when (answer) {
                is Answer.Good -> return answer.value

                is Answer.Bad -> {
                    val problem = answer.problem
                    if (problem.why != Trouble.BUSY || tries++ == MORE_TRIES) {
                        return problem.attempt()
                    }
                    delay((problem.wait ?: 10).coerceIn(1, 30).seconds)
                }
            }
        }
    }

    private fun part(value: Any) = value.toString().toRequestBody("text/plain".toMediaType())

    private fun ScoresBody.scored(): Attempt = Attempt.Scored(
        score,
        words.map { WordScore(it.text, it.start, it.end, it.score, it.needsPractice, it.sounds) }
    )

    private fun Problem.attempt() = when (code) {
        "recording_unclear" -> Attempt.Unclear
        "unknown_words" -> Attempt.UnknownWords(words)
        "recording_too_long", "upload_too_large" -> Attempt.TooLong
        else -> Attempt.Failed(why)
    }
}
