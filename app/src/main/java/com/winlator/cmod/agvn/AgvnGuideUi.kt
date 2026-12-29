/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.winlator.cmod.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Full guide screen: every topic as a card that opens to its numbered steps, under a search over the topics, the
 * problems and the settings ([AgvnHelpSearch]). [initialTopic] may be [AgvnGuideContent.SEARCH]. [onAction]: a topic's button; null: none are shown.
 */
@Composable
fun AgvnGuideScreen(initialTopic: String?, onAction: ((AgvnGuideAction) -> Unit)?, onClose: () -> Unit) {
    var open by rememberSaveable { mutableStateOf(initialTopic ?: AgvnGuideContent.ADD) }
    var query by rememberSaveable { mutableStateOf("") }
    val search by rememberHelpSearch()
    val found by produceState<List<AgvnHelpSearch.Entry>?>(null, search, query) {
        value = if (query.isBlank()) null else withContext(Dispatchers.Default) { search?.find(query) }
    }
    val list = rememberLazyListState(AgvnGuideContent.ALL.indexOfFirst { it.id == open }.coerceAtLeast(0))
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).imePadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.agvn_guide_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(stringResource(R.string.agvn_guide_subtitle), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, stringResource(R.string.agvn_guide_close)) }
        }
        AgvnHelpSearchField(query, focused = initialTopic == AgvnGuideContent.SEARCH) { query = it }
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f),
            state = if (found == null) list else remember(found) { LazyListState() },
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val results = found
            if (results != null) agvnHelpResults(results, open, onAction) { open = if (open == it) "" else it }
            else items(AgvnGuideContent.ALL, key = { it.id }) { topic ->
                AgvnGuideCard(topic, expanded = open == topic.id, modifier = Modifier.widthIn(max = 720.dp), onAction = onAction) {
                    open = if (open == topic.id) "" else topic.id
                }
            }
        }
    }
}

/** One topic card; tapping the header toggles the steps. With {@code onToggle} null the steps are always shown. */
@Composable
fun AgvnGuideCard(
    topic: AgvnGuideTopic,
    expanded: Boolean,
    modifier: Modifier = Modifier,
    onAction: ((AgvnGuideAction) -> Unit)? = null,
    onToggle: (() -> Unit)? = null
) {
    val header: @Composable () -> Unit = {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(Modifier.size(42.dp), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Box(contentAlignment = Alignment.Center) { Icon(topic.icon, null, Modifier.size(24.dp)) }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(topic.title), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(stringResource(topic.summary), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (onToggle != null) Icon(if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null)
        }
    }
    Surface(
        onClick = { onToggle?.invoke() },
        enabled = onToggle != null,
        modifier = modifier.fillMaxWidth().animateContentSize(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            header()
            if (expanded || onToggle == null) AgvnGuideSteps(topic, onAction)
        }
    }
}

@Composable
private fun AgvnGuideSteps(topic: AgvnGuideTopic, onAction: ((AgvnGuideAction) -> Unit)?) {
    val steps = stringArrayResource(topic.steps)
    Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        steps.forEachIndexed { index, step ->
            Row(verticalAlignment = Alignment.Top) {
                Surface(Modifier.size(24.dp), shape = CircleShape, color = Color(0xFFFFD97A)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("${index + 1}", color = Color(0xFF15171C), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.width(10.dp))
                Text(step, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f).padding(top = 2.dp))
            }
        }
        if (onAction != null) topic.actions.forEach { action ->
            OutlinedButton(onClick = { onAction(action) }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(action.label), textAlign = TextAlign.Center)
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}
