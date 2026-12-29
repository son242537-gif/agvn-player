package com.winlator.cmod.ui.library

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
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
import androidx.compose.material.icons.outlined.Search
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.winlator.cmod.MainActivity
import com.winlator.cmod.R
import com.winlator.cmod.agvn.AgvnCardSize
import com.winlator.cmod.agvn.AgvnCardText
import com.winlator.cmod.agvn.AgvnGameTitle
import com.winlator.cmod.agvn.AgvnLibraryList
import com.winlator.cmod.agvn.AgvnLibrarySearchField
import com.winlator.cmod.agvn.AgvnLibrarySort
import com.winlator.cmod.agvn.AgvnLibrarySortMenu
import com.winlator.cmod.agvn.AgvnPoint
import com.winlator.cmod.agvn.AgvnPointsAt
import com.winlator.cmod.agvn.AgvnPointsOver
import com.winlator.cmod.agvn.AgvnRedDot
import com.winlator.cmod.agvn.agvnArtwork
import com.winlator.cmod.agvn.AgvnFocusFirstEnds
import com.winlator.cmod.agvn.agvnFocusFirst
import com.winlator.cmod.agvn.agvnPadKeys
import com.winlator.cmod.agvn.agvnPoint
import com.winlator.cmod.agvn.rememberAgvnUpdateDot

internal fun Bitmap.asImageBitmap(): ImageBitmap = this.composeAsImageBitmap()

@Composable
internal fun LibraryRoot(
    items: List<LibraryItem>,
    grid: Boolean,
    list: AgvnLibraryList,
    selectedShortcutPath: MutableState<String?>,
    cb: LibraryCallbacks
) {
    val selection = remember { LibrarySelection() } // AGVN: "Chọn nhiều game"
    LaunchedEffect(items) { selection.keepOnly(items.mapTo(HashSet()) { it.shortcutPath }) }
    BackHandler(enabled = list.searching) { list.search(false) }
    BackHandler(enabled = selection.active) { selection.end() }
    CompositionLocalProvider(LocalLibrarySelection provides selection) {
        AgvnPointsOver(!list.searching && !selection.active) { // AGVN: the first time there is a game here
            LibraryRootBody(items, grid, list, selectedShortcutPath, cb, selection)
        }
    }
}

