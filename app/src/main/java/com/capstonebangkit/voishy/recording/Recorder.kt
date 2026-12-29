package com.capstonebangkit.voishy.recording

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.math.log10
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

/** Samples in a second. */
const val RATE = 16_000

/** 50 ms. */
private const val PIECE = RATE / 20

/** [loudness] is from 0 to 1. */
class Piece(val samples: ShortArray, val loudness: Float)

/** Another app has the microphone, or it does not work. */
class MicrophoneBusy : Exception()

interface Recorder {
    /** Opens the microphone, and releases it when the collection ends. */
    fun record(): Flow<Piece>
}

class Microphone @Inject constructor(@param:ApplicationContext private val context: Context) :
    Recorder {
    // `WithMicrophone` asks for the permission first.
    @SuppressLint("MissingPermission")
    override fun record() = flow {
        val least = AudioRecord.getMinBufferSize(
            RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        val record = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            // Room for a second, if the phone is busy.
            maxOf(least, 2 * RATE)
        )
        try {
            if (record.state != AudioRecord.STATE_INITIALIZED) throw MicrophoneBusy()
            record.startRecording()
            if (record.recordingState != AudioRecord.RECORDSTATE_RECORDING) throw MicrophoneBusy()
            while (true) {
                currentCoroutineContext().ensureActive()
                val samples = ShortArray(PIECE)
                val read = record.read(samples, 0, PIECE)
                if (read <= 0 || isSilenced(record)) throw MicrophoneBusy()
                emit(Piece(samples.copyOf(read), loudness(samples)))
            }
        } finally {
            record.release()
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Android gives silence, not an error, while a call or another app has the microphone.
     * shortcut: Android 8 and 9 do not tell, look for zeros if such a phone gives them.
     */
    private fun isSilenced(record: AudioRecord) = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
        context.getSystemService(AudioManager::class.java).activeRecordingConfigurations.any {
            it.clientAudioSessionId == record.audioSessionId && it.isClientSilenced
        }
}

/** 0 for a quiet room, 1 for a very loud voice, in even steps for the ear. */
internal fun loudness(samples: ShortArray): Float {
    val power = samples.sumOf { it.toDouble() * it } / samples.size.coerceAtLeast(1)
    val decibels = 20 * log10(sqrt(power) / Short.MAX_VALUE + 1e-9)
    return ((decibels + 55) / 45).coerceIn(0.0, 1.0).toFloat()
}
