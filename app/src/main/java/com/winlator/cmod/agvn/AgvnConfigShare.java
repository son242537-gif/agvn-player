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
import com.winlator.cmod.core.FileUtils;
import com.winlator.cmod.inputcontrols.InputControlsManager;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * "Chia sẻ cấu hình": everything a game runs with on this phone, as text for the share sheet. A player whose game runs
 * well can hand the settings to someone with the same phone, or to AGVN for the game's profile, with the GPU they
 * belong to (GameHub shares settings this way: docs/agvn/hoc-tu-app-khac.md, A11). The text holds the game's own
 * settings ({@link AgvnReimport#PLAYER}), what its container gives where the game sets nothing, and the phone's
 * facts ({@link AgvnDeviceReport}). No folder of the phone is in it. Nothing is sent: the player picks where it goes.
 * A key set of the player's own goes with it, as its number says nothing on another phone; the text is then a file, too
 * long for a chat's message. {@link AgvnConfigTake} takes it in again on the friend's phone.
 * {@link #compose} is pure.
 */
public final class AgvnConfigShare {
    private static final String TAG = "AGVN";
    /** What {@link AgvnConfigRead} knows the text by, so none of it is translated. */
    static final String HEAD = "AGVN Player: cấu hình game", GAME = "Game: ", ENGINE = "Engine: ", RUNNER = "Chạy bằng: ",
            GPU = "GPU: ", OWN = "[Cài đặt riêng của game]", KEYS = "[Bộ phím riêng của game]", PHONE = "[Máy]",
            CONTAINER = "[Cài đặt của container, dùng khi game không đặt riêng]";

    private AgvnConfigShare() {}

    /** From the library's menu of a game. The text is made off the UI thread: the GPU's name may need a probe. */
    public static void share(Activity activity, Shortcut shortcut) {
        new Thread(() -> {
            String text;
            File file = null;
            try {
                String keys = keys(activity, shortcut);
                text = text(activity, shortcut, keys);
                if (keys != null) file = file(activity, shortcut.name, text);
            } catch (RuntimeException e) {
                Log.w(TAG, "configuration not put together", e);
                text = null;
            }
            String made = text;
            File whole = file;
            activity.runOnUiThread(() -> send(activity, shortcut.name, made, whole));
        }, "AgvnConfigShare").start();
    }

    /** The key set of the player's own the game has, or null: the app's layouts are on every phone. */
    private static String keys(Context ctx, Shortcut s) {
        String own = AgvnRunMode.isLight(s) ? AgvnWholeMake.ownKeys(new AgvnLightPrefs(ctx.getFilesDir()), s) : null;
        if (own != null) return own;
        int pick = AgvnLightPick.picked(s.getExtra(AgvnLayouts.EXTRA_PROFILE), s.getExtra(AgvnLayouts.EXTRA_AUTO));
        return pick <= 0 || AgvnControlsFork.isReservedId(pick) ? null
                : AgvnKeySets.json(InputControlsManager.getProfilesDir(ctx), pick);
    }

    private static File file(Context ctx, String name, String text) {
        File out = new File(ctx.getCacheDir(), "key-sets/" + AgvnLogFolders.safeName("cau-hinh-" + name) + ".txt"); // res/xml/file_paths
        out.getParentFile().mkdirs();
        return FileUtils.writeString(out, text) ? out : null;
    }

    static String text(Context ctx, Shortcut s, String keys) {
        Map<String, String> extras = AgvnReimport.extras(s.file), game = new LinkedHashMap<>();
        for (String key : AgvnReimport.PLAYER) {
            String value = extras.get(key);
            if (value != null && !value.isEmpty()) game.put(key, value);
        }
        return compose(s.name, extras.get(AgvnGameImporter.EXTRA_ENGINE), extras.get(AgvnHtmlGame.EXTRA_RUNNER), game,
                environment(s.container), keys, AgvnDeviceReport.text(ctx));
    }

    /** What {@code c} gives a game that sets nothing of its own. */
    static Map<String, String> environment(Container c) {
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
        return container;
    }

    /** The text: the game, its own settings, its container's, its key set (null: none of its own), the phone. */
    static String compose(String name, String engine, String runner, Map<String, String> game,
            Map<String, String> container, String keys, String device) {
        StringBuilder sb = new StringBuilder(HEAD).append('\n');
        sb.append(GAME).append(name).append('\n');
        if (engine != null && !engine.isEmpty()) sb.append(ENGINE).append(engine).append('\n');
        sb.append(RUNNER).append(runner == null || runner.isEmpty() ? AgvnHtmlGame.RUNNER_WINE : runner);
        sb.append("\nĐể dùng: trong thư viện AGVN Player, chạm ⋮ ở đúng game này rồi chọn \"Nhận cấu hình\".\n\n").append(OWN).append('\n');
        if (game.isEmpty()) sb.append("(không có: game dùng cài đặt của container)\n");
        for (Map.Entry<String, String> e : game.entrySet()) line(sb, e.getKey(), e.getValue());
        sb.append('\n').append(CONTAINER).append('\n');
        for (Map.Entry<String, String> e : container.entrySet()) {
            if (e.getValue() != null && !e.getValue().isEmpty() && !game.containsKey(e.getKey())) {
                line(sb, e.getKey(), e.getValue());
            }
        }
        if (keys != null) {
            sb.append('\n').append(KEYS).append('\n');
            line(sb, AgvnLayouts.EXTRA_PROFILE, keys);
        }
        return sb.append('\n').append(PHONE).append('\n').append(device == null ? "" : device.trim()).append('\n').toString();
    }

    /** One setting on one line, whatever its value holds. */
    private static void line(StringBuilder sb, String key, String value) {
        sb.append(key).append('=').append(value.replace('\r', ' ').replace('\n', ' ')).append('\n');
    }

    private static void send(Activity activity, String name, String text, File file) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        if (text == null) {
            Toast.makeText(activity, R.string.agvn_ui_library_share_config_failed, Toast.LENGTH_LONG).show();
            return;
        }
        if (file != null) {
            AgvnLogShare.send(activity, file, "text/plain");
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
