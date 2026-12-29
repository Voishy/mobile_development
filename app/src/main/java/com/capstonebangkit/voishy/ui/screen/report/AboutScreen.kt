package com.capstonebangkit.voishy.ui.screen.report

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.Ask
import com.capstonebangkit.voishy.components.Heading
import com.capstonebangkit.voishy.components.Loading
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.components.QuietButton
import com.capstonebangkit.voishy.scoring.Trouble

/**
 * With an [account] on the server the question names it. [trouble] says why nothing was erased.
 * The user cannot leave while it is [erasing] and so sees the result.
 */
@Composable
fun AboutScreen(
    offline: Boolean,
    account: Boolean = false,
    trouble: Trouble? = null,
    erasing: Boolean = false,
    onErase: () -> Unit
) {
    BackHandler(erasing) {}
    var asks by rememberSaveable { mutableStateOf(false) }
    Page(
        header = { Heading(stringResource(R.string.about)) },
        below = {
            trouble?.let {
                Text(
                    stringResource(R.string.not_erased, stringResource(it.text)),
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                )
            }
            if (erasing) {
                Loading(R.string.erasing)
            } else {
                QuietButton(stringResource(R.string.erase)) { asks = true }
            }
        },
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
            stringResource(if (account) R.string.ask_erase_account else R.string.ask_erase),
            stringResource(R.string.delete),
            onYes = {
                asks = false
                onErase()
            },
            onNo = { asks = false }
        )
    }
}
