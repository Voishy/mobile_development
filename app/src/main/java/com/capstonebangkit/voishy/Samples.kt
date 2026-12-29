package com.capstonebangkit.voishy

import com.capstonebangkit.voishy.data.Report
import com.capstonebangkit.voishy.data.WeakWord
import com.capstonebangkit.voishy.data.Week
import com.capstonebangkit.voishy.scoring.Attempt
import com.capstonebangkit.voishy.scoring.SoundScore
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.scoring.WordScore
import com.capstonebangkit.voishy.text.findWords
import com.capstonebangkit.voishy.ui.screen.articles.ArticleState
import com.capstonebangkit.voishy.ui.screen.articles.ArticleTitle
import com.capstonebangkit.voishy.ui.screen.articles.ReadSentence
import com.capstonebangkit.voishy.ui.screen.films.Draft
import com.capstonebangkit.voishy.ui.screen.films.EntryState
import com.capstonebangkit.voishy.ui.screen.films.EntryTitle
import com.capstonebangkit.voishy.ui.screen.films.Film
import com.capstonebangkit.voishy.ui.screen.films.FilmState
import com.capstonebangkit.voishy.ui.screen.onboarding.FIRST_SENTENCE
import com.capstonebangkit.voishy.ui.screen.report.ReportState
import java.time.LocalDate

/** Fixed data for screens that have no real source yet. Goes with the last of them. */
object Samples {
    val sentences = listOf(
        FIRST_SENTENCE,
        "I think the weather is nice today",
        "Could you say that again, please?",
        "She sells fresh bread near the river.",
        "I would rather walk than take the bus.",
        "Thank you for listening to my story."
    )
    val loudness = listOf(.15f, .45f, .8f, .4f, .65f, 1f, .4f, .6f, .2f)

    /** Another kind of result for each sentence, to see them all. */
    fun attempt(number: Int): Attempt = when (number) {
        1 -> scored(number, 7.8, "think")
        3 -> scored(number, 5.4, "fresh", "bread", "river")
        4 -> Attempt.Unclear
        5 -> Attempt.Failed(Trouble.NO_SERVER)
        else -> scored(number, 8.6)
    }

    val articles = listOf(
        ArticleTitle(1, "Asking for help", "A1", finished = true, place = 0),
        ArticleTitle(2, "A small talk", "A2", finished = false, place = 1),
        ArticleTitle(3, "Speaking up in class", "B1", finished = false, place = 2)
    )
    val article = ArticleState(
        "Asking for help",
        "A1",
        listOf(
            ReadSentence("Can you help me, please?", 7.8),
            ReadSentence("I cannot find the station.", 5.4),
            ReadSentence("Is it far from here?", null)
        ),
        place = 0
    )

    val films = listOf(
        Film("the-kings-speech", "The King's Speech", 2010, "Tom Hooper", 0),
        Film("arrival", "Arrival", 2016, "Denis Villeneuve", 1),
        Film("paddington-2", "Paddington 2", 2017, "Paul King", 2)
    )

    fun film(slug: String?) = FilmState(
        films.firstOrNull { it.slug == slug } ?: films[0],
        "A shy person has to speak in front of many people. A good friend helps.",
        if (slug == films[0].slug) listOf(entry) else emptyList()
    )

    private val entry = EntryTitle(
        1,
        LocalDate.of(2026, 12, 29),
        8,
        "His fear felt real, and I liked his friend the most."
    )

    fun entry(film: FilmState, id: Long?): EntryState {
        val saved = film.entries.firstOrNull { it.id == id }
        val today = LocalDate.now()
        return EntryState(
            film.film.title,
            film.film.credits,
            saved?.run { Draft(watchedOn, stars, review) } ?: Draft(today, null, ""),
            saved != null,
            today,
            spokenScore = saved?.let { 7.8 }
        )
    }

    val week = listOf(2, 0, 3, 1, 0, 5, 1)

    val report = ReportState(
        Report(
            practices = 14,
            finished = setOf(1),
            weeks = List(12) { number ->
                val practices = listOf(0, 0, 0, 2, 0, 3, 1, 0, 2, 0, 1, 5)[number]
                Week(
                    LocalDate.of(2026, 10, 12).plusWeeks(number.toLong()),
                    practices,
                    if (practices == 0) null else 6.0 + number * 0.2
                )
            },
            words = listOf(WeakWord("bread", 4.2, 3), WeakWord("think", 5.1, 1))
        ),
        finished = listOf("Asking for help")
    )

    val meanings = mapOf(
        "think" to "berpikir",
        "weather" to "cuaca",
        "nice" to "bagus",
        "today" to "hari ini",
        "fresh" to "segar",
        "bread" to "roti",
        "river" to "sungai"
    )

    private val sounds = mapOf(
        "think" to listOf(
            SoundScore("TH", 3.1),
            SoundScore("IH", 6.4),
            SoundScore("NG", 6.0),
            SoundScore("K", 6.8)
        ),
        "bread" to listOf(
            SoundScore("B", 6.2),
            SoundScore("R", 5.0),
            SoundScore("EH", 3.6),
            SoundScore("D", 4.1)
        )
    )

    private fun scored(number: Int, score: Double, vararg weak: String) = Attempt.Scored(
        score,
        findWords(sentences[number]).mapIndexed { at, word ->
            val marked = word.text in weak
            WordScore(
                word.text,
                word.start,
                word.end,
                if (marked) 5.1 else (score + at * 7 % 5 * 0.3).coerceIn(6.0, 10.0),
                marked,
                sounds[word.text].orEmpty()
            )
        }
    )
}
