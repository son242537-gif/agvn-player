@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.winlator.cmod.ui.shortcut

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Gamepad
import androidx.compose.material.icons.outlined.Monitor
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.fragment.app.Fragment
import com.winlator.cmod.GameDetailFragment
import com.winlator.cmod.R
import com.winlator.cmod.ShortcutsFragment
import com.winlator.cmod.XrActivity
import com.winlator.cmod.XServerDisplayActivity
import com.winlator.cmod.agvn.AgvnHelpSearchButton
import com.winlator.cmod.agvn.AgvnRecommended
import com.winlator.cmod.agvn.AgvnSaveRestore
import com.winlator.cmod.agvn.AgvnScreenSize
import com.winlator.cmod.box64.Box64PresetManager
import com.winlator.cmod.container.Container
import com.winlator.cmod.container.ContainerManager
import com.winlator.cmod.container.Shortcut
import com.winlator.cmod.core.DefaultVersion
import com.winlator.cmod.core.FileUtils
import com.winlator.cmod.core.GPUInformation
import com.winlator.cmod.core.GameSaveManager
import com.winlator.cmod.core.OpenGLDriverDefaults
import com.winlator.cmod.core.StringUtils
import com.winlator.cmod.fexcore.FEXCorePresetManager
import com.winlator.cmod.inputcontrols.InputControlsManager
import com.winlator.cmod.midi.MidiManager
import com.winlator.cmod.ui.settings.ContainersSettingsActivity
import com.winlator.cmod.ui.settings.CpuSelectorRow
import com.winlator.cmod.ui.settings.DriverOption
import com.winlator.cmod.ui.settings.DxvkAsyncMode
import com.winlator.cmod.ui.settings.EnvironmentVariablesEditor
import com.winlator.cmod.ui.settings.DDrawWrapperChoice
import com.winlator.cmod.ui.settings.SettingChoice
import com.winlator.cmod.ui.settings.SettingDriverChoice
import com.winlator.cmod.ui.settings.SettingInstallChoice
import com.winlator.cmod.ui.settings.SettingMappedChoice
import com.winlator.cmod.ui.settings.SettingText
import com.winlator.cmod.ui.settings.SettingToggle
import com.winlator.cmod.ui.settings.SettingsCard
import com.winlator.cmod.ui.settings.SettingsCatalog
import com.winlator.cmod.ui.settings.SettingsDivider
import com.winlator.cmod.ui.settings.WineRuntimeOption
import com.winlator.cmod.ui.settings.dxvkAsyncMode
import com.winlator.cmod.ui.settings.envPut
import com.winlator.cmod.ui.settings.envValue
import com.winlator.cmod.ui.settings.filterDxvkForVkd3d
import com.winlator.cmod.ui.settings.installAdrenoDriver
import com.winlator.cmod.ui.settings.installRuntimeComponent
import com.winlator.cmod.ui.settings.isDxvkCompatibleWithVkd3d
import com.winlator.cmod.ui.settings.isTurnipDriver
import com.winlator.cmod.ui.settings.isVkd3dEnabled
import com.winlator.cmod.ui.settings.loadSettingsCatalog
import com.winlator.cmod.ui.settings.loadWineRuntimeOptions
import com.winlator.cmod.ui.settings.localeDisplayValue
import com.winlator.cmod.ui.settings.normalizeLocaleValue
import com.winlator.cmod.ui.settings.normalizeResolution
import com.winlator.cmod.ui.settings.readConfig
import com.winlator.cmod.ui.settings.writeConfig
import com.winlator.cmod.winhandler.WinHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val shortcutComponentRowsV2 = listOf(
    "direct3d" to "Direct3D",
    "directsound" to "DirectSound",
    "directmusic" to "DirectMusic",
    "directshow" to "DirectShow",
    "directplay" to "DirectPlay",
    "xaudio" to "XAudio",
    "vcrun2010" to "Visual C++ 2010"
)

private val execArgumentPresetsV2 = listOf(
    "-force-gfx-direct",
    "-force-d3d11-singlethreaded",
    "-force-dx9",
    "-force-d3d9",
    "-force-d3d11",
    "--force-gfx-direct",
    "--force-d3d11-singlethreaded",
    "--force-dx9",
    "--force-d3d9",
    "--force-d3d11",
    "/d3d9"
)

/** [key] picks the category's settings (data, kept in Vietnamese); [label] is what the player reads. */
private data class ShortcutCategoryItemV2(val key: String, @StringRes val label: Int, val icon: ImageVector)

internal class ShortcutEditorStateV2(val shortcut: Shortcut) {
    val container: Container = shortcut.container
    val arm64 = container.getWineVersion().contains("arm64ec", true)

    var name by mutableStateOf(shortcut.name)
    var screen by mutableStateOf(normalizeResolution(shortcut.getExtra("screenSize", container.getScreenSize())))
    var renderer by mutableStateOf(if (shortcut.getUseDisplayX()) "DisplayX" else if (shortcut.getRendererNative()) "EGL" else "Vulkan")
    var presentMode by mutableStateOf(shortcut.getRendererPresentMode())
    var rendererDriver by mutableStateOf(shortcut.getRendererDriverId())
    var filterMode by mutableIntStateOf(shortcut.getRendererFilterMode())
    var surfaceFormat by mutableStateOf(shortcut.getSurfaceFormat())
    var trueDisplayX by mutableStateOf(shortcut.getTrueDisplayX())
    var displayXPerformanceMode by mutableStateOf(shortcut.getDisplayXPerformanceMode())
    var displayXPresentAtRefreshRate by mutableStateOf(shortcut.getDisplayXPresentAtRefreshRate())
    var displayXBackPressure by mutableStateOf(shortcut.getDisplayXBackPressure())
    var displayXPrecisePresentation by mutableStateOf(shortcut.getDisplayXPrecisePresentation())
    var graphicsDriver by mutableStateOf(StringUtils.parseIdentifier(shortcut.getExtra("graphicsDriver", container.getGraphicsDriver())))
    private val defaultDriverVersion = runCatching {
        val context = container.manager.context
        if (GPUInformation.isDriverSupported(DefaultVersion.WRAPPER_ADRENO, context)) DefaultVersion.WRAPPER_ADRENO else DefaultVersion.WRAPPER
    }.getOrDefault(DefaultVersion.WRAPPER)
    var graphicsConfig by mutableStateOf(
        shortcut.getExtra("graphicsDriverConfig", container.getGraphicsDriverConfig()).let { raw ->
            if (readConfig(raw, "version", ';').isBlank()) writeConfig(raw, "version", defaultDriverVersion, ';') else raw
        }
    )
    var driverVersion by mutableStateOf(readConfig(graphicsConfig, "version", ';').ifBlank { defaultDriverVersion })
    var vulkanVersion by mutableStateOf(readConfig(graphicsConfig, "vulkanVersion", ';').ifBlank { "1.3" })
    var maxMemory by mutableStateOf(readConfig(graphicsConfig, "maxDeviceMemory", ';').ifBlank { "0" })
    var graphicsPresentMode by mutableStateOf(readConfig(graphicsConfig, "presentMode", ';').ifBlank { "mailbox" })
    var syncFrame by mutableStateOf(readConfig(graphicsConfig, "syncFrame", ';') == "1")
    var disablePresentWait by mutableStateOf(readConfig(graphicsConfig, "disablePresentWait", ';') == "1")
    var resourceType by mutableStateOf(readConfig(graphicsConfig, "resourceType", ';').ifBlank { "auto" })
    var bcn by mutableStateOf(readConfig(graphicsConfig, "bcnEmulation", ';').ifBlank { "auto" })
    var bcnType by mutableStateOf(readConfig(graphicsConfig, "bcnEmulationType", ';').ifBlank { "compute" })
    var bcnCache by mutableStateOf(readConfig(graphicsConfig, "bcnEmulationCache", ';') == "1")
    var gpuName by mutableStateOf(readConfig(graphicsConfig, "gpuName", ';').ifBlank { "Device" })
    var blacklistedExtensions by mutableStateOf(readConfig(graphicsConfig, "blacklistedExtensions", ';'))

