/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.R;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import java.util.regex.Pattern;

/** Validation rules for {@link AgvnProfile} v1. Pure Java so it runs in JVM unit tests. */
public final class AgvnProfileValidator {
    static final Pattern SAFE_VALUE = Pattern.compile("^[A-Za-z0-9_\\-=./:,+]*$");
    /**
     * An env value may also hold a backslash, for a Windows path ("F:\\AGVN\\Game\\_kiem"): the game's variables go
     * to Wine as a list, never through a shell, and a value has no space to start another variable with. Arguments
     * keep {@link #SAFE_VALUE}: the command line reads a backslash as an escape.
     */
    static final Pattern ENV_VALUE = Pattern.compile("^[A-Za-z0-9_\\-=./:,+\\\\]*$");
    static final Pattern ENV_KEY = Pattern.compile("^[A-Za-z_][A-Za-z0-9_]*$");
    static final Pattern RESOLUTION = Pattern.compile("^(\\d{3,4})x(\\d{3,4})$");
    static final Pattern INI_SECTION = Pattern.compile("^(/Script/[A-Za-z0-9_.]+|SystemSettings|ConsoleVariables|TextureStreaming)$");
    static final Pattern INI_KEY = Pattern.compile("^[A-Za-z0-9_.]+$");

    private AgvnProfileValidator() {}

    /**
     * Checks every rule and returns the exe path (relative to {@code gameDir}, '/' separated) that should be
     * launched. UE games are switched to their *-Win64-Shipping.exe when the profile names another exe.
     */
    public static String validate(AgvnProfile p, File gameDir) throws AgvnProfileException {
        if (p.schemaVersion != AgvnProfile.SCHEMA_VERSION)
            throw new AgvnProfileException("Phiên bản profile " + p.schemaVersion + " không được hỗ trợ (cần schemaVersion = 1).");
        String name = AgvnProfile.cleanName(p.name); // also the shortcut's file name (AgvnProfile.FORBIDDEN)
        if (name.isEmpty()) throw new AgvnProfileException("Tên game (name) trống.");
        if (name.length() > 80)
            throw new AgvnProfileException("Tên game (name) dài " + name.length() + " ký tự, tối đa 80: " + name);
        p.name = name;
        check(p, gameDir);
        String exe = resolveExe(p, gameDir);
        // the whole path: the entry's command is cut at its last "wine ", so a parent folder ("/Download/wine games/X")
        // added the game and then it could not start
        for (File f = new File(gameDir, exe).getAbsoluteFile(); f != null; f = f.getParentFile())
            if (f.getName().contains("wine "))
                throw new AgvnProfileException("Đường dẫn tới game không được chứa chữ \"wine \" (viết thường, có dấu cách): " + f,
                        R.string.agvn_nc_add_wine_path, f.getName());
        return exe;
    }

    /**
     * Every rule but the name's, for a whole profile or for one entry alone ({@link AgvnProfileMend}). Without
     * {@code gameDir} the files a profile names are not looked for.
     */
    static void check(AgvnProfile p, File gameDir) throws AgvnProfileException {
        checkArgs(p);
        checkEnv(p);
        AgvnProfileSettings.validate(p);
        checkResolution(p.resolution);
        checkFps(p.fpsLimit);
        checkPool(p.texturePool);
        if (p.weakDevice != null) {
            checkResolution(p.weakDevice.resolution);
            checkFps(p.weakDevice.fpsLimit);
            checkPool(p.weakDevice.texturePool);
        }
        if (p.controls != null && AgvnProfileControls.isFile(p.controls)) { // the game's own keys (AgvnProfileControls)
            String problem = gameDir != null ? AgvnProfileControls.problem(gameDir, p.controls) : null;
            if (problem != null) throw new AgvnProfileException(problem);
        } else if (p.controls != null && !AgvnLayouts.isKind(p.controls)) {
            throw new AgvnProfileException("Bộ phím (controls) phải là một trong: " + String.join(", ", AgvnLayouts.KINDS)
                    + ", hoặc tên tệp .icp trong thư mục game: " + p.controls);
        }
        if (!AgvnHtmlGame.isValidRunner(p.runner))
            throw new AgvnProfileException("Cách chạy (runner) phải là html, renpy, rgss, godot hoặc wine: " + p.runner);
        if (!AgvnLocale.isValid(p.locale))
            throw new AgvnProfileException("Ngôn ngữ (locale) phải có dạng ja_JP hoặc ja_JP.UTF-8: " + p.locale);
        for (Map.Entry<String, Map<String, String>> section : p.ueEngineIni.entrySet()) {
            if (!INI_SECTION.matcher(section.getKey()).matches() || section.getValue() == null)
                throw new AgvnProfileException("Mục Engine.ini không được phép: " + section.getKey());
            for (Map.Entry<String, String> kv : section.getValue().entrySet()) {
                if (!INI_KEY.matcher(kv.getKey()).matches() || kv.getValue() == null || !SAFE_VALUE.matcher(kv.getValue()).matches())
                    throw new AgvnProfileException("Khóa Engine.ini không hợp lệ: " + kv.getKey());
            }
        }
        String exe = exeOf(p);
        if (gameDir != null && !exe.isEmpty()) checkExe(exe, gameDir, p.picked);
    }