@Composable
private fun LibraryRootBody(
    items: List<LibraryItem>,
    grid: Boolean,
    list: AgvnLibraryList,
    selectedShortcutPath: MutableState<String?>,
    cb: LibraryCallbacks,
    selection: LibrarySelection
) {
    var filterName by rememberSaveable { mutableStateOf(LibraryFilter.All.name) }
    val filter = LibraryFilter.valueOf(filterName)
    val visible = remember(items, filter, list.query, list.order) {
        AgvnLibrarySort.sort(items, orderOf(filter, list), { it.lastRunAt }, { it.addedAt }).filter {
            (filter != LibraryFilter.Favorites || it.favorite) && AgvnGameTitle.matches(it.name, list.query)
        }
    }
    // AGVN: "Chơi tiếp", over all the games only: not while the player looks for one or picks some
    val last = remember(items, filter, list.searching, selection.active) {
        if (filter != LibraryFilter.All || list.searching || selection.active) null
        else AgvnLibrarySort.toContinue(items) { it.lastRunAt }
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

    if (landscape && visible.isNotEmpty() && !grid && !selection.active && !list.searching) {
        var menu by remember { mutableStateOf<LibraryItem?>(null) }
        // AGVN: another filter or order starts at its first game, not where the one before was left
        val fromTheFirst = { selectedShortcutPath.value = null }
        key(filter, list.order) {
            LandscapePagerCore(
                items = visible,
                selectedShortcutPath = selectedShortcutPath,
                callbacks = cb,
                header = {
                    LibraryLandscapeHeader(
                        activity = activity,
                        grid = grid,
                        list = list,
                        onArtwork = true,
                        onGridViewChanged = cb::onGridViewChanged
                    )
                    Spacer(Modifier.height(7.dp))
                    LibraryFilterRow(filter, list, Color.White, Modifier, fromTheFirst, last?.let { { LibraryContinueButton(it, cb) } }) { filterName = it.name }
                },
                onMenu = { menu = it },
                footerActions = { item ->
                    IconButton(onClick = { menu = item }, modifier = Modifier.agvnPoint(AgvnPoint.MENU)) { Icon(Icons.Outlined.MoreVert, stringResource(R.string.agvn_ui_library_more_options), tint = Color.White) }
                }
            )
        }
        menu?.let { LibraryItemMenuCompat(it, cb) { menu = null } }
        return
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(horizontal = 14.dp)) {
        if (landscape) {
            LibraryLandscapeHeader(
                activity = activity,
                grid = grid,
                list = list,
                onArtwork = false,
                onGridViewChanged = cb::onGridViewChanged
            )
            Spacer(Modifier.height(7.dp))
        } else if (list.searching) AgvnLibrarySearchField(list, Modifier.fillMaxWidth().padding(top = 10.dp))
        if (selection.active) LibrarySelectionBar(selection, visible, cb::onRemoveMany)
        LibraryFilterRow(filter, list, MaterialTheme.colorScheme.onSurfaceVariant, Modifier.padding(vertical = 6.dp),
            covers = grid && AgvnCardSize.wide(configuration.smallestScreenWidthDp)) { filterName = it.name }
        if (visible.isEmpty()) {
            if (list.query.isNotBlank() || (filter != LibraryFilter.All && items.isNotEmpty())) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(if (list.query.isNotBlank()) R.string.agvn_ui_library_no_match else R.string.agvn_ui_library_none_here),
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
        } else key(filter, list.order) { // AGVN: from the top again: the list went along with the game that stood there
            val place = remember { list.place(filter.name + list.order) }
            // AGVN: where a gamepad starts, once: the card comes and goes as the list is scrolled
            var padStart by remember { mutableStateOf<String?>((visible.firstOrNull { it.shortcutPath == list.opened } ?: visible[0]).shortcutPath) }
            AgvnFocusFirstEnds(!list.searching) { padStart = null }
            // "Chơi tiếp" comes in over the first game: a list at its top goes along, else it would stand out of sight
            LaunchedEffect(last != null) {
                if (last != null && place.firstVisibleItemIndex <= 1 && place.firstVisibleItemScrollOffset == 0) place.scrollToItem(0)
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(list.size.cell(grid, configuration.smallestScreenWidthDp, configuration.fontScale).dp),
                state = place,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 112.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (last != null) item(key = "agvn-continue", span = { GridItemSpan(maxLineSpan) }) {
                    LibraryContinueCard(last, cb) { ArtworkCompat(userArtworkPath(last) ?: last.coverPath ?: last.bannerPath ?: last.iconPath, last.fallbackIcon, it, 48.dp, 48.dp) }
                }
                items(visible, key = { it.id }) { item ->
                    val pad = Modifier.agvnFocusFirst(item.shortcutPath == padStart && !list.searching) { padStart = null }
                    AgvnPointsAt(item === visible[0]) {
                        if (grid) CoverArtworkCard(item, cb, pad) else CompactArtworkCard(item, cb, pad)
                    }
                }
            }
        }
    }
}

/** "Gần đây" is an order of its own: the games played last first. */
private fun orderOf(filter: LibraryFilter, list: AgvnLibraryList): AgvnLibrarySort.Order =
    if (filter == LibraryFilter.Recent) AgvnLibrarySort.Order.PLAYED else list.order

/** The filters, [beside] them "Chơi tiếp" when it has no card, and at the end (AGVN) the order of the games; [changed] runs before either changes. */
@Composable
private fun LibraryFilterRow(
    filter: LibraryFilter,
    list: AgvnLibraryList,
    sortTint: Color,
    modifier: Modifier,
    changed: () -> Unit = {},
    beside: (@Composable () -> Unit)? = null,
    covers: Boolean = false, // AGVN: their size may be chosen
    onFilter: (LibraryFilter) -> Unit
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LibraryFilter.values().forEach { option ->
                LibraryFilterChip(stringResource(option.label), option == filter) {
                    if (option != filter) {
                        changed()
                        onFilter(option)
                    }
                }
            }
        }
        beside?.invoke()
        AgvnLibrarySortMenu(orderOf(filter, list), sortTint, list.takeIf { covers }) { order ->
            changed()
            if (filter == LibraryFilter.Recent) onFilter(LibraryFilter.All)
            list.sort(order)
        }
    }
}

