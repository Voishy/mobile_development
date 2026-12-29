package com.capstonebangkit.voishy.ui.screen.films

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.components.Ask
import com.capstonebangkit.voishy.components.Heading
import com.capstonebangkit.voishy.components.MainButton
import com.capstonebangkit.voishy.components.Page
import com.capstonebangkit.voishy.components.QuietButton
import com.capstonebangkit.voishy.components.SecondButton
import com.capstonebangkit.voishy.components.english
import com.capstonebangkit.voishy.components.score
import com.capstonebangkit.voishy.text.findWords
import com.capstonebangkit.voishy.ui.theme.Voishy
import java.io.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private const val LONGEST_REVIEW = 2000

data class Draft(val watchedOn: LocalDate, val stars: Int?, val review: String) : Serializable

data class EntryState(
    val film: String,
    val credits: String,
    val entry: Draft,
    /** False for a new entry. */
    val saved: Boolean,
    val today: LocalDate,
    val spokenScore: Double? = null
)

/** Shows a saved entry, or the form for a new one. */
@Composable
fun EntryScreen(
    state: EntryState,
    onSave: (Draft) -> Unit,
    onDelete: () -> Unit,
    onRead: () -> Unit,
    onLeave: () -> Unit
) {
    var editing by rememberSaveable { mutableStateOf(!state.saved) }
    if (editing) {
        EntryForm(state, onSave, onDelete) { if (state.saved) editing = false else onLeave() }
        return
    }
    Page(
        header = {
            Heading(english(state.film))
            Text(state.credits, Modifier.padding(bottom = 16.dp))
            Stars(state.entry.stars)
            Text(
                stringResource(R.string.watched_on, date(state.entry.watchedOn)),
                Modifier.padding(top = 12.dp)
            )
        },
        footer = {
            val hasWords = findWords(state.entry.review).isNotEmpty()
            MainButton(stringResource(R.string.read_aloud), enabled = hasWords, onClick = onRead)
            SecondButton(stringResource(R.string.change_entry), Modifier.fillMaxWidth()) {
                editing =
                    true
            }
        }
    ) {
        Text(english(state.entry.review), style = Voishy.type.title)
        state.spokenScore?.let {
            Text(stringResource(R.string.last_score, score(it)), Modifier.padding(top = 16.dp))
        }
    }
}

@Composable
private fun EntryForm(
    state: EntryState,
    onSave: (Draft) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit
) {
    var draft by rememberSaveable { mutableStateOf(state.entry) }
    var choosesDay by rememberSaveable { mutableStateOf(false) }
    var asksDelete by rememberSaveable { mutableStateOf(false) }
    var sent by remember { mutableStateOf(false) }
    var asksDrop by rememberSaveable { mutableStateOf(false) }
    val leave = { if (draft == state.entry) onClose() else asksDrop = true }
    BackHandler(onBack = leave)

    Page(
        header = {
            Heading(english(state.film))
            Text(state.credits, Modifier.padding(bottom = 16.dp))
            Stars(draft.stars) { draft = draft.copy(stars = it) }
            SecondButton(
                stringResource(R.string.watched_on, date(draft.watchedOn)),
                Modifier.fillMaxWidth()
            ) {
                choosesDay = true
            }
            OutlinedTextField(
                draft.review,
                { draft = draft.copy(review = fit(draft.review, it)) },
                Modifier.fillMaxWidth(),
                textStyle = Voishy.type.body,
                label = { Text(stringResource(R.string.review)) },
                supportingText = {
                    Text(stringResource(R.string.length, draft.review.length, LONGEST_REVIEW))
                },
                minLines = 5
            )
            if (state.saved) {
                QuietButton(stringResource(R.string.delete_entry)) { asksDelete = true }
            }
        },
        // Not in the footer: in landscape the keyboard leaves no room for both.
        below = {
            MainButton(stringResource(R.string.save), enabled = !sent) {
                sent = true
                onSave(draft)
            }
            QuietButton(stringResource(R.string.cancel), leave)
        },
        centred = false
    ) {}

    if (choosesDay) {
        ChooseDay(draft.watchedOn, state.today, { choosesDay = false }) {
            draft = draft.copy(watchedOn = it)
        }
    }
    if (asksDelete) {
        Ask(
            stringResource(R.string.ask_delete_entry),
            stringResource(R.string.delete),
            onYes = {
                asksDelete = false
                onDelete()
            },
            onNo = { asksDelete = false }
        )
    }
    if (asksDrop) {
        Ask(
            stringResource(R.string.ask_drop),
            stringResource(R.string.drop),
            onYes = {
                asksDrop = false
                onClose()
            },
            onNo = { asksDrop = false }
        )
    }
}

/** Cuts what was typed or pasted into [old], never the text that was there. */
private fun fit(old: String, new: String): String {
    if (new.length <= LONGEST_REVIEW) return new
    val start = old.commonPrefixWith(new)
    val end = old.drop(start.length).commonSuffixWith(new.drop(start.length))
    val added = new.substring(start.length, new.length - end.length)
        .take(LONGEST_REVIEW - start.length - end.length)
    return start + (
        if (added.lastOrNull()?.isHighSurrogate() ==
            true
        ) {
            added.dropLast(1)
        } else {
            added
        }
        ) +
        end
}

/** The calendar counts days in UTC. */
@OptIn(ExperimentalMaterial3Api::class)
internal class UntilToday(private val today: LocalDate) : SelectableDates {
    override fun isSelectableDate(utcTimeMillis: Long) = day(utcTimeMillis) <= today
    override fun isSelectableYear(year: Int) = year <= today.year
}

private fun day(utcMillis: Long): LocalDate =
    Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChooseDay(
    chosen: LocalDate,
    today: LocalDate,
    onClose: () -> Unit,
    onChoose: (LocalDate) -> Unit
) {
    val calendar = rememberDatePickerState(
        chosen.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli(),
        selectableDates = UntilToday(today)
    )
    DatePickerDialog(
        onDismissRequest = onClose,
        confirmButton = {
            TextButton(enabled = calendar.selectedDateMillis != null, onClick = {
                calendar.selectedDateMillis?.let { onChoose(day(it)) }
                onClose()
            }) { Text(stringResource(R.string.choose), style = Voishy.type.strong) }
        },
        dismissButton = {
            TextButton(onClose) { Text(stringResource(R.string.cancel), style = Voishy.type.body) }
        }
    ) { DatePicker(calendar, Modifier.verticalScroll(rememberScrollState())) }
}
