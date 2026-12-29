/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.Dialog;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import com.winlator.cmod.R;
import com.winlator.cmod.inputcontrols.Binding;
import com.winlator.cmod.inputcontrols.ExternalController;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * "Tay cầm" in the menu of a game, Windows or "Chạy nhẹ": it tests the gamepad (what is pressed lights up, the sticks
 * move) and changes it: tapping a line picks what that button, stick or d-pad does in this game ({@link AgvnPadPick}).
 * While it is open the gamepad is this screen's, not the game's. Android's own widgets: a "Chạy nhẹ" game may have no
 * AppCompat theme.
 */
final class AgvnPadDialog extends Dialog {
    static final int THEME = android.R.style.Theme_DeviceDefault_Dialog_Alert;
    private static final int LIT = 0x664FC3F7;

    /** A line of the list: one button, or the four ways of a stick or the d-pad. */
    private static final class Line {
        final Binding[] controls;
        final TextView view;
        boolean lit;

        Line(Binding[] controls, TextView view) {
            this.controls = controls;
            this.view = view;
        }
    }

    private final Activity activity;
    private final AgvnPadInput input;
    private final ExternalController now = new ExternalController();
    private final List<Line> lines = new ArrayList<>();
    private final TextView pad;
    private final AgvnPadView sticks;
    private final ScrollView list;

    static void show(Activity activity, AgvnPadInput input) {
        AgvnPadDialog dialog = new AgvnPadDialog(activity, input);
        AgvnBindingPicker.show(activity, dialog);
        DisplayMetrics screen = activity.getResources().getDisplayMetrics();
        dialog.getWindow().setLayout(Math.round(screen.widthPixels * 0.94f), Math.round(screen.heightPixels * 0.94f));
    }

    private AgvnPadDialog(Activity activity, AgvnPadInput input) {
        super(activity, THEME);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        this.activity = activity;
        this.input = input;
        LinearLayout left = column();
        pad = text(left, "", 16);
        List<ExternalController> pads = ExternalController.getControllers();
        pad.setText(pads.isEmpty() ? activity.getString(R.string.agvn_ui_app_ic_no_controllers) : pads.get(0).getName());
        sticks = new AgvnPadView(getContext());
        left.addView(sticks, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(130)));
        deadRow(left);
        Switch flip = new Switch(getContext());
        flip.setText(R.string.agvn_nc_pad_flip);
        flip.setChecked(input.map().flip);
        flip.setPadding(0, dp(14), 0, dp(8));
        flip.setOnCheckedChangeListener((b, on) -> change(map -> map.flip = on));
        left.addView(flip);
        button(left, R.string.agvn_light_reset).setOnClickListener(v -> {
            flip.setChecked(false); // which keeps the rest as it is: before the rest goes
            input.set(new AgvnPadMap());
            fill();
        });
        button(left, R.string.agvn_camera_done).setOnClickListener(v -> dismiss());

        LinearLayout right = column();
        text(right, activity.getString(R.string.agvn_nc_pad_how), 13);
        for (int i = 0; i < AgvnPadMap.BUTTONS; i++) line(right, AgvnPadMap.control(i));
        for (int first : new int[] {AgvnPadMap.DPAD, AgvnPadMap.LEFT, AgvnPadMap.RIGHT}) line(right, AgvnPadMap.ways(first));
        fill();

