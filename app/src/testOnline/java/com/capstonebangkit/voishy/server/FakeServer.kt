package com.capstonebangkit.voishy.server

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import org.junit.rules.ExternalResource

fun json(code: Int, body: String, wait: Int? = null) = MockResponse.Builder().code(code).body(body)
    .apply { if (wait != null) addHeader("Retry-After", wait) }.build()

fun problem(status: Int, code: String, wait: Int? = null, words: String = "[]") = json(
    status,
    """{"title": "", "status": $status, "detail": "", "code": "$code", "words": $words}""",
    wait
)

/** Gives a new key at each registration, and only the last one is good, as on the real server. */
class FakeServer : ExternalResource() {
    val web = MockWebServer()
    val requests = CopyOnWriteArrayList<RecordedRequest>()
    val numbers = CopyOnWriteArrayList<String>()
    var answer: (path: String) -> MockResponse = { json(200, "[]") }
    var faulty: String? = null
    val store = MemoryStore()

    val paths get() = requests.map { "${it.method} ${it.url.encodedPath}" }

    fun server(address: String = web.url("/").toString()) = Server(address, store) { "android-id" }

    override fun before() {
        web.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                requests += request
                if (request.url.encodedPath == "/v1/devices") {
                    val number = checkNotNull(request.body).utf8().substringAfter(":\"").dropLast(2)
                    if (number == faulty) return problem(422, "invalid_request")
                    numbers += number
                    return json(201, """{"key": "key${numbers.size}", "blocked": false}""")
                }
                if (request.headers["Authorization"] != "Bearer key${numbers.size}") {
                    return problem(401, "device_unknown")
                }
                val answer = answer(request.url.encodedPath)
                // The key of an erased account is not good any more.
                if (request.method == "DELETE" && answer.code < 300) numbers += "nobody"
                return answer
            }
        }
        web.start()
    }

    override fun after() = web.close()
}

class MemoryStore : DataStore<Preferences> {
    private val lock = Mutex()
    override val data = MutableStateFlow(emptyPreferences())
    override suspend fun updateData(transform: suspend (Preferences) -> Preferences) =
        lock.withLock { transform(data.value).also { data.value = it } }
}
