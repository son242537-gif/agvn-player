/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

/**
 * The pid of a process the app started: Process.pid(), which Android has from API 37.2 on, else the hidden field older
 * versions keep it in, which Android 18 blocks. Neither: -1, and the session log says so. The process runs all the
 * same: its output and its end must still be read (ProcessHelper.exec), as they need no pid.
 */
public final class AgvnProcessPid {
    private static final String TAG = "AGVN";

    private AgvnProcessPid() {}

    /** Never throws. */
    public static int of(Process process) {
        int pid = of(process, method());
        if (pid <= 0) {
            Log.w(TAG, "no pid for " + process);
            AgvnSessionLog.event("Android không cho app biết số tiến trình vừa mở (không có Process.pid(), trường ẩn bị"
                    + " chặn): app vẫn đọc nhật ký và biết khi nó kết thúc");
        }
        return pid;
    }

    /** Process.pid(), looked up by name: the SDK the app is built with has no such method yet. */
    private static Method method() {
        try {
            return Process.class.getMethod("pid");
        } catch (NoSuchMethodException older) {
            return null;
        }
    }

    /** {@code method}: null on an Android without Process.pid(). */
    static int of(Process process, Method method) {
        if (method != null) {
            try {
                return ((Number) method.invoke(process)).intValue();
            } catch (IllegalAccessException | InvocationTargetException | RuntimeException e) {
                Log.w(TAG, "Process.pid() failed", e);
            }
        }
        try {
            Field field = process.getClass().getDeclaredField("pid");
            field.setAccessible(true);
            return field.getInt(process);
        } catch (ReflectiveOperationException | RuntimeException blocked) {
            return -1;
        }
    }
}
