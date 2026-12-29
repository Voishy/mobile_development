package com.capstonebangkit.voishy.components

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.ui.theme.Voishy
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun Heading(text: CharSequence, modifier: Modifier = Modifier) =
    Text(styled(text), modifier.semantics { heading() }, style = Voishy.type.title)

@Composable
fun ListRow(title: CharSequence, detail: CharSequence, onClick: () -> Unit) {
    HorizontalDivider(thickness = 2.dp, color = Voishy.colors.mist)
    Column(
        Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 48.dp)
            .padding(vertical = 12.dp)
    ) {
        Text(styled(title), style = Voishy.type.strong)
        Text(styled(detail))
    }
}

private fun styled(text: CharSequence) =
    text as? AnnotatedString ?: AnnotatedString(text.toString())

/** TalkBack reads it with an English voice. */
fun english(text: String) = AnnotatedString(text, SpanStyle(localeList = LocaleList("en")))

/** [why] there is nothing to show. */
@Composable
fun Missing(why: Trouble, onRetry: (() -> Unit)? = null) {
    Text(stringResource(why.text), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
    if (onRetry != null && why.canTryAgain) {
        SecondButton(
            stringResource(R.string.try_again),
            Modifier.padding(top = 16.dp),
            onClick = onRetry
        )
    }
}

/** Says so if the answer does not come at once. */
@Composable
fun Loading(@StringRes text: Int = R.string.loading) {
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(500)
        slow = true
    }
    if (slow) {
        Text(
            stringResource(text),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = Voishy.colors.soft
        )
    }
}

/** Asks before something is lost. */
@Composable
fun Ask(question: String, yes: String, onYes: () -> Unit, onNo: () -> Unit) = AlertDialog(
    onDismissRequest = onNo,
    text = { Text(question, style = Voishy.type.body) },
    confirmButton = { TextButton(onYes) { Text(yes, style = Voishy.type.strong) } },
    dismissButton = {
        TextButton(onNo) { Text(stringResource(R.string.cancel), style = Voishy.type.body) }
    }
)

/** The language of the texts, also on a phone with a third language. */
@Composable
@ReadOnlyComposable
fun language(): Locale = Locale.forLanguageTag(stringResource(R.string.language))

@Composable
@ReadOnlyComposable
fun score(value: Double) = "%.1f".format(language(), value)
