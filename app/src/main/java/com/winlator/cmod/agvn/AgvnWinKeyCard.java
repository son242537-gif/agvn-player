/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.winlator.cmod.R;
import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.inputcontrols.Binding;
import com.winlator.cmod.inputcontrols.ControlElement;
import com.winlator.cmod.inputcontrols.ControlsProfile;
import com.winlator.cmod.widget.InputControlsView;
import com.winlator.cmod.xserver.XKeycode;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * "Bấm gì ở game này" ({@link AgvnKeyCard}) and "Mở cheat" of a Windows game: rows at the top of the menu's "Điều
 * khiển", and the card by itself at the first play, once the game shows its picture and nothing else is over it. In a
 * 3D game whose key set has no W A S D the card offers AGVN's 3D set; the set used before stays in 🗂. The cheat's row
 * and button are there only for a game with the team's cheat ({@link AgvnCheatKey}). UI thread but {@link #find}.
 */
final class AgvnWinKeyCard {
    private static final long POLL_MS = 2000, MENU_CLOSES_MS = 300;

    private final XServerDisplayActivity activity;
    private final AgvnControlsSets sets;
    private final Handler handler = new Handler(Looper.getMainLooper());
    /** "F1" and such; null without the team's cheat. */
    private String cheat;

    private AgvnWinKeyCard(XServerDisplayActivity activity, AgvnControlsSets sets) {
        this.activity = activity;
        this.sets = sets;
    }

    /** Once the sidebar is set up; {@code sets} loads the 3D set as the player's pick. */
    static void attach(XServerDisplayActivity activity, AgvnControlsSets sets) {
        AgvnWinKeyCard card = new AgvnWinKeyCard(activity, sets);
        card.row(activity.getString(R.string.agvn_nc_card_title), () -> card.show(false));
        Shortcut shortcut = activity.agvnShortcut();
        if (shortcut == null) return; // a container's desktop
        String dir = shortcut.getExtra(AgvnGameImporter.EXTRA_GAME_DIR);
        String exe = AgvnExeRedirect.toUnixPath(shortcut.path, shortcut.container);
        new Thread(() -> card.find(dir, exe), "AgvnWinKeyCard").start();
        card.handler.postDelayed(() -> card.poll(shortcut), POLL_MS);
    }

    /** Looks for the team's cheat in the game's folder and beside the exe that runs. */
    private void find(String dir, String exe) {
        String key = AgvnCheatKey.find(dir.isEmpty() ? null : new File(dir),
                exe != null ? AgvnExeRedirect.redirectUnrealBootstrap(new File(exe)).getParentFile() : null);
        if (key != null) activity.runOnUiThread(() -> {
            cheat = key;
            row(activity.getString(R.string.agvn_nc_cheat_open, key), this::pressCheat);
        });
    }

    private void poll(Shortcut shortcut) {
        String mark = shortcut.getExtra(AgvnKeyCard.EXTRA);
        if (mark.isEmpty() || activity.isFinishing() || activity.isDestroyed()) return;
        boolean held = held();
        if (AgvnKeyCard.due(mark, AgvnSessionTrack.bigWindowSeen(), held) && !busy()) {
            show(true);
            shortcut.putExtra(AgvnKeyCard.EXTRA, AgvnKeyCard.after(held));
            shortcut.saveData();
        }
        handler.postDelayed(() -> poll(shortcut), POLL_MS);
    }

    /** Something is over the game: a warning, the menu, the keys' editor, the pause cover. */
    private boolean busy() {
        DrawerLayout drawer = activity.findViewById(R.id.DrawerLayout);
        InputControlsView view = activity.getInputControlsView();
        return AgvnWarningBar.isUp(activity) || AgvnGamePause.isPaused() || view != null && view.isEditMode()
                || drawer != null && drawer.isDrawerVisible(GravityCompat.START);
    }

    private boolean held() {
        return activity.getXServer().agvnMouseLook.locked();
    }

