/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Environment
import android.text.format.Formatter
import androidx.activity.compose.setContent
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.winlator.cmod.R
import com.winlator.cmod.container.Shortcut
import com.winlator.cmod.ui.applyAppFullscreen
import com.winlator.cmod.ui.theme.WinZTheme
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

/** "Dung lượng", from Cài đặt: how much room each game takes, the largest first; a tap removes one with its files. */
class AgvnStorageActivity : AppCompatActivity() {
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(AgvnLanguage.wrap(base)) // the app's language
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AgvnNight.start(this)
        AgvnOrientation.start(this, false)
        applyAppFullscreen(this)
        setContent { WinZTheme { AgvnStorageScreen(this) } }
    }

    companion object {
        @JvmStatic
        fun open(context: Context) = context.startActivity(Intent(context, AgvnStorageActivity::class.java))
    }
}

/** A game and the folder it has for itself, if any. */
private class StorageRow(val game: Shortcut, val folder: File?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AgvnStorageScreen(activity: AgvnStorageActivity) {
    var round by remember { mutableIntStateOf(0) } // one more once something was removed
    var rows by remember { mutableStateOf<List<StorageRow>?>(null) }
    val sizes = remember { mutableStateMapOf<String, Long>() } // a folder is counted once
    var cache by remember { mutableLongStateOf(-1L) }
    var free by remember { mutableLongStateOf(0L) }

    LaunchedEffect(round) {
        withContext(Dispatchers.IO) {
            free = Environment.getExternalStorageDirectory().usableSpace
            val library = AgvnStorageGames(activity)
            val found = library.games.map { StorageRow(it, library.folder(it)) }
            rows = found.sortedByDescending { sizes[it.folder?.path] ?: 0L } // by name until they are counted
            cache = library.cache { !isActive }
            for (path in found.mapNotNull { it.folder?.path }.distinct()) {
                if (!isActive) return@withContext
                if (path !in sizes) AgvnGameFolder.size(File(path)) { !isActive }.let { if (it >= 0) sizes[path] = it }
            }
            rows = found.sortedByDescending { sizes[it.folder?.path] ?: 0L }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.agvn_nc_dung_title)) },
                navigationIcon = {
                    IconButton(onClick = { activity.finish() }) { Icon(Icons.Outlined.ArrowBack, stringResource(R.string.agvn_ui_app_back)) }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item("free") {
                if (free > 0) Text(stringResource(R.string.agvn_nc_dung_free, bytes(free)), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(if (rows?.isEmpty() == true) R.string.agvn_nc_dung_none else R.string.agvn_nc_dung_hint),
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(rows.orEmpty(), key = { it.game.file.path }) { row ->
                val folder = row.folder
                StorageCard(
                    row.game.name,
                    if (folder != null) AgvnSaveDialogs.readable(folder) else stringResource(R.string.agvn_nc_dung_no_folder),
                    if (folder != null) sizes[folder.path]?.let { bytes(it) } ?: "…" else ""
                ) {
                    AgvnRemoveGame.ask(activity, row.game) { round++ }
                }
            }
            item("cache") {
                StorageCard(stringResource(R.string.agvn_nc_dung_cache), stringResource(R.string.agvn_nc_dung_cache_note),
                    if (cache < 0) "…" else bytes(cache)) { askToClear(activity) { round++ } }
            }
        }
    }
}

@Composable
private fun bytes(count: Long): String = Formatter.formatShortFileSize(LocalContext.current, count)

@Composable
private fun StorageCard(title: String, note: String, size: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(10.dp))
            Text(size, fontWeight = FontWeight.SemiBold)
        }
    }
}

private fun askToClear(activity: AgvnStorageActivity, done: () -> Unit) {
    AlertDialog.Builder(activity).setTitle(R.string.agvn_nc_dung_cache).setMessage(R.string.agvn_nc_dung_cache_ask)
        .setPositiveButton(R.string.agvn_nc_dung_cache_clear) { _, _ ->
            Thread {
                AgvnStorageGames(activity.applicationContext).clearCache()
                activity.runOnUiThread(done)
            }.start()
        }
        .setNegativeButton(R.string.agvn_cancel, null).show()
}
