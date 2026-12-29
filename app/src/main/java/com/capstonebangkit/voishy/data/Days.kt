package com.capstonebangkit.voishy.data

import javax.inject.Inject

private const val DAYS = 7

/** Counts the practices of the last seven days, in both builds. */
class Days @Inject constructor(database: VoishyDatabase, private val now: Now) {
    private val dao = database.practice()

    suspend fun count() {
        val today = today()
        dao.count(today, oldest = today - DAYS + 1)
    }

    /** Today is last. */
    suspend fun week(): List<Int> {
        val practices = dao.days().associate { it.date to it.practices }
        val today = today()
        return List(DAYS) { practices[today - DAYS + 1 + it] ?: 0 }
    }

    private fun today() = now().toLocalDate().toEpochDay()
}
