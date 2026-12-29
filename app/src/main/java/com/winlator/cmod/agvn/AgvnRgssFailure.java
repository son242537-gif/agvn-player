/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;

import com.winlator.cmod.R;
import com.winlator.cmod.SettingsFragment;
import com.winlator.cmod.core.FileUtils;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Pattern;

/** What an RPG Maker game on "Chạy nhẹ" that stopped on an error says (AgvnRgssActivity), and where the error stays. */
final class AgvnRgssFailure {
    /**
     * mkxp-z names the script's line ("Script 'Scene_Map' line 27: …"), Ruby's backtrace its frames (":27:in `…'"). A
     * script Ruby 3.1 cannot read at all, as one with Ruby 1.8's "when 1: …", has neither: "Script '' line e:
     * SyntaxError occurred."
     */
    private static final Pattern SCRIPT =
            Pattern.compile("Script '[^']*' line (\\d+|\\w: SyntaxError)|:\\d+:in [`']");
    /** What only Windows has: a DLL of the game called through Win32API, which Wine runs and mkxp-z cannot. */
    private static final Pattern WINDOWS_ONLY = Pattern.compile("(?i)win32api|\\.dll\\b|miniffi|dlopen|loadlibrary");
    /** The frames of a backtrace shown at each end. */
    static final int ENDS = 10;
    /** How much of the error the dialog shows: the message and twice ENDS frames. */
    private static final int SHOWN = 2400;

    private AgvnRgssFailure() {}

    /**
     * A script of the game stopped on a Ruby error and said where, not for a DLL only Windows has, nor for an RTP the
     * phone lacks: RGSS on Windows runs the same script, so Windows rarely gets further.
     */
    static boolean scriptError(String error, AgvnRgssConfig config) {
        return SCRIPT.matcher(error).find() && !WINDOWS_ONLY.matcher(error).find() && !missingRtp(error, config);
    }

    private static boolean missingRtp(String error, AgvnRgssConfig config) {
        boolean missingFile = error.contains("ENOENT") || error.contains("No such file") || error.contains("Unable to find");
        return missingFile && config != null && !config.missingRtp.isEmpty();
    }

    /**
     * A missing file while an RTP the game asks for is not on the phone: how to add that RTP, by "Tải RTP" when it is
     * one the app can download from its maker ({@link AgvnRtp}). Else the error itself.
     */
    static String message(Context context, String error, AgvnRgssConfig config) {
        return message(context, error, config, false, false);
    }

    /**
     * As above. {@code offerOldRuby}: a script error that the Ruby the game's engine had may not have
     * ({@link AgvnRgssRuby}); {@code oldRubyGaveUp}: this run was on that Ruby and got no further, which is said first.
     */
    static String message(Context context, String error, AgvnRgssConfig config, boolean offerOldRuby,
            boolean oldRubyGaveUp) {
        String brief = brief(error, context.getString(R.string.agvn_rgss_frames_left_out));
        String first = brief.length() > SHOWN ? brief.substring(0, SHOWN) + "…" : brief;
        if (missingRtp(error, config)) {
            String name = config.missingRtp.get(0);
            File folder = new File(new File(SettingsFragment.DEFAULT_WINLATOR_PATH, AgvnRgssConfig.RTP_FOLDER), name);
            int how = AgvnRtp.idFor(config.rgss, name) != null ? R.string.agvn_rtp_missing
                    : R.string.agvn_rgss_missing_rtp;
            return context.getString(how, name, folder.getPath()) + "\n\n" + first;
        }
        int intro = !scriptError(error, config) ? R.string.agvn_rgss_failed_message
                : offerOldRuby ? R.string.agvn_rgss_script_failed_old_ruby : R.string.agvn_rgss_script_failed;
        String note = oldRubyGaveUp ? context.getString(R.string.agvn_rgss_old_ruby_no_help) + "\n\n" : "";
        return note + context.getString(intro) + "\n\n" + first;
    }

