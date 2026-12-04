/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.widget.Toast;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.Shortcut;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * "Chia sẻ cấu hình": everything a game runs with on this phone, as text for the share sheet. A player whose game runs
 * well can hand the settings to someone with the same phone, or to AGVN for the game's profile, with the GPU they
 * belong to (GameHub shares settings this way: docs/agvn/hoc-tu-app-khac.md, A11). The text holds the game's own
 * settings ({@link AgvnReimport#PLAYER}), what its container gives where the game sets nothing, and the phone's
 * facts ({@link AgvnDeviceReport}). No folder of the phone is in it. Nothing is sent: the player picks where it goes.
 * {@link #compose} is pure.
 */
public final class AgvnConfigShare {
    private static final String TAG = "AGVN";

    private AgvnConfigShare() {}

    /** From the library's menu of a game. The text is made off the UI thread: the GPU's name may need a probe. */
    public static void share(Activity activity, Shortcut shortcut) {
        new Thread(() -> {
            String text;
            try {
                text = text(activity, shortcut);
            } catch (RuntimeException e) {
                Log.w(TAG, "configuration not put together", e);
                text = null;
            }
            String made = text;
            activity.runOnUiThread(() -> send(activity, shortcut.name, made));
        }, "AgvnConfigShare").start();
    }

    static String text(Context ctx, Shortcut s) {
        Map<String, String> extras = AgvnReimport.extras(s.file), game = new LinkedHashMap<>();
        for (String key : AgvnReimport.PLAYER) {
            String value = extras.get(key);
            if (value != null && !value.isEmpty()) game.put(key, value);
        }
        Container c = s.container;
        Map<String, String> container = new LinkedHashMap<>();
        container.put("wineVersion", c.getWineVersion());
        container.put("screenSize", c.getScreenSize());
        container.put("graphicsDriver", c.getGraphicsDriver());
        container.put("graphicsDriverConfig", c.getGraphicsDriverConfig());
        container.put("dxwrapper", c.getDXWrapper());
        container.put("dxwrapperConfig", c.getDXWrapperConfig());
        container.put("audioDriver", c.getAudioDriver());
        container.put("emulator", c.getEmulator());
        container.put("box64Version", c.getBox64Version());
        container.put("box64Preset", c.getBox64Preset());
        container.put("fexcoreVersion", c.getFEXCoreVersion());
        container.put("fexcorePreset", c.getFEXCorePreset());
        container.put("wincomponents", c.getWinComponents());
        container.put("envVars", c.getEnvVars());
        return compose(s.name, extras.get(AgvnGameImporter.EXTRA_ENGINE), extras.get(AgvnHtmlGame.EXTRA_RUNNER), game,
                container, AgvnDeviceReport.text(ctx));
    }

    /** The text: the game, its own settings, its container's, the phone. */
    static String compose(String name, String engine, String runner, Map<String, String> game,
            Map<String, String> container, String device) {
        StringBuilder sb = new StringBuilder("AGVN Player: cấu hình game\n");
        sb.append("Game: ").append(name).append('\n');
        if (engine != null && !engine.isEmpty()) sb.append("Engine: ").append(engine).append('\n');
        sb.append("Chạy bằng: ").append(runner == null || runner.isEmpty() ? AgvnHtmlGame.RUNNER_WINE : runner);
        sb.append("\n\n[Cài đặt riêng của game]\n");
        if (game.isEmpty()) sb.append("(không có: game dùng cài đặt của container)\n");
        for (Map.Entry<String, String> e : game.entrySet()) line(sb, e.getKey(), e.getValue());
        sb.append("\n[Cài đặt của container, dùng khi game không đặt riêng]\n");
        for (Map.Entry<String, String> e : container.entrySet()) {
            if (e.getValue() != null && !e.getValue().isEmpty() && !game.containsKey(e.getKey())) {
                line(sb, e.getKey(), e.getValue());
            }
        }
        return sb.append("\n[Máy]\n").append(device == null ? "" : device.trim()).append('\n').toString();
    }

    /** One setting on one line, whatever its value holds. */
    private static void line(StringBuilder sb, String key, String value) {
        sb.append(key).append('=').append(value.replace('\r', ' ').replace('\n', ' ')).append('\n');
    }

    private static void send(Activity activity, String name, String text) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        if (text == null) {
            Toast.makeText(activity, R.string.agvn_ui_library_share_config_failed, Toast.LENGTH_LONG).show();
            return;
        }
        try {
            String title = activity.getString(R.string.agvn_ui_library_share_config);
            Intent intent = new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                    .putExtra(Intent.EXTRA_SUBJECT, title + ": " + name);
            activity.startActivity(Intent.createChooser(intent, title));
        } catch (RuntimeException e) {
            Log.w(TAG, "share sheet not opened", e);
        }
    }
}
