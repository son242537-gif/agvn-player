/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.winlator.cmod.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** What the search of the guide looks through; null while it is read. */
@Composable
internal fun rememberHelpSearch(): State<AgvnHelpSearch?> {
    val context = LocalContext.current
    return produceState<AgvnHelpSearch?>(null) { value = withContext(Dispatchers.IO) { AgvnHelpIndex.of(context) } }
}

/** The search box over the guide's topics. [focused]: the player came to search. */
@Composable
internal fun AgvnHelpSearchField(query: String, focused: Boolean, onChange: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    val keys = LocalFocusManager.current
    OutlinedTextField(
        value = query,
        onValueChange = onChange,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp).focusRequester(focus),
        placeholder = { Text(stringResource(R.string.agvn_nc_search_hint), maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Outlined.Search, null) },
        trailingIcon = if (query.isEmpty()) null else {
            { IconButton(onClick = { onChange("") }) { Icon(Icons.Outlined.Close, stringResource(R.string.agvn_nc_search_clear)) } }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { keys.clearFocus() })
    )
    LaunchedEffect(Unit) { if (focused) focus.requestFocus() }
}

/** In a game's settings: opens the guide at its search box. */
@Composable
fun AgvnHelpSearchButton() {
    val context = LocalContext.current
    IconButton(onClick = { AgvnGuideActivity.open(context, AgvnGuideContent.SEARCH) }) {
        Icon(Icons.Outlined.Search, stringResource(R.string.agvn_nc_search_open))
    }
}

/** The entries [found]; the one tapped opens where it stands, a topic as its card in the guide does. */
internal fun LazyListScope.agvnHelpResults(
    found: List<AgvnHelpSearch.Entry>,
    open: String,
    onAction: ((AgvnGuideAction) -> Unit)?,
    onToggle: (String) -> Unit
) {
    if (found.isEmpty()) item("none") {
        Text(stringResource(R.string.agvn_nc_search_none), Modifier.padding(8.dp), style = MaterialTheme.typography.bodyMedium)
    }
    items(found, key = { it.id }) { entry ->
        val topic = AgvnGuideContent.ALL.find { AgvnHelpIndex.TOPIC + it.id == entry.id }
        val modifier = Modifier.widthIn(max = 720.dp)
        if (topic != null) AgvnGuideCard(topic, open == entry.id, modifier, onAction) { onToggle(entry.id) }
        else AgvnHelpCard(entry, open == entry.id, modifier) { onToggle(entry.id) }
    }
}

@Composable
private fun AgvnHelpCard(entry: AgvnHelpSearch.Entry, expanded: Boolean, modifier: Modifier, onToggle: () -> Unit) {
    val setting = entry.id.startsWith(AgvnHelpIndex.SETTING)
    Surface(
        onClick = onToggle,
        modifier = modifier.fillMaxWidth().animateContentSize(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(if (setting) R.string.agvn_nc_search_setting else R.string.agvn_nc_search_problem),
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary
            )
            Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                entry.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis
            )
            if (expanded && !setting) Text(
                if (entry.id.startsWith(AgvnHelpIndex.REPORTED)) stringResource(R.string.agvn_nc_search_fix, entry.title)
                else stringResource(R.string.agvn_nc_search_told),
                style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold
            )
        }
    }
}
