/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.InputFilter;
import android.util.DisplayMetrics;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;

import com.winlator.cmod.R;
import com.winlator.cmod.inputcontrols.Binding;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The dialogs of the "Chạy nhẹ" key editor ({@link AgvnLightEditor}), as the Windows games' editor has them: a key
 * tapped on the drawn keyboard ({@link AgvnKeyboardPicker#board}), showing only the keys the runner's game gets, and
 * the "Giữ" box; arrows or W A S D for a pad; the text on a key. Android's own dialogs: the Ren'Py and mkxp-z screens
 * have no AppCompat theme.
 */
final class AgvnLightKeyPicker {
    /** What the player wants of a key. */
    interface Picked {
        /** {@code binding}: the key tapped, null when only the text changes; {@code toggle}: "Giữ" is ticked. */
        void key(String binding, String face, boolean toggle);
    }

    static final String[] ARROWS = {"KEY_UP", "KEY_RIGHT", "KEY_DOWN", "KEY_LEFT"};
    static final String[] WASD = {"KEY_W", "KEY_D", "KEY_S", "KEY_A"};
    /** Longest text the player can type, as on Windows (AgvnBindingPicker). */
    private static final int MAX_LABEL = 12;
    private static final int UPRIGHT_BOARD_DP = 640;
    private static final int THEME = android.R.style.Theme_DeviceDefault_Dialog_Alert;

    private AgvnLightKeyPicker() {}

    /** {@code current}: the key as it is now, with "Đổi tên" beside the keys; null for a new one. */
    static void key(Activity a, String runner, AgvnLightLayout.Element current, Picked picked) {
        AlertDialog[] dialog = new AlertDialog[1];
        AlertDialog.Builder builder = new AlertDialog.Builder(a, THEME);
        CheckBox hold = new CheckBox(builder.getContext()); // in the dialog's colours, not the game screen's
        hold.setText(R.string.agvn_kb_hold);
        hold.setChecked(current != null && current.toggle);
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(6 * a.getResources().getDisplayMetrics().density);
        root.setPadding(pad, pad, pad, pad);
        LinearLayout board = AgvnKeyboardPicker.board(a, b -> AgvnLightActions.sendable(runner, b.name()), v -> {
            Binding b = (Binding) v.getTag();
            if (dialog[0] != null) dialog[0].dismiss();
            picked.key(b.name(), AgvnBindingLabels.faceText(a, b), hold.isChecked());
        });
        root.addView(across(a, board));
        root.addView(hold);
        ScrollView scroll = new ScrollView(a);
        scroll.addView(root);
        builder.setTitle(R.string.agvn_edit_pick_key).setView(scroll).setNegativeButton(R.string.agvn_cancel, null);
        if (current != null) builder.setNeutralButton(R.string.agvn_edit_rename,
                (d, w) -> label(a, current.text, text -> picked.key(null, text, hold.isChecked())));
        dialog[0] = builder.create();
        AgvnBindingPicker.show(a, dialog[0]);
        if (dialog[0].getWindow() != null) {
            dialog[0].getWindow().setLayout(Math.round(a.getResources().getDisplayMetrics().widthPixels * 0.96f),
                    ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    /** An upright phone is too narrow for a keyboard whose keys a finger can hit: there {@code board} slides sideways. */
    static HorizontalScrollView across(Activity a, LinearLayout board) {
        DisplayMetrics screen = a.getResources().getDisplayMetrics();
        if (screen.heightPixels > screen.widthPixels) board.setMinimumWidth(Math.round(UPRIGHT_BOARD_DP * screen.density));
        HorizontalScrollView across = new HorizontalScrollView(a);
        across.setFillViewport(true);
        across.addView(board);
        return across;
    }

    /**
     * Arrows or W A S D for {@code pad}, in its order: up, right, down, left; and in a game that may walk aslant
     * ({@code eightWay}) whether this pad does.
     */
    static void directions(Activity a, AgvnLightLayout.Element pad, boolean eightWay, Runnable changed) {
        List<String> labels = new ArrayList<>();
        labels.add(a.getString(R.string.agvn_dir_arrows));
        labels.add(a.getString(R.string.agvn_dir_wasd));
        if (eightWay) labels.add(a.getString(pad.fourWay ? R.string.agvn_nc_pad_eight : R.string.agvn_nc_pad_four));
        AgvnBindingPicker.show(a, new AlertDialog.Builder(a, THEME)
                .setTitle(R.string.agvn_edit_pick_directions)
                .setItems(labels.toArray(new String[0]), (d, which) -> {
                    if (which == 2) pad.fourWay = !pad.fourWay;
                    else pad.bindings = (which == 0 ? ARROWS : WASD).clone();
                    changed.run();
                })
                .setNegativeButton(R.string.agvn_cancel, null)
                .create());
    }

    /** The text on a key. */
    private static void label(Activity a, String current, Consumer<String> saved) {
        EditText input = new EditText(a);
        input.setSingleLine(true);
        input.setText(AgvnKeyLabels.shown(a, current)); // before the filter, which would cut a longer text
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(MAX_LABEL)});
        input.setSelection(input.getText().length());
        AgvnBindingPicker.show(a, new AlertDialog.Builder(a, THEME)
                .setTitle(R.string.agvn_edit_rename_title)
                .setView(input)
                .setPositiveButton(R.string.agvn_edit_save, (d, w) -> saved.accept(AgvnKeyLabels.kept(a, current, input.getText().toString().trim())))
                .setNegativeButton(R.string.agvn_cancel, null)
                .create());
    }

    /** "Mặc định" asks first: the keys added or changed go. */
    static void confirmReset(Activity a, Runnable reset) {
        AgvnBindingPicker.show(a, new AlertDialog.Builder(a, THEME)
                .setMessage(R.string.agvn_light_reset_ask)
                .setPositiveButton(R.string.agvn_light_reset, (d, w) -> reset.run())
                .setNegativeButton(R.string.agvn_cancel, null)
                .create());
    }
}
