/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceManager
import com.winlator.cmod.R
import com.winlator.cmod.ui.LibraryToolbarActions

/** The buttons pointed at, in this order, with what is said of each. */
enum class AgvnPoint(val words: Int) {
    PLAY(R.string.agvn_nc_point_play),
    MENU(R.string.agvn_nc_point_menu),
    ADD(R.string.agvn_nc_point_add)
}

/**
 * The first time a player who has just installed the app has a game in the library: three bubbles, one after the other,
 * at the buttons that are only pictures. "Hướng dẫn", which opened at the first start, tells of them before there is a
 * card to see them on. Seen once, or closed with Back, they never come again; who had the app before never sees them.
 */
object AgvnFirstPoints {
    private const val PREF_DUE = "agvn_first_points"

    /** The guide opens by itself, as it does once ([AgvnGuideActivity.openOnce]): after an update there are games already. */
    fun firstStart(context: Context, preferences: SharedPreferences) {
        val app = context.packageManager.getPackageInfo(context.packageName, 0)
        if (isFirstInstall(app.firstInstallTime, app.lastUpdateTime)) preferences.edit().putBoolean(PREF_DUE, true).apply()
    }

    @JvmStatic
    fun isFirstInstall(installed: Long, updated: Long) = installed == updated

    fun isDue(preferences: SharedPreferences) = preferences.getBoolean(PREF_DUE, false)

    fun seen(preferences: SharedPreferences) = preferences.edit().remove(PREF_DUE).apply()
}

private val LocalPlaces = staticCompositionLocalOf<MutableMap<AgvnPoint, Rect>?> { null }

/** This is the button a bubble is to point at. */
@Composable
fun Modifier.agvnPoint(point: AgvnPoint): Modifier {
    val places = LocalPlaces.current ?: return this
    return onGloballyPositioned { places[point] = it.boundsInWindow() }
}

/** The bubbles point at the buttons of the [first] card only. */
@Composable
fun AgvnPointsAt(first: Boolean, card: @Composable () -> Unit) =
    CompositionLocalProvider(LocalPlaces provides (if (first) LocalPlaces.current else null), content = card)

/** [library] with the bubbles over it, while they are due and [free] says that nothing else goes on there. */
@Composable
fun AgvnPointsOver(free: Boolean, library: @Composable () -> Unit) {
    val context = LocalContext.current
    val preferences = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    var due by remember { mutableStateOf(AgvnFirstPoints.isDue(preferences)) }
    // turned, the library has its buttons elsewhere, and "+" on the bar
    val places = remember(LocalConfiguration.current.orientation) { mutableStateMapOf<AgvnPoint, Rect>() }
    Box {
        CompositionLocalProvider(LocalPlaces provides (if (due) places else null), content = library)
        if (due && free && places.isNotEmpty()) Bubbles(places) {
            due = false
            AgvnFirstPoints.seen(preferences)
        }
    }
}

@Composable
private fun Bubbles(places: Map<AgvnPoint, Rect>, end: () -> Unit) {
    val activity = LocalContext.current as? Activity
    var at by remember { mutableIntStateOf(0) }
    var corner by remember { mutableStateOf(Offset.Zero) }
    val shown = AgvnPoint.values().mapNotNull { point ->
        (places[point] ?: if (point == AgvnPoint.ADD) onTheBar(activity) else null)?.takeIf { it.width > 0 }?.let { point to it }
    }
    val (point, button) = shown.getOrNull(at) ?: return
    val last = at == shown.lastIndex
    BackHandler(onBack = end)
    BoxWithConstraints(
        Modifier.fillMaxSize()
            .agvnFocusFirst(true)
            .onGloballyPositioned { corner = it.positionInWindow() }
            .clickable(interactionSource = null, indication = null) { if (last) end() else at++ }
    ) {
        val spot = button.translate(-corner)
        val card = MaterialTheme.colorScheme.primary
        Canvas(Modifier.fillMaxSize()) {
            val dim = Path().apply {
                fillType = PathFillType.EvenOdd
                addRect(Rect(Offset.Zero, size))
                addOval(Rect(spot.center, spot.maxDimension / 2 + 6.dp.toPx()))
            }
            drawPath(dim, Color.Black.copy(alpha = .66f))
            if (spot.center.y < 0) drawPath(Path().apply { // on the bar above the library: an arrow up to it
                moveTo(spot.center.x, 2.dp.toPx())
                relativeLineTo(12.dp.toPx(), 18.dp.toPx())
                relativeLineTo(-24.dp.toPx(), 0f)
                close()
            }, card)
        }
        val below = spot.center.y < constraints.maxHeight / 2
        val room = with(LocalDensity.current) { (if (below) spot.bottom.coerceAtLeast(0f) else constraints.maxHeight - spot.top).toDp() } + 22.dp
        Surface(
            Modifier.align(if (below) Alignment.TopCenter else Alignment.BottomCenter)
                .padding(start = 20.dp, end = 20.dp, top = if (below) room else 0.dp, bottom = if (below) 0.dp else room)
                .widthIn(max = 380.dp),
            shape = RoundedCornerShape(16.dp),
            color = card,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ) {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                Text(stringResource(point.words), style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(if (last) R.string.agvn_nc_point_end else R.string.agvn_nc_point_next, at + 1, shown.size),
                    Modifier.align(Alignment.End).padding(top = 8.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** "+" of the library held upright is on the app's bar, which is no part of the list. */
private fun onTheBar(activity: Activity?): Rect? {
    val add = activity?.findViewById<View>(R.id.Toolbar)?.findViewById<View>(LibraryToolbarActions.MENU_FILE_MANAGER)
    if (add == null || !add.isShown) return null
    val place = IntArray(2).also(add::getLocationInWindow)
    return Rect(Offset(place[0].toFloat(), place[1].toFloat()), Size(add.width.toFloat(), add.height.toFloat()))
}
