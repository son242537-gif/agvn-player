/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import com.winlator.cmod.R;
import com.winlator.cmod.core.AppUtils;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.util.function.Consumer;

/**
 * The toolkit of a "Chạy nhẹ" game, as Windows games have it: the on-screen keys of the game type
 * ({@link AgvnLightKeys}), the ⌨ ✎ 👁 ☰ bar at the top ({@link AgvnLightBar}), the menu Back opens
 * ({@link AgvnLightMenu}), moving, changing, adding and deleting keys ({@link AgvnLightEditor}) and the HUD
 * ({@link AgvnLightHud}). Each game can have a key set of its own ({@link AgvnLightPrefs#layout}), edited from the
 * bar's ✎. [🗂] loads and saves key sets ({@link AgvnLightSets}), [⇄] puts keys to read with at the other side.
 * The runner (Ren'Py, RPG Maker XP/VX/VX Ace, Godot, HTML) is the {@link Host}. All calls on the UI thread.
 */
public final class AgvnLightTools implements AgvnPadPlay.Keys {
    /** What the toolkit asks of the game's runner. */
    interface Host {
        /** An on-screen key's binding (KEY_..., MOUSE_..., as in the .icp) pressed or released. */
        void binding(String binding, boolean down);

        void openGameMenu();

        /** A row of the menu for the settings the game's engine has ({@link #openSettings}); 0 for none. */
        default int settingsLabel() {
            return 0;
        }

        default void openSettings() {}

        void showKeyboard();

        void quit();

        /** A bar of the app's ends the game, and not the player's own "Thoát". */
        default void leave() {
            quit();
        }

        /** True when the engine itself asks the player before it quits, so the menu does not. */
        default boolean asksToQuit() {
            return false;
        }

        /** "Chạy bằng Windows", or null for a game without a Windows version. */
        Runnable windows();

        /** "Nạp lại game": asks, then starts the game anew where it is; null for a runner that cannot. */
        default Runnable reload() {
            return null;
        }

        /** Frames per second the game draws now; -1 when it cannot be measured, or nothing moves in a Ren'Py game. */
        int fps();

        /** The game's own memory in MB; -1 when it cannot be measured (an HTML game runs in WebView's process). */
        long gameMb();

        /** The runner: AgvnHtmlGame.RUNNER_RENPY, RUNNER_RGSS, RUNNER_GODOT or RUNNER_HTML. */
        String runner();

        /** The frames per second the game is made for; -1 when it has none (Ren'Py draws only when something moves). */
        int targetFps();

        /** Keys the game needs beyond its key set, added while it has no key set of its own. */
        default void addKeys(AgvnLightLayout layout) {}

        /** True for a runner that can run its game faster ({@link AgvnFastForward}). */
        default boolean canFastForward() {
            return false;
        }

        /** The speeds of "Tua nhanh" the runner has, {@link AgvnFastForward#SPEED} among them. */
        default int[] fastSpeeds() {
            return AgvnFastForward.SPEEDS;
        }

        /** "Tua nhanh": the game runs {@code speed} times as fast from now on; 1 is its own speed. */
        default void fastForward(int speed) {}

        /** True for a runner that can draw its game 30 times a second at its full speed ({@link AgvnLightCool}). */
        default boolean canCool() {
            return false;
        }

        /** "30 FPS, mát máy" on or off; {@code can} hears whether this game keeps its speed with it. */
        default void cool(boolean on, java.util.function.Consumer<Boolean> can) {}

        /** True for an engine that saves, loads and goes on by itself at a key ({@link AgvnReadingKeys}). */
        default boolean canRead() {
            return false;
        }

        /** One of those keys was tapped; {@link AgvnReadingKeys#said} takes the answer. */
        default void read(String key) {}

        /** "Lưu nhanh", or "Tải nhanh" for {@code load}; null for an engine without a safe way of its own. */
        default Runnable quick(boolean load) {
            return null;
        }

        /**
         * True for an engine that can wait without stopping, and does while the player is in the menu or changes the
         * keys ({@link AgvnLightTools#waiting}). The others would have to stop as when the app is left, which costs
         * some phones the picture or the sound.
         */
        default boolean canPause() {
            return false;
        }

        /** The game stands still from now on, or goes on. Also told what already is. */
        default void pause(boolean on) {}

        /** True for a game that may walk aslant with two arrows down at once; RPG Maker walks in four directions. */
        default boolean eightWay() {
            return false;
        }

