/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BuildCircle
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Keyboard
import androidx.compose.material.icons.outlined.Mouse
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.ui.graphics.vector.ImageVector
import com.winlator.cmod.MainActivity
import com.winlator.cmod.R

/** A button under a topic's steps: opens what they describe, in the library below the guide ([AgvnGuideActivity.onResume]). */
class AgvnGuideAction(val label: Int, val open: (MainActivity) -> Unit)

/** One customer guide topic: plain-Vietnamese title, one-line summary and numbered steps (string resources). */
data class AgvnGuideTopic(
    val id: String,
    val icon: ImageVector,
    val title: Int,
    val summary: Int,
    val steps: Int,
    val actions: List<AgvnGuideAction> = emptyList()
)

object AgvnGuideContent {
    const val ADD = "add"
    const val PC = "pc"
    const val PLAY = "play"
    const val GRAPHICS = "graphics"
    const val CONTROLS = "controls"
    const val MOUSE = "mouse"
    const val TROUBLE = "trouble"
    const val INSTALL = "install"
    const val EXPERT = "expert"
    /** No topic: the guide opens at its search box. */
    val SEARCH = "search"

    private val fromArchive = AgvnGuideAction(R.string.agvn_unpack_action) { AgvnImportDialog.showArchive(it) }
    private val fromPhone = AgvnGuideAction(R.string.agvn_add_from_phone) { AgvnImportDialog.show(it) }
    private val update = AgvnGuideAction(R.string.agvn_update_title) { AgvnUpdateDialogs.show(it) }
    private val settings = AgvnGuideAction(R.string.settings) { it.navigateToMainDestination(R.id.main_menu_settings) }

    /** Every topic, in the order a new player needs them. */
    val ALL: List<AgvnGuideTopic> = listOf(
        AgvnGuideTopic(ADD, Icons.Outlined.Add, R.string.agvn_guide_add_title, R.string.agvn_guide_add_summary, R.array.agvn_guide_add_steps, listOf(fromArchive, fromPhone)),
        AgvnGuideTopic(PC, Icons.Outlined.Computer, R.string.agvn_guide_pc_title, R.string.agvn_guide_pc_summary, R.array.agvn_guide_pc_steps, listOf(fromArchive)),
        AgvnGuideTopic(PLAY, Icons.Outlined.PlayArrow, R.string.agvn_guide_play_title, R.string.agvn_guide_play_summary, R.array.agvn_guide_play_steps),
        AgvnGuideTopic(GRAPHICS, Icons.Outlined.Speed, R.string.agvn_guide_graphics_title, R.string.agvn_guide_graphics_summary, R.array.agvn_guide_graphics_steps),
        AgvnGuideTopic(CONTROLS, Icons.Outlined.Keyboard, R.string.agvn_guide_controls_title, R.string.agvn_guide_controls_summary, R.array.agvn_guide_controls_steps),
        AgvnGuideTopic(MOUSE, Icons.Outlined.Mouse, R.string.agvn_guide_mouse_title, R.string.agvn_guide_mouse_summary, R.array.agvn_guide_mouse_steps),
        AgvnGuideTopic(TROUBLE, Icons.Outlined.ReportProblem, R.string.agvn_guide_trouble_title, R.string.agvn_guide_trouble_summary, R.array.agvn_guide_trouble_steps),
        AgvnGuideTopic(INSTALL, Icons.Outlined.Security, R.string.agvn_guide_install_title, R.string.agvn_guide_install_summary, R.array.agvn_guide_install_steps, listOf(update)),
        AgvnGuideTopic(EXPERT, Icons.Outlined.BuildCircle, R.string.agvn_guide_expert_title, R.string.agvn_guide_expert_summary, R.array.agvn_guide_expert_steps, listOf(settings))
    )

    /** The short tour shown while the first setup runs. */
    val TOUR: List<AgvnGuideTopic> = ALL.filter { it.id in setOf(ADD, PLAY, GRAPHICS, CONTROLS) }
}