@Composable
private fun LibraryLandscapeHeader(
    activity: MainActivity?,
    grid: Boolean,
    list: AgvnLibraryList,
    onArtwork: Boolean,
    onGridViewChanged: (Boolean) -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (list.searching) AgvnLibrarySearchField(list, Modifier.weight(1f))
        else {
            Text(
                stringResource(R.string.agvn_ui_library_library),
                color = if (onArtwork) Color.White else MaterialTheme.colorScheme.onBackground,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Medium
            )
            Spacer(Modifier.weight(1f))
            LibraryTopIcon(Icons.Outlined.Search, false, stringResource(R.string.agvn_ui_library_search)) { list.search(true) }
        }
        LibraryTopIcon(
            if (grid) Icons.Outlined.ViewList else Icons.Outlined.GridView, false,
            stringResource(if (grid) R.string.agvn_ui_library_view_list else R.string.agvn_ui_library_view_grid)
        ) {
            onGridViewChanged(!grid)
        }
        // AGVN: "+" names both ways to add a game; unpacking an archive was only at the bottom of "Thêm game"
        var addMenu by remember { mutableStateOf(false) }
        Box {
            Box(Modifier.agvnPoint(AgvnPoint.ADD)) {
                LibraryTopIcon(Icons.Outlined.Add, false, stringResource(R.string.agvn_ui_library_add_game)) { addMenu = true }
            }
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
        LibraryTopIcon(Icons.Outlined.HelpOutline, false, stringResource(R.string.agvn_ui_library_guide)) { activity?.let { com.winlator.cmod.agvn.AgvnGuideActivity.open(it) } }
        LibraryTopIcon(Icons.Outlined.Home, true, stringResource(R.string.agvn_nav_library)) {}
        LibraryTopIcon(Icons.Outlined.SportsEsports, false, stringResource(R.string.agvn_nav_controls)) { activity?.navigateToMainDestination(R.id.main_menu_input_controls) }
        LibraryTopIcon(Icons.Outlined.Settings, false, stringResource(R.string.settings), rememberAgvnUpdateDot()) { activity?.navigateToMainDestination(R.id.main_menu_settings) }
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
        LibraryTopIcon(Icons.Outlined.MoreVert, false, stringResource(R.string.agvn_ui_library_more)) { expanded = true }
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
        modifier = Modifier.semantics { toggleableState = ToggleableState(checked) }, // AGVN: a screen reader says how it stands
        text = { Text(label) },
        trailingIcon = { Switch(checked = checked, onCheckedChange = null) },
        onClick = onClick
    )
}

@Composable
private fun LibraryTopIcon(icon: ImageVector, selected: Boolean, label: String, dot: Boolean = false, click: () -> Unit) {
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
            Icon(icon, label, modifier = Modifier.size(23.dp))
            if (dot) AgvnRedDot(Modifier.align(Alignment.TopEnd).padding(6.dp)) // AGVN: a newer AGVN Player is out
        }
    }
}

