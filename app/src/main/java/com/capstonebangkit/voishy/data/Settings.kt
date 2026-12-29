package com.capstonebangkit.voishy.data

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.IOException
import kotlinx.coroutines.flow.first

private val ONBOARDED = booleanPreferencesKey("onboarded")
private val REGION = stringPreferencesKey("region")

/** Without storage the app still works. It only shows the first pages again, and is American. */
class Settings(private val store: DataStore<Preferences>) {
    suspend fun onboarded(): Boolean = read(ONBOARDED) == true

    suspend fun saveOnboarded() = save(ONBOARDED, true)

    /** Whose everyday sentences the user practises. */
    suspend fun region(): Region =
        read(REGION).let { name -> Region.entries.firstOrNull { it.name == name } } ?: Region.US

    suspend fun saveRegion(region: Region) = save(REGION, region.name)

    private suspend fun <T> read(key: Preferences.Key<T>): T? = try {
        store.data.first()[key]
    } catch (e: IOException) {
        Log.w("Voishy", "Settings not read", e)
        null
    }

    private suspend fun <T> save(key: Preferences.Key<T>, value: T) {
        try {
            store.edit { it[key] = value }
        } catch (e: IOException) {
            Log.w("Voishy", "Settings not saved", e)
        }
    }
}
