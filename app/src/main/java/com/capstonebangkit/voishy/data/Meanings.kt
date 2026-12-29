package com.capstonebangkit.voishy.data

import android.content.Context
import com.capstonebangkit.voishy.R
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Our Indonesian meanings of the words of the articles. A phone in English has none. */
class Meanings @Inject constructor(@param:ApplicationContext private val context: Context) {
    suspend fun all(): Map<String, String> = withContext(Dispatchers.IO) {
        if (context.getString(R.string.language) != "id") return@withContext emptyMap()
        val type = object : TypeToken<Map<String, String>>() {}
        context.assets.open("meanings.json").bufferedReader().use { Gson().fromJson(it, type) }
    }
}
