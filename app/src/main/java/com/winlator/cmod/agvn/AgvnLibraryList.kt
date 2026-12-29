/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.winlator.cmod.R

/**
 * What the library shows of its games, the same whichever way the phone is held: the words searched for, where the list
 * stands, and the order, which is kept for the next time. The library keeps it while a game's page lies over it: made
 * anew with the view, the search was gone after Back.
 */
@Stable
class AgvnLibraryList(context: Context) {
    private val preferences = context.getSharedPreferences("library_compose_state", Context.MODE_PRIVATE)

    /** The search field is open. */
    var searching by mutableStateOf(false)
        private set
    var query by mutableStateOf("")
    var order by mutableStateOf(AgvnLibrarySort.order(preferences.getString("order", null)))
        private set

    /** How large the covers are on a wide screen. */
    var size by mutableStateOf(AgvnCardSize.of(preferences.getString("card_size", null)))
        private set

    /** The card of the game opened or played last: a gamepad goes on from there when the library is back. */
    var opened: String? = null

    private var shown = ""
    private var place = LazyGridState()

    /** Where the list of [games] (a filter and an order) was left; another list starts at its top. */
    internal fun place(games: String): LazyGridState {
        if (games != shown) {
            shown = games
            place = LazyGridState()
        }
        return place
    }

    fun search(open: Boolean) {
        searching = open
        query = ""
    }

    fun sort(by: AgvnLibrarySort.Order) {
        order = by
        preferences.edit().putString("order", by.name).apply()
    }

    fun resize(to: AgvnCardSize) {
        size = to
        preferences.edit().putString("card_size", to.name).apply()
    }
}

/** Finds games while a name is typed, without accents and case; the cross ends the search. */
@Composable
fun AgvnLibrarySearchField(list: AgvnLibraryList, modifier: Modifier) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { if (list.query.isEmpty()) focus.requestFocus() } // not when the phone was only turned
    OutlinedTextField(
        value = list.query,
        onValueChange = { list.query = it },
        modifier = modifier.focusRequester(focus),
        singleLine = true,
        placeholder = { Text(stringResource(R.string.agvn_ui_library_search_hint)) },
        leadingIcon = { Icon(Icons.Outlined.Search, null) },
        trailingIcon = {
            IconButton(onClick = { list.search(false) }) { Icon(Icons.Outlined.Close, stringResource(R.string.agvn_guide_close)) }
        }
    )
}

/** The order the games stand in, [shown], and the others to choose from; below them how large the covers of [covers] are. */
@Composable
fun AgvnLibrarySortMenu(shown: AgvnLibrarySort.Order, tint: Color, covers: AgvnLibraryList?, onSort: (AgvnLibrarySort.Order) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) {
            Icon(Icons.AutoMirrored.Outlined.Sort, stringResource(R.string.agvn_nc_lib_sort), tint = tint)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            AgvnLibrarySort.Order.values().forEach { order ->
                DropdownMenuItem(
                    text = { Text(stringResource(label(order))) },
                    trailingIcon = { if (order == shown) Icon(Icons.Outlined.Check, null) },
                    onClick = {
                        open = false
                        if (order != shown) onSort(order)
                    }
                )
            }
            if (covers != null) {
                HorizontalDivider()
                AgvnCardSize.values().forEach { size ->
                    DropdownMenuItem(
                        text = { Text(stringResource(label(size))) },
                        trailingIcon = { if (size == covers.size) Icon(Icons.Outlined.Check, null) },
                        onClick = {
                            open = false
                            covers.resize(size)
                        }
                    )
                }
            }
        }
    }
}

private fun label(size: AgvnCardSize): Int = when (size) {
    AgvnCardSize.SMALL -> R.string.agvn_nc_lib_card_small
    AgvnCardSize.MEDIUM -> R.string.agvn_nc_lib_card_medium
    AgvnCardSize.LARGE -> R.string.agvn_nc_lib_card_large
}

private fun label(order: AgvnLibrarySort.Order): Int = when (order) {
    AgvnLibrarySort.Order.NAME -> R.string.agvn_nc_lib_sort_name
    AgvnLibrarySort.Order.PLAYED -> R.string.agvn_nc_lib_sort_played
    AgvnLibrarySort.Order.ADDED -> R.string.agvn_nc_lib_sort_added
}
