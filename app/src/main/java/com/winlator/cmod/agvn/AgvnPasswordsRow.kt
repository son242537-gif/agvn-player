/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn

import android.content.Context
import androidx.appcompat.app.AlertDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.winlator.cmod.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.concurrent.thread

/** True while the app remembers a password of an archive ([AgvnPasswords]): "Cài đặt" then has the row that deletes them. */
@Composable
fun rememberAgvnPasswords(): MutableState<Boolean> {
    val context = LocalContext.current
    val any = remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { any.value = withContext(Dispatchers.IO) { AgvnPasswords.of(context).any() } }
    return any
}

/** Deletes the remembered passwords once the player agrees; [any] turns false. */
fun askToForgetAgvnPasswords(context: Context, any: MutableState<Boolean>) {
    AlertDialog.Builder(context)
        .setTitle(R.string.agvn_nc_passwords_forget)
        .setMessage(R.string.agvn_nc_passwords_forget_message)
        .setPositiveButton(R.string.agvn_ui_app_delete) { _, _ ->
            any.value = false
            thread { AgvnPasswords.of(context).forget() }
        }
        .setNegativeButton(R.string.agvn_cancel, null)
        .show()
}
