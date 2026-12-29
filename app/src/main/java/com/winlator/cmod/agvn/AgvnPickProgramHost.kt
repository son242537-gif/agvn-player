/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn

import android.view.ViewGroup
import androidx.activity.ComponentDialog
import androidx.compose.ui.platform.ComposeView
import com.winlator.cmod.MainActivity
import com.winlator.cmod.container.Shortcut
import com.winlator.cmod.ui.theme.WinZTheme
import java.io.File

/** The folder picker of "Thêm game" for [AgvnPickProgram], full screen above the library, at the game's folder when known. */
internal object AgvnPickProgramHost {
    @Suppress("DEPRECATION") // systemUiVisibility: as AgvnAddGameHost
    @JvmStatic
    fun show(activity: MainActivity, shortcut: Shortcut) {
        val dialog = ComponentDialog(activity, android.R.style.Theme_DeviceDefault_NoActionBar_Fullscreen)
        val picked = { file: File -> AgvnPickProgram.picked(activity, shortcut, file) { dialog.dismiss() } }
        val start = File(shortcut.getExtra(AgvnGameImporter.EXTRA_GAME_DIR))
        val view = ComposeView(activity)
        view.setContent {
            WinZTheme { AgvnFolderBrowser(onBack = { dialog.dismiss() }, onScan = picked, onPickFile = picked, start = start) }
        }
        dialog.setContentView(view, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        dialog.window?.let { w ->
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            w.decorView.systemUiVisibility = activity.window.decorView.systemUiVisibility
        }
        dialog.show()
    }
}