    private void show(boolean byItself) {
        InputControlsView view = activity.getInputControlsView();
        boolean on = view != null && view.getVisibility() == View.VISIBLE && !view.agvnPadPlays();
        ControlsProfile set = on ? view.getProfile() : null;
        List<AgvnKeyCard.Key> keys = set != null && view.isShowTouchscreenControls() ? keys(set) : new ArrayList<>();
        Shortcut shortcut = activity.agvnShortcut();
        String engine = shortcut != null ? shortcut.getExtra(AgvnGameImporter.EXTRA_ENGINE) : "";
        String kind = set != null ? AgvnLayouts.kindForId(set.id) : null;
        if (kind == null && shortcut != null) // a set of the player's own: the game's kind
            kind = AgvnLayouts.launchKind(shortcut.getExtra(AgvnLayouts.EXTRA_KIND), engine, null, null);
        boolean held = held(); // the left half walks only while the keys' view takes the touches (AgvnWalkTouch)
        int[] touches = AgvnKeyCard.touches(held, set != null && activity.getXServer().agvnLook.settings().walk);
        List<AgvnWarningBar.Choice> choices = new ArrayList<>();
        if (cheat != null)
            choices.add(new AgvnWarningBar.Choice(activity.getString(R.string.agvn_nc_cheat_open, cheat), this::pressCheat));
        boolean made3d = engine.equals(GameExeResolver.Engine.UNITY.name()) || engine.equals(GameExeResolver.Engine.UNREAL.name());
        if (!keys.isEmpty() && !AgvnKeyCard.walks(keys) && (held || made3d))
            choices.add(new AgvnWarningBar.Choice(activity.getString(R.string.agvn_nc_card_3d,
                    activity.getString(R.string.agvn_controls_action)), () -> sets.load(AgvnLayouts.idFor(AgvnLayouts.ACTION), null)));
        AgvnKeyCard.show(activity, byItself, AgvnKeyCard.text(activity, touches, AgvnKeyCard.lines(keys, kind, cheat)), choices);
    }

    private static List<AgvnKeyCard.Key> keys(ControlsProfile set) {
        List<AgvnKeyCard.Key> keys = new ArrayList<>();
        for (ControlElement e : set.getElements()) {
            boolean button = e.getType() == ControlElement.Type.BUTTON;
            if (!button && e.getType() != ControlElement.Type.D_PAD && e.getType() != ControlElement.Type.STICK) continue;
            AgvnKeyCard.Key key = new AgvnKeyCard.Key(!button, e.getText());
            for (int i = 0; i < e.getBindingCount(); i++) key.add(e.getBindingAt(i));
            keys.add(key);
        }
        return keys;
    }

    /** The cheat's key, pressed and let go; the game sees it for a few frames (AgvnInputHold). */
    private void pressCheat() {
        XKeycode key = Binding.valueOf("KEY_" + cheat).keycode;
        AgvnSessionLog.event("Mở cheat: gửi phím " + cheat + " vào game");
        activity.getXServer().injectKeyPress(key);
        activity.getXServer().injectKeyRelease(key);
    }

    /** A row above the panel's key set; a tap closes the menu, then does {@code action}. */
    private void row(String label, Runnable action) {
        View before = activity.findViewById(R.id.LLSidebarInputControls);
        if (before == null || !(before.getParent() instanceof ViewGroup)) return;
        float dp = activity.getResources().getDisplayMetrics().density;
        TextView row = new TextView(activity);
        row.setText(label);
        row.setTextColor(0xFFFFFFFF);
        row.setTextSize(15);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundResource(R.drawable.sidebar_card);
        row.setPadding(Math.round(14 * dp), 0, Math.round(14 * dp), 0);
        row.setMinHeight(Math.round(56 * dp));
        row.setFocusable(true);
        row.setOnClickListener(v -> {
            DrawerLayout drawer = activity.findViewById(R.id.DrawerLayout);
            if (drawer != null) drawer.closeDrawers();
            handler.postDelayed(action, MENU_CLOSES_MS);
        });
        LinearLayout.LayoutParams lp =
                new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Math.round(10 * dp);
        ViewGroup parent = (ViewGroup) before.getParent();
        parent.addView(row, parent.indexOfChild(before), lp);
    }
}
