package com.capstonebangkit.voishy.data

import com.capstonebangkit.voishy.scoring.Attempt
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.text.findWords
import java.time.LocalDate
import java.time.ZonedDateTime
import javax.inject.Inject

sealed interface Loaded<out T> {
    data class Ready<T>(val value: T) : Loaded<T>
    data class Not(val why: Trouble) : Loaded<Nothing>
}

/** The first [number] of an article is 0. */
data class SentenceRef(val article: Int, val number: Int)

/** [score] is the last one, null if it is not known. */
data class ReadSentence(val text: String, val score: Double?, val paragraph: Int = 0)

data class ArticleText(
    val title: String,
    val level: String,
    val sentences: List<ReadSentence>,
    val place: Int,
    val kind: Kind = Kind.ARTICLE,
    val hard: List<HardWord> = emptyList()
)

interface ArticleSource {
    /** The articles and the museum. */
    suspend fun all(): Loaded<List<Article>>

    /** The everyday sentences of this region and of all. */
    suspend fun themes(region: Region): Loaded<List<Article>>

    /** Of any kind. */
    suspend fun one(id: Int): Loaded<ArticleText>
}

interface ReportSource {
    /** Keeps the score of a sentence. [from] is null for a text that the user wrote. */
    suspend fun remember(from: SentenceRef?, scored: Attempt.Scored)
    suspend fun report(): Loaded<Report>

    /** Deletes all data of the user. Null if it is done. */
    suspend fun erase(): Trouble?
}

/** The time now, in the time zone that the phone has now. */
class Now(private val read: () -> ZonedDateTime) {
    @Inject
    constructor() : this(ZonedDateTime::now)

    operator fun invoke(): ZonedDateTime = read()
}

/** Another one each day, in their order. */
fun <T> List<T>.ofDay(day: LocalDate): T? =
    if (isEmpty()) null else this[Math.floorMod(day.toEpochDay(), size)]

/**
 * The first sentence with each of the [words], from the themes of all regions and then the
 * articles. A word that none has is left out. When a text cannot be loaded the search ends,
 * because each further try could take ten seconds.
 */
suspend fun ArticleSource.sentencesWith(words: List<String>): Map<String, SentenceRef> {
    if (words.isEmpty()) return emptyMap()
    val found = mutableMapOf<String, SentenceRef>()
    val all = (all() as? Loaded.Ready)?.value ?: return emptyMap()
    val themes = Region.entries.flatMap { (themes(it) as? Loaded.Ready)?.value.orEmpty() }
    for (article in (themes + all).distinct()) {
        if (found.size == words.toSet().size) break
        val text = when (val text = one(article.id)) {
            is Loaded.Ready -> text.value
            is Loaded.Not -> if (text.why == Trouble.GONE) continue else break
        }
        text.sentences.forEachIndexed { number, sentence ->
            for (word in findWords(sentence.text)) {
                if (word.text in words) {
                    found.getOrPut(word.text) { SentenceRef(article.id, number) }
                }
            }
        }
    }
    return words.filter { it in found }.associateWith(found::getValue)
}
