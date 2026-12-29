package com.capstonebangkit.voishy.server

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.capstonebangkit.voishy.scoring.Trouble
import com.google.gson.Gson
import com.google.gson.JsonParseException
import java.io.IOException
import java.util.concurrent.TimeUnit.SECONDS
import kotlinx.coroutines.CancellationException
import okhttp3.OkHttpClient
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.create

sealed interface Answer<out T> {
    class Good<T>(val value: T) : Answer<T>
    class Bad(val problem: Problem) : Answer<Nothing>
}

/** [wait] is how many seconds the server asks to wait. */
class Problem(
    val why: Trouble,
    val code: String? = null,
    val words: List<String> = emptyList(),
    val wait: Long? = null
)

/** Without an [address] there is no server, and nothing is sent. */
class Server(address: String, store: DataStore<Preferences>, androidId: () -> String?) {
    private val api: ServerApi? = if (address.isEmpty()) {
        null
    } else {
        Retrofit.Builder().baseUrl(address)
            // Two others can be scored first.
            .client(OkHttpClient.Builder().readTimeout(60, SECONDS).build())
            .addConverterFactory(GsonConverterFactory.create())
            .build().create()
    }
    private val account = api?.let { Account(store, androidId, it) }

    val exists get() = api != null

    /** Sends a [request] with the key of this phone and [read]s the answer. */
    suspend fun <B, T> ask(
        request: suspend ServerApi.(key: String) -> Response<B>,
        read: (B?) -> T
    ): Answer<T> {
        if (api == null || account == null) return Answer.Bad(Problem(Trouble.NO_SERVER))
        return try {
            val key = account.key()
            var answer = api.request("Bearer $key")
            if (answer.code() == 401) {
                answer = api.request("Bearer ${account.key(refused = key)}")
            }
            if (answer.isSuccessful) {
                Answer.Good(read(answer.body()))
            } else {
                Answer.Bad(answer.problem())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Refused) {
            Answer.Bad(e.problem)
        } catch (_: IOException) {
            Answer.Bad(Problem(Trouble.NO_CONNECTION))
        } catch (e: RuntimeException) {
            // Only the kind: the message could quote the answer.
            Log.w("Voishy", "Answer of the server not understood: ${e.javaClass.name}")
            Answer.Bad(Problem(Trouble.GENERAL))
        }
    }

    /**
     * Null if there is no account any more. A phone without a key asks for one first, because
     * the server can still know it from before a new installation.
     */
    suspend fun erase(): Trouble? {
        if (account == null) return null
        return when (val answer = ask({ erase(it) }) {}) {
            is Answer.Bad -> answer.problem.why

            is Answer.Good -> {
                account.forget()
                null
            }
        }
    }
}

fun Response<*>.problem(): Problem {
    val body = try {
        Gson().fromJson(errorBody()?.string(), ProblemBody::class.java)
    } catch (_: JsonParseException) {
        null // from something in front of the server
    }
    val why = when {
        body?.code == "device_blocked" -> Trouble.BLOCKED
        body?.code == "not_found" -> Trouble.GONE
        code() == 429 -> Trouble.LIMIT
        code() == 503 -> Trouble.BUSY
        else -> Trouble.GENERAL
    }
    return Problem(why, body?.code, body?.words.orEmpty(), headers()["Retry-After"]?.toLongOrNull())
}
