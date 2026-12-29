/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.pm.ActivityInfo;
import android.view.DisplayCutout;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;

import com.winlator.cmod.R;
import com.winlator.cmod.core.AppUtils;

import java.util.function.Consumer;

/**
 * "Xoay dọc" in the menu of a "Chạy nhẹ" game, for each game by itself and off until the player turns it on: the phone held
 * upright, the picture at the top and the keys below it, to read a story with one hand. The game gets a window as wide as
 * the screen and as high as its own picture needs, below the camera hole: in one as high as the phone a PC's page lays
 * itself out for a phone, or asks to turn it. An upright screen has a key set of its own, kept beside the one for the wide
 * screen. Until the player changes it, it is that one, each key as large and as far from its side and the keys around it
 * ({@link #turn}); 🗂 has sets for the wide screen only and is not there meanwhile. UI thread; the static methods are pure
 * Java.
 */
final class AgvnUpright {
    /** Before the game's name in its settings: the keys for an upright screen ({@link AgvnLightPrefs#layout}). */
    static final String KEYS = "upright.";
    /** Width by height of a PC's screen: the picture's too, until the page says its own. */
    private static final float WIDE = 16 / 9f;
    /** Longer phones than 20:9 keep the keys of one: the arrows would meet the buttons beside them. */
    private static final float MOST = 2.2f;
    /** The page is asked for its picture this often, this many ms apart: there is none while it loads. */
    private static final int ASKS = 60, APART = 2000;
    /** What the screen is asked for. While it is PORTRAIT, SDL (Ren'Py, RPG Maker) waits for a window higher than wide. */
    static final int ORIENTATION = ActivityInfo.SCREEN_ORIENTATION_USER_PORTRAIT;
    /** The choice is kept once the game has played on for this many ms: one that ends as it turns starts wide again. */
    private static final int STANDS = 10_000;

    private final AgvnLightTools tools;
    private final ViewGroup content;
    private final Runnable fit = this::fit, ask = this::ask, keep = this::keep;
    /** The player turned it on; the screen is upright, and the keys are the ones for it. */
    private boolean on, now;
    /** Width by height of the upright screen, and of the game's picture (0: not known). */
    private float screen, picture;
    /** The keys for the wide screen meanwhile. */
    private String wide;
    private int asked, top;

    AgvnUpright(AgvnLightTools tools) {
        this.tools = tools;
        content = tools.activity.findViewById(android.R.id.content);
        Consumer<AgvnLightLayout> added = tools.layout.extra;
        tools.layout.extra = keys -> { // "Mặc định" of the key editor
            added.accept(keys);
            if (now) for (AgvnLightLayout.Element key : keys.elements) turn(key, screen);
        };
        content.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (on || now) content.post(fit);
        });
        on = tools.prefs.upright(tools.game);
        if (on) hold();
    }

    boolean on() {
        return on;
    }

    boolean now() {
        return now;
    }

    /** Where the window's part for the game's picture begins. */
    int top() {
        return top;
    }

    void set(boolean on) {
        this.on = on;
        hold();
        if (on) AppUtils.showToast(tools.activity, R.string.agvn_nc_upright_on);
    }

    private void hold() {
        tools.prefs.setUpright(tools.game, false);
        tools.activity.setRequestedOrientation(on ? ORIENTATION : ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
        content.removeCallbacks(keep);
        content.postDelayed(keep, STANDS);
    }

    /** The game plays on, or is left as it should be: it starts like this the next time. */
    void keep() {
        if (on) tools.prefs.setUpright(tools.game, true);
    }

    /** The screen may have another shape now, or the picture. */
    private void fit() {
        WindowInsets insets = content.getRootWindowInsets();
        DisplayCutout hole = insets != null ? insets.getDisplayCutout() : null;
        int above = hole != null ? hole.getSafeInsetTop() : 0, w = content.getWidth(), h = content.getHeight() - above;
        if (w == 0) return;
        if (now != (on && h > w)) turned((float) w / h); // some tablets keep a game wide, whatever it asks for
        content.setPadding(0, now ? above : 0, 0, 0);
        View game = AgvnShot.game(content);
        if (game == null) return;
        int[] place = now ? place(w, h, picture) : new int[]{0, ViewGroup.LayoutParams.MATCH_PARENT};
        top = now ? above + place[0] : 0;
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) game.getLayoutParams();
        if (lp.topMargin == place[0] && lp.height == place[1]) return;
        lp.topMargin = place[0];
        lp.height = place[1];
        game.setLayoutParams(lp);
    }

    private void turned(float screen) {
        this.screen = screen;
        now = !now;
        tools.keys.releaseAll();
        AgvnLightLayout keys = tools.layout;
        if (now) {
            wide = keys.toJson();
            if (!keys.load(tools.prefs.layout(KEYS + tools.game)))
                for (AgvnLightLayout.Element key : keys.elements) turn(key, screen);
            asked = 0;
            ask();
        } else {
            keys.load(wide);
        }
        tools.keys.select(-1);
        tools.bar.update(tools.keysShown());
    }

    private void ask() {
        content.removeCallbacks(ask);
        if (!now || picture > 0 || asked++ >= ASKS || tools.activity.isFinishing()) return;
        tools.host.askPicture(shape -> {
            picture = shape;
            fit();
        });
        content.postDelayed(ask, APART);
    }

    /** {the space above the game's picture, its height} on an upright screen, in the middle of what the keys leave free. */
    static int[] place(int w, int h, float picture) {
        float free = h * (1 - share((float) w / h));
        int height = Math.round(Math.min(free, w / (picture > 0 ? picture : WIDE)));
        return new int[]{Math.round((free - height) / 2), height};
    }

    /** {@code key} of the wide screen's set, for the same phone held upright. */
    static void turn(AgvnLightLayout.Element key, float screen) {
        float grow = grow(screen); // those of the middle, which an upright screen has no room for, stay at its middle
        key.x = key.x < 0.5f ? Math.min(0.5f, key.x * grow) : Math.max(0.5f, 1 - (1 - key.x) * grow);
        key.y = 1 - (1 - key.y) * share(screen);
        size(key, screen);
    }

    /** {@code key} as large as on the wide screen: sizes go by the screen's width. */
    static void size(AgvnLightLayout.Element key, float screen) {
        key.scale = AgvnLightLayout.clamp(key.scale * grow(screen), AgvnLightLayout.MIN_SCALE, AgvnLightLayout.MAX_SCALE);
    }

    /** A key the player adds, while the screen is upright. */
    void size(AgvnLightLayout.Element key) {
        if (now) size(key, screen);
    }

    private static float grow(float screen) {
        return Math.min(MOST, 1 / screen);
    }

    /** The keys' share of the height, at the bottom: as much as they have on the wide screen, or what 4:3 leaves (a tablet). */
    private static float share(float screen) {
        return Math.min(screen, 1 - 0.75f * screen);
    }
}
