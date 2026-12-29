package com.winlator.cmod.ui.library

import android.content.Context
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import com.winlator.cmod.MainActivity
import com.winlator.cmod.R
import com.winlator.cmod.agvn.AgvnLibraryList
import com.winlator.cmod.agvn.AgvnPlayTime
import com.winlator.cmod.ui.LibraryToolbarActions
import com.winlator.cmod.ui.applyAppFullscreen
import com.winlator.cmod.ui.theme.WinZTheme
import java.util.concurrent.atomic.AtomicInteger

@Immutable
data class LibraryItem(
    val id: String,
    val shortcutPath: String,
    val name: String,
    /** AGVN: it runs with "Chạy nhẹ", not in Windows. */
    val light: Boolean,
    val coverPath: String?,
    val bannerPath: String?,
    val iconPath: String?,
    val fallbackIcon: Bitmap?,
    val favorite: Boolean,
    val lastRunAt: Long,
    /** AGVN: the game's id, "" for a card that has none yet, and how long it was played, in ms. */
    val uuid: String,
    val playTime: Long,
    /** AGVN: when it came to the library, 0 for a game from before days were kept. */
    val addedAt: Long
)

@Stable
interface LibraryCallbacks {
    fun onOpen(shortcutPath: String)
    fun onRun(shortcutPath: String)
    fun onGridViewChanged(gridView: Boolean)
    fun onAction(shortcutPath: String, action: String)
    fun onArtworkNeeded(shortcutPath: String, kind: String)
    /** AGVN: the games picked with "Chọn nhiều game", to remove from the library (after asking). */
    fun onRemoveMany(shortcutPaths: List<String>)
}

class LibraryComposeController internal constructor(
    private val context: Context,
    private val items: MutableState<List<LibraryItem>>,
    private val grid: MutableState<Boolean>,
    private val list: AgvnLibraryList,
    private val selectedShortcutPath: MutableState<String?>
) {
    private val statePreferences = context.getSharedPreferences("library_compose_state", Context.MODE_PRIVATE)
    private val metadataGeneration = AtomicInteger(0)
    private val mainHandler = Handler(Looper.getMainLooper())

    fun setItems(value: List<LibraryItem>) {
        val known = items.value.associate { it.id to it.playTime }
        val snapshot = value.map { it.copy(playTime = known[it.id] ?: 0) }
        items.value = snapshot
        val generation = metadataGeneration.incrementAndGet()
        Thread {
            val resolved = snapshot.map { it.copy(playTime = AgvnPlayTime.of(context, it.uuid, it.name).time) }
            mainHandler.post {
                if (metadataGeneration.get() == generation) items.value = resolved
            }
        }.start()
    }

    fun setGridView(value: Boolean) { grid.value = value }
    /** AGVN: the magnifier on the bar opens the search field and closes it. */
    fun toggleSearch() = list.search(!list.searching)

    fun setSelectedShortcutPath(value: String?) {
        selectedShortcutPath.value = value
        statePreferences.edit().apply {
            if (value.isNullOrEmpty()) remove("selected_shortcut_path")
            else putString("selected_shortcut_path", value)
        }.apply()
    }
}

class LibraryComposeBinding internal constructor(
    val view: ComposeView,
    val controller: LibraryComposeController
)

object LibraryComposeHost {
    const val ACTION_SETTINGS = "settings"
    const val ACTION_ICON = "icon"
    const val ACTION_CLONE = "clone"
    const val ACTION_HOME = "home"
    const val ACTION_EXPORT = "export"
    const val ACTION_REMOVE = "remove"
    const val ACTION_FAVORITE = "favorite"
    const val ACTION_QUALITY = "quality"
    const val ACTION_RUNNER = "runner" // AGVN: "Cách chạy"
    const val ACTION_RENAME = "rename" // AGVN: "Đổi tên"
    const val ACTION_SAVE_PROFILE = "save_profile" // AGVN: "Lưu hồ sơ game"
    const val ACTION_SAVE_IMPORT = "save_import"
    const val ACTION_SAVE_EXPORT = "save_export"
    const val ACTION_SEND_LOGS = "send_logs"
    const val ACTION_SHARE_CONFIG = "share_config" // AGVN: "Chia sẻ cấu hình"
    const val ACTION_REPAIR = "repair"

    @JvmStatic
    fun create(
        context: Context,
        initialGridView: Boolean,
        callbacks: LibraryCallbacks
    ): LibraryComposeBinding {
        val activity = context as? MainActivity
        applyAppFullscreen(activity)
        activity?.let(LibraryToolbarActions::install)

        val items = mutableStateOf<List<LibraryItem>>(emptyList())
        val grid = mutableStateOf(initialGridView)
        val list = AgvnLibraryList(context)
        val selectedShortcutPath = mutableStateOf(
            context.getSharedPreferences("library_compose_state", Context.MODE_PRIVATE)
                .getString("selected_shortcut_path", null)
        )
        val controller = LibraryComposeController(
            context.applicationContext,
            items,
            grid,
            list,
            selectedShortcutPath
        )
        val view = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                WinZTheme {
                    LibraryRootWithoutEmptyDescription(
                        items.value,
                        grid.value,
                        list,
                        selectedShortcutPath,
                        callbacks
                    )
                }
            }
        }
        return LibraryComposeBinding(view, controller)
    }
}

internal enum class LibraryFilter(@StringRes val label: Int) {
    All(R.string.agvn_ui_library_filter_all),
    Favorites(R.string.agvn_ui_library_favorite),
    Recent(R.string.agvn_ui_library_filter_recent)
}
