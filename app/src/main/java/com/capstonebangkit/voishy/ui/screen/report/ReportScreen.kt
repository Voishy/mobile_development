package com.capstonebangkit.voishy.ui.screen.report

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.Heading
import com.capstonebangkit.voishy.components.Hills
import com.capstonebangkit.voishy.components.MainButton
import com.capstonebangkit.voishy.components.Missing
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.components.Part
import com.capstonebangkit.voishy.components.QuietButton
import com.capstonebangkit.voishy.components.english
import com.capstonebangkit.voishy.components.language
import com.capstonebangkit.voishy.components.score
import com.capstonebangkit.voishy.data.Report
import com.capstonebangkit.voishy.data.SentenceRef
import com.capstonebangkit.voishy.data.WeakWord
import com.capstonebangkit.voishy.data.Week
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.ui.theme.Voishy
import java.time.format.DateTimeFormatter

/** [finished] has the titles, [sentences] one for each word that can be practised. Without a [report], [trouble] says why. */
data class ReportState(
    val report: Report?,
    val finished: List<String> = emptyList(),
    val sentences: Map<String, SentenceRef> = emptyMap(),
    val trouble: Trouble? = null
)

@Composable
fun ReportScreen(
    state: ReportState,
    onRetry: () -> Unit,
    onPractise: () -> Unit,
    onWord: (SentenceRef) -> Unit,
    onAbout: () -> Unit
) = Page(
    scene = {
        Column(
            Modifier.statusBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Part(Modifier.padding(top = 16.dp)) {
                Heading(stringResource(R.string.report_title))
                if (state.practised) Text(stringResource(R.string.report_beta))
            }
            if (state.practised) Weeks(state.report?.weeks.orEmpty())
        }
    },
    below = { QuietButton(stringResource(R.string.about), onAbout) },
    centred = false
) {
    val report = state.report
    if (report == null) {
        state.trouble?.let { Missing(it, onRetry) }
    } else if (report.practices == 0) {
        Text(stringResource(R.string.report_empty), Modifier.padding(bottom = 20.dp))
        MainButton(stringResource(R.string.start_practice), onClick = onPractise)
    } else {
        if (report.words.isNotEmpty()) {
            Section(stringResource(R.string.report_words))
            for (word in report.words) WordRow(word, state.sentences[word.word], onWord)
        }
        if (state.finished.isNotEmpty()) {
            Section(stringResource(R.string.report_finished))
            state.finished.forEach { Text(english(it), Modifier.padding(bottom = 8.dp)) }
        }
    }
}

private val ReportState.practised get() = (report?.practices ?: 0) > 0

@Composable
private fun Section(title: String) = Text(
    title,
    Modifier.padding(top = 12.dp, bottom = 12.dp).semantics { heading() },
    style = Voishy.type.strong
)

@Composable
private fun WordRow(word: WeakWord, sentence: SentenceRef?, onPractise: (SentenceRef) -> Unit) =
    Row(
        Modifier.padding(bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(english(word.word), style = Voishy.type.strong)
            Text(
                pluralStringResource(
                    R.plurals.word_score,
                    word.times,
                    score(word.score),
                    word.times
                ),
                color = Voishy.colors.soft
            )
        }
        if (sentence != null) {
            FilledIconButton(
                { onPractise(sentence) },
                Modifier.size(48.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    painterResource(R.drawable.ic_practice),
                    stringResource(R.string.practise_word, word.word)
                )
            }
        }
    }

/** One hill for each week, as high as its average. TalkBack reads them one by one. */
@Composable
private fun Weeks(weeks: List<Week>) {
    val days = DateTimeFormatter.ofPattern("d MMMM", language())
    Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(150.dp)) {
        Hills(weeks.map { ((it.score ?: 0.0) / 10).toFloat() }, Modifier.fillMaxSize())
        Row {
            for (week in weeks) {
                val start = days.format(week.start)
                val spoken = if (week.score == null) {
                    stringResource(R.string.week_empty, start)
                } else {
                    pluralStringResource(
                        R.plurals.week,
                        week.practices,
                        start,
                        week.practices,
                        score(week.score)
                    )
                }
                Box(
                    Modifier.weight(1f).fillMaxHeight()
                        .semantics { contentDescription = spoken }
                )
            }
        }
    }
    val edges = DateTimeFormatter.ofPattern("d MMM", language())
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
            .clearAndSetSemantics {},
        Arrangement.SpaceBetween
    ) {
        for (week in listOfNotNull(weeks.firstOrNull(), weeks.lastOrNull())) {
            Text(
                edges.format(week.start),
                color = Voishy.colors.soft,
                style = Voishy.type.small
            )
        }
    }
}
