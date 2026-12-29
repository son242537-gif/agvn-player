package com.winlator.cmod.ui.library

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.ViewGroup
import com.winlator.cmod.R
import androidx.activity.ComponentDialog
import androidx.compose.ui.platform.ComposeView
import com.winlator.cmod.container.Shortcut
import com.winlator.cmod.ui.theme.WinZTheme

object GameSavesComposeDialog {
    @JvmStatic
    fun show(activity: Activity, shortcut: Shortcut) {
        val dialog = ComponentDialog(activity, R.style.GameSavesDialog)
        dialog.show()
        dialog.window?.apply {
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            decorView.setBackgroundColor(Color.TRANSPARENT)
            clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setDimAmount(0f)
        }
        dialog.setContentView(ComposeView(activity).apply {
            setBackgroundColor(Color.TRANSPARENT)
            setContent {
                WinZTheme {
                    AgvnGameSaves(shortcut, dialog::dismiss)
                }
            }
        })
        dialog.window?.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
    }
}
