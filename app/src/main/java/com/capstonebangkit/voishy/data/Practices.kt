package com.capstonebangkit.voishy.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction

/**
 * One scored recording. [sentence] is the text in the article, so that a changed sentence has to
 * be read again. Both are null for a text that the user wrote.
 */
@Entity
data class Practice(
    /** Milliseconds since 1970. */
    val at: Long,
    val score: Double,
    val article: Int?,
    val sentence: String?,
    @PrimaryKey(autoGenerate = true) val id: Long = 0
)

@Entity
data class PractisedWord(
    val practice: Long,
    val word: String,
    val score: Double,
    @PrimaryKey(autoGenerate = true) val id: Long = 0
)

data class PastScore(val sentence: String, val score: Double)

/** [date] counts days since 1970. */
@Entity
data class Day(@PrimaryKey val date: Long, val practices: Int)

@Dao
abstract class PracticeDao {
    @Transaction
    open suspend fun add(practice: Practice, words: List<PractisedWord>) {
        val id = addPractice(practice)
        addWords(words.map { it.copy(practice = id) })
    }

    @Query("SELECT COUNT(*) FROM Practice")
    abstract suspend fun practices(): Int

    @Query("SELECT * FROM Practice WHERE at >= :start")
    abstract suspend fun since(start: Long): List<Practice>

    @Query(
        "SELECT word, AVG(score) AS score, COUNT(*) AS times FROM PractisedWord " +
            "GROUP BY word HAVING AVG(score) < 6 ORDER BY AVG(score), word LIMIT 10"
    )
    abstract suspend fun weakWords(): List<WeakWord>

    @Query(
        "SELECT id FROM Article WHERE kind != 'THEME' AND NOT EXISTS (SELECT 1 FROM Sentence " +
            "WHERE Sentence.article = Article.id AND NOT EXISTS (SELECT 1 FROM Practice " +
            "WHERE Practice.article = Article.id AND Practice.sentence = Sentence.text))"
    )
    abstract suspend fun finished(): List<Int>

    @Query(
        "SELECT text, (SELECT score FROM Practice WHERE Practice.article = Sentence.article " +
            "AND Practice.sentence = Sentence.text ORDER BY id DESC LIMIT 1) AS score, " +
            "paragraph FROM Sentence WHERE article = :article ORDER BY number"
    )
    abstract suspend fun lastScores(article: Int): List<ReadSentence>

    /** All that this phone knows, the oldest first. */
    @Query("SELECT sentence, score FROM Practice WHERE article = :article ORDER BY id")
    abstract suspend fun scores(article: Int): List<PastScore>

    /** Forgets the days before [oldest]. */
    @Transaction
    open suspend fun count(today: Long, oldest: Long) {
        start(Day(today, 0))
        countOne(today)
        forget(oldest)
    }

    @Query("SELECT * FROM Day")
    abstract suspend fun days(): List<Day>

    /** All that the user made, the journal too. */
    @Transaction
    open suspend fun erase() {
        erasePractices()
        eraseWords()
        eraseDays()
        eraseEntries()
    }

    @Insert
    protected abstract suspend fun addPractice(practice: Practice): Long

    @Insert
    protected abstract suspend fun addWords(words: List<PractisedWord>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun start(day: Day)

    @Query("UPDATE Day SET practices = practices + 1 WHERE date = :date")
    protected abstract suspend fun countOne(date: Long)

    @Query("DELETE FROM Day WHERE date < :oldest")
    protected abstract suspend fun forget(oldest: Long)

    @Query("DELETE FROM Practice")
    protected abstract suspend fun erasePractices()

    @Query("DELETE FROM PractisedWord")
    protected abstract suspend fun eraseWords()

    @Query("DELETE FROM Day")
    protected abstract suspend fun eraseDays()

    @Query("DELETE FROM Entry")
    protected abstract suspend fun eraseEntries()
}
