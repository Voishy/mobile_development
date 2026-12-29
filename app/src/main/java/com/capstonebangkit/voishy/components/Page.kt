package com.capstonebangkit.voishy.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.capstonebangkit.voishy.ui.theme.Voishy

/** The [header] on top, the content in the middle, [below] under it and the buttons of [footer] always in view. */
@Composable
fun Page(
    header: @Composable ColumnScope.() -> Unit = {},
    footer: @Composable ColumnScope.() -> Unit = {},
    below: @Composable ColumnScope.() -> Unit = {},
    centred: Boolean = true,
    content: @Composable ColumnScope.() -> Unit
) = Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp)) {
    BoxWithConstraints(Modifier.weight(1f)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight),
            verticalArrangement =
                if (centred) Arrangement.SpaceBetween else Arrangement.Top
        ) {
            Column(content = header)
            Column(Modifier.padding(vertical = 24.dp), content = content)
            Column(content = below)
        }
    }
    footer()
}

@Composable
fun MainButton(text: String, enabled: Boolean = true, onClick: () -> Unit) = Button(
    onClick = onClick,
    enabled = enabled,
    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
) { Text(text, style = Voishy.type.body) }

@Composable
fun SecondButton(text: String, onClick: () -> Unit) = TextButton(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
) { Text(text, style = Voishy.type.body) }
