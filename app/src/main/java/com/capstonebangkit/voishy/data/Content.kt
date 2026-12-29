package com.capstonebangkit.voishy.data

import android.content.Context
import com.google.gson.Gson
import java.io.FileNotFoundException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val FILMS = "films.json"
private const val ARTICLES = "articles.json"

private class FilmFile(val version: Int, val films: List<Film>)

private class ArticleFile(val version: Int, val articles: List<Texts>) {
    class Texts(val id: Int, val title: String, val level: String, val sentences: List<String>)
}

/** Copies the films and articles of the APK into the database. [read] gives null without a file. */
class Content(database: VoishyDatabase, private val read: (file: String) -> String?) {
    /** The online build has no articles in the APK. */
    constructor(database: VoishyDatabase, context: Context) : this(database, { file ->
        try {
            context.assets.open(file).bufferedReader().use { it.readText() }
        } catch (_: FileNotFoundException) {
            null
        }
    })

    private val dao = database.content()

    /** Does nothing if the version of a file is the one that was copied last. */
    suspend fun refresh(): Unit = withContext(Dispatchers.IO) {
        read(FILMS)?.let { Gson().fromJson(it, FilmFile::class.java) }?.let { file ->
            if (file.version != dao.version(FILMS)) {
                dao.replaceFilms(
                    CopiedFile(FILMS, file.version),
                    file.films.mapIndexed { place, film -> film.copy(place = place) }
                )
            }
        }
        read(ARTICLES)?.let { Gson().fromJson(it, ArticleFile::class.java) }?.let { file ->
            if (file.version != dao.version(ARTICLES)) {
                dao.replaceArticles(
                    CopiedFile(ARTICLES, file.version),
                    file.articles.mapIndexed { place, it ->
                        Article(it.id, it.title, it.level, place)
                    },
                    file.articles.flatMap { article ->
                        article.sentences.mapIndexed { number, text ->
                            Sentence(article.id, number, text)
                        }
                    }
                )
            }
        }
    }
}
