/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.drawerlayout.widget.DrawerLayout;

import com.winlator.cmod.R;
import com.winlator.cmod.XServerDisplayActivity;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.inputcontrols.Binding;
import com.winlator.cmod.inputcontrols.ControlsProfile;
import com.winlator.cmod.inputcontrols.ExternalController;
import com.winlator.cmod.inputcontrols.GamepadState;
import com.winlator.cmod.widget.InputControlsView;

/**
 * "Tay cầm" of a game Windows runs, in its sidebar under "Rung": the game's gamepad is the one the player's map gives
 * ({@link AgvnPadInput}), and the keys and mouse moves go the way of the on-screen ones. Kept in the game's shortcut.
 */
public final class AgvnWinPad implements AgvnPadInput.Game {
    private final XServerDisplayActivity activity;
    private final InputControlsView view;
    private final Shortcut shortcut;
    private final AgvnPadInput input;

    private AgvnWinPad(XServerDisplayActivity activity) {
        this.activity = activity;
        view = activity.getInputControlsView();
        shortcut = activity.agvnShortcut();
        input = new AgvnPadInput(this, new AgvnLightPrefs(activity.getFilesDir()),
                shortcut != null ? shortcut.getExtra(AgvnPadMap.EXTRA) : null).watch(activity);
        String set = input.map().format();
        if (!set.isEmpty()) AgvnSessionLog.event("Tay cầm do người chơi chỉnh: " + set);
    }

    /** Once the sidebar is set up. */
    public static AgvnWinPad attach(XServerDisplayActivity activity) {
        AgvnWinPad pad = new AgvnWinPad(activity);
        pad.addRow();
        return pad;
    }

    /** A key event, before the game gets it: true when it was a changed gamepad's. */
    public boolean key(KeyEvent event) {
        if (!input.key(event)) return false;
        if (view.agvnPad != null) view.agvnPad.on(event, activity); // the on-screen keys go away for it as for any other
        return true;
    }

    /** As {@link #key}, for a joystick event. */
    public boolean motion(MotionEvent event) {
        return input.motion(event, rest -> false);
    }

    @Override
    public boolean takesPad() {
        return true;
    }

    @Override
    public void pad(int device, GamepadState state) {
        activity.getWinHandler().agvnSendPad(device, state);
    }

    @Override
    public void key(Binding key, boolean down, float tilt) {
        boolean back = key == Binding.MOUSE_MOVE_LEFT || key == Binding.MOUSE_MOVE_UP;
        view.handleInputEvent(key, down, key.isMouseMove() ? back ? -tilt : tilt : 0);
    }

    @Override
    public boolean offers(Binding target) {
        return true;
    }

    @Override
    public ExternalController bound(int device) {
        ControlsProfile profile = view.getProfile();
        ExternalController pad = profile != null ? profile.getController(device) : null;
        return pad != null && pad.getControllerBindingCount() > 0 ? pad : null;
    }

    @Override
    public void keep(String map) {
        if (shortcut == null) return;
        shortcut.putExtra(AgvnPadMap.EXTRA, map.isEmpty() ? null : map);
        shortcut.saveData();
    }

    private void addRow() {
        View after = activity.findViewById(R.id.BTSubVibration);
        if (after == null || !(after.getParent() instanceof ViewGroup)) return;
        float dp = activity.getResources().getDisplayMetrics().density;
        TextView row = new TextView(activity);
        row.setText(R.string.agvn_nc_pad_title);
        row.setTextColor(0xFFFFFFFF);
        row.setTextSize(15);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setBackgroundResource(R.drawable.sidebar_card);
        row.setPadding(Math.round(14 * dp), 0, Math.round(14 * dp), 0);
        row.setFocusable(true);
        row.setOnClickListener(v -> {
            View drawer = activity.findViewById(R.id.DrawerLayout);
            if (drawer instanceof DrawerLayout) ((DrawerLayout) drawer).closeDrawers();
            AgvnPadDialog.show(activity, input);
        });
        ViewGroup parent = (ViewGroup) after.getParent();
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, Math.round(56 * dp));
        lp.topMargin = Math.round(10 * dp);
        parent.addView(row, parent.indexOfChild(after) + 1, lp);
    }
}
