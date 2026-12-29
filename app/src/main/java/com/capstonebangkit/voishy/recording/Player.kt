package com.capstonebangkit.voishy.recording

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import javax.inject.Inject

interface Player {
    /** Stops what it played before. */
    fun play(samples: ShortArray)
    fun stop()
}

class Speaker @Inject constructor() : Player {
    private var track: AudioTrack? = null

    override fun play(samples: ShortArray) {
        stop()
        if (samples.isEmpty()) return
        val made = try {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(samples.size * Short.SIZE_BYTES)
                .build()
        } catch (_: UnsupportedOperationException) {
            // The phone has no free track. To hear nothing is better than to end the app.
            return
        }
        track = made
        if (made.write(samples, 0, samples.size) == samples.size) made.play()
    }

    override fun stop() {
        track?.release()
        track = null
    }
}
