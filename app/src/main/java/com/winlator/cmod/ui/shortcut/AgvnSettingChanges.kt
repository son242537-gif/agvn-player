/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.ui.shortcut

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.preference.PreferenceManager
import com.winlator.cmod.agvn.AgvnRecommended
import com.winlator.cmod.agvn.AgvnRunMode
import com.winlator.cmod.agvn.AgvnSettingLevels
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * What each setting shows, to tell it from the recommended one: as the screen reads it, so a setting the game has none of
 * its own for is the environment's. Left out: the name, the environment, the saves, the keys and the HUD, which "Về
 * khuyến nghị" leaves alone. By the ids of [AgvnSettingLevels].
 */
private val settingValues: Map<String, (ShortcutEditorStateV2) -> Any?> = mapOf(
    "audio" to { it.audio }, "fullscreen" to { it.fullscreen }, "noNetwork" to { it.noNetwork },
    "dxvkHud" to { it.dxvkHud }, "locale" to { it.lcAll },
    "midi" to { it.midiSoundFont }, "screen" to { it.screen.lowercase() }, "renderer" to { it.renderer },
    "surfaceFormat" to { it.surfaceFormat }, "trueDisplayX" to { it.trueDisplayX },
    "displayXPerformance" to { it.displayXPerformanceMode }, "displayXRefresh" to { it.displayXPresentAtRefreshRate },
    "displayXBuffers" to { it.displayXBackPressure }, "displayXPrecise" to { it.displayXPrecisePresentation },
    "presentMode" to { it.presentMode }, "rendererDriver" to { it.rendererDriver }, "filter" to { it.filterMode },
    "graphicsDriver" to { it.graphicsDriver.lowercase() }, "driverVersion" to { it.driverVersion },
    "extensions" to { it.blacklistedExtensions.split(',').filter(String::isNotBlank).toSet() },
    "renderingMode" to { it.renderingMode }, "vulkanVersion" to { it.vulkanVersion }, "gpuName" to { it.gpuName },
    "maxMemory" to { it.maxMemory }, "driverPresentMode" to { it.graphicsPresentMode }, "syncFrame" to { it.syncFrame },
    "presentWait" to { it.disablePresentWait }, "resourceType" to { it.resourceType }, "bcn" to { it.bcn },
    "bcnType" to { it.bcnType }, "bcnCache" to { it.bcnCache }, "wrapper" to { it.wrapper.lowercase() },
    "dxvk" to { it.dxvkVersion }, "vkd3d" to { it.vkd3dVersion }, "vkd3dLevel" to { it.vkd3dLevel },
    "fpsLimit" to { it.frameRate.ifBlank { "0" } }, "frameLatency" to { it.maxFrameLatency }, "async" to { it.async },
    "asyncCache" to { it.asyncCache }, "ddraw" to { it.ddrawWrapper }, "csmt" to { it.csmt },
    "strictShader" to { it.strictShaderMath }, "offscreen" to { it.offscreenMode }, "wineRenderer" to { it.wineRenderer },
    "videoMemory" to { it.videoMemory }, "emulator" to { it.emulator }, "fexcore" to { it.fexVersion },
    "fexcorePreset" to { it.fexPreset }, "box64" to { it.boxVersion }, "box64Preset" to { it.boxPreset },
    "exclusiveInput" to { it.exclusive }, "xinput" to { it.xinput }, "dinput" to { it.dinput },
    "disableXinput" to { it.disableXInput }, "relativeMouse" to { it.relativeMouse }, "disableMouse" to { it.disableMouse },
    "simulatedTouch" to { it.simulatedTouch }, "variables" to { it.envVars.split(' ').filter(String::isNotBlank).toSet() },
    "startup" to { it.startup }, "syncCpu" to { it.syncCpu }, "cpu" to { it.cpu.toList() },
    "sharpness" to { it.sharpnessEffect }, "sharpnessLevel" to { it.sharpnessLevel },
    "sharpnessDenoise" to { it.sharpnessDenoise }, "arguments" to { it.execArgs.trim() },
    "components" to { it.components.toMap() }
)

/** [round]: how often the settings went back to the recommendation since the screen opened. */
@Composable
internal fun agvnSettingsView(context: Context, state: ShortcutEditorStateV2, round: Int): AgvnSettingsView {
    val prefs = remember { PreferenceManager.getDefaultSharedPreferences(context) }
    var all by remember { mutableStateOf(prefs.getBoolean(AgvnSettingLevels.PREF_ALL, false)) }
    val light = remember(state) { AgvnRunMode.isLight(state.shortcut) }
    val best by produceState<ShortcutEditorStateV2?>(null, state) {
        value = null
        if (!light && AgvnRecommended.known(state.shortcut)) value = withContext(Dispatchers.IO) {
            // as the screen itself does when it opens, or the variable it adds would count as the player's
            ShortcutEditorStateV2(AgvnRecommended.of(context, state.shortcut)).also { it.syncOpenGlEnvironment() }
        }
    }
    val changed by remember(state) {
        derivedStateOf { best?.let { b -> settingValues.filterValues { it(state) != it(b) }.keys }.orEmpty() }
    }
    val kept = remember(round) { HashSet<String>() }
    kept.addAll(changed)
    return AgvnSettingsView(light, all, changed, HashSet(kept)) {
        all = it
        prefs.edit().putBoolean(AgvnSettingLevels.PREF_ALL, it).apply()
    }
}
