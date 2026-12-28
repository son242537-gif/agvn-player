package com.winlator.cmod.ui.library

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Photo
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap as composeAsImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.winlator.cmod.MainActivity
import com.winlator.cmod.R
import com.winlator.cmod.agvn.AgvnCardText
import com.winlator.cmod.agvn.AgvnRedDot
import com.winlator.cmod.agvn.rememberAgvnUpdateDot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

internal fun Bitmap.asImageBitmap(): ImageBitmap = this.composeAsImageBitmap()

@Composable
internal fun LibraryRoot(
    items: List<LibraryItem>,
    grid: Boolean,
    query: String,
    selectedShortcutPath: MutableState<String?>,
    cb: LibraryCallbacks
) {
    val selection = remember { LibrarySelection() } // AGVN: "Chọn nhiều game"
    LaunchedEffect(items) { selection.keepOnly(items.mapTo(HashSet()) { it.shortcutPath }) }
    BackHandler(enabled = selection.active) { selection.end() }
    CompositionLocalProvider(LocalLibrarySelection provides selection) {
        LibraryRootBody(items, grid, query, selectedShortcutPath, cb, selection)
    }
}

@Composable
private fun LibraryRootBody(
    items: List<LibraryItem>,
    grid: Boolean,
    query: String,
    selectedShortcutPath: MutableState<String?>,
    cb: LibraryCallbacks,
    selection: LibrarySelection
) {
    var filterName by rememberSaveable { mutableStateOf(LibraryFilter.All.name) }
    val filter = LibraryFilter.valueOf(filterName)
    val visible = remember(items, filter, query) {
        val source = when (filter) {
            LibraryFilter.All -> items
            LibraryFilter.Favorites -> items.filter { it.favorite }
            LibraryFilter.Recent -> items.sortedByDescending { it.lastRunAt }
        }
        if (query.isBlank()) source else source.filter { it.name.contains(query, true) }
    }
    val configuration = LocalConfiguration.current
    val landscape = configuration.screenWidthDp > configuration.screenHeightDp
    val activity = LocalContext.current as? MainActivity
    DisposableEffect(activity, landscape) {
        activity?.setBottomNavigationVisible(!landscape)
        activity?.setMainToolbarVisible(!landscape)
        onDispose {
            activity?.setBottomNavigationVisible(true)
            activity?.setMainToolbarVisible(true)
        }
    }

    if (landscape && visible.isNotEmpty() && !grid && !selection.active) {
        var menu by remember { mutableStateOf<LibraryItem?>(null) }
        LandscapePagerCore(
            items = visible,
            selectedShortcutPath = selectedShortcutPath,
            callbacks = cb,
            header = {
                LibraryLandscapeHeader(
                    activity = activity,
                    grid = grid,
                    onArtwork = true,
                    onGridViewChanged = cb::onGridViewChanged
                )
                Spacer(Modifier.height(7.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    LibraryFilter.values().forEach { option ->
                        LibraryFilterChip(stringResource(option.label), option == filter) { filterName = option.name }
                    }
                }
            },
            footerActions = { item ->
                IconButton(onClick = { menu = item }) { Icon(Icons.Outlined.MoreVert, stringResource(R.string.agvn_ui_library_more_options), tint = Color.White) }
            }
        )
        menu?.let { LibraryItemMenuCompat(it, cb) { menu = null } }
        return
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 14.dp)) {
        if (landscape) {
            LibraryLandscapeHeader(
                activity = activity,
                grid = grid,
                onArtwork = false,
                onGridViewChanged = cb::onGridViewChanged
            )
            Spacer(Modifier.height(7.dp))
        }
        if (selection.active) LibrarySelectionBar(selection, visible, cb::onRemoveMany)
        Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LibraryFilter.values().forEach { option ->
                LibraryFilterChip(stringResource(option.label), option == filter) { filterName = option.name }
            }
        }
        if (visible.isEmpty()) {
            if (query.isNotBlank() || (filter != LibraryFilter.All && items.isNotEmpty())) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(if (query.isNotBlank()) R.string.agvn_ui_library_no_match else R.string.agvn_ui_library_none_here),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Surface(
                        onClick = { activity?.let { com.winlator.cmod.agvn.AgvnImportDialog.show(it) } },
                        modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                modifier = Modifier.size(72.dp),
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Box(contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Add, null, modifier = Modifier.size(34.dp)) }
                            }
                            Spacer(Modifier.height(16.dp))
                            Text(stringResource(R.string.agvn_ui_library_add_game), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(if (grid) 172.dp else 360.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 112.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(visible, key = { it.id }) { item ->
                    if (grid) CoverArtworkCard(item, cb) else CompactArtworkCard(item, cb)
                }
            }
        }
    }
}

