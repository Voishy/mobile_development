package com.capstonebangkit.voishy.recording

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED
import android.speech.tts.Voice
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.capstonebangkit.voishy.data.Region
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

    /** Whose voice the engine has. Null if it has none of the region that was asked for. */
    private var spoken: Region? = null

    /** Said as soon as the engine is ready. */
    private var waiting: Pair<String, Region>? = null

    private val _missing = MutableStateFlow(false)

    /** True after [say], if the phone has no voice for it. */
    val missing: StateFlow<Boolean> = _missing

    private val _other = MutableStateFlow<Region?>(null)
    private val told = mutableSetOf<Region>()

    /** A region that the phone has no voice for, so that another one reads. Once for each. */
    val other: StateFlow<Region?> = _other

    /** Stops the example before it. */
    fun say(text: String, region: Region = Region.US) {
        val engine = engine
        if (ready && engine != null) {
            // Without another voice it keeps the one it has.
            if (region != spoken) engine.use(region)
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, text)
            return
        }
        waiting = text to region
        if (engine == null) {
            this.engine = TextToSpeech(context) { status ->
                // The answer can come before the constructor is done. This waits for it.
                viewModelScope.launch(Dispatchers.Main) { started(status) }
            }
        }
    }

    fun stop() {
        waiting = null
        engine?.stop()
    }

    /** Closes the message about the voices. */
    fun close() {
        _missing.value = false
        _other.value = null
    }

    /** False if there is no English voice. */
    private fun TextToSpeech.use(region: Region): Boolean {
        val voice = choose(voices.orEmpty(), region) ?: return false
        if (setVoice(voice) != TextToSpeech.SUCCESS) return false
        spoken = region.takeIf { voice.locale.country in it.codes }
        // Without this the user thinks that the American voice is the British one.
        if (spoken == null && region != Region.US && told.add(region)) _other.value = region
        return true
    }

    private fun started(status: Int) {
        val engine = engine ?: return
        val region = waiting?.second ?: Region.US
        if (status != TextToSpeech.SUCCESS || !engine.use(region)) {
            _missing.value = waiting != null
            waiting = null
            // The next tap looks again: the user may have installed a voice.
            engine.shutdown()
            this.engine = null
            return
        }
        ready = true
        waiting?.let { (text) -> say(text, region) }
        waiting = null
    }

    override fun onCleared() {
        engine?.shutdown()
    }
}

/** Older engines use codes of three letters. */
private val Region.codes
    get() = when (this) {
        Region.US -> setOf("US", "USA")
        Region.UK -> setOf("GB", "GBR")
        Region.AUS -> setOf("AU", "AUS")
    }

/**
 * The best English voice that is on the phone and needs no network. One of the [region] before
 * an American one, and that before others.
 */
internal fun choose(voices: Collection<Voice>, region: Region): Voice? = voices.filter {
    it.locale.language in setOf("en", "eng") &&
        !it.isNetworkConnectionRequired &&
        KEY_FEATURE_NOT_INSTALLED !in it.features
}.minWithOrNull(
    compareBy(
        { it.locale.country !in region.codes },
        { it.locale.country !in Region.US.codes },
        { -it.quality },
        { it.name }
    )
)
