/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.net.Uri;
import android.provider.Settings;

import androidx.core.content.FileProvider;

import com.winlator.cmod.R;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;

/**
 * Downloads and checks AGVN Player updates from this repository's GitHub releases. Nothing about the phone is sent:
 * the app only reads agvn-update.txt and the APK it names. The APK must match the size and SHA-256 in that file,
 * be AGVN Player, be newer, and be signed with the same key as the installed app before Android is asked to install it.
 */
public final class AgvnUpdater {
    static final String DIR = "updates";
    private static final int TIMEOUT_MS = 20_000;

    private AgvnUpdater() {}

    /** The newest release, or null when none is published yet; a server's error in Vietnamese. */
    public static AgvnUpdateInfo fetch() throws IOException {
        return fetch(null);
    }

    /**
     * {@link #fetch()}, a server's error for the player in {@code context}'s language (null: Vietnamese). With "Nhận
     * bản thử" on, the test build when it is the newer one; a test build that cannot be read is no error.
     */
    public static AgvnUpdateInfo fetch(Context context) throws IOException {
        AgvnUpdateInfo stable = AgvnUpdateInfo.parse(getText(context, AgvnUpdateInfo.LATEST_URL));
        if (context == null || !wantsBeta(context)) return stable;
        AgvnUpdateInfo beta = null;
        try {
            beta = AgvnUpdateInfo.parse(getText(context, AgvnUpdateInfo.BETA_URL));
        } catch (IOException e) {
            android.util.Log.i("AGVN", "test build not read: " + e.getMessage());
        }
        return AgvnUpdateInfo.newest(stable, beta != null && beta.isBeta() ? beta : null);
    }

    /** True when the player turned "Nhận bản thử" on (off unless they did). */
    public static boolean wantsBeta(Context context) {
        return androidx.preference.PreferenceManager.getDefaultSharedPreferences(context)
                .getBoolean(AgvnUpdateDialogs.PREF_BETA, false);
    }