        DisplayMetrics screen = activity.getResources().getDisplayMetrics();
        boolean wide = screen.widthPixels > screen.heightPixels;
        LinearLayout root = new LinearLayout(getContext());
        root.setOrientation(wide ? LinearLayout.HORIZONTAL : LinearLayout.VERTICAL);
        list = new ScrollView(getContext());
        for (ScrollView side : new ScrollView[] {new ScrollView(getContext()), list}) {
            side.addView(side == list ? right : left);
            root.addView(side, new LinearLayout.LayoutParams(wide ? 0 : ViewGroup.LayoutParams.MATCH_PARENT,
                    wide ? ViewGroup.LayoutParams.MATCH_PARENT : 0, 1));
        }
        setContentView(root);
    }

    /** "Vùng chết của cần": from {@link AgvnPadMap#DEAD} to {@link AgvnPadMap#MOST_DEAD}, 5 in 100 a step. */
    private void deadRow(LinearLayout box) {
        TextView title = text(box, "", 14);
        SeekBar bar = new SeekBar(getContext());
        bar.setMax(Math.round((AgvnPadMap.MOST_DEAD - AgvnPadMap.DEAD) * 20));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int step, boolean fromUser) {
                title.setText(activity.getString(R.string.agvn_nc_pad_dead, 15 + 5 * step));
                sticks.show(now.state, at(step));
            }

            @Override
            public void onStartTrackingTouch(SeekBar s) {}

            @Override
            public void onStopTrackingTouch(SeekBar s) {
                input.setDead(at(s.getProgress()));
            }

            private float at(int step) {
                return step == 0 ? AgvnPadMap.DEAD : (15 + 5 * step) / 100f;
            }
        });
        bar.setProgress(1); // so that 0 is a change too, and writes the title
        bar.setProgress(Math.round((input.dead() - AgvnPadMap.DEAD) * 20));
        box.addView(bar);
        text(box, activity.getString(R.string.agvn_nc_pad_dead_note), 12).setAlpha(0.75f);
    }

    private void line(LinearLayout box, Binding... controls) {
        TextView view = text(box, "", 15);
        view.setMinHeight(dp(44));
        view.setGravity(Gravity.CENTER_VERTICAL);
        view.setFocusable(true);
        view.setOnClickListener(v -> AgvnPadPick.pick(activity, input.game, controls, targets -> change(map -> {
            for (int i = 0; i < controls.length; i++) map.set(controls[i], targets[Math.min(i, targets.length - 1)]);
        })));
        lines.add(new Line(controls, view));
    }

    private void change(Consumer<AgvnPadMap> what) {
        AgvnPadMap map = AgvnPadMap.parse(input.map().format());
        what.accept(map);
        input.set(map);
        fill();
    }

    private void fill() {
        for (Line line : lines) line.view.setText(AgvnPadPick.line(activity, input.map(), line.controls));
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (AgvnPadMap.of(event.getKeyCode()) == null || !AgvnInputDevices.gamepadKey(event)) return super.dispatchKeyEvent(event);
        if (event.getRepeatCount() == 0) now.updateStateFromKeyEvent(event);
        light(event.getDevice().getName());
        return true;
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent event) {
        if (!ExternalController.isGameController(event.getDevice()) || !now.updateStateFromMotionEvent(event))
            return super.dispatchGenericMotionEvent(event);
        light(event.getDevice().getName());
        return true;
    }

    /** What is pressed lights up; the line of what was pressed last comes into sight. */
    private void light(String name) {
        pad.setText(name);
        sticks.show(now.state, input.dead());
        for (Line line : lines) {
            boolean lit = false;
            for (Binding control : line.controls) lit |= AgvnPadMap.value(now.state, control) >= AgvnPadMap.ON;
            if (lit == line.lit) continue;
            line.lit = lit;
            line.view.setBackgroundColor(lit ? LIT : 0);
            if (lit) list.smoothScrollTo(0, line.view.getTop() - list.getHeight() / 3);
        }
    }

    private LinearLayout column() {
        LinearLayout box = new LinearLayout(getContext());
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(16), dp(12), dp(16), dp(12));
        return box;
    }

    private TextView text(LinearLayout box, String value, int sp) {
        TextView t = new TextView(getContext());
        t.setText(value);
        t.setTextSize(sp);
        box.addView(t, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return t;
    }

    private Button button(LinearLayout box, int label) {
        Button b = new Button(getContext());
        b.setAllCaps(false);
        b.setText(label);
        box.addView(b);
        return b;
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}
