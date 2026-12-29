/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Properties;

/**
 * The codes of the logs last sent to AGVN ({@link AgvnLogSent}), each with when it went and of which game. The code was
 * shown once and kept nowhere, while the send box says to give it to AGVN to have the log deleted; and a player who
 * turned the phone during the send in Big Picture, which is made anew then, never saw it. "Gửi nhật ký" shows them again
 * ({@link AgvnLogShare}; on the set-up screen {@link AgvnLogSend}). A file of its own: the "Chạy nhẹ" engines send from
 * their own processes. Pure Java but the Context.
 */
final class AgvnLogCodes {
    static final int KEPT = 5;
    private static final String SENT = "sent";

    private AgvnLogCodes() {}

    /** The log of {@code game} went and the relay gave it {@code code}, "" for none. Not on the UI thread. */
    static void keep(Context c, String code, String game) {
        keep(file(c), code, new Date(), game);
    }

    static void keep(File file, String code, Date at, String game) {
        if (code.isEmpty()) return; // a relay from before the codes
        StringBuilder sent = new StringBuilder(code).append(" · ")
                .append(new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ROOT).format(at)).append(" · ").append(game);
        String[] before = recent(file).split("\n");
        for (int i = 0; i < before.length && i < KEPT - 1; i++)
            if (!before[i].isEmpty()) sent.append('\n').append(before[i]);
        Properties props = new Properties();
        props.setProperty(SENT, sent.toString());
        File dir = file.getParentFile();
        if (dir != null) dir.mkdirs();
        AgvnPropsFile.store(props, file, "AGVN Player: the codes of the logs last sent");
    }

    /** The {@link #KEPT} last ones, the newest first, one a line: "K7M2QX · 2026-12-29 14:05 · Toeha". "" for none. */
    static String recent(Context c) {
        return recent(file(c));
    }

    static String recent(File file) {
        return AgvnPropsFile.load(file).getProperty(SENT, "");
    }

    private static File file(Context c) {
        return new File(c.getFilesDir(), "agvn/log-codes.properties");
    }
}
