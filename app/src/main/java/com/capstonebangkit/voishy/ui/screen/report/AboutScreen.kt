package com.capstonebangkit.voishy.ui.screen.report

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.Ask
import com.capstonebangkit.voishy.components.Heading
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.components.SecondButton

@Composable
fun AboutScreen(offline: Boolean, onErase: () -> Unit) {
    var asks by rememberSaveable { mutableStateOf(false) }
    Page(
        header = { Heading(stringResource(R.string.about)) },
        below = { SecondButton(stringResource(R.string.erase)) { asks = true } },
        centred = false
    ) {
        for (text in listOf(
            R.string.about_can,
            R.string.about_cannot,
            if (offline) R.string.voice_stays else R.string.voice_is_sent,
            if (offline) R.string.about_journal else R.string.about_journal_online,
            R.string.about_model,
            R.string.about_data,
            R.string.about_words,
            R.string.about_font
        )) {
            Text(stringResource(text), Modifier.padding(bottom = 16.dp))
        }
    }
    if (asks) {
        Ask(
            stringResource(R.string.ask_erase),
            stringResource(R.string.delete),
            onYes = {
                asks = false
                onErase()
            },
            onNo = { asks = false }
        )
    }
}
