package com.winlator.cmod;

import static com.winlator.cmod.core.AppUtils.showToast;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.preference.PreferenceManager;

import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.contentdialog.ContentDialog;
import com.winlator.cmod.contentdialog.DXVKConfigDialog;
import com.winlator.cmod.contentdialog.DebugDialog;
import com.winlator.cmod.contentdialog.GraphicsDriverConfigDialog;
import com.winlator.cmod.contentdialog.WineD3DConfigDialog;
import com.winlator.cmod.contents.ContentProfile;
import com.winlator.cmod.contents.ContentsManager;
import com.winlator.cmod.contents.AdrenotoolsManager;
import com.winlator.cmod.core.AppUtils;
import com.winlator.cmod.core.DefaultVersion;
import com.winlator.cmod.core.EnvVars;
import com.winlator.cmod.core.FileUtils;
import com.winlator.cmod.core.GPUInformation;
import com.winlator.cmod.core.KeyValueSet;
import com.winlator.cmod.core.OnExtractFileListener;
import com.winlator.cmod.core.PreloaderDialog;
import com.winlator.cmod.core.ProcessHelper;
import com.winlator.cmod.core.StringUtils;
import com.winlator.cmod.core.TarCompressorUtils;
import com.winlator.cmod.core.WineInfo;
import com.winlator.cmod.core.WineRegistryEditor;
import com.winlator.cmod.core.WineRequestHandler;
import com.winlator.cmod.core.WineStartMenuCreator;
import com.winlator.cmod.core.WineThemeManager;
import com.winlator.cmod.core.WineUtils;
import com.winlator.cmod.core.WinlatorLogcatLogger;
import com.winlator.cmod.inputcontrols.ControlsProfile;
import com.winlator.cmod.inputcontrols.ExternalController;
import com.winlator.cmod.inputcontrols.InputControlsManager;
import com.winlator.cmod.math.Mathf;
import com.winlator.cmod.math.XForm;
import com.winlator.cmod.midi.MidiHandler;
import com.winlator.cmod.midi.MidiManager;
import com.winlator.cmod.widget.FrameRating;
import com.winlator.cmod.widget.SeekBar;
import com.winlator.cmod.widget.WinlatorHUD;
import com.winlator.cmod.widget.InputControlsView;
import com.winlator.cmod.widget.LogView;
import com.winlator.cmod.widget.MagnifierView;
import com.winlator.cmod.widget.TouchpadView;
import com.winlator.cmod.widget.XServerRendererView;
import com.winlator.cmod.widget.XServerView;
import com.winlator.cmod.widget.VulkanXServerView;
import com.winlator.cmod.winhandler.MouseEventFlags;
import com.winlator.cmod.winhandler.TaskManagerSidebar;
import com.winlator.cmod.winhandler.WinHandler;
import com.winlator.cmod.xconnector.UnixSocketConfig;
import com.winlator.cmod.xenvironment.ImageFs;
import com.winlator.cmod.xenvironment.XEnvironment;
import com.winlator.cmod.xenvironment.components.ALSAServerComponent;
import com.winlator.cmod.xenvironment.components.GuestProgramLauncherComponent;
import com.winlator.cmod.xenvironment.components.PulseAudioComponent;
import com.winlator.cmod.xenvironment.components.SysVSharedMemoryComponent;
import com.winlator.cmod.xenvironment.components.XServerComponent;
import com.winlator.cmod.xserver.Drawable;
import com.winlator.cmod.xserver.Pointer;
import com.winlator.cmod.xserver.Property;
import com.winlator.cmod.xserver.ScreenInfo;
import com.winlator.cmod.xserver.Window;
import com.winlator.cmod.xserver.WindowManager;
import com.winlator.cmod.xserver.XServer;
import com.winlator.cmod.xserver.extensions.RandrExtension;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import cn.sherlock.com.sun.media.sound.SF2Soundbank;

