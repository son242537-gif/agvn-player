/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.app.ActivityManager;
import android.app.ApplicationExitInfo;
import android.content.Context;
import android.os.Build;
import android.util.Log;

import java.io.IOException;
import java.io.InputStream;

/** Why the app process ended, from Android's exit records, in words for the session summary. */
final class AgvnExitReason {
    private static final String TAG = "AGVN";

    private AgvnExitReason() {}

    /** How the app process ended after {@code startMs}, from Android's records (Android 11+). */
    static String after(Context context, long startMs) {
        Exit exit = exit(context, startMs);
        if (exit == null) return "App dừng giữa phiên, không rõ lý do";
        return describe(exit.cause()) + " (reason=" + exit.reason + ", importance=" + exit.importance + " – "
                + importance(exit.importance) + ", " + exit.description + ")";
    }

    /** The end of the app process as Android recorded it. */
    static final class Exit {
        final int reason, importance;
        final String description;
        /** A native crash's tombstone in words ({@link AgvnTombstone}), or null. */
        final String tombstone;

        Exit(int reason, int importance, String description) {
            this(reason, importance, description, null);
        }

        Exit(int reason, int importance, String description, String tombstone) {
            this.reason = reason;
            this.importance = importance;
            this.description = description;
            this.tombstone = tombstone;
        }

        /**
         * The reason, one number for Android 17's limit on an app's RAM ({@link AgvnRamLimit}): it has a reason of its own
         * from QPR2 (API 37.2) on; before that it is "other", with "MemoryLimiter:AnonSwap" in the description.
         */
        int cause() {
            return description != null && description.contains("MemoryLimiter") ? AgvnEvidence.REASON_RAM_LIMIT : reason;
        }
    }

    /** The first end of the app process after {@code startMs} (Android 11+), or null when unknown. */
    static Exit exit(Context context, long startMs) {
        return exit(context, startMs, 0);
    }

    /**
     * As {@link #exit(Context, long)} for one process ({@code pid}, 0 for any): a "Chạy nhẹ" runner's own, with its
     * tombstone when it crashed in native code (Android 12+).
     */
    static Exit exit(Context context, long startMs, int pid) {
        if (Build.VERSION.SDK_INT < 30 || startMs <= 0) return null;
        try {
            ActivityManager am = context.getSystemService(ActivityManager.class);
            ApplicationExitInfo first = null; // the list is newest first; the session ended with the oldest one after it began
            for (ApplicationExitInfo info : am.getHistoricalProcessExitReasons(context.getPackageName(), Math.max(0, pid), 16))
                if (info.getTimestamp() >= startMs) first = info;
            if (first == null) return null;
            String tombstone = null;
            if (pid > 0 && Build.VERSION.SDK_INT >= 31 && first.getReason() == ApplicationExitInfo.REASON_CRASH_NATIVE) {
                try (InputStream trace = first.getTraceInputStream()) {
                    if (trace != null) tombstone = AgvnTombstone.read(trace);
                } catch (IOException e) {
                    Log.w(TAG, "tombstone not readable", e);
                }
            }
            return new Exit(first.getReason(), first.getImportance(), first.getDescription(), tombstone);
        } catch (RuntimeException e) {
            Log.w(TAG, "exit reasons not readable", e);
            return null;
        }
    }

    static String describe(int reason) {
        switch (reason) {
            case 3: return "Android tắt app vì thiếu RAM (LOW_MEMORY)";
            case 4: return "App bị lỗi Java (CRASH)";
            case 5: return "App bị lỗi mã máy (CRASH_NATIVE)";
            case 6: return "App bị treo (ANR)";
            case 2: return "Hệ thống tắt app (SIGKILL): do vuốt tắt app, hoặc HyperOS dọn app khi chuyển sang app khác";
            case 10: return "Người dùng tắt app (USER_REQUESTED)";
            case 1: return "App tự thoát (EXIT_SELF)";
            // a game left running behind another app is what Android counts as too much: its CPU, mostly
            case 9: return "Android tắt app vì dùng quá nhiều tài nguyên, thường là CPU lúc chạy nền"
                    + " (EXCESSIVE_RESOURCE_USAGE)";
            case 7: return "App không khởi động được (INITIALIZATION_FAILURE)";
            case 8: return "Quyền của app vừa bị đổi nên Android tắt app (PERMISSION_CHANGE)";
            case 11: return "App bị buộc dừng trong Cài đặt của máy (USER_STOPPED)";
            case 12: return "Một thành phần hệ thống mà app dùng đã chết (DEPENDENCY_DIED)";
            case 14: return "Android tắt app lúc đang đóng băng app chạy nền (FREEZER)";
            case 16: return "App vừa được cập nhật (PACKAGE_UPDATED)";
            case 17: return "Android tắt app vì app dùng quá mức RAM máy cho phép (MEMORY_LIMITER)";
            case 18: return "Android tắt app vì app dùng tài nguyên khác thường (ANOMALY)";
            default: return "Lý do khác (" + reason + ")";
        }
    }

    /** Android's importance of the app when it ended, in words. */
    static String importance(int importance) {
        if (importance <= 100) return "app đang mở";
        if (importance <= 125) return "chạy nền có thông báo giữ app";
        if (importance < 300) return "app vẫn hiện trên màn hình";
        return "chạy nền, không được giữ";
    }
}
