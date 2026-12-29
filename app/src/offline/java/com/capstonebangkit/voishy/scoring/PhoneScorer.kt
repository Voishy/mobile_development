package com.capstonebangkit.voishy.scoring

import android.content.ComponentCallbacks2
import android.content.Context
import android.content.res.Configuration
import android.system.Os
import android.util.Log
import com.capstonebangkit.voishy.data.SentenceRef
import com.capstonebangkit.voishy.text.findWords
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.channels.FileChannel.MapMode.READ_ONLY
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** Loads the networks, which takes some seconds. */
fun interface OpenNetworks {
    fun open(): Networks
}

/** The files are not copied to storage. */
class OpenFromApk @Inject constructor(@param:ApplicationContext private val context: Context) :
    OpenNetworks {
    override fun open(): Networks {
        // ONNX Runtime reads it when it is loaded, and then collects nothing for Microsoft.
        Os.setenv("ORT_DISABLE_TELEMETRY", "1", true)
        return OnnxNetworks(map("voishy-listen-int8.onnx"), map("voishy-rate.onnx"))
    }

    private fun map(name: String): ByteBuffer = context.assets.openFd(name).use { file ->
        FileInputStream(file.fileDescriptor).channel
            .map(READ_ONLY, file.startOffset, file.declaredLength)
    }
}

/** Scores on this phone. The networks are loaded for the first recording. */
@Singleton
class PhoneScorer @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val openNetworks: OpenNetworks
) : Scorer {
    private val dictionary by lazy {
        context.assets.open("voishy-words.txt").bufferedReader().useLines(::Dictionary)
    }
    private val model by lazy {
        context.assets.open("voishy-phone.json").bufferedReader().use(PhoneModel::read)
    }

    /** Who holds it may use the [networks]. */
    private val turn = Mutex()
    private var networks: Networks? = null

    /** Android wants the memory, but a recording is being scored. */
    @Volatile
    private var closeSoon = false

    init {
        context.registerComponentCallbacks(object : ComponentCallbacks2 {
            override fun onTrimMemory(level: Int) {
                if (level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND) closeIfIdle()
            }

            override fun onConfigurationChanged(new: Configuration) = Unit

            @Deprecated("Android calls onTrimMemory")
            override fun onLowMemory() = Unit
        })
    }

    override suspend fun check(text: String): Attempt? = withContext(Dispatchers.IO) {
        findWords(text).map { it.text }.distinct().filter { dictionary.sounds(it) == null }
            .ifEmpty { null }?.let { Attempt.UnknownWords(it) }
    }

    override suspend fun score(samples: ShortArray, text: String, from: SentenceRef?): Attempt =
        check(text) ?: try {
            turn.withLock { scoreNow(samples, text) }
        } finally {
            if (closeSoon) closeIfIdle()
        }

    private suspend fun scoreNow(samples: ShortArray, text: String): Attempt =
        withContext(Dispatchers.Default) {
            val ready = networks ?: orNull { openNetworks.open() }
            networks = ready
            if (ready == null) return@withContext Attempt.Failed(Trouble.MODEL)
            val words = findWords(text)
            val sounds = words.map { checkNotNull(dictionary.sounds(it.text)) }
            orNull { ready.score(samples, words, sounds, model) } ?: run {
                close()
                Attempt.Failed(Trouble.GENERAL)
            }
        }

    /** Null if the phone could not do it, above all for want of memory. */
    private fun <T> orNull(work: () -> T): T? = try {
        work()
    } catch (e: Throwable) {
        if (e !is Exception && e !is LinkageError && e !is OutOfMemoryError) throw e
        Log.w("PhoneScorer", e)
        null
    }

    private fun closeIfIdle() {
        closeSoon = true
        if (!turn.tryLock()) return
        close()
        closeSoon = false
        turn.unlock()
    }

    private fun close() {
        networks?.close()
        networks = null
    }
}
