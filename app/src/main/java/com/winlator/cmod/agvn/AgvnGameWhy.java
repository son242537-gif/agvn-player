/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.R;

import java.io.FileNotFoundException;
import java.io.IOException;

/**
 * Why "Tải game từ đường dẫn" did not get a file, in the player's words: the host no longer has it, the host wants
 * a captcha (only a browser can answer one), what arrived was not the host's file, the phone could not write it, or
 * there was no way to the host. Pure Java but the string ids.
 */
final class AgvnGameWhy {
    private AgvnGameWhy() {}

    /** The string for {@code e}; the one for an unknown answer of the host takes its HTTP status. */
    static int of(IOException e) {
        if (e instanceof AgvnGameFetch.Refused) {
            AgvnGameFetch.Refused r = (AgvnGameFetch.Refused) e;
            String reason = r.reason == null ? "" : r.reason;
            if (reason.equals(AgvnGameJob.DAMAGED) || reason.equals(AgvnGameFetch.CHANGED)) {
                return R.string.agvn_link_err_damaged;
            }
            if (r.status == 404 || reason.contains("not_found")) return R.string.agvn_link_err_not_found;
            if (r.status == 403 || reason.contains("captcha")) return R.string.agvn_link_err_captcha;
            return R.string.agvn_link_err_server;
        }
        String said = e == null || e.getMessage() == null ? "" : e.getMessage();
        boolean disk = e instanceof FileNotFoundException || said.contains("ENOSPC") || said.contains("EACCES")
                || said.contains("No space") || said.contains("part file");
        return disk ? R.string.agvn_link_err_write : R.string.agvn_link_err_network;
    }
}
