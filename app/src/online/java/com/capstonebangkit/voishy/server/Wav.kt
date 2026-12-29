package com.capstonebangkit.voishy.server

import com.capstonebangkit.voishy.recording.RATE
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** 16-bit mono [samples] as a WAV file. */
fun wav(samples: ShortArray): ByteArray {
    val bytes = samples.size * 2
    return ByteBuffer.allocate(44 + bytes).order(ByteOrder.LITTLE_ENDIAN).apply {
        put("RIFF".toByteArray()).putInt(36 + bytes).put("WAVEfmt ".toByteArray())
        putInt(16).putShort(1).putShort(1).putInt(RATE).putInt(RATE * 2).putShort(2).putShort(16)
        put("data".toByteArray()).putInt(bytes)
        asShortBuffer().put(samples)
    }.array()
}