@Composable
private fun LibraryFilterChip(label: String, selected: Boolean, click: () -> Unit) {
    Surface(
        selected = selected,
        onClick = click,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) { Text(label, Modifier.padding(horizontal = 15.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun CompactArtworkCard(item: LibraryItem, cb: LibraryCallbacks, modifier: Modifier = Modifier) {
    RequestArtworkCompat(item, cb)
    var longPressMenu by remember { mutableStateOf(false) } // AGVN: long-press shows the simple menu
    if (longPressMenu) LibraryItemMenuCompat(item, cb) { longPressMenu = false }
    val selection = LocalLibrarySelection.current
    val picking = selection?.active == true
    Surface(
        modifier = modifier.fillMaxWidth().agvnPadKeys({ if (!picking) cb.onRun(item.shortcutPath) }) { longPressMenu = !picking }.combinedClickable(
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
                Modifier.matchParentSize().alpha(.52f),
                220.dp, 92.dp // AGVN: under a shade, half as fine is as good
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
                    Modifier.size(68.dp).clip(RoundedCornerShape(11.dp)),
                    68.dp, 68.dp
                )
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text(item.name, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis) // AGVN: the cover has no name on it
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
internal fun CoverArtworkCard(item: LibraryItem, cb: LibraryCallbacks, modifier: Modifier = Modifier) {
    RequestArtworkCompat(item, cb)
    var longPressMenu by remember { mutableStateOf(false) } // AGVN: long-press shows the simple menu
    if (longPressMenu) LibraryItemMenuCompat(item, cb) { longPressMenu = false }
    val selection = LocalLibrarySelection.current
    val picking = selection?.active == true
    Surface(
        modifier = modifier.fillMaxWidth().agvnPadKeys({ if (!picking) cb.onRun(item.shortcutPath) }) { longPressMenu = !picking }.combinedClickable(
            onClick = { if (picking) selection?.toggle(item.shortcutPath) else cb.onOpen(item.shortcutPath) },
            onLongClick = { if (picking) selection?.toggle(item.shortcutPath) else longPressMenu = true }
        ),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = cardBorder(selection?.isPicked(item.shortcutPath) == true)
    ) {
        BoxWithConstraints(Modifier.aspectRatio(.72f)) { // AGVN: as fine as the card is wide, which on a tablet is up to twice a phone's
            ArtworkCompat(userArtworkPath(item) ?: item.coverPath ?: item.bannerPath ?: item.iconPath, item.fallbackIcon, Modifier.fillMaxSize(), maxWidth, maxHeight)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent, Color.Black.copy(.92f)))))
            Column(Modifier.align(Alignment.BottomStart).padding(start = 14.dp, end = 54.dp, bottom = 13.dp)) {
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
                Box(Modifier.align(Alignment.BottomEnd).padding(6.dp)) { PlayCompat(item, cb, true) }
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
private fun ArtworkCompat(path: String?, fallback: Bitmap?, modifier: Modifier, width: Dp, height: Dp) {
    val bitmap = agvnArtwork(path, fallback, width, height)
    if (bitmap != null) Image(bitmap.asImageBitmap(), null, modifier, contentScale = ContentScale.Crop)
    else Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant))
}

@Composable
private fun PlayCompat(item: LibraryItem, cb: LibraryCallbacks, overlay: Boolean) {
    Surface(
        onClick = { cb.onRun(item.shortcutPath) },
        modifier = Modifier.agvnPoint(AgvnPoint.PLAY).size(48.dp),
        shape = CircleShape,
        color = if (overlay) Color.Black.copy(.72f) else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (overlay) Color.White else MaterialTheme.colorScheme.onSurface
    ) { Box(contentAlignment = Alignment.Center) { Icon(Icons.Outlined.PlayArrow, stringResource(R.string.agvn_ui_library_play)) } }
}

@Composable
private fun MenuButtonCompat(item: LibraryItem, cb: LibraryCallbacks, light: Boolean) {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }, modifier = Modifier.agvnPoint(AgvnPoint.MENU)) {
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
        com.winlator.cmod.ui.KeepSystemBarsHidden() // AGVN
        Column(
            Modifier
                .fillMaxWidth()
                .widthIn(max = if (landscape) 920.dp else 760.dp)
                .verticalScroll(rememberScrollState()) // AGVN: higher than a small screen, or one held sideways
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
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                LibraryActionTileCompat(Icons.Outlined.Edit, stringResource(R.string.agvn_ui_app_rename), Modifier, horizontal = true) {
                    close()
                    cb.onAction(item.shortcutPath, LibraryComposeHost.ACTION_RENAME)
                }
            }
            androidx.compose.material3.HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = .65f)
            )
            libraryMenuGroups(item, cb, LocalLibrarySelection.current).forEach { (title, tiles) ->
                Text(
                    stringResource(title),
                    modifier = Modifier.padding(start = 8.dp, top = 14.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                tiles.chunked(if (landscape) 4 else 2).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEach { tile ->
                            LibraryActionTileCompat(
                                tile.icon,
                                stringResource(tile.label),
                                Modifier.weight(1f).fillMaxHeight(),
                                destructive = tile.label == R.string.agvn_ui_library_remove_from_library,
                                horizontal = landscape
                            ) {
                                close()
                                tile.click()
                            }
                        }
                    }
                }
            }
        }
    }
}

