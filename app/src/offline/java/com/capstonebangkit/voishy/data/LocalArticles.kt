package com.capstonebangkit.voishy.data

import com.capstonebangkit.voishy.scoring.Trouble
import javax.inject.Inject

/** The articles of the APK, with the scores on this phone. */
class LocalArticles @Inject constructor(
    private val database: VoishyDatabase,
    private val content: Content
) : ArticleSource {
    override suspend fun all(): Loaded<List<Article>> {
        content.ready()
        val articles = database.content().articles()
        return if (articles.isEmpty()) {
            Loaded.Not(Trouble.GENERAL)
        } else {
            Loaded.Ready(articles)
        }
    }

    override suspend fun one(id: Int): Loaded<ArticleText> {
        content.ready()
        val article = database.content().articles().firstOrNull { it.id == id }
            ?: return Loaded.Not(Trouble.GONE)
        return Loaded.Ready(
            ArticleText(
                article.title,
                article.level,
                database.practice().lastScores(id),
                article.place,
                article.kind,
                database.content().hard(id)
            )
        )
    }
}
