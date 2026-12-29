/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.util.Log;
import android.widget.Toast;

import androidx.preference.PreferenceManager;

import com.winlator.cmod.R;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * A game opened by another app. Front ends need the game screen open to other apps, but it ran whatever card (.desktop)
 * it was given: any app could write one into Download and have its own program run with this app's access to all files.
 * Now another app opens only a game of the library, by the library's own card, and the player is asked once for each
 * app ({@link AgvnAskStartActivity}). The app's own starts, home-screen icons and adb go on as they did.
 */
public final class AgvnOutsideStart {
    private static final String TAG = "AGVN", ADB = "com.android.shell";
    /** The packages the player said yes to. */
    private static final String PREF_ALLOWED = "agvn_outside_allowed";
    /** A card is a page of text; anything longer another app names is not read. */
    private static final long MAX_CARD = 64 * 1024;

    private AgvnOutsideStart() {}

    /**
     * Called by the game screen before it reads the card, once {@link AgvnStartContainer} has found its container. True
     * when the start must not go on: the player is asked, or told why, and the caller finishes.
     */
    public static boolean stop(Activity a) {
        try {
            Intent intent = a.getIntent();
            intent.removeExtra(Intent.EXTRA_REFERRER); // what a start says of itself; what Android knows of it is left
            intent.removeExtra(Intent.EXTRA_REFERRER_NAME);
            Uri referrer = a.getReferrer(); // none for an app this one may not see, once targetSdk is 30 or more
            String from = referrer != null ? referrer.getAuthority() : null, path = intent.getStringExtra("shortcut_path");
            File asked = new File(path != null ? path : "");
            boolean own = path == null || path.isEmpty() || inside(a.getDataDir(), asked);
            if (trusted(from, a.getPackageName(), Build.VERSION.SDK_INT, own)) return false;

            Intent game = game(a, asked, intent.getIntExtra("container_id", 0));
            if (game == null) {
                Log.w(TAG, from + " asked for a game that is not in the library: " + path);
                String told = a.getString(R.string.agvn_nc_outside_no_game);
                Toast.makeText(a.getApplicationContext(), told, Toast.LENGTH_LONG).show();
            } else if (from != null && allowed(a).contains(from)) {
                a.setIntent(game);
                return false;
            } else {
                game.setClass(a, AgvnAskStartActivity.class).putExtra(AgvnAskStartActivity.EXTRA_FROM, from);
                a.startActivity(game.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)); // a question still open gives way to this one
            }
        } catch (RuntimeException e) { // what another app put in the intent cannot be read
            Log.w(TAG, "start from another app not understood", e);
        }
        return true;
    }

    /**
     * The starts that need no question: the app's own, a home-screen icon's (Android starts it in the app's name) and
     * adb's. Android 11 and later check the name a start gives, and adb gives its own. Android 9 and 10 take any name,
     * and adb gives none, so there the card must also be in the app's own folder, where no other app can write.
     */
    static boolean trusted(String from, String self, int sdk, boolean ownCard) {
        if (sdk >= 30) return self.equals(from) || ADB.equals(from);
        return ownCard && (from == null || self.equals(from));
    }

    /** True when {@code card} really is in {@code folder}: an environment's drive D: is a link that leads out to Download. */
    static boolean inside(File folder, File card) {
        try {
            return card.getCanonicalPath().startsWith(folder.getCanonicalPath() + File.separator);
        } catch (IOException e) {
            return false;
        }
    }

    /** The start the library itself makes for the game, with nothing else another app put in; null when it has no such game. */
    private static Intent game(Activity a, File asked, int id) {
        if (id == 0 && readable(asked)) id = AgvnHtmlGame.containerIdIn(asked);
        List<Container> all = new ContainerManager(a).getContainers();
        File[] desktops = new File[all.size()];
        int named = 0;
        for (int i = 0; i < desktops.length; i++) {
            desktops[i] = all.get(i).getDesktopDir();
            if (all.get(i).id == id) named = i;
        }
        File card = card(desktops, named, asked);
        if (card == null) return null;
        return new Intent(a, a.getClass())
                .putExtra("container_id", all.get(AgvnStartContainer.owner(desktops, card)).id)
                .putExtra("shortcut_path", card.getPath())
                .putExtra("shortcut_name", FileUtils.getBasename(card.getPath()));
    }

    /**
     * The library's card for the one another app names: that card itself, or for a copy a front end reads ("Xuất") the
     * card of the same file name, else, when one of the two was renamed since, the card that starts the same program.
     * The environment at {@code named} is looked at first. Null when the library has none.
     */
    static File card(File[] desktops, int named, File asked) {
        File[] places = desktops.clone();
        if (named > 0) {
            places[0] = desktops[named];
            places[named] = desktops[0];
        }
        int home = AgvnStartContainer.owner(desktops, asked);
        if (home >= 0 && isCard(new File(desktops[home], asked.getName()))) return new File(desktops[home], asked.getName());
        for (File desktop : places) {
            File card = new File(desktop, asked.getName());
            if (isCard(card)) return card;
        }
        String program = readable(asked) ? program(asked) : "";
        if (program.isEmpty()) return null;
        for (File desktop : places) {
            File[] cards = desktop.listFiles(AgvnOutsideStart::isCard);
            if (cards == null) continue;
            for (File card : cards) if (program.equals(program(card))) return card;
        }
        return null;
    }

    private static boolean isCard(File file) {
        return file.getName().endsWith(".desktop") && file.isFile();
    }

    private static boolean readable(File asked) {
        return asked.isFile() && asked.length() <= MAX_CARD;
    }

    /** What the card's Exec line gives to Wine, "" when it gives nothing. */
    private static String program(File card) {
        for (String line : FileUtils.readLines(card)) {
            int wine = line.startsWith("Exec=") ? line.lastIndexOf("wine ") : -1;
            if (wine >= 0) return line.substring(wine + 5).trim();
        }
        return "";
    }

    static Set<String> allowed(Context c) {
        return PreferenceManager.getDefaultSharedPreferences(c).getStringSet(PREF_ALLOWED, Collections.emptySet());
    }

    /** The player said yes to {@code from}; an app Android does not name is asked about each time. */
    static void allow(Context c, String from) {
        if (from == null) return;
        Set<String> apps = new HashSet<>(allowed(c)); // the set Android hands out must not be changed
        apps.add(from);
        PreferenceManager.getDefaultSharedPreferences(c).edit().putStringSet(PREF_ALLOWED, apps).apply();
    }

    /** The name the player knows the app {@code from} by. */
    static String label(Context c, String from) {
        if (from == null) return c.getString(R.string.agvn_nc_outside_unknown);
        try {
            PackageManager apps = c.getPackageManager();
            return apps.getApplicationLabel(apps.getApplicationInfo(from, 0)).toString();
        } catch (PackageManager.NameNotFoundException e) {
            return from;
        }
    }
}
