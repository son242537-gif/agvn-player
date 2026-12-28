/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;

import com.winlator.cmod.R;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.contents.ContentsManager;
import com.winlator.cmod.core.AppUtils;
import com.winlator.cmod.core.WineRuntimeGuard;
import com.winlator.cmod.xenvironment.ImageFs;
import com.winlator.cmod.xenvironment.ImageFsInstaller;

import org.json.JSONObject;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * First start without any download: installs the bundled system files, Proton and drivers from the APK, then creates
 * the first game environment. State is process-wide, so a recreated setup screen picks up a running install instead
 * of starting a second one over the same files.
 */
public final class AgvnFirstRun {
    public interface Listener {
        void onCoreProgress(int progress);

        /** Core install ended; {@code ok} false means it must be retried. */
        void onCoreFinished(boolean ok);

        /** First environment ready ({@code ok}) or failed. */
        void onContainerFinished(boolean ok);
    }

    private static final String TAG = "AGVN";
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private static boolean coreRunning;
    private static int coreProgress;
    private static boolean containerRunning;
    private static Listener listener;
    private static volatile AgvnSystemSetup setup;
    /** Why the last step stopped; null when it did not, or for a reason nobody told. */
    private static AgvnSystemInstall.Failure failure;

    private AgvnFirstRun() {}

    /** The current screen; callbacks always arrive on the main thread. */
    public static void setListener(Listener l) {
        listener = l;
    }

    /** {@code l}'s screen goes away; the one that came meanwhile stays. */
    public static void dropListener(Listener l) {
        if (listener == l) listener = null;
    }

    public static boolean isCoreReady(Context context) {
        ImageFs imageFs = ImageFs.find(context);
        return imageFs.isValid() && imageFs.getVersion() >= ImageFsInstaller.LATEST_VERSION;
    }

    public static boolean isCoreRunning() {
        return coreRunning;
    }

    public static int coreProgress() {
        return coreProgress;
    }

    public static boolean isContainerRunning() {
        return containerRunning;
    }

    public static boolean hasContainer(Context context) {
        return !new ContainerManager(context).getContainers().isEmpty();
    }

    /** True while the install goes on where the app was closed the last time. */
    public static boolean wasCutOff() {
        return setup != null && setup.cutOff;
    }

    /** Why the last step stopped, for the player. */
    public static String problem(Context context) {
        return failure != null ? AgvnSystemSetup.sentence(context, failure) : context.getString(R.string.agvn_setup_failed);
    }

    /**
     * Installs what is missing of the app's system, or goes on with an install that stopped, unless one is already
     * running (main thread). When all of it is in place that is only checked, so calling this again is cheap.
     */
    public static void startCore(AppCompatActivity activity) {
        startCore(activity, false, Process.THREAD_PRIORITY_BACKGROUND);
    }

    /** As above; {@code again}: all of it is installed anew, also what is in place. {@code priority}: the thread's. */
    static void startCore(AppCompatActivity activity, boolean again, int priority) {
        if (coreRunning) return;
        coreRunning = true;
        coreProgress = !again && isCoreReady(activity) && WineRuntimeGuard.isBundledMainInstalled(activity) ? 90 : 0;
        AppUtils.keepScreenOn(activity);
        Context app = activity.getApplicationContext();
        IO.execute(() -> {
            Process.setThreadPriority(priority);
            setup = new AgvnSystemSetup(app, progress -> MAIN.post(() -> {
                coreProgress = Math.max(coreProgress, progress);
                if (listener != null) listener.onCoreProgress(coreProgress);
            }));
            AgvnSystemInstall.Failure stopped = setup.install(again);
            Process.setThreadPriority(Process.THREAD_PRIORITY_DEFAULT);
            MAIN.post(() -> finishCore(stopped));
        });
    }

    private static void finishCore(AgvnSystemInstall.Failure stopped) {
        boolean ok = stopped == null;
        failure = stopped;
        coreRunning = false;
        if (ok) coreProgress = 100;
        if (listener != null) listener.onCoreFinished(ok);
    }

    /** Creates the first environment with the bundled Proton (main thread). No-op when one exists or is being made. */
    public static void createFirstContainer(Context context) {
        Context app = context.getApplicationContext();
        if (containerRunning) return;
        if (hasContainer(app)) {
            MAIN.post(() -> {
                if (listener != null) listener.onContainerFinished(true);
            });
            return;
        }
        containerRunning = true;
        IO.execute(() -> {
            JSONObject data = null;
            ContentsManager contents = new ContentsManager(app);
            AgvnFirstContainer.dropCutOff(app);
            AgvnSystemInstall.Failure room = AgvnSystemSetup.environmentRoom(app);
            try {
                if (room == null) {
                    contents.syncContents();
                    int id = new ContainerManager(app).getNextContainerId();
                    data = AgvnFirstContainer.data(app, contents, id);
                    AgvnFirstContainer.making(app, id);
                }
            } catch (Exception e) {
                Log.w(TAG, "first environment data failed", e);
                AgvnSystemSetup.log(app, "tạo môi trường: " + e);
            }
            JSONObject ready = data;
            MAIN.post(() -> {
                failure = room;
                if (ready == null) {
                    finishContainer(false);
                    return;
                }
                new ContainerManager(app).createContainerAsync(ready, contents, created -> {
                    IO.execute(() -> AgvnFirstContainer.made(app, created != null));
                    finishContainer(created != null);
                });
            });
        });
    }

    private static void finishContainer(boolean ok) {
        containerRunning = false;
        if (listener != null) listener.onContainerFinished(ok);
    }
}
