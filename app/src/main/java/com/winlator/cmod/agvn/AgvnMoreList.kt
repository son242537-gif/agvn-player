/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
import com.winlator.cmod.R
import com.winlator.cmod.contents.ContentsManager
import com.winlator.cmod.contents.RemoteDriverCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * What other people's repositories offer for download. The settings of a game show what is on the phone; somebody else's
 * server is asked only when the player taps "Tải thêm" at the end of a choice ([AgvnMoreItem]), and its answer is kept
 * until the app ends. Before, each opening of the settings asked, and so did every change of DXVK, VKD3D or driver.
 */
internal class AgvnMoreList<T : Any>(private val load: (Context) -> T?) {
    /** The answer; null: not asked yet, or nobody answered. */
    var found by mutableStateOf<T?>(null)
        private set
    var asking by mutableStateOf(false)
        private set

    fun ask(context: Context) {
        if (asking) return
        asking = true
        val app = context.applicationContext
        val failed = context.getString(R.string.agvn_nc_more_versions_failed) // the activity has the app's language
        MainScope().launch {
            found = withContext(Dispatchers.IO) { runCatching { load(app) }.getOrNull() }
            asking = false
            if (found == null) Toast.makeText(app, failed, Toast.LENGTH_LONG).show()
        }
    }

    /** The player set another address: the answer of the old one is no longer shown. */
    fun forget() {
        found = null
    }

    companion object {
        /** contents.json: the versions of DXVK, VKD3D, FEX, Box64 and Wine. */
        @JvmField
        val VERSIONS = AgvnMoreList { context ->
            val url = PreferenceManager.getDefaultSharedPreferences(context)
                .getString("downloadable_contents_url", ContentsManager.REMOTE_PROFILES) ?: ContentsManager.REMOTE_PROFILES
            OkHttpClient().newCall(Request.Builder().url(url).build()).execute().use { response ->
                if (response.isSuccessful) response.body?.string()?.takeIf { it.trimStart().startsWith("[") } else null
            }
        }

        @JvmField
        val DRIVERS = AgvnMoreList { context -> RemoteDriverCatalog.load(context).ifEmpty { null } }
    }
}

/** The last entry of a choice, "Tải thêm"; gone once [list] is there. */
@Composable
internal fun AgvnMoreItem(list: AgvnMoreList<*>) {
    if (list.found != null) return
    val context = LocalContext.current
    DropdownMenuItem(
        text = { Text(stringResource(if (list.asking) R.string.agvn_ui_app_downloading else R.string.agvn_nc_more_versions)) },
        trailingIcon = { if (list.asking) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) },
        onClick = { list.ask(context) }
    )
}