public class XServerDisplayActivity extends AppCompatActivity {
    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(com.winlator.cmod.agvn.AgvnLanguage.wrap(base)); // AGVN: the app's language
    }


    private static final boolean DISABLE_TOUCHSCREEN_AUTO_HIDE = true;
    private static final HashMap<String, Boolean> WINE_XRANDR_SUPPORT_CACHE = new HashMap<>();
    private final AtomicBoolean exiting = new AtomicBoolean(false);

    public static String NOTIFICATION_CHANNEL_ID = "Winlator";
    public static int NOTIFICATION_ID = -1;
    private XServerRendererView xServerView;
    private com.winlator.cmod.agvn.AgvnMouseCursor agvnMouseCursor; // AGVN: a mouse's pointer in touch play
    private com.winlator.cmod.agvn.AgvnWinPad agvnWinPad; // AGVN: a gamepad's buttons as the player set them ("Tay cầm")
    private com.winlator.cmod.agvn.AgvnMouseHold agvnMouseHold; // AGVN: a real mouse held for the game ("cursor_lock")
    private InputControlsView inputControlsView;
    private TouchpadView touchpadView;
    private XEnvironment environment;
    private DrawerLayout drawerLayout;
    private ContainerManager containerManager;
    protected Container container;
    private XServer xServer;
    private InputControlsManager inputControlsManager;
    private int agvnEditedProfileId; // AGVN: the controls profile to show again after the controls screen
    private ImageFs imageFs;
    private FrameRating classicHud = null;
    private WinlatorHUD modernHud = null;
    private Runnable editInputControlsCallback;
    private Runnable agvnReloadProfileSpinner; // AGVN: lets the in-game controls editor list a new per-game profile
    private Shortcut shortcut;
    private String graphicsDriver = Container.DEFAULT_GRAPHICS_DRIVER;
    private HashMap<String, String> graphicsDriverConfig;
    private String audioDriver = Container.DEFAULT_AUDIO_DRIVER;
    private String emulator = Container.DEFAULT_EMULATOR;
    private String dxwrapper = Container.DEFAULT_DXWRAPPER;
    private KeyValueSet dxwrapperConfig;
    private String startupSelection;
    private WineInfo wineInfo;
    private final EnvVars envVars = new EnvVars();
    private boolean firstTimeBoot = false;
    private SharedPreferences preferences;
    private OnExtractFileListener onExtractFileListener;
    private WinHandler winHandler;
    private TaskManagerSidebar taskManagerSidebar;
    private WineRequestHandler wineRequestHandler;
    private float globalCursorSpeed = 1.0f;
    private float refreshRate = 60.0f;
    private MagnifierView magnifierView;
    private boolean softStretchEnabled = false;
    private DebugDialog debugDialog;
    private WinlatorLogcatLogger winlatorLogcatLogger;
    private String rendererLogPath;
    private KeyValueSet displayxConfig;
    public boolean performanceMode;
    public boolean presentRR;
    public boolean backPressure;
    public boolean precisePresentation;
    public int textureFilter;
    private short taskAffinityMask = 0;
    private short taskAffinityMaskWoW64 = 0;
    private String wineCpuTopologyValue = "";
    private int frameRatingWindowId = -1;
    private final com.winlator.cmod.agvn.AgvnPlainFrames agvnPlainFrames = new com.winlator.cmod.agvn.AgvnPlainFrames();

    private int activeRendererWindowId = -1;
    private String lastRendererName = null;
    private boolean cursorLock;
    private final float[] xform = XForm.getInstance();
    private ContentsManager contentsManager;
    private boolean navigationFocused = false;
    private MidiHandler midiHandler;
    private String midiSoundFont = "";
    private String lc_all = "";
    private String vkbasaltConfig = "";
    PreloaderDialog preloaderDialog = null;
    private Runnable configChangedCallback = null;
    private boolean isPaused = false;
    private boolean isRelativeMouseMovement = false;
    private boolean isMouseDisabled = false;
    private boolean simulateTouchScreen = false;
    private com.winlator.cmod.agvn.GameSessionGuard agvnSessionGuard;
    private com.winlator.cmod.agvn.AgvnMemoryWatch agvnMemoryWatch;
    private com.winlator.cmod.agvn.AgvnHeatWatch agvnHeatWatch;
    private com.winlator.cmod.agvn.AgvnSlowWatch agvnSlowWatch;
    private com.winlator.cmod.agvn.AgvnLoadingHint agvnLoadingHint; // AGVN: "Game đang nạp…" while it shows no frame
    private com.winlator.cmod.agvn.AgvnPausedCover agvnPausedCover; // AGVN: over a game stopped with ⏸
    private com.winlator.cmod.agvn.AgvnKeysFade agvnKeysFade; // AGVN: "Tự ẩn phím ảo khi không chạm"
    private com.winlator.cmod.agvn.AgvnStatusLine agvnStatus; // AGVN: "Bật debug Wine" is on; how a slow start goes
    private volatile com.winlator.cmod.agvn.AgvnStartupProgress agvnStartup;
    /** AGVN: between onPause and onResume (not in picture-in-picture); UI thread. */
    private boolean agvnAway;
    private String agvnEffectiveExePath; // AGVN: exe actually launched (Unreal bootstrap -> Shipping redirect)
    private String agvnStarter = com.winlator.cmod.agvn.AgvnRawMouse.WINLATOR_EXE; // AGVN: or agvn-winhandler.exe
    private boolean agvnClosing; // AGVN: "Thoát" waits for the game to close (AgvnGracefulExit)

    private SensorManager sensorManager;

    private Handler handler;

    private Handler timeoutHandler = new Handler(Looper.getMainLooper());
    private Runnable hideControlsRunnable;

    private boolean isDarkMode;

    private String screenEffectProfile;

    private GuestProgramLauncherComponent guestProgramLauncherComponent;
    private EnvVars overrideEnvVars;

    private void createNotifcationChannel() {
        String name = getString(R.string.app_name);
        String description = getString(R.string.agvn_notification_running);
        int importance = NotificationManager.IMPORTANCE_HIGH;
        NotificationChannel channel = new NotificationChannel(NOTIFICATION_CHANNEL_ID, name, importance);
        channel.setDescription(description);
        NotificationManager notificationManager = getSystemService(NotificationManager.class);
        notificationManager.createNotificationChannel(channel);
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        if (configChangedCallback != null) {
            configChangedCallback.run();
            configChangedCallback = null;
        }
    }

    private void advertisePanelRefreshRates() {
        RandrExtension randr = xServer.getExtension(RandrExtension.MAJOR_OPCODE);
        if (randr == null) return;

        android.view.Display display = getWindowManager().getDefaultDisplay();
        android.view.Display.Mode[] modes = display.getSupportedModes();
        if (modes == null || modes.length == 0) return;

        java.util.TreeSet<Short> distinct =
                new java.util.TreeSet<>(java.util.Collections.reverseOrder());
        for (android.view.Display.Mode mode : modes) {
            short hz = (short)Math.round(mode.getRefreshRate());
            if (hz > 0) distinct.add(hz);
        }
        if (distinct.isEmpty()) return;

        short[] rates = new short[distinct.size()];
        int index = 0;
        for (short hz : distinct) rates[index++] = hz;

        short activeRate = (short)Math.round(display.getRefreshRate());
        randr.setRefreshRates(rates, activeRate);
        Log.d("XServerDisplayActivity", "RandR advertising refresh rates "
                + java.util.Arrays.toString(rates) + ", active=" + activeRate);
    }

    private float pickHighestRefreshRate() {
        android.view.Display display = getWindowManager().getDefaultDisplay();
        android.view.Display.Mode[] modes = display.getSupportedModes();

        float maxRefresh = 0f;

        for (android.view.Display.Mode mode : modes) {
            if (mode.getRefreshRate() > maxRefresh)
                maxRefresh = mode.getRefreshRate();
        }

        Log.d("XServerDisplayActivity", "Picking refresh rate " + maxRefresh);

        return maxRefresh;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        com.winlator.cmod.agvn.AgvnLaunchSteps.begin(); // AGVN: each step of the start, in su-kien.txt
        com.winlator.cmod.agvn.AgvnStartContainer.fix(this); // AGVN: the container that holds the game's file now
        if (com.winlator.cmod.agvn.AgvnOutsideStart.stop(this)) { // AGVN: another app opens only a game of the library
            finish();
            return;
        }
        if (com.winlator.cmod.agvn.AgvnAppLock.stop(this)) { // AGVN: "Khóa app": a game's icon is no way round it
            finish();
            return;
        }
        if (com.winlator.cmod.agvn.AgvnStartCheckActivity.stop(this)) { // AGVN: an icon's start is checked as the library's
            finish();
            return;
        }
        // AGVN: RPG Maker MV/MZ and Tyrano games set to "Chạy nhẹ" open in a WebView instead of Wine
        if (com.winlator.cmod.agvn.AgvnHtmlGame.redirect(this)) {
            com.winlator.cmod.agvn.AgvnPlayTime.startedLight(this); // AGVN: played last now, from wherever it was started
            finish();
            return;
        }
        // AGVN: a card that is gone or names no program: the player is told, instead of a crash in getWineStartCommand
        if (com.winlator.cmod.agvn.AgvnStartCard.stop(this)) {
            finish();
            return;
        }
        if (com.winlator.cmod.agvn.AgvnMoveActivity.stop(this)) { // AGVN: a game that is to run on the other Wine moves first
            finish();
            return;
        }
        AppUtils.hideSystemUI(this);
        AppUtils.keepScreenOn(this);

        setContentView(R.layout.xserver_display_activity);

        preloaderDialog = new PreloaderDialog(this);
        preferences = PreferenceManager.getDefaultSharedPreferences(this);

        if (preferences.getBoolean("high_refresh_rate_mode", false)) {
            android.view.WindowManager.LayoutParams params = getWindow().getAttributes();
            params.preferredRefreshRate = pickHighestRefreshRate();
            refreshRate = params.preferredRefreshRate;
            getWindow().setAttributes(params);
        } else {
            android.view.Display display = getWindowManager().getDefaultDisplay();
            refreshRate = display.getRefreshRate();
        }

        cursorLock = preferences.getBoolean("cursor_lock", true);

        isDarkMode = true; // AGVN: a dialog over a game is dark at any theme, as ContentDialog is

        boolean isOpenWithAndroidBrowser = preferences.getBoolean("open_with_android_browser", false);
        boolean isShareAndroidClipboard = preferences.getBoolean("share_android_clipboard", false);

        boolean xinputDisabledFromShortcut = false;

        handler = new Handler(Looper.getMainLooper());

        hideControlsRunnable = () -> {
            if (DISABLE_TOUCHSCREEN_AUTO_HIDE) {
                return;
            }

            if (preferences.getBoolean("touchscreen_timeout_enabled", false)
                    && inputControlsView != null
                    && inputControlsView.getProfile() != null) {
                inputControlsView.setVisibility(View.GONE);
                Log.d("XServerDisplayActivity", "Touchscreen controls hidden after timeout.");
            }
        };

        contentsManager = new ContentsManager(this);
        contentsManager.syncContents();

        drawerLayout = findViewById(R.id.DrawerLayout);
        drawerLayout.setOnApplyWindowInsetsListener(
                (view, windowInsets) -> windowInsets.replaceSystemWindowInsets(0, 0, 0, 0));
        drawerLayout.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED);
        drawerLayout.addDrawerListener(new DrawerLayout.SimpleDrawerListener() {
            @Override
            public void onDrawerOpened(View drawerView) {
                openSidebarPanel(activeSidebarItemId, activeSidebarPanelId);
            }

            @Override
            public void onDrawerClosed(View drawerView) {
                hideAllSidebarPanels();
                if (drawerView.hasFocus()) agvnFocusGame(); // AGVN: a held mouse and a gamepad go to the focused view
            }
        });

        boolean enableLogs = preferences.getBoolean("enable_wine_debug", false)
                || preferences.getBoolean("enable_box64_logs", false);
        boolean enableWinlatorLogs = preferences.getBoolean("enable_winlator_logs", false);

        wireSidebarListeners(enableLogs);
        // AGVN: the game keeps the app alive while the player is in another app; the screen says when Wine logs a lot
        com.winlator.cmod.agvn.AgvnKeepAlive.start(this, getIntent().getStringExtra("shortcut_name"));
        agvnStatus = new com.winlator.cmod.agvn.AgvnStatusLine(this);
        if (preferences.getBoolean("enable_wine_debug", false)) agvnStatus.setDebug(getString(R.string.agvn_debug_on_notice));

        imageFs = ImageFs.find(this);

        File devInputDir = new File(imageFs.getRootDir(), "dev/input");
        if (devInputDir.exists() || devInputDir.mkdirs()) {
            for (int i = 0; i < 4; i++) {
                File eventFile = new File(devInputDir, "event" + i);
                if (eventFile.exists())
                    eventFile.delete();
            }
        }

        winHandler = new WinHandler(this);
        wineRequestHandler = new WineRequestHandler(this);
        winHandler.setFakeInputPath(devInputDir.getAbsolutePath());

        String screenSize = Container.DEFAULT_SCREEN_SIZE;
        containerManager = new ContainerManager(this);
        container = containerManager.getContainerById(getIntent().getIntExtra("container_id", 0));

        String shortcutPath = getIntent().getStringExtra("shortcut_path");
        Log.d("XServerDisplayActivity", "Shortcut Path: " + shortcutPath);

        int containerId = getIntent().getIntExtra("container_id", 0);
        Log.d("XServerDisplayActivity", "Container ID from Intent: " + containerId);
        if (containerId == 0) {
            Log.d("XServerDisplayActivity", "Container ID is 0, attempting to parse from .desktop file");

        }

        if (containerId == 0 && shortcutPath != null && !shortcutPath.isEmpty()) {
            File shortcutFile = new File(shortcutPath);
            containerId = parseContainerIdFromDesktopFile(shortcutFile);
            Log.d("XServerDisplayActivity", "Parsed Container ID from .desktop file: " + containerId);
        }

        Log.d("XServerDisplayActivity", "Final Container ID: " + containerId);

        container = containerManager.getContainerById(containerId);

        if (container == null) {
            Log.e("XServerDisplayActivity", "Failed to retrieve container with ID: " + containerId);
            finish();
            return;
        }

        // AGVN: a game moved to the other Wine (agvn/AgvnGameMove) moves now, before anything reads it
        if (shortcutPath != null && !shortcutPath.isEmpty()) {
            Shortcut moved = com.winlator.cmod.agvn.AgvnGameMove.pending(this, new Shortcut(container, new File(shortcutPath)));
            if (moved != null) {
                container = moved.container;
                shortcutPath = moved.file.getPath();
                getIntent().putExtra("shortcut_path", shortcutPath);
                getIntent().putExtra("container_id", container.id);
            }
        }

        containerManager.activateContainer(container);

        if (shortcutPath != null && !shortcutPath.isEmpty()) {
            shortcut = new Shortcut(container, new File(shortcutPath));
        }
        com.winlator.cmod.agvn.AgvnControls.applyDefault(this, shortcut);
        com.winlator.cmod.agvn.AgvnQuality.upgrade(shortcut);
        com.winlator.cmod.agvn.AgvnAutoStart.atLaunch(this, shortcut); // AGVN: what the app starts or tries by itself

        taskAffinityMask = (short) ProcessHelper.getAffinityMask(container.getCPUList(true));
        taskAffinityMaskWoW64 = (short) ProcessHelper.getAffinityMask(container.getCPUListWoW64(true));

        String affinityCpuList = container.getCPUList(true);

        if (shortcut != null) {
            affinityCpuList = shortcut.getExtra("cpuList", container.getCPUList(true));
            taskAffinityMask = (short) ProcessHelper.getAffinityMask(affinityCpuList);
            // AGVN: 32-bit programs keep the environment's 32-bit cores unless the game picked its own cores
            if (!shortcut.getExtra("cpuList").isEmpty()) taskAffinityMaskWoW64 = taskAffinityMask;
        }

        boolean syncCpuTopology = shortcut != null
                ? shortcut.getExtra("syncCpuTopology", container.isSyncCpuTopology() ? "1" : "").equals("1")
                : container.isSyncCpuTopology();

        wineCpuTopologyValue = "";
        if (syncCpuTopology && affinityCpuList != null && !affinityCpuList.isEmpty()) {
            int coreCount = affinityCpuList.split(",").length;
            wineCpuTopologyValue = coreCount + ":" + affinityCpuList;
        }

        String wmClass = shortcut != null ? shortcut.getExtra("wmClass", "") : "";
        Log.d("XServerDisplayActivity", "Startup wmClass: " + wmClass);

        firstTimeBoot = container.getExtra("imgVersion").isEmpty();

        String wineVersion = container.getWineVersion();
        wineInfo = WineInfo.fromIdentifier(this, contentsManager, wineVersion);

        imageFs.setWinePath(wineInfo.path);

        ProcessHelper.removeAllDebugCallbacks();
        ProcessHelper.addDebugCallback(com.winlator.cmod.agvn.AgvnWineTail.get()); // AGVN: a crash shows in the session summary, logs on or off
        com.winlator.cmod.agvn.AgvnMovieWatch.attach(this); // AGVN: a movie Wine cannot decode, which the game waits on
        com.winlator.cmod.agvn.AgvnGpuAllocWatch.attach(this); // AGVN: graphics memory the driver refused, with room left
        if (enableLogs || enableWinlatorLogs) LogView.setFilename(getExecutable());
        if (enableLogs) {
            ProcessHelper.addDebugCallback(debugDialog = new DebugDialog(this));
        }
        if (enableWinlatorLogs) {
            winlatorLogcatLogger = new WinlatorLogcatLogger(LogView.getWinlatorLogFile(this));
            winlatorLogcatLogger.start();
            ProcessHelper.addDebugCallback(winlatorLogcatLogger);
        }

        graphicsDriver = container.getGraphicsDriver();
        String graphicsDriverConfig = container.getGraphicsDriverConfig();
        audioDriver = Container.normalizeAudioDriver(container.getAudioDriver());
        emulator = container.getEmulator();
        midiSoundFont = container.getMIDISoundFont();
        dxwrapper = container.getDXWrapper();
        String dxwrapperConfig = container.getDXWrapperConfig();
        screenSize = container.getScreenSize();
        winHandler.setInputType((byte) container.getInputType());
        lc_all = container.getLC_ALL();

        Intent intent = getIntent();
        Log.d("XServerDisplayActivity", "Intent Extras: " + intent.getExtras());

        if (shortcut != null) {
            shortcut.putExtra("lastRunAt", String.valueOf(System.currentTimeMillis()));
            shortcut.saveData();
            com.winlator.cmod.agvn.AgvnPlayTime.started(this, shortcut); // AGVN: counted by the game's id, as a light game
            com.winlator.cmod.agvn.AgvnEngineRecheck.atLaunch(shortcut); // AGVN: an Electron game once taken for KiriKiri
            com.winlator.cmod.agvn.AgvnProfileEnv.atLaunch(shortcut); // AGVN: env of agvn-profile.json edited since

            graphicsDriver = shortcut.getExtra("graphicsDriver", container.getGraphicsDriver());
            graphicsDriverConfig = shortcut.getExtra("graphicsDriverConfig", container.getGraphicsDriverConfig());
            graphicsDriverConfig = com.winlator.cmod.agvn.AgvnDriverFix.atLaunch(this, shortcut, graphicsDriverConfig); // AGVN: its downloaded driver is gone
            audioDriver = Container.normalizeAudioDriver(shortcut.getExtra("audioDriver", container.getAudioDriver()));
            audioDriver = com.winlator.cmod.agvn.AgvnDirectAudio.atLaunch(audioDriver, wineInfo.path, container.getRootDir()); // AGVN
            emulator = shortcut.getExtra("emulator", container.getEmulator());
            dxwrapper = shortcut.getExtra("dxwrapper", container.getDXWrapper());
            dxwrapperConfig = shortcut.getExtra("dxwrapperConfig", container.getDXWrapperConfig());
            screenSize = shortcut.getExtra("screenSize", container.getScreenSize());
            screenSize = com.winlator.cmod.agvn.AgvnKirikiriScreen.atLaunch(shortcut, screenSize); // AGVN: KAG3 hangs full screen on a screen not larger than it
            lc_all = shortcut.getExtra("lc_all", container.getLC_ALL());
            midiSoundFont = shortcut.getExtra("midiSoundFont", container.getMIDISoundFont()); // AGVN: the game's own choice, "" = off
            String inputType = shortcut.getExtra("inputType");
            if (!inputType.isEmpty())
                winHandler.setInputType(Byte.parseByte(inputType));
            String xinputDisabledString = shortcut.getExtra("disableXinput", "false");
            xinputDisabledFromShortcut = parseBoolean(xinputDisabledString);

            String sharpnessEffect = shortcut.getExtra("sharpnessEffect", "None");
            if (!sharpnessEffect.equals("None")) {
                double sharpnessLevel = Double.parseDouble(shortcut.getExtra("sharpnessLevel", "100"));
                double sharpnessDenoise = Double.parseDouble(shortcut.getExtra("sharpnessDenoise", "100"));
                vkbasaltConfig = "effects=" + sharpnessEffect.toLowerCase() + ";" + "casSharpness="
                        + sharpnessLevel / 100 + ";" + "dlsSharpness=" + sharpnessLevel / 100 + ";" + "dlsDenoise="
                        + sharpnessDenoise / 100 + ";" + "enableOnLaunch=True";
            }
            Log.d("XServerDisplayActivity", "XInput Disabled from Shortcut: " + xinputDisabledFromShortcut);

            simulateTouchScreen = com.winlator.cmod.agvn.AgvnTouchMode.of(shortcut) == com.winlator.cmod.agvn.AgvnTouchMode.TAP; // AGVN: no pointer to see
            isRelativeMouseMovement = shortcut.getExtra("enableRelativeMouse").equals("1");
            isMouseDisabled = shortcut.getExtra("disableMouse").equals("1");
        }
        // AGVN: "Disable XInput" in the app or the game, or XInput and DInput both off with exclusive input: no gamepad
        winHandler.setXInputDisabled(com.winlator.cmod.agvn.AgvnGamepadMode.noGamepad(
                preferences.getBoolean("xinput_toggle", false), xinputDisabledFromShortcut,
                com.winlator.cmod.agvn.AgvnGamepadMode.exclusive(container, shortcut), winHandler.getInputType()));

        this.graphicsDriverConfig = GraphicsDriverConfigDialog.parseGraphicsDriverConfig(graphicsDriverConfig);
        this.dxwrapperConfig = DXVKConfigDialog.parseConfig(dxwrapperConfig);
        com.winlator.cmod.agvn.AgvnSarek.atLaunch(shortcut, contentsManager, this.dxwrapperConfig); // AGVN: no Sarek is bundled
        com.winlator.cmod.agvn.AgvnVkd3d.atLaunch(shortcut, dxwrapper, this.dxwrapperConfig); // AGVN: a DirectX 12-only game gets VKD3D
        com.winlator.cmod.agvn.AgvnDxvk3.atLaunch(this, shortcut, container, contentsManager, this.dxwrapperConfig, this.graphicsDriverConfig); // AGVN: only on Proton 11

        if (!wineInfo.isWin64()) {
            onExtractFileListener = (file, size) -> {
                String path = file.getPath();
                if (path.contains("system32/"))
                    return null;
                return new File(path.replace("syswow64/", "system32/"));
            };
        }

        boolean removeLoadingBarWhenBootingGames = PreferenceManager.getDefaultSharedPreferences(this)
                .getBoolean("remove_loading_bar_when_booting_games", false);
        if (!removeLoadingBarWhenBootingGames) preloaderDialog.show(R.string.starting_up);

        inputControlsManager = new InputControlsManager(this);
        boolean useDisplayX = isDisplayXEnabled();
        performanceMode = shortcut != null
                ? shortcut.getDisplayXPerformanceMode() : container.getDisplayXPerformanceMode();
        presentRR = shortcut != null
                ? shortcut.getDisplayXPresentAtRefreshRate() : container.getDisplayXPresentAtRefreshRate();
        backPressure = shortcut != null
                ? shortcut.getDisplayXBackPressure() : container.getDisplayXBackPressure();
        precisePresentation = shortcut != null
                ? shortcut.getDisplayXPrecisePresentation() : container.getDisplayXPrecisePresentation();
        textureFilter = shortcut != null
                ? shortcut.getRendererFilterMode() : container.getRendererFilterMode();
        if (textureFilter != 1) textureFilter = 0;
        displayxConfig = new KeyValueSet();
        displayxConfig.put("trueDisplayX", (shortcut != null
                ? shortcut.getTrueDisplayX() : container.getTrueDisplayX()) ? "1" : "0");
        displayxConfig.put("performanceMode", performanceMode ? "1" : "0");
        displayxConfig.put("surfaceFormat", getSelectedSurfaceFormat());
        displayxConfig.put("presentRR", presentRR ? "1" : "0");
        displayxConfig.put("backPressure", backPressure ? "1" : "0");
        displayxConfig.put("precisePresentation", precisePresentation ? "1" : "0");
        // AGVN: a mistyped custom resolution ("1280X720", "1280x") used to crash here; fall back to the default
        screenSize = com.winlator.cmod.agvn.AgvnScreenSize.orDefault(screenSize);
        xServer = new XServer(new ScreenInfo(screenSize), useDisplayX ? "displayx" : "egl", displayxConfig);
        xServer.setWinHandler(winHandler);
        xServer.setRelativeMouseMovement(isRelativeMouseMovement);
        advertisePanelRefreshRates();

        boolean[] winStarted = { false };

        xServer.windowManager.addOnWindowModificationListener(new WindowManager.OnWindowModificationListener() {
            @Override
            public void onUpdateWindowContent(Window window) {
                com.winlator.cmod.agvn.AgvnOwnWindow.drew(window, xServer, agvnStartup); // AGVN: the game draws, or Wine's desktop
                if (!winStarted[0] && window.isApplicationWindow()) {
                    if (!simulateTouchScreen) {
                        xServerView.setCursorVisible(true);
                    }
                    preloaderDialog.closeOnUiThread();
                    winStarted[0] = true;
                }

                if (frameRatingWindowId == window.id) {
                    if (classicHud != null) classicHud.update();
                    if (modernHud != null) modernHud.onFrame();
                } else if (frameRatingWindowId == -1 && lastRendererName != null
                        && window.isApplicationWindow()
                        && ((modernHud != null && modernHud.isUserEnabled())
                         || (classicHud != null && classicHud.getVisibility() == View.VISIBLE))) {

                    frameRatingWindowId = window.id;
                    activeRendererWindowId = window.id;
                    if (xServerView != null) xServerView.setFpsWindowId(window.id);
                    if (classicHud != null) classicHud.update();
                    if (modernHud != null) modernHud.onFrame();
                } else if (frameRatingWindowId == -1 && lastRendererName == null // AGVN: a game without Vulkan and OpenGL
                        && (classicHud != null || modernHud != null) && agvnPlainFrames.drew(window, xServer.screenInfo)) {
                    if (classicHud != null) classicHud.update();
                    if (modernHud != null) modernHud.onFrame();
                }
            }

            @Override
            public void onUpdateWindowContentDirect(Window window, Drawable drawable) {
                com.winlator.cmod.agvn.AgvnBlackScreen.onDirectFrame(window, drawable); // AGVN: the game's Vulkan/OpenGL frame
            }

            @Override
            public void onMapWindow(Window window) {
                assignTaskAffinity(window);
                com.winlator.cmod.agvn.AgvnUnrealBox.onWindowName(window.getName()); // AGVN: Unreal's crash box
            }

            @Override
            public void onModifyWindowProperty(Window window, Property property) {
                changeFrameRatingVisibility(window, property);
                if ("WM_NAME".equals(property.nameAsString())) com.winlator.cmod.agvn.AgvnUnrealBox.onWindowName(property.toString()); // AGVN
            }

            @Override
            public void onDestroyWindow(Window window) {
                changeFrameRatingVisibility(window, null);
            }
        });

        if (!midiSoundFont.equals("")) {
            try {
                final InputStream in;
                if (midiSoundFont.equals(MidiManager.DEFAULT_SF2_FILE)) {
                    in = getAssets().open(MidiManager.SF2_ASSETS_DIR + "/" + midiSoundFont);
                } else {
                    in = null;
                }
                MidiManager.OnMidiLoadedCallback callback = new MidiManager.OnMidiLoadedCallback() {
                    @Override
                    public void onSuccess(SF2Soundbank soundbank) {
                        midiHandler = new MidiHandler();
                        midiHandler.setSoundBank(soundbank);
                        midiHandler.start();
                    }

                    @Override
                    public void onFailed(Exception e) {
                        if (in != null) {
                            try {
                                in.close();
                            } catch (Exception e2) {
                            }
                        }
                    }
                };
                if (midiSoundFont.equals(MidiManager.DEFAULT_SF2_FILE)) {
                    MidiManager.load(in, callback);
                } else {
                    MidiManager.load(new File(MidiManager.getSoundFontDir(this), midiSoundFont), callback);
                }
            } catch (Exception e) {
            }
        }

        String controlsProfile = shortcut != null ? shortcut.getExtra("controlsProfile", "") : "";

        createNotifcationChannel();

        Intent notificationIntent = new Intent(this, XServerDisplayActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, notificationIntent,
                PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_ab_gear_0011)
                .setContentTitle(getString(R.string.app_name))
                .setContentText(getString(R.string.agvn_notification_running))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pendingIntent)
                .setAutoCancel(false);

        NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, builder.build());

        Runnable runnable = () -> {
            setupUI();
            setupSidebarInputControls();
            com.winlator.cmod.agvn.AgvnMenuChoices.restore(this); // AGVN: mouse and soft stretch as the player left them
            com.winlator.cmod.agvn.AgvnControlsBar.attach(this); // AGVN: ⌨ ✎ 👁 bar, after the sidebar (its first apply re-shows the controls)
            if (shortcut != null) com.winlator.cmod.agvn.AgvnCaretKeyboard.attach(this); // AGVN: the keyboard for a text field of the game
            com.winlator.cmod.agvn.AgvnSidebarLogs.attach(this); // AGVN: "Gửi nhật ký" while the game runs
            com.winlator.cmod.agvn.AgvnRecordRow.attach(this); // AGVN: "Quay video"
            com.winlator.cmod.agvn.AgvnCameraDialog.attach(this); // AGVN: the game's camera speed, gyroscope, "Camera 3D"
            com.winlator.cmod.agvn.AgvnTouchDialog.attach(this); // AGVN: "Cách chạm"
            agvnWinPad = com.winlator.cmod.agvn.AgvnWinPad.attach(this); // AGVN: "Tay cầm"
            com.winlator.cmod.agvn.AgvnZoomView.attach(this); // AGVN: "Phóng to bằng hai ngón"
            com.winlator.cmod.agvn.AgvnQualityRow.attach(this); // AGVN: "Đồ họa"
            com.winlator.cmod.agvn.AgvnPowerSave.warn(this); // AGVN: battery saver slows the game
            if (controlsProfile.isEmpty()) {

                simulateConfirmInputControlsDialog();
            }
            Executors.newSingleThreadExecutor().execute(() -> {
                com.winlator.cmod.agvn.AgvnLaunchSteps.done("màn hình"); // AGVN
                if (shortcut != null) agvnEffectiveExePath = com.winlator.cmod.agvn.AgvnExeRedirect.effectivePath(shortcut.path, container); // AGVN
                if (shortcut != null) agvnEffectiveExePath = com.winlator.cmod.agvn.AgvnExe64.apply(agvnEffectiveExePath, shortcut, container); // AGVN: <Name>.exe for <Name>-32.exe
                if (shortcut != null) agvnEffectiveExePath = com.winlator.cmod.agvn.AgvnExeMain.apply(agvnEffectiveExePath, shortcut, container); // AGVN: the game's exe for its .NET launcher
                if (shortcut != null) agvnEffectiveExePath = com.winlator.cmod.agvn.AgvnPathLink.apply(this, agvnEffectiveExePath, shortcut, container, lc_all); // AGVN: "Game " folder, or one an old game cannot read
                com.winlator.cmod.agvn.AgvnGodotGame.recognize(shortcut); // AGVN: a Godot game in one exe gets Godot's settings
                com.winlator.cmod.agvn.AgvnGameFrame.recognize(shortcut); // AGVN: a KiriKiri or WOLF RPG game's size, for the bars about its screen
                com.winlator.cmod.agvn.AgvnMemorySaver.applyGameSettings(this, shortcut); // AGVN: Ren'Py/Unity RAM per step
                com.winlator.cmod.agvn.AgvnElectra.prepare(this, shortcut, this.graphicsDriverConfig); // AGVN: Unreal's Electra movies
                com.winlator.cmod.agvn.AgvnLaunchSteps.done("file chạy, engine"); // AGVN
                if (shortcut != null) com.winlator.cmod.agvn.AgvnWineMono.prepare(this, shortcut, wineInfo.path, agvnExePath(), text -> {
                    preloaderDialog.setStatusOnUiThread(text); // AGVN: .NET for a .NET game, unpacked once
                    runOnUiThread(() -> agvnStatus.setProgress(text));
                });
                agvnStarter = com.winlator.cmod.agvn.AgvnStarter.prepare(this, xServer, container, shortcut, // AGVN: raw input,
                        shortcut != null ? agvnExePath() : null); // a folder named in any language
                com.winlator.cmod.agvn.AgvnLaunchSteps.done(".NET, trình mở game"); // AGVN
                setupWineSystemFiles();
                com.winlator.cmod.agvn.AgvnDxvkKeyedMutex.apply(container, // AGVN: Electra's shared texture, no lock
                        com.winlator.cmod.agvn.AgvnElectra.noLock());
                com.winlator.cmod.agvn.AgvnLaunchSteps.done("registry, phông"); // AGVN
                extractGraphicsDriverFiles();
                com.winlator.cmod.agvn.AgvnGoodParts.launched(this, shortcut, this.graphicsDriverConfig.get("version"), // AGVN: what it runs with
                        dxwrapper.contains("dxvk") ? this.dxwrapperConfig.get("version") : "");
                com.winlator.cmod.agvn.AgvnLaunchSteps.done("driver đồ họa"); // AGVN
                changeWineAudioDriver();
                applyGameRefreshRateUnlock();
                com.winlator.cmod.agvn.AgvnLaunchSteps.done("âm thanh, chế độ màn hình"); // AGVN
                try {
                    setupXEnvironment();
                } catch (PackageManager.NameNotFoundException e) {
                    throw new RuntimeException(e);
                }
            });
        };

        com.winlator.cmod.agvn.AgvnLaunchSteps.done("cấu hình"); // AGVN
        if (xServer.screenInfo.height > xServer.screenInfo.width) {
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
            configChangedCallback = runnable;
        } else
            runnable.run();
    }

    private int parseContainerIdFromDesktopFile(File desktopFile) {
        int containerId = 0;
        if (desktopFile.exists()) {
            try (BufferedReader reader = new BufferedReader(new FileReader(desktopFile))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("container_id:")) {
                        containerId = Integer.parseInt(line.split(":")[1].trim());
                        break;
                    }
                }
            } catch (IOException | NumberFormatException e) {
                Log.e("XServerDisplayActivity", "Error parsing container_id from .desktop file", e);
            }
        }
        return containerId;
    }

    private boolean parseBoolean(String value) {

        if ("true".equalsIgnoreCase(value) || "1".equals(value) || "yes".equalsIgnoreCase(value)) {
            return true;
        }

        return false;
    }

    private void handleCapturedPointer(MotionEvent event) {
        com.winlator.cmod.agvn.AgvnInputDevices.click(event, true, xServer.isMouseDisabled());
        switch (event.getAction()) {
            case MotionEvent.ACTION_BUTTON_PRESS: {
                int button = event.getActionButton();
                if (button == MotionEvent.BUTTON_PRIMARY) {
                    if (xServer.isRelativeMouseMovement()) winHandler.mouseEvent(MouseEventFlags.LEFTDOWN, 0, 0, 0);
                    else xServer.injectPointerButtonPress(Pointer.Button.BUTTON_LEFT);
                } else if (button == MotionEvent.BUTTON_SECONDARY) {
                    if (xServer.isRelativeMouseMovement()) winHandler.mouseEvent(MouseEventFlags.RIGHTDOWN, 0, 0, 0);
                    else xServer.injectPointerButtonPress(Pointer.Button.BUTTON_RIGHT);
                } else if (button == MotionEvent.BUTTON_TERTIARY) {
                    if (xServer.isRelativeMouseMovement()) winHandler.mouseEvent(MouseEventFlags.MIDDLEDOWN, 0, 0, 0);
                    else xServer.injectPointerButtonPress(Pointer.Button.BUTTON_MIDDLE);
                }
                break;
            }
            case MotionEvent.ACTION_BUTTON_RELEASE: {
                int button = event.getActionButton();
                if (button == MotionEvent.BUTTON_PRIMARY) {
                    if (xServer.isRelativeMouseMovement()) winHandler.mouseEvent(MouseEventFlags.LEFTUP, 0, 0, 0);
                    else xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_LEFT);
                } else if (button == MotionEvent.BUTTON_SECONDARY) {
                    if (xServer.isRelativeMouseMovement()) winHandler.mouseEvent(MouseEventFlags.RIGHTUP, 0, 0, 0);
                    else xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_RIGHT);
                } else if (button == MotionEvent.BUTTON_TERTIARY) {
                    if (xServer.isRelativeMouseMovement()) winHandler.mouseEvent(MouseEventFlags.MIDDLEUP, 0, 0, 0);
                    else xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_MIDDLE);
                }
                break;
            }
            case MotionEvent.ACTION_MOVE:
            case MotionEvent.ACTION_HOVER_MOVE: {
                float[] p = XForm.transformPoint(xform, event.getX(), event.getY());
                int dx = (int) p[0];
                int dy = (int) p[1];
                if (xServer.isRelativeMouseMovement())
                    winHandler.mouseEvent(MouseEventFlags.MOVE, dx, dy, 0);
                else
                    xServer.injectPointerMoveDelta(dx, dy);
                break;
            }
            case MotionEvent.ACTION_SCROLL: {
                float scrollY = event.getAxisValue(MotionEvent.AXIS_VSCROLL);
                if (scrollY <= -1.0f) {
                    if (xServer.isRelativeMouseMovement()) {
                        winHandler.mouseEvent(MouseEventFlags.WHEEL, 0, 0, (int) scrollY * 270);
                    } else {
                        xServer.injectPointerButtonPress(Pointer.Button.BUTTON_SCROLL_DOWN);
                        xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_SCROLL_DOWN);
                    }
                } else if (scrollY >= 1.0f) {
                    if (xServer.isRelativeMouseMovement()) {
                        winHandler.mouseEvent(MouseEventFlags.WHEEL, 0, 0, (int) scrollY * 270);
                    } else {
                        xServer.injectPointerButtonPress(Pointer.Button.BUTTON_SCROLL_UP);
                        xServer.injectPointerButtonRelease(Pointer.Button.BUTTON_SCROLL_UP);
                    }
                }
                break;
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == MainActivity.EDIT_INPUT_CONTROLS_REQUEST_CODE && resultCode == Activity.RESULT_OK) {
            if (editInputControlsCallback != null) {
                editInputControlsCallback.run();
                editInputControlsCallback = null;
            }
        }
    }

    @Override
    public void onResume() {
        super.onResume();

        if (environment != null) {
            xServerView.onResume();
            environment.onResume();
        }
        if (agvnSessionGuard == null) agvnSessionGuard = new com.winlator.cmod.agvn.GameSessionGuard(this);
        agvnSessionGuard.start();
        if (agvnMemoryWatch == null) agvnMemoryWatch = new com.winlator.cmod.agvn.AgvnMemoryWatch(this, this::agvnExit);
        agvnMemoryWatch.start();
        if (agvnHeatWatch == null) agvnHeatWatch = new com.winlator.cmod.agvn.AgvnHeatWatch(this);
        agvnHeatWatch.start();
        if (agvnSlowWatch == null) agvnSlowWatch = new com.winlator.cmod.agvn.AgvnSlowWatch(this, shortcut, this::agvnExit); // AGVN
        agvnSlowWatch.start();
        if (agvnLoadingHint == null) agvnLoadingHint = new com.winlator.cmod.agvn.AgvnLoadingHint(this, agvnStatus,
                () -> agvnStartup != null && agvnStartup.starting()); // AGVN
        agvnLoadingHint.start();
        if (agvnStatus != null) agvnStatus.followDebugSetting(preferences.getBoolean("enable_wine_debug", false)); // AGVN
        if (!isInPictureInPictureMode()) agvnReturn();
    }

    @Override
    public void onPause() {
        if (taskManagerSidebar != null) taskManagerSidebar.stop();
        if (agvnSessionGuard != null) agvnSessionGuard.stop();
        if (agvnMemoryWatch != null) agvnMemoryWatch.stop();
        if (agvnHeatWatch != null) agvnHeatWatch.stop();
        if (agvnSlowWatch != null) agvnSlowWatch.stop();
        if (agvnLoadingHint != null) agvnLoadingHint.stop(); // AGVN
        super.onPause();

        if (!isInPictureInPictureMode()) agvnLeave();
    }

    /** AGVN: the small window was closed, or the screen went off with it: the game ran on unseen, with its sound. */
    @Override
    protected void onStop() {
        super.onStop();
        if (!agvnAway) agvnLeave();
    }

    /** AGVN: the screen is on again and the game still in the small window: no onResume comes. */
    @Override
    protected void onStart() {
        super.onStart();
        if (!agvnAway || !isInPictureInPictureMode()) return;
        if (environment != null) {
            xServerView.onResume();
            environment.onResume();
        }
        agvnReturn();
    }

    /** AGVN: the game leaves the screen: it stops. */
    private void agvnLeave() {
        // AGVN: a game asked to close goes on until it has (agvn/AgvnGracefulExit): stopped, it could not save
        boolean ending = isFinishing() || exiting.get(), closing = agvnClosing && !ending;
        if (environment != null) {
            if (!closing) environment.onPause();
            xServerView.onPause();
        }

        agvnAway = true; // AGVN: a game still starting loads on, and stops once it is up (agvn/AgvnLoadAway)
        if (ending || !closing && !com.winlator.cmod.agvn.AgvnLoadAway.keepLoading(
                agvnStartup != null && agvnStartup.starting(), () -> runOnUiThread(this::agvnPauseAway))) {
            if (!ending) com.winlator.cmod.agvn.AgvnGamePause.paused(true); // AGVN
            ProcessHelper.pauseAllWineProcesses();
            if (!ending) agvnRest(true);
        }
    }

    /** AGVN: the game is on the screen again and goes on. */
    private void agvnReturn() {
        agvnAway = false; // AGVN: a game that loaded on while away (agvn/AgvnLoadAway) has nothing to stop
        com.winlator.cmod.agvn.AgvnLoadAway.back();
        agvnRest(isPaused);
        if (!isPaused) { // AGVN: a game the player stopped with ⏸ stays stopped until ⏸ again, as its button says
            com.winlator.cmod.agvn.AgvnGamePause.resumed(); // AGVN: the time away is not the game's
            ProcessHelper.resumeAllWineProcesses();
        }
    }

    private void enterPipMode() {
        drawerLayout.closeDrawer(GravityCompat.START, false); // AGVN: at once: half closed, it hid the left of the small picture
        com.winlator.cmod.agvn.AgvnSmallWindow.enter(this, xServerView, xServer.screenInfo.width, xServer.screenInfo.height); // AGVN
    }

    @Override
    public void onPictureInPictureModeChanged(boolean isInPictureInPictureMode,
            Configuration newConfig) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig);
        com.winlator.cmod.agvn.AgvnSmallWindow.changed(this, isInPictureInPictureMode); // AGVN: the game's picture alone
        if (xServerView == null) return;
        xServerView.setPipMode(isInPictureInPictureMode);
        if (!isInPictureInPictureMode) {
            xServerView.post(() -> {
                if (xServerView == null) return;
                int w = xServerView.getWidth();
                int h = xServerView.getHeight();
                if (w > 0 && h > 0) xServerView.onSurfaceChanged(w, h);
            });
        }
    }

    private void exit() {
        if (!exiting.compareAndSet(false, true)) return;
        com.winlator.cmod.agvn.AgvnSessionTrack.exitStarted(); // AGVN: the player, unless Wine ended first
        if (agvnSessionGuard != null) agvnSessionGuard.destroy();
        if (agvnMemoryWatch != null) agvnMemoryWatch.finish();
        if (agvnHeatWatch != null) agvnHeatWatch.finish();
        if (agvnSlowWatch != null) agvnSlowWatch.finish(); // AGVN: the game's last minute, for the session log
        if (agvnStartup != null) agvnStartup.stop();
        NotificationManagerCompat.from(this).cancel(NOTIFICATION_ID);
        boolean removeLoadingBar = PreferenceManager.getDefaultSharedPreferences(this)
                .getBoolean("remove_loading_bar_when_booting_games", false);
        if (!removeLoadingBar) preloaderDialog.showOnUiThread(R.string.shutdown);

        if (xServerView != null) {
            xServerView.forceCleanup();
        }

        if (midiHandler != null)
            midiHandler.stop();

        if (environment != null)
            environment.stopEnvironmentComponents();
        if (winHandler != null)
            winHandler.stop();
        if (wineRequestHandler != null)
            wineRequestHandler.stop();

        Executors.newSingleThreadExecutor().execute(() -> {
            com.winlator.cmod.agvn.AgvnPlayClock.stop(this); // AGVN: the app starts anew below, and what waits is lost

            ProcessHelper.terminateAllWineProcesses();

            long start = System.currentTimeMillis();
            while (!ProcessHelper.listRunningWineProcesses().isEmpty()) {
                long elapsed = System.currentTimeMillis() - start;
                if (elapsed >= 1500) {

                    for (String pid : ProcessHelper.listRunningWineProcesses()) {
                        ProcessHelper.killProcess(Integer.parseInt(pid));
                    }
                    break;
                }
                try {
                    Thread.sleep(50);
                } catch (InterruptedException ignored) {
                    break;
                }
            }
            // AGVN: the game has ended, so its engine logs are complete (Wine's own log is written out first)
            if (debugDialog != null) debugDialog.flush();
            if (shortcut != null) com.winlator.cmod.agvn.AgvnDoctor.afterGame(this, shortcut); // AGVN: what went wrong, if anything
            if (shortcut != null) com.winlator.cmod.agvn.AgvnSessionLog.finish(this, com.winlator.cmod.agvn.AgvnSessionLog.closedText());

            preloaderDialog.closeOnUiThread();
            runOnUiThread(() -> AppUtils.restartApplication(getApplicationContext()));
        });
    }

    @Override
    protected void onDestroy() {
        if (winlatorLogcatLogger != null) {
            ProcessHelper.removeDebugCallback(winlatorLogcatLogger);
            winlatorLogcatLogger.stop();
            winlatorLogcatLogger = null;
        }
        if (taskManagerSidebar != null) taskManagerSidebar.stop();
        if (agvnSessionGuard != null) agvnSessionGuard.destroy();
        if (agvnMemoryWatch != null) agvnMemoryWatch.stop();
        if (agvnHeatWatch != null) agvnHeatWatch.stop();
        if (agvnSlowWatch != null) agvnSlowWatch.stop();
        if (agvnLoadingHint != null) agvnLoadingHint.stop(); // AGVN
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (com.winlator.cmod.agvn.AgvnTouchLock.back(this)) return; // AGVN: "Khóa chạm" says how to unlock
        if (environment != null) {
            if (!drawerLayout.isDrawerOpen(GravityCompat.START)) {
                drawerLayout.openDrawer(GravityCompat.START);
            } else
                drawerLayout.closeDrawers();
        }
    }

    private void showVibrationDialog() {
        if (winHandler == null)
            return;

        Context context = this;
        int maxControllers = winHandler.getMaxControllers();
        boolean[] checkedItems = new boolean[maxControllers];
        String[] items = new String[maxControllers];

        for (int i = 0; i < maxControllers; i++) {
            items[i] = getString(R.string.vibration_slot, i + 1);
            checkedItems[i] = winHandler.isVibrationEnabledForSlot(i);
        }

        new androidx.appcompat.app.AlertDialog.Builder(context)
                .setTitle(R.string.vibration)
                .setMultiChoiceItems(items, checkedItems, (dialog, which, isChecked) -> {
                    winHandler.setVibrationEnabledForSlot(which, isChecked);
                })
                .setPositiveButton(R.string.ok, null)
                .show();
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (agvnMouseHold != null) agvnMouseHold.windowFocus(hasFocus); // AGVN: asks for the mouse again when turned down
    }

    /** AGVN: a held mouse comes here when the focused view did not take it, or no view has the focus (keys hidden, typing). */
    @Override
    public boolean onTrackballEvent(MotionEvent event) {
        if (!com.winlator.cmod.agvn.AgvnMouseHold.isHeld(event)) return super.onTrackballEvent(event);
        agvnMouseCursor.mouse();
        handleCapturedPointer(event);
        return true;
    }

    private void setupWineSystemFiles() {
        String imgVersion = String.valueOf(imageFs.getVersion());
        boolean containerDataChanged = false;

        if (!container.getExtra("imgVersion").equals(imgVersion)) {
            applyGeneralPatches(container);
            container.putExtra("imgVersion", imgVersion);
            containerDataChanged = true;
        }

        String dxwrapper = this.dxwrapper;

        if (dxwrapper.contains("dxvk")) {
            // AGVN: DXVK 2.x needs Vulkan 1.3; on an older phone driver this start gets 1.10.3
            com.winlator.cmod.agvn.AgvnDxvkPick.fitLaunch(this, dxwrapperConfig,
                    com.winlator.cmod.agvn.DriverSafety.resolveUsable(this, graphicsDriverConfig.get("version")));
            String dxvkWrapper = "dxvk-" + dxwrapperConfig.get("version");
            String vkd3dWrapper = "vkd3d-" + dxwrapperConfig.get("vkd3dVersion");
            String ddrawrapper = dxwrapperConfig.get("ddrawrapper");
            dxwrapper = dxvkWrapper + ";" + vkd3dWrapper + ";" + ddrawrapper;
        }

        // AGVN: once more for a set an older app unpacked, which could leave an earlier set's DLLs (AgvnDxvkSet)
        if (!dxwrapper.equals(container.getExtra("dxwrapper")) || com.winlator.cmod.agvn.AgvnDxvkSet.stale(container)) {
            extractDXWrapperFiles(dxwrapper);
            container.putExtra("dxwrapper", dxwrapper);
            com.winlator.cmod.agvn.AgvnDxvkSet.unpacked(container); // AGVN
            containerDataChanged = true;
        }

        String wincomponents = shortcut != null ? shortcut.getExtra("wincomponents", container.getWinComponents())
                : container.getWinComponents();
        if (!wincomponents.equals(container.getExtra("wincomponents"))) {
            extractWinComponentFiles();
            container.putExtra("wincomponents", wincomponents);
            containerDataChanged = true;
        }

        String desktopTheme = container.getDesktopTheme();
        if (!(desktopTheme + "," + xServer.screenInfo).equals(container.getExtra("desktopTheme"))) {
            WineThemeManager.apply(this, new WineThemeManager.ThemeInfo(desktopTheme), xServer.screenInfo);
            container.putExtra("desktopTheme", desktopTheme + "," + xServer.screenInfo);
            containerDataChanged = true;
        }

        com.winlator.cmod.agvn.AgvnLaunchSteps.done("DXVK, thành phần Windows"); // AGVN
        WineStartMenuCreator.create(this, container);
        WineUtils.createDosdevicesSymlinks(container);
        com.winlator.cmod.agvn.AgvnLaunchSteps.done("menu Start, ổ đĩa"); // AGVN

        int inputType = container.getInputType();
        if (shortcut != null) {
            String shortcutInputType = shortcut.getExtra("inputType");
            if (!shortcutInputType.isEmpty()) {
                inputType = Byte.parseByte(shortcutInputType);
            }
        }
        boolean dinputEnabled = (inputType & WinHandler.FLAG_INPUT_TYPE_DINPUT) == WinHandler.FLAG_INPUT_TYPE_DINPUT;

        boolean exclusiveXInput = container.isExclusiveXInput();
        if (shortcut != null) {
            String extra = shortcut.getExtra("exclusiveXInput");
            if (!extra.isEmpty())
                exclusiveXInput = extra.equals("1");
        }

        WineUtils.setJoystickRegistryKeys(container, dinputEnabled, exclusiveXInput);
        // AGVN: DInput alone with exclusive input: winebus must not map the pad as an Xbox (XInput) controller
        if (com.winlator.cmod.agvn.AgvnGamepadMode.applyMapping(container,
                com.winlator.cmod.agvn.AgvnGamepadMode.mapToXInput(exclusiveXInput, inputType)))
            containerDataChanged = true;
        com.winlator.cmod.agvn.VcRuntimeMarker.apply(new File(container.getRootDir(), ".wine/system.reg")); // AGVN: Visual C++ 2015-2022 markers
        if (com.winlator.cmod.agvn.AgvnMfFileUrl.apply(this, container)) containerDataChanged = true; // AGVN: "file:///F:/..." movies open
        com.winlator.cmod.agvn.AgvnFontFallback.apply(new File(container.getRootDir(), ".wine/user.reg")); // AGVN: MS Gothic etc. for Japanese games
        com.winlator.cmod.agvn.AgvnDwriteFonts.apply(new File(container.getRootDir(), ".wine"), // AGVN: DirectWrite's fonts
                wineInfo.path != null ? new File(wineInfo.path, "share/wine/fonts") : null, imageFs.getRootDir());
        if (com.winlator.cmod.agvn.AgvnMidiBank.apply(this, container, imageFs.getRootDir())) // AGVN: instruments for
            containerDataChanged = true; // DirectMusic's MIDI music
        com.winlator.cmod.agvn.AgvnWineRtp.apply(container, shortcut); // AGVN: RPG Maker finds the RTP the phone has

        if (shortcut != null)
            startupSelection = shortcut.getExtra("startupSelection", String.valueOf(container.getStartupSelection()));
        else
            startupSelection = String.valueOf(container.getStartupSelection());

        // AGVN: "/2" marks the fixed service lists, so each environment applies them once after the update
        String appliedServices = startupSelection + "/2";
        if (!appliedServices.equals(container.getExtra("startupSelection"))) {
            WineUtils.changeServicesStatus(container, startupSelection);
            container.putExtra("startupSelection", appliedServices);
            containerDataChanged = true;
        }
        if (containerDataChanged)
            container.saveData();
    }

    private void setupXEnvironment() throws PackageManager.NameNotFoundException {

        envVars.put("LC_ALL", lc_all);
        envVars.put("WINEPREFIX", imageFs.wineprefix);

        boolean enableWineDebug = preferences.getBoolean("enable_wine_debug", false);
        String wineDebugChannels = preferences.getString("wine_debug_channels",
                SettingsFragment.DEFAULT_WINE_DEBUG_CHANNELS);
        envVars.put("WINEDEBUG", com.winlator.cmod.agvn.AgvnWineDebug.spec(enableWineDebug, wineDebugChannels)); // AGVN: "warn+all", not "+warn"
        if (!enableWineDebug) envVars.put("GST_DEBUG", com.winlator.cmod.agvn.AgvnWineDebug.QUIET_GST); // AGVN: a movie's decoder warnings only

        String rootPath = imageFs.getRootDir().getPath();
        FileUtils.clear(imageFs.getTmpDir());

        guestProgramLauncherComponent = new GuestProgramLauncherComponent(
                contentsManager,
                contentsManager.getProfileByEntryName(container.getWineVersion()),
                shortcut);

        if (container != null) {
            if (Byte.parseByte(startupSelection) == Container.STARTUP_SELECTION_AGGRESSIVE) {

            }
            guestProgramLauncherComponent.setContainer(this.container);
            guestProgramLauncherComponent.setWineInfo(this.wineInfo);

            String guestExecutable = "wine explorer /desktop=shell," + xServer.screenInfo + " " + getWineStartCommand();

            guestProgramLauncherComponent.setGuestExecutable(guestExecutable);
            com.winlator.cmod.agvn.AgvnLaunchNote.command(guestExecutable); // AGVN: in moi-truong.txt

            envVars.putAll(container.getEnvVars());

            if (shortcut != null) {
                envVars.putAll(shortcut.getExtra("envVars"));
                com.winlator.cmod.agvn.AgvnMlangFix.atLaunch(this, shortcut, agvnExePath(), container); // AGVN: .NET's Vietnamese text
                com.winlator.cmod.agvn.AgvnRuntimeFiles.atLaunch(this, shortcut, agvnExePath(), container); // AGVN: MFC, OpenAL, PhysX
                com.winlator.cmod.agvn.AgvnFexNew.atLaunch(this, shortcut); // AGVN: FEX 2611 not on this phone
                com.winlator.cmod.agvn.GameDllOverrides.applyAtLaunch(envVars, agvnExePath(), container); // AGVN
            }
            if (dxwrapper.contains("dxvk")) com.winlator.cmod.agvn.AgvnMemorySaver.applyDxvk(this, shortcut, envVars); // AGVN
            com.winlator.cmod.agvn.AgvnMemorySaver.applyFex(shortcut, envVars); // AGVN: a game that ran out of RAM

            applyOpenGLDriverEnvVars();

            if (!wineCpuTopologyValue.isEmpty()) {
                envVars.put("WINE_CPU_TOPOLOGY", wineCpuTopologyValue);
            }

            if (!envVars.has("WINEESYNC")) {
                envVars.put("WINEESYNC", "1");
            }
            // AGVN: not on Proton 11, whose own way for a thread that yields it would replace (docs/agvn/proton-11.md)
            if (!envVars.has("WINE_FAST_YIELD") && !com.winlator.cmod.agvn.AgvnWine11.runs(container)) {
                envVars.put("WINE_FAST_YIELD", "1");
            }
            com.winlator.cmod.agvn.AgvnSafeStart.atLaunch(this, shortcut, envVars); // AGVN: a game that did not come up twice
            com.winlator.cmod.agvn.AgvnFontConfig.apply(envVars, shortcut, imageFs.getRootDir()); // AGVN: a game without its text
            // AGVN: lookups of missing files on shared storage, from each folder's list (libagvnfastdir.so)
            com.winlator.cmod.agvn.AgvnFastDir.apply(envVars, imageFs.wineprefix, container.drivesIterator(), imageFs.getTmpDir());

            ArrayList<String> bindingPaths = new ArrayList<>();
            for (String[] drive : container.drivesIterator()) {
                bindingPaths.add(drive[1]);
            }

            guestProgramLauncherComponent.setBindingPaths(bindingPaths.toArray(new String[0]));

            guestProgramLauncherComponent.setBox64Preset(
                    shortcut != null
                            ? shortcut.getExtra("box64Preset", container.getBox64Preset())
                            : container.getBox64Preset());

            guestProgramLauncherComponent.setFEXCorePreset(
                    shortcut != null
                            ? shortcut.getExtra("fexcorePreset", container.getFEXCorePreset())
                            : container.getFEXCorePreset());
        }

        if (overrideEnvVars != null) {
            envVars.putAll(overrideEnvVars);
            overrideEnvVars.clear();
        }
        if (enableWineDebug && com.winlator.cmod.agvn.AgvnElectra.noLock()) { // AGVN: each movie frame's layout
            envVars.put("GST_DEBUG", com.winlator.cmod.agvn.AgvnElectra.DECODER_LOG);
        }

        environment = new XEnvironment(this, imageFs);
        environment.addComponent(
                new SysVSharedMemoryComponent(
                        xServer,
                        UnixSocketConfig.createSocket(rootPath, UnixSocketConfig.SYSVSHM_SERVER_PATH)));
        environment.addComponent(
                new XServerComponent(
                        xServer,
                        UnixSocketConfig.createSocket(rootPath, UnixSocketConfig.XSERVER_PATH)));

        if (audioDriver.equals("alsa")) {
            envVars.put("ANDROID_ALSA_SERVER", rootPath + UnixSocketConfig.ALSA_SERVER_PATH);
            envVars.put("ANDROID_ASERVER_USE_SHM", "true");
            environment.addComponent(
                    new ALSAServerComponent(
                            UnixSocketConfig.createSocket(rootPath, UnixSocketConfig.ALSA_SERVER_PATH)));
        } else if (audioDriver.equals("pulseaudio") || audioDriver.equals("pulse-audio-gn")) {
            envVars.put("PULSE_SERVER", rootPath + UnixSocketConfig.PULSE_SERVER_PATH);
            environment.addComponent(
                    new PulseAudioComponent(
                            UnixSocketConfig.createSocket(rootPath, UnixSocketConfig.PULSE_SERVER_PATH),
                            audioDriver.equals("pulse-audio-gn")));
        }

        com.winlator.cmod.agvn.AgvnElectronGame.logging(envVars, shortcut); // AGVN: why an Electron game closed
        com.winlator.cmod.agvn.AgvnAvPro.apply(envVars, shortcut); // AGVN: MP4 video frames in normal memory; AVPro gets its DXGI manager, not its WinRT player
        com.winlator.cmod.agvn.AgvnWinePointer.apply(envVars, wineInfo.path); // AGVN: Proton 9 says which button a drag holds
        com.winlator.cmod.agvn.AgvnWineClip.apply(envVars, wineInfo.path); // AGVN: a game that holds the mouse at a point keeps it
        guestProgramLauncherComponent.setEnvVars(envVars);
        com.winlator.cmod.agvn.AgvnGameTwin.prepareNote(this, shortcut); // AGVN: the same game's other entry, for the log
        if (shortcut != null) com.winlator.cmod.agvn.AgvnSessionLog.start(shortcut, envVars); // AGVN: logs of this play session
        if (shortcut != null) com.winlator.cmod.agvn.AgvnVolumeHint.show(this); // AGVN: the phone's volume is at zero
        com.winlator.cmod.agvn.AgvnOpenGlCheck.noteAtStart(this, graphicsDriver, graphicsDriverConfig.get("version")); // AGVN: why OpenGL goes through Zink
        if (shortcut != null && debugDialog != null) com.winlator.cmod.agvn.AgvnSessionLog.addLog(debugDialog.getLogFile()); // AGVN: and Wine's own log
        if (shortcut != null) agvnStartup = com.winlator.cmod.agvn.AgvnStartupProgress.start(this, shortcut, agvnStatus); // AGVN: a slow start shows how it goes
        guestProgramLauncherComponent.setTerminationCallback((status) -> {
            com.winlator.cmod.agvn.AgvnSessionTrack.wineEnded(); // AGVN: the game ended by itself
            com.winlator.cmod.agvn.AgvnSessionLog.event(com.winlator.cmod.agvn.AgvnSessionTrack.wineEndText(status));
            runOnUiThread(this::exit);
        });

        environment.addComponent(guestProgramLauncherComponent);

        File devInputDir = new File(imageFs.getRootDir(), "dev/input");
        if (devInputDir.exists() || devInputDir.mkdirs()) {

        }

        com.winlator.cmod.agvn.AgvnLaunchSteps.done("môi trường, nhật ký"); // AGVN
        environment.startEnvironmentComponents();
        com.winlator.cmod.agvn.AgvnLaunchSteps.wineRuns(); // AGVN

        winHandler.start();

        if (wineRequestHandler != null)
            wineRequestHandler.start(envVars); // AGVN: opens its port only when one of its switches is on

        dxwrapperConfig = null;

    }

    private void createWrapperScript(String path, String content) {
        File scriptFile = new File(path);
        FileUtils.writeString(scriptFile, content);
        scriptFile.setExecutable(true);
    }

    private boolean isDisplayXEnabled() {
        if (shortcut != null) return shortcut.getUseDisplayX();
        return container != null && container.getUseDisplayX();
    }

    private String getSelectedSurfaceFormat() {
        if (shortcut != null) return shortcut.getSurfaceFormat();
        return container != null ? container.getSurfaceFormat() : "rgba8";
    }

    private void setupUI() {
        FrameLayout rootView = findViewById(R.id.FLXServerDisplay);

        boolean useDisplayX = isDisplayXEnabled();

        boolean useEGL = !useDisplayX && (shortcut != null ? shortcut.getRendererNative()
                : (container != null && container.getRendererNative()));

        if (useDisplayX || useEGL) {
            xServerView = new XServerView(this, xServer);
        } else {
            VulkanXServerView.loadNativeLibrary();
            xServerView = new VulkanXServerView(this, xServer);
        }
        final XServerRendererView renderer = xServerView;
        renderer.setCursorVisible(false);
        agvnMouseCursor = new com.winlator.cmod.agvn.AgvnMouseCursor(simulateTouchScreen && !isMouseDisabled,
                renderer::setCursorVisible);

        if (renderer instanceof VulkanXServerView) {
            VulkanXServerView vkRenderer = (VulkanXServerView) renderer;

            EnvVars vulkanStartupVars = new EnvVars();
            if (container != null) vulkanStartupVars.putAll(container.getEnvVars());
            if (shortcut != null) vulkanStartupVars.putAll(shortcut.getExtra("envVars"));
            String validationValue = vulkanStartupVars.get("WINLATOR_VULKAN_VALIDATION");
            boolean validationEnabled = "1".equals(validationValue)
                    || "true".equalsIgnoreCase(validationValue)
                    || "yes".equalsIgnoreCase(validationValue);
            vkRenderer.setValidationEnabled(validationEnabled, AppUtils.getNativeLibDir(this));

            String rendererDriverId = shortcut != null ? shortcut.getRendererDriverId()
                    : (container != null ? container.getRendererDriverId() : "");
            if (rendererDriverId == null || rendererDriverId.isEmpty()) {
                rendererDriverId = graphicsDriverConfig != null ? graphicsDriverConfig.get("version") : null;
                rendererDriverId = com.winlator.cmod.agvn.AgvnDriverParts.forDisplay(rendererDriverId); // AGVN: not a Mali phone's downloaded one
            }
            if (rendererDriverId != null && !rendererDriverId.isEmpty() && !rendererDriverId.equalsIgnoreCase("system")) {
                try {
                    String driverPath = getFilesDir().getAbsolutePath() + "/contents/adrenotools/" + rendererDriverId + "/";
                    AdrenotoolsManager adrenotoolsManager = new AdrenotoolsManager(this);
                    if (adrenotoolsManager.isFromResources(rendererDriverId) &&
                            !new File(driverPath).isDirectory()) {
                        adrenotoolsManager.extractDriverFromResources(rendererDriverId);
                    }
                    String libraryName = adrenotoolsManager.getLibraryName(rendererDriverId);
                    String nativeLibDir = AppUtils.getNativeLibDir(this);
                    if (!libraryName.isEmpty())
                        vkRenderer.setDriverInfo(driverPath, libraryName, nativeLibDir);
                } catch (Exception ignored) {
                }
            }

            String presentMode = shortcut != null ? shortcut.getRendererPresentMode()
                    : (container != null ? container.getRendererPresentMode() : "fifo");
            vkRenderer.setVkPresentMode(com.winlator.cmod.contentdialog.RendererOptionsDialog.toVkPresentMode(presentMode));
            // AGVN: a flagship phone starts with SGSR when nothing chose a filter (AgvnSharpScreen)
            vkRenderer.setFilterMode(com.winlator.cmod.agvn.AgvnSharpScreen.startMode(this, container, agvnFilterMode(), agvnSharpChoice()));
        }

        if (shortcut != null) {
            renderer.setUnviewableWMClasses("explorer.exe");
        }

        rootView.addView(xServerView);

        globalCursorSpeed = preferences.getFloat("cursor_speed", 1.0f);
        touchpadView = new TouchpadView(this, xServer, timeoutHandler, hideControlsRunnable);
        touchpadView.setSensitivity(globalCursorSpeed);
        touchpadView.setMouseEnabled(!isMouseDisabled);
        touchpadView.setFourFingersTapCallback(() -> {
            if (!drawerLayout.isDrawerOpen(GravityCompat.START))
                drawerLayout.openDrawer(GravityCompat.START);
        });
        View.OnCapturedPointerListener capturedPointerListener = new View.OnCapturedPointerListener() {
            @Override
            public boolean onCapturedPointer(View view, MotionEvent event) {
                agvnMouseCursor.mouse(); // AGVN: a held mouse shows its pointer, also in touch play
                handleCapturedPointer(event);
                return true;
            }
        };
        touchpadView.setOnCapturedPointerListener(cursorLock ? capturedPointerListener : null);
        touchpadView.setFocusable(true);
        touchpadView.setFocusableInTouchMode(true);
        rootView.addView(touchpadView);
        agvnMouseHold = new com.winlator.cmod.agvn.AgvnMouseHold(cursorLock, touchpadView); // AGVN

        inputControlsView = new InputControlsView(this, timeoutHandler, hideControlsRunnable);
        inputControlsView
                .setOverlayOpacity(preferences.getFloat("overlay_opacity", InputControlsView.DEFAULT_OVERLAY_OPACITY));
        inputControlsView.setTouchpadView(touchpadView);
        inputControlsView.setXServer(xServer);
        inputControlsView.setVisibility(View.GONE);
        // AGVN: a held mouse sends its moves and clicks to the focused view, and shown on-screen keys take the focus (for
        // a gamepad's sticks), so a USB or Bluetooth mouse moved and clicked nothing while they showed (09/10/2026)
        inputControlsView.setOnCapturedPointerListener(cursorLock ? capturedPointerListener : null);
        rootView.addView(inputControlsView);
        agvnKeysFade = new com.winlator.cmod.agvn.AgvnKeysFade(inputControlsView, // AGVN
                preferences.getBoolean(com.winlator.cmod.agvn.AgvnKeysFade.PREF, false));

        boolean isTimeoutEnabled = preferences.getBoolean("touchscreen_timeout_enabled", false);
        if (isTimeoutEnabled) {
            startTouchscreenTimeout();
        }

        if (container != null) {
            String hudModeExtra = effectiveHudMode();
            int hudMode = !hudModeExtra.isEmpty()
                    ? Integer.parseInt(hudModeExtra)
                    : (container.isShowFPS() ? 1 : 0);

            if (hudMode == 1) {

                classicHud = new FrameRating(this, graphicsDriverConfig);
                classicHud.setVisibility(View.GONE);
                rootView.addView(classicHud);
                classicHud.enableByUser(); // AGVN: as the other style below; it counts and shows nothing before that
                renderer.setFrameRating(classicHud);
            } else if (hudMode == 2) {

                modernHud = new WinlatorHUD(this);
                modernHud.setVisibility(View.GONE);
                rootView.addView(modernHud);
                modernHud.enableByUser();
                renderer.setFrameRating(modernHud);
            }
        }

        String shortcutFullscreenStretched = shortcut != null ? shortcut.getExtra("fullscreenStretched") : "";

        // AGVN: the game's own choice, else its environment's, else "Toàn màn hình cho mọi game" (AgvnFullscreen)
        boolean shouldStretch = com.winlator.cmod.agvn.AgvnFullscreen.stretch(shortcutFullscreenStretched,
                container != null && container.isFullscreenStretched(),
                shortcut != null && com.winlator.cmod.agvn.AgvnFullscreen.all(this));

        if (shouldStretch) {

            renderer.toggleFullscreen();
            touchpadView.toggleFullscreen();
        }

        if (shortcut != null) {
            String controlsProfile = shortcut.getExtra("controlsProfile");
            if (!controlsProfile.isEmpty()) {
                ControlsProfile profile = inputControlsManager.getProfile(Integer.parseInt(controlsProfile));
                if (profile != null)
                    showInputControls(profile);
            }

            String simTouchScreen = shortcut.getExtra("simTouchScreen");
            touchpadView.setSimTouchScreen(simTouchScreen.equals("1"));
            if (simulateTouchScreen) {
                renderer.setCursorVisible(false);
            }
        }

        AppUtils.observeSoftKeyboardVisibility(drawerLayout, up -> {
            android.graphics.Rect seen = new android.graphics.Rect(); // AGVN: moved by the keyboard's height
            drawerLayout.getWindowVisibleDisplayFrame(seen);
            renderer.agvnShift.covers(1 - (float) seen.bottom / Math.max(1, drawerLayout.getRootView().getHeight()));
            renderer.setScreenOffsetYRelativeToCursor(up);
        });

        setupSidebarHudControls();
        setupSidebarGraphicsControls();
    }

    private ActivityResultLauncher<Intent> controlsEditorActivityResultLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                Intent agvnResult = result.getData(); // AGVN: the profile the controls screen ended on
                if (agvnResult != null && agvnResult.getIntExtra("profile_id", 0) > 0)
                    agvnEditedProfileId = agvnResult.getIntExtra("profile_id", 0);
                if (editInputControlsCallback != null) {
                    editInputControlsCallback.run();
                    editInputControlsCallback = null;
                }
            });

    private void setTextColorForDialog(ViewGroup viewGroup, int color) {
        for (int i = 0; i < viewGroup.getChildCount(); i++) {
            View child = viewGroup.getChildAt(i);
            if (child instanceof ViewGroup) {

                setTextColorForDialog((ViewGroup) child, color);
            } else if (child instanceof TextView) {

                ((TextView) child).setTextColor(color);
            }
        }
    }

    private void wireSidebarListeners(boolean enableLogs) {

        View btItemLogs = findViewById(R.id.BTItemLogs);
        if (btItemLogs != null)
            btItemLogs.setVisibility(enableLogs ? View.VISIBLE : View.GONE);

        if (XrActivity.isEnabled(this)) {
            View btItemMagnifier = findViewById(R.id.BTItemMagnifier);
            if (btItemMagnifier != null)
                btItemMagnifier.setVisibility(View.GONE);
        }

        toggleOnClick(R.id.BTItemInput, R.id.LLSubInput);
        toggleOnClick(R.id.BTItemMouse, R.id.LLSubMouse);
        toggleOnClick(R.id.BTItemFPS, R.id.LLSubFPS);
        toggleOnClick(R.id.BTItemGraphics, R.id.LLSubGraphics);
        toggleOnClick(R.id.BTItemScreen, R.id.LLSubScreen);
        openSidebarPanel(R.id.BTItemFPS, R.id.LLSubFPS);

        ViewGroup btItemPause = (ViewGroup) findViewById(R.id.BTItemPause);
        if (btItemPause != null) {
            ImageView pauseIcon = (ImageView) btItemPause.getChildAt(0);
            agvnPausedCover = new com.winlator.cmod.agvn.AgvnPausedCover(this, drawerLayout, btItemPause::performClick); // AGVN
            btItemPause.setOnClickListener(v -> {
                if (isPaused) {
                    com.winlator.cmod.agvn.AgvnGamePause.resumed(); // AGVN
                    ProcessHelper.resumeAllWineProcesses();
                    if (pauseIcon != null) pauseIcon.setImageResource(R.drawable.icon_pause);
                } else {
                    com.winlator.cmod.agvn.AgvnGamePause.paused(false); // AGVN
                    ProcessHelper.pauseAllWineProcesses();
                    if (pauseIcon != null) pauseIcon.setImageResource(R.drawable.icon_play);
                }
                isPaused = !isPaused;
                agvnRest(isPaused); // AGVN
                agvnPausedCover.setPaused(isPaused); // AGVN
                com.winlator.cmod.agvn.AgvnMenuRail.paused(btItemPause, isPaused); // AGVN
                drawerLayout.closeDrawers();
            });
        }

        View btSubKeyboard = findViewById(R.id.BTSubKeyboard);
        if (btSubKeyboard != null) {
            btSubKeyboard.setOnClickListener(v -> {
                com.winlator.cmod.agvn.AgvnWinTyping.of(this).show(); // AGVN: a field holds the keyboard for the game
                drawerLayout.closeDrawers();
            });
        }

        setupSidebarInputControls();

        View btSubVibration = findViewById(R.id.BTSubVibration);
        if (btSubVibration != null) {
            btSubVibration.setOnClickListener(v -> {
                showVibrationDialog();
                drawerLayout.closeDrawers();
            });
        }

        Switch swRelativeMouse = findViewById(R.id.SWRelativeMouse);
        if (swRelativeMouse != null) {
            swRelativeMouse.setChecked(isRelativeMouseMovement);
            swRelativeMouse.setOnCheckedChangeListener((btn, checked) -> {
                isRelativeMouseMovement = checked;
                if (xServer != null)
                    xServer.setRelativeMouseMovement(isRelativeMouseMovement);
                com.winlator.cmod.agvn.AgvnMenuChoices.keep(shortcut, com.winlator.cmod.agvn.AgvnMenuChoices.RELATIVE_MOUSE, checked); // AGVN
            });
        }

        Switch swDisableMouse = findViewById(R.id.SWDisableMouse);
        if (swDisableMouse != null) {
            swDisableMouse.setChecked(isMouseDisabled);
            swDisableMouse.setOnCheckedChangeListener((btn, checked) -> {
                isMouseDisabled = checked;
                if (touchpadView != null)
                    touchpadView.setMouseEnabled(!isMouseDisabled);
                com.winlator.cmod.agvn.AgvnMenuChoices.keep(shortcut, com.winlator.cmod.agvn.AgvnMenuChoices.MOUSE_OFF, checked); // AGVN
            });
        }

        View btItemPipMode = findViewById(R.id.BTItemPipMode);
        if (btItemPipMode != null) {
            btItemPipMode.setOnClickListener(v -> {
                enterPipMode();
                drawerLayout.closeDrawers();
            });
        }

        View btItemToggleFullscreen = findViewById(R.id.BTItemToggleFullscreen);
        if (btItemToggleFullscreen != null) {
            btItemToggleFullscreen.setOnClickListener(v -> {
                if (xServerView != null) {
                    xServerView.toggleFullscreen();
                    if (touchpadView != null)
                        touchpadView.toggleFullscreen();
                    com.winlator.cmod.agvn.AgvnMenuChoices.fullscreen(this, softStretchEnabled); // AGVN: kept for the game
                }
                drawerLayout.closeDrawers();
            });
        }

        View btItemMagnifier = findViewById(R.id.BTItemMagnifier);
        if (btItemMagnifier != null) {
            btItemMagnifier.setOnClickListener(v -> {
                if (xServer != null && xServer.isDisplayX()) {
                    showToast(this, R.string.magnifier_not_available);
                    drawerLayout.closeDrawers();
                    return;
                }
                if (xServerView != null) {
                    final XServerRendererView renderer = xServerView;
                    if (magnifierView == null) {
                        FrameLayout flContainer = findViewById(R.id.FLXServerDisplay);
                        magnifierView = new MagnifierView(this);
                        magnifierView.setZoomButtonCallback(value -> {
                            renderer.setMagnifierZoom(Mathf.clamp(renderer.getMagnifierZoom() + value, 1.0f, 3.0f));
                            magnifierView.setZoomValue(renderer.getMagnifierZoom());
                        });
                        magnifierView.setZoomValue(renderer.getMagnifierZoom());
                        magnifierView.setHideButtonCallback(() -> {
                            flContainer.removeView(magnifierView);
                            magnifierView = null;
                        });
                        flContainer.addView(magnifierView);
                    }
                }
                drawerLayout.closeDrawers();
            });
        }

        android.widget.CompoundButton btItemSoftStretch = findViewById(R.id.BTItemSoftStretch); // AGVN: a switch, it shows whether it is on
        if (btItemSoftStretch != null) {
            btItemSoftStretch.setOnCheckedChangeListener((v, on) -> {
                if (xServerView != null) {
                    softStretchEnabled = on;
                    XServerRendererView rendererRef = xServerView;

                    if (softStretchEnabled && !rendererRef.isFullscreen()) {
                        rendererRef.toggleFullscreen();
                        if (touchpadView != null) touchpadView.toggleFullscreen();
                        com.winlator.cmod.agvn.AgvnMenuChoices.fullscreen(this, true); // AGVN
                    }
                    if (rendererRef instanceof VulkanXServerView) {
                        ((VulkanXServerView) rendererRef).setStretchMode(softStretchEnabled ? 1 : 0);
                    }
                    com.winlator.cmod.agvn.AgvnMenuChoices.keep(shortcut, com.winlator.cmod.agvn.AgvnMenuChoices.SOFT_STRETCH, softStretchEnabled); // AGVN
                }
                drawerLayout.closeDrawers();
            });
        }

        View btItemTaskManager = findViewById(R.id.BTItemTaskManager);
        if (btItemTaskManager != null) {
            btItemTaskManager.setOnClickListener(v -> {
                openSidebarPanel(R.id.BTItemTaskManager, R.id.LLSubTaskManager);
                View taskPanel = findViewById(R.id.LLSubTaskManager);
                if (taskPanel != null) {
                    if (taskManagerSidebar == null)
                        taskManagerSidebar = new TaskManagerSidebar(this, taskPanel);
                    taskManagerSidebar.start();
                }
            });
        }

        if (btItemLogs != null) {
            btItemLogs.setOnClickListener(v -> {
                if (debugDialog != null)
                    debugDialog.show();
                drawerLayout.closeDrawers();
            });
        }

        View btItemExit = findViewById(R.id.BTItemExit);
        if (btItemExit != null) {
            btItemExit.setOnClickListener(v -> {
                if (isPaused) btItemPause.callOnClick(); // AGVN: under ⏸ the question's buttons would take no touch
                drawerLayout.closeDrawers();
                com.winlator.cmod.agvn.AgvnGracefulExit.ask(this, this::agvnExit); // AGVN: asked first, then as on a PC
            });
        }
    }

    private int activeSidebarItemId = R.id.BTItemFPS;
    private int activeSidebarPanelId = R.id.LLSubFPS;

    private final int[] sidebarPanelIds = {
        R.id.LLSubInput,
        R.id.LLSubMouse,
        R.id.LLSubFPS,
        R.id.LLSubGraphics,
        R.id.LLSubScreen,
        R.id.LLSubTaskManager
    };

    private final int[] sidebarItemIds = {
        R.id.BTItemInput,
        R.id.BTItemMouse,
        R.id.BTItemFPS,
        R.id.BTItemGraphics,
        R.id.BTItemScreen,
        R.id.BTItemTaskManager
    };

    private void hideAllSidebarPanels() {
        if (taskManagerSidebar != null) taskManagerSidebar.stop();
        for (int panelId : sidebarPanelIds) {
            View panel = findViewById(panelId);
            if (panel != null) panel.setVisibility(View.GONE);
        }
    }

    private void setSidebarActiveItem(int activeId) {
        float density = getResources().getDisplayMetrics().density;
        for (int itemId : sidebarItemIds) {
            View item = findViewById(itemId);
            if (item == null) continue;
            if (itemId == activeId) {
                GradientDrawable background = new GradientDrawable();
                background.setColor(Color.parseColor("#0F2D42"));
                background.setStroke((int) (1.1f * density), Color.parseColor("#0288D1"));
                background.setCornerRadius(density * 15);
                item.setBackground(background);
                item.animate().scaleX(1.025f).scaleY(1.025f).setDuration(105).start();
            } else {
                TypedValue outValue = new TypedValue();
                getTheme().resolveAttribute(android.R.attr.selectableItemBackground, outValue, true);
                item.setBackgroundResource(outValue.resourceId);
                item.animate().scaleX(1.0f).scaleY(1.0f).setDuration(90).start();
            }
        }
    }

    private void openSidebarPanel(int parentId, int subId) {
        hideAllSidebarPanels();
        View sub = findViewById(subId);
        if (sub != null) {
            float density = getResources().getDisplayMetrics().density;
            sub.setVisibility(View.VISIBLE);
            sub.setAlpha(0.0f);
            sub.setTranslationX(-8.0f * density);
            sub.animate().alpha(1.0f).translationX(0.0f).setDuration(130).start();
        }
        setSidebarActiveItem(parentId);
        if (parentId != R.id.BTItemMouse && parentId != R.id.BTItemPause) {
            activeSidebarItemId = parentId;
            activeSidebarPanelId = subId;
        }
    }

    private void toggleOnClick(int parentId, int subId) {
        View parent = findViewById(parentId);
        View sub = findViewById(subId);
        if (parent != null && sub != null) {
            parent.setOnClickListener(v -> openSidebarPanel(parentId, subId));
        }
    }

    private ArrayAdapter<String> createSidebarSpinnerAdapter(String[] items) {
        return new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, items) {
            @NonNull
            @Override
            public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                TextView view = (TextView) super.getView(position, convertView, parent);
                view.setTextColor(Color.parseColor("#EEF7FF"));
                view.setTextSize(14);
                view.setSingleLine(true);
                return view;
            }

            @Override
            public View getDropDownView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
                TextView view = (TextView) super.getDropDownView(position, convertView, parent);
                view.setTextColor(Color.parseColor("#EEF7FF"));
                view.setBackgroundColor(Color.parseColor("#0E2231"));
                view.setTextSize(14);
                return view;
            }
        };
    }

    private void setupSidebarHudControls() {
        Switch       swHudMaster     = findViewById(R.id.SWHudMaster);
        Spinner      spHudStyle      = findViewById(R.id.SPHudStyle);
        LinearLayout llHudStyleRow   = findViewById(R.id.LLHudStyleRow);
        LinearLayout llModernOptions = findViewById(R.id.LLModernHudOptions);
        CheckBox     cbFps           = findViewById(R.id.CBHudFps);
        CheckBox     cbGpu           = findViewById(R.id.CBHudGpu);
        CheckBox     cbCpuRam        = findViewById(R.id.CBHudCpuRam);
        CheckBox     cbRam           = findViewById(R.id.CBHudRam);
        CheckBox     cbBattTemp      = findViewById(R.id.CBHudBattTemp);
        CheckBox     cbGraph         = findViewById(R.id.CBHudGraph);
        CheckBox     cbRenderer      = findViewById(R.id.CBHudRenderer);
        SeekBar      sbScale         = findViewById(R.id.SBHudScale);
        SeekBar      sbAlpha         = findViewById(R.id.SBHudAlpha);
        View         btResetHud      = findViewById(R.id.BTResetHud);

        int currentMode = 0;
        if      (modernHud  != null) currentMode = 2;
        else if (classicHud != null) currentMode = 1;
        else if (container  != null) {
            String extra = effectiveHudMode();
            if (!extra.isEmpty())           currentMode = Integer.parseInt(extra);
            else if (container.isShowFPS()) currentMode = 1;
        }

        boolean hudOn    = currentMode != 0;
        boolean isModern = currentMode == 2;

        if (spHudStyle != null) {
            ArrayAdapter<String> styleAdapter = createSidebarSpinnerAdapter(new String[]{getString(R.string.agvn_ui_library_hud_classic), getString(R.string.agvn_ui_library_hud_modern)});
            styleAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spHudStyle.setAdapter(styleAdapter);
            spHudStyle.setSelection(isModern ? 1 : 0, false);
        }
        if (llHudStyleRow  != null) llHudStyleRow.setVisibility(hudOn ? View.VISIBLE : View.GONE);
        if (llModernOptions != null) llModernOptions.setVisibility(isModern ? View.VISIBLE : View.GONE);

        if (modernHud != null) {
            syncModernHudSidebarUI(cbFps, cbGpu, cbCpuRam, cbRam, cbBattTemp, cbGraph, cbRenderer, sbScale, sbAlpha);
            bindModernHudCheckboxes(cbFps, cbGpu, cbCpuRam, cbRam, cbBattTemp, cbRenderer);
        }
        if (sbScale != null) sbScale.setOnValueChangeListener((sb, v, isFinal) -> {
            if (modernHud != null) modernHud.setHudScale(1f + (v - 50f) / 50f, isFinal);
        });
        if (sbAlpha != null) sbAlpha.setOnValueChangeListener((sb, v, isFinal) -> {
            if (modernHud != null) modernHud.setHudAlpha(v / 100f, isFinal);
        });
        if (btResetHud != null) btResetHud.setOnClickListener(v -> {
            if (swHudMaster != null && swHudMaster.isChecked() && spHudStyle != null && spHudStyle.getSelectedItemPosition() == 1) {
                if (modernHud != null) {
                    modernHud.forceReset();
                    syncModernHudSidebarUI(cbFps, cbGpu, cbCpuRam, cbRam, cbBattTemp, cbGraph, cbRenderer, sbScale, sbAlpha);
                }
            }
        });

        if (swHudMaster != null) {
            swHudMaster.setChecked(hudOn);
            swHudMaster.setOnCheckedChangeListener((btn, checked) -> {
                int style = resolveSelectedStyle(spHudStyle);
                if (checked) {
                    enableHudLazily(style);
                    if (llHudStyleRow  != null) llHudStyleRow.setVisibility(View.VISIBLE);
                    if (llModernOptions != null)
                        llModernOptions.setVisibility(style == 2 ? View.VISIBLE : View.GONE);
                    if (style == 2 && modernHud != null) {
                        syncModernHudSidebarUI(cbFps, cbGpu, cbCpuRam, cbRam, cbBattTemp, cbGraph, cbRenderer, sbScale, sbAlpha);
                        bindModernHudCheckboxes(cbFps, cbGpu, cbCpuRam, cbRam, cbBattTemp, cbRenderer);
                    }
                    saveHudModeToContainer(style);
                } else {
                    if (classicHud != null) classicHud.disableByUser();
                    if (modernHud  != null) modernHud.disableByUser();
                    if (llHudStyleRow  != null) llHudStyleRow.setVisibility(View.GONE);
                    if (llModernOptions != null) llModernOptions.setVisibility(View.GONE);
                    saveHudModeToContainer(0);
                }
            });
        }

        if (spHudStyle != null) {
            spHudStyle.post(() -> spHudStyle.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                        if (swHudMaster == null || !swHudMaster.isChecked()) return;
                        int newStyle = (pos == 1) ? 2 : 1;
                        if (classicHud != null) classicHud.disableByUser(false);
                        if (modernHud  != null) modernHud.disableByUser(false);
                        enableHudLazily(newStyle);
                        if (llModernOptions != null)
                            llModernOptions.setVisibility(newStyle == 2 ? View.VISIBLE : View.GONE);
                        if (newStyle == 2 && modernHud != null) {
                            syncModernHudSidebarUI(cbFps, cbGpu, cbCpuRam, cbRam, cbBattTemp, cbGraph, cbRenderer, sbScale, sbAlpha);
                            bindModernHudCheckboxes(cbFps, cbGpu, cbCpuRam, cbRam, cbBattTemp, cbRenderer);
                        }
                        saveHudModeToContainer(newStyle);
                    }
                    @Override public void onNothingSelected(AdapterView<?> p) {}
                }
            ));
        }
    }

    private void syncModernHudSidebarUI(CheckBox cbFps, CheckBox cbGpu, CheckBox cbCpuRam,
                                        CheckBox cbRam, CheckBox cbBattTemp, CheckBox cbGraph,
                                        CheckBox cbRenderer, SeekBar sbScale, SeekBar sbAlpha) {
        if (modernHud == null) return;
        modernHud.syncCheckboxes(cbFps, cbGpu, cbCpuRam, cbBattTemp, cbGraph, cbRenderer, cbRam);
        if (sbScale != null) sbScale.setValue((modernHud.getHudScale() - 1f) * 50f + 50f);
        if (sbAlpha != null) sbAlpha.setValue(modernHud.getHudAlpha() * 100f);
    }

    private void enableHudLazily(int style) {
        FrameLayout rootView = findViewById(R.id.FLXServerDisplay);
        if (rootView == null || xServerView == null) return;
        final XServerRendererView renderer = xServerView;

        boolean rendererAlreadyActive = (activeRendererWindowId != -1);

        if (style == 2) {
            if (modernHud == null) {
                modernHud = new WinlatorHUD(this);
                modernHud.setVisibility(View.GONE);
                rootView.addView(modernHud);
                renderer.setFrameRating(modernHud);
                if (rendererAlreadyActive) {

                    frameRatingWindowId = activeRendererWindowId;
                    renderer.setFpsWindowId(frameRatingWindowId);

                    final String name = lastRendererName;
                    modernHud.onRendererDetected(name);
                }
            }
            modernHud.enableByUser();
        } else {
            if (classicHud == null) {
                classicHud = new FrameRating(this, graphicsDriverConfig);
                classicHud.setVisibility(View.GONE);
                rootView.addView(classicHud);
                renderer.setFrameRating(classicHud);
                if (rendererAlreadyActive) {
                    frameRatingWindowId = activeRendererWindowId;
                    renderer.setFpsWindowId(frameRatingWindowId);
                    runOnUiThread(() -> classicHud.update());
                }
            }
            classicHud.enableByUser();
        }
    }

    private void bindModernHudCheckboxes(CheckBox cbFps, CheckBox cbGpu, CheckBox cbCpuRam,
            CheckBox cbRam, CheckBox cbBattTemp, CheckBox cbRenderer) {
        if (modernHud == null) return;
        if (cbFps      != null) cbFps.setOnCheckedChangeListener((b, v) -> modernHud.toggleElement(0, v));
        if (cbGpu      != null) cbGpu.setOnCheckedChangeListener((b, v) -> modernHud.toggleElement(2, v));
        if (cbCpuRam   != null) cbCpuRam.setOnCheckedChangeListener((b, v) -> modernHud.toggleElement(3, v));
        if (cbRam      != null) cbRam.setOnCheckedChangeListener((b, v) -> modernHud.toggleElement(7, v));
        if (cbBattTemp != null) cbBattTemp.setOnCheckedChangeListener((b, v) -> modernHud.toggleElement(4, v));
        if (cbRenderer != null) cbRenderer.setOnCheckedChangeListener((b, v) -> modernHud.toggleElement(6, v));
    }

    private int resolveSelectedStyle(Spinner spHudStyle) {
        if (spHudStyle == null) return 1;
        return spHudStyle.getSelectedItemPosition() == 1 ? 2 : 1;
    }

    /** AGVN: the game's own HUD choice, else the environment's ("" = never chosen). */
    public String effectiveHudMode() {
        String mode = shortcut != null ? shortcut.getExtra("hudMode") : "";
        return !mode.isEmpty() || container == null ? mode : container.getExtra("hudMode");
    }

    private void saveHudModeToContainer(int mode) {
        if (shortcut != null) { // AGVN: a game's HUD choice is its own, not every game's in the environment
            shortcut.putExtra("hudMode", String.valueOf(mode));
            shortcut.saveData();
        } else if (container != null) {
            container.putExtra("hudMode", String.valueOf(mode));
            container.setShowFPS(mode != 0);
            container.saveData();
        } else return;
        if (xServerView instanceof XServerView) {
            ((XServerView) xServerView).setShowFPS(mode != 0);
        }
    }

    private void setupSidebarGraphicsControls() {
        final boolean isVulkanRenderer = xServerView instanceof VulkanXServerView;

        View reshadePanel = findViewById(R.id.LLSubReshade);
        View postFxDivider = findViewById(R.id.VPostFXDivider);
        View postFxOptions = findViewById(R.id.LLPostFXOptions);

        if (reshadePanel != null) {
            reshadePanel.setVisibility(isVulkanRenderer ? View.VISIBLE : View.GONE);
        }
        if (postFxDivider != null) {
            postFxDivider.setVisibility(isVulkanRenderer ? View.VISIBLE : View.GONE);
        }
        if (postFxOptions != null) {
            postFxOptions.setVisibility(isVulkanRenderer ? View.VISIBLE : View.GONE);
        }

        final XServerRendererView renderer = xServerView;
        final VulkanXServerView  vkRenderer = renderer instanceof VulkanXServerView ? (VulkanXServerView) renderer : null;
        final XServerView nativeRenderer = renderer instanceof XServerView ? (XServerView) renderer : null;

        Spinner spNativeFPS        = findViewById(R.id.SPNativeFPS);
        View    llStandardOptions  = findViewById(R.id.LLStandardOptions);
        Switch  swEnableFSR        = findViewById(R.id.SWEnableFSR);
        Spinner spUpscalerMode     = findViewById(R.id.SPUpscalerMode);
        View    lblSharpnessHeader = findViewById(R.id.LBLSharpnessHeader);
        SeekBar sbSharpness        = findViewById(R.id.SBSharpness);
        Spinner spPostFXMode       = findViewById(R.id.SPPostFXMode);
        Spinner spColorMode        = findViewById(R.id.SPColorMode);
        View    btSaveGraphicsPreset = findViewById(R.id.BTSaveGraphicsPreset);
        View    llFrameGenOptions  = findViewById(R.id.LLFrameGenOptions);
        Spinner spFrameGenFPS      = findViewById(R.id.SPFrameGenFPS);

        if (llFrameGenOptions != null) llFrameGenOptions.setVisibility(View.GONE);
        if (spFrameGenFPS  != null) spFrameGenFPS.setVisibility(View.GONE);
        if (spColorMode    != null) spColorMode.setVisibility(View.GONE);
        if (llStandardOptions != null) llStandardOptions.setVisibility(isVulkanRenderer ? View.VISIBLE : View.GONE);
        if (btSaveGraphicsPreset != null) btSaveGraphicsPreset.setVisibility(isVulkanRenderer ? View.VISIBLE : View.GONE);
        if (nativeRenderer != null) {
            if (swEnableFSR        != null) swEnableFSR.setVisibility(View.GONE);
            if (spUpscalerMode     != null) spUpscalerMode.setVisibility(View.GONE);
            if (lblSharpnessHeader != null) lblSharpnessHeader.setVisibility(View.GONE);
            if (sbSharpness        != null) sbSharpness.setVisibility(View.GONE);
            if (spPostFXMode       != null) spPostFXMode.setVisibility(View.GONE);
        }

        final int[]    fpsValues = {0, 30, 60, 90, 120};
        final String[] fpsLabels = {getString(R.string.agvn_ui_library_off), "30 FPS", "60 FPS", "90 FPS", "120 FPS"};

        if (spNativeFPS != null) {
            ArrayAdapter<String> a = createSidebarSpinnerAdapter(fpsLabels);
            a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spNativeFPS.setAdapter(a);
            String savedFps = container != null ? container.getExtra("graphicsFpsPreset") : "";
            int savedFpsPos = savedFps.isEmpty() ? 0 : Integer.parseInt(savedFps);
            if (savedFpsPos < 0 || savedFpsPos >= fpsLabels.length) savedFpsPos = 0;
            spNativeFPS.setSelection(savedFpsPos);
            int initialFpsLimit = savedFpsPos < fpsValues.length ? fpsValues[savedFpsPos] : 0;
            if (vkRenderer != null) vkRenderer.setFpsLimit(initialFpsLimit);
            if (nativeRenderer != null) nativeRenderer.setFpsLimit(initialFpsLimit);
            spNativeFPS.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                    if (llStandardOptions != null) llStandardOptions.setVisibility(isVulkanRenderer ? View.VISIBLE : View.GONE);
                    if (llFrameGenOptions != null) llFrameGenOptions.setVisibility(View.GONE);
                    int fpsLimit = pos < fpsValues.length ? fpsValues[pos] : 0;
                    if (vkRenderer != null) vkRenderer.setFpsLimit(fpsLimit);
                    if (nativeRenderer != null) nativeRenderer.setFpsLimit(fpsLimit);
                    if (!isVulkanRenderer && container != null) {
                        container.putExtra("graphicsFpsPreset", String.valueOf(pos));
                        container.saveData();
                    }
                }
                @Override public void onNothingSelected(AdapterView<?> p) {}
            });
        }

        if (btSaveGraphicsPreset != null) {
            btSaveGraphicsPreset.setOnClickListener(v -> {
                if (container == null) return;
                container.putExtra("graphicsFpsPreset",
                    String.valueOf(spNativeFPS != null ? spNativeFPS.getSelectedItemPosition() : 0));
                if (vkRenderer != null) {
                    container.putExtra("graphicsFilterMode",
                        String.valueOf(swEnableFSR != null && swEnableFSR.isChecked()
                            ? (spUpscalerMode != null ? spUpscalerMode.getSelectedItemPosition() + 2 : 2) : 0));
                    container.putExtra("graphicsSharpness",
                        String.valueOf(sbSharpness != null ? sbSharpness.getValue() : 50f));
                    container.putExtra("graphicsPostFXMode",
                        String.valueOf(spPostFXMode != null ? spPostFXMode.getSelectedItemPosition() : 0));
                    container.putExtra("graphicsColorMode", "0");
                }
                container.saveData();
                Toast.makeText(this, R.string.agvn_ui_app_preset_saved, Toast.LENGTH_SHORT).show();
            });
        }

        if (vkRenderer == null) return;

        final String[] upscalerLabels = {"SGSR", "FSR", "Lanczos 2", getString(R.string.agvn_ui_app_filter_color_boost)};
        if (spUpscalerMode != null) {
            ArrayAdapter<String> a = createSidebarSpinnerAdapter(upscalerLabels);
            a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spUpscalerMode.setAdapter(a);
            spUpscalerMode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                    if (swEnableFSR != null && swEnableFSR.isChecked())
                        vkRenderer.setFilterMode(pos + 2);
                }
                @Override public void onNothingSelected(AdapterView<?> p) {}
            });
        }

        String savedSharp = container != null ? container.getExtra("graphicsSharpness") : "";
        float  initSharp  = savedSharp.isEmpty() ? 50f : Float.parseFloat(savedSharp);
        if (sbSharpness != null) {
            sbSharpness.setValue(initSharp);
            vkRenderer.setSharpness(initSharp / 100f);
            sbSharpness.setOnValueChangeListener((sb, v, isFinal) -> vkRenderer.setSharpness(v / 100f));
        }

        Runnable updateSharpnessVis = () -> {
            boolean fsrOn = swEnableFSR  != null && swEnableFSR.isChecked();
            boolean dlsOn = spPostFXMode != null && spPostFXMode.getSelectedItemPosition() == 1;
            int vis = (fsrOn || dlsOn) ? View.VISIBLE : View.GONE;
            if (lblSharpnessHeader != null) lblSharpnessHeader.setVisibility(vis);
            if (sbSharpness        != null) sbSharpness.setVisibility(vis);
        };

        // AGVN: the switch shows SGSR on where AgvnSharpScreen started with it
        String savedFilter = com.winlator.cmod.agvn.AgvnSharpScreen.sidebarSaved(this, container, agvnFilterMode(), agvnSharpChoice());
        boolean fsrOn = !savedFilter.isEmpty() && Integer.parseInt(savedFilter) > 0;
        if (swEnableFSR != null) {
            swEnableFSR.setChecked(fsrOn);
            if (spUpscalerMode != null)
                spUpscalerMode.setVisibility(fsrOn ? View.VISIBLE : View.GONE);
            if (fsrOn)
                vkRenderer.setFilterMode(spUpscalerMode != null
                    ? spUpscalerMode.getSelectedItemPosition() + 2 : 2);
            swEnableFSR.setOnCheckedChangeListener((btn, checked) -> {
                if (spUpscalerMode != null)
                    spUpscalerMode.setVisibility(checked ? View.VISIBLE : View.GONE);
                vkRenderer.setFilterMode(checked
                    ? (spUpscalerMode != null ? spUpscalerMode.getSelectedItemPosition() + 2 : 2)
                    : (container != null ? container.getRendererFilterMode() : 0));
                updateSharpnessVis.run();
            });
        }

        final String[] pfxLabels = {getString(R.string.agvn_ui_library_off), getString(R.string.agvn_nc_look_sharp), getString(R.string.agvn_nc_look_crt),
                getString(R.string.agvn_nc_look_vivid), getString(R.string.agvn_nc_look_natural)};
        if (spPostFXMode != null) {
            ArrayAdapter<String> a = createSidebarSpinnerAdapter(pfxLabels);
            a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spPostFXMode.setAdapter(a);

            String savedPFX = container != null ? container.getExtra("graphicsPostFXMode") : "";
            int initPFX = savedPFX.isEmpty() ? 0 : Integer.parseInt(savedPFX);
            if (initPFX < 0 || initPFX >= pfxLabels.length) initPFX = 0;

            spPostFXMode.setSelection(initPFX, false);
            if (initPFX > 0) vkRenderer.setPostFXMode(initPFX);

            spPostFXMode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override public void onItemSelected(AdapterView<?> p, View v, int pos, long id) {
                    vkRenderer.setPostFXMode(pos);
                    updateSharpnessVis.run();
                }
                @Override public void onNothingSelected(AdapterView<?> p) {}
            });
        }

        String savedPFXInit = container != null ? container.getExtra("graphicsPostFXMode") : "";
        boolean dlsRestored = !savedPFXInit.isEmpty() && Integer.parseInt(savedPFXInit) == 1;
        int sharpVis = (fsrOn || dlsRestored) ? View.VISIBLE : View.GONE;
        if (lblSharpnessHeader != null) lblSharpnessHeader.setVisibility(sharpVis);
        if (sbSharpness        != null) sbSharpness.setVisibility(sharpVis);

        final String[] frameGenLabels = {getString(R.string.agvn_ui_app_framegen_interpolate_2x), getString(R.string.agvn_ui_app_framegen_always_on)};
        if (spFrameGenFPS != null) {
            ArrayAdapter<String> a = createSidebarSpinnerAdapter(frameGenLabels);
            a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spFrameGenFPS.setAdapter(a);
        }

    }

        private void setupSidebarInputControls() {
        if (inputControlsView == null || inputControlsManager == null) return;

        Spinner spInputControlsProfile = findViewById(R.id.SPInputControlsProfile);
        Switch swShowTouchscreenControls = findViewById(R.id.SWShowTouchscreenControls);
        Switch swEnableTimeout = findViewById(R.id.SWEnableTouchscreenTimeout);
        Switch swEnableHaptics = findViewById(R.id.SWEnableTouchscreenHaptics);
        View btInputControlsSettings = findViewById(R.id.BTInputControlsSettings);
        SeekBar sbControlsOpacity = findViewById(R.id.SBControlsOpacity);

        if (spInputControlsProfile == null)
            return;

        final int[] agvnListed = {-1}; // AGVN: the item the list was set to; another one is the player's pick
        Runnable loadProfileSpinner = () -> {
            ArrayList<ControlsProfile> profiles = inputControlsManager.getProfiles(true);
            ArrayList<String> profileItems = new ArrayList<>();
            int selectedPosition = 0;
            profileItems.add("-- " + getString(R.string.disabled) + " --");
            for (int i = 0; i < profiles.size(); i++) {
                ControlsProfile profile = profiles.get(i);
                if (inputControlsView.getProfile() != null && profile.id == inputControlsView.getProfile().id)
                    selectedPosition = i + 1;
                profileItems.add(profile.getName());
            }

            ArrayAdapter<String> adapter = createSidebarSpinnerAdapter(profileItems.toArray(new String[0]));
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
            spInputControlsProfile.setAdapter(adapter);
            spInputControlsProfile.setSelection(selectedPosition, false);
            agvnListed[0] = selectedPosition;
        };
        agvnReloadProfileSpinner = loadProfileSpinner; // AGVN
        loadProfileSpinner.run();

        if (swShowTouchscreenControls != null)
            swShowTouchscreenControls.setChecked(inputControlsView.isShowTouchscreenControls());
        if (swEnableTimeout != null)
            swEnableTimeout.setChecked(preferences.getBoolean(com.winlator.cmod.agvn.AgvnKeysFade.PREF, false)); // AGVN
        if (swEnableHaptics != null)
            swEnableHaptics.setChecked(preferences.getBoolean("touchscreen_haptics_enabled", false));

        if (sbControlsOpacity != null) {
            sbControlsOpacity.setValue(preferences.getFloat("overlay_opacity", InputControlsView.DEFAULT_OVERLAY_OPACITY) * 100f);
            sbControlsOpacity.setOnValueChangeListener((sb, v, isFinal) -> {
                float opacity = v / 100f;
                if (isFinal) preferences.edit().putFloat("overlay_opacity", opacity).apply();
                inputControlsView.setOverlayOpacity(opacity);
                inputControlsView.invalidate();
            });
        }

        Runnable applySidebarInputControls = () -> {
            if (swShowTouchscreenControls != null) {
                boolean showControls = swShowTouchscreenControls.isChecked();
                inputControlsView.setShowTouchscreenControls(showControls);
                preferences.edit().putBoolean("show_touchscreen_controls_enabled", showControls).apply();
            }

            boolean isTimeoutEnabled = swEnableTimeout != null && swEnableTimeout.isChecked();
            boolean isHapticsEnabled = swEnableHaptics != null && swEnableHaptics.isChecked();
            SharedPreferences.Editor editor = preferences.edit();
            editor.putBoolean(com.winlator.cmod.agvn.AgvnKeysFade.PREF, isTimeoutEnabled); // AGVN
            agvnKeysFade.set(isTimeoutEnabled);
            editor.putBoolean("touchscreen_haptics_enabled", isHapticsEnabled);
            editor.putInt("selected_profile_index", spInputControlsProfile.getSelectedItemPosition() - 1);
            editor.apply();

            int position = spInputControlsProfile.getSelectedItemPosition();
            ArrayList<ControlsProfile> profiles = inputControlsManager.getProfiles();
            if (position > 0 && position - 1 < profiles.size()) {
                showInputControls(profiles.get(position - 1));
            } else {
                hideInputControls();
            }

            if (isTimeoutEnabled && inputControlsView.getVisibility() == View.VISIBLE) {
                startTouchscreenTimeout();
            } else if (touchpadView != null) {
                touchpadView.setOnTouchListener(null);
            }
        };

        spInputControlsProfile.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                applySidebarInputControls.run();
                if (position != agvnListed[0]) // AGVN: the player's pick stays the game's (agvn/AgvnControlsSets)
                    com.winlator.cmod.agvn.AgvnControlsSets.sidebarPicked(shortcut, inputControlsView.getProfile());
                agvnListed[0] = position;
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        if (swShowTouchscreenControls != null)
            swShowTouchscreenControls.setOnCheckedChangeListener((buttonView, isChecked) -> applySidebarInputControls.run());
        if (swEnableTimeout != null)
            swEnableTimeout.setOnCheckedChangeListener((buttonView, isChecked) -> applySidebarInputControls.run());
        if (swEnableHaptics != null)
            swEnableHaptics.setOnCheckedChangeListener((buttonView, isChecked) -> applySidebarInputControls.run());

        if (btInputControlsSettings != null) {
            btInputControlsSettings.setOnClickListener(v -> {
                int position = spInputControlsProfile.getSelectedItemPosition();
                Intent intent = new Intent(this, MainActivity.class);
                intent.putExtra("edit_input_controls", true);
                intent.putExtra("selected_profile_id",
                        position > 0 ? inputControlsManager.getProfiles().get(position - 1).id : 0);
                agvnEditedProfileId = intent.getIntExtra("selected_profile_id", 0); // AGVN
                editInputControlsCallback = () -> {
                    hideInputControls();
                    inputControlsManager.loadProfiles(true);
                    agvnShowEditedControls(); // AGVN: the controls just edited come back
                    loadProfileSpinner.run();
                    applySidebarInputControls.run();
                };
                controlsEditorActivityResultLauncher.launch(intent);
            });
        }
    }

    private void showInputControlsDialog() {
        final ContentDialog dialog = new ContentDialog(this, R.layout.input_controls_dialog);
        dialog.setTitle(R.string.input_controls);
        dialog.setIcon(R.drawable.icon_input_controls);

        final Spinner sProfile = dialog.findViewById(R.id.SProfile);

        dialog.getWindow().setBackgroundDrawableResource(
                isDarkMode ? R.drawable.content_dialog_background_dark : R.drawable.content_dialog_background);
        sProfile.setPopupBackgroundResource(
                isDarkMode ? R.drawable.content_dialog_background_dark : R.drawable.content_dialog_background);

        int textColor = ContextCompat.getColor(this, isDarkMode ? R.color.white : R.color.black);
        ViewGroup dialogViewGroup = (ViewGroup) dialog.getWindow().getDecorView().findViewById(android.R.id.content);
        setTextColorForDialog(dialogViewGroup, textColor);

        Runnable loadProfileSpinner = () -> {
            ArrayList<ControlsProfile> profiles = inputControlsManager.getProfiles(true);
            ArrayList<String> profileItems = new ArrayList<>();
            int selectedPosition = 0;
            profileItems.add("-- " + getString(R.string.disabled) + " --");
            for (int i = 0; i < profiles.size(); i++) {
                ControlsProfile profile = profiles.get(i);
                if (inputControlsView.getProfile() != null && profile.id == inputControlsView.getProfile().id)
                    selectedPosition = i + 1;
                profileItems.add(profile.getName());
            }

            sProfile.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, profileItems));
            sProfile.setSelection(selectedPosition);
        };
        loadProfileSpinner.run();

        final CheckBox cbShowTouchscreenControls = dialog.findViewById(R.id.CBShowTouchscreenControls);
        cbShowTouchscreenControls.setChecked(inputControlsView.isShowTouchscreenControls());

        final CheckBox cbEnableTimeout = dialog.findViewById(R.id.CBEnableTimeout);
        cbEnableTimeout.setChecked(preferences.getBoolean("touchscreen_timeout_enabled", false));

        final CheckBox cbEnableHaptics = dialog.findViewById(R.id.CBEnableHaptics);
        cbEnableHaptics.setChecked(preferences.getBoolean("touchscreen_haptics_enabled", false));

        final Runnable updateProfile = () -> {
            int position = sProfile.getSelectedItemPosition();
            if (position > 0) {
                showInputControls(inputControlsManager.getProfiles().get(position - 1));
            } else
                hideInputControls();
        };

        dialog.findViewById(R.id.BTSettings).setOnClickListener((v) -> {
            int position = sProfile.getSelectedItemPosition();
            Intent intent = new Intent(this, MainActivity.class);
            intent.putExtra("edit_input_controls", true);
            intent.putExtra("selected_profile_id",
                    position > 0 ? inputControlsManager.getProfiles().get(position - 1).id : 0);
            agvnEditedProfileId = intent.getIntExtra("selected_profile_id", 0); // AGVN
            editInputControlsCallback = () -> {
                hideInputControls();
                inputControlsManager.loadProfiles(true);
                agvnShowEditedControls(); // AGVN: the controls just edited come back
                loadProfileSpinner.run();
                updateProfile.run();
            };
            controlsEditorActivityResultLauncher.launch(intent);
        });

        dialog.setOnConfirmCallback(() -> {
            inputControlsView.setShowTouchscreenControls(cbShowTouchscreenControls.isChecked());
            boolean isTimeoutEnabled = cbEnableTimeout.isChecked();
            boolean isHapticsEnabled = cbEnableHaptics.isChecked();
            SharedPreferences.Editor editor = preferences.edit();
            editor.putBoolean("touchscreen_timeout_enabled", isTimeoutEnabled);
            editor.putBoolean("touchscreen_haptics_enabled", isHapticsEnabled);
            editor.apply();

            if (isTimeoutEnabled) {
                startTouchscreenTimeout();
            } else {
                touchpadView.setOnTouchListener(null);
            }
            int position = sProfile.getSelectedItemPosition();
            if (position > 0) {
                showInputControls(inputControlsManager.getProfiles().get(position - 1));
            } else
                hideInputControls();
            updateProfile.run();
        });

        dialog.setOnCancelCallback(updateProfile::run);

        dialog.setCanceledOnTouchOutside(false);
        dialog.show();
    }

    /**
     * AGVN: back from the controls screen opened in the game, the profile it ended on (else the one it opened) is shown
     * again, edits included, and kept as this game's. Upstream rebuilt the profile list from the controls it had just
     * hidden, so the list fell to "Disabled" and the game went on without controls.
     */
    private void agvnShowEditedControls() {
        ControlsProfile profile = agvnEditedProfileId > 0 ? inputControlsManager.getProfile(agvnEditedProfileId) : null;
        if (profile == null) return;
        showInputControls(profile);
        com.winlator.cmod.agvn.AgvnControlsFork.rememberShown(shortcut, profile);
    }

    /** AGVN: the game that loaded on while the player was away is up, and the player is still away: it stops now. */
    private void agvnPauseAway() {
        if (!agvnAway || isFinishing() || exiting.get()) return;
        com.winlator.cmod.agvn.AgvnGamePause.paused(true);
        ProcessHelper.pauseAllWineProcesses();
        agvnRest(true);
    }

    /**
     * AGVN: while the game is stopped (the player left the app, the screen went off, ⏸) what still ran for it rests: the
     * sound output (agvn/AgvnAudioRest) and the X server's cursor check, 60 times a second until the app restarted.
     * Players found AGVN costly on battery in the background (09/10/2026).
     */
    private void agvnRest(boolean rest) {
        if (xServer != null) xServer.cursorLocker.setEnabled(!rest && !xServer.isRelativeMouseMovement());
        com.winlator.cmod.agvn.AgvnAudioRest.set(environment != null ? environment.getComponent(PulseAudioComponent.class) : null, rest);
    }

    /**
     * AGVN: the game's views get the focus back from the sidebar, which kept it after closing: the on-screen keys when
     * they show (a gamepad's sticks reach them), else the touchpad. A held mouse goes to the focused view too.
     */
    private void agvnFocusGame() {
        if (inputControlsView != null && inputControlsView.getVisibility() == View.VISIBLE && inputControlsView.getProfile() != null)
            inputControlsView.requestFocus();
        else if (touchpadView != null)
            touchpadView.requestFocus();
    }

    private void simulateConfirmInputControlsDialog() {

        boolean isShowTouchscreenControls = preferences.getBoolean("show_touchscreen_controls_enabled", false);

        inputControlsView.setShowTouchscreenControls(isShowTouchscreenControls);

        boolean isTimeoutEnabled = preferences.getBoolean("touchscreen_timeout_enabled", false);
        boolean isHapticsEnabled = preferences.getBoolean("touchscreen_haptics_enabled", false);

        SharedPreferences.Editor editor = preferences.edit();
        editor.putBoolean("touchscreen_timeout_enabled", isTimeoutEnabled);
        editor.putBoolean("touchscreen_haptics_enabled", isHapticsEnabled);
        editor.apply();

        int selectedProfileIndex = preferences.getInt("selected_profile_index", -1);

        if (selectedProfileIndex >= 0 && selectedProfileIndex < inputControlsManager.getProfiles().size()) {

            ControlsProfile profile = inputControlsManager.getProfiles().get(selectedProfileIndex);
            showInputControls(profile);
        } else {

            hideInputControls();
        }

        if (isTimeoutEnabled && inputControlsView.getVisibility() == View.VISIBLE) {
            startTouchscreenTimeout();
        } else {
            touchpadView.setOnTouchListener(null);
        }

        Log.d("XServerDisplayActivity", "Input controls simulated confirmation executed.");
    }

    private void startTouchscreenTimeout() {
        if (timeoutHandler != null && hideControlsRunnable != null) {
            timeoutHandler.removeCallbacks(hideControlsRunnable);
        }

        if (DISABLE_TOUCHSCREEN_AUTO_HIDE) {
            Log.d("XServerDisplayActivity", "Touchscreen auto-hide disabled; controls remain visible.");
            if (touchpadView != null) {
                touchpadView.setOnTouchListener(null);
            }
            if (inputControlsView != null && inputControlsView.getProfile() != null) {
                inputControlsView.setVisibility(View.VISIBLE);
            }
            return;
        }

        boolean isTimeoutEnabled = preferences.getBoolean("touchscreen_timeout_enabled", false);

        if (isTimeoutEnabled) {
            if (inputControlsView != null && inputControlsView.getProfile() != null) {
                inputControlsView.setVisibility(View.VISIBLE);
            }
            Log.d("XServerDisplayActivity", "Timeout is enabled, setting up timeout logic.");

            touchpadView.setOnTouchListener((v, event) -> {
                int action = event.getActionMasked();
                if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
                    if (inputControlsView != null && inputControlsView.getProfile() != null) {
                        inputControlsView.setVisibility(View.VISIBLE);
                    }

                    timeoutHandler.removeCallbacks(hideControlsRunnable);
                    timeoutHandler.postDelayed(hideControlsRunnable, 5000);
                }

                return false;
            });

            timeoutHandler.postDelayed(hideControlsRunnable, 5000);
        } else {
            Log.d("XServerDisplayActivity", "Timeout is disabled, controls will stay visible.");

            if (inputControlsView != null && inputControlsView.getProfile() != null) {
                inputControlsView.setVisibility(View.VISIBLE);
            }
            timeoutHandler.removeCallbacks(hideControlsRunnable);
            touchpadView.setOnTouchListener(null);
        }
    }

    private void showInputControls(ControlsProfile profile) {
        if (timeoutHandler != null && hideControlsRunnable != null) {
            timeoutHandler.removeCallbacks(hideControlsRunnable);
        }

        inputControlsView.setProfile(profile);
        inputControlsView.setVisibility(View.VISIBLE);
        agvnKeysFade.show(); // AGVN
        inputControlsView.requestFocus();

        touchpadView.setSensitivity(profile.getCursorSpeed() * globalCursorSpeed);
        // AGVN: keep the two-finger tap right-click with on-screen controls; fingers on a control never reach the touchpad

        inputControlsView.invalidate();
        winHandler.sendGamepadState();
    }

    private void hideInputControls() {
        if (timeoutHandler != null && hideControlsRunnable != null) {
            timeoutHandler.removeCallbacks(hideControlsRunnable);
        }

        inputControlsView.setShowTouchscreenControls(true);
        inputControlsView.setVisibility(View.GONE);
        inputControlsView.setProfile(null);

        touchpadView.setSensitivity(globalCursorSpeed);
        touchpadView.setPointerButtonLeftEnabled(true);
        touchpadView.setPointerButtonRightEnabled(true);

        inputControlsView.invalidate();
        winHandler.sendGamepadState();
    }

    private String getSelectedOpenGLDriver() {
        return com.winlator.cmod.agvn.AgvnOpenGlCheck.openGl(this, graphicsDriver, graphicsDriverConfig.get("version")); // AGVN: Zink where freedreno failed
    }

    private void extractOpenGLDriver(File rootDir) {
        com.winlator.cmod.agvn.AgvnOpenGlCheck.forgetMixedUp(this, containerManager.getContainers()); // AGVN
        String selectedDriver = getSelectedOpenGLDriver();
        // AGVN: the marker carries the bundled build's revision, so a new opengl_zink.tzst reaches existing containers;
        // it is beside the files, which all containers share (AgvnGlDriver)
        String vulkanDriver = graphicsDriverConfig.get("version");
        File pair = com.winlator.cmod.agvn.AgvnGlPair.of(this, graphicsDriver, vulkanDriver); // AGVN: from a downloaded Turnip
        String marker = pair != null ? com.winlator.cmod.agvn.AgvnGlPair.marker(vulkanDriver)
                : com.winlator.cmod.agvn.AgvnGlDriver.marker(selectedDriver);
        String installedDriver = com.winlator.cmod.agvn.AgvnGlDriver.installed(rootDir);

        if (!firstTimeBoot && marker.equals(installedDriver))
            return;

        Log.d("XServerDisplayActivity", "Installing OpenGL driver " + selectedDriver
                + " (installed: '" + installedDriver + "')");

        com.winlator.cmod.agvn.AgvnGlDriver.removeOldGallium(rootDir); // AGVN: drop the previous Mesa's libgallium
        boolean extracted = pair != null ? TarCompressorUtils.extract(TarCompressorUtils.Type.ZSTD, pair, rootDir)
                : TarCompressorUtils.extract(TarCompressorUtils.Type.ZSTD, this,
                "graphics_driver/opengl_" + selectedDriver + ".tzst", rootDir);
        if (!extracted && com.winlator.cmod.agvn.AgvnGlPair.failed(this, marker)) { // AGVN: damaged, so the app's own
            extractOpenGLDriver(rootDir);
            return;
        }
        if (!extracted) {
            Log.e("XServerDisplayActivity", "Failed to extract OpenGL driver " + selectedDriver);
            return;
        }

        com.winlator.cmod.agvn.AgvnGlDriver.setInstalled(rootDir, marker); // AGVN
    }

    private boolean isMesaGlVersionOverrideManual() {
        if (shortcut != null) {
            String shortcutEnvironment = shortcut.getExtra("envVars", "");
            EnvVars shortcutEnvVars = new EnvVars(shortcutEnvironment);
            if (shortcutEnvVars.has("MESA_GL_VERSION_OVERRIDE")) {
                return !"1".equals(shortcut.getExtra("autoMesaGlVersionOverride", "0"));
            }
        }

        if (container == null) return false;
        EnvVars containerEnvVars = new EnvVars(container.getEnvVars());
        return containerEnvVars.has("MESA_GL_VERSION_OVERRIDE")
                && !"1".equals(container.getExtra("autoMesaGlVersionOverride", "0"));
    }

    private void applyOpenGLDriverEnvVars() {
        boolean freedreno = "freedreno".equals(getSelectedOpenGLDriver());

        envVars.put("GALLIUM_DRIVER", freedreno ? "freedreno" : "zink");
        envVars.put("MESA_LOADER_DRIVER_OVERRIDE", freedreno ? "kgsl" : "zink");

        if (freedreno) {
            if (!envVars.has("MESA_GL_VERSION_OVERRIDE")) envVars.put("MESA_GL_VERSION_OVERRIDE", "3.3");
            envVars.remove("ZINK_DESCRIPTORS");
            envVars.remove("ZINK_DEBUG");
            envVars.remove("ZINK_INLINE_UNIFORMS");
            if (!envVars.has("FD_MESA_DEBUG")) envVars.put("FD_MESA_DEBUG", "hiprio");
            if (!envVars.has("vblank_mode")) envVars.put("vblank_mode", "0");
        } else {
            if (!isMesaGlVersionOverrideManual()
                    && "3.3".equals(envVars.get("MESA_GL_VERSION_OVERRIDE"))) {
                envVars.remove("MESA_GL_VERSION_OVERRIDE");
            }
            if (!envVars.has("ZINK_DESCRIPTORS")) envVars.put("ZINK_DESCRIPTORS", "lazy");
            if (!envVars.has("ZINK_DEBUG")) envVars.put("ZINK_DEBUG", "compact");
            if (shortcut != null) // AGVN: Godot games need OpenGL 3.3
                com.winlator.cmod.agvn.AgvnGlDriver.forGodot(shortcut.getExtra(com.winlator.cmod.agvn.AgvnGameImporter.EXTRA_ENGINE), envVars);
        }
    }

    private void extractGraphicsDriverFiles() {
        String requestedDriverId = graphicsDriverConfig.get("version");
        String adrenoToolsDriverId = com.winlator.cmod.agvn.DriverSafety.resolveUsable(this, requestedDriverId);
        if (!adrenoToolsDriverId.equalsIgnoreCase(requestedDriverId)) {
            Log.w("AGVN", "fallback " + requestedDriverId + " -> " + adrenoToolsDriverId);
            graphicsDriverConfig.put("version", adrenoToolsDriverId);
            String from = requestedDriverId, to = adrenoToolsDriverId;
            if (com.winlator.cmod.agvn.DriverSafety.tellFallback(this, shortcut, from, to)) // AGVN: not at every start
                runOnUiThread(() -> Toast.makeText(this, getString(R.string.agvn_driver_fallback, from, to), Toast.LENGTH_LONG).show());
        }

        Log.d("GraphicsDriverExtraction", "Adrenotools DriverID: " + adrenoToolsDriverId);

        File rootDir = imageFs.getRootDir();

        if (dxwrapper.contains("dxvk")) {
            DXVKConfigDialog.setEnvVars(this, dxwrapperConfig, envVars);
            String version = dxwrapperConfig.get("version");
            if (com.winlator.cmod.agvn.AgvnDxvkPick.isSarek(version)) { // AGVN: an installed Sarek too, not only upstream's
                Log.d("GraphicsDriverExtraction", "Disabling Wrapper PATCH_OPCONSTCOMP SPIR-V pass");
                envVars.put("WRAPPER_NO_PATCH_OPCONSTCOMP", "1");
            }
        } else {
            WineD3DConfigDialog.setEnvVars(this, dxwrapperConfig, envVars);
        }

        boolean useDRI3 = preferences.getBoolean("use_dri3", true);
        if (!useDRI3) {
            envVars.put("MESA_VK_WSI_DEBUG", "sw");
        }

        envVars.put("VK_ICD_FILENAMES", imageFs.getShareDir() + "/vulkan/icd.d/wrapper_icd.aarch64.json");
        if (!envVars.has("WRAPPER_LOG_LEVEL")) { // AGVN: the wrapper's errors (memory it could not allocate or map) into
            // AGVN: "debug" for one start of an Electra game the driver refused memory to (AgvnElectra.driverLog)
            boolean all = com.winlator.cmod.agvn.AgvnElectra.driverLog();
            envVars.put("WRAPPER_LOG_LEVEL", all ? "debug" : "error"); // Wine's output, which the session keeps (wine-cuoi.txt); it
            envVars.put("WRAPPER_LOG_FILE", "stdout"); // writes nothing while all goes well
        }

        // AGVN: the names are git's for the packages, so a phone in use unpacks a changed one (AgvnWrapperPackageTest)
        File graphicsRuntimeMarker = new File(rootDir,
                "usr/lib/.winlator-graphics-runtime-ecafa6d7-1b3b4f12-v2");
        if (firstTimeBoot || !graphicsRuntimeMarker.isFile()) {
            Log.d("XServerDisplayActivity", "Installing paired Pipetto wrapper and common graphics runtime");
            boolean whole = TarCompressorUtils.extract(TarCompressorUtils.Type.ZSTD, this, "graphics_driver/wrapper" + ".tzst",
                    rootDir);
            whole &= TarCompressorUtils.extract(TarCompressorUtils.Type.ZSTD, this, "graphics_driver/extra_libs" + ".tzst",
                    rootDir);
            if (whole) FileUtils.writeString(graphicsRuntimeMarker, // AGVN: cut short on a full phone, it is done again
                    "wrapper=ecafa6d7;extra_libs=1b3b4f12;opengl=split-v1");
        }
        // AGVN: 22 MB that versions up to 0.1.148 unpacked and nothing ever loaded
        new File(rootDir, "usr/lib/libVkLayer_khronos_validation.so").delete();

        extractOpenGLDriver(rootDir);

        if (!"System".equals(adrenoToolsDriverId)) {
            AdrenotoolsManager adrenotoolsManager = new AdrenotoolsManager(this);
            adrenotoolsManager.setDriverById(envVars, imageFs, adrenoToolsDriverId);
        }

        String vulkanVersion = graphicsDriverConfig.get("vulkanVersion");
        int vulkanVersionPatch = com.winlator.cmod.agvn.DriverSafety.parseVulkanPatch(GPUInformation.getVulkanVersion(adrenoToolsDriverId, this));
        vulkanVersion = vulkanVersion + "." + vulkanVersionPatch;
        envVars.put("WRAPPER_VK_VERSION", vulkanVersion);

        String blacklistedExtensions = graphicsDriverConfig.get("blacklistedExtensions");
        blacklistedExtensions = com.winlator.cmod.agvn.AgvnDriverParts.hidden(adrenoToolsDriverId, // AGVN: ray tracing hangs two Xclipse
                com.winlator.cmod.agvn.DriverSafety.getGpuRenderer(this), blacklistedExtensions);
        envVars.put("WRAPPER_EXTENSION_BLACKLIST", blacklistedExtensions);

        String gpuName = graphicsDriverConfig.get("gpuName");
        String dxvkVersion = dxwrapperConfig.get("version");
        if (!gpuName.equals("Device") && !com.winlator.cmod.agvn.AgvnDxvkPick.isSarek(dxvkVersion)) {
            envVars.put("WRAPPER_DEVICE_NAME", gpuName);
            envVars.put("WRAPPER_DEVICE_ID", WineD3DConfigDialog.getDeviceIdFromGPUName(this, gpuName));
            envVars.put("WRAPPER_VENDOR_ID", WineD3DConfigDialog.getVendorIdFromGPUName(this, gpuName));
        }

        String maxDeviceMemory = graphicsDriverConfig.get("maxDeviceMemory");
        if (maxDeviceMemory != null && Integer.parseInt(maxDeviceMemory) > 0)
            envVars.put("WRAPPER_VMEM_MAX_SIZE", maxDeviceMemory);

        String presentMode = graphicsDriverConfig.get("presentMode");
        if (presentMode.contains("immediate")) {
            envVars.put("WRAPPER_MAX_IMAGE_COUNT", "1");
        }
        envVars.put("MESA_VK_WSI_PRESENT_MODE", presentMode);

        String resourceType = graphicsDriverConfig.get("resourceType");
        envVars.put("WRAPPER_RESOURCE_TYPE", resourceType);

        String syncFrame = graphicsDriverConfig.get("syncFrame");
        if (syncFrame.equals("1"))
            envVars.put("MESA_VK_WSI_DEBUG", "forcesync");

        String disablePresentWait = graphicsDriverConfig.get("disablePresentWait");
        envVars.put("WRAPPER_DISABLE_PRESENT_WAIT", disablePresentWait);

        // AGVN: Turnip reads BCn textures itself; the wrapper's emulation only slows loading and costs RAM
        String bcnEmulation = com.winlator.cmod.agvn.AgvnBcn.effective(graphicsDriverConfig.get("bcnEmulation"), adrenoToolsDriverId);
        String bcnEmulationType = graphicsDriverConfig.get("bcnEmulationType");
        // AGVN: a game set to the app's own unpacker (libagvnbcn.so): the two below stay off
        if (com.winlator.cmod.agvn.AgvnBcnLayer.on(this, envVars, rootDir, bcnEmulation, bcnEmulationType)) bcnEmulation = "none";
        com.winlator.cmod.agvn.AgvnMovieRows.apply(this, envVars, rootDir); // AGVN: Electra's movies on Turnip

        switch (bcnEmulation) {
            case "auto" -> {
                if (bcnEmulationType.equals("compute") && GPUInformation.getVendorID(null, null) != 0x5143) {
                    envVars.put("ENABLE_BCN_COMPUTE", "1");
                    envVars.put("BCN_COMPUTE_AUTO", "1");
                }
                envVars.put("WRAPPER_EMULATE_BCN", "3");
            }
            case "full" -> {
                if (bcnEmulationType.equals("compute") && GPUInformation.getVendorID(null, null) != 0x5143) {
                    envVars.put("ENABLE_BCN_COMPUTE", "1");
                    envVars.put("BCN_COMPUTE_AUTO", "0");
                }
                envVars.put("WRAPPER_EMULATE_BCN", "2");
            }
            case "none" -> envVars.put("WRAPPER_EMULATE_BCN", "0");
            default -> envVars.put("WRAPPER_EMULATE_BCN", "1");
        }

        String bcnEmulationCache = graphicsDriverConfig.get("bcnEmulationCache");
        envVars.put("WRAPPER_USE_BCN_CACHE", bcnEmulationCache);

        if (xServer.getSurfaceFormat() == Drawable.HAL_PIXEL_FORMAT_RGBA_8888) {
            envVars.put("WRAPPER_SURFACE_FORMAT", "rgba8");
        }

        if (!vkbasaltConfig.isEmpty()) {
            envVars.put("ENABLE_VKBASALT", "1");
            envVars.put("VKBASALT_CONFIG", vkbasaltConfig);
        }
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent event) {
        com.winlator.cmod.agvn.AgvnMemoryWatch.touched(); // AGVN: memory growth only counts while nobody plays
        if (agvnMouseCursor != null) agvnMouseCursor.on(event); // AGVN: a mouse click shows the pointer, a finger hides it
        if (agvnKeysFade != null) agvnKeysFade.on(event); // AGVN: a finger brings the on-screen keys back
        // AGVN: over a stopped game the cover takes the touches, a tap goes on with the game (agvn/AgvnPausedCover)
        if (isPaused && !agvnPausedCover.isUp() && (drawerLayout == null || !drawerLayout.isDrawerOpen(GravityCompat.START))) return true;
        return super.dispatchTouchEvent(event);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent event) {
        com.winlator.cmod.agvn.AgvnMemoryWatch.touched();
        if (xServer != null) com.winlator.cmod.agvn.AgvnInputDevices.click(event, false, xServer.isMouseDisabled());
        if (agvnMouseCursor != null) agvnMouseCursor.on(event); // AGVN: a mouse moving shows the pointer in touch play
        if (agvnMouseHold != null) agvnMouseHold.on(event); // AGVN: a mouse the game should hold comes in as a pointer
        if (agvnWinPad != null && agvnWinPad.motion(event)) return true; // AGVN
        boolean handledByWinHandler = false;
        boolean handledByTouchpadView = false;

        if (winHandler != null) {
            handledByWinHandler = winHandler.onGenericMotionEvent(event);
            if (handledByWinHandler) {

            }
        }

        if (touchpadView != null) {
            handledByTouchpadView = touchpadView.onExternalMouseEvent(event);
            if (handledByTouchpadView) {

            }
        }

        boolean handledBySuper = super.dispatchGenericMotionEvent(event);
        if (!handledBySuper) {

        }

        return handledByWinHandler || handledByTouchpadView || handledBySuper;
    }

    private static final int RECAPTURE_DELAY_MS = 10000;

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        com.winlator.cmod.agvn.AgvnMemoryWatch.touched();
        if (agvnWinPad != null && agvnWinPad.key(event)) return true; // AGVN

        if (event.getAction() == KeyEvent.ACTION_DOWN) {
            if (event.getKeyCode() == KeyEvent.KEYCODE_BUTTON_MODE || event.getKeyCode() == KeyEvent.KEYCODE_HOME
                    || event.getKeyCode() == KeyEvent.KEYCODE_BUTTON_SELECT) {
                boolean handled = inputControlsView.onKeyEvent(event)
                        || (winHandler != null && winHandler.onKeyEvent(event))
                                && (xServer != null && xServer.keyboard.onKeyEvent(event));
                return true;
            }
        }

        // AGVN: same order as before; a keyboard Android also calls a gamepad keeps its typing and system keys
        boolean bound = inputControlsView.onKeyEvent(event);
        boolean toGamepad = !bound && winHandler.onKeyEvent(event);
        boolean toKeyboard = !bound && !toGamepad && xServer.keyboard.onKeyEvent(event);
        com.winlator.cmod.agvn.AgvnInputDevices.key(event, bound || toKeyboard);
        return toKeyboard
                || (!com.winlator.cmod.agvn.AgvnInputDevices.gamepadKey(event) && super.dispatchKeyEvent(event));
    }

    public InputControlsView getInputControlsView() {
        return inputControlsView;
    }

    /** AGVN: the status line in the corner (a slow start, Wine's debug notice). */
    public com.winlator.cmod.agvn.AgvnStatusLine agvnStatus() {
        return agvnStatus;
    }

    // AGVN: hooks for the in-game controls editor (agvn/AgvnControlsBar, AgvnControlsEditor); UI thread only
    public Shortcut agvnShortcut() {
        return shortcut;
    }

    public InputControlsManager agvnControlsManager() {
        return inputControlsManager;
    }

    public void agvnShowControls(ControlsProfile profile) {
        showInputControls(profile);
    }

    public void agvnHideControls() {
        hideInputControls();
    }

    // AGVN: "Vừa màn hình" (agvn/AgvnScreenFit) maps touches as it draws, and closes the game for "Mở lại game ngay"
    public TouchpadView agvnTouchpadView() {
        return touchpadView;
    }

    /** AGVN: "Cách chạm" changed (agvn/AgvnTouchDialog); {@code on}: a touch clicks where it is, with no pointer to see. */
    public void agvnTouchPlay(boolean on) {
        simulateTouchScreen = on;
        agvnMouseCursor.touchPlay(on);
    }

    /** AGVN: a game that crashed has nothing left to save: ended at once. Every other way out is {@link #agvnExit}. */
    public void agvnExitNow() {
        exit();
    }

    /**
     * AGVN: "Thoát", "Mở lại game ngay": the game is asked to close and may save (a paused one is resumed to answer),
     * then {@link #exit}.
     */
    public void agvnExit() {
        if (agvnClosing || exiting.get()) return;
        agvnClosing = true;
        if (isPaused) {
            com.winlator.cmod.agvn.AgvnGamePause.resumed();
            ProcessHelper.resumeAllWineProcesses();
            isPaused = false;
            agvnRest(false);
            agvnPausedCover.setPaused(false);
        }
        preloaderDialog.showOnUiThread(R.string.shutdown);
        com.winlator.cmod.agvn.AgvnGracefulExit.close(this, preloaderDialog::close, exiting::get, xServer, handler,
                shortcut != null ? agvnExePath() : null, this::exit);
    }

    // AGVN: rebuilds the sidebar profile list around the shown profile (its listener then re-applies that same profile)
    public void agvnRefreshControlsSidebar() {
        if (agvnReloadProfileSpinner == null || inputControlsView == null) return;
        agvnReloadProfileSpinner.run();
        Switch swShow = findViewById(R.id.SWShowTouchscreenControls);
        if (swShow != null) swShow.setChecked(inputControlsView.isShowTouchscreenControls());
    }

    private static final String TAG = "DXWrapperExtraction";

    private void extractDXWrapperFiles(String dxwrapper) {
        final String[] dlls = { "d3d10.dll", "d3d10_1.dll", "d3d10core.dll", "d3d11.dll", "d3d12.dll", "d3d12core.dll",
                "d3d8.dll", "d3d9.dll", "dxgi.dll", "ddraw.dll", "d3dimm.dll" };

        File rootDir = imageFs.getRootDir();
        File windowsDir = new File(rootDir, ImageFs.WINEPREFIX + "/drive_c/windows");

        if (dxwrapper.contains("dxvk")) {
            Log.d(TAG, "Extracting DXVK wrapper files, version: " + dxwrapper);

            String dxvkWrapper = dxwrapper.split(";")[0];
            String vkd3dWrapper = dxwrapper.split(";")[1];
            String ddrawrapper = dxwrapper.split(";")[2];
            // AGVN: DXVK 2 has no d3d10.dll: an older set's would stay, and want its own d3d10core (AgvnDxvkSet)
            com.winlator.cmod.agvn.AgvnDxvkSet.putWineOwnBack(windowsDir, imageFs.getWinePath(), wineInfo.isArm64EC());

            ContentProfile dxvkProfile = contentsManager.getProfileByEntryName(dxvkWrapper);
            if (dxvkProfile != null) {
                Log.d(TAG, "Applying user-defined DXVK content profile: " + dxvkWrapper);
                contentsManager.applyContent(dxvkProfile);
            } else {
                Log.d(TAG, "Extracting fallback DXVK .tzst archive: " + dxvkWrapper);
                TarCompressorUtils.extract(TarCompressorUtils.Type.ZSTD, this, "dxwrapper/" + dxvkWrapper + ".tzst",
                        windowsDir, onExtractFileListener);

                if (compareVersion(dxvkWrapper, "2.4") < 0) {
                    Log.d(TAG, "Extracting d8vk as part of DXVK version " + dxvkWrapper);
                    TarCompressorUtils.extract(TarCompressorUtils.Type.ZSTD, this,
                            "dxwrapper/d8vk-" + DefaultVersion.D8VK + ".tzst", windowsDir, onExtractFileListener);
                }
            }

            if (vkd3dWrapper.contains("None")) {
                Log.d(TAG, "No VKD3D has been selected, restoring original d3d12");
                restoreOriginalDllFiles(new String[] { "d3d12.dll", "d3d12core.dll" });
            } else {
                ContentProfile vkd3dProfile = contentsManager.getProfileByEntryName(vkd3dWrapper);
                if (vkd3dProfile != null) {
                    Log.d(TAG, "Applying user-defined VKD3D content profile: " + vkd3dWrapper);
                    contentsManager.applyContent(vkd3dProfile);
                } else {
                    Log.d(TAG, "Extracting fallback VKD3D .tzst archive: " + vkd3dWrapper);
                    TarCompressorUtils.extract(TarCompressorUtils.Type.ZSTD, this,
                            "dxwrapper/" + vkd3dWrapper + ".tzst", windowsDir, onExtractFileListener);
                }
            }

            Log.d(TAG, "Extracting nglide wrapper");
            TarCompressorUtils.extract(TarCompressorUtils.Type.ZSTD, this, "ddrawrapper/nglide.tzst", windowsDir,
                    onExtractFileListener);

            if (com.winlator.cmod.agvn.AgvnDxvkSet.wineDdraw(ddrawrapper)) { // AGVN: "none", "wined3d", not "None"
                Log.d(TAG, "No DDRaw wrapper has been selected, restoring original ddraw files");
                restoreOriginalDllFiles(new String[] { "ddraw.dll", "d3dimm.dll" });
            } else {
                // AGVN: no CNC_DDRAW_CONFIG_FILE, which only a start that unpacks got: cnc-ddraw reads the ddraw.ini next to
                // its DLL without it, and one that came with the game keeps its own settings
                Log.d(TAG, "Extracting ddrawrapper " + ddrawrapper);
                TarCompressorUtils.extract(TarCompressorUtils.Type.ZSTD, this, "ddrawrapper/" + ddrawrapper + ".tzst",
                        windowsDir, onExtractFileListener);
            }

            Log.d(TAG, "Finished extraction of DXVK wrapper files, version: " + dxwrapper);
        } else if (dxwrapper.contains("wined3d")) {
            Log.d(TAG, "Restoring original DLL files for wined3d.");
            restoreOriginalDllFiles(dlls);
        }
    }

    private static int compareVersion(String varA, String varB) {
        int[] a = parseSemverLoose(varA);
        int[] b = parseSemverLoose(varB);

        if (a[0] != b[0])
            return a[0] - b[0];
        if (a[1] != b[1])
            return a[1] - b[1];
        return a[2] - b[2];
    }

    private static final Pattern SEMVER_LOOSE = Pattern.compile("(\\d+)\\.(\\d+)(?:\\.(\\d+))?");

    private static int[] parseSemverLoose(String s) {
        if (s == null)
            return new int[] { 0, 0, 0 };

        Matcher m = SEMVER_LOOSE.matcher(s);

        String g1 = null, g2 = null, g3 = null;
        while (m.find()) {
            g1 = m.group(1);
            g2 = m.group(2);
            g3 = m.group(3);
        }

        if (g1 == null || g2 == null) {
            return new int[] { 0, 0, 0 };
        }

        int major = safeParseInt(g1);
        int minor = safeParseInt(g2);
        int patch = safeParseInt(g3);
        return new int[] { major, minor, patch };
    }

    private static int safeParseInt(String s) {
        if (s == null || s.isEmpty())
            return 0;
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private void extractWinComponentFiles() {
        Log.d("XServerDisplayActivity", "Extracting WinComponents");
        File rootDir = imageFs.getRootDir();
        File windowsDir = new File(rootDir, ImageFs.WINEPREFIX + "/drive_c/windows");
        File systemRegFile = new File(rootDir, ImageFs.WINEPREFIX + "/system.reg");

        try {
            JSONObject wincomponentsJSONObject = new JSONObject(
                    FileUtils.readString(this, "wincomponents/wincomponents.json"));
            ArrayList<String> dlls = new ArrayList<>();
            String wincomponents = shortcut != null ? shortcut.getExtra("wincomponents", container.getWinComponents())
                    : container.getWinComponents();

            Iterator<String[]> oldWinComponentsIter = new KeyValueSet(
                    container.getExtra("wincomponents", Container.FALLBACK_WINCOMPONENTS)).iterator();

            for (String[] wincomponent : new KeyValueSet(wincomponents)) {
                if (wincomponent[1].equals(oldWinComponentsIter.next()[1]) && !firstTimeBoot)
                    continue;
                String identifier = wincomponent[0];
                boolean useNative = wincomponent[1].equals("1");

                if (useNative) {
                    TarCompressorUtils.extract(TarCompressorUtils.Type.ZSTD, this,
                            "wincomponents/" + identifier + ".tzst", windowsDir, onExtractFileListener);
                } else {
                    JSONArray dlnames = wincomponentsJSONObject.getJSONArray(identifier);
                    for (int i = 0; i < dlnames.length(); i++) {
                        String dlname = dlnames.getString(i);
                        dlls.add(!dlname.endsWith(".exe") ? dlname + ".dll" : dlname);
                    }
                }
                Log.d("XServerDisplayActivity",
                        "Setting wincomponent " + identifier + " to " + String.valueOf(useNative));
                WineUtils.overrideWinComponentDlls(this, container, identifier, useNative);
                WineUtils.setWinComponentRegistryKeys(systemRegFile, identifier, useNative, this);
            }

            if (!dlls.isEmpty())
                restoreOriginalDllFiles(dlls.toArray(new String[0]));
        } catch (JSONException e) {
        }
    }

    private void restoreOriginalDllFiles(final String... dlls) {
        File rootDir = imageFs.getRootDir();
        File windowsDir = new File(rootDir, ImageFs.WINEPREFIX + "/drive_c/windows");
        File system32dlls = null;
        File syswow64dlls = null;

        if (wineInfo.isArm64EC())
            system32dlls = new File(imageFs.getWinePath() + "/lib/wine/aarch64-windows");
        else
            system32dlls = new File(imageFs.getWinePath() + "/lib/wine/x86_64-windows");

        syswow64dlls = new File(imageFs.getWinePath() + "/lib/wine/i386-windows");

        for (String dll : dlls) {
            File srcFile = new File(system32dlls, dll);
            File dstFile = new File(windowsDir, "system32/" + dll);
            FileUtils.copy(srcFile, dstFile);
            srcFile = new File(syswow64dlls, dll);
            dstFile = new File(windowsDir, "syswow64/" + dll);
            FileUtils.copy(srcFile, dstFile);
        }
    }

    private String getWineStartCommand() {

        EnvVars envVars = getOverrideEnvVars();

        String args = "";

        if (shortcut != null) {
            String execArgs = shortcut.getExtra("execArgs");
            execArgs = !execArgs.isEmpty() ? " " + execArgs : "";

            if (shortcut.path.endsWith(".lnk")) {
                args += "\"" + shortcut.path + "\"" + execArgs;
            } else {
                String fullPath = agvnExePath().replace("\"", ""); // AGVN: may be the redirected Shipping exe
                String exeDir;
                String filename;

                if (fullPath.contains("\\")) {
                    int lastSlash = fullPath.lastIndexOf("\\");
                    if (lastSlash != -1) {
                        exeDir = fullPath.substring(0, lastSlash);
                        filename = fullPath.substring(lastSlash + 1);
                    } else {
                        exeDir = "D:\\";
                        filename = fullPath;
                    }
                } else {
                    exeDir = FileUtils.getDirname(fullPath);
                    filename = FileUtils.getName(fullPath);
                }

                int dotIndex = filename.lastIndexOf(".");
                int spaceIndex = (dotIndex != -1) ? filename.indexOf(" ", dotIndex) : -1;

                if (spaceIndex != -1) {
                    execArgs = filename.substring(spaceIndex + 1) + execArgs;
                    filename = filename.substring(0, spaceIndex);
                }

                args += "/dir " + StringUtils.escapeDOSPath(exeDir) + " \"" + filename + "\"" + execArgs;
            }
        } else {

            if (envVars.has("EXTRA_EXEC_ARGS")) {
                args += " " + envVars.get("EXTRA_EXEC_ARGS");
                envVars.remove("EXTRA_EXEC_ARGS");
            } else {
                args += "\"wfm.exe\"";
            }
        }

        String command = agvnStarter + " " + args; // AGVN: agvn-winhandler.exe for a game that reads raw input

        return command;
    }

    // AGVN: the launch path after AgvnExeRedirect, or the shortcut's own path before it is computed
    private String agvnExePath() {
        return agvnEffectiveExePath != null ? agvnEffectiveExePath : shortcut.path;
    }

    private String getExecutable() {
        String filename = "wfm.exe";
        if (shortcut != null && shortcut.path != null) {
            String cleanPath = shortcut.path.replace("\"", "");
            int lastSlash = cleanPath.lastIndexOf('/');
            int lastBackslash = cleanPath.lastIndexOf('\\');
            int lastSeparator = Math.max(lastSlash, lastBackslash);
            if (lastSeparator != -1) {
                filename = cleanPath.substring(lastSeparator + 1);
            } else {
                filename = cleanPath;
            }
        }
        return filename;
    }

    public XServer getXServer() {
        return xServer;
    }

    public WinHandler getWinHandler() {
        return winHandler;
    }

    public XServerRendererView getXServerView() {
        return xServerView;
    }

    public Container getContainer() {
        return container;
    }

    public void setDXWrapper(String dxwrapper) {
        this.dxwrapper = dxwrapper;
    }

    public EnvVars getOverrideEnvVars() {
        if (overrideEnvVars == null) {
            overrideEnvVars = new EnvVars();
        }
        return overrideEnvVars;
    }

    private void changeWineAudioDriver() {
        if (!audioDriver.equals(container.getExtra("audioDriver"))) {
            File rootDir = imageFs.getRootDir();
            File userRegFile = new File(rootDir, ImageFs.WINEPREFIX + "/user.reg");
            try (WineRegistryEditor registryEditor = new WineRegistryEditor(userRegFile)) {
                if (audioDriver.equals("alsa")) {
                    registryEditor.setStringValue("Software\\Wine\\Drivers", "Audio", "alsa");
                } else if (audioDriver.equals("pulseaudio") || audioDriver.equals("pulse-audio-gn")) {
                    registryEditor.setStringValue("Software\\Wine\\Drivers", "Audio", "pulse");
                } else if (audioDriver.equals(com.winlator.cmod.agvn.AgvnDirectAudio.DRIVER)) { // AGVN: no server of the app's
                    registryEditor.setStringValue("Software\\Wine\\Drivers", "Audio", audioDriver);
                }
            }
            container.putExtra("audioDriver", audioDriver);
            container.saveData();
        }
    }


    private void applyGameRefreshRateUnlock() {
        final String x11DriverKey = "Software\\Wine\\X11 Driver";
        final boolean xrandrCapable = isSelectedWineXrandrCapable();
        File userRegFile = new File(imageFs.getRootDir(), ImageFs.WINEPREFIX + "/user.reg");

        // AGVN: a game picks its resolution from Wine's mode list, so every Wine gets the emulated list and mode
        // changes, XRandR or not; a Wine that does not know these keys ignores them. proton-9.0-arm64ec reads neither:
        // in the virtual desktop every game starts in, its win32u lists the usual sizes up to the screen's, the
        // screen's own included (desktop_update_display_devices), whatever the keys say.
        try (WineRegistryEditor registryEditor = new WineRegistryEditor(userRegFile)) {
            registryEditor.setStringValue(x11DriverKey, "EmulateModelist", "Y");
            registryEditor.setStringValue(x11DriverKey, "EmulateModeset", "Y");
        }

        Log.d("XServerDisplayActivity", "Wine mode emulation keys written (a Wine may ignore them)"
                + (xrandrCapable ? "" : ", layer has no XRandR"));
    }

    private boolean isSelectedWineXrandrCapable() {
        if (wineInfo == null || wineInfo.path == null || wineInfo.path.isEmpty()) return false;

        String cacheKey = wineInfo.identifier() + "@" + wineInfo.path;
        synchronized (WINE_XRANDR_SUPPORT_CACHE) {
            Boolean cached = WINE_XRANDR_SUPPORT_CACHE.get(cacheKey);
            if (cached != null) return cached;
        }

        File winex11 = new File(wineInfo.path, "lib/wine/aarch64-unix/winex11.so");
        if (!winex11.isFile()) {
            winex11 = new File(wineInfo.path, "lib/wine/x86_64-unix/winex11.so");
        }

        boolean capable = winex11.isFile()
                && fileContainsAny(winex11, "libXrandr.so", "RRQueryVersion")
                && !fileContainsAny(winex11, "XRandR support not compiled in.");

        synchronized (WINE_XRANDR_SUPPORT_CACHE) {
            WINE_XRANDR_SUPPORT_CACHE.put(cacheKey, capable);
        }
        return capable;
    }

    private static boolean fileContainsAny(File file, String... markers) {
        byte[][] needles = new byte[markers.length][];
        int maxNeedle = 0;
        for (int i = 0; i < markers.length; i++) {
            needles[i] = markers[i].getBytes(StandardCharsets.US_ASCII);
            maxNeedle = Math.max(maxNeedle, needles[i].length);
        }

        final int chunkSize = 64 * 1024;
        byte[] buffer = new byte[chunkSize + maxNeedle];
        try (FileInputStream input = new FileInputStream(file)) {
            int carry = 0;
            int read;
            while ((read = input.read(buffer, carry, chunkSize)) != -1) {
                int length = carry + read;
                for (byte[] needle : needles) {
                    if (indexOfBytes(buffer, length, needle) >= 0) return true;
                }

                carry = Math.min(length, maxNeedle - 1);
                System.arraycopy(buffer, length - carry, buffer, 0, carry);
            }
        } catch (IOException e) {
            return false;
        }
        return false;
    }

    private static int indexOfBytes(byte[] haystack, int haystackLength, byte[] needle) {
        if (needle.length == 0 || needle.length > haystackLength) return -1;

        outer:
        for (int i = 0; i <= haystackLength - needle.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (haystack[i + j] != needle[j]) continue outer;
            }
            return i;
        }
        return -1;
    }

    private void applyGeneralPatches(Container container) {
        File rootDir = imageFs.getRootDir();
        TarCompressorUtils.extract(TarCompressorUtils.Type.ZSTD, this, "container_pattern_common.tzst", rootDir);
        WineUtils.applySystemTweaks(this, wineInfo);
        container.putExtra("graphicsDriver", null);
        container.putExtra("desktopTheme", null);
    }

    public void setRefreshRate(float refreshRate) {
        this.refreshRate = refreshRate;
    }

    public float getRefreshRate() {
        return refreshRate;
    }

    public boolean isShowFPS() {
        if (container == null) return false;
        String hudMode = effectiveHudMode();
        return !hudMode.isEmpty() ? !"0".equals(hudMode) : container.isShowFPS();
    }

    public void updateFrameRating(Window window) {
        if (window == null || frameRatingWindowId != window.id) return;
        if (classicHud != null) classicHud.update();
        if (modernHud != null) modernHud.onFrame();
    }

    private void assignTaskAffinity(Window window) {
        if (taskAffinityMask == 0 || taskAffinityMaskWoW64 == 0)
            return;
        int processId = window.getProcessId();
        String className = window.getClassName();
        int processAffinity = window.isWoW64() ? taskAffinityMaskWoW64 : taskAffinityMask;

        if (processId > 0) {
            winHandler.setProcessAffinity(processId, processAffinity);
        } else if (!className.isEmpty()) {
            winHandler.setProcessAffinity(window.getClassName(), processAffinity);
        }
    }

    private void changeFrameRatingVisibility(Window window, Property property) {

        String propName = (property != null) ? property.nameAsString() : null;

        if (property != null) {
            if (activeRendererWindowId == -1 && propName.contains("_MESA_DRV")) {
                activeRendererWindowId = window.id;
            }

            if (propName.contains("_MESA_DRV_ENGINE_NAME")
                    && (activeRendererWindowId == -1 || window.id == activeRendererWindowId)) {
                lastRendererName = property.toString();
            }
        } else if (activeRendererWindowId != -1 && window.id == activeRendererWindowId) {

            activeRendererWindowId = -1;
            lastRendererName = null;
        }

        if (classicHud == null && modernHud == null) return;

        if (property != null) {
            if (frameRatingWindowId == -1 && propName.contains("_MESA_DRV")) {
                frameRatingWindowId = window.id;
                if (xServerView != null) xServerView.setFpsWindowId(window.id);
                Log.d("XServerDisplayActivity", "Showing hud for Window " + window.getName());
                if (classicHud != null) classicHud.update();

                if (modernHud != null) {
                    final String nameToPass = lastRendererName;
                    runOnUiThread(() -> modernHud.onRendererDetected(nameToPass));
                }
            }

            if (propName.contains("_MESA_DRV_ENGINE_NAME") && window.id == frameRatingWindowId) {
                String rendererName = property.toString();
                if (classicHud != null) runOnUiThread(() -> classicHud.setRenderer(rendererName));
                if (modernHud != null) runOnUiThread(() -> modernHud.setRenderer(rendererName));
            }
            if (propName.contains("_MESA_DRV_GPU_NAME") && window.id == frameRatingWindowId) {
                String gpuName = property.toString();
                if (classicHud != null) runOnUiThread(() -> classicHud.setGpuName(gpuName));
                if (modernHud != null) runOnUiThread(() -> modernHud.setGpuName(gpuName));
            }
        } else if (frameRatingWindowId != -1 && window.id == frameRatingWindowId) {

            frameRatingWindowId = -1;
            if (xServerView != null) xServerView.setFpsWindowId(-1);
            Log.d("XServerDisplayActivity", "Hiding hud for Window " + window.getName());
            if (classicHud != null) runOnUiThread(() -> {
                classicHud.setVisibility(View.GONE);
                classicHud.reset();
            });
            if (modernHud != null) runOnUiThread(() -> modernHud.onRendererGone());
        }
    }

    public String getScreenEffectProfile() {
        return screenEffectProfile;
    }

    public void setScreenEffectProfile(String screenEffectProfile) {
        this.screenEffectProfile = screenEffectProfile;
    }


    /** AGVN: the player's "Làm nét hình" choice for this game in "Chỉnh đồ họa" ("" = none). */
    private String agvnSharpChoice() {
        return shortcut != null ? shortcut.getExtra(com.winlator.cmod.agvn.AgvnSharpScreen.EXTRA_CHOICE) : "";
    }

    /** AGVN: the renderer filter the game's or its container's settings ask for (0 = none). */
    private int agvnFilterMode() {
        return shortcut != null ? shortcut.getRendererFilterMode() : (container != null ? container.getRendererFilterMode() : 0);
    }
}
