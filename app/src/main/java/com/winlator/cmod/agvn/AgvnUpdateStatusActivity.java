/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.PendingIntent;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.IntentSender;
import android.content.pm.PackageInstaller;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.winlator.cmod.R;

/**
 * Where Android tells how an update session went ({@link AgvnSessionInstall}), or that of a game's Android version
 * ({@link AgvnApkInstall}). It shows nothing of its own: it opens
 * Android's confirmation when Android asks for the player's yes, says why when Android or a check on the phone refused
 * ({@link AgvnInstallBlock}), with the guide's page about it, and closes.
 */
public final class AgvnUpdateStatusActivity extends AppCompatActivity {
    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(AgvnLanguage.wrap(base)); // the app's language
    }

    private static final String TAG = "AGVN";

    /** In the intent of a session that installs a game ({@link AgvnApkInstall}), not an update: its name. */
    private static final String EXTRA_GAME = "agvn_game";

    /** Where Android sends the status of session {@code sessionId}. */
    static IntentSender sender(Context context, int sessionId) {
        return sender(context, sessionId, null);
    }

    /** {@code game}: the name of the game it installs, null for an update of the app. */
    static IntentSender sender(Context context, int sessionId, String game) {
        Intent intent = new Intent(context, AgvnUpdateStatusActivity.class).putExtra(EXTRA_GAME, game);
        // Android adds the status to the intent, so it stays mutable
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
        return PendingIntent.getActivity(context, sessionId, intent, flags).getIntentSender();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        handle(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handle(intent);
    }

    private void handle(Intent intent) {
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE);
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
            try {
                if (confirm != null) startActivity(confirm);
            } catch (ActivityNotFoundException | SecurityException e) {
                Log.w(TAG, "update confirmation not opened", e);
            }
            finish();
            return;
        }
        String message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
        String game = intent.getStringExtra(EXTRA_GAME);
        if (game != null && status == PackageInstaller.STATUS_SUCCESS)
            Toast.makeText(this, getString(R.string.agvn_nc_nen_apk_done, game), Toast.LENGTH_LONG).show();
        AgvnInstallBlock block = AgvnInstallBlock.of(status, intent.getIntExtra(AgvnInstallBlock.EXTRA_DEVELOPER, -1), message);
        if (block == AgvnInstallBlock.NONE) {
            finish(); // installed, or the player said no
            return;
        }
        Log.w(TAG, "update session failed: " + status + " " + block + " " + message);
        if (game == null) AgvnUpdateRetry.sessionFailed(this);
        String why = block.words != 0 ? getString(block.words) : AgvnSessionInstall.reason(this, status, message);
        AlertDialog.Builder dialog = new AlertDialog.Builder(this)
                .setMessage(game != null ? getString(R.string.agvn_nc_nen_apk_failed, game, why)
                        : getString(R.string.agvn_update_failed, why))
                .setPositiveButton(android.R.string.ok, null)
                .setOnDismissListener(d -> finish());
        if (block.guide) dialog.setNeutralButton(R.string.agvn_ui_library_view_guide,
                (d, w) -> AgvnGuideActivity.open(this, AgvnGuideContent.INSTALL));
        dialog.show();
    }
}
