/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/** "Sao lưu cả thư viện" in "Cài đặt": what a tap does. The player says where the file goes ([AgvnWholeMake]). */
@Composable
fun rememberAgvnWholeMake(): () -> Unit {
    val activity = LocalContext.current as Activity
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) AgvnWholeMake.start(activity, uri)
    }
    return { AgvnWholeMake.ask(activity) { picker.launch(it) } }
}

/** "Khôi phục cả thư viện" ([AgvnWholeBack]). Any file can be picked: some phones do not know a .zip as one. */
@Composable
fun rememberAgvnWholeBack(): () -> Unit {
    val activity = LocalContext.current as Activity
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) AgvnWholeBack.start(activity, uri)
    }
    return { picker.launch(arrayOf("*/*")) }
}
