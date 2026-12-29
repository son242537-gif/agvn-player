/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.winlator.cmod.R;
import com.winlator.cmod.inputcontrols.Binding;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

/**
 * "Bấm gì ở game này" ({@link AgvnKeyCard}) and "Mở cheat" of a "Chạy nhẹ" game: two rows of its menu, and the card by
 * itself at the game's first play. UI thread but {@link #find}.
 */
final class AgvnLightKeyCard {
    private static final long FIRST_MS = 2500, PRESS_MS = 150;

    private final AgvnLightTools tools;
    /** "F1" and such; null without the team's cheat ({@link AgvnCheatKey}). */
    private String cheat;

    private AgvnLightKeyCard(AgvnLightTools tools) {
        this.tools = tools;
    }

    /** The menu's {@code help} and {@code cheats} rows; {@code after} closes the menu, then does what a row is for. */
    static void attach(AgvnLightTools tools, LinearLayout help, LinearLayout cheats, Consumer<Runnable> after) {
        AgvnLightKeyCard card = new AgvnLightKeyCard(tools);
        help.setOnClickListener(v -> after.accept(() -> card.show(false)));
        cheats.setOnClickListener(v -> after.accept(card::pressCheat));
        cheats.setVisibility(View.GONE); // until the cheat is found
        String entry = tools.activity.getIntent().getStringExtra("shortcut_path");
        tools.keys.postDelayed(() -> new Thread(() -> card.find(entry, cheats), "AgvnLightKeyCard").start(), FIRST_MS);
    }

    /** Looks for the team's cheat in the game's folder, and whether this is the game's first play. */
    private void find(String entry, LinearLayout cheats) {
        String key = AgvnCheatKey.find(new File(tools.game), null);
        String sends = key != null && AgvnLightActions.sendable(tools.host.runner(), "KEY_" + key) ? key : null;
        File file = entry != null ? new File(entry) : null;
        boolean first = file != null && file.isFile() && AgvnHtmlGame.readExtras(file).get(AgvnKeyCard.EXTRA) != null
                && AgvnDesktopExtras.put(file, Collections.singletonMap(AgvnKeyCard.EXTRA, null));
        tools.activity.runOnUiThread(() -> {
            cheat = sends;
            if (cheat != null) {
                ((TextView) cheats.getChildAt(1)).setText(tools.activity.getString(R.string.agvn_nc_cheat_open, cheat));
                cheats.setVisibility(View.VISIBLE);
            }
            if (first && !AgvnWarningBar.isUp(tools.activity)) show(true);
        });
    }

    private void show(boolean byItself) {
        List<AgvnKeyCard.Key> keys = new ArrayList<>();
        if (tools.keysShown()) for (AgvnLightLayout.Element e : tools.layout.elements) {
            AgvnKeyCard.Key key = new AgvnKeyCard.Key(e.pad, e.text);
            for (String binding : e.bindings) key.add(Binding.fromString(binding));
            keys.add(key);
        }
        List<AgvnWarningBar.Choice> choices = new ArrayList<>();
        if (cheat != null) choices.add(new AgvnWarningBar.Choice(
                tools.activity.getString(R.string.agvn_nc_cheat_open, cheat), this::pressCheat));
        // most RPG Maker XP to 2003 games have no use for a mouse: a touch does nothing in them
        int[] touches = AgvnLightActions.sendable(tools.host.runner(), Binding.MOUSE_LEFT_BUTTON.name())
                ? new int[]{R.string.agvn_nc_card_touch} : new int[0];
        AgvnKeyCard.show(tools.activity, byItself,
                AgvnKeyCard.text(tools.activity, touches, AgvnKeyCard.lines(keys, tools.layout.kind, cheat)), choices);
    }

    /** Held for a moment, as the game menu's key is: a game that asks for its keys once a frame sees it. */
    private void pressCheat() {
        String key = "KEY_" + cheat;
        tools.host.binding(key, true);
        tools.keys.postDelayed(() -> tools.host.binding(key, false), PRESS_MS);
    }
}
