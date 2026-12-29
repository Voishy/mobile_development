package com.capstonebangkit.voishy.server

import com.capstonebangkit.voishy.data.Loaded
import com.capstonebangkit.voishy.data.Now
import com.capstonebangkit.voishy.data.Practice
import com.capstonebangkit.voishy.data.Report
import com.capstonebangkit.voishy.data.ReportSource
import com.capstonebangkit.voishy.data.SentenceRef
import com.capstonebangkit.voishy.data.VoishyDatabase
import com.capstonebangkit.voishy.data.Week
import com.capstonebangkit.voishy.scoring.Attempt
import com.capstonebangkit.voishy.scoring.Trouble
import java.time.LocalDate
import javax.inject.Inject

/** The server counts each score by itself and makes the report. */
class ServerReport @Inject constructor(
    private val server: Server,
    private val articles: ServerArticles,
    private val database: VoishyDatabase,
    private val now: Now
) : ReportSource {
    /** Only for the last score of a sentence, which the server does not give. */
    override suspend fun remember(from: SentenceRef?, scored: Attempt.Scored) {
        val article = from?.let { articles.one(it.article) as? Loaded.Ready } ?: return
        val sentence = article.value.sentences.getOrNull(from.number) ?: return
        val at = now().toInstant().toEpochMilli()
        database.practice()
            .add(Practice(at, scored.score, from.article, sentence.text), emptyList())
    }

    override suspend fun report(): Loaded<Report> {
        val answer = server.ask({ report(it) }) { body ->
            checkNotNull(body).run {
                Report(
                    practices,
                    finished,
                    weeks.map { Week(LocalDate.parse(it.start), it.practices, it.score) },
                    words
                )
            }
        }
        return when (answer) {
            is Answer.Bad -> Loaded.Not(answer.problem.why)
            is Answer.Good -> Loaded.Ready(answer.value)
        }
    }

    /** The account goes first: if that fails, the user still has all data and can try again. */
    override suspend fun erase(): Trouble? =
        server.erase() ?: null.also { database.practice().erase() }
}
