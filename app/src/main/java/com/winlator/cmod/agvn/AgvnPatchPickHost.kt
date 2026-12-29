/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn

import android.os.Environment
import android.view.ViewGroup
import androidx.activity.ComponentDialog
import androidx.compose.ui.platform.ComposeView
import com.winlator.cmod.MainActivity
import com.winlator.cmod.ui.theme.WinZTheme
import java.io.File
import java.util.function.Consumer

/** The archive picker of "Thêm từ tệp nén" for [AgvnPatchGame], full screen above the game's page, at Download. */
internal object AgvnPatchPickHost {
    @Suppress("DEPRECATION") // systemUiVisibility: as AgvnAddGameHost
    @JvmStatic
    fun show(activity: MainActivity, picked: Consumer<File>) {
        val dialog = ComponentDialog(activity, android.R.style.Theme_DeviceDefault_NoActionBar_Fullscreen)
        val start = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        val view = ComposeView(activity)
        view.setContent {
            WinZTheme {
                AgvnFolderBrowser(onBack = { dialog.dismiss() }, onScan = {}, onPickFile = { dialog.dismiss(); picked.accept(it) }, archives = true, start = start, patch = true)
            }
        }
        dialog.setContentView(view, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        dialog.window?.let { w ->
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            w.decorView.systemUiVisibility = activity.window.decorView.systemUiVisibility
        }
        dialog.show()
    }
}
