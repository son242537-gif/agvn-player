package com.winlator.cmod.ui.library

import android.content.Context
import com.winlator.cmod.agvn.AgvnCardText
import com.winlator.cmod.container.Shortcut
import com.winlator.cmod.contents.ContentsManager
import com.winlator.cmod.core.WineInfo

/**
 * What a game runs with, in technical words: "Proton 9 arm64ec · Vulkan". AGVN: for the game's page, no longer on the
 * cards, and for a game that runs light its engine. Reads files: not on the UI thread.
 */
internal fun libraryEnvironmentLabel(context: Context, shortcut: Shortcut): String = runCatching {
    AgvnCardText.lightEngine(context, shortcut)?.let { return@runCatching it }
    val contents = ContentsManager(context).apply { syncContents() }
    val info = WineInfo.fromIdentifier(context, contents, shortcut.container.getWineVersion())
    var version = info.fullVersion()
    if (version.endsWith(".0")) version = version.dropLast(2)
    val runtime = (if (info.type.equals("proton", true)) "Proton " else "Wine ") + version + " " + info.getArch()
    val renderer = when {
        shortcut.getUseDisplayX() -> "DisplayX"
        shortcut.getRendererNative() -> "EGL"
        else -> "Vulkan"
    }
    "$runtime · $renderer"
}.getOrDefault(shortcut.container.getWineVersion())