        /**
         * True for a game whose two fingers can be a mouse's wheel and right button, as in a Windows game ("Hai ngón như
         * chuột"). RPG Maker's games have a use of their own for them: they cancel.
         */
        default boolean canWheel() {
            return false;
        }

        /** {@link AgvnZoomView.Mouse#at}. */
        default void mouse(int action, float x, float y) {}

        /** True for a runner whose game can be played on an upright phone ({@link AgvnUpright}). */
        default boolean canTurn() {
            return false;
        }

        /** True for a runner whose game goes on in Android's small window ({@link AgvnSmallWindow}). */
        default boolean canFloat() {
            return false;
        }

        /** True for a runner whose picture can go to another screen while the game runs ({@link AgvnTvScreen}). */
        default boolean canTv() {
            return false;
        }

        /** Tells how wide the game's picture is for its height; 0 while it has none, or none with a shape of its own. */
        default void askPicture(Consumer<Float> told) {}
    }

    final Activity activity;
    final Host host;
    final String gameName;
    private final File gameDir;
    /** The game's folder (or name): its own key set and hidden keys are kept under it. */
    final String game;
    final AgvnLightPrefs prefs;
    /** The key profile picked for the game in its settings or loaded with [🗂], which its keys start from. */
    AgvnLightPick pick;
    final AgvnLightLayout layout;
    final AgvnLightKeys keys;
    /** "Tự ẩn phím ảo khi không chạm". */
    final AgvnKeysFade fade;
    /** "Tua nhanh"; null for a runner without it. */
    final AgvnFastKey fast;
    /** "30 FPS, mát máy"; null for a runner without it. */
    final AgvnLightCool cool;
    /** "Lưu", "Tải" and "Tự chạy"; null for a runner without them. */
    final AgvnReadingKeys reading;
    /** Takes the keys off the screen while a gamepad plays. */
    final AgvnPadPlay pad;
    /** "Tay cầm". */
    final AgvnPadInput padInput;
    private final AgvnLightHud hud;
    /** "Hiện giờ". */
    final AgvnClock clock;
    final AgvnLightBar bar;
    private final AgvnLightMenu menu;
    final AgvnLightSlow slow;
    /** Heat and free RAM. */
    private final AgvnLightGuards guards;
    private final AgvnTouchSplit split;
    /** "Phóng to bằng hai ngón". */
    final AgvnZoomView zoom;
    /** "Xoay dọc"; null for a runner without it. */
    final AgvnUpright upright;
    /** "Khung đọc". */
    final AgvnReadFrame frame;
    /** "Đưa hình ra TV"; null for a runner without it. */
    final AgvnTvScreen tv;
    private final AgvnLightEditor editor = new AgvnLightEditor(this);
    private final AgvnLightSets sets = new AgvnLightSets(this);

