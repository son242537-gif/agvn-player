/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.ui.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.winlator.cmod.R
import com.winlator.cmod.agvn.AgvnSaveKeeper
import com.winlator.cmod.agvn.AgvnSaveScreen
import com.winlator.cmod.agvn.agvnSwitchRow
import com.winlator.cmod.container.Shortcut
import com.winlator.cmod.ui.settings.SettingHelpButton

/** "Tự động sao lưu", and why nothing is copied by itself though it is on. */
@Composable
internal fun AutoSwitch(shortcut: Shortcut, saves: AgvnSaveScreen, enabled: Boolean, changed: () -> Unit) {
    var on by remember(saves) { mutableStateOf(saves.auto) }
    val label = stringResource(R.string.agvn_ui_library_auto_backup)
    Row(
        Modifier.agvnSwitchRow(on, enabled) {
            on = it
            AgvnSaveKeeper.set(shortcut, it)
            changed()
        },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, fontWeight = FontWeight.SemiBold)
            Small(saves.note.ifEmpty { stringResource(R.string.agvn_nc_luu_auto_how) })
        }
        SettingHelpButton(label)
        Switch(checked = on, onCheckedChange = null, enabled = enabled)
    }
}

@Composable
internal fun CopyRow(copy: AgvnSaveScreen.Copy, enabled: Boolean, onRestore: () -> Unit) {
    val restore = stringResource(R.string.agvn_ui_library_restore)
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .52f))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(copy.date, style = MaterialTheme.typography.bodyLarge)
            Small(copy.about)
        }
        TextButton(
            onClick = onRestore,
            modifier = Modifier.semantics { contentDescription = "$restore ${copy.date}" },
            enabled = enabled
        ) { Text(restore) }
    }
}

/** A heading, and what it is of. */
@Composable
internal fun Part(title: Int, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        if (text.isNotEmpty()) Small(text)
    }
}

@Composable
internal fun Small(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
