package com.capstonebangkit.voishy.ui.screen.report

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.Heading
import com.capstonebangkit.voishy.components.MainButton
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.components.SecondButton
import com.capstonebangkit.voishy.components.english
import com.capstonebangkit.voishy.components.language
import com.capstonebangkit.voishy.components.score
import com.capstonebangkit.voishy.data.Report
import com.capstonebangkit.voishy.data.Week
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.ui.theme.Voishy
import java.time.format.DateTimeFormatter

/** [finished] has the titles. Without a [report], [trouble] says why. */
data class ReportState(
    val report: Report?,
    val finished: List<String> = emptyList(),
    val trouble: Trouble? = null
)

@Composable
fun ReportScreen(state: ReportState, onPractise: () -> Unit, onAbout: () -> Unit) = Page(
    header = { Heading(stringResource(R.string.report_title)) },
    below = { SecondButton(stringResource(R.string.about), onAbout) },
    centred = false
) {
    val report = state.report
    if (report == null) {
        state.trouble?.let { Text(stringResource(it.text)) }
    } else if (report.practices == 0) {
        Text(stringResource(R.string.report_empty), Modifier.padding(bottom = 20.dp))
        MainButton(stringResource(R.string.start_practice), onClick = onPractise)
    } else {
        Text(stringResource(R.string.report_beta))
        if (report.words.isNotEmpty()) {
            Part(stringResource(R.string.report_words))
            for (word in report.words) {
                Text(english(word.word), style = Voishy.type.strong)
                Text(
                    pluralStringResource(
                        R.plurals.word_score,
                        word.times,
                        score(word.score),
                        word.times
                    ),
                    Modifier.padding(bottom = 8.dp)
                )
            }
        }
        Part(stringResource(R.string.report_weeks))
        report.weeks.asReversed().forEach { WeekRow(it) }
        if (state.finished.isNotEmpty()) {
            Part(stringResource(R.string.report_finished))
            state.finished.forEach { Text(english(it)) }
        }
    }
}

@Composable
private fun Part(title: String) = Heading(title, Modifier.padding(top = 28.dp, bottom = 12.dp))

/** The text says all, so the bar needs none for TalkBack. */
@Composable
private fun WeekRow(week: Week) {
    val start = DateTimeFormatter.ofPattern("d MMMM", language()).format(week.start)
    if (week.score == null) {
        Text(stringResource(R.string.week_empty, start), Modifier.padding(bottom = 12.dp))
        return
    }
    Text(
        pluralStringResource(
            R.plurals.week,
            week.practices,
            start,
            week.practices,
            score(week.score)
        )
    )
    Box(
        Modifier.padding(top = 4.dp, bottom = 12.dp)
            .fillMaxWidth((week.score / 10).toFloat().coerceIn(0f, 1f))
            .height(8.dp)
            .background(Voishy.colors.ink)
    )
}
