/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn

import android.view.KeyEvent
import androidx.compose.foundation.onFocusedBoundsChanged
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.unit.dp

/*
 * The app's screens with a gamepad or a keyboard. Android itself turns the arrows and the left stick of a pad into moves
 * from button to button, A into a tap and B into Back; but nothing showed where one was. None of this is seen, and
 * nothing has the focus, while the screen is touched.
 */

/** In dialogs, sheets and menus, which are windows of their own: the button in focus is lit well above the usual 10 %. */
val AgvnFocusRipple = RippleConfiguration(rippleAlpha = RippleAlpha(draggedAlpha = .16f, focusedAlpha = .34f, hoveredAlpha = .08f, pressedAlpha = .10f))

@Composable
private fun padInUse() = LocalInputModeManager.current.inputMode == InputMode.Keyboard

/** Draws a frame round whatever has the focus in the screen this is the whole of. */
@Composable
fun Modifier.agvnFocusFrame(): Modifier {
    val pad = padInUse()
    var screen by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var focused by remember { mutableStateOf<Rect?>(null) }
    val line = MaterialTheme.colorScheme.primary
    val edge = MaterialTheme.colorScheme.background
    return onPlaced { screen = it }
        .onFocusedBoundsChanged { at ->
            val whole = screen
            focused = if (at != null && at.isAttached && whole != null && whole.isAttached) whole.localBoundingBoxOf(at) else null
        }
        .drawWithContent {
            drawContent()
            val at = focused
            if (pad && at != null && !at.isEmpty) {
                val corner = CornerRadius(12.dp.toPx())
                // on a cover of any colour: a line with an edge of the opposite one
                drawRoundRect(edge, at.topLeft, at.size, corner, style = Stroke(6.dp.toPx()))
                drawRoundRect(line, at.topLeft, at.size, corner, style = Stroke(3.dp.toPx()))
            }
        }
}

/** Where a gamepad starts in a screen just opened, if [here]; [done] once it has, for a card that comes and goes with a list. */
@Composable
fun Modifier.agvnFocusFirst(here: Boolean, done: () -> Unit = {}): Modifier {
    val focus = remember { FocusRequester() }
    if (here && padInUse()) LaunchedEffect(focus) {
        if (runCatching { focus.requestFocus() }.isSuccess) done()
    }
    return focusRequester(focus)
}

/**
 * For the cards of a list, once the gamepad is in use [here]: the one to start at has the focus by now, or was not in view
 * and must not take it from another when it comes into view later.
 */
@Composable
fun AgvnFocusFirstEnds(here: Boolean, end: () -> Unit) {
    if (here && padInUse()) LaunchedEffect(Unit) {
        repeat(2) { withFrameNanos {} } // the cards of a list are made in the first frame, after this
        end()
    }
}

/** On a game: START plays it and X opens its menu, whose two buttons on the card the arrows cannot reach. */
fun Modifier.agvnPadKeys(play: () -> Unit, menu: () -> Unit): Modifier = onKeyEvent {
    val action = when (it.nativeKeyEvent.keyCode) {
        KeyEvent.KEYCODE_BUTTON_START -> play
        KeyEvent.KEYCODE_BUTTON_X -> menu
        else -> return@onKeyEvent false
    }
    if (it.nativeKeyEvent.action == KeyEvent.ACTION_UP) action()
    true
}
