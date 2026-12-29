/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.ui.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.winlator.cmod.R

/** "Chơi tiếp" over the games of the library: the one played last, started with one tap wherever it stands in the list. */
@Composable
internal fun LibraryContinueCard(item: LibraryItem, cb: LibraryCallbacks, artwork: @Composable (Modifier) -> Unit) {
    Surface(
        onClick = { cb.onRun(item.shortcutPath) },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(15.dp),
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary
    ) {
        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            artwork(Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.agvn_nc_lib_continue), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(item.name, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) { Icon(Icons.Outlined.PlayArrow, null, Modifier.size(28.dp)) }
        }
    }
}

/** The same beside the filters of the library held sideways, whose games stand in one row under them. */
@Composable
internal fun LibraryContinueButton(item: LibraryItem, cb: LibraryCallbacks) {
    Surface(
        onClick = { cb.onRun(item.shortcutPath) },
        modifier = Modifier.padding(start = 8.dp),
        shape = CircleShape,
        color = Color.White,
        contentColor = Color.Black
    ) {
        Row(Modifier.padding(start = 10.dp, end = 16.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.PlayArrow, null, Modifier.size(22.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                stringResource(R.string.agvn_nc_lib_continue) + ": " + item.name,
                modifier = Modifier.widthIn(max = 230.dp),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
