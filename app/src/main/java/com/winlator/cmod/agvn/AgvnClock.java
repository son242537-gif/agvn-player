/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.TextClock;

import androidx.drawerlayout.widget.DrawerLayout;

import com.winlator.cmod.R;

/**
 * "Hiện giờ" in the menu of a game, Windows or "Chạy nhẹ": the time at the bottom centre, small and see-through, where
 * neither the keys nor the bar, the HUD and the app's notices are. One switch for every game, off until a player turns it
 * on ({@link AgvnLightPrefs#clock}). It is written as the phone writes it (24 hours or not) and takes no touches.
 */
final class AgvnClock {
    private final Activity activity;
    private final AgvnLightPrefs prefs;
    private TextClock view; // made when first shown

    AgvnClock(Activity activity, AgvnLightPrefs prefs) {
        this.activity = activity;
        this.prefs = prefs;
        if (prefs.clock()) show(true);
    }

    /** The switch in a Windows game's sidebar, and "Khóa chạm" below it. */
    static void attach(Activity activity) {
        AgvnClock clock = new AgvnClock(activity, new AgvnLightPrefs(activity.getFilesDir()));
        CompoundButton row = activity.findViewById(R.id.SWClock);
        View lock = activity.findViewById(R.id.BTItemTouchLock);
        if (row == null || lock == null) return;
        row.setChecked(clock.on());
        row.setOnCheckedChangeListener((v, on) -> clock.set(on));
        lock.setOnClickListener(v -> {
            ((DrawerLayout) activity.findViewById(R.id.DrawerLayout)).closeDrawers();
            AgvnTouchLock.lock(activity);
        });
    }

    boolean on() {
        return view != null && view.getVisibility() == View.VISIBLE;
    }

    void set(boolean on) {
        if (on == on()) return;
        prefs.setClock(on);
        show(on);
    }

    private void show(boolean on) {
        if (view == null && on) {
            float dp = activity.getResources().getDisplayMetrics().density;
            view = new TextClock(activity);
            view.setTextSize(13);
            view.setTextColor(0xD9FFFFFF);
            view.setShadowLayer(3 * dp, 0, 0, Color.BLACK); // read on a white page too
            view.setPadding((int) (6 * dp), 0, (int) (6 * dp), (int) (2 * dp));
            activity.addContentView(view, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL));
        }
        if (view != null) view.setVisibility(on ? View.VISIBLE : View.GONE);
    }
}
