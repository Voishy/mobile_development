package com.capstonebangkit.voishy.data

import com.capstonebangkit.voishy.scoring.Attempt
import com.capstonebangkit.voishy.scoring.Trouble
import java.time.DayOfWeek.MONDAY
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters.previousOrSame
import javax.inject.Inject

private const val WEEKS = 12

/** The report is made on this phone from the practices on it. */
class LocalReport @Inject constructor(private val database: VoishyDatabase, private val now: Now) :
    ReportSource {
    private val dao = database.practice()

    override suspend fun remember(from: SentenceRef?, scored: Attempt.Scored) {
        val sentence = from?.let {
            database.content().sentences(it.article).getOrNull(it.number)?.text
        }
        val at = now().toInstant().toEpochMilli()
        // Words of a text that the user wrote are not kept.
        val words = if (from == null) emptyList() else scored.words
        dao.add(
            Practice(at, scored.score, from?.article, sentence),
            words.map { PractisedWord(0, it.text.lowercase(), it.score) }
        )
    }

    override suspend fun report(): Loaded<Report> = Loaded.Ready(
        Report(dao.practices(), dao.finished().toSet(), weeks(), dao.weakWords())
    )

    override suspend fun erase(): Trouble? {
        dao.erase()
        return null
    }

    private suspend fun weeks(): List<Week> {
        val now = now()
        val first = now.toLocalDate().monday().minusWeeks(WEEKS - 1L)
        val practices = dao.since(first.atStartOfDay(now.zone).toInstant().toEpochMilli())
            .groupBy { Instant.ofEpochMilli(it.at).atZone(now.zone).toLocalDate().monday() }
        return List(WEEKS) {
            val start = first.plusWeeks(it.toLong())
            val scores = practices[start].orEmpty().map(Practice::score)
            Week(start, scores.size, if (scores.isEmpty()) null else scores.average())
        }
    }

    private fun LocalDate.monday() = with(previousOrSame(MONDAY))
}