    // AGVN: an old "oboe" is played by PulseAudio-GN (Container.normalizeAudioDriver), so show that
    var audio by mutableStateOf(Container.normalizeAudioDriver(StringUtils.parseIdentifier(shortcut.getExtra("audioDriver", container.getAudioDriver()))))
    var wrapper by mutableStateOf(StringUtils.parseIdentifier(shortcut.getExtra("dxwrapper", container.getDXWrapper())))
    var wrapperConfig by mutableStateOf(shortcut.getExtra("dxwrapperConfig", container.getDXWrapperConfig()))
    var dxvkVersion by mutableStateOf(readConfig(wrapperConfig, "version", ',').ifBlank { DefaultVersion.DXVK })
    var vkd3dVersion by mutableStateOf(readConfig(wrapperConfig, "vkd3dVersion", ',').ifBlank { DefaultVersion.VKD3D })
    var vkd3dLevel by mutableStateOf(readConfig(wrapperConfig, "vkd3dLevel", ',').ifBlank { "12_1" })
    var frameRate by mutableStateOf(readConfig(wrapperConfig, "framerate", ',').ifBlank { "0" })
    var maxFrameLatency by mutableStateOf(readConfig(wrapperConfig, "maxFrameLatency", ',') == "1")
    var async by mutableStateOf(readConfig(wrapperConfig, "async", ',') == "1")
    var asyncCache by mutableStateOf(readConfig(wrapperConfig, "asyncCache", ',') == "1")
    var ddrawWrapper by mutableStateOf(readConfig(wrapperConfig, "ddrawrapper", ',').ifBlank { "wined3d" })
    var csmt by mutableStateOf(readConfig(wrapperConfig, "csmt", ',') != "0")
    var strictShaderMath by mutableStateOf(readConfig(wrapperConfig, "strict_shader_math", ',') == "1")
    var offscreenMode by mutableStateOf(readConfig(wrapperConfig, "OffscreenRenderingMode", ',').ifBlank { "fbo" })
    var wineRenderer by mutableStateOf(readConfig(wrapperConfig, "renderer", ',').ifBlank { "vulkan" })
    var videoMemory by mutableStateOf(readConfig(wrapperConfig, "videoMemorySize", ',').ifBlank { "2048" })

    private val emulatorRaw = StringUtils.parseIdentifier(shortcut.getExtra("emulator", container.getEmulator()))
    var emulator by mutableStateOf(if (!arm64) "Box64" else if (emulatorRaw.equals("FEXCore", true)) "FEXCore" else "WOWBox64")
    var fexVersion by mutableStateOf(shortcut.getExtra("fexcoreVersion", container.getFEXCoreVersion().orEmpty()))
    var boxVersion by mutableStateOf(shortcut.getExtra("box64Version", container.getBox64Version().orEmpty()))
    var fexPreset by mutableStateOf(shortcut.getExtra("fexcorePreset", container.getFEXCorePreset()))
    var boxPreset by mutableStateOf(shortcut.getExtra("box64Preset", container.getBox64Preset()))

    var controlsProfile by mutableStateOf(shortcut.getExtra("controlsProfile", "")) // AGVN: missing = automatic layout, "0" = off
    // AGVN: no choice of its own = the environment's or "Toàn màn hình cho mọi game"; the toggle then stores "1" or "0"
    var fullscreen by mutableStateOf(shortcut.getExtra("fullscreenStretched",
        com.winlator.cmod.agvn.AgvnFullscreen.inherited(container.manager.context, container)) == "1")
    private var inputType by mutableIntStateOf(shortcut.getExtra("inputType", container.getInputType().toString()).toIntOrNull() ?: container.getInputType())
    var exclusive by mutableStateOf(shortcut.getExtra("exclusiveXInput").let { if (it.isBlank()) container.isExclusiveXInput() else it == "1" })
    var xinput by mutableStateOf((inputType and WinHandler.FLAG_INPUT_TYPE_XINPUT.toInt()) != 0)
    var dinput by mutableStateOf((inputType and WinHandler.FLAG_INPUT_TYPE_DINPUT.toInt()) != 0)
    var disableXInput by mutableStateOf(shortcut.getExtra("disableXinput", "0") == "1")
    var relativeMouse by mutableStateOf(shortcut.getExtra("enableRelativeMouse", "0") == "1")
    var disableMouse by mutableStateOf(shortcut.getExtra("disableMouse", "0") == "1")
    var simulatedTouch by mutableStateOf(shortcut.getExtra("simTouchScreen", "0") == "1")
    var syncCpu by mutableStateOf(shortcut.getExtra("syncCpuTopology", if (container.isSyncCpuTopology()) "1" else "0") == "1")
    val cpu = mutableStateListOf<Boolean>().apply {
        val count = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
        val selected = shortcut.getExtra("cpuList", container.getCPUList(true)).split(',').map(String::trim).toSet()
        addAll(List(count) { it.toString() in selected })
    }

    var startup by mutableIntStateOf(shortcut.getExtra("startupSelection", container.getStartupSelection().toString()).toIntOrNull()?.coerceIn(0, 2) ?: 0)
    var sharpnessEffect by mutableStateOf(shortcut.getExtra("sharpnessEffect", "None"))
    var sharpnessLevel by mutableStateOf(shortcut.getExtra("sharpnessLevel", "100"))
    var sharpnessDenoise by mutableStateOf(shortcut.getExtra("sharpnessDenoise", "100"))
    var lcAll by mutableStateOf(shortcut.getExtra("lc_all", container.getLC_ALL()))
    var midiSoundFont by mutableStateOf(shortcut.getExtra("midiSoundFont", container.getMIDISoundFont()))
    var gameSavesEnabled by mutableStateOf(GameSaveManager.isEnabled(shortcut))
    var autoSaveBackup by mutableStateOf(GameSaveManager.isAutoBackupEnabled(shortcut))
    var execArgs by mutableStateOf(shortcut.getExtra("execArgs"))
    var autoMesaGlVersionOverride by mutableStateOf(
        shortcut.getExtra(
            "autoMesaGlVersionOverride",
            container.getExtra("autoMesaGlVersionOverride", "0")
        ) == "1"
    )
    var envVars by mutableStateOf(shortcut.getExtra("envVars", container.getEnvVars()))
    var winlatorHudMode by mutableIntStateOf(
        shortcut.getExtra("hudMode", container.getExtra("hudMode", if (container.isShowFPS) "1" else "0")).toIntOrNull() ?: 0
    )
    var dxvkHud by mutableStateOf(!envValue(envVars, "DXVK_HUD").isNullOrBlank())
    var renderingMode by mutableStateOf(
        when {
            envValue(envVars, "TU_AUTOTUNE_ALGO").equals("profiled", true) -> "Autotuner Profiled"
            envValue(envVars, "TU_DEBUG")?.split(',')?.any { it.equals("gmem", true) } == true -> "Gmem"
            envValue(envVars, "TU_DEBUG")?.split(',')?.any { it.equals("sysmem", true) } == true -> "Sysmem"
            else -> "None"
        }
    )
    val components = mutableStateMapOf<String, Int>().apply {
        putAll(parseShortcutComponentsV2(shortcut.getExtra("wincomponents", container.getWinComponents())))
    }

    var revision by mutableIntStateOf(0)
    var installing by mutableStateOf<Set<String>>(emptySet())

    private fun save() = shortcut.saveData()

    fun extra(key: String, value: String?) {
        shortcut.putExtra(key, value)
        save()
    }

    fun graphics(key: String, value: String) {
        graphicsConfig = writeConfig(graphicsConfig, key, value, ';')
        shortcut.putExtra("graphicsDriverConfig", graphicsConfig)
        save()
    }

    fun wrapperValue(key: String, value: String) {
        wrapperConfig = writeConfig(wrapperConfig, key, value, ',')
        shortcut.putExtra("dxwrapperConfig", wrapperConfig)
        save()
    }

