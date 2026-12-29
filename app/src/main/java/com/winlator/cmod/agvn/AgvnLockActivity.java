/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.KeyguardManager;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.winlator.cmod.R;

/** The locked app ({@link AgvnAppLock}): the phone asks for the fingerprint or code over it, and Back leaves the app. */
public class AgvnLockActivity extends Activity {
    /** The start that waits for the lock (a game's icon on the home screen). */
    static final String EXTRA_THEN = "agvn_then";
    private static final int ASK = 1;
    /** Unlocked here, and about to go on. */
    private boolean opening;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(AgvnLanguage.wrap(base));
    }

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setBackgroundColor(Color.parseColor("#15171C"));
        TextView text = new TextView(this);
        text.setText(R.string.agvn_nc_lock_locked);
        text.setTextColor(Color.WHITE);
        text.setTextSize(20);
        text.setGravity(Gravity.CENTER);
        int pad = Math.round(24 * getResources().getDisplayMetrics().density);
        text.setPadding(pad, pad, pad, pad);
        box.addView(text);
        Button open = new Button(this);
        open.setText(R.string.agvn_nc_lock_open);
        open.setAllCaps(false);
        open.setOnClickListener(v -> ask());
        box.addView(open, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        setContentView(box);
        if (state == null) ask();
    }

    @Override
    protected void onResume() {
        super.onResume(); // after onActivityResult
        if (!opening && AgvnAppLock.open(this)) go(); // unlocked on another of these, or the lock was taken off the phone
    }

    private void ask() {
        Intent phone = getSystemService(KeyguardManager.class).createConfirmDeviceCredentialIntent(
                getString(R.string.app_name), getString(R.string.agvn_nc_lock_why));
        if (phone != null) startActivityForResult(phone, ASK); // none: the phone has no lock, and onResume goes on
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        if (request != ASK || result != RESULT_OK) return;
        opening = true;
        AgvnAppLock.keep(this, () -> runOnUiThread(this::go));
    }

    private void go() {
        if (isFinishing()) return;
        Intent then = getIntent().getParcelableExtra(EXTRA_THEN);
        if (then != null) startActivity(then);
        finish();
    }

    @Override
    public void onBackPressed() {
        moveTaskToBack(true); // not to the screen that is locked
    }
}
