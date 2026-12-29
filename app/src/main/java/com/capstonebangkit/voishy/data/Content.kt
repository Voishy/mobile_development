package com.capstonebangkit.voishy.data

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import java.io.FileNotFoundException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val FILMS = "films.json"
private const val ARTICLES = "articles.json"
private const val THEMES = "themes.json"

private class FilmFile(val version: Int, val films: List<Film>)

private class ArticleFile(val version: Int, val articles: List<Texts>) {
    class Texts(
        val id: Int,
        val title: String,
        val level: String,
        val kind: Kind?,
        val paragraphs: List<List<String>>,
        val hard: List<HardWord>
    )
}

private class ThemeFile(val version: Int, val themes: List<Theme>) {
    class Theme(val id: Int, val title: String, val region: Region?, val sentences: List<String>)
}

/** Copies the films, articles and themes of the APK into the database. [read] gives null without a file. */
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
    private val lock = Mutex()
    private var fresh = false

    /**
     * Whoever reads content waits here for the first [refresh]. After an error the old content
     * stays, and the next reader tries again.
     */
    suspend fun ready() = lock.withLock {
        if (fresh) return@withLock
        try {
            refresh()
            fresh = true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w("Voishy", "Content not copied", e)
        }
    }

    suspend fun films(): List<Film> {
        ready()
        return dao.films()
    }

    suspend fun film(slug: String): Film? = films().firstOrNull { it.slug == slug }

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
                    themes = false,
                    file.articles.mapIndexed { place, it ->
                        Article(it.id, it.title, it.level, place, it.kind ?: Kind.ARTICLE)
                    },
                    file.articles.flatMap { article ->
                        article.paragraphs.flatMapIndexed { paragraph, texts ->
                            texts.map { it to paragraph }
                        }.mapIndexed { number, (text, paragraph) ->
                            Sentence(article.id, number, text, paragraph)
                        }
                    },
                    file.articles.flatMap { article ->
                        article.hard.map { it.copy(article = article.id) }
                    }
                )
            }
        }
        read(THEMES)?.let { Gson().fromJson(it, ThemeFile::class.java) }?.let { file ->
            if (file.version != dao.version(THEMES)) {
                dao.replaceArticles(
                    CopiedFile(THEMES, file.version),
                    themes = true,
                    file.themes.mapIndexed { place, it ->
                        Article(it.id, it.title, "", place, Kind.THEME, it.region)
                    },
                    file.themes.flatMap { theme ->
                        theme.sentences.mapIndexed { number, it -> Sentence(theme.id, number, it) }
                    },
                    emptyList()
                )
            }
        }
    }
}
