/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.winlator.cmod.MainActivity
import com.winlator.cmod.R
import com.winlator.cmod.container.Shortcut
import com.winlator.cmod.ui.settings.SettingsCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** "File chạy" in a game's settings, with "Đổi" ([AgvnExePick]); nothing for a game with one exe. [changed]: it starts another. */
@Composable
internal fun AgvnExeRow(shortcut: Shortcut, changed: () -> Unit) {
    val activity = LocalContext.current as? MainActivity ?: return
    val exes by produceState<List<String>>(emptyList(), shortcut.file.path) {
        value = withContext(Dispatchers.IO) { AgvnExePick.of(activity, shortcut) }
    }
    if (exes.size < 2) return
    val now = AgvnMovedGame.program(shortcut)
    SettingsCard {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.agvn_nc_exe_label), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(now, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
            }
            TextButton(onClick = { AgvnExePick.choose(activity, exes, now) { AgvnExePick.change(activity, shortcut, it, changed) } }) {
                Text(stringResource(R.string.agvn_ui_container_change))
            }
        }
    }
}
