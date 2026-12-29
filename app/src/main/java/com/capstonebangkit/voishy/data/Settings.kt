package com.capstonebangkit.voishy.data

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import java.io.IOException
import kotlinx.coroutines.flow.first

private val ONBOARDED = booleanPreferencesKey("onboarded")

/** Without storage the app still works. It only shows the first pages again. */
class Settings(private val store: DataStore<Preferences>) {
    suspend fun onboarded(): Boolean = try {
        store.data.first()[ONBOARDED] == true
    } catch (e: IOException) {
        Log.w("Voishy", "Settings not read", e)
        false
    }

    suspend fun saveOnboarded() {
        try {
            store.edit { it[ONBOARDED] = true }
        } catch (e: IOException) {
            Log.w("Voishy", "Settings not saved", e)
        }
    }
}
