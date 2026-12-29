/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn

import android.os.Environment
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.winlator.cmod.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Folder picker for "Chọn thư mục khác": storage list, then folders and the game files of the open folder. "Quét thư mục
 * này" scans the open folder. Tapping an .exe adds that very exe (any game, even one the scan does not pick); tapping
 * index.html, Game.ini or an RPG Maker archive adds the game of that folder, also a phone copy without an .exe; a page or
 * a pack in a folder that holds no game is one by itself ([AgvnFileGame]).
 * With [archives] it is the picker of "Thêm từ tệp nén": it opens at [start] and lists downloaded archives instead, one
 * row per split archive ([AgvnArchiveKind.pickable]); there is nothing to scan.
 */
@Composable
fun AgvnFolderBrowser(onBack: () -> Unit, onScan: (File) -> Unit, onPickFile: (File) -> Unit, archives: Boolean = false, start: File? = null) {
    var path by rememberSaveable { mutableStateOf(start?.takeIf { it.isDirectory }?.absolutePath) }
    val current = path?.let { File(it) }
    val context = LocalContext.current
    val volumes = remember { AgvnGameImporter.storageVolumes() }
    val internal = remember { Environment.getExternalStorageDirectory() }
    fun volumeLabel(v: File): String =
        if (v == internal) context.getString(R.string.agvn_internal_storage) else context.getString(R.string.agvn_folder_sd, v.name)
    fun goUp() {
        path = if (current == null || volumes.any { it == current }) null else current.parent
    }
    BackHandler { if (current == null) onBack() else goUp() }

    // (file, is a game file): folders first, then the .exe and other game files
    val children by produceState<List<Pair<File, Boolean>>?>(null, path) {
        value = null
        value = if (current == null) volumes.map { it to false } else withContext(Dispatchers.IO) {
            val files = current.listFiles { f -> !f.name.startsWith(".") } ?: emptyArray()
            val dirs = files.filter { it.isDirectory }.sortedBy { AgvnGameTitle.searchKey(it.name) }
            val picks = if (archives) {
                AgvnArchiveKind.pickable(files.filter { it.isFile }.map { it.name }.toTypedArray()).map { File(current, it) }
            } else {
                files.filter { it.isFile && (it.name.endsWith(".exe", ignoreCase = true) || AgvnLightGame.isGameFile(it.name)) }
            }.sortedBy { AgvnGameTitle.searchKey(it.name) }
            dirs.map { it to false } + picks.map { it to true }
        }
    }
    val shownPath = current?.let { dir ->
        val volume = volumes.firstOrNull { dir.absolutePath == it.absolutePath || dir.absolutePath.startsWith(it.absolutePath + "/") }
        if (volume == null) dir.absolutePath else volumeLabel(volume) + dir.absolutePath.removePrefix(volume.absolutePath)
    } ?: stringResource(R.string.agvn_folder_drives)

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 720.dp).fillMaxSize().padding(horizontal = 12.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.agvn_add_back)) }
                Text(stringResource(if (archives) R.string.agvn_unpack_pick_title else R.string.agvn_folder_title), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Text(
                stringResource(if (archives) R.string.agvn_unpack_pick_hint else R.string.agvn_folder_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { goUp() }, enabled = current != null) {
                    Icon(Icons.Outlined.ArrowUpward, null, Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text(stringResource(R.string.agvn_folder_up))
                }
                Spacer(Modifier.size(10.dp))
                Text(shownPath, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            }
            HorizontalDivider()
            val list = children
            Box(Modifier.fillMaxWidth().weight(1f)) {
                if (list != null && list.isEmpty()) {
                    Text(
                        stringResource(if (archives) R.string.agvn_unpack_pick_empty else R.string.agvn_folder_empty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center).padding(24.dp)
                    )
                } else if (list != null) {
                    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 4.dp)) {
                        items(list, key = { it.first.absolutePath }) { (file, exe) ->
                            val icon = when {
                                exe -> if (archives) Icons.Outlined.FolderZip else Icons.Outlined.SportsEsports
                                current != null -> Icons.Outlined.Folder
                                file == internal -> Icons.Outlined.Smartphone
                                else -> Icons.Outlined.SdStorage
                            }
                            FolderRow(icon, if (current == null) volumeLabel(file) else file.name) {
                                if (exe) onPickFile(file) else path = file.absolutePath
                            }
                        }
                    }
                }
            }
            if (!archives) Button(
                onClick = { current?.let(onScan) },
                enabled = current != null,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            ) { Text(stringResource(R.string.agvn_folder_scan)) }
        }
    }
}

@Composable
private fun FolderRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
