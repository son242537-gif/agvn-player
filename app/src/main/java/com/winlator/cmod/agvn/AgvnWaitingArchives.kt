/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn

import android.content.res.Configuration
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.winlator.cmod.MainActivity
import com.winlator.cmod.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * "Thêm game": the archives in Download that the app offered and the player skipped ([AgvnNewArchive.waiting]), the
 * newest two (one on a phone lying down), a tap unpacks. All others are behind "Thêm từ tệp nén". Looked at again with
 * every scan ([scanned]: its result). [onAdded]: for the game that was added ([AgvnAdded.say]); [onUnpacked]: there is a new folder in AGVN.
 */
@Composable
fun AgvnWaitingArchives(scanned: List<AgvnImportEntry>?, onAdded: Runnable, onUnpacked: () -> Unit) {
    val activity = LocalContext.current as? MainActivity ?: return
    val waiting by produceState(emptyList<Pair<File, String>>(), scanned) {
        value = withContext(Dispatchers.IO) {
            AgvnNewArchive.waiting(activity).map { File(AgvnNewArchive.folder(), it.name) to archiveNote(activity, it.total, it.latest) }
        }
    }
    if (waiting.isEmpty()) return
    Text(
        stringResource(R.string.agvn_nc_nen_waiting),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 6.dp, top = 10.dp)
    )
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    for ((archive, note) in waiting.take(if (landscape) 1 else 2)) FolderRow(Icons.Outlined.FolderZip, archive.name, note) {
        AgvnUnpackFlow.run(activity, archive, onAdded) { onUnpacked() }
    }
}
