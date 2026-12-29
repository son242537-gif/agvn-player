/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import com.winlator.cmod.R;

import java.util.function.Consumer;

/** "Vùng chết của cần" of {@link AgvnPadDialog}: {@link AgvnPadMap#DEAD} to {@link AgvnPadMap#MOST_DEAD}, 5 in 100 a step. */
final class AgvnPadDead implements SeekBar.OnSeekBarChangeListener {
    private final TextView title;
    private final AgvnPadInput input;
    private final Consumer<Float> moved;

    private AgvnPadDead(TextView title, AgvnPadInput input, Consumer<Float> moved) {
        this.title = title;
        this.input = input;
        this.moved = moved;
    }

    /** {@code title} says how large it is, {@code moved} hears while a finger is on the slider. */
    static void add(LinearLayout box, TextView title, AgvnPadInput input, Consumer<Float> moved) {
        SeekBar bar = new SeekBar(box.getContext());
        bar.setMax(Math.round((AgvnPadMap.MOST_DEAD - AgvnPadMap.DEAD) * 20));
        bar.setOnSeekBarChangeListener(new AgvnPadDead(title, input, moved));
        bar.setProgress(1); // so that 0 is a change too, and writes the title
        bar.setProgress(Math.round((input.dead() - AgvnPadMap.DEAD) * 20));
        box.addView(bar);
    }

    private static float at(int step) {
        return step == 0 ? AgvnPadMap.DEAD : (15 + 5 * step) / 100f;
    }

    @Override
    public void onProgressChanged(SeekBar bar, int step, boolean fromUser) {
        title.setText(title.getContext().getString(R.string.agvn_nc_pad_dead, 15 + 5 * step));
        moved.accept(at(step));
    }

    @Override
    public void onStartTrackingTouch(SeekBar bar) {}

    @Override
    public void onStopTrackingTouch(SeekBar bar) {
        input.setDead(at(bar.getProgress()));
    }
}
