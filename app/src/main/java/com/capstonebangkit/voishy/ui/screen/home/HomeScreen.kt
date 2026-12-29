package com.capstonebangkit.voishy.ui.screen.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.Heading
import com.capstonebangkit.voishy.components.Landscape
import com.capstonebangkit.voishy.components.ListRow
import com.capstonebangkit.voishy.components.Loading
import com.capstonebangkit.voishy.components.MainButton
import com.capstonebangkit.voishy.components.Missing
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.components.QuietButton
import com.capstonebangkit.voishy.components.SecondButton
import com.capstonebangkit.voishy.components.SentenceText
import com.capstonebangkit.voishy.components.Window
import com.capstonebangkit.voishy.components.english
import com.capstonebangkit.voishy.components.hill
import com.capstonebangkit.voishy.components.language
import com.capstonebangkit.voishy.components.largeText
import com.capstonebangkit.voishy.components.twoColumns
import com.capstonebangkit.voishy.components.window
import com.capstonebangkit.voishy.data.Region
import com.capstonebangkit.voishy.data.SentenceRef
import com.capstonebangkit.voishy.scoring.Trouble
import com.capstonebangkit.voishy.ui.theme.Voishy
import java.time.LocalDate
import java.time.format.TextStyle

/**
 * Without a [sentence], [trouble] says why, or it still loads. [first] is its place in the [theme], which has so many
 * [sentences]. [week] has the practices of seven days, [today] last. [again] are the weakest
 * words, each with a sentence. Without a [region] there is no choice of one.
 */
data class HomeState(
    val sentence: String?,
    val theme: String?,
    val article: String?,
    val film: String?,
    val week: List<Int>,
    val again: Map<String, SentenceRef>,
    val trouble: Trouble? = null,
    val today: LocalDate = LocalDate.now(),
    val first: SentenceRef? = null,
    val sentences: Int = 1,
    val region: Region? = null
)

@Composable
fun HomeScreen(
    state: HomeState,
    onRetry: () -> Unit,
    onRecord: () -> Unit,
    onExample: () -> Unit,
    onAnother: () -> Unit,
    onRegion: (Region) -> Unit,
    onAgain: (SentenceRef) -> Unit,
    onArticle: () -> Unit,
    onFilm: () -> Unit
) {
    val buttons = @Composable {
        if (state.sentence != null) {
            Buttons(onExample, onRecord)
            QuietButton(stringResource(R.string.another_sentence), onAnother)
        }
    }
    val regions = @Composable { state.region?.let { Regions(it, onRegion) } }
    val practice = @Composable {
        Week(state.week, state.today)
        Again(state.again, onAgain)
    }
    when {
        twoColumns() -> Page(
            header = { Heading(stringResource(R.string.home_title)) },
            side = { Landscape(130.dp, Modifier.fillMaxSize()) },
            footer = { buttons() },
            centred = false
        ) {
            Sentence(state, onRetry)
            regions()
            practice()
        }

        window() == Window.WIDE -> Row {
            Box(Modifier.weight(1.7f)) {
                Page(centred = false, scene = { Scene(260) }) {
                    Sentence(state, onRetry)
                    buttons()
                    regions()
                }
            }
            Box(Modifier.weight(1f)) {
                Page(centred = false) {
                    practice()
                    Spacer(Modifier.height(24.dp))
                    state.article?.let {
                        ListRow(stringResource(R.string.article), english(it), onArticle)
                    }
                    state.film?.let {
                        ListRow(stringResource(R.string.film), english(it), onFilm)
                    }
                }
            }
        }

        else -> Page(centred = false, scene = { Scene(150) }) {
            Sentence(state, onRetry)
            buttons()
            regions()
            practice()
        }
    }
}

/** The title stands in the sky. A longer title makes the sky higher. */
@Composable
private fun Scene(ground: Int) = Box {
    Landscape(ground.dp, Modifier.matchParentSize())
    Box(Modifier.fillMaxWidth().statusBarsPadding().padding(bottom = (ground - 20).dp)) {
        Heading(
            stringResource(R.string.home_title),
            Modifier.padding(start = 24.dp, top = 24.dp)
                .widthIn(max = 240.dp) // left of the sun
        )
    }
}

