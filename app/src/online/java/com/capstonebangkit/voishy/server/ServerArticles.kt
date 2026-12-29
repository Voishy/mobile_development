package com.capstonebangkit.voishy.server

import com.capstonebangkit.voishy.data.Article
import com.capstonebangkit.voishy.data.ArticleSource
import com.capstonebangkit.voishy.data.ArticleText
import com.capstonebangkit.voishy.data.Kind
import com.capstonebangkit.voishy.data.Loaded
import com.capstonebangkit.voishy.data.Now
import com.capstonebangkit.voishy.data.ReadSentence
import com.capstonebangkit.voishy.data.Region
import com.capstonebangkit.voishy.data.VoishyDatabase
import com.capstonebangkit.voishy.scoring.Trouble
import java.time.ZonedDateTime
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The articles that the admin of the server wrote. One view of the home screen reads the list
 * several times, and the server allows 60 requests a minute: the list is kept for a minute, and
 * a text while the app is open.
 */
@Singleton
class ServerArticles @Inject constructor(
    private val server: Server,
    private val database: VoishyDatabase,
    private val now: Now
) : ArticleSource {
    private val lock = Mutex()
    private var list: List<Article>? = null
    private var until: ZonedDateTime? = null
    private val texts = ConcurrentHashMap<Int, ArticleBody>()

    override suspend fun all(): Loaded<List<Article>> = lock.withLock {
        list?.takeIf { now() < until }?.let { return Loaded.Ready(it) }
        val answer = server.ask({ articles(it) }) { titles ->
            checkNotNull(titles).map { Article(it.id, it.title, it.level, it.id, Kind.ARTICLE) }
        }
        when (answer) {
            is Answer.Bad -> Loaded.Not(answer.problem.why)

            is Answer.Good -> if (answer.value.isEmpty()) {
                Loaded.Not(Trouble.GENERAL)
            } else {
                list = answer.value
                until = now().plusMinutes(1)
                Loaded.Ready(answer.value)
            }
        }
    }

    /** The server has no sentences for each region. */
    override suspend fun themes(region: Region) = all()

    override suspend fun one(id: Int): Loaded<ArticleText> {
        val text = texts[id] ?: when (
            val answer = server.ask({ article(it, id) }) { checkNotNull(it) }
        ) {
            is Answer.Bad -> {
                if (answer.problem.why == Trouble.GONE) lock.withLock { list = null }
                return Loaded.Not(answer.problem.why)
            }

            is Answer.Good -> answer.value.also { texts[id] = it }
        }
        // The server gives no score for each sentence, so the phone keeps the last one.
        val scores = database.practice().scores(id).associate { it.sentence to it.score }
        return Loaded.Ready(
            ArticleText(
                text.title,
                text.level,
                text.sentences.sortedBy {
                    it.number
                }.map { ReadSentence(it.text, scores[it.text]) },
                id
            )
        )
    }
}
