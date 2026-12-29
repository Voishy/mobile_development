package com.capstonebangkit.voishy.server

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val NUMBER = stringPreferencesKey("number")
private val KEY = stringPreferencesKey("key")

/**
 * The account of this phone on the server. Whoever knows the number or the key can open it, so
 * they are never logged.
 */
class Account(
    private val store: DataStore<Preferences>,
    private val androidId: () -> String?,
    private val api: ServerApi
) {
    /** Each registration ends the key before it, so only one runs at a time. */
    private val lock = Mutex()

    /** The key, or a new one in place of the one that the server [refused]. */
    suspend fun key(refused: String? = null): String = lock.withLock {
        val saved = store.data.first()
        saved[KEY]?.takeIf { it != refused } ?: register(saved[NUMBER])
    }

    private suspend fun register(saved: String?): String {
        var number = saved ?: androidId() ?: random()
        var answer = api.register(NewPhone(number))
        var problem = if (answer.isSuccessful) null else answer.problem()
        if (problem?.code == "invalid_request") {
            // Some old phones share a faulty number.
            number = random()
            answer = api.register(NewPhone(number))
            problem = if (answer.isSuccessful) null else answer.problem()
        }
        if (problem != null) throw Refused(problem)
        val key = checkNotNull(answer.body()).key
        store.edit {
            it[NUMBER] = number
            it[KEY] = key
        }
        return key
    }

    suspend fun forget() {
        store.edit { it.clear() }
    }

    private fun random() = UUID.randomUUID().toString()
}

/** The server gives this phone no account. */
class Refused(val problem: Problem) : Exception()
