/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.view.ViewGroup;
import android.widget.ScrollView;

import com.winlator.cmod.R;
import com.winlator.cmod.inputcontrols.Binding;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

/**
 * What a line of "Tay cầm" ({@link AgvnPadDialog}) can do, and what it says: a button is a key, a mouse button or another
 * button; a stick or the d-pad is the arrows, W A S D, the mouse or another one of them, all four ways at once. Only what
 * the game can be given is offered.
 */
final class AgvnPadPick {
    private AgvnPadPick() {}

    /** Asks for {@code controls} (one button, or four ways); {@code picked} gets one target for all, or one for each. */
    static void pick(Activity a, AgvnPadInput.Game game, Binding[] controls, Consumer<Binding[]> picked) {
        List<String> names = new ArrayList<>();
        List<Runnable> does = new ArrayList<>();
        names.add(a.getString(R.string.agvn_nc_pad_same));
        does.add(() -> picked.accept(controls));
        if (controls.length == 1) {
            names.add(a.getString(R.string.agvn_nc_pad_to_key));
            does.add(() -> key(a, game, picked));
            List<Binding> others = others(game, controls[0]);
            if (!others.isEmpty()) {
                names.add(a.getString(R.string.agvn_nc_pad_to_button));
                does.add(() -> ask(a, AgvnBindingLabels.labels(a, others.toArray(new Binding[0])),
                        i -> picked.accept(new Binding[] {others.get(i)})));
            }
        } else {
            for (int i = 0; i < AgvnBindingLabels.DIRECTION_SETS.length; i++) {
                Binding[] set = AgvnBindingLabels.DIRECTION_SETS[i];
                if (!game.offers(set[0])) continue;
                names.add(a.getString(AgvnBindingLabels.DIRECTION_SET_LABELS[i]));
                does.add(() -> picked.accept(set));
            }
            for (int first : new int[] {AgvnPadMap.DPAD, AgvnPadMap.LEFT, AgvnPadMap.RIGHT}) {
                Binding[] ways = AgvnPadMap.ways(first);
                if (ways[0] == controls[0] || !game.offers(ways[0])) continue;
                names.add(a.getString(AgvnPadNames.group(first)));
                does.add(() -> picked.accept(ways));
            }
        }
        names.add(a.getString(R.string.agvn_nc_pad_nothing));
        does.add(() -> picked.accept(new Binding[] {Binding.NONE}));
        ask(a, names, i -> does.get(i).run());
    }

    /** The other buttons and the d-pad's ways, for a game that can be given them. */
    static List<Binding> others(AgvnPadInput.Game game, Binding button) {
        List<Binding> others = new ArrayList<>();
        for (int i = 0; i < AgvnPadMap.BUTTONS; i++) others.add(AgvnPadMap.control(i));
        others.addAll(Arrays.asList(AgvnPadMap.ways(AgvnPadMap.DPAD)));
        others.removeIf(b -> b == button || !game.offers(b));
        return others;
    }

    private static void key(Activity a, AgvnPadInput.Game game, Consumer<Binding[]> picked) {
        AlertDialog[] dialog = new AlertDialog[1];
        ScrollView scroll = new ScrollView(a);
        scroll.addView(AgvnLightKeyPicker.across(a, AgvnKeyboardPicker.board(a, game::offers, v -> {
            dialog[0].dismiss();
            picked.accept(new Binding[] {(Binding) v.getTag()});
        })));
        dialog[0] = new AlertDialog.Builder(a, AgvnPadDialog.THEME)
                .setTitle(R.string.agvn_edit_pick_key)
                .setView(scroll)
                .setNegativeButton(R.string.agvn_cancel, null)
                .create();
        AgvnBindingPicker.show(a, dialog[0]);
        dialog[0].getWindow().setLayout(Math.round(a.getResources().getDisplayMetrics().widthPixels * 0.96f),
                ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    private static void ask(Activity a, List<String> names, Consumer<Integer> chosen) {
        AgvnBindingPicker.show(a, new AlertDialog.Builder(a, AgvnPadDialog.THEME)
                .setItems(names.toArray(new String[0]), (d, i) -> chosen.accept(i))
                .setNegativeButton(R.string.agvn_cancel, null)
                .create());
    }

    /** "A: Space", "Cần trái: W A S D", or the name alone for what is as it was. */
    static String line(Context ctx, AgvnPadMap map, Binding[] controls) {
        Binding[] targets = new Binding[controls.length];
        for (int i = 0; i < controls.length; i++) targets[i] = map.target(controls[i]);
        String name = controls.length == 1 ? AgvnBindingLabels.label(ctx, controls[0])
                : ctx.getString(AgvnPadNames.group(AgvnPadMap.index(controls[0])));
        return Arrays.equals(controls, targets) ? name : name + ": " + does(ctx, targets);
    }

    private static String does(Context ctx, Binding[] targets) {
        if (Arrays.stream(targets).distinct().count() == 1) return AgvnBindingLabels.label(ctx, targets[0]);
        for (int i = 0; i < AgvnBindingLabels.DIRECTION_SETS.length; i++) {
            if (Arrays.equals(AgvnBindingLabels.DIRECTION_SETS[i], targets))
                return ctx.getString(AgvnBindingLabels.DIRECTION_SET_LABELS[i]);
        }
        for (int first : new int[] {AgvnPadMap.DPAD, AgvnPadMap.LEFT, AgvnPadMap.RIGHT}) {
            if (Arrays.equals(AgvnPadMap.ways(first), targets)) return ctx.getString(AgvnPadNames.group(first));
        }
        return String.join(", ", AgvnBindingLabels.labels(ctx, targets)); // set one by one in "Điều khiển"
    }
}