@Composable
private fun LibraryLandscapeHeader(
    activity: MainActivity?,
    grid: Boolean,
    onArtwork: Boolean,
    onGridViewChanged: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.agvn_ui_library_library),
            color = if (onArtwork) Color.White else MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Medium
        )
        Spacer(Modifier.weight(1f))
        LibraryTopIcon(if (grid) Icons.Outlined.ViewList else Icons.Outlined.GridView, false) {
            onGridViewChanged(!grid)
        }
        // AGVN: "+" names both ways to add a game; unpacking an archive was only at the bottom of "Thêm game"
        var addMenu by remember { mutableStateOf(false) }
        Box {
            LibraryTopIcon(Icons.Outlined.Add, false) { addMenu = true }
            DropdownMenu(expanded = addMenu, onDismissRequest = { addMenu = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.agvn_add_from_phone)) },
                    leadingIcon = { Icon(Icons.Outlined.Add, null) },
                    onClick = { addMenu = false; activity?.let { com.winlator.cmod.agvn.AgvnImportDialog.show(it) } }
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.agvn_unpack_action)) },
                    leadingIcon = { Icon(Icons.Outlined.FolderZip, null) },
                    onClick = { addMenu = false; activity?.let { com.winlator.cmod.agvn.AgvnImportDialog.showArchive(it) } }
                )
            }
        }
        LibraryTopIcon(Icons.Outlined.HelpOutline, false) { activity?.let { com.winlator.cmod.agvn.AgvnGuideActivity.open(it) } }
        LibraryTopIcon(Icons.Outlined.Home, true) {}
        LibraryTopIcon(Icons.Outlined.SportsEsports, false) { activity?.navigateToMainDestination(R.id.main_menu_input_controls) }
        LibraryTopIcon(Icons.Outlined.Settings, false, rememberAgvnUpdateDot()) { activity?.navigateToMainDestination(R.id.main_menu_settings) }
        LibraryOrientationMenu(activity)
    }
}

@Composable
private fun LibraryOrientationMenu(activity: MainActivity?) {
    var expanded by remember { mutableStateOf(false) }
    var orientationRevision by remember { mutableStateOf(0) }
    val orientationState = remember(activity, orientationRevision) {
        Triple(
            activity?.isOrientationLocked ?: false,
            activity?.isVerticalModeEnabled ?: false,
            activity?.isHorizontalModeEnabled ?: false
        )
    }

    Box {
        LibraryTopIcon(Icons.Outlined.MoreVert, false) { expanded = true }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            OrientationToggleMenuItem(stringResource(R.string.agvn_ui_library_lock_orientation), orientationState.first) {
                activity?.toggleOrientationLock()
                orientationRevision++
            }
            OrientationToggleMenuItem(stringResource(R.string.agvn_ui_library_portrait_mode), orientationState.second) {
                activity?.toggleVerticalMode()
                orientationRevision++
            }
            OrientationToggleMenuItem(stringResource(R.string.agvn_ui_library_landscape_mode), orientationState.third) {
                activity?.toggleHorizontalMode()
                orientationRevision++
            }
        }
    }
}

@Composable
private fun OrientationToggleMenuItem(label: String, checked: Boolean, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(label) },
        trailingIcon = { Switch(checked = checked, onCheckedChange = null) },
        onClick = onClick
    )
}

@Composable
private fun LibraryTopIcon(icon: ImageVector, selected: Boolean, dot: Boolean = false, click: () -> Unit) {
    val whiteTheme = MaterialTheme.colorScheme.background.luminance() > .65f
    val background = if (whiteTheme) Color.Black.copy(if (selected) .90f else .78f)
    else if (selected) Color.White.copy(.16f) else Color.Transparent
    val content = if (whiteTheme) Color.White else Color.White.copy(if (selected) 1f else .68f)
    Surface(
        onClick = click,
        modifier = Modifier.padding(horizontal = 3.dp),
        shape = RoundedCornerShape(12.dp),
        color = background,
        contentColor = content
    ) {
        Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
            Icon(icon, null, modifier = Modifier.size(23.dp))
            if (dot) AgvnRedDot(Modifier.align(Alignment.TopEnd).padding(6.dp)) // AGVN: a newer AGVN Player is out
        }
    }
}