    fun selectDxvkVersion(version: String) {
        dxvkVersion = version
        wrapperValue("version", version)
        when (dxvkAsyncMode(version)) {
            DxvkAsyncMode.NONE -> {
                async = false; asyncCache = false
                wrapperValue("async", "0"); wrapperValue("asyncCache", "0")
            }
            DxvkAsyncMode.ASYNC -> {
                async = true; asyncCache = false
                wrapperValue("async", "1"); wrapperValue("asyncCache", "0")
            }
            DxvkAsyncMode.GPL_ASYNC -> {
                async = true; asyncCache = true
                wrapperValue("async", "1"); wrapperValue("asyncCache", "1")
            }
        }
    }

    fun setEnvironment(raw: String) {
        if (autoMesaGlVersionOverride && envValue(raw, "MESA_GL_VERSION_OVERRIDE") != "3.3") {
            autoMesaGlVersionOverride = false
            shortcut.putExtra("autoMesaGlVersionOverride", "0")
        }
        envVars = raw
        shortcut.putExtra("envVars", raw.ifBlank { null })
        save()
    }

    fun selectGraphicsDriver(value: String) {
        graphicsDriver = value
        shortcut.putExtra("graphicsDriver", value)
        if (value.equals("freedreno", true)) {
            if (envValue(envVars, "MESA_GL_VERSION_OVERRIDE").isNullOrBlank()) {
                envVars = envPut(envVars, "MESA_GL_VERSION_OVERRIDE", "3.3")
                autoMesaGlVersionOverride = true
            }
        } else if (autoMesaGlVersionOverride) {
            if (envValue(envVars, "MESA_GL_VERSION_OVERRIDE") == "3.3") {
                envVars = envPut(envVars, "MESA_GL_VERSION_OVERRIDE", null)
            }
            autoMesaGlVersionOverride = false
        }
        shortcut.putExtra("autoMesaGlVersionOverride", if (autoMesaGlVersionOverride) "1" else "0")
        shortcut.putExtra("envVars", envVars.ifBlank { null })
        save()
    }

    fun syncOpenGlEnvironment() {
        if (graphicsDriver.equals("freedreno", true) &&
            envValue(envVars, "MESA_GL_VERSION_OVERRIDE").isNullOrBlank()
        ) {
            envVars = envPut(envVars, "MESA_GL_VERSION_OVERRIDE", "3.3")
            autoMesaGlVersionOverride = true
            shortcut.putExtra("autoMesaGlVersionOverride", "1")
            shortcut.putExtra("envVars", envVars)
            save()
        }
    }

    fun updateDxvkHud(enabled: Boolean) {
        dxvkHud = enabled
        setEnvironment(envPut(envVars, "DXVK_HUD", if (enabled) "fps,devinfo,gpuload,version" else null))
    }

    fun applyRenderingMode(mode: String) {
        renderingMode = mode
        var next = envPut(envVars, "TU_DEBUG", null)
        next = envPut(next, "TU_AUTOTUNE_ALGO", null)
        next = when (mode) {
            "Sysmem" -> envPut(next, "TU_DEBUG", "sysmem")
            "Gmem" -> envPut(next, "TU_DEBUG", "gmem")
            "Autotuner Profiled" -> envPut(next, "TU_AUTOTUNE_ALGO", "profiled")
            else -> next
        }
        setEnvironment(next)
    }

    fun saveRenderer() {
        shortcut.setRendererNative(renderer == "EGL")
        shortcut.setUseDisplayX(renderer == "DisplayX")
        shortcut.setRendererPresentMode(presentMode)
        shortcut.setRendererDriverId(rendererDriver)
        shortcut.setRendererFilterMode(filterMode)
        shortcut.setSurfaceFormat(surfaceFormat)
        shortcut.setTrueDisplayX(trueDisplayX)
        shortcut.setDisplayXPerformanceMode(displayXPerformanceMode)
        shortcut.setDisplayXPresentAtRefreshRate(displayXPresentAtRefreshRate)
        shortcut.setDisplayXBackPressure(displayXBackPressure)
        shortcut.setDisplayXPrecisePresentation(displayXPrecisePresentation)
        save()
    }

    fun saveInput() {
        inputType = 0
        if (xinput) inputType = inputType or WinHandler.FLAG_INPUT_TYPE_XINPUT.toInt()
        if (dinput) inputType = inputType or WinHandler.FLAG_INPUT_TYPE_DINPUT.toInt()
        shortcut.putExtra("inputType", inputType.toString())
        shortcut.putExtra("exclusiveXInput", if (exclusive) "1" else "0")
        save()
    }

    fun saveCpu() {
        shortcut.putExtra("cpuList", cpu.indices.filter { cpu[it] }.joinToString(","))
        shortcut.putExtra("syncCpuTopology", if (syncCpu) "1" else "0")
        save()
    }