    /**
     * {@code error} with a long backtrace cut to its first and last {@link #ENDS} frames, a line saying how many are
     * left out ({@code leftOut}, a format with their number) between: a SystemStackError's thousands of frames repeat
     * the same few, and only the last ones say which script started it (report of 04/11/2026, "stack level too deep"
     * at "(eval) line 159" and nothing else). mkxp-z writes the first frame after the message, the others each on a
     * line starting with "\tfrom ".
     */
    static String brief(String error, String leftOut) {
        String[] lines = error.split("\n", -1);
        int from = 0;
        while (from < lines.length && !lines[from].startsWith("\tfrom ")) from++;
        int to = from;
        while (to < lines.length && lines[to].startsWith("\tfrom ")) to++;
        int left = to - from - (2 * ENDS - 1); // the first frame is the line before the first "\tfrom "
        if (left <= 0) return error;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lines.length; i++) {
            if (i == from + ENDS - 1) sb.append('\t').append(String.format(leftOut, left)).append('\n');
            if (i >= from + ENDS - 1 && i < to - ENDS) continue;
            sb.append(lines[i]).append(i < lines.length - 1 ? "\n" : "");
        }
        return sb.toString();
    }

    /**
     * Asks what to do about {@code error}. A script error offers "Gửi nhật ký" first and Windows only as a try: report
     * of 21/10/2026, the player took "Chạy bằng Windows" for an OK, and the game moved to Wine for good and stayed
     * black. Anything else offers Windows first. After the logs are sent, the same question comes back.
     * <p>A game that stopped for a file of an RTP the phone lacks, when that RTP is one its maker gives away
     * ({@link AgvnRtp}): the first choice is to download it, then Windows, and the logs stay in the game's ⋮ menu.
     */
    static void ask(Activity a, String error, AgvnRgssConfig config, boolean windows, Runnable toWindows,
            Runnable close) {
        ask(a, error, config, config != null ? config.gameDir : null, windows, toWindows, close);
    }

    /** As above, for a game in {@code gameDir} with no RGSS config: one EasyRPG Player ran (AgvnEasyRpgActivity). */
    static void ask(Activity a, String error, AgvnRgssConfig config, File gameDir, boolean windows,
            Runnable toWindows, Runnable close) {
        ask(a, error, config, gameDir, windows, toWindows, close, null, false);
    }

    /**
     * As above. {@code tryOldRuby}, when not null: the first choice of a script error is to run the game again on the
     * Ruby its engine had, then the logs; Windows comes back if that Ruby does no better. {@code oldRubyGaveUp}: it
     * did no better, and the message says the game is back on the Ruby it had.
     */
    static void ask(Activity a, String error, AgvnRgssConfig config, File gameDir, boolean windows,
            Runnable toWindows, Runnable close, Runnable tryOldRuby, boolean oldRubyGaveUp) {
        boolean script = scriptError(error, config);
        String gameName = a.getIntent().getStringExtra("shortcut_name");
        Runnable again = () -> ask(a, error, config, gameDir, windows, toWindows, close, tryOldRuby, oldRubyGaveUp);
        Runnable logs = () -> AgvnLogShare.share(a, gameName, gameDir, again);
        AlertDialog.Builder b = new AlertDialog.Builder(a, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle(R.string.agvn_rgss_failed_title)
                .setMessage(message(a, error, config, script && tryOldRuby != null, oldRubyGaveUp))
                .setNegativeButton(R.string.agvn_close, (d, w) -> close.run())
                .setCancelable(false);
        AgvnRtpRecipe rtp = !missingRtp(error, config) ? null
                : AgvnRtp.forMissing(a, config.rgss, config.missingRtp.get(0));
        if (rtp != null) {
            File root = new File(SettingsFragment.DEFAULT_WINLATOR_PATH, AgvnRgssConfig.RTP_FOLDER);
            b.setPositiveButton(AgvnRtpDialog.button(a, rtp), (d, w) -> AgvnRtpDialog.offer(a, rtp,
                    new File(root, rtp.name), close, again));
            if (windows) b.setNeutralButton(R.string.agvn_runner_confirm_yes, (d, w) -> toWindows.run());
            else b.setNeutralButton(R.string.agvn_fix_send_logs, (d, w) -> logs.run());
        } else if (script && tryOldRuby != null) {
            b.setPositiveButton(R.string.agvn_rgss_try_old_ruby, (d, w) -> tryOldRuby.run());
            b.setNeutralButton(R.string.agvn_fix_send_logs, (d, w) -> logs.run());
        } else if (script) {
            b.setPositiveButton(R.string.agvn_fix_send_logs, (d, w) -> logs.run());
            if (windows) b.setNeutralButton(R.string.agvn_rgss_try_windows, (d, w) -> toWindows.run());
        } else {
            if (windows) b.setPositiveButton(R.string.agvn_runner_confirm_yes, (d, w) -> toWindows.run());
            b.setNeutralButton(R.string.agvn_fix_send_logs, (d, w) -> logs.run());
        }
        AgvnWholeButtons.show(b.create());
    }

    /**
     * Keeps the error where "Gửi nhật ký" in the game's ⋮ menu finds it: a session folder of AGVN-Player/logs/<game>,
     * with the files agvn_files.rb found under another spelling or did not find (AgvnRgssFiles.FILES_LOG).
     */
    static void saveLog(String gameName, String error, AgvnRgssConfig config) {
        File dir = new File(new File(AgvnSessionLog.root(), AgvnLogFolders.safeName(gameName)),
                new SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(new Date()));
        if (config == null || !dir.mkdirs()) return;
        FileUtils.writeString(new File(dir, AgvnSessionLog.SUMMARY), "runner=rgss (mkxp-z)\nruby=" + config.ruby
                + "\nrgss=" + config.rgss + "\ngame="
                + config.gameDir + "\nrtp=" + config.rtpDirs + "\nmissingRtp=" + config.missingRtp + "\nend=error\n");
        FileUtils.writeString(new File(dir, "loi-game.txt"), error);
        String files = config.filesLog != null
                ? AgvnRgssConfig.filesLogOf(FileUtils.readString(config.filesLog), config.gameDir) : null;
        if (files != null) FileUtils.writeString(new File(dir, AgvnRgssFiles.FILES_LOG), files);
    }
}
