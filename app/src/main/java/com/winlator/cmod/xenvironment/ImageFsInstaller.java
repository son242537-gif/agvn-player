package com.winlator.cmod.xenvironment;

import android.content.Context;

import androidx.appcompat.app.AppCompatActivity;

import com.winlator.cmod.MainActivity;
import com.winlator.cmod.R;
import com.winlator.cmod.agvn.AgvnFirstRun;
import com.winlator.cmod.agvn.AgvnReinstall;
import com.winlator.cmod.core.DownloadProgressDialog;
import com.winlator.cmod.core.FileUtils;
import com.winlator.cmod.core.PreloaderDialog;
import com.winlator.cmod.core.TarCompressorUtils;
import com.winlator.cmod.core.WineInfo;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicLong;

public abstract class ImageFsInstaller {
    public static final byte LATEST_VERSION = 22;
    
    public abstract interface onInstallationFinish {
        public void call();
    }

    public interface InstallationProgressListener {
        void onProgress(int progress);
        void onFinished(boolean success);
    }

    public static boolean installWineArchive(final Context context, String version, File archiveFile) {
        File rootDir = ImageFs.find(context).getRootDir();
        File outFile = new File(rootDir, "opt/" + version);
        FileUtils.delete(outFile);
        outFile.mkdirs();
        boolean success = TarCompressorUtils.extract(TarCompressorUtils.Type.ZSTD, archiveFile, outFile);
        if (!success) success = TarCompressorUtils.extract(TarCompressorUtils.Type.XZ, archiveFile, outFile);
        if (!success) FileUtils.delete(outFile);
        return success;
    }

    /** @return false when a runtime did not extract completely (it is removed then). */
    public static boolean installWineFromAssets(final DownloadProgressDialog dialog, final AppCompatActivity activity) {
        String[] versions = activity.getResources().getStringArray(R.array.wine_entries);
        File rootDir = ImageFs.find(activity).getRootDir();
        final byte compressionRatio = 22;

        if (dialog != null) activity.runOnUiThread(() -> dialog.setMessage(R.string.installing_wine_files));
        boolean success = true;

        for (String version : versions) {
            File outFile = new File(rootDir, "opt/" + version);
            outFile.mkdirs();
            final long contentLength = (long)(FileUtils.getSize(activity, version + ".tar.zst") * (100.0f / compressionRatio));
            AtomicLong totalSizeRef = new AtomicLong();

            boolean extracted = TarCompressorUtils.extract(TarCompressorUtils.Type.ZSTD, activity, version + ".tar.zst", outFile, (file, size) -> {
                if (size > 0) {
                    long totalSize = totalSizeRef.addAndGet(size);
                    final int progress = (int)(((float)totalSize / contentLength) * 100);
                    if (dialog != null) activity.runOnUiThread(() -> dialog.setProgress(progress));
                }
                return file;
            });
            if (!extracted) { // AGVN: e.g. storage full; a half-written runtime must not look installed
                FileUtils.delete(outFile);
                success = false;
            }
         }
        return success;
    }

    /** AGVN: installs all of it again, the way of the first start (agvn/AgvnReinstall). */
    public static void installFromAssets(final MainActivity activity, onInstallationFinish callback) {
        AgvnReinstall.start(activity, true, callback != null ? callback::call : null);
    }

    /** AGVN: the first start's install (agvn/AgvnFirstRun), for the component manager while the system is not in place. */
    public static void installFromAssetsSilently(final AppCompatActivity activity,
                                                   final InstallationProgressListener listener) {
        AgvnFirstRun.setListener(new AgvnFirstRun.Listener() {
            @Override
            public void onCoreProgress(int progress) {
                listener.onProgress(progress);
            }

            @Override
            public void onCoreFinished(boolean ok) {
                AgvnFirstRun.dropListener(this);
                listener.onFinished(ok);
            }

            @Override
            public void onContainerFinished(boolean ok) {}
        });
        AgvnFirstRun.startCore(activity);
    }

    public static boolean installIfNeeded(final MainActivity activity, onInstallationFinish callback) {
        ImageFs imageFs = ImageFs.find(activity);
        
        if (!imageFs.isValid() || imageFs.getVersion() < LATEST_VERSION) {
            AgvnReinstall.start(activity, false, callback != null ? callback::call : null); // AGVN: or goes on with it
            return true;
        }    
        
        return false;
    }

    private static void clearOptDir(File optDir) {
        File[] files = optDir.listFiles();
        if (files != null) {
            for (File file : files) {
                if (file.getName().equals("installed-wine")) continue;
                FileUtils.delete(file);
            }
        }
    }
}