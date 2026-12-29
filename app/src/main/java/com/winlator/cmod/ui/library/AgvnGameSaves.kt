/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.ui.library

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.winlator.cmod.R
import com.winlator.cmod.agvn.AgvnPickSaves
import com.winlator.cmod.agvn.AgvnSaveDialogs
import com.winlator.cmod.agvn.AgvnSaveFind
import com.winlator.cmod.agvn.AgvnSaveKeeper
import com.winlator.cmod.agvn.AgvnSavePickDir
import com.winlator.cmod.agvn.AgvnSaveReset
import com.winlator.cmod.agvn.AgvnSaveRestore
import com.winlator.cmod.agvn.AgvnSaveScreen
import com.winlator.cmod.container.Shortcut
import com.winlator.cmod.ui.settings.SettingHelpButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * "Save của game", the one screen for the saves of a game: those it has now, the copies of them by date, and what is done
 * with both. It is read again after each of these, off the screen's thread ([AgvnSaveScreen]).
 */
@Composable
internal fun AgvnGameSaves(shortcut: Shortcut, onClose: () -> Unit) {
    val activity = LocalContext.current as Activity
    var turn by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    val saves by produceState<AgvnSaveScreen?>(null, turn) {
        value = withContext(Dispatchers.IO) { AgvnSaveScreen.read(activity, shortcut) }
    }
    val done = Runnable {
        busy = false
        turn++
    }
    val picker = rememberLauncherForActivityResult(AgvnPickSaves()) { files ->
        if (files.isNotEmpty()) {
            busy = true
            AgvnSaveDialogs.importPicked(activity, shortcut, files, done)
        }
    }

    Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            tonalElevation = 8.dp,
            shadowElevation = 18.dp
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.agvn_ui_library_saves_title), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Small(shortcut.name)
                    }
                    TextButton(onClick = onClose) { Text(stringResource(R.string.agvn_ui_library_close)) }
                }
                val now = saves
                if (now == null) {
                    CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally))
                    return@Column
                }
                Part(R.string.agvn_nc_luu_now, now.now)
                if (now.seen.isNotEmpty()) {
                    Part(R.string.agvn_nc_luu_find_seen, now.seen)
                    Button(
                        onClick = {
                            busy = true
                            AgvnSaveFind.ask(activity, shortcut, done)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy
                    ) { Text(stringResource(R.string.agvn_nc_luu_find_look)) }
                }
                if (now.reachable) {
                    AutoSwitch(shortcut, now, !busy) { turn++ }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                busy = true
                                AgvnSaveDialogs.backUp(activity, shortcut, done)
                            },
                            modifier = Modifier.weight(1f),
                            enabled = !busy
                        ) { Text(stringResource(R.string.agvn_ui_library_backup_now)) }
                        OutlinedButton(
                            onClick = { AgvnSaveDialogs.askImport(activity, shortcut) { picker.launch(it) } },
                            modifier = Modifier.weight(1f),
                            enabled = !busy
                        ) { Text(stringResource(R.string.agvn_save_import)) }
                    }
                }
                Part(R.string.agvn_nc_luu_copies, if (now.copies.isEmpty()) stringResource(R.string.agvn_ui_library_no_backup) else "")
                now.copies.forEach { copy ->
                    CopyRow(copy, now.reachable && !busy) {
                        busy = true
                        AgvnSaveRestore.ask(activity, shortcut, copy.zip, done)
                    }
                }
                Part(R.string.agvn_ui_library_backup_folder, now.folder)
                if (now.reachable) Small(stringResource(R.string.agvn_nc_luu_other_phone))
                if (now.places.isNotEmpty()) Part(R.string.agvn_nc_luu_places, now.places)
                if (now.reachable && now.unknown) TextButton(
                    onClick = {
                        busy = true
                        AgvnSavePickDir.start(activity, shortcut, done)
                    },
                    enabled = !busy
                ) { Text(stringResource(R.string.agvn_nc_luu_find_pick)) }
                if (now.told) TextButton(
                    onClick = {
                        AgvnSaveFind.forget(shortcut)
                        turn++
                    },
                    enabled = !busy
                ) { Text(stringResource(R.string.agvn_nc_luu_find_forget)) }
                if (now.reachable) TextButton(
                    onClick = {
                        busy = true
                        AgvnSaveReset.ask(activity, shortcut, done)
                    },
                    enabled = !busy
                ) { Text(stringResource(R.string.agvn_nc_luu_reset), color = MaterialTheme.colorScheme.error) }
            }
        }
    }
}

/** "Tự động sao lưu", and why nothing is copied by itself though it is on. */
@Composable
private fun AutoSwitch(shortcut: Shortcut, saves: AgvnSaveScreen, enabled: Boolean, changed: () -> Unit) {
    var on by remember(saves) { mutableStateOf(saves.auto) }
    val label = stringResource(R.string.agvn_ui_library_auto_backup)
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, fontWeight = FontWeight.SemiBold)
            Small(saves.note.ifEmpty { stringResource(R.string.agvn_nc_luu_auto_how) })
        }
        SettingHelpButton(label)
        Switch(
            checked = on,
            onCheckedChange = {
                on = it
                AgvnSaveKeeper.set(shortcut, it)
                changed()
            },
            enabled = enabled
        )
    }
}

@Composable
private fun CopyRow(copy: AgvnSaveScreen.Copy, enabled: Boolean, onRestore: () -> Unit) {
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
private fun Part(title: Int, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        if (text.isNotEmpty()) Small(text)
    }
}

@Composable
private fun Small(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
