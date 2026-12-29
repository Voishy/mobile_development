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

/** The museum shows the speech of the app of 2023. A theme has everyday sentences. */
enum class Kind { ARTICLE, MUSEUM, THEME }

/** Whose words and situations a theme has. */
enum class Region { US, UK, AUS }

/** Without a [region] it is for all of them. */
@Entity
data class Article(
    @PrimaryKey val id: Int,
    val title: String,
    val level: String,
    val place: Int,
    val kind: Kind = Kind.ARTICLE,
    val region: Region? = null
)

/** The first [number] of an article is 0, and it counts through all paragraphs. */
@Entity(primaryKeys = ["article", "number"])
data class Sentence(val article: Int, val number: Int, val text: String, val paragraph: Int = 0)

/** The [word] is in lower case. [meaning] and [note] are Indonesian. */
@Entity(primaryKeys = ["article", "word"])
data class HardWord(val article: Int, val word: String, val meaning: String, val note: String)

val Film.credits get() = "$year, $director"

/** Which version of a content file was copied last. */
@Entity
data class CopiedFile(@PrimaryKey val name: String, val version: Int)

@Dao
abstract class ContentDao {
    @Query("SELECT * FROM Film ORDER BY place")
    abstract suspend fun films(): List<Film>

    /** With the museum, without the themes. */
    @Query("SELECT * FROM Article WHERE kind != 'THEME' ORDER BY place")
    abstract suspend fun articles(): List<Article>

    /** Those of the [region] and those of all. */
    @Query(
        "SELECT * FROM Article WHERE kind = 'THEME' AND (region IS NULL OR region = :region) " +
            "ORDER BY place"
    )
    abstract suspend fun themes(region: Region): List<Article>

    /** Of any kind. */
    @Query("SELECT * FROM Article WHERE id = :id")
    abstract suspend fun article(id: Int): Article?

    @Query("SELECT * FROM Sentence WHERE article = :article ORDER BY number")
    abstract suspend fun sentences(article: Int): List<Sentence>

    @Query("SELECT * FROM HardWord WHERE article = :article ORDER BY word")
    abstract suspend fun hard(article: Int): List<HardWord>

    @Query("SELECT version FROM CopiedFile WHERE name = :file")
    abstract suspend fun version(file: String): Int?

    @Transaction
    open suspend fun replaceFilms(copied: CopiedFile, films: List<Film>) {
        deleteFilms()
        addFilms(films)
        save(copied)
    }

    /** The [themes] or the others: each has its own file. */
    @Transaction
    open suspend fun replaceArticles(
        copied: CopiedFile,
        themes: Boolean,
        articles: List<Article>,
        sentences: List<Sentence>,
        hard: List<HardWord>
    ) {
        deleteHard(themes)
        deleteSentences(themes)
        deleteArticles(themes)
        addArticles(articles)
        addSentences(sentences)
        addHard(hard)
        save(copied)
    }

    @Query("DELETE FROM Film")
    protected abstract suspend fun deleteFilms()

    @Query("DELETE FROM Article WHERE (kind = 'THEME') = :themes")
    protected abstract suspend fun deleteArticles(themes: Boolean)

    @Query(
        "DELETE FROM Sentence WHERE article IN " +
            "(SELECT id FROM Article WHERE (kind = 'THEME') = :themes)"
    )
    protected abstract suspend fun deleteSentences(themes: Boolean)

    @Query(
        "DELETE FROM HardWord WHERE article IN " +
            "(SELECT id FROM Article WHERE (kind = 'THEME') = :themes)"
    )
    protected abstract suspend fun deleteHard(themes: Boolean)

    @Insert
    protected abstract suspend fun addFilms(films: List<Film>)

    @Insert
    protected abstract suspend fun addArticles(articles: List<Article>)

    @Insert
    protected abstract suspend fun addSentences(sentences: List<Sentence>)

    @Insert
    protected abstract suspend fun addHard(hard: List<HardWord>)

    @Upsert
    protected abstract suspend fun save(copied: CopiedFile)
}

@Database(
    [
        Film::class,
        Article::class,
        Sentence::class,
        HardWord::class,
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
