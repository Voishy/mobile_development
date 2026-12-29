package com.capstonebangkit.voishy.data

import android.util.Log
import com.google.gson.JsonParseException
import java.io.IOException
import retrofit2.HttpException

/** An empty list if there is no connection, an error answer, or one that cannot be read. */
internal suspend fun <T> orEmpty(load: suspend () -> List<T>?): List<T> = try {
    load().orEmpty()
} catch (e: IOException) {
    nothing(e)
} catch (e: HttpException) {
    nothing(e)
} catch (e: JsonParseException) {
    nothing(e)
}

private fun nothing(why: Exception): List<Nothing> {
    Log.w("Voishy", "Nothing loaded", why)
    return emptyList()
}