    public static long installedCode(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).getLongVersionCode();
        } catch (PackageManager.NameNotFoundException e) {
            return 0;
        }
    }

    public static String installedName(Context context) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException e) {
            return "?";
        }
    }

    public static File apkFile(Context context, AgvnUpdateInfo info) {
        return apkFile(context, info.versionCode);
    }

    static File apkFile(Context context, long versionCode) {
        return new File(new File(context.getCacheDir(), DIR), "AGVN-Player-" + versionCode + ".apk");
    }

    /** Frees the space of downloads that are installed already (or not ours); a newer partial one stays for resuming. */
    public static void cleanupInstalled(Context context) {
        long installed = installedCode(context);
        File[] files = new File(context.getCacheDir(), DIR).listFiles();
        if (files == null) return;
        for (File f : files) {
            java.util.regex.Matcher m = java.util.regex.Pattern.compile("AGVN-Player-(\\d{1,9})\\.apk(\\.va|\\.moi)?").matcher(f.getName());
            boolean leftOver = f.getName().endsWith(".moi") && AgvnUpdateDownload.running() == null; // AgvnUpdatePatch.built
            if (!m.matches() || Long.parseLong(m.group(1)) <= installed || leftOver) f.delete();
        }
    }

    /** Before a download: all but this version's own go, so only one APK takes space. */
    static void cleanupExcept(Context context, File keep) {
        File[] files = new File(context.getCacheDir(), DIR).listFiles();
        if (files == null) return;
        for (File f : files) if (!f.equals(keep) && !f.equals(AgvnUpdatePatch.file(keep))) f.delete();
    }

    /** The APK of the version on the phone: Android keeps the file it was given. */
    static File installedApk(Context context) {
        return new File(context.getPackageCodePath());
    }

    /**
     * Downloads (resuming a cut-off download) and checks the APK; with {@code patch}, only that, and the whole APK when
     * the patch does not do. Throws with a message for the player, or {@link AgvnPartFetch.Stopped} when the player
     * cancelled it.
     */
    static void download(Context context, AgvnUpdateInfo info, AgvnUpdateInfo.Patch patch, File apk, AgvnUpdateFetch fetch,
            AgvnUpdatePatch.Steps steps) throws IOException {
        apk.getParentFile().mkdirs();
        try {
            if (patch != null) AgvnUpdatePatch.build(installedApk(context), patch, info, apk, fetch, steps);
            fetch.download(info.apkUrl, info.size, apk, steps); // brings nothing when the patch made it whole
        } catch (AgvnPartFetch.Stopped e) {
            throw e;
        } catch (AgvnPartFetch.Refused e) {
            throw new IOException(e.status == 0 ? context.getString(R.string.agvn_ui_agvn2_update_damaged)
                    : context.getString(R.string.agvn_ui_agvn2_update_server_error, e.status), e);
        } catch (IOException e) {
            throw new IOException(context.getString(e instanceof AgvnUpdateFetch.WaitedOut && AgvnPartDialog.metered(context)
                    ? R.string.agvn_nc_update_no_wifi : AgvnPartDialog.why(e) == R.string.agvn_part_write
                    ? R.string.agvn_nc_update_no_write : R.string.agvn_nc_update_cut), e);
        }
        if (!fetch.verify(apk, info.size, info.sha256)) {
            apk.delete();
            throw new IOException(context.getString(R.string.agvn_ui_agvn2_update_damaged));
        }
        checkPackage(context, info, apk);
    }

    private static void checkPackage(Context context, AgvnUpdateInfo info, File apk) throws IOException {
        PackageManager pm = context.getPackageManager();
        PackageInfo update = pm.getPackageArchiveInfo(apk.getPath(), PackageManager.GET_SIGNING_CERTIFICATES);
        if (update == null || !context.getPackageName().equals(update.packageName) || update.getLongVersionCode() != info.versionCode) {
            apk.delete();
            throw new IOException(context.getString(R.string.agvn_ui_agvn2_update_not_agvn, info.versionName));
        }
        try {
            PackageInfo self = pm.getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNING_CERTIFICATES);
            Signature[] mine = self.signingInfo != null ? self.signingInfo.getApkContentsSigners() : null;
            Signature[] theirs = update.signingInfo != null ? update.signingInfo.getApkContentsSigners() : null;
            // Android refuses an update with another key anyway; saying so here is clearer than its "App not installed"
            if (mine != null && theirs != null && !Arrays.equals(mine, theirs))
                throw new IOException(context.getString(R.string.agvn_ui_agvn2_update_other_key));
        } catch (PackageManager.NameNotFoundException ignored) {}
    }

    /** False until the player allows AGVN Player to install apps ("Cài ứng dụng không rõ nguồn gốc"). */
    public static boolean canInstall(Context context) {
        return context.getPackageManager().canRequestPackageInstalls();
    }

    public static Intent allowInstallIntent(Context context) {
        return new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.getPackageName()));
    }

    /** Opens Android's installer on the checked APK; Android asks the player to confirm the update. */
    public static Intent installIntent(Context context, File apk) {
        Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".tileprovider", apk);
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setDataAndType(uri, "application/vnd.android.package-archive");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        return intent;
    }

    static String sha256(File file) throws IOException {
        try (InputStream in = new FileInputStream(file)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[256 * 1024];
            for (int n; (n = in.read(buf)) != -1; ) digest.update(buf, 0, n);
            StringBuilder hex = new StringBuilder();
            for (byte b : digest.digest()) hex.append(String.format(java.util.Locale.ROOT, "%02x", b));
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    /** The text at {@code url}, or null when nothing is published there (404). */
    private static String getText(Context context, String url) throws IOException {
        byte[] bytes = getBytes(context, url, 64 * 1024, false);
        return bytes == null ? null : new String(bytes, StandardCharsets.UTF_8);
    }

    /**
     * What is at {@code url}, or null when nothing is published there (404). Reading stops once {@code limit} bytes
     * are in; {@code whole} then refuses the file instead of handing over its beginning.
     */
    static byte[] getBytes(Context context, String url, int limit, boolean whole) throws IOException {
        HttpURLConnection c = open(url);
        try {
            int status = c.getResponseCode();
            if (status == HttpURLConnection.HTTP_NOT_FOUND) return null;
            if (status != HttpURLConnection.HTTP_OK) throw new IOException(context != null
                    ? context.getString(R.string.agvn_ui_agvn2_update_server_error, status) : "máy chủ trả lỗi " + status);
            try (InputStream in = c.getInputStream()) {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1 && out.size() < limit) out.write(buf, 0, n);
                if (whole && n != -1) throw new IOException("the file at " + url + " is over " + limit + " bytes");
                return out.toByteArray();
            }
        } finally {
            c.disconnect();
        }
    }

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(TIMEOUT_MS);
        c.setReadTimeout(TIMEOUT_MS);
        c.setInstanceFollowRedirects(true); // GitHub sends release files from another https host
        c.setUseCaches(false);
        // Android's own agent names the phone's model and build ("Dalvik/2.1.0 (Linux; U; Android 16; <model>
        // Build/<id>)"): the update check sends nothing about the device
        c.setRequestProperty("User-Agent", "AGVN-Player");
        return c;
    }
}
