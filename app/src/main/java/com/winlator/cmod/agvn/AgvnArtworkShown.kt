/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The picture in [path] for a place of [width] by [height], else [fallback]: at once when it was shown lately. */
@Composable
fun agvnArtwork(path: String?, fallback: Bitmap?, width: Dp, height: Dp): Bitmap? {
    val density = LocalDensity.current
    val w = with(density) { width.roundToPx() }
    val h = with(density) { height.roundToPx() }
    val picture by produceState(path?.let { AgvnArtwork.kept(it, w, h) } ?: fallback, path, fallback, w, h) {
        value = withContext(Dispatchers.IO) { path?.let { AgvnArtwork.read(it, w, h) } ?: fallback }
    }
    return picture
}
