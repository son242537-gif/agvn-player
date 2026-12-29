/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

import com.winlator.cmod.inputcontrols.GamepadState;

/**
 * The two sticks of "Tay cầm" ({@link AgvnPadDialog}) as the gamepad sends them now, each with its dead zone: a point that
 * leaves the middle of a stick nobody touches is a worn one, and is grey while the dead zone holds it. Beside them L2 and
 * R2, filled as far as they are pulled.
 */
@SuppressLint("ViewConstructor")
final class AgvnPadView extends View {
    private static final int LINE = 0xFF8A8F9A, ZONE = 0x66808592, POINT = 0xFF4FC3F7;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float dp;
    private GamepadState state = new GamepadState();
    private float dead = AgvnPadMap.DEAD;

    AgvnPadView(Context context) {
        super(context);
        dp = context.getResources().getDisplayMetrics().density;
    }

    void show(GamepadState state, float dead) {
        this.state = state;
        this.dead = dead;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        float r = Math.min(getHeight() / 2f, getWidth() / 5.5f) - 8 * dp, y = getHeight() / 2f, middle = getWidth() / 2f;
        stick(canvas, middle - 1.2f * r, y, r, state.thumbLX, state.thumbLY);
        stick(canvas, middle + 1.2f * r, y, r, state.thumbRX, state.thumbRY);
        trigger(canvas, middle - 2.5f * r, y, r, state.triggerL);
        trigger(canvas, middle + 2.5f * r, y, r, state.triggerR);
    }

    private void stick(Canvas canvas, float x, float y, float r, float dx, float dy) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(2 * dp);
        paint.setColor(LINE);
        canvas.drawCircle(x, y, r, paint);
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(ZONE);
        canvas.drawCircle(x, y, r * dead, paint);
        paint.setColor(Math.hypot(dx, dy) > dead ? POINT : LINE);
        canvas.drawCircle(x + dx * r, y + dy * r, 6 * dp, paint);
    }

    private void trigger(Canvas canvas, float x, float y, float r, float pulled) {
        float half = 5 * dp;
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(ZONE);
        canvas.drawRect(x - half, y - r, x + half, y + r, paint);
        paint.setColor(POINT);
        canvas.drawRect(x - half, y + r - 2 * r * pulled, x + half, y + r, paint);
    }
}