    private static String exeOf(AgvnProfile p) {
        return p.exe != null ? p.exe.trim().replace('\\', '/') : "";
    }

    private static void checkExe(String exe, File gameDir, boolean picked) throws AgvnProfileException {
        if (exe.startsWith("/") || exe.matches("^[A-Za-z]:.*") || exe.contains(".."))
            throw new AgvnProfileException("Đường dẫn exe phải nằm trong thư mục game: " + exe);
        if (!picked && !GameExeResolver.isExe(exe))
            throw new AgvnProfileException("File chạy phải là .exe: " + exe);
        File file = new File(gameDir, exe);
        if (!isInside(file, gameDir)) throw new AgvnProfileException("Đường dẫn exe phải nằm trong thư mục game: " + exe);
        if (!file.isFile()) throw new AgvnProfileException("Không tìm thấy file chạy: " + exe, R.string.agvn_nc_add_exe_gone, exe);
    }

    /** The exe to start, for a profile that passed {@link #check}. */
    private static String resolveExe(AgvnProfile p, File gameDir) throws AgvnProfileException {
        GameExeResolver.Engine engine = GameExeResolver.detectEngine(gameDir);
        String suggested = GameExeResolver.resolveExe(gameDir, engine);
        String exe = exeOf(p);
        if (exe.isEmpty()) {
            if (suggested != null) return suggested;
            // a copy made for phones without the .exe: "Chạy nhẹ" runs it, the placeholder is never started
            if (AgvnLightGame.canRun(gameDir, engine)) return AgvnLightGame.placeholderExe(gameDir, engine);
            throw new AgvnProfileException("Không tìm thấy file .exe để chạy.", R.string.agvn_nc_add_no_exe, "");
        }
        if (engine == GameExeResolver.Engine.UNREAL && GameExeResolver.isExe(exe) && !exe.toLowerCase().endsWith("-shipping.exe")
                && suggested != null) return suggested;
        return exe;
    }

    static boolean isInside(File file, File dir) {
        try {
            String d = dir.getCanonicalPath() + File.separator;
            return file.getCanonicalPath().startsWith(d);
        } catch (IOException e) {
            return false;
        }
    }

    /** The env and dllOverrides rules alone (AgvnProfileEnv reads them again at each start). */
    /** The profile's args: each one of safe characters only (read again at each start, AgvnProfileEnv). */
    static void checkArgs(AgvnProfile p) throws AgvnProfileException {
        for (String arg : p.args) {
            if (arg == null || !SAFE_VALUE.matcher(arg).matches())
                throw new AgvnProfileException("Tham số chạy (args) có ký tự không an toàn: " + arg);
        }
    }

    static void checkEnv(AgvnProfile p) throws AgvnProfileException {
        for (Map.Entry<String, String> e : p.env.entrySet()) {
            String v = e.getValue();
            if (!ENV_KEY.matcher(e.getKey()).matches() || v == null || !ENV_VALUE.matcher(v).matches())
                throw new AgvnProfileException("Biến môi trường (env) không an toàn: " + e.getKey() + " (tên chỉ gồm "
                        + "chữ, số, _; giá trị chỉ gồm chữ, số và _ - = . / \\ : , +, không có dấu cách)");
        }
        for (Map.Entry<String, String> e : p.dllOverrides.entrySet()) {
            if (!GameDllOverrides.isValid(e.getKey(), e.getValue()))
                throw new AgvnProfileException("dllOverrides không hợp lệ: " + e.getKey() + " = " + e.getValue()
                        + " (chỉ dùng n, b, n,b, b,n; \"d\" hoặc \"\" để tắt DLL)");
        }
    }

    private static void checkResolution(String res) throws AgvnProfileException {
        if (res == null) return;
        java.util.regex.Matcher m = RESOLUTION.matcher(res);
        if (!m.matches()) throw new AgvnProfileException("Độ phân giải phải có dạng RỘNGxCAO, ví dụ 1280x720: " + res);
        int w = Integer.parseInt(m.group(1)), h = Integer.parseInt(m.group(2));
        if (w < 640 || w > 3840 || h < 360 || h > 2160)
            throw new AgvnProfileException("Độ phân giải ngoài khoảng cho phép (640x360 – 3840x2160): " + res);
    }

    private static void checkFps(Integer fps) throws AgvnProfileException {
        if (fps == null || fps == 0) return;
        if (fps < 15 || fps > 120) throw new AgvnProfileException("Giới hạn FPS phải từ 15 đến 120 (hoặc 0 = không giới hạn): " + fps);
    }

    private static void checkPool(Integer pool) throws AgvnProfileException {
        if (pool == null || pool == 0) return;
        if (pool < 128 || pool > 4096) throw new AgvnProfileException("Texture pool phải từ 128 đến 4096 MB: " + pool);
    }
}