@Composable
private fun Sentence(state: HomeState, onRetry: () -> Unit) {
    if (state.sentence != null) {
        Text(
            english(state.theme.orEmpty()),
            color = Voishy.colors.soft,
            style = Voishy.type.small
        )
        SentenceText(
            state.sentence,
            Modifier.padding(top = 4.dp, bottom = 16.dp)
                .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            style = if (window() == Window.WIDE) Voishy.type.huge else Voishy.type.big
        )
    }
    if (state.trouble != null) {
        Missing(state.trouble, onRetry)
    } else if (state.sentence == null) {
        Loading()
    }
}

@Composable
private fun Buttons(onExample: () -> Unit, onRecord: () -> Unit) {
    val example = stringResource(R.string.example)
    val record = stringResource(R.string.record)
    // Side by side they need the width of a phone.
    if (largeText() || twoColumns()) {
        MainButton(record, icon = R.drawable.ic_practice, onClick = onRecord)
        SecondButton(
            example,
            Modifier.fillMaxWidth().padding(top = 8.dp),
            R.drawable.ic_listen,
            onExample
        )
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SecondButton(example, icon = R.drawable.ic_listen, onClick = onExample)
            MainButton(
                record,
                Modifier.weight(1f),
                icon = R.drawable.ic_practice,
                onClick = onRecord
            )
        }
    }
}

/** Whose English the sentences are. */
@Composable
private fun Regions(chosen: Region, onRegion: (Region) -> Unit) {
    val names = mapOf(
        Region.US to stringResource(R.string.american),
        Region.UK to stringResource(R.string.british),
        Region.AUS to stringResource(R.string.australian)
    )
    Row(
        Modifier.padding(top = 8.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for ((region, name) in names) {
            val selected = region == chosen
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                    .background(if (selected) Voishy.colors.mist else Color.Transparent)
                    .selectable(selected, role = Role.RadioButton) { onRegion(region) }
                    .heightIn(min = 48.dp)
                    .semantics { contentDescription = name },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    region.name,
                    color = if (selected) Voishy.colors.ink else Voishy.colors.soft,
                    style = if (selected) Voishy.type.strong else Voishy.type.body
                )
            }
        }
    }
    Text(
        stringResource(R.string.american_score),
        Modifier.padding(top = 4.dp),
        color = Voishy.colors.soft,
        style = Voishy.type.small
    )
}

@Composable
private fun Title(text: String) =
    Text(text, Modifier.padding(top = 24.dp).semantics { heading() }, style = Voishy.type.strong)

@Composable
private fun Week(practices: List<Int>, today: LocalDate) {
    val colors = Voishy.colors
    Title(stringResource(R.string.this_week))
    Row(Modifier.padding(top = 8.dp)) {
        practices.forEachIndexed { index, count ->
            val day = today.minusDays((practices.lastIndex - index).toLong()).dayOfWeek
            val name = day.getDisplayName(TextStyle.FULL, language())
            val spoken = if (count == 0) {
                stringResource(R.string.day_empty, name)
            } else {
                pluralStringResource(R.plurals.day, count, name, count)
            }
            Column(
                Modifier.weight(1f).clearAndSetSemantics { contentDescription = spoken },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Canvas(Modifier.fillMaxWidth().height(36.dp)) {
                    val line = 2.dp.toPx()
                    val ground = size.height - line / 2
                    val high = (ground - line) * count.coerceAtMost(5) / 5
                    if (count > 0) {
                        drawPath(hill(center.x, size.width / 2, ground, high), colors.ink)
                    }
                    drawLine(
                        colors.soft,
                        Offset(size.width * .06f, ground),
                        Offset(size.width * .94f, ground),
                        line,
                        StrokeCap.Round
                    )
                }
                Text(
                    day.getDisplayName(TextStyle.NARROW_STANDALONE, language()),
                    color = if (index == practices.lastIndex) colors.ink else colors.soft,
                    style = if (index == practices.lastIndex) {
                        Voishy.type.strong
                    } else {
                        Voishy.type.small
                    }
                )
            }
        }
    }
}

@Composable
private fun Again(words: Map<String, SentenceRef>, onAgain: (SentenceRef) -> Unit) {
    if (words.isEmpty()) return
    Title(stringResource(R.string.weak_words))
    FlowRow(
        Modifier.padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        for ((word, sentence) in words) {
            Box(
                Modifier.clip(RoundedCornerShape(16.dp)).background(Voishy.colors.mark)
                    .clickable { onAgain(sentence) }
                    .heightIn(min = 48.dp).padding(horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) { Text(english(word)) }
        }
    }
}
