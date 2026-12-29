package com.capstonebangkit.voishy.ui.screen.voice

import android.Manifest.permission.RECORD_AUDIO
import android.content.Intent
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.net.Uri
import android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.Heading
import com.capstonebangkit.voishy.components.MainButton
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.components.QuietButton

/** Shows the [screen] once the user allows the microphone, and asks for it until then. */
@Composable
fun WithMicrophone(onCancel: () -> Unit, screen: @Composable () -> Unit) {
    val activity = checkNotNull(LocalActivity.current)
    fun allowed() = activity.checkSelfPermission(RECORD_AUDIO) == PERMISSION_GRANTED
    var allowed by remember { mutableStateOf(allowed()) }
    // The user may come back from the settings.
    LifecycleResumeEffect(Unit) {
        allowed = allowed()
        onPauseOrDispose {}
    }
    if (allowed) return screen()

    var asked by rememberSaveable { mutableStateOf(false) }
    var pressed by rememberSaveable { mutableStateOf(false) }
    // Android wants a reason only between a first no and a last one.
    var wantedReason by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(RequestPermission()) {
        allowed = it
        val lastNo = !wantedReason && !activity.shouldShowRequestPermissionRationale(RECORD_AUDIO)
        // Android does not ask any more, so the button would do nothing. A dialog that was only
        // closed looks the same: then the settings open too early, and work as well.
        if (!it && pressed && lastNo) {
            activity.startActivity(
                Intent(
                    ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", activity.packageName, null)
                )
            )
        }
    }

    fun ask() {
        wantedReason = activity.shouldShowRequestPermissionRationale(RECORD_AUDIO)
        permission.launch(RECORD_AUDIO)
    }
    LaunchedEffect(Unit) {
        if (!asked) ask()
        asked = true
    }
    Page(
        header = { Heading(stringResource(R.string.microphone)) },
        footer = {
            MainButton(stringResource(R.string.allow_microphone)) {
                pressed = true
                ask()
            }
            QuietButton(stringResource(R.string.cancel), onCancel)
        }
    ) { Text(stringResource(R.string.microphone_why)) }
}
