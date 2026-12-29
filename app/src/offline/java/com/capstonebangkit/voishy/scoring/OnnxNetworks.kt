package com.capstonebangkit.voishy.scoring

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.nio.ByteBuffer

// The test phone has four fast cores.
private const val THREADS = 4

/** The two files of the model release, each in a direct buffer. */
class OnnxNetworks(listen: ByteBuffer, rate: ByteBuffer) : Networks {
    private val runtime = OrtEnvironment.getEnvironment()
    private val listening = open(listen)
    private val rating = try {
        open(rate)
    } catch (e: Throwable) {
        listening.close()
        throw e
    }

    private fun open(file: ByteBuffer) = OrtSession.SessionOptions().use {
        it.setIntraOpNumThreads(THREADS)
        // Gives the memory of a recording back when it is scored.
        it.setCPUArenaAllocator(false)
        runtime.createSession(file, it)
    }

    override fun listen(wave: FloatArray): Heard =
        listening.answer(mapOf("wave" to arrayOf(wave))) {
            Heard(it.rows("logits"), it.rows("hidden"))
        }

    override fun rate(
        heard: Array<FloatArray>,
        sounds: LongArray,
        doubt: Array<FloatArray>,
        words: Array<FloatArray>
    ): Rated = rating.answer(
        mapOf("heard" to heard, "sounds" to sounds, "doubt" to doubt, "words" to words)
    ) {
        Rated(
            it.value("sound") as FloatArray,
            it.value("word") as FloatArray,
            it.value("total") as Float
        )
    }

    private fun <T> OrtSession.answer(given: Map<String, Any>, read: (OrtSession.Result) -> T): T {
        val tensors = mutableMapOf<String, OnnxTensor>()
        try {
            given.mapValuesTo(tensors) { OnnxTensor.createTensor(runtime, it.value) }
            return run(tensors).use(read)
        } finally {
            tensors.values.forEach { it.close() }
        }
    }

    private fun OrtSession.Result.value(name: String): Any = get(name).get().value

    @Suppress("UNCHECKED_CAST")
    private fun OrtSession.Result.rows(name: String) = value(name) as Array<FloatArray>

    override fun close() {
        listening.close()
        rating.close()
    }
}
