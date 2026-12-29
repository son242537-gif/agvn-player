package com.winlator.cmod.core;

import android.content.Context;
import android.util.Log;

import com.winlator.cmod.xenvironment.ImageFs;
import com.winlator.cmod.xenvironment.ImageFsInstaller;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

public abstract class ProtonPackageManager {
    private static final String TAG = "ProtonPackageManager";
    public static final String DEFAULT_IDENTIFIER = "proton-9.0-arm64ec";
    private static final String RELEASE_BASE_URL = "https://github.com/Other-backup/winlator-imagefs/releases/download/protons-zst-latest/";
    private static final String RELEASE_NEW_BASE_URL = "https://github.com/Other-backup/winlator-imagefs-v2/releases/download/c/";
    private static final String RELEASE_D_BASE_URL = "https://github.com/Other-backup/winlator-imagefs-v2/releases/download/d/";
    private static final OkHttpClient HTTP = new OkHttpClient.Builder()
            .addInterceptor(new com.winlator.cmod.agvn.AgvnOwnCopy()).build(); // AGVN

    public static class PackageInfo {
        public final String identifier;
        public final String title;
        public final String fileName;
        public final long[] partSizes;
        public final String directUrl;
        /** AGVN: one for each part. */
        public final String[] sha256;

        public PackageInfo(String identifier, String title, String fileName, long[] partSizes,
                           String directUrl, String... sha256) {
            this.identifier = identifier;
            this.title = title;
            this.fileName = fileName;
            this.partSizes = partSizes;
            this.directUrl = directUrl;
            this.sha256 = sha256;
        }
    }

    private static final List<PackageInfo> PACKAGES = Arrays.asList(
            new PackageInfo("proton-9.0-arm64ec", "Proton 9 arm64ec", "proton-9.0-arm64ec.tar.zst",
                    new long[]{73570637L}, RELEASE_NEW_BASE_URL + "proton-9.0-arm64ec.tar.zst",
                    "5f9375640479a5b2c4c3998fda689bb5085febc8fcdb7b6998c79d925392991a"),
            new PackageInfo("proton-10.0-5-arm64ec", "Proton 10.0-5 arm64ec", "proton-wine-10.0-5-arm64ec.tar.zst",
                    new long[]{132067976L}, RELEASE_D_BASE_URL + "proton-wine-10.0-5-arm64ec.tar.zst",
                    "8cf0db4bb5e7e266e9e22e45e76722fb62cfbbf4e5e0e167a90c05c508e310ee"),
            new PackageInfo("proton-9.0-x86_64", "Proton 9 x86_64", "proton-9.0-x86_64.tar.zst",
                    new long[]{54043009L}, RELEASE_NEW_BASE_URL + "proton-9.0-x86_64.tar.zst",
                    "b4688130cd15818c2c46e66f2f7f7146d459a2d95bee1b3daf970f50dc4f8331"),
            new PackageInfo("proton-10.0-5-x86_64", "Proton 10.0-5 x86_64", "proton-10.0-5-x86_64.wcp",
                    new long[]{72882772L}, RELEASE_D_BASE_URL + "proton-10.0-5-x86_64.wcp",
                    "2a5759e48b5f856d36eedac3e5159054629260a792fcf9c167140e02c06d8f0c"),
            new PackageInfo("proton-11.0-1-arm64ec", "Proton 11.0-1 arm64ec", "proton-wine-11.0-1-arm64ec.wcp.xz",
                    new long[]{127896076L}, RELEASE_D_BASE_URL + "proton-wine-11.0-1-arm64ec.wcp.xz",
                    "a360f849f0ce3a808dacec854f25a641735a62ecc0eca8e09b7b7f7ff44041ff"),
            new PackageInfo("proton-10-arm64ec", "Proton 10 arm64ec (Legacy)", "proton-10-arm64ec.tar.zst",
                    new long[]{52428800L, 52428800L, 52428800L, 52428800L, 7195940L}, null,
                    "f351cdd71ca154eba93a20d672ca7a4ea49e3b3089aad2140cf3fed3bb20952a",
                    "537fc54a64e6e063a42e149e8536bdb104f602624f80b09eead4d182e3556082",
                    "4b6af2ef309d11dd5c4b2b92a3c7de3d4263fb60df4bfc17f9d3e6c5fedcc5aa",
                    "ce7eada9ddf1a52874f434f63a9c0f12b98a542f6a3d9852856f399c9a41010e",
                    "93432503725e3fa7182cdfa733b22051cc7cf2be6ff4203c30dbd6d763c7f7f8")
    );

