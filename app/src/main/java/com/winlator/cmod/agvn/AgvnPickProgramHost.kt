/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn

import android.view.ViewGroup
import androidx.activity.ComponentDialog
import androidx.compose.ui.platform.ComposeView
import com.winlator.cmod.MainActivity
import com.winlator.cmod.ui.theme.WinZTheme
import java.io.File
import java.util.function.BiConsumer

/**
 * The folder picker of "Thêm game" full screen above the library, for a card that lost its program ([AgvnPickProgram]) or
 * whose game was moved ([AgvnMovedGame]). It opens at [show]'s start when that is a folder; picked gets the file or the
 * folder chosen, and what closes the picker.
 */
internal object AgvnPickProgramHost {
    @Suppress("DEPRECATION") // systemUiVisibility: as AgvnAddGameHost
    @JvmStatic
    fun show(activity: MainActivity, start: File?, picked: BiConsumer<File, Runnable>) {
        val dialog = ComponentDialog(activity, android.R.style.Theme_DeviceDefault_NoActionBar_Fullscreen)
        val pick = { file: File -> picked.accept(file) { dialog.dismiss() } }
        val view = ComposeView(activity)
        view.setContent {
            WinZTheme { AgvnFolderBrowser(onBack = { dialog.dismiss() }, onScan = pick, onPickFile = pick, start = start) }
        }
        dialog.setContentView(view, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        dialog.window?.let { w ->
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            w.decorView.systemUiVisibility = activity.window.decorView.systemUiVisibility
        }
        dialog.show()
    }
}