@Composable
private fun LibraryFilterChip(label: String, selected: Boolean, click: () -> Unit) {
    Surface(
        onClick = click,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) { Text(label, Modifier.padding(horizontal = 15.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CompactArtworkCard(item: LibraryItem, cb: LibraryCallbacks) {
    RequestArtworkCompat(item, cb)
    var longPressMenu by remember { mutableStateOf(false) } // AGVN: long-press shows the simple menu
    if (longPressMenu) LibraryItemMenuCompat(item, cb) { longPressMenu = false }
    val selection = LocalLibrarySelection.current
    val picking = selection?.active == true
    Surface(
        modifier = Modifier.fillMaxWidth().combinedClickable(
            onClick = { if (picking) selection?.toggle(item.shortcutPath) else cb.onOpen(item.shortcutPath) },
            onLongClick = { if (picking) selection?.toggle(item.shortcutPath) else longPressMenu = true }
        ),
        shape = RoundedCornerShape(15.dp),
        color = MaterialTheme.colorScheme.surface,
        border = cardBorder(selection?.isPicked(item.shortcutPath) == true)
    ) {
        Box {
            ArtworkCompat(
                userArtworkPath(item) ?: item.bannerPath ?: item.coverPath ?: item.iconPath,
                item.fallbackIcon,
                Modifier.matchParentSize().alpha(.52f)
            )
            Box(
                Modifier.matchParentSize().background(
                    Brush.horizontalGradient(
                        listOf(
                            MaterialTheme.colorScheme.surface.copy(.38f),
                            MaterialTheme.colorScheme.surface.copy(.82f),
                            MaterialTheme.colorScheme.surface.copy(.96f)
                        )
                    )
                )
            )
            // AGVN: higher where the letters are large or a line needs two
            Row(Modifier.fillMaxWidth().heightIn(min = 92.dp).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                ArtworkCompat(
                    userArtworkPath(item) ?: item.coverPath ?: item.bannerPath ?: item.iconPath,
                    item.fallbackIcon,
                    Modifier.size(68.dp).clip(RoundedCornerShape(11.dp))
                )
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.name, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        AgvnCardText.lines(LocalContext.current, item.light, item.lastRunAt, item.playTime, false),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (picking) LibrarySelectionMark(selection?.isPicked(item.shortcutPath) == true)
                else {
                    PlayCompat(item, cb, false)
                    MenuButtonCompat(item, cb, false)
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CoverArtworkCard(item: LibraryItem, cb: LibraryCallbacks) {
    RequestArtworkCompat(item, cb)
    var longPressMenu by remember { mutableStateOf(false) } // AGVN: long-press shows the simple menu
    if (longPressMenu) LibraryItemMenuCompat(item, cb) { longPressMenu = false }
    val selection = LocalLibrarySelection.current
    val picking = selection?.active == true
    Surface(
        modifier = Modifier.fillMaxWidth().combinedClickable(
            onClick = { if (picking) selection?.toggle(item.shortcutPath) else cb.onOpen(item.shortcutPath) },
            onLongClick = { if (picking) selection?.toggle(item.shortcutPath) else longPressMenu = true }
        ),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = cardBorder(selection?.isPicked(item.shortcutPath) == true)
    ) {
        Box(Modifier.aspectRatio(.72f)) {
            ArtworkCompat(userArtworkPath(item) ?: item.coverPath ?: item.bannerPath ?: item.iconPath, item.fallbackIcon, Modifier.fillMaxSize())
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent, Color.Black.copy(.92f)))))
            Column(Modifier.align(Alignment.BottomStart).padding(start = 14.dp, end = 50.dp, bottom = 13.dp)) {
                Text(item.name, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    AgvnCardText.lines(LocalContext.current, item.light, item.lastRunAt, item.playTime, true),
                    color = Color.White.copy(.72f),
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (picking) LibrarySelectionMark(selection?.isPicked(item.shortcutPath) == true, Modifier.align(Alignment.TopEnd).padding(9.dp))
            else {
                Box(Modifier.align(Alignment.TopEnd)) { MenuButtonCompat(item, cb, true) }
                Box(Modifier.align(Alignment.BottomEnd).padding(9.dp)) { PlayCompat(item, cb, true) }
            }
        }
    }
}

/** AGVN: a picked card ("Chọn nhiều game") is framed in the accent colour. */
@Composable
private fun cardBorder(picked: Boolean) =
    if (picked) BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)
    else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)

@Composable
private fun RequestArtworkCompat(item: LibraryItem, cb: LibraryCallbacks) {
    LaunchedEffect(item.id, item.coverPath, item.bannerPath) {
        if (item.coverPath == null) cb.onArtworkNeeded(item.shortcutPath, "cover")
        if (item.bannerPath == null) cb.onArtworkNeeded(item.shortcutPath, "banner")
    }
}

private fun userArtworkPath(item: LibraryItem): String? =
    item.iconPath?.takeIf { it.endsWith(".user.png", ignoreCase = true) }

@Composable
private fun ArtworkCompat(path: String?, fallback: Bitmap?, modifier: Modifier) {
    val bitmap by produceState<Bitmap?>(fallback, path, fallback) {
        value = withContext(Dispatchers.IO) {
            path?.takeIf { File(it).isFile }?.let(BitmapFactory::decodeFile) ?: fallback
        }
    }
    if (bitmap != null) Image(bitmap!!.asImageBitmap(), null, modifier, contentScale = ContentScale.Crop)
    else Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant))
}

@Composable
private fun PlayCompat(item: LibraryItem, cb: LibraryCallbacks, overlay: Boolean) {
    Surface(
        onClick = { cb.onRun(item.shortcutPath) },
        modifier = Modifier.size(42.dp),
        shape = CircleShape,
        color = if (overlay) Color.Black.copy(.72f) else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (overlay) Color.White else MaterialTheme.colorScheme.onSurface
    ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Outlined.PlayArrow, stringResource(R.string.agvn_ui_library_play)) } }
}

@Composable
private fun MenuButtonCompat(item: LibraryItem, cb: LibraryCallbacks, light: Boolean) {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }) {
        Icon(Icons.Outlined.MoreVert, stringResource(R.string.agvn_ui_library_more_options), tint = if (light) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (open) LibraryItemMenuCompat(item, cb) { open = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryItemMenuCompat(item: LibraryItem, cb: LibraryCallbacks, close: () -> Unit) {
    val landscape = LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = close,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        dragHandle = {
            Surface(
                modifier = Modifier.padding(top = 10.dp, bottom = 8.dp).size(width = 36.dp, height = 4.dp),
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = .42f)
            ) {}
        }
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .widthIn(max = if (landscape) 920.dp else 760.dp)
                .padding(horizontal = if (landscape) 22.dp else 16.dp)
                .padding(bottom = if (landscape) 10.dp else 24.dp)
                .align(Alignment.CenterHorizontally)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.name,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // AGVN: beside the name, for the menu is as tall as a small screen already
                LibraryActionTileCompat(Icons.Outlined.Edit, stringResource(R.string.agvn_ui_app_rename), Modifier, horizontal = true) {
                    close()
                    cb.onAction(item.shortcutPath, LibraryComposeHost.ACTION_RENAME)
                }
            }
            androidx.compose.material3.HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .65f)
            )
            val favoriteLabel = stringResource(if (item.favorite) R.string.agvn_ui_library_unfavorite else R.string.agvn_ui_library_favorite)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LibraryActionTileCompat(
                    if (item.favorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder,
                    favoriteLabel,
                    Modifier.weight(1f),
                    horizontal = landscape
                ) {
                    close()
                    cb.onAction(item.shortcutPath, LibraryComposeHost.ACTION_FAVORITE)
                }
                LibraryActionTileCompat(Icons.Outlined.Settings, stringResource(R.string.agvn_ui_library_configure), Modifier.weight(1f), horizontal = landscape) {
                    close()
                    cb.onAction(item.shortcutPath, LibraryComposeHost.ACTION_SETTINGS)
                }
                LibraryActionTileCompat(Icons.Outlined.Photo, stringResource(R.string.agvn_ui_library_cover_art), Modifier.weight(1f), horizontal = landscape) {
                    close()
                    cb.onAction(item.shortcutPath, LibraryComposeHost.ACTION_ICON)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LibraryActionTileCompat(Icons.Outlined.Speed, stringResource(R.string.agvn_ui_library_quality), Modifier.weight(1f), horizontal = true) {
                    close()
                    cb.onAction(item.shortcutPath, LibraryComposeHost.ACTION_QUALITY)
                }
                LibraryActionTileCompat(Icons.Outlined.SwapHoriz, stringResource(R.string.agvn_runner_action), Modifier.weight(1f), horizontal = true) {
                    close()
                    cb.onAction(item.shortcutPath, LibraryComposeHost.ACTION_RUNNER)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LibraryActionTileCompat(Icons.Outlined.FileDownload, stringResource(R.string.agvn_ui_library_save_import), Modifier.weight(1f), horizontal = true) {
                    close()
                    cb.onAction(item.shortcutPath, LibraryComposeHost.ACTION_SAVE_IMPORT)
                }
                LibraryActionTileCompat(Icons.Outlined.Save, stringResource(R.string.agvn_ui_library_save_export), Modifier.weight(1f), horizontal = true) {
                    close()
                    cb.onAction(item.shortcutPath, LibraryComposeHost.ACTION_SAVE_EXPORT)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LibraryActionTileCompat(Icons.Outlined.Home, stringResource(R.string.agvn_ui_library_home_screen), Modifier.weight(1f), horizontal = landscape) {
                    close()
                    cb.onAction(item.shortcutPath, LibraryComposeHost.ACTION_HOME)
                }
                LibraryActionTileCompat(Icons.Outlined.ContentCopy, stringResource(R.string.agvn_ui_library_clone), Modifier.weight(1f), horizontal = landscape) {
                    close()
                    cb.onAction(item.shortcutPath, LibraryComposeHost.ACTION_CLONE)
                }
                LibraryActionTileCompat(Icons.Outlined.FileUpload, stringResource(R.string.agvn_ui_library_export), Modifier.weight(1f), horizontal = landscape) {
                    close()
                    cb.onAction(item.shortcutPath, LibraryComposeHost.ACTION_EXPORT)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LibraryActionTileCompat(Icons.Outlined.Build, stringResource(R.string.agvn_ui_library_repair), Modifier.weight(1f), horizontal = true) {
                    close()
                    cb.onAction(item.shortcutPath, LibraryComposeHost.ACTION_REPAIR)
                }
                LibraryActionTileCompat(Icons.Outlined.BugReport, stringResource(R.string.agvn_ui_library_send_logs), Modifier.weight(1f), horizontal = true) {
                    close()
                    cb.onAction(item.shortcutPath, LibraryComposeHost.ACTION_SEND_LOGS)
                }
            }
            LibraryActionTileCompat(Icons.Outlined.Save, stringResource(R.string.agvn_profile_save_action), Modifier.fillMaxWidth().padding(top = 8.dp), horizontal = true) {
                close()
                cb.onAction(item.shortcutPath, LibraryComposeHost.ACTION_SAVE_PROFILE)
            }
            LibraryActionTileCompat(Icons.Outlined.Share, stringResource(R.string.agvn_ui_library_share_config), Modifier.fillMaxWidth().padding(top = 8.dp), horizontal = true) {
                close()
                cb.onAction(item.shortcutPath, LibraryComposeHost.ACTION_SHARE_CONFIG)
            }
            val selection = LocalLibrarySelection.current
            if (selection != null) {
                LibraryActionTileCompat(Icons.Outlined.Checklist, stringResource(R.string.agvn_ui_library_pick_many), Modifier.fillMaxWidth().padding(top = 8.dp), horizontal = true) {
                    close()
                    selection.start(item.shortcutPath)
                }
            }
            LibraryActionTileCompat(
                Icons.Outlined.DeleteOutline,
                stringResource(R.string.agvn_ui_library_remove_from_library),
                Modifier.fillMaxWidth().padding(top = 8.dp),
                destructive = true,
                horizontal = landscape
            ) {
                close()
                cb.onAction(item.shortcutPath, LibraryComposeHost.ACTION_REMOVE)
            }
        }
    }
}

@Composable
private fun LibraryActionTileCompat(
    icon: ImageVector,
    label: String,
    modifier: Modifier,
    destructive: Boolean = false,
    horizontal: Boolean = false,
    click: () -> Unit
) {
    val tint = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    Surface(
        onClick = click,
        modifier = modifier,
        shape = RoundedCornerShape(13.dp),
        color = if (destructive)
            MaterialTheme.colorScheme.errorContainer.copy(alpha = .22f)
        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = .42f),
        border = BorderStroke(
            1.dp,
            if (destructive) MaterialTheme.colorScheme.error.copy(alpha = .46f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = .70f)
        )
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (horizontal) 13.dp else 12.dp,
                vertical = if (horizontal) 9.dp else 10.dp
            ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, modifier = Modifier.size(if (horizontal) 21.dp else 23.dp), tint = tint)
            Spacer(Modifier.width(9.dp))
            Text(
                label,
                style = if (horizontal) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
