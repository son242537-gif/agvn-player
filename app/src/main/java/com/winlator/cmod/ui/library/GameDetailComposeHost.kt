package com.winlator.cmod.ui.library

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.winlator.cmod.MainActivity
import com.winlator.cmod.R
import com.winlator.cmod.agvn.AgvnCardMove
import com.winlator.cmod.agvn.AgvnCardText
import com.winlator.cmod.agvn.AgvnCheckFiles
import com.winlator.cmod.agvn.AgvnPatchGame
import com.winlator.cmod.agvn.agvnFocusFirst
import com.winlator.cmod.container.Shortcut
import com.winlator.cmod.ui.KeepLandscapeChromeHidden
import com.winlator.cmod.ui.applyAppFullscreen
import com.winlator.cmod.ui.theme.WinZTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

interface GameDetailCallbacks {
    /** AGVN: the game of the page, whose card and name may have changed since it opened. */
    fun shortcut(): Shortcut
    fun onPlay()
    fun onConfigure()
    fun onArguments()
    fun onSaves()
    fun onFavorite(favorite: Boolean)
    fun onRemove()
    fun onRepair()
    fun onQuality()
    fun onSendLogs()
}

object GameDetailComposeHost {
    @JvmStatic
    fun create(context: Context, title: String, artworkPath: String?, fallback: Bitmap?, favorite: Boolean, callbacks: GameDetailCallbacks): ComposeView {
        applyAppFullscreen(context as? MainActivity)
        return ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent { WinZTheme { GameDetailScreen(title, artworkPath, fallback, favorite, callbacks) } }
        }
    }
}

@Composable
private fun GameDetailScreen(title: String, artworkPath: String?, fallback: Bitmap?, initialFavorite: Boolean, callbacks: GameDetailCallbacks) {
    val landscape = LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp
    val activity = LocalContext.current as? MainActivity

    if (landscape) {
        KeepLandscapeChromeHidden(activity, restoreChromeOnPortrait = false)
    }

    DisposableEffect(activity, landscape) {
        if (!landscape) {
            activity?.setBottomNavigationVisible(false)
            activity?.setMainToolbarVisible(true)
        }
        onDispose { }
    }

    val artwork by produceState<Bitmap?>(fallback, artworkPath, fallback) {
        value = withContext(Dispatchers.IO) { artworkPath?.takeIf { File(it).isFile }?.let(BitmapFactory::decodeFile) ?: fallback }
    }
    // AGVN: the same words as on the card, read again when the player is back from the game
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val lines by produceState("\n", lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            value = withContext(Dispatchers.IO) { AgvnCardText.of(context, callbacks.shortcut()) }
        }
    }
    var favorite by remember(initialFavorite) { mutableStateOf(initialFavorite) }
    val toggle = {
        favorite = !favorite
        callbacks.onFavorite(favorite)
    }
    if (landscape) LandscapeDetail(title, lines, artwork, favorite, callbacks, toggle)
    else PortraitDetail(title, lines, artwork, favorite, callbacks, toggle)
}

@Composable
private fun LandscapeDetail(title: String, subtitle: String, artwork: Bitmap?, favorite: Boolean, callbacks: GameDetailCallbacks, toggleFavorite: () -> Unit) {
    val activity = LocalContext.current as? MainActivity
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (artwork != null) Image(artwork.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(listOf(Color.Black.copy(.93f), Color.Black.copy(.70f), Color.Black.copy(.28f)))))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(.18f), Color.Transparent, Color.Black.copy(.55f)))))

        Surface(
            onClick = { activity?.onBackPressedDispatcher?.onBackPressed() },
            modifier = Modifier.align(Alignment.TopStart).padding(start = 18.dp, top = 16.dp).size(48.dp),
            shape = RoundedCornerShape(12.dp),
            color = Color.Black.copy(.62f),
            contentColor = Color.White,
            border = BorderStroke(1.dp, Color.White.copy(.16f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.ArrowBack, stringResource(R.string.agvn_ui_library_back), modifier = Modifier.size(24.dp))
            }
        }

        Row(
            modifier = Modifier.fillMaxSize().padding(start = 78.dp, end = 34.dp, top = 24.dp, bottom = 24.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.weight(1f).fillMaxHeight().widthIn(max = 590.dp),
                shape = RoundedCornerShape(20.dp),
                color = Color.Black.copy(.42f),
                border = BorderStroke(1.dp, Color.White.copy(.16f))
            ) {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Text(title, color = Color.White, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                            Text(subtitle, color = Color.White.copy(.72f), style = MaterialTheme.typography.bodyLarge)
                        }
                        IconButton(onClick = toggleFavorite) {
                            Icon(if (favorite) Icons.Outlined.Star else Icons.Outlined.StarBorder, stringResource(R.string.agvn_ui_library_favorite), tint = Color.White)
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = callbacks::onPlay,
                        modifier = Modifier.fillMaxWidth().agvnFocusFirst(true).heightIn(min = 52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
                    ) {
                        Icon(Icons.Outlined.PlayArrow, null)
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.agvn_ui_library_play), fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(10.dp))
                    DetailActions(2, Color.White.copy(.72f), callbacks)
                }
            }
            Spacer(Modifier.weight(.75f))
        }
    }
}

