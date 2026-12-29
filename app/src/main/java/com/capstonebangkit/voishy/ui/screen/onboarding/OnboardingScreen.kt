package com.capstonebangkit.voishy.ui.screen.onboarding

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.Heading
import com.capstonebangkit.voishy.components.MainButton
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.components.SecondButton
import com.capstonebangkit.voishy.components.SentenceText

/** The first real sentence. */
const val FIRST_SENTENCE = "Nice to meet you."

/** [microphone] gives the function that asks for it. Any answer goes on to the next page. */
@Composable
fun OnboardingScreen(
    offline: Boolean,
    canScore: Boolean,
    onTry: () -> Unit,
    onLeave: () -> Unit,
    microphone: @Composable (onAnswer: () -> Unit) -> (() -> Unit) = { askForMicrophone(it) }
) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val ask = microphone { if (canScore) page = 3 else onLeave() }
    BackHandler(page > 0) { page-- }
    // Each page starts at its top.
    key(page) {
        Page(
            header = {
                if (page == 0) {
                    // The drawing has the free border of an app icon.
                    Image(
                        painterResource(R.drawable.ic_launcher_foreground),
                        contentDescription = null,
                        Modifier.offset(x = (-32).dp).size(150.dp)
                    )
                }
            },
            footer = {
                when (page) {
                    2 -> MainButton(stringResource(R.string.allow_microphone), onClick = ask)
                    3 -> MainButton(stringResource(R.string.record), onClick = onTry)
                    else -> MainButton(stringResource(R.string.go_on)) { page++ }
                }
                SecondButton(stringResource(R.string.skip), onLeave)
            }
        ) {
            when (page) {
                0 -> {
                    SentenceText(
                        stringResource(R.string.welcome),
                        read = 2,
                        language = stringResource(R.string.language)
                    )
                    Text(stringResource(R.string.welcome_text), Modifier.padding(top = 12.dp))
                }

                1 -> {
                    Heading(stringResource(R.string.how), Modifier.padding(bottom = 12.dp))
                    Text(stringResource(R.string.how_quiet))
                    Text(stringResource(R.string.how_colour), Modifier.padding(vertical = 12.dp))
                    Text(
                        stringResource(
                            if (offline) R.string.voice_stays else R.string.voice_is_sent
                        )
                    )
                }

                2 -> {
                    Heading(stringResource(R.string.microphone), Modifier.padding(bottom = 12.dp))
                    Text(stringResource(R.string.microphone_why))
                }

                3 -> {
                    Text(stringResource(R.string.first_try), Modifier.padding(bottom = 8.dp))
                    SentenceText(FIRST_SENTENCE)
                }
            }
        }
    }
}

@Composable
private fun askForMicrophone(onAnswer: () -> Unit): () -> Unit {
    val permission = rememberLauncherForActivityResult(RequestPermission()) { onAnswer() }
    return { permission.launch(Manifest.permission.RECORD_AUDIO) }
}
