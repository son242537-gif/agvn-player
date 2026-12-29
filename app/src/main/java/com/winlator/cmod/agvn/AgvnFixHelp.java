/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;

import androidx.appcompat.app.AlertDialog;

import com.winlator.cmod.R;

import java.util.List;

/**
 * "?" beside a fix: what it does and what it costs, in a few sentences for a player. The buttons named DXVK, Turnip,
 * LRZ or Esync, and a player who does not know the words had nothing to choose by. Fixes of one kind share a text.
 */
final class AgvnFixHelp {
    private static final float BUTTON_DP = 52;

    private AgvnFixHelp() {}

    /** Pure: the text for fix {@code id}, 0 for one whose own words say it all ("Gửi nhật ký"). */
    static int text(String id) {
        switch (id) {
            case "dxvk-other": case "dxvk-old": case "dxvk-arm64ec": case "dxvk-back": case "dxvk-sarek": case AgvnDxvk3.ID:
                return R.string.agvn_nc_help_dxvk;
            case "wined3d":
                return R.string.agvn_nc_help_wined3d;
            case AgvnDx12.FIX:
                return R.string.agvn_nc_help_vkd3d;
            case AgvnEngineRules.HEAP:
                return R.string.agvn_nc_help_heap;
            case AgvnEngineRules.UNREAL_11:
                return R.string.agvn_nc_help_ue_dx11;
            case AgvnEngineRules.MOVIE:
                return R.string.agvn_nc_help_kirikiri_movie;
            case AgvnDirectDraw.CNC: case AgvnDirectDraw.D7VK:
                return R.string.agvn_nc_help_ddraw;
            case "driver-other":
                return R.string.agvn_nc_help_driver;
            case AgvnDriverFix.ID:
                return R.string.agvn_nc_help_driver_part;
            case "render-sysmem": case "render-gmem": case "render-auto":
                return R.string.agvn_nc_help_drawing;
            case "turnip-nolrz": case "turnip-noubwc": case AgvnTurnipChips.EARLY:
                return R.string.agvn_nc_help_shortcut;
            case AgvnTurnipChips.HINT:
                return R.string.agvn_nc_help_hint;
            case AgvnTurnipChips.FLUSH:
                return R.string.agvn_nc_help_flush;
            case "async-off":
                return R.string.agvn_nc_help_async;
            case "present-sync": case AgvnPresentSync.FIX_NO_WAIT:
                return R.string.agvn_nc_help_present;
            case "bcn-full": case "bcn-astc": case "bcn-cpu": case "memory-opaque": case "memory-ahb":
            case AgvnGpuAlloc.FIX:
                return R.string.agvn_nc_help_pictures;
            case "wrapper-constants": case "wrapper-clip":
                return R.string.agvn_nc_help_mali;
            case "emulator-stable": case "emulator-fast": case AgvnLockFixes.ORDER: case "fex-new":
                return R.string.agvn_nc_help_emulator;
            case AgvnEmulatorNoExec.FIX: case AgvnBox64Spin.FIX:
                return R.string.agvn_nc_help_emulator32;
            case AgvnWineRtp.FIX:
                return R.string.agvn_nc_help_rtp;
            case AgvnSmcFix.OFF: case AgvnSmcFix.FULL:
                return R.string.agvn_nc_help_smc;
            case AgvnLockFixes.ESYNC:
                return R.string.agvn_nc_help_esync;
            case "wine-old": case AgvnWine10Fix.ID: case AgvnWine11Fix.ID:
                return R.string.agvn_nc_help_wine;
            case "quality-down": case "quality-up": case "unity-quality-own":
                return R.string.agvn_nc_help_quality;
            case "mods-off": case AgvnDllProxy.FIX:
                return R.string.agvn_nc_help_mods;
            case "godot-renderer": case "godot-angle": case "godot-undo": case "godot-light-renderer":
            case AgvnRenpyWine.ANGLE: case "unity-gfx-direct":
                return R.string.agvn_nc_help_renderer;
            case "restore-good": case "reset": case AgvnGameTwin.FIX: case AgvnGoodParts.FIX: case AgvnOldEntry.FIX:
            case AgvnProfileUpdate.FIX:
                return R.string.agvn_nc_help_settings;
            case AgvnExe64.FIX: case AgvnExeMain.FIX:
                return R.string.agvn_nc_help_exe;
            case "raw-mouse":
                return R.string.agvn_nc_help_touch;
            case "rgss-light": case "easyrpg-light": case "page-light": case "godot-light": case AgvnRenpyWine.LIGHT:
            case "run-windows":
                return R.string.agvn_nc_help_light;
            case "locale-ja": case "locale-zh":
                return R.string.agvn_nc_help_language;
            case "audio-other": case AgvnDirectAudio.FIX: case AgvnRenpyVolume.FIX:
                return R.string.agvn_nc_help_sound;
            case AgvnMidiFix.FIX:
                return R.string.agvn_nc_help_midi;
            case "runtime-mfc": case "runtime-openal": case "runtime-physx":
                return R.string.agvn_nc_help_runtime;
            case AgvnFontConfig.FIX:
                return R.string.agvn_nc_help_fonts;
            case AgvnVramTold.FIX:
                return R.string.agvn_nc_help_vram;
            case "wincomponent": case "wine-mono": case AgvnMediaFoundation.FIX: case AgvnMlangFix.FIX:
                return R.string.agvn_nc_help_parts;
            case AgvnLargeAddress.FIX: case AgvnUnityGc.FIX:
                return R.string.agvn_nc_help_memory;
            case AgvnLargeAddress.LESS:
                return R.string.agvn_nc_help_address_2gb;
            case "ue-wait":
                return R.string.agvn_nc_help_wait;
            case "rgss-frameskip":
                return R.string.agvn_nc_help_skip;
            default:
                return 0;
        }
    }

    /** {@code button} with "?" at its right, which explains {@code fixes}; the button alone when none needs it. */
    static View beside(Activity a, Button button, List<AgvnFixes.Fix> fixes) {
        StringBuilder all = new StringBuilder();
        for (AgvnFixes.Fix fix : fixes) {
            int text = text(fix.id);
            if (text == 0) continue;
            if (all.length() > 0) all.append("\n\n");
            all.append(fix.label).append('\n').append(a.getString(text));
        }
        if (all.length() == 0) return button;
        LinearLayout row = new LinearLayout(a);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.addView(button, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        Button what = new Button(a);
        what.setText("?");
        what.setContentDescription(a.getString(R.string.agvn_nc_help_button));
        what.setMinWidth(0);
        what.setMinimumWidth(0);
        int width = Math.round(BUTTON_DP * a.getResources().getDisplayMetrics().density);
        what.setOnClickListener(v -> new AlertDialog.Builder(a).setTitle(R.string.agvn_nc_help_button)
                .setMessage(all).setPositiveButton(R.string.agvn_movie_ok, null).show());
        row.addView(what, new LinearLayout.LayoutParams(width, LinearLayout.LayoutParams.WRAP_CONTENT));
        return row;
    }
}