private class LibraryMenuTile(val icon: ImageVector, val label: Int, val click: () -> Unit)

/** AGVN: the menu of a game in groups with a title, by what a player wants from it: help for a game that runs badly first. */
private fun libraryMenuGroups(item: LibraryItem, cb: LibraryCallbacks, selection: LibrarySelection?): List<Pair<Int, List<LibraryMenuTile>>> {
    fun tile(icon: ImageVector, label: Int, action: String) = LibraryMenuTile(icon, label) { cb.onAction(item.shortcutPath, action) }
    return listOf(
        R.string.agvn_nc_lib_menu_trouble to listOf(
            tile(Icons.Outlined.Build, R.string.agvn_ui_library_repair, LibraryComposeHost.ACTION_REPAIR),
            tile(Icons.Outlined.Speed, R.string.agvn_ui_library_quality, LibraryComposeHost.ACTION_QUALITY),
            tile(Icons.Outlined.SwapHoriz, R.string.agvn_runner_action, LibraryComposeHost.ACTION_RUNNER),
            tile(Icons.Outlined.BugReport, R.string.agvn_ui_library_send_logs, LibraryComposeHost.ACTION_SEND_LOGS)
        ),
        R.string.agvn_nc_lib_menu_settings to listOf(
            tile(Icons.Outlined.Settings, R.string.agvn_ui_library_configure, LibraryComposeHost.ACTION_SETTINGS),
            tile(Icons.Outlined.Share, R.string.agvn_ui_library_share_config, LibraryComposeHost.ACTION_SHARE_CONFIG),
            tile(Icons.Outlined.ContentPaste, R.string.agvn_nc_cfg_take, LibraryComposeHost.ACTION_TAKE_CONFIG),
            tile(Icons.Outlined.FileDownload, R.string.agvn_ui_library_save_import, LibraryComposeHost.ACTION_SAVE_IMPORT),
            tile(Icons.Outlined.Save, R.string.agvn_ui_library_save_export, LibraryComposeHost.ACTION_SAVE_EXPORT)
        ),
        R.string.agvn_nc_lib_menu_library to listOf(
            if (item.favorite) tile(Icons.Outlined.Favorite, R.string.agvn_ui_library_unfavorite, LibraryComposeHost.ACTION_FAVORITE)
            else tile(Icons.Outlined.FavoriteBorder, R.string.agvn_ui_library_favorite, LibraryComposeHost.ACTION_FAVORITE),
            tile(Icons.Outlined.Photo, R.string.agvn_ui_library_cover_art, LibraryComposeHost.ACTION_ICON),
            tile(Icons.Outlined.Home, R.string.agvn_ui_library_home_screen, LibraryComposeHost.ACTION_HOME),
            tile(Icons.Outlined.ContentCopy, R.string.agvn_ui_library_clone, LibraryComposeHost.ACTION_CLONE)
        ),
        R.string.agvn_light_other_section to listOfNotNull(
            tile(Icons.Outlined.FileUpload, R.string.agvn_ui_library_export, LibraryComposeHost.ACTION_EXPORT),
            tile(Icons.Outlined.Save, R.string.agvn_profile_save_action, LibraryComposeHost.ACTION_SAVE_PROFILE),
            selection?.let { LibraryMenuTile(Icons.Outlined.Checklist, R.string.agvn_ui_library_pick_many) { it.start(item.shortcutPath) } },
            tile(Icons.Outlined.DeleteOutline, R.string.agvn_ui_library_remove_from_library, LibraryComposeHost.ACTION_REMOVE)
        )
    )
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
                color = tint
            )
        }
    }
}