    private AgvnLightTools(Activity activity, String kind, String gameName, File gameDir, Host host) {
        this.activity = activity;
        this.host = host;
        this.gameName = gameName != null ? gameName : "";
        this.gameDir = gameDir;
        game = gameDir != null ? gameDir.getAbsolutePath() : this.gameName;
        prefs = new AgvnLightPrefs(activity.getFilesDir());
        pick = AgvnLightPick.of(activity);
        String json = pick.json != null ? pick.json : FileUtils.readString(activity, AgvnLayouts.assetFor(kind));
        layout = AgvnLightLayout.parse(kind, json != null ? json : "{}", host.runner());
        boolean made = prefs.layoutBase(game) == pick.id && AgvnLightPick.ownIsNewest(prefs.layoutAt(game), pick.editedMs);
        boolean own = made && layout.load(prefs.layout(game)); // made from this pick, which was not saved again since
        if (own && !layout.toJson().equals(prefs.layout(game))) prefs.setLayout(game, layout.toJson(), pick.id); // of 0.1.148: "Giữ" too
        if (!made && pick.id != AgvnLightPick.OFF) AgvnLightSets.keep(activity, prefs, game, this.gameName); // not lost
        if (!own && pick.json == null) layout.apply(prefs.positions(kind)); // else the places of AGVN 0.1.6-0.1.8
        if (!own) host.addKeys(layout); // an HTML game's right mouse button
        fast = host.canFastForward() ? new AgvnFastKey(this) : null;
        if (fast != null && pick.id != AgvnLightPick.OFF) { // "Tua nhanh" (AgvnFastForward)
            boolean offered = prefs.fastOffered(game);
            if (AgvnFastForward.adds(own, offered)
                    && AgvnFastForward.add(layout, activity.getString(R.string.agvn_light_fast_forward)) && own) {
                prefs.setLayout(game, layout.toJson(), prefs.layoutBase(game)); // the player's own keys, with this one
            }
            if (!offered) prefs.setFastOffered(game);
        }
        reading = host.canRead() ? new AgvnReadingKeys(this) : null;
        if (reading != null && pick.id != AgvnLightPick.OFF) reading.start(own);
        layout.extra = set -> { // "Mặc định", and a set loaded with [🗂]: as the game's next start has them
            host.addKeys(set);
            if (fast != null) AgvnFastForward.add(set, activity.getString(R.string.agvn_light_fast_forward));
            if (reading != null) reading.add(set);
        };
        if (pick.id != prefs.lastPick(game)) prefs.picked(game, pick.id);
        keys = new AgvnLightKeys(activity, layout, (binding, down) -> {
            if (AgvnFastForward.BINDING.equals(binding)) {
                if (fast != null) fast.key(down);
            } else if (AgvnReadingKeys.is(binding)) {
                if (down && reading != null) host.read(binding);
            } else {
                host.binding(binding, down);
            }
        });
        keys.eightWay = host.eightWay();
        keys.vibrates = AgvnKeyVibration.on(activity, prefs);
        keys.setAlpha(prefs.opacity());
        keys.setVisibility(pick.id == AgvnLightPick.OFF || prefs.keysHidden(game) ? View.GONE : View.VISIBLE);
        activity.addContentView(keys, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        fade = new AgvnKeysFade(keys, prefs::opacity, editor::active, prefs.fade());
        split = new AgvnTouchSplit(keys, layout);
        zoom = new AgvnZoomView(activity, true, this::waiting);
        frame = new AgvnReadFrame(this);
        if (host.canWheel() && prefs.wheel(game)) zoom.mouse = host::mouse;
        hud = new AgvnLightHud(activity, host);
        hud.movable(prefs, zoom::on);
        clock = new AgvnClock(activity, prefs);
        bar = new AgvnLightBar(this);
        cool = host.canCool() ? new AgvnLightCool(this) : null;
        tv = host.canTv() ? new AgvnTvScreen(this) : null;
        menu = new AgvnLightMenu(this, this.gameName);
        if (prefs.hud()) hud.start();
        bar.update(keysShown());
        upright = host.canTurn() ? new AgvnUpright(this) : null;
        pad = new AgvnPadPlay(this, prefs.padKeys(game));
        pad.watch(activity, true);
        padInput = AgvnLightPad.attach(this);
        slow = new AgvnLightSlow(activity, host, keys::gameFps); // "Tự sửa lỗi": a game slow for a minute says why
        slow.start();
        guards = new AgvnLightGuards(this);
        guards.start();
        // an engine that waits goes on by itself once a dialog or another app's window gives the focus back
        keys.getViewTreeObserver().addOnWindowFocusChangeListener(focused -> {
            if (focused) host.pause(waiting());
        });
    }

    /** Puts the toolkit on the game screen: {@code kind} is the game type of {@link AgvnLayouts} (VN or RPG). */
    static AgvnLightTools attach(Activity activity, String kind, String gameName, File gameDir, Host host) {
        AgvnPowerSave.warn(activity);
        return new AgvnLightTools(activity, kind, gameName, gameDir, host);
    }

    /** A touch of the game's screen: each finger to the keys or to the game, as it landed ({@link AgvnTouchSplit}). */
    boolean dispatchTouch(MotionEvent event, AgvnTouchSplit.Rest rest) {
        AgvnMemoryWatch.touched();
        if (AgvnTouchLock.on(activity)) return rest.dispatch(event); // all to its cover, none to the keys
        if (!editor.active()) fade.on(event);
        return split.dispatch(event, e -> zoom.dispatch(e, rest::dispatch), keysShown() && !editor.active(), fade.woke());
    }

    /** A key event of the game's screen: true when it was a gamepad's, and is dealt with. */
    boolean dispatchKey(KeyEvent event) {
        pad.on(event, activity); // a gamepad's first button takes the on-screen keys away
        return padInput.key(event);
    }

    /**
     * Back: says how to unlock a locked screen, ends editing, else closes the menu or the list of "Khung đọc", else opens
     * the menu. Always handled.
     */
    boolean onBack() {
        if (AgvnTouchLock.back(activity)) return true;
        if (editor.active()) editor.finish();
        else if (menu.isOpen()) menu.close();
        else if (!frame.back()) openMenu();
        return true;
    }

    /** The game goes to the background: no key stays held or locked, the HUD stops. */
    void onPause() {
        keys.releaseAll();
        if (fast != null) fast.stop();
        hud.stop();
        slow.stop();
        guards.stop();
        pad.watch(activity, false);
        if (upright != null) upright.keep();
        frame.onPause();
        if (activity.isFinishing()) AgvnLightSession.ended(activity); // before the library comes back and reads it
    }

    void onResume() {
        if (prefs.hud()) hud.start();
        slow.start();
        guards.start();
        pad.watch(activity, true);
    }

    void openMenu() {
        if (editor.active()) editor.finish();
        keys.releaseAll(); // also the ones a tap left down ("Giữ")
        bar.suspend();
        menu.open(keysShown(), prefs.opacity(), prefs.hud());
        host.pause(true);
    }

    /** The menu closed (by a choice, Back or a tap beside it). */
    void menuClosed() {
        host.pause(false);
        bar.reveal();
    }

    /** The player is in the menu or changes the keys, and cannot play. */
    boolean waiting() {
        return menu.isOpen() || editor.active();
    }

    /** "Hai ngón như chuột", in this game. */
    void setWheel(boolean on) {
        prefs.setWheel(game, on);
        zoom.mouse = on ? host::mouse : null;
        if (on) AppUtils.showToast(activity, R.string.agvn_nc_wheel_on);
    }

    boolean keysShown() {
        return keys.getVisibility() == View.VISIBLE;
    }

    void setKeysShown(boolean shown) {
        if (!shown) keys.releaseAll();
        keys.setVisibility(shown ? View.VISIBLE : View.GONE);
        fade.show();
        prefs.setKeysHidden(game, !shown);
        pad.picked(shown);
        bar.update(shown);
    }

    @Override
    public boolean shown() {
        return keysShown() && !editor.active();
    }

    @Override
    public void away(boolean away, int device) {
        if (away) keys.releaseAll();
        keys.setVisibility(away ? View.GONE : View.VISIBLE);
        fade.show();
        bar.update(!away);
        if (away && !menu.isOpen()) bar.reveal(); // the player is told of [👁]
    }

    @Override
    public void keep(boolean keep) {
        prefs.setPadKeys(game, keep);
    }

    void toggleKeys() {
        setKeysShown(!keysShown());
        AppUtils.showToast(activity, keysShown() ? R.string.agvn_controls_shown : R.string.agvn_controls_hidden);
    }

    /** [⇄]: the reading keys at the other side of the screen, from now on in this game. */
    void flip() {
        keys.releaseAll();
        AgvnReadingKeys.flip(layout);
        keepKeys();
    }

    /** The keys on the screen, as the player arranged them, are the game's own from now on. */
    void keepKeys() {
        prefs.setLayout(isUpright() ? AgvnUpright.KEYS + game : game, layout.toJson(), pick.id);
    }

    /** The screen is upright, and the keys are the ones for it. */
    boolean isUpright() {
        return upright != null && upright.now();
    }

    void setOpacity(float opacity) {
        prefs.setOpacity(opacity);
        keys.setAlpha(prefs.opacity());
    }

    void setVibrates(boolean on) {
        prefs.setVibrates(on);
        keys.vibrates = on;
    }

    void setFade(boolean on) {
        prefs.setFade(on);
        fade.set(on);
    }

    void setHud(boolean on) {
        prefs.setHud(on);
        if (on) hud.start();
        else hud.stop();
    }

    void sendLogs() {
        AgvnLogShare.share(activity, gameName, gameDir);
    }

    /** "Sửa phím": the keys can be moved, changed, added and deleted ({@link AgvnLightEditor}). */
    void edit() {
        if (editor.active()) return;
        if (menu.isOpen()) menu.close();
        bar.suspend();
        if (fast != null) fast.stop(); // its sign is where the editor's [Xong] is on a narrow screen
        pad.over();
        editor.start();
        host.pause(true);
    }

    /** [🗂]: the game's key sets, to load one or save the keys on screen ({@link AgvnLightSets}). */
    void openSets() {
        if (editor.active()) return;
        if (menu.isOpen()) menu.close();
        sets.open();
    }

    /** The editor is done: the keys show again at the player's opacity, with the bar. */
    void editEnded() {
        host.pause(false);
        fade.show();
        prefs.setKeysHidden(game, false);
        bar.update(true);
        bar.reveal();
    }
}