@Composable
private fun PortraitDetail(title: String, subtitle: String, artwork: Bitmap?, favorite: Boolean, callbacks: GameDetailCallbacks, toggleFavorite: () -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(Modifier.fillMaxWidth().aspectRatio(1.28f).background(MaterialTheme.colorScheme.surface)) {
            if (artwork != null) Image(artwork.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(.18f), Color.Transparent, Color.Black.copy(.88f)))))
            IconButton(onClick = toggleFavorite, modifier = Modifier.align(Alignment.TopEnd).padding(12.dp).size(48.dp)) {
                Icon(if (favorite) Icons.Outlined.Star else Icons.Outlined.StarBorder, stringResource(R.string.agvn_ui_library_favorite), tint = Color.White)
            }
            Column(Modifier.align(Alignment.BottomStart).padding(22.dp)) {
                Text(title, color = Color.White, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = Color.White.copy(.72f), style = MaterialTheme.typography.bodyMedium)
            }
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = callbacks::onPlay,
                modifier = Modifier.fillMaxWidth().agvnFocusFirst(true).heightIn(min = 54.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
            ) { Icon(Icons.Outlined.PlayArrow, null); Spacer(Modifier.size(8.dp)); Text(stringResource(R.string.agvn_ui_library_play), fontWeight = FontWeight.Bold) }
            DetailActions(1, MaterialTheme.colorScheme.onSurfaceVariant, callbacks)
            Spacer(Modifier.height(12.dp))
        }
    }
}

/**
 * AGVN: the buttons below "Chơi", [columns] in a row: first what helps a game that runs badly, as in the game's
 * menu in the library. "Nâng cao" starts closed: what the game runs with, and the environment without the game.
 */
@Composable
private fun DetailActions(columns: Int, textColor: Color, callbacks: GameDetailCallbacks) {
    val context = LocalContext.current
    var advanced by rememberSaveable { mutableStateOf(false) }
    val environment by produceState("", advanced) {
        if (advanced) value = withContext(Dispatchers.IO) { libraryEnvironmentLabel(context, callbacks.shortcut()) }
    }
    val card by produceState(false, advanced) { // AGVN: a memory card is in the phone
        if (advanced) value = withContext(Dispatchers.IO) { AgvnCardMove.hasCard() }
    }
    val actions = listOf<Triple<ImageVector, Int, () -> Unit>>(
        Triple(Icons.Outlined.Build, R.string.agvn_ui_library_repair, callbacks::onRepair),
        Triple(Icons.Outlined.Speed, R.string.agvn_ui_library_quality, callbacks::onQuality),
        Triple(Icons.Outlined.BugReport, R.string.agvn_ui_library_send_logs, callbacks::onSendLogs),
        Triple(Icons.Outlined.Settings, R.string.agvn_ui_library_configure, callbacks::onConfigure),
        Triple(Icons.Outlined.Folder, R.string.agvn_ui_library_saves, callbacks::onSaves),
        Triple(if (advanced) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, R.string.agvn_ui_library_cat_advanced) { advanced = !advanced }
    )
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        actions.chunked(columns).forEach { row ->
            Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (icon, label, click) ->
                    DetailAction(icon, stringResource(label), Modifier.weight(1f).fillMaxHeight(), click)
                }
            }
        }
        if (advanced) {
            Text(environment, color = textColor, style = MaterialTheme.typography.bodyMedium)
            DetailAction(Icons.Outlined.Folder, stringResource(R.string.agvn_nc_place_point), Modifier.fillMaxWidth(), { // AGVN
                com.winlator.cmod.agvn.AgvnMovedGame.pick(context as MainActivity, callbacks.shortcut())
            })
            DetailAction(Icons.Outlined.PlayArrow, stringResource(R.string.agvn_ui_library_open_environment), Modifier.fillMaxWidth(), callbacks::onArguments)
            DetailAction(Icons.Outlined.Extension, stringResource(R.string.agvn_nc_nen_patch_action), Modifier.fillMaxWidth(), { AgvnPatchGame.start(context, callbacks.shortcut()) })
            DetailAction(Icons.Outlined.Checklist, stringResource(R.string.agvn_nc_nen_check_action), Modifier.fillMaxWidth(), { AgvnCheckFiles.start(context, callbacks.shortcut()) })
            if (card) DetailAction(Icons.Outlined.SdStorage, stringResource(R.string.agvn_nc_nen_place_action), Modifier.fillMaxWidth(), { AgvnCardMove.start(context, callbacks.shortcut()) })
        }
        DetailAction(Icons.Outlined.DeleteOutline, stringResource(R.string.agvn_ui_library_remove), Modifier.fillMaxWidth(), callbacks::onRemove, true)
    }
}

@Composable
private fun DetailAction(icon: ImageVector, label: String, modifier: Modifier, onClick: () -> Unit, destructive: Boolean = false) {
    val tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 54.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (destructive) MaterialTheme.colorScheme.errorContainer.copy(.22f) else MaterialTheme.colorScheme.surface.copy(.90f),
        contentColor = tint,
        border = BorderStroke(1.dp, if (destructive) MaterialTheme.colorScheme.error.copy(.62f) else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null)
            Spacer(Modifier.size(10.dp))
            Text(label, fontWeight = FontWeight.SemiBold)
        }
    }
}
