package com.capstonebangkit.voishy.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Upsert

/** The [place] in the list also chooses the pattern of the cover. */
@Entity
data class Film(
    @PrimaryKey val slug: String,
    val title: String,
    val year: Int,
    val director: String,
    val summary: String,
    val place: Int
)

@Entity
data class Article(@PrimaryKey val id: Int, val title: String, val level: String, val place: Int)

/** The first [number] of an article is 0. */
@Entity(primaryKeys = ["article", "number"])
data class Sentence(val article: Int, val number: Int, val text: String)

val Film.credits get() = "$year, $director"

/** Which version of a content file was copied last. */
@Entity
data class CopiedFile(@PrimaryKey val name: String, val version: Int)

@Dao
abstract class ContentDao {
    @Query("SELECT * FROM Film ORDER BY place")
    abstract suspend fun films(): List<Film>

    @Query("SELECT * FROM Article ORDER BY place")
    abstract suspend fun articles(): List<Article>

    @Query("SELECT * FROM Sentence WHERE article = :article ORDER BY number")
    abstract suspend fun sentences(article: Int): List<Sentence>

    @Query("SELECT version FROM CopiedFile WHERE name = :file")
    abstract suspend fun version(file: String): Int?

    @Transaction
    open suspend fun replaceFilms(copied: CopiedFile, films: List<Film>) {
        deleteFilms()
        addFilms(films)
        save(copied)
    }

    @Transaction
    open suspend fun replaceArticles(
        copied: CopiedFile,
        articles: List<Article>,
        sentences: List<Sentence>
    ) {
        deleteSentences()
        deleteArticles()
        addArticles(articles)
        addSentences(sentences)
        save(copied)
    }

    @Query("DELETE FROM Film")
    protected abstract suspend fun deleteFilms()

    @Query("DELETE FROM Article")
    protected abstract suspend fun deleteArticles()

    @Query("DELETE FROM Sentence")
    protected abstract suspend fun deleteSentences()

    @Insert
    protected abstract suspend fun addFilms(films: List<Film>)

    @Insert
    protected abstract suspend fun addArticles(articles: List<Article>)

    @Insert
    protected abstract suspend fun addSentences(sentences: List<Sentence>)

    @Upsert
    protected abstract suspend fun save(copied: CopiedFile)
}

@Database(
    [
        Film::class,
        Article::class,
        Sentence::class,
        CopiedFile::class,
        Practice::class,
        PractisedWord::class,
        Day::class,
        Entry::class
    ],
    version = 1
)
abstract class VoishyDatabase : RoomDatabase() {
    abstract fun content(): ContentDao
    abstract fun practice(): PracticeDao
    abstract fun journal(): Journal
}