    fun saveComponents() {
        shortcut.putExtra("wincomponents", shortcutComponentRowsV2.joinToString(",") { (key, _) -> "$key=${components[key] ?: 0}" })
        save()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ShortcutEditorV2(fragment: Fragment, shortcut: Shortcut, close: () -> Unit) {
    // AGVN: the dialog's own context; the library can be detached while this dialog is still open
    val context = LocalContext.current
    var round by remember { mutableIntStateOf(0) } // AGVN: one more each time the settings go back to the recommendation
    val typedName = remember { arrayOfNulls<String>(1) }
    val state = remember(shortcut.file.path, round) {
        OpenGLDriverDefaults.initialize(context, shortcut.container)
        ShortcutEditorStateV2(shortcut).also { s -> typedName[0]?.let { s.name = it } }
    }
    val scope = rememberCoroutineScope()
    LaunchedEffect(shortcut.file.path, round) {
        state.syncOpenGlEnvironment()
    }
    val view = agvnSettingsView(context, state, round)
    val manager = remember { ContainerManager(context) }
    val containers = remember { manager.containers.toList() }

    val runtimeOptions by produceState<List<WineRuntimeOption>>(emptyList()) {
        value = loadWineRuntimeOptions(context)
    }
    fun environmentLabel(container: Container): String {
        val runtime = runtimeOptions.firstOrNull { it.id == container.wineVersion }?.label
            ?: container.wineVersion
        return "${container.name} · $runtime"
    }

    val screenEntries = remember { context.resources.getStringArray(R.array.screen_size_entries).toList() }
    val graphicsEntries = remember { context.resources.getStringArray(R.array.graphics_driver_entries).toList() }
    val audioEntries = remember { context.resources.getStringArray(R.array.audio_driver_entries).toList() }
    val wrapperEntries = remember { context.resources.getStringArray(R.array.dxwrapper_entries).toList() }
    val localeEntries = remember { listOf(context.getString(R.string.agvn_ui_library_locale_default)) + context.resources.getStringArray(R.array.some_lc_all).toList() }
    val soundFonts = remember { loadShortcutSoundFontsV2(context) }
    val gpuNames = remember { loadShortcutGpuNamesV2(context) }
    val fexPresets = remember { FEXCorePresetManager.getPresets(context).associate { it.id to it.name } }
    val boxPresets = remember { Box64PresetManager.getPresets("box64", context).associate { it.id to it.name } }
    val profiles = remember {
        linkedMapOf("" to context.getString(R.string.agvn_controls_auto), "0" to context.getString(R.string.agvn_ui_library_controls_off)).apply { // AGVN: "" = AGVN picks the layout
            InputControlsManager(context).getProfiles(true).forEach { put(it.id.toString(), it.name) }
        }
    }
    val catalog by produceState<SettingsCatalog?>(null, state.arm64, state.revision, state.dxvkVersion, state.vkd3dVersion, state.driverVersion,
        com.winlator.cmod.agvn.AgvnMoreList.VERSIONS.found, com.winlator.cmod.agvn.AgvnMoreList.DRIVERS.found) {
        value = loadSettingsCatalog(
            context, state.arm64, state.dxvkVersion, state.vkd3dVersion,
            state.fexVersion, state.boxVersion, state.driverVersion
        )
    }

    fun installRuntime(type: String, version: String, done: (String) -> Unit) {
        val key = "$type:$version"
        if (key in state.installing) return
        state.installing = state.installing + key
        scope.launch {
            val installed = installRuntimeComponent(context, type, version)
            state.installing = state.installing - key
            if (installed == null) Toast.makeText(context, context.getString(R.string.agvn_ui_library_install_failed, version), Toast.LENGTH_SHORT).show()
            else {
                done(installed)
                state.revision++
            }
        }
    }

    fun installDriver(option: DriverOption) {
        val key = "driver:${option.remoteUrl ?: option.id}"
        if (key in state.installing) return
        state.installing = state.installing + key
        scope.launch {
            val installed = installAdrenoDriver(context, option)
            state.installing = state.installing - key
            if (installed == null) Toast.makeText(context, context.getString(R.string.agvn_ui_library_install_failed, option.label), Toast.LENGTH_SHORT).show()
            else {
                state.driverVersion = installed
                state.graphics("version", installed)
                state.revision++
            }
        }
    }

    val latest by rememberUpdatedState(state) // AGVN
    var card by remember { mutableStateOf(shortcut) } // AGVN: another one once the game went to another environment
    DisposableEffect(Unit) { // AGVN: the name typed counts however this closes; with Back it was lost
        onDispose {
            if (fragment is ShortcutsFragment && fragment.isAdded) fragment.loadShortcutsList()
            com.winlator.cmod.agvn.AgvnRename.start(context as Activity, card, latest.name) { showCardV2(fragment, it) }
        }
    }

    fun recommended() { // AGVN: "Về khuyến nghị của AGVN"
        typedName[0] = state.name // renamed when the screen closes
        AgvnRecommended.apply(context, shortcut)
        round++
        Toast.makeText(context, R.string.agvn_nc_set_back_done, Toast.LENGTH_SHORT).show()
    }

    fun enterContainer() {
        val activity = fragment.activity ?: return
        if (!XrActivity.isEnabled(context)) {
            activity.startActivity(Intent(activity, XServerDisplayActivity::class.java).putExtra("container_id", state.container.id))
        } else {
            XrActivity.openIntent(activity, state.container.id, null)
        }
    }

    fun createContainer() {
        context.startActivity(Intent(context, ContainersSettingsActivity::class.java))
    }

    fun changeContainer(targetId: Int) {
        val target = containers.firstOrNull { it.id == targetId } ?: return
        if (target.id == state.container.id) return
        // AGVN: the game goes there, with its saves; it was copied, and stayed here as well
        com.winlator.cmod.agvn.AgvnChangeEnvironment.start(fragment.activity ?: return, shortcut, target) { moved ->
            Toast.makeText(context, context.getString(R.string.agvn_ui_library_moved_to, target.name), Toast.LENGTH_SHORT).show()
            showCardV2(fragment, moved)
            card = moved
            close()
        }
    }

    var picked by remember { mutableStateOf("Chung") }
    val category = if (view.showsTab(picked)) picked else "Chung"
    val categories = listOf(
        ShortcutCategoryItemV2("Chung", R.string.agvn_ui_library_cat_general, Icons.Outlined.Settings),
        ShortcutCategoryItemV2("Hình ảnh", R.string.agvn_ui_library_cat_display, Icons.Outlined.Monitor),
        ShortcutCategoryItemV2("Tương thích", R.string.agvn_ui_library_cat_compat, Icons.Outlined.Tune),
        ShortcutCategoryItemV2("Điều khiển", R.string.agvn_ui_library_cat_controls, Icons.Outlined.Gamepad),
        ShortcutCategoryItemV2("Môi trường chạy", R.string.agvn_ui_library_environment, Icons.Outlined.Terminal),
        ShortcutCategoryItemV2("Nâng cao", R.string.agvn_nc_set_tab_other, Icons.Outlined.Terminal)
    ).filter { view.showsTab(it.key) }
    val landscape = LocalConfiguration.current.screenWidthDp > LocalConfiguration.current.screenHeightDp

    Scaffold(
        modifier = Modifier.fillMaxSize().imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(state.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = { IconButton(onClick = close) { Icon(Icons.Outlined.ArrowBack, null) } },
                actions = { AgvnHelpSearchButton() }
            )
        }
    ) { padding ->
        if (landscape) {
            Row(
                Modifier.fillMaxSize().padding(padding).padding(horizontal = 18.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    Modifier.width(220.dp).fillMaxHeight(),
                    shape = RoundedCornerShape(15.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        item {
                            Text(
                                stringResource(R.string.agvn_ui_library_editor_title),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(8.dp)
                            )
                        }
                        items(categories) { item ->
                            ShortcutNavItemV2(stringResource(item.label), item.icon, category == item.key) { picked = item.key }
                        }
                    }
                }
                LazyColumn(
                    Modifier.weight(1f).fillMaxHeight(),
                    contentPadding = PaddingValues(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(category) {
                        AgvnLevelChoice(view)
                        ShortcutCategoryV2(
                            category, view, ::recommended, state, catalog, screenEntries, graphicsEntries, audioEntries,
                            wrapperEntries, localeEntries, soundFonts, gpuNames, fexPresets, boxPresets,
                            profiles, containers, ::environmentLabel, ::changeContainer, ::createContainer, ::enterContainer,
                            ::installRuntime, ::installDriver, context
                        )
                    }
                }
            }
        } else {
            Column(Modifier.fillMaxSize().padding(padding)) {
                FlowRow( // AGVN: every tab in sight, in two lines when one has no room
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { item ->
                        ShortcutNavItemV2(stringResource(item.label), item.icon, category == item.key, Modifier) { picked = item.key }
                    }
                }
                LazyColumn(
                    Modifier.fillMaxSize().padding(horizontal = 14.dp),
                    contentPadding = PaddingValues(bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item(category) {
                        AgvnLevelChoice(view)
                        ShortcutCategoryV2(
                            category, view, ::recommended, state, catalog, screenEntries, graphicsEntries, audioEntries,
                            wrapperEntries, localeEntries, soundFonts, gpuNames, fexPresets, boxPresets,
                            profiles, containers, ::environmentLabel, ::changeContainer, ::createContainer, ::enterContainer,
                            ::installRuntime, ::installDriver, context
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutGameSavesCard(s: ShortcutEditorStateV2, context: Context) {
    val globalEnabled = GameSaveManager.isGlobalAutoBackupEnabled(context)
    val active = globalEnabled || s.gameSavesEnabled
    val scope = rememberCoroutineScope()
    var roots by remember(s.shortcut.file.path) { mutableStateOf<List<String>>(emptyList()) }
    var latestBackup by remember(s.shortcut.file.path) {
        mutableStateOf(GameSaveManager.getLatestBackup(s.shortcut))
    }
    val undoable by produceState(false, s.shortcut.file.path) { // AGVN: saves a change of Wine replaced
        value = withContext(Dispatchers.IO) { AgvnSaveRestore.undoable(s.shortcut) }
    }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(active, refreshKey) {
        if (active) {
            roots = withContext(Dispatchers.IO) { GameSaveManager.getSaveRoots(s.shortcut) }
            latestBackup = GameSaveManager.getLatestBackup(s.shortcut)
        } else {
            roots = emptyList()
            latestBackup = GameSaveManager.getLatestBackup(s.shortcut)
        }
    }

    SettingsCard {
        SettingToggle(
            stringResource(R.string.agvn_ui_library_game_saves),
            active,
            enabled = !globalEnabled
        ) { enabled ->
            s.gameSavesEnabled = enabled
            if (!enabled) s.autoSaveBackup = false
            GameSaveManager.setEnabled(s.shortcut, enabled)
        }

        if (globalEnabled) {
            SettingsDivider()
            Text(
                stringResource(R.string.agvn_ui_library_saves_global_on),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (active) {
            SettingsDivider()
            SettingToggle(
                stringResource(R.string.agvn_ui_library_auto_backup),
                globalEnabled || s.autoSaveBackup,
                enabled = !globalEnabled
            ) { enabled ->
                s.autoSaveBackup = enabled
                GameSaveManager.setAutoBackupEnabled(s.shortcut, enabled)
            }

            SettingsDivider()
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(stringResource(R.string.agvn_ui_library_backup_folder), style = MaterialTheme.typography.labelLarge)
                Text(
                    "AGVN-Player/Saves/${GameSaveManager.getGameDir(s.shortcut).name}/",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(stringResource(R.string.agvn_ui_library_latest_backup), style = MaterialTheme.typography.labelLarge)
                Text(
                    latestBackup?.let(::shortcutBackupLabel) ?: stringResource(R.string.agvn_ui_library_no_backup),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(stringResource(R.string.agvn_ui_library_game_save_locations), style = MaterialTheme.typography.labelLarge)
                if (roots.isEmpty()) {
                    Text(
                        stringResource(R.string.agvn_ui_library_no_own_folder),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    roots.forEach { root ->
                        Text("• $root", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            SettingsDivider()
            OutlinedButton(
                onClick = {
                    if (!busy) {
                        busy = true
                        message = context.getString(R.string.agvn_ui_library_scanning_game)
                        scope.launch {
                            roots = withContext(Dispatchers.IO) {
                                GameSaveManager.rediscoverSaveRoots(s.shortcut)
                            }
                            message = if (roots.isEmpty()) {
                                context.getString(R.string.agvn_ui_library_no_own_folder_game)
                            } else {
                                context.getString(R.string.agvn_ui_library_saves_found, roots.size)
                            }
                            refreshKey++
                            busy = false
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                enabled = !busy
            ) {
                Text(stringResource(R.string.agvn_ui_library_rescan_game))
            }

            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        if (!busy) {
                            busy = true
                            message = context.getString(R.string.agvn_ui_library_backing_up)
                            scope.launch {
                                val result = withContext(Dispatchers.IO) {
                                    GameSaveManager.backup(s.shortcut, false)
                                }
                                message = when {
                                    result.ok && result.wholeProfile ->
                                        context.getString(R.string.agvn_ui_library_backup_done_whole_game, result.fileCount)
                                    result.ok -> context.getString(R.string.agvn_ui_library_backup_done, result.fileCount)
                                    else -> context.getString(R.string.agvn_ui_library_backup_failed, result.error ?: context.getString(R.string.agvn_ui_library_unknown_error))
                                }
                                refreshKey++
                                busy = false
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = !busy
                ) {
                    Text(stringResource(R.string.agvn_ui_library_backup_now))
                }

                OutlinedButton(
                    // AGVN: asks first, and keeps the saves the backup replaces
                    onClick = {
                        if (!busy) {
                            busy = true
                            AgvnSaveRestore.ask(context as Activity, s.shortcut) {
                                refreshKey++
                                busy = false
                            }
                        }
                    },
                    modifier = Modifier.weight(1f),
                    enabled = !busy && (latestBackup != null || undoable)
                ) {
                    Text(stringResource(R.string.agvn_ui_library_restore))
                }
            }

            message?.let {
                Text(
                    it,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun shortcutBackupLabel(file: File): String {
    val date = SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.getDefault()).format(Date(file.lastModified()))
    return "${file.name}\n$date"
}

@Composable
private fun ShortcutNavItemV2(label: String, icon: ImageVector, selected: Boolean, modifier: Modifier = Modifier.fillMaxWidth(), onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.padding(vertical = 2.dp),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent,
        contentColor = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, null, modifier = Modifier.size(16.dp))
            Text(
                label,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}

@Suppress("LongParameterList")
@Composable
private fun ShortcutCategoryV2(
    category: String,
    view: AgvnSettingsView,
    recommended: () -> Unit,
    s: ShortcutEditorStateV2,
    catalog: SettingsCatalog?,
    screenEntries: List<String>,
    graphicsEntries: List<String>,
    audioEntries: List<String>,
    wrapperEntries: List<String>,
    localeEntries: List<String>,
    soundFonts: List<String>,
    gpuNames: List<String>,
    fexPresets: Map<String, String>,
    boxPresets: Map<String, String>,
    profiles: Map<String, String>,
    containers: List<Container>,
    environmentLabel: (Container) -> String,
    changeContainer: (Int) -> Unit,
    createContainer: () -> Unit,
    enterContainer: () -> Unit,
    installRuntime: (String, String, (String) -> Unit) -> Unit,
    installDriver: (DriverOption) -> Unit,
    context: Context
) {
    when (category) {
        "Chung" -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SettingsCard { SettingText(stringResource(R.string.agvn_ui_library_name), s.name) { s.name = it } }
            val currentLabel = environmentLabel(s.container)
            AgvnSettingsCard(view) {
                row("environment") { if (containers.size > 1) {
                    val labels = containers.associate { it.id to environmentLabel(it) }
                    SettingChoice(stringResource(R.string.agvn_ui_library_environment), currentLabel, labels.values.toList()) { selected ->
                        labels.entries.firstOrNull { it.value == selected }?.key?.let(changeContainer)
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.agvn_ui_library_environment), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(currentLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                        }
                        IconButton(onClick = createContainer) { Icon(Icons.Outlined.Add, stringResource(R.string.agvn_ui_library_create_environment)) }
                    }
                } }
                row("openEnvironment") { Button(onClick = enterContainer, modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    Icon(Icons.Outlined.PlayArrow, null)
                    Spacer(Modifier.size(7.dp))
                    Text(stringResource(R.string.agvn_ui_library_enter_environment))
                } }
            }
            AgvnSettingsCard(view) {
                row("audio") { SettingChoice(stringResource(R.string.agvn_ui_library_audio_driver), audioEntries.firstOrNull { StringUtils.parseIdentifier(it).equals(s.audio, true) } ?: s.audio, audioEntries) {
                    s.audio = StringUtils.parseIdentifier(it); s.extra("audioDriver", s.audio)
                } }
                val runner = s.shortcut.getExtra(com.winlator.cmod.agvn.AgvnHtmlGame.EXTRA_RUNNER)
                if (com.winlator.cmod.agvn.AgvnFullscreen.canStretch(runner)) row("fullscreen") { SettingToggle(stringResource(R.string.agvn_ui_library_stretch_fullscreen), s.fullscreen) {
                    s.fullscreen = it; s.extra("fullscreenStretched", if (it) "1" else "0")
                } }
            }
            val hudEntries = listOf(stringResource(R.string.agvn_ui_library_off), stringResource(R.string.agvn_ui_library_hud_classic), stringResource(R.string.agvn_ui_library_hud_modern))
            AgvnSettingsCard(view) {
                row("hud") { SettingChoice("HUD", hudEntries.getOrElse(s.winlatorHudMode) { hudEntries[0] }, hudEntries) {
                    s.winlatorHudMode = hudEntries.indexOf(it).coerceAtLeast(0)
                    s.extra("hudMode", s.winlatorHudMode.toString())
                } }
                row("dxvkHud") { SettingToggle("DXVK HUD", s.dxvkHud) { s.updateDxvkHud(it) } }
            }
            // AGVN: the first entry is "Mặc định" (no LC_ALL) in the player's language; normalizeLocaleValue knows only Vietnamese
            val defaultLocale = localeEntries.first()
            val locale = localeDisplayValue(s.lcAll).let { if (it == localeDisplayValue("")) defaultLocale else it }
            val soundOff = stringResource(R.string.agvn_ui_library_off) // the first of soundFonts
            val sound = s.midiSoundFont.ifBlank { soundOff }
            AgvnSettingsCard(view) {
                row("locale") { SettingChoice(stringResource(R.string.agvn_ui_library_locale), locale, localeEntries) {
                    s.lcAll = if (it == defaultLocale) "" else normalizeLocaleValue(it)
                    s.extra("lc_all", s.lcAll.ifBlank { null })
                } }
                row("midi") { SettingChoice("MIDI SoundFont", sound, soundFonts) {
                    // AGVN: "" (off) is stored too, so a game can turn off the environment's SoundFont
                    s.midiSoundFont = if (it == soundOff) "" else it; s.extra("midiSoundFont", s.midiSoundFont)
                } }
            }
            ShortcutGameSavesCard(s, context)
            if (!view.light && com.winlator.cmod.agvn.AgvnRecommended.known(s.shortcut)) AgvnRecommendedCard(view.changed.size, recommended)
        }

        "Hình ảnh" -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            var customScreenSelected by remember(s) {
                mutableStateOf(screenEntries.none { normalizeResolution(it).equals(s.screen, true) })
            }
            val screenChoice = if (customScreenSelected) "Custom"
            else screenEntries.firstOrNull { normalizeResolution(it).equals(s.screen, true) } ?: "Custom"
            val nearest = stringResource(R.string.agvn_ui_library_filter_nearest) // filters are stored by their place in the list
            val filters = if (s.renderer == "EGL") listOf("Bilinear", nearest)
            else listOf("Bilinear", nearest, "Snapdragon Super Resolution", "AMD FidelityFX Super Resolution", "Lanczos 2 (16-tap)", stringResource(R.string.agvn_ui_library_filter_color_boost))
            AgvnSettingsCard(view) {
                row("screen") { SettingChoice(stringResource(R.string.agvn_ui_library_resolution), screenChoice, screenEntries) {
                    if (it.equals("Custom", true)) {
                        customScreenSelected = true
                    } else {
                        customScreenSelected = false
                        s.screen = normalizeResolution(it)
                        s.extra("screenSize", s.screen)
                    }
                } }
                if (screenChoice == "Custom") {
                    row("customScreen") { SettingText(stringResource(R.string.agvn_ui_library_custom_resolution), s.screen) { value ->
                        s.screen = value
                        AgvnScreenSize.normalize(value)?.let { s.extra("screenSize", it) }
                    } }
                }
                row("renderer") { SettingChoice(stringResource(R.string.agvn_ui_library_renderer), s.renderer, listOf("Vulkan", "EGL", "DisplayX")) {
                    s.renderer = it
                    s.surfaceFormat = if (it == "DisplayX") "rgba8" else "bgra8"
                    if (it == "EGL" && s.filterMode > 1) s.filterMode = 0
                    s.saveRenderer()
                } }
                row("surfaceFormat") { SettingChoice(
                    stringResource(R.string.agvn_ui_library_surface_format),
                    if (s.surfaceFormat == "bgra8") "BGRA" else "RGBA",
                    listOf("RGBA", "BGRA")
                ) {
                    s.surfaceFormat = if (it == "BGRA") "bgra8" else "rgba8"
                    s.saveRenderer()
                } }
                if (s.renderer == "DisplayX") {
                    row("trueDisplayX") { SettingToggle(stringResource(R.string.agvn_ui_library_skip_x11), s.trueDisplayX) {
                        s.trueDisplayX = it
                        s.saveRenderer()
                    } }
                    row("displayXPerformance") { SettingToggle(stringResource(R.string.agvn_ui_library_performance_mode), s.displayXPerformanceMode) {
                        s.displayXPerformanceMode = it
                        s.saveRenderer()
                    } }
                    row("displayXRefresh") { SettingToggle(stringResource(R.string.agvn_ui_library_present_refresh), s.displayXPresentAtRefreshRate) {
                        s.displayXPresentAtRefreshRate = it
                        s.saveRenderer()
                    } }
                    row("displayXBuffers") { SettingToggle(stringResource(R.string.agvn_ui_library_send_all_buffers), s.displayXBackPressure) {
                        s.displayXBackPressure = it
                        s.saveRenderer()
                    } }
                    row("displayXPrecise") { SettingToggle(stringResource(R.string.agvn_ui_library_precise_present), s.displayXPrecisePresentation) {
                        s.displayXPrecisePresentation = it
                        s.saveRenderer()
                    } }
                } else {
                    if (s.renderer != "EGL") {
                        row("presentMode") { SettingChoice(stringResource(R.string.agvn_ui_library_present_mode), s.presentMode, listOf("mailbox", "fifo")) {
                            s.presentMode = it
                            s.saveRenderer()
                        } }
                        catalog?.let { c ->
                            row("rendererDriver") { SettingMappedChoice(stringResource(R.string.agvn_ui_library_renderer_driver), s.rendererDriver, c.rendererDrivers) {
                                s.rendererDriver = it
                                s.saveRenderer()
                            } }
                        }
                    }
                    row("filter") { SettingChoice(stringResource(R.string.agvn_ui_library_texture_filter), filters.getOrElse(s.filterMode) { filters.first() }, filters) {
                        s.filterMode = filters.indexOf(it).coerceAtLeast(0)
                        s.saveRenderer()
                    } }
                }
            }
            AgvnSettingsCard(view) {
                // AGVN: these two labels stay Vietnamese: SettingChoice/SettingDriverChoice show them as "Driver OpenGL"/"Driver Vulkan"
                row("graphicsDriver") { SettingChoice("Driver đồ họa", graphicsEntries.firstOrNull { StringUtils.parseIdentifier(it).equals(s.graphicsDriver, true) } ?: s.graphicsDriver, graphicsEntries) {
                    s.selectGraphicsDriver(StringUtils.parseIdentifier(it))
                } }
                catalog?.let { c ->
                    row("driverVersion") { SettingDriverChoice("Phiên bản driver", s.driverVersion, c.drivers, s.installing, installDriver) {
                        s.driverVersion = it; s.graphics("version", it)
                    } }
                }
                row("extensions") { ShortcutVulkanExtensionsV2(context, s.driverVersion, s.blacklistedExtensions) {
                    s.blacklistedExtensions = it; s.graphics("blacklistedExtensions", it)
                } }
                if (isTurnipDriver(s.driverVersion)) {
                    row("renderingMode") { SettingChoice(stringResource(R.string.agvn_ui_library_rendering_mode), s.renderingMode, listOf("None", "Sysmem", "Gmem", "Autotuner Profiled")) { s.applyRenderingMode(it) } }
                }
                row("vulkanVersion") { SettingChoice(stringResource(R.string.agvn_ui_library_vulkan_version), s.vulkanVersion, listOf("1.1", "1.2", "1.3")) { s.vulkanVersion = it; s.graphics("vulkanVersion", it) } }
                row("gpuName") { SettingChoice(stringResource(R.string.agvn_ui_library_gpu_name), s.gpuName, gpuNames) { s.gpuName = it; s.graphics("gpuName", it) } }
                row("maxMemory") { SettingChoice(stringResource(R.string.agvn_ui_library_max_device_memory), s.maxMemory, listOf("0", "512", "1024", "2048", "4096", "8192", "12288", "16384")) {
                    s.maxMemory = it; s.graphics("maxDeviceMemory", it)
                } }
                row("driverPresentMode") { SettingChoice(stringResource(R.string.agvn_ui_library_driver_present_mode), s.graphicsPresentMode, listOf("mailbox", "fifo", "immediate", "relaxed")) {
                    s.graphicsPresentMode = it; s.graphics("presentMode", it)
                } }
                row("syncFrame") { SettingToggle(stringResource(R.string.agvn_ui_library_sync_frame), s.syncFrame) { s.syncFrame = it; s.graphics("syncFrame", if (it) "1" else "0") } }
                row("presentWait") { SettingToggle(stringResource(R.string.agvn_ui_library_disable_present_wait), s.disablePresentWait) { s.disablePresentWait = it; s.graphics("disablePresentWait", if (it) "1" else "0") } }
                row("resourceType") { SettingChoice(stringResource(R.string.agvn_ui_library_resource_type), s.resourceType, listOf("auto", "dmabuf", "ahb", "opaque")) { s.resourceType = it; s.graphics("resourceType", it) } }
                row("bcn") { SettingChoice(stringResource(R.string.agvn_ui_library_bcn_emulation), s.bcn, listOf("none", "partial", "full", "auto")) { s.bcn = it; s.graphics("bcnEmulation", it) } }
                row("bcnType") { SettingChoice(stringResource(R.string.agvn_ui_library_bcn_type), s.bcnType, com.winlator.cmod.agvn.AgvnBcnLayer.TYPES) { s.bcnType = it; s.graphics("bcnEmulationType", it) } }
                row("bcnCache") { SettingToggle(stringResource(R.string.agvn_ui_library_bcn_cache), s.bcnCache) { s.bcnCache = it; s.graphics("bcnEmulationCache", if (it) "1" else "0") } }
            }
        }

        "Tương thích" -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AgvnSettingsCard(view) {
                val shown = wrapperEntries.firstOrNull { StringUtils.parseIdentifier(it).equals(s.wrapper, true) } ?: s.wrapper
                row("wrapper") { SettingChoice("DX Wrapper", shown, wrapperEntries) { s.wrapper = StringUtils.parseIdentifier(it); s.extra("dxwrapper", s.wrapper) } }
                if (s.wrapper.contains("dxvk", true)) {
                    catalog?.let { c ->
                        val dxvkCatalog = filterDxvkForVkd3d(c.dxvk, s.vkd3dVersion)
                        row("dxvk") { SettingInstallChoice(stringResource(R.string.agvn_ui_library_dxvk_version), s.dxvkVersion, dxvkCatalog, s.installing, "DXVK",
                            { v -> installRuntime("DXVK", v) { installed -> s.selectDxvkVersion(installed) } }) { s.selectDxvkVersion(it) } }
                        row("vkd3d") { SettingInstallChoice(stringResource(R.string.agvn_ui_library_vkd3d_version), s.vkd3dVersion, c.vkd3d, s.installing, "VKD3D",
                            { v -> installRuntime("VKD3D", v) { installed ->
                                s.vkd3dVersion = installed
                                s.wrapperValue("vkd3dVersion", installed)
                                if (isVkd3dEnabled(installed) && !isDxvkCompatibleWithVkd3d(s.dxvkVersion)) {
                                    c.dxvk.all.firstOrNull { candidate -> isDxvkCompatibleWithVkd3d(candidate) && candidate in c.dxvk.installed }?.let(s::selectDxvkVersion)
                                }
                            } }) {
                            s.vkd3dVersion = it
                            s.wrapperValue("vkd3dVersion", it)
                            if (isVkd3dEnabled(it) && !isDxvkCompatibleWithVkd3d(s.dxvkVersion)) {
                                c.dxvk.all.firstOrNull { candidate -> isDxvkCompatibleWithVkd3d(candidate) && candidate in c.dxvk.installed }?.let(s::selectDxvkVersion)
                            }
                        } }
                    }
                    row("vkd3dLevel") { SettingChoice(stringResource(R.string.agvn_ui_library_vkd3d_level), s.vkd3dLevel, listOf("12_0", "12_1", "12_2", "11_1", "11_0", "10_1", "10_0", "9_3", "9_2", "9_1")) { s.vkd3dLevel = it; s.wrapperValue("vkd3dLevel", it) } }
                    row("fpsLimit") { SettingText(stringResource(R.string.agvn_ui_library_fps_limit), s.frameRate) { s.frameRate = it.filter(Char::isDigit).take(4); s.wrapperValue("framerate", s.frameRate.ifBlank { "0" }) } }
                    row("frameLatency") { SettingToggle(stringResource(R.string.agvn_ui_library_max_frame_latency), s.maxFrameLatency) { s.maxFrameLatency = it; s.wrapperValue("maxFrameLatency", if (it) "1" else "0") } }
                    val asyncMode = dxvkAsyncMode(s.dxvkVersion)
                    if (asyncMode != DxvkAsyncMode.NONE) {
                        row("async") { SettingToggle("Async", s.async) { s.async = it; s.wrapperValue("async", if (it) "1" else "0") } }
                    }
                    if (asyncMode == DxvkAsyncMode.GPL_ASYNC) {
                        row("asyncCache") { SettingToggle(stringResource(R.string.agvn_ui_library_async_cache), s.asyncCache) { s.asyncCache = it; s.wrapperValue("asyncCache", if (it) "1" else "0") } }
                    }
                    row("ddraw") { DDrawWrapperChoice(s.ddrawWrapper) { s.ddrawWrapper = it; s.wrapperValue("ddrawrapper", it) } }
                } else {
                    row("csmt") { SettingToggle("CSMT", s.csmt) { s.csmt = it; s.wrapperValue("csmt", if (it) "3" else "0") } }
                    row("strictShader") { SettingToggle(stringResource(R.string.agvn_ui_library_strict_shader), s.strictShaderMath) { s.strictShaderMath = it; s.wrapperValue("strict_shader_math", if (it) "1" else "0") } }
                    row("offscreen") { SettingChoice(stringResource(R.string.agvn_ui_library_offscreen_mode), s.offscreenMode, listOf("fbo", "backbuffer")) { s.offscreenMode = it; s.wrapperValue("OffscreenRenderingMode", it) } }
                    row("wineRenderer") { SettingChoice(stringResource(R.string.agvn_ui_library_wine_renderer), s.wineRenderer, listOf("vulkan", "gl")) { s.wineRenderer = it; s.wrapperValue("renderer", it) } }
                    row("videoMemory") { SettingText(stringResource(R.string.agvn_ui_library_video_memory), s.videoMemory) { s.videoMemory = it.filter(Char::isDigit).take(6); s.wrapperValue("videoMemorySize", s.videoMemory) } }
                }
            }
            AgvnSettingsCard(view) {
                if (s.arm64) {
                    row("emulator") { SettingChoice(stringResource(R.string.agvn_ui_library_emulator_32), s.emulator, listOf("FEXCore", "WOWBox64")) {
                        s.emulator = it; s.extra("emulator", if (it == "FEXCore") "FEXCore" else "Box64")
                    } }
                    catalog?.let { c ->
                        row("fexcore") { SettingInstallChoice(stringResource(R.string.agvn_ui_library_fexcore_version), s.fexVersion, c.fex, s.installing, "FEXCore",
                            { v -> installRuntime("FEXCore", v) { installed -> s.fexVersion = installed; s.extra("fexcoreVersion", installed) } }) {
                            s.fexVersion = it; s.extra("fexcoreVersion", it)
                        } }
                    }
                    row("fexcorePreset") { SettingMappedChoice("FEXCore Preset", s.fexPreset, fexPresets) { s.fexPreset = it; s.extra("fexcorePreset", it) } }
                }
                if (!s.arm64 || s.emulator == "WOWBox64") {
                    catalog?.let { c ->
                        val versionCatalog = if (s.arm64) c.wow else c.box
                        val type = if (s.arm64) "WOWBox64" else "Box64"
                        row("box64") { SettingInstallChoice(stringResource(if (s.arm64) R.string.agvn_ui_library_wowbox64_version else R.string.agvn_ui_library_box64_version), s.boxVersion, versionCatalog, s.installing, type,
                            { v -> installRuntime(type, v) { installed -> s.boxVersion = installed; s.extra("box64Version", installed) } }) {
                            s.boxVersion = it; s.extra("box64Version", it)
                        } }
                    }
                    row("box64Preset") { SettingMappedChoice("Box64 Preset", s.boxPreset, boxPresets) { s.boxPreset = it; s.extra("box64Preset", it) } }
                }
            }
        }

        "Điều khiển" -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AgvnSettingsCard(view) {
                row("controls") { SettingMappedChoice(stringResource(R.string.agvn_ui_library_controls_profile), s.controlsProfile, profiles) {
                    s.controlsProfile = it
                    s.shortcut.putExtra(com.winlator.cmod.agvn.AgvnLayouts.EXTRA_AUTO, null)
                    if (it != "0") s.shortcut.putExtra(com.winlator.cmod.agvn.AgvnControlsFork.EXTRA_HIDDEN, null) // AGVN: picked keys show
                    s.extra("controlsProfile", it.ifEmpty { null })
                } } // AGVN: player's choice; "0" = controls off, "" = automatic; Chạy nhẹ games too (AgvnLightPick)
                row("exclusiveInput") { SettingToggle(stringResource(R.string.agvn_ui_library_exclusive_input), s.exclusive) {
                    s.exclusive = it
                    if (!it) { s.xinput = true; s.dinput = true } else if (s.xinput && s.dinput) s.dinput = false
                    s.saveInput()
                } }
                row("xinput") { SettingToggle(stringResource(R.string.agvn_ui_library_enable_xinput), s.xinput, s.exclusive) { s.xinput = it; if (s.exclusive && it && s.dinput) s.dinput = false; s.saveInput() } }
                row("dinput") { SettingToggle(stringResource(R.string.agvn_ui_library_enable_dinput), s.dinput, s.exclusive) { s.dinput = it; if (s.exclusive && it && s.xinput) s.xinput = false; s.saveInput() } }
                row("disableXinput") { SettingToggle(stringResource(R.string.agvn_ui_library_disable_xinput), s.disableXInput) { s.disableXInput = it; s.extra("disableXinput", if (it) "1" else null) } }
                row("relativeMouse") { SettingToggle(stringResource(R.string.agvn_ui_library_relative_mouse), s.relativeMouse) { s.relativeMouse = it; s.extra("enableRelativeMouse", if (it) "1" else null) } }
                row("disableMouse") { SettingToggle(stringResource(R.string.agvn_ui_library_disable_mouse), s.disableMouse) { s.disableMouse = it; s.extra("disableMouse", if (it) "1" else null) } }
                row("simulatedTouch") { SettingToggle(stringResource(R.string.agvn_ui_library_simulated_touch), s.simulatedTouch) { s.simulatedTouch = it; s.extra("simTouchScreen", if (it) "1" else "0") } }
            }
        }

        "Môi trường chạy" -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            EnvironmentVariablesEditor(s.envVars, onChanged = { s.setEnvironment(it) })
            AgvnChangedMark(view, "variables")
        }

        else -> Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val startupEntries = listOf(
                stringResource(R.string.agvn_ui_library_startup_normal),
                stringResource(R.string.agvn_ui_library_startup_essential),
                stringResource(R.string.agvn_ui_library_startup_minimal)
            )
            AgvnSettingsCard(view) {
                row("startup") { SettingChoice(stringResource(R.string.agvn_ui_library_startup_mode), startupEntries[s.startup], startupEntries) {
                    s.startup = startupEntries.indexOf(it).coerceAtLeast(0); s.extra("startupSelection", s.startup.toString())
                } }
            }
            AgvnSettingsCard(view) {
                row("syncCpu") { SettingToggle(stringResource(R.string.agvn_ui_library_sync_cpu), s.syncCpu) { s.syncCpu = it; s.saveCpu() } }
                row("cpu") { CpuSelectorRow(stringResource(R.string.agvn_ui_library_cpu_cores), s.cpu) { index, checked -> s.cpu[index] = checked; s.saveCpu() } }
            }
            AgvnSettingsCard(view) {
                row("sharpness") { SettingChoice(stringResource(R.string.agvn_ui_library_sharpness_effect), s.sharpnessEffect, listOf("None", "CAS", "DLS")) {
                    s.sharpnessEffect = it; s.extra("sharpnessEffect", it)
                } }
                row("sharpnessLevel") { SharpnessSliderV2(stringResource(R.string.agvn_ui_library_sharpness_level), s.sharpnessLevel) {
                    s.sharpnessLevel = it; s.extra("sharpnessLevel", it)
                } }
                row("sharpnessDenoise") { SharpnessSliderV2(stringResource(R.string.agvn_ui_library_sharpness_denoise), s.sharpnessDenoise) {
                    s.sharpnessDenoise = it; s.extra("sharpnessDenoise", it)
                } }
            }
            if (view.shows("arguments")) ExecArgumentsEditorV2(s.execArgs) {
                s.execArgs = it; s.extra("execArgs", it.ifBlank { null })
            }
            AgvnChangedMark(view, "arguments")
            AgvnSettingsCard(view) {
                row("components") { shortcutComponentRowsV2.forEachIndexed { index, (key, label) ->
                    val entries = listOf(stringResource(R.string.agvn_ui_library_component_builtin), stringResource(R.string.agvn_ui_library_component_native))
                    val selected = entries[(s.components[key] ?: 0).coerceIn(0, 1)]
                    SettingChoice(label, selected, entries) {
                        s.components[key] = entries.indexOf(it).coerceAtLeast(0); s.saveComponents()
                    }
                    if (index != shortcutComponentRowsV2.lastIndex) SettingsDivider()
                } }
            }
        }
    }
}

@Composable
private fun SharpnessSliderV2(label: String, value: String, onChanged: (String) -> Unit) {
    val numeric = value.toFloatOrNull()?.coerceIn(0f, 100f) ?: 100f
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth()) {
            Text(label, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(numeric.roundToInt().toString(), fontWeight = FontWeight.SemiBold)
        }
        Slider(
            value = numeric,
            onValueChange = { onChanged(it.roundToInt().coerceIn(0, 100).toString()) },
            valueRange = 0f..100f
        )
    }
}

@Composable
private fun ExecArgumentsEditorV2(value: String, onChanged: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    SettingsCard {
        Row(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = value,
                onValueChange = onChanged,
                label = { Text(stringResource(R.string.agvn_ui_library_exec_args)) },
                modifier = Modifier.weight(1f),
                singleLine = true,
                shape = RoundedCornerShape(10.dp)
            )
            Box {
                TextButton(onClick = { open = true }) { Text("⋮", style = MaterialTheme.typography.headlineSmall) }
                DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                    execArgumentPresetsV2.forEach { arg ->
                        DropdownMenuItem(
                            text = { Text(arg) },
                            onClick = {
                                if (!value.split(' ').contains(arg)) onChanged(listOf(value.trim(), arg).filter(String::isNotBlank).joinToString(" "))
                                open = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutVulkanExtensionsV2(context: Context, driver: String, blacklisted: String, onChanged: (String) -> Unit) {
    val extensions = remember(driver) { runCatching { GPUInformation.enumerateExtensions(driver, context).toList().sorted() }.getOrDefault(emptyList()) }
    if (extensions.isEmpty()) {
        SettingText(stringResource(R.string.agvn_ui_library_vulkan_ext_disabled), blacklisted, 2) { onChanged(it.replace(" ", "")) }
        return
    }
    val disabled = blacklisted.split(',').map(String::trim).filter(String::isNotBlank).toSet()
    val enabledCount = extensions.count { it !in disabled }
    var open by remember { mutableStateOf(false) }
    Surface(onClick = { open = true }, color = Color.Transparent, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp)) {
            Text(stringResource(R.string.agvn_ui_library_vulkan_ext), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(stringResource(R.string.agvn_ui_library_vulkan_ext_count, enabledCount, extensions.size), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
        }
    }
    if (open) {
        val selected = remember(blacklisted, open, extensions) { mutableStateListOf<String>().apply { addAll(extensions.filter { it !in disabled }) } }
        AlertDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = { onChanged(extensions.filterNot { it in selected }.joinToString(",")); open = false }) { Text(stringResource(R.string.agvn_ui_library_done)) }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.cancel)) } },
            title = { Text(stringResource(R.string.agvn_ui_library_vulkan_ext)) },
            text = {
                LazyColumn(Modifier.heightIn(max = 460.dp)) {
                    items(extensions) { extension ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = extension in selected,
                                onCheckedChange = { checked -> if (checked) { if (extension !in selected) selected.add(extension) } else selected.remove(extension) }
                            )
                            Text(extension, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
                        }
                    }
                }
            }
        )
    }
}

private fun loadShortcutGpuNamesV2(context: Context): List<String> {
    val result = linkedSetOf("Device")
    runCatching {
        val data = FileUtils.readString(context, "gpu_cards.json")
        val array = JSONArray(data)
        for (index in 0 until array.length()) {
            val name = array.optJSONObject(index)?.optString("name").orEmpty()
            if (name.isNotBlank()) result.add(name)
        }
    }
    return result.toList()
}

private fun loadShortcutSoundFontsV2(context: Context): List<String> {
    val result = linkedSetOf(context.getString(R.string.agvn_ui_library_off), MidiManager.DEFAULT_SF2_FILE)
    MidiManager.getSoundFontDir(context).listFiles()?.filter { it.isFile }?.sortedBy { it.name.lowercase() }?.forEach { result.add(it.name) }
    return result.toList()
}

private fun parseShortcutComponentsV2(raw: String): Map<String, Int> {
    val result = mutableMapOf<String, Int>()
    raw.split(',').forEach { token ->
        val split = token.indexOf('=')
        if (split > 0) result[token.substring(0, split)] = token.substring(split + 1).toIntOrNull()?.coerceIn(0, 1) ?: 0
    }
    shortcutComponentRowsV2.forEach { (key, _) -> result.putIfAbsent(key, 0) }
    return result
}

/** AGVN: the screen the settings were opened from goes on with the game's card as it is [now]. */
private fun showCardV2(fragment: Fragment, now: Shortcut) {
    when (fragment) {
        is ShortcutsFragment -> fragment.follow(now)
        is GameDetailFragment -> fragment.follow(now)
    }
}

