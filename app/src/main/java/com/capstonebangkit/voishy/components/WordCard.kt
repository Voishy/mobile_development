package com.capstonebangkit.voishy.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.R
import com.capstonebangkit.voishy.scoring.WordScore
import com.capstonebangkit.voishy.text.soundName
import com.capstonebangkit.voishy.ui.theme.Voishy

/** What is known about one word. Without [onYourVoice] there is no recording to hear. */
@Composable
fun WordCard(
    word: WordScore,
    meaning: String?,
    onExample: () -> Unit,
    onYourVoice: (() -> Unit)?,
    modifier: Modifier = Modifier
) = Column(
    modifier.fillMaxWidth().background(Voishy.colors.mist, RoundedCornerShape(18.dp))
        .padding(16.dp),
    Arrangement.spacedBy(8.dp)
) {
    // Only a marked word names a sound. Nothing is said about the others.
    val weak = if (word.needsPractice) word.sounds.minByOrNull { it.score } else null
    Row(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        FlowRow(Modifier.weight(1f), Arrangement.spacedBy(10.dp)) {
            Text(english(word.text), style = Voishy.type.strong)
            meaning?.let { Text(it, color = Voishy.colors.soft) }
        }
        Text(score(word.score), style = Voishy.type.strong)
    }
    weak?.let { soundName(it.sound) }?.let { Text(stringResource(R.string.weak_sound, it)) }
    val names = word.sounds.mapNotNull { soundName(it.sound) }.joinToString()
    val spoken = stringResource(R.string.sounds, names)
    FlowRow(
        Modifier.clearAndSetSemantics { if (names.isNotEmpty()) contentDescription = spoken },
        Arrangement.spacedBy(6.dp),
        Arrangement.spacedBy(6.dp)
    ) {
        for (sound in word.sounds) {
            val name = soundName(sound.sound) ?: continue
            val colors = Voishy.colors
            Text(
                name,
                Modifier.background(
                    if (sound === weak) colors.sun else colors.snow,
                    RoundedCornerShape(10.dp)
                ).widthIn(min = 52.dp).padding(8.dp),
                color = if (sound === weak) colors.onSun else colors.ink,
                textAlign = TextAlign.Center
            )
        }
    }
    val example = @Composable { place: Modifier ->
        CardButton(stringResource(R.string.example), R.drawable.ic_listen, place, onExample)
    }
    val voice = @Composable { place: Modifier ->
        onYourVoice?.let {
            CardButton(stringResource(R.string.your_voice), R.drawable.ic_voice, place, it)
        }
    }
    if (largeText()) {
        example(Modifier.fillMaxWidth())
        voice(Modifier.fillMaxWidth())
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            example(Modifier.weight(1f))
            voice(Modifier.weight(1f))
        }
    }
}

@Composable
private fun CardButton(
    text: String,
    @DrawableRes icon: Int,
    modifier: Modifier,
    onClick: () -> Unit
) = FilledTonalButton(
    onClick,
    modifier.heightIn(min = 48.dp),
    shape = ButtonShape,
    colors = ButtonDefaults.filledTonalButtonColors(containerColor = Voishy.colors.snow),
    contentPadding = PaddingValues(8.dp)
) { Label(text, icon) }
