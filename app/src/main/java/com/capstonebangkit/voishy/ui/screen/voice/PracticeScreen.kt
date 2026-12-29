package com.capstonebangkit.voishy.ui.screen.voice

import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.capstonebangkit.voishy.Show
import com.capstonebangkit.voishy.data.Region
import kotlinx.coroutines.delay

/** Reads and scores the sentences of [model]. [onQuiet] stops the example. */
@Composable
fun PracticeScreen(
    model: PracticeViewModel,
    onExample: (text: String, region: Region) -> Unit,
    onQuiet: () -> Unit,
    onLeave: () -> Unit
) {
    val leave = {
        model.leave()
        onLeave()
    }
    BackHandler(onBack = leave)
    WithMicrophone(onCancel = leave) {
        val activity = LocalActivity.current
        LifecycleStartEffect(Unit) {
            // The microphone must not hear the example.
            onQuiet()
            model.start()
            onStopOrDispose { if (activity?.isChangingConfigurations != true) model.pause() }
        }
        Show(model.state, onRetry = model::load) { state ->
            val step = state.step
            if (step is Step.Done) {
                ResultScreen(
                    ResultState(
                        state.sentence,
                        step.attempt,
                        state.ownText,
                        state.meanings,
                        state.region
                    ),
                    onAgain = {
                        onQuiet()
                        model.again()
                    },
                    onNext = {
                        onQuiet()
                        if (!model.next()) leave()
                    },
                    onExample = {
                        model.quiet()
                        onExample(it, state.region)
                    },
                    onYourVoice = {
                        onQuiet()
                        model.play(it)
                    },
                    onChange = leave
                )
            } else {
                val loudness by model.loudness.collectAsStateWithLifecycle()
                // Another recording starts the guide again.
                key(state.take) {
                    // The second of two quick taps on a result must not end the visit.
                    var ready by remember { mutableStateOf(state.take == 1) }
                    LaunchedEffect(Unit) {
                        delay(500)
                        ready = true
                    }
                    RecordScreen(
                        RecordState(
                            state.sentence,
                            state.number + 1,
                            state.of,
                            step,
                            state.passage
                        ),
                        loudness = { loudness },
                        onDone = model::stop,
                        onCancel = { if (ready) leave() }
                    )
                }
            }
        }
    }
}
