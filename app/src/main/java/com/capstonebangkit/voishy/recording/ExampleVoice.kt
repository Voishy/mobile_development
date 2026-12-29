package com.capstonebangkit.voishy.recording

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED
import android.speech.tts.Voice
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Reads English aloud with a voice of the phone. All screens share one. */
@HiltViewModel
class ExampleVoice @Inject constructor(@param:ApplicationContext private val context: Context) :
    ViewModel() {
    /** Starts with the first example. */
    private var engine: TextToSpeech? = null
    private var ready = false

    /** Said as soon as the engine is ready. */
    private var waiting: String? = null

    private val _missing = MutableStateFlow(false)

    /** True after [say], if the phone has no voice for it. */
    val missing: StateFlow<Boolean> = _missing

    /** Stops the example before it. */
    fun say(text: String) {
        if (ready) {
            engine?.speak(text, TextToSpeech.QUEUE_FLUSH, null, text)
            return
        }
        waiting = text
        if (engine == null) {
            engine = TextToSpeech(context) { status ->
                // The answer can come before the constructor is done. This waits for it.
                viewModelScope.launch(Dispatchers.Main) { started(status) }
            }
        }
    }

    fun stop() {
        waiting = null
        engine?.stop()
    }

    /** Closes the message that no voice was found. */
    fun close() {
        _missing.value = false
    }

    private fun started(status: Int) {
        val engine = engine ?: return
        val voice = if (status == TextToSpeech.SUCCESS) choose(engine.voices.orEmpty()) else null
        if (voice == null || engine.setVoice(voice) != TextToSpeech.SUCCESS) {
            _missing.value = waiting != null
            waiting = null
            // The next tap looks again: the user may have installed a voice.
            engine.shutdown()
            this.engine = null
            return
        }
        ready = true
        waiting?.let(::say)
        waiting = null
    }

    override fun onCleared() {
        engine?.shutdown()
    }
}

/** The best English voice that is on the phone and needs no network, American before others. */
internal fun choose(voices: Collection<Voice>): Voice? = voices.filter {
    // Older engines use codes of three letters.
    it.locale.language in setOf("en", "eng") &&
        !it.isNetworkConnectionRequired &&
        KEY_FEATURE_NOT_INSTALLED !in it.features
}.minWithOrNull(
    compareBy({ it.locale.country !in setOf("US", "USA") }, { -it.quality }, { it.name })
)
