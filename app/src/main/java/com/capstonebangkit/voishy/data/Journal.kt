package com.capstonebangkit.voishy.data

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query

/** One time that the user watched a [film]. */
@Entity
data class Entry(
    /** The slug. The entry stays if a new version of the app does not have the film. */
    val film: String,
    /** Days since 1970. */
    val watchedOn: Long,
    /** Half stars from 1 to 10. */
    val stars: Int?,
    val review: String,
    /** The average of the last complete reading of this [review]. */
    val spokenScore: Double? = null,
    /** 0 for a new entry. */
    @PrimaryKey(autoGenerate = true) val id: Long = 0
)

@Dao
abstract class Journal {
    @Query("SELECT * FROM Entry WHERE film = :film ORDER BY watchedOn DESC, id DESC")
    abstract suspend fun of(film: String): List<Entry>

    @Query("SELECT * FROM Entry WHERE id = :id")
    abstract suspend fun one(id: Long): Entry?

    /** Adds a new entry or changes an old one, whose score stays as long as its review. */
    suspend fun save(entry: Entry) = if (entry.id == 0L) {
        add(entry)
    } else {
        change(entry.id, entry.watchedOn, entry.stars, entry.review)
    }

    @Query("DELETE FROM Entry WHERE id = :id")
    abstract suspend fun delete(id: Long)

    /** Does nothing if the entry has another [review] by now. */
    @Query("UPDATE Entry SET spokenScore = :average WHERE id = :id AND review = :review")
    abstract suspend fun spoken(id: Long, review: String, average: Double)

    @Insert
    protected abstract suspend fun add(entry: Entry)

    @Query(
        "UPDATE Entry SET spokenScore = CASE WHEN review = :review THEN spokenScore END, " +
            "watchedOn = :watchedOn, stars = :stars, review = :review WHERE id = :id"
    )
    protected abstract suspend fun change(id: Long, watchedOn: Long, stars: Int?, review: String)
}
