/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.ui.shortcut

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.winlator.cmod.R
import com.winlator.cmod.agvn.AgvnSettingLevels
import com.winlator.cmod.ui.settings.SettingsCard
import com.winlator.cmod.ui.settings.SettingsDivider

/**
 * What the settings screen of a game shows ([AgvnSettingLevels]). [changed]: the settings that differ from AGVN's
 * recommendation now; [kept]: those that did since the screen opened, so that a row does not go under the finger that
 * sets it back.
 */
internal class AgvnSettingsView(
    val light: Boolean, val all: Boolean, val changed: Set<String>, private val kept: Set<String>, val setAll: (Boolean) -> Unit
) {
    fun shows(id: String) = AgvnSettingLevels.shown(id, light, all, kept)
    fun showsTab(tab: String) = AgvnSettingLevels.tabShown(tab, light, all, kept)
}

internal class AgvnSettingRows(private val view: AgvnSettingsView) {
    val rows = ArrayList<Pair<String, @Composable () -> Unit>>()

    fun row(id: String, content: @Composable () -> Unit) {
        if (view.shows(id)) rows.add(id to content)
    }
}

/** A card of the rows that are shown, with a line between them; nothing when none is. */
@Composable
internal fun AgvnSettingsCard(view: AgvnSettingsView, build: AgvnSettingRows.() -> Unit) {
    val rows = AgvnSettingRows(view).apply(build).rows
    if (rows.isEmpty()) return
    SettingsCard {
        rows.forEachIndexed { index, (id, content) ->
            key(id) {
                if (index > 0) SettingsDivider()
                content()
                AgvnChangedMark(view, id)
            }
        }
    }
}

@Composable
internal fun AgvnChangedMark(view: AgvnSettingsView, id: String) {
    if (id !in view.changed) return
    Text(
        "● " + stringResource(R.string.agvn_nc_set_differs),
        modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 9.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary
    )
}

/** "Đơn giản" or "Nâng cao"; of a "Chạy nhẹ" game, why there are so few. */
@Composable
internal fun AgvnLevelChoice(view: AgvnSettingsView) {
    if (view.light) {
        Text(
            stringResource(R.string.agvn_nc_set_light),
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, bottom = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    Row(Modifier.fillMaxWidth().padding(bottom = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(selected = !view.all, onClick = { view.setAll(false) }, label = { Text(stringResource(R.string.agvn_nc_set_simple)) })
        FilterChip(selected = view.all, onClick = { view.setAll(true) }, label = { Text(stringResource(R.string.agvn_nc_set_all)) })
    }
}

/** How many settings differ from the recommendation, and the way back to it, asked first. */
@Composable
internal fun AgvnRecommendedCard(changed: Int, back: () -> Unit) {
    var asking by remember { mutableStateOf(false) }
    SettingsCard {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (changed == 0) stringResource(R.string.agvn_nc_set_same) else stringResource(R.string.agvn_nc_set_count, changed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(onClick = { asking = true }, enabled = changed > 0, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.agvn_nc_set_back))
            }
        }
    }
    if (asking) AlertDialog(
        onDismissRequest = { asking = false },
        title = { Text(stringResource(R.string.agvn_nc_set_back)) },
        text = { Text(stringResource(R.string.agvn_nc_set_back_ask)) },
        confirmButton = { TextButton(onClick = { asking = false; back() }) { Text(stringResource(R.string.agvn_nc_set_back_yes)) } },
        dismissButton = { TextButton(onClick = { asking = false }) { Text(stringResource(R.string.agvn_cancel)) } }
    )
}
