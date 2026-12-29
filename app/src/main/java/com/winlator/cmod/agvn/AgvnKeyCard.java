/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;

import com.winlator.cmod.R;
import com.winlator.cmod.inputcontrols.Binding;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * "Bấm gì ở game này": a card over the game that says what a touch and each key of the on-screen set in use does.
 * Nothing told the player, nor that a 3D game which holds the mouse walks with the left half of the screen, turns with
 * the right and shoots with a quick tap. A key whose face is a word ("Nhảy") is said with the PC key it presses, which
 * is what the game's own hints name; a face that is a PC key with what games use that key for, and left out when there
 * is no usual use. It comes by itself once, at the first play of a game added from now on ({@link #EXTRA}), and from
 * the menu any time. {@link AgvnWinKeyCard} shows it for Windows games, {@link AgvnLightKeyCard} for "Chạy nhẹ".
 * Pure Java but {@link #text} and {@link #show}.
 */
final class AgvnKeyCard {
    /**
     * In a game's extras: {@link #NEW} from its import until the card was shown at its first play, then {@link #HOLD}
     * until it was shown once more for a game that holds the mouse, whose touches do something else. A game that was in
     * the library before has none.
     */
    static final String EXTRA = "agvnKeyCard", NEW = "1", HOLD = "2";
    private static final long UP_MS = 15_000;
    private static final int UNKNOWN = -1;

    /** A control on the screen: the words on it, and the keys it presses (a pad's or a stick's: up, right, down, left). */
    static final class Key {
        final boolean pad;
        final String face;
        final List<Binding> bindings = new ArrayList<>();

        Key(boolean pad, String face) {
            this.pad = pad;
            this.face = face != null ? face.replace('\n', ' ').trim() : "";
        }

        Key add(Binding binding) {
            if (binding != null && binding != Binding.NONE) bindings.add(binding);
            return this;
        }
    }

    /** What the card says of a key: what it is for, or with {@link #use} 0 the PC key it presses. */
    static final class Line {
        final Key key;
        final int use;

        Line(Key key, int use) {
            this.key = key;
            this.use = use;
        }
    }

    private AgvnKeyCard() {}

    /** Whether the card comes by itself now; {@code drew}: the game shows its picture; {@code held}: it holds the mouse. */
    static boolean due(String mark, boolean drew, boolean held) {
        return drew && (NEW.equals(mark) || held && HOLD.equals(mark));
    }

    /** The mark after that; null: never again. */
    static String after(boolean held) {
        return held ? null : HOLD;
    }

    /** What touching the game does: the mouse, or walking and turning in a game that holds it. */
    static int[] touches(boolean held, boolean walk) {
        if (!held) return new int[]{R.string.agvn_nc_card_touch, R.string.agvn_nc_card_two};
        return walk ? new int[]{R.string.agvn_nc_card_walk, R.string.agvn_nc_card_turn, R.string.agvn_nc_card_tap}
                : new int[]{R.string.agvn_nc_card_turn_all, R.string.agvn_nc_card_tap};
    }

    /** The set walks: W A S D as in 3D games, or it is a gamepad. */
    static boolean walks(List<Key> keys) {
        for (Key key : keys) for (Binding b : key.bindings) if (b == Binding.KEY_W || b.isGamepad()) return true;
        return false;
    }

    /** The lines of a set of a {@link AgvnLayouts} kind; {@code cheat}: the cheat's key ({@link AgvnCheatKey}) or null. */
    static List<Line> lines(List<Key> keys, String kind, String cheat) {
        boolean walks = walks(keys);
        List<Line> lines = new ArrayList<>();
        Set<String> told = new HashSet<>();
        for (Key key : keys) {
            if (key.bindings.isEmpty()) continue;
            int use = key.pad ? padUse(key.bindings.get(0)) : buttonUse(key, kind, walks, cheat);
            if (use != UNKNOWN && told.add(key.face + key.bindings)) lines.add(new Line(key, use));
        }
        return lines;
    }

    /** The arrows, or W A S D; the mouse, a gamepad and other keys are left out. */
    private static int padUse(Binding up) {
        return up == Binding.KEY_UP ? R.string.agvn_nc_use_move : up == Binding.KEY_W ? R.string.agvn_nc_use_walk : UNKNOWN;
    }

    private static int buttonUse(Key key, String kind, boolean walks, String cheat) {
        Binding first = key.bindings.get(0);
        if (first.isGamepad() || first.isMouseMove()) return UNKNOWN;
        if (!isKeyName(key.face, first)) return 0;
        return key.bindings.size() > 1 ? UNKNOWN : use(first, kind, walks, cheat);
    }

    /** True for a face that is the PC key itself ("Esc", "Menu (Esc)", "↑", none), not a word for what it does. */
    private static boolean isKeyName(String face, Binding key) {
        String name = AgvnBindingLabels.keyName(key).toLowerCase(Locale.ROOT);
        boolean letters = false;
        for (String word : face.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+")) {
            if (word.equals(name)) return true;
            letters |= !word.isEmpty();
        }
        return !letters;
    }

    /** What games use a PC key for, by the kind of the set. */
    private static int use(Binding key, String kind, boolean walks, String cheat) {
        boolean novel = AgvnLayouts.VN.equals(kind), rpg = AgvnLayouts.RPG.equals(kind);
        if (cheat != null && key.name().equals("KEY_" + cheat)) return R.string.agvn_nc_use_cheat;
        switch (key) {
            case KEY_ESC: return R.string.agvn_nc_use_back;
            case KEY_ENTER: return novel ? R.string.agvn_nc_use_next : R.string.agvn_nc_use_ok;
            case KEY_SPACE:
                return novel ? R.string.agvn_nc_use_next : walks ? R.string.agvn_nc_use_jump : rpg ? R.string.agvn_nc_use_ok : UNKNOWN;
            case KEY_SHIFT_L: return novel ? UNKNOWN : R.string.agvn_nc_use_run;
            case KEY_CTRL_L: return novel ? R.string.agvn_nc_use_skip : walks ? R.string.agvn_nc_use_crouch : UNKNOWN;
            case KEY_E: return walks ? R.string.agvn_nc_use_take : UNKNOWN;
            case KEY_Z: return novel || walks ? UNKNOWN : R.string.agvn_nc_use_ok;
            case KEY_X: return novel || walks ? UNKNOWN : R.string.agvn_nc_use_back;
            default: return UNKNOWN;
        }
    }

    /** The card's words: the touches, the keys, and that games differ. */
    static String text(Context ctx, int[] touches, List<Line> lines) {
        List<String> touch = new ArrayList<>(), keys = new ArrayList<>(), rows = new ArrayList<>();
        for (int res : touches) touch.add(ctx.getString(res));
        for (Line line : lines) {
            String names = names(ctx, line.key);
            keys.add((line.key.face.isEmpty() ? names : AgvnKeyLabels.shown(ctx, line.key.face)) + ": " + (line.use != 0 ? ctx.getString(line.use) : names));
        }
        if (!touch.isEmpty()) rows.add(String.join(" · ", touch));
        if (!keys.isEmpty()) rows.add(String.join(" · ", keys));
        rows.add(ctx.getString(R.string.agvn_nc_card_note));
        return String.join("\n", rows);
    }

    private static String names(Context ctx, Key key) {
        if (key.pad) return ctx.getString(AgvnBindingLabels.DIRECTION_SET_LABELS[key.bindings.get(0) == Binding.KEY_UP ? 0 : 1]);
        List<String> names = new ArrayList<>();
        for (Binding b : key.bindings) names.add(AgvnBindingLabels.label(ctx, b));
        return String.join("+", names);
    }

    /** The card over the running game; a tap closes it, and one that came by itself goes after a while. */
    static void show(Activity activity, boolean byItself, String text, List<AgvnWarningBar.Choice> choices) {
        choices.add(new AgvnWarningBar.Choice(R.string.agvn_movie_ok, null));
        View card = AgvnWarningBar.show(activity, activity.getString(R.string.agvn_nc_card_title), text,
                choices.toArray(new AgvnWarningBar.Choice[0]));
        if (card == null) return;
        Runnable close = () -> {
            if (card.getParent() instanceof ViewGroup) ((ViewGroup) card.getParent()).removeView(card);
        };
        card.setOnClickListener(v -> close.run());
        if (byItself) card.postDelayed(close, UP_MS);
    }
}
