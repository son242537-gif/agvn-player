/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn

import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/**
 * A row with a switch in it is the switch: a tap anywhere on the row turns it, and a screen reader says the row's words
 * with "on" or "off". The switch itself then only shows how it stands (its {@code onCheckedChange} is null).
 */
fun Modifier.agvnSwitchRow(checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit): Modifier =
    toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange).heightIn(min = 56.dp)

/** The same for a row with a tick box, one of a list. */
fun Modifier.agvnTickRow(checked: Boolean, onChange: (Boolean) -> Unit): Modifier =
    toggleable(checked, role = Role.Checkbox, onValueChange = onChange).heightIn(min = 48.dp)