    public static List<PackageInfo> getPackages() {
        return new ArrayList<>(PACKAGES);
    }

    public static PackageInfo getPackage(String identifier) {
        for (PackageInfo packageInfo : PACKAGES)
            if (packageInfo.identifier.equals(identifier)) return packageInfo;
        return null;
    }

    public static boolean isKnownPackage(String identifier) {
        return getPackage(identifier) != null;
    }

    public static File getInstallDir(Context context, String identifier) {
        return new File(ImageFs.find(context).getRootDir(), "opt/" + identifier);
    }

    public static boolean isInstalled(Context context, String identifier) {
        File installDir = getInstallDir(context, identifier);
        File[] files = installDir.listFiles();
        return installDir.isDirectory() && files != null && files.length > 0;
    }

    public static List<String> getInstalledIdentifiers(Context context) {
        ArrayList<String> identifiers = new ArrayList<>();
        for (PackageInfo packageInfo : PACKAGES)
            if (isInstalled(context, packageInfo.identifier)) identifiers.add(packageInfo.identifier);
        return identifiers;
    }

    public static boolean downloadPackage(PackageInfo packageInfo, File output, Callback<Integer> progressCallback) {
        if (packageInfo == null || output == null || packageInfo.partSizes == null || packageInfo.partSizes.length == 0)
            return false;

        long totalSize = 0;
        for (long size : packageInfo.partSizes) totalSize += size;
        long downloadedSize = 0;
        FileUtils.delete(output);

        try (FileOutputStream outputStream = new FileOutputStream(output)) {
            for (int i = 0; i < packageInfo.partSizes.length; i++) {
                String address = packageInfo.directUrl != null
                        ? packageInfo.directUrl
                        : RELEASE_BASE_URL + packageInfo.fileName + "." + String.format("%02d", i);
                long expectedPartSize = packageInfo.partSizes[i];
                long downloadedPartSize = 0;
                MessageDigest digest = MessageDigest.getInstance("SHA-256");

                Request request = new Request.Builder().url(address).build();
                try (Response response = HTTP.newCall(request).execute()) {
                    ResponseBody body = response.body();
                    if (!response.isSuccessful() || body == null) {
                        throw new IllegalStateException("HTTP " + response.code() + " while downloading " + packageInfo.fileName);
                    }

                    try (InputStream inputStream = body.byteStream()) {
                        byte[] data = new byte[64 * 1024];
                        int count;
                        while ((count = inputStream.read(data)) != -1) {
                            outputStream.write(data, 0, count);
                            digest.update(data, 0, count);
                            downloadedPartSize += count;
                            downloadedSize += count;
                            if (progressCallback != null && totalSize > 0) {
                                progressCallback.call(Math.min(100, (int)(downloadedSize * 100 / totalSize)));
                            }
                        }
                    }
                }

                if (expectedPartSize > 0 && downloadedPartSize != expectedPartSize) {
                    throw new IllegalStateException(
                            "Size mismatch for " + packageInfo.fileName + " part " + i
                                    + ": expected " + expectedPartSize + ", got " + downloadedPartSize
                    );
                }
                StringBuilder hex = new StringBuilder();
                for (byte value : digest.digest()) hex.append(String.format("%02x", value & 0xff));
                if (!packageInfo.sha256[i].equalsIgnoreCase(hex.toString())) {
                    throw new IllegalStateException("SHA-256 mismatch for " + packageInfo.fileName + " part " + i);
                }
            }
            outputStream.flush();
        }
        catch (Exception e) {
            Log.e(TAG, "Unable to download " + packageInfo.identifier, e);
            FileUtils.delete(output);
            return false;
        }

        if (totalSize > 0 && output.length() != totalSize) {
            Log.e(TAG, "Downloaded size mismatch for " + packageInfo.identifier
                    + ": expected " + totalSize + ", got " + output.length());
            FileUtils.delete(output);
            return false;
        }

        if (progressCallback != null) progressCallback.call(100);
        return true;
    }

    public static boolean installPackage(Context context, String identifier, File archiveFile) {
        boolean installed = ImageFsInstaller.installWineArchive(context, identifier, archiveFile);
        if (!installed || !isInstalled(context, identifier)) {
            deletePackage(context, identifier);
            return false;
        }
        return true;
    }

    public static void deletePackage(Context context, String identifier) {
        FileUtils.delete(getInstallDir(context, identifier));
    }
}
