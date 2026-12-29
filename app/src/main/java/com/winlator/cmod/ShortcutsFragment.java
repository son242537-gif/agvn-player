package com.winlator.cmod;

import static androidx.core.content.ContextCompat.getSystemService;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.SubMenu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.documentfile.provider.DocumentFile;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;

import com.winlator.cmod.bigpicture.steamgrid.SteamGridDBApi;
import com.winlator.cmod.bigpicture.steamgrid.SteamGridGridsResponse;
import com.winlator.cmod.bigpicture.steamgrid.SteamGridGridsResponseDeserializer;
import com.winlator.cmod.bigpicture.steamgrid.SteamGridSearchResponse;
import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.contentdialog.ContentDialog;
import com.winlator.cmod.ui.shortcut.ShortcutSettingsComposeDialog;
import com.winlator.cmod.core.ExeIconExtractor;
import com.winlator.cmod.core.FileUtils;
import com.winlator.cmod.ui.library.LibraryCallbacks;
import com.winlator.cmod.ui.library.LibraryComposeBinding;
import com.winlator.cmod.ui.library.LibraryComposeController;
import com.winlator.cmod.ui.library.LibraryComposeHost;
import com.winlator.cmod.ui.library.LibraryItem;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import okhttp3.OkHttpClient;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class ShortcutsFragment extends Fragment {
    private static final String TAG = "ShortcutsFragment";
    private static final int MENU_VIEW_MODE = 1;
    private static final int MENU_SEARCH = 2;
    private static final int MENU_FILE_MANAGER = 3;
    private static final int MENU_MORE = 4;
    private static final int MENU_LOCK_ORIENTATION = 5;
    private static final int MENU_VERTICAL_MODE = 6;
    private static final int MENU_HORIZONTAL_MODE = 7;
    private static final int MENU_GROUP_LOCK = 8;
    private static final int MENU_GROUP_ORIENTATION_MODE = 9;
    private static final int MENU_HELP = 10; // AGVN
    private static final String STEAMGRID_BASE_URL = "https://www.steamgriddb.com/api/v2/";
    private static String STEAMGRID_API_KEY = ""; // AGVN: upstream's SteamGridDB key is not shipped
    private static final ExecutorService DYNAMIC_SHORTCUT_EXECUTOR = Executors.newSingleThreadExecutor();
    private static final AtomicInteger DYNAMIC_SHORTCUT_SYNC_GENERATION = new AtomicInteger();
    private static volatile String lastDynamicShortcutSignature;

    private static final class DynamicShortcutEntry {
        final String id;
        final String name;
        final String shortcutPath;
        final int containerId;
        final boolean favorite;
        final long lastRunAt;
        final String userIconPath;
        final String coverPath;
        final String bannerPath;
        final String autoIconPath;
        final Bitmap fallbackIcon;

        DynamicShortcutEntry(String id, String name, String shortcutPath, int containerId,
                             boolean favorite, long lastRunAt, String userIconPath,
                             String coverPath, String bannerPath, String autoIconPath,
                             Bitmap fallbackIcon) {
            this.id = id;
            this.name = name;
            this.shortcutPath = shortcutPath;
            this.containerId = containerId;
            this.favorite = favorite;
            this.lastRunAt = lastRunAt;
            this.userIconPath = userIconPath;
            this.coverPath = coverPath;
            this.bannerPath = bannerPath;
            this.autoIconPath = autoIconPath;
            this.fallbackIcon = fallbackIcon;
        }
    }

    private com.winlator.cmod.agvn.AgvnLibraryLoad<Shortcut, LibraryItem> libraryLoad; // AGVN: off the screen's thread
    private List<LibraryItem> libraryItems;
    private SharedPreferences preferences;
    private LibraryComposeController libraryController;
    private com.winlator.cmod.agvn.AgvnLibraryList libraryList; // AGVN: the search stays while a game's page lies over it
    
    private boolean isGridView = false;
    private final ArrayList<Shortcut> allShortcuts = new ArrayList<>();
    private final Set<String> artworkRequests = Collections.synchronizedSet(new HashSet<>());
    private static final Set<String> artworkChecked = Collections.synchronizedSet(new HashSet<>()); // AGVN

    private Shortcut shortcutForIconUpdate;
    private ActivityResultLauncher<String> iconPickerLauncher;
    private ActivityResultLauncher<String> contentPickerLauncher;
    private ActivityResultLauncher<File> savePickerLauncher; // AGVN: "Nhập save"
    private Shortcut shortcutForSaveImport;
    private com.winlator.cmod.core.Callback<Uri> pendingContentPickerCallback;

    public static final int IMPORT_SHORTCUT = 1005;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setHasOptionsMenu(true);

        savePickerLauncher = registerForActivityResult(new com.winlator.cmod.agvn.AgvnPickSaves(), uris -> {
            if (uris != null && !uris.isEmpty() && shortcutForSaveImport != null && getActivity() != null)
                com.winlator.cmod.agvn.AgvnSaveDialogs.importPicked(getActivity(), shortcutForSaveImport, uris, () -> {});
        });
        iconPickerLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            if (uri != null && shortcutForIconUpdate != null) {
                updateShortcutIcon(uri, shortcutForIconUpdate);
            }
        });
        contentPickerLauncher = registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
            com.winlator.cmod.core.Callback<Uri> cb = pendingContentPickerCallback;
            pendingContentPickerCallback = null;
            if (cb != null) cb.call(uri);
        });
    }

    public void pickContentArchive(com.winlator.cmod.core.Callback<Uri> callback) {
        pendingContentPickerCallback = callback;
        contentPickerLauncher.launch("*/*");
    }

    @Override
    public void onConfigurationChanged(@NonNull Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (getActivity() != null && ((AppCompatActivity) getActivity()).getSupportActionBar() != null) {
            ((AppCompatActivity) getActivity()).getSupportActionBar().setTitle(R.string.library);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        loadShortcutsList(); // AGVN: once: it was read when the view was made too
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        preferences = PreferenceManager.getDefaultSharedPreferences(getContext());
        if (!preferences.getBoolean("enhanced_library_migrated", false)) {
            isGridView = false;
            preferences.edit()
                    .putBoolean("shortcuts_grid_view", false)
                    .putBoolean("enhanced_library_migrated", true)
                    .apply();
        } else {
            isGridView = preferences.getBoolean("shortcuts_grid_view", false);
        }

        if (libraryList == null) libraryList = new com.winlator.cmod.agvn.AgvnLibraryList(requireContext());
        LibraryComposeBinding binding = LibraryComposeHost.create(
                requireContext(),
                isGridView,
                libraryList,
                new LibraryCallbacks() {
                    @Override
                    public void onOpen(@NonNull String shortcutPath) {
                        libraryList.setOpened(shortcutPath);
                        Shortcut shortcut = findShortcut(shortcutPath);
                        if (shortcut != null) openGameDetails(shortcut);
                    }

                    @Override
                    public void onRun(@NonNull String shortcutPath) {
                        libraryList.setOpened(shortcutPath);
                        Shortcut shortcut = currentShortcut(shortcutPath);
                        if (shortcut != null) runFromShortcut(shortcut);
                    }

                    @Override
                    public void onGridViewChanged(boolean gridView) {
                        setGridView(gridView);
                    }

                    @Override
                    public void onAction(@NonNull String shortcutPath, @NonNull String action) {
                        Shortcut shortcut = currentShortcut(shortcutPath);
                        if (shortcut != null) handleShortcutAction(shortcut, action);
                    }

                    @Override
                    public void onArtworkNeeded(@NonNull String shortcutPath, @NonNull String kind) {
                        Shortcut shortcut = findShortcut(shortcutPath);
                        if (shortcut != null) requestArtwork(shortcut, kind);
                    }

                    @Override
                    public void onRemoveMany(@NonNull List<String> shortcutPaths) {
                        removeShortcuts(shortcutPaths);
                    }
                }
        );
        libraryController = binding.getController();
        Context context = requireContext();
        libraryLoad = new com.winlator.cmod.agvn.AgvnLibraryLoad<>(() -> readShortcuts(context), games -> describe(context, games), this::showLibrary);
        if (libraryItems != null) libraryController.setItems(libraryItems); // AGVN: back from a game's page, as it was left
        return binding.getView();
    }

    @Override
    public void onCreateOptionsMenu(@NonNull Menu menu, @NonNull MenuInflater inflater) {
        super.onCreateOptionsMenu(menu, inflater);

        MenuItem searchItem = menu.add(0, MENU_SEARCH, 1, R.string.agvn_ui_library_search);
        searchItem.setIcon(R.drawable.ui_ic_search);
        searchItem.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS); // AGVN: the field itself: AgvnLibraryList

        MenuItem addItem = menu.add(0, MENU_FILE_MANAGER, 2, R.string.agvn_ui_library_add_game);
        addItem.setIcon(R.drawable.ui_ic_add);
        addItem.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        // AGVN: the icons are drawn for dark, and the theme colours a menu only when there is one already (WinZTheme)
        if (com.winlator.cmod.agvn.AgvnNight.isLight(requireContext())) {
            android.content.res.ColorStateList dark =
                    android.content.res.ColorStateList.valueOf(requireContext().getColor(R.color.agvn_light_text));
            searchItem.setIconTintList(dark);
            addItem.setIconTintList(dark);
        }

        MainActivity activity = (MainActivity) requireActivity();
        SubMenu moreMenu = menu.addSubMenu(0, MENU_MORE, 3, R.string.agvn_ui_library_more);
        MenuItem moreItem = moreMenu.getItem();
        moreItem.setIcon(R.drawable.ui_ic_more);
        moreItem.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);

        // AGVN: in ⋮ (OrientationOverflowView): with five buttons beside it the title was cut to "Th…"
        moreMenu.add(0, MENU_HELP, 0, R.string.agvn_ui_library_guide);
        moreMenu.add(0, MENU_VIEW_MODE, 0, isGridView ? R.string.agvn_ui_library_view_list : R.string.agvn_ui_library_view_grid);
        moreMenu.add(MENU_GROUP_LOCK, MENU_LOCK_ORIENTATION, 0, R.string.agvn_ui_library_lock_orientation)
                .setCheckable(true)
                .setChecked(activity.isOrientationLocked());
        moreMenu.add(MENU_GROUP_ORIENTATION_MODE, MENU_VERTICAL_MODE, 1, R.string.agvn_ui_library_portrait_mode)
                .setCheckable(true)
                .setChecked(activity.isVerticalModeEnabled());
        moreMenu.add(MENU_GROUP_ORIENTATION_MODE, MENU_HORIZONTAL_MODE, 2, R.string.agvn_ui_library_landscape_mode)
                .setCheckable(true)
                .setChecked(activity.isHorizontalModeEnabled());
        moreMenu.setGroupCheckable(MENU_GROUP_LOCK, true, false);
        moreMenu.setGroupCheckable(MENU_GROUP_ORIENTATION_MODE, true, true);
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == MENU_VIEW_MODE) {
            setGridView(!isGridView);
            return true;
        }
        if (item.getItemId() == MENU_SEARCH) {
            if (libraryController != null) libraryController.toggleSearch();
            return true;
        }
        if (item.getItemId() == MENU_FILE_MANAGER) {
            // AGVN: "+" adds a game (the file manager stays reachable from "Tự chọn file .exe")
            com.winlator.cmod.agvn.AgvnImportDialog.show((MainActivity) requireActivity());
            return true;
        }
        if (item.getItemId() == MENU_HELP) {
            com.winlator.cmod.agvn.AgvnGuideActivity.open(requireActivity());
            return true;
        }
        MainActivity activity = (MainActivity) requireActivity();
        if (item.getItemId() == MENU_LOCK_ORIENTATION) {
            activity.toggleOrientationLock();
            return true;
        }
        if (item.getItemId() == MENU_VERTICAL_MODE) {
            activity.toggleVerticalMode();
            return true;
        }
        if (item.getItemId() == MENU_HORIZONTAL_MODE) {
            activity.toggleHorizontalMode();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    public boolean isGridView() { // AGVN: for ⋮ on the bar
        return isGridView;
    }

    public void setGridView(boolean gridView) {
        isGridView = gridView;
        preferences.edit().putBoolean("shortcuts_grid_view", isGridView).apply();
        if (libraryController != null) libraryController.setGridView(isGridView);
        requireActivity().invalidateOptionsMenu();
    }

    private void fetchCoverFromSteamGrid(Shortcut shortcut, File destFile,
                                          Runnable onSuccess, Runnable onFail) {
        fetchArtworkFromSteamGrid(shortcut, destFile, "600x900", onSuccess, onFail);
    }

    private void fetchBannerFromSteamGrid(Shortcut shortcut, File destFile,
                                           Runnable onSuccess, Runnable onFail) {
        fetchArtworkFromSteamGrid(shortcut, destFile, "460x215", onSuccess, onFail);
    }

    private void fetchArtworkFromSteamGrid(Shortcut shortcut, File destFile, String dimensions,
                                            Runnable onSuccess, Runnable onFail) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(requireContext());
        if (prefs.getBoolean("enable_custom_api_key", false)) {
            String custom = prefs.getString("custom_api_key", "");
            if (custom != null && !custom.isEmpty()) STEAMGRID_API_KEY = custom;
        }
        if (STEAMGRID_API_KEY.isEmpty()) {
            if (onFail != null) onFail.run();
            return;
        }

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(STEAMGRID_BASE_URL)
                .client(new OkHttpClient())
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        SteamGridDBApi api = retrofit.create(SteamGridDBApi.class);
        api.searchGame("Bearer " + STEAMGRID_API_KEY, shortcut.name)
                .enqueue(new Callback<SteamGridSearchResponse>() {
                    @Override
                    public void onResponse(Call<SteamGridSearchResponse> call,
                                           Response<SteamGridSearchResponse> response) {
                        if (response.isSuccessful() && response.body() != null
                                && response.body().data != null
                                && !response.body().data.isEmpty()) {
                            fetchSteamGridArtwork(response.body().data.get(0).id, destFile,
                                    dimensions, onSuccess, onFail);
                        } else if (onFail != null) {
                            onFail.run();
                        }
                    }

                    @Override
                    public void onFailure(Call<SteamGridSearchResponse> call, Throwable error) {
                        Log.e(TAG, "SteamGridDB search failed: " + error.getMessage());
                        if (onFail != null) onFail.run();
                    }
                });
    }

    private void fetchSteamGridArtwork(int gameId, File destFile, String dimensions,
                                        Runnable onSuccess, Runnable onFail) {
        Gson gson = new GsonBuilder()
                .registerTypeAdapter(SteamGridGridsResponse.class,
                        new SteamGridGridsResponseDeserializer())
                .create();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(STEAMGRID_BASE_URL)
                .client(new OkHttpClient())
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build();

        SteamGridDBApi api = retrofit.create(SteamGridDBApi.class);
        api.getGridsByGameId("Bearer " + STEAMGRID_API_KEY, gameId,
                "alternate", dimensions, "static")
                .enqueue(new Callback<SteamGridGridsResponse>() {
                    @Override
                    public void onResponse(Call<SteamGridGridsResponse> call,
                                           Response<SteamGridGridsResponse> response) {
                        if (response.isSuccessful() && response.body() != null
                                && response.body().data != null
                                && !response.body().data.isEmpty()) {
                            downloadAndSaveCover(response.body().data.get(0).url,
                                    destFile, onSuccess, onFail);
                        } else if (onFail != null) {
                            onFail.run();
                        }
                    }

                    @Override
                    public void onFailure(Call<SteamGridGridsResponse> call, Throwable error) {
                        Log.e(TAG, "SteamGridDB artwork failed: " + error.getMessage());
                        if (onFail != null) onFail.run();
                    }
                });
    }

    private void downloadAndSaveCover(String url, File destFile,
                                       Runnable onSuccess, Runnable onFail) {
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
                conn.connect();
                Bitmap bmp = BitmapFactory.decodeStream(conn.getInputStream());
                if (bmp == null) { if (onFail != null) onFail.run(); return; }

                if (destFile.getParentFile() != null) destFile.getParentFile().mkdirs();

                try (FileOutputStream fos = new FileOutputStream(destFile)) {
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, fos);
                }
                bmp.recycle();
                Log.d(TAG, "SteamGridDB cover salvo: " + destFile.getAbsolutePath());
                if (onSuccess != null) onSuccess.run();
            } catch (Exception e) {
                Log.e(TAG, "Falha ao baixar cover do SteamGridDB: " + e.getMessage());
                if (onFail != null) onFail.run();
            }
        });
    }

    private File getImagesDir(boolean isCover) {
        File targetDir = new File(SettingsFragment.DEFAULT_WINLATOR_PATH, isCover ? "covers" : "icons");
        if (!targetDir.exists()) targetDir.mkdirs();
        
        File nomedia = new File(targetDir, ".nomedia");
        if (!nomedia.exists()) {
            try { nomedia.createNewFile(); } catch (IOException e) {}
        }
        return targetDir;
    }

    private File getBannerDir() {
        File targetDir = new File(SettingsFragment.DEFAULT_WINLATOR_PATH, "banners");
        if (!targetDir.exists()) targetDir.mkdirs();
        File nomedia = new File(targetDir, ".nomedia");
        if (!nomedia.exists()) {
            try { nomedia.createNewFile(); } catch (IOException ignored) {}
        }
        return targetDir;
    }

    /** Reads the library again; the list shows it a moment later (AgvnLibraryLoad). */
    public void loadShortcutsList() {
        if (libraryLoad != null) libraryLoad.games();
    }

    /** AGVN: not on the screen's thread; with an environment made meanwhile, whose games were not shown. */
    private static List<Shortcut> readShortcuts(Context context) {
        ArrayList<Shortcut> shortcuts = new ContainerManager(context).loadShortcuts();
        shortcuts.removeIf(shortcut -> shortcut == null || shortcut.file == null || shortcut.file.getName().isEmpty());
        Bitmap defaultIcon = BitmapFactory.decodeResource(context.getResources(), R.drawable.icon_wine);
        for (Shortcut shortcut : shortcuts) {
            if (shortcut.icon == null) shortcut.icon = defaultIcon;
        }
        return shortcuts;
    }

    /** AGVN: {@code games} is null when only their pictures were looked for again. */
    private void showLibrary(@Nullable List<Shortcut> games, List<LibraryItem> items) {
        if (getContext() == null) return;
        libraryItems = items;
        libraryController.setItems(items);
        if (games == null) return;
        allShortcuts.clear();
        allShortcuts.addAll(games);
        syncDynamicAppShortcuts();
    }

    /** AGVN: the game as its file holds it now, also in the list, so a fix put on it since is not saved over. */
    private Shortcut currentShortcut(String shortcutPath) {
        Shortcut listed = findShortcut(shortcutPath);
        Shortcut now = com.winlator.cmod.agvn.AgvnShortcutReload.of(listed);
        int index = listed != null ? allShortcuts.indexOf(listed) : -1;
        if (index >= 0) allShortcuts.set(index, now);
        return now;
    }

    private Shortcut findShortcut(String shortcutPath) {
        for (Shortcut shortcut : allShortcuts) {
            if (shortcut.file != null && shortcut.file.getPath().equals(shortcutPath)) return shortcut;
        }
        return null;
    }

    private List<LibraryItem> describe(Context context, List<Shortcut> games) { // AGVN: not on the screen's thread
        ArrayList<LibraryItem> items = new ArrayList<>();
        for (Shortcut shortcut : games) {
            String baseName = FileUtils.getBasename(shortcut.file.getPath());
            File userIcon = new File(getImagesDir(false), baseName + ".user.png");
            File autoIcon = new File(getImagesDir(false), baseName + ".png");
            File cover = new File(getImagesDir(true), baseName + ".png");
            File banner = new File(getBannerDir(), baseName + ".png");
            if (artworkChecked.add(baseName)) { // AGVN: redraw artwork made by an older AGVN version
                File exe = resolveExeFile(shortcut);
                com.winlator.cmod.agvn.AgvnCoverPick.shrinkAsync(userIcon);
                com.winlator.cmod.agvn.AgvnCovers.dropIfOutdated(cover, shortcut.getExtra("agvnGameDir"), exe);
                com.winlator.cmod.agvn.AgvnCovers.dropIfOutdated(banner, shortcut.getExtra("agvnGameDir"), exe);
                // AGVN: a Ren'Py/RPG Maker game imported earlier gets its icon from its own art instead of the engine's
                com.winlator.cmod.agvn.AgvnGameIcons.refreshAsync(shortcut, exe, autoIcon, () -> {
                    if (getActivity() != null) getActivity().runOnUiThread(() -> refreshArtworkAndLauncherShortcuts(shortcut));
                });
            }
            String iconPath = userIcon.exists() ? userIcon.getPath() :
                    (autoIcon.exists() ? autoIcon.getPath() : null);

            items.add(new LibraryItem(
                    shortcut.file.getPath(),
                    shortcut.file.getPath(),
                    shortcut.name,
                    com.winlator.cmod.agvn.AgvnHtmlGame.isLight(shortcut.getExtra("agvnRunner")),
                    cover.exists() ? cover.getPath() : null,
                    banner.exists() ? banner.getPath() : null,
                    iconPath,
                    shortcut.icon,
                    "1".equals(shortcut.getExtra("favorite", "0")),
                    parseLastRunAt(shortcut),
                    shortcut.getExtra("uuid"),
                    com.winlator.cmod.agvn.AgvnPlayTime.of(context, shortcut.getExtra("uuid"), shortcut.name).time,
                    com.winlator.cmod.agvn.AgvnLibrarySort.addedAt(shortcut)
            ));
        }
        return items;
    }

    private long parseLastRunAt(Shortcut shortcut) {
        try {
            return Long.parseLong(shortcut.getExtra("lastRunAt", "0"));
        } catch (NumberFormatException ignored) {
            return 0L;
        }
    }

    private void requestArtwork(Shortcut shortcut, String kind) {
        String baseName = FileUtils.getBasename(shortcut.file.getPath());
        File autoIcon = new File(getImagesDir(false), baseName + ".png");
        File cover = new File(getImagesDir(true), baseName + ".png");
        File banner = new File(getBannerDir(), baseName + ".png");

        if ("cover".equals(kind)) {
            requestCover(shortcut, cover, autoIcon);
        } else if ("banner".equals(kind)) {
            requestBanner(shortcut, banner);
        }
    }

    private void requestCover(Shortcut shortcut, File cover, File autoIcon) {
        // AGVN: offline cover (image in the game folder, else drawn from the exe icon + name); no online lookup
        if (!cover.exists()) {
            com.winlator.cmod.agvn.AgvnCovers.requestAsync(shortcut.name, shortcut.getExtra("agvnGameDir"),
                    resolveExeFile(shortcut), cover, false, () -> {
                        if (getActivity() != null) getActivity().runOnUiThread(() -> refreshArtworkAndLauncherShortcuts(shortcut));
                    });
            return;
        }
        final String coverKey = "cover:" + shortcut.file.getPath();
        if (!cover.exists() && artworkRequests.add(coverKey)) {
            fetchCoverFromSteamGrid(shortcut, cover, () -> {
                artworkRequests.remove(coverKey);
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> refreshArtworkAndLauncherShortcuts(shortcut));
                }
            }, () -> {
                artworkRequests.remove(coverKey);
                File exeFile = resolveExeFile(shortcut);
                if (exeFile != null && !autoIcon.exists()) {
                    ExeIconExtractor.extractAsync(exeFile, autoIcon, false, () -> {
                        if (getActivity() != null) {
                            getActivity().runOnUiThread(() -> refreshArtworkAndLauncherShortcuts(shortcut));
                        }
                    });
                }
            });
        }
    }

    private void requestBanner(Shortcut shortcut, File banner) {
        // AGVN: offline banner, same sources as the cover; no online lookup
        if (!banner.exists()) {
            com.winlator.cmod.agvn.AgvnCovers.requestAsync(shortcut.name, shortcut.getExtra("agvnGameDir"),
                    resolveExeFile(shortcut), banner, true, () -> {
                        if (getActivity() != null) getActivity().runOnUiThread(() -> refreshArtworkAndLauncherShortcuts(shortcut));
                    });
            return;
        }
        final String bannerKey = "banner:" + shortcut.file.getPath();
        if (!banner.exists() && artworkRequests.add(bannerKey)) {
            fetchBannerFromSteamGrid(shortcut, banner, () -> {
                artworkRequests.remove(bannerKey);
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> refreshArtworkAndLauncherShortcuts(shortcut));
                }
            }, () -> artworkRequests.remove(bannerKey));
        }
    }

    private void openGameDetails(Shortcut shortcut) {
        getParentFragmentManager().beginTransaction()
                .setCustomAnimations(R.anim.slide_in_up, R.anim.slide_out_down, R.anim.slide_in_down, R.anim.slide_out_up)
                .addToBackStack(null)
                .replace(R.id.FLFragmentContainer, new GameDetailFragment(shortcut.file.getPath()))
                .commit();
    }

    private void updateShortcutIcon(Uri sourceUri, Shortcut shortcut) {
        com.winlator.cmod.agvn.AgvnCoverPick.save(requireActivity(), sourceUri, userPicture(shortcut), selectedIcon -> { // AGVN: made smaller
            if (!isAdded()) return;
            Toast.makeText(getContext(), selectedIcon != null ? R.string.agvn_ui_library_icon_updated
                    : R.string.agvn_ui_library_icon_save_error, Toast.LENGTH_SHORT).show();
            if (selectedIcon == null) return;
            shortcut.icon = selectedIcon;
            String uuid = shortcut.getExtra("uuid");
            if (!uuid.isEmpty()) {
                updateShortcutOnScreen(shortcut.name, shortcut.name, shortcut.container.id,
                        shortcut.file.getPath(), Icon.createWithBitmap(selectedIcon), uuid);
            }
            loadShortcutsList();
        });
    }

    private File userPicture(Shortcut shortcut) {
        return new File(getImagesDir(false), FileUtils.getBasename(shortcut.file.getPath()) + ".user.png");
    }

    
    private File resolveExeFile(Shortcut item) {
        if (item.path == null || item.path.isEmpty()) return null;

        String path = item.path.replace("\\", "/").trim();

        if (path.startsWith("\"") && path.endsWith("\""))
            path = path.substring(1, path.length() - 1);

        if (path.startsWith("/")) {
            File f = new File(path);
            if (f.exists()) return f;
        }

        if (path.length() >= 3 && path.charAt(1) == ':' && path.charAt(2) == '/') {
            String drive    = path.substring(0, 1).toLowerCase();
            String relative = path.substring(3);

            if (item.container != null) {
                for (String[] entry : item.container.drivesIterator()) {
                    if (entry == null || entry.length < 2 || entry[0] == null || entry[1] == null) continue;
                    if (entry[0].replace(":", "").trim().equalsIgnoreCase(drive)) {
                        File f = new File(entry[1], relative);
                        if (f.exists()) return f;
                    }
                }
            }

            switch (drive) {
                case "c": {
                    File root = item.container != null ? item.container.getRootDir() : null;
                    if (root != null) {
                        File f = new File(root, ".wine/drive_c/" + relative);
                        if (f.exists()) return f;
                    }
                    break;
                }
                case "d": {
                    File f = new File(Environment.getExternalStoragePublicDirectory(
                            Environment.DIRECTORY_DOWNLOADS), relative);
                    if (f.exists()) return f;
                    f = new File(Environment.getExternalStorageDirectory(), relative);
                    if (f.exists()) return f;
                    break;
                }
                case "z": {
                    File f = new File("/" + relative);
                    if (f.exists()) return f;
                    break;
                }
            }
        }

        return null;
    }

    private void runFromShortcut(Shortcut shortcut) {
        Activity activity = getActivity();
        if (activity == null) return;
        if (libraryController != null) libraryController.setSelectedShortcutPath(shortcut.file.getPath());
        if (!XrActivity.isEnabled(getContext())) {
            Intent intent = new Intent(activity, XServerDisplayActivity.class);
            intent.putExtra("container_id", shortcut.container.id);
            intent.putExtra("shortcut_path", shortcut.file.getPath());
            intent.putExtra("shortcut_name", shortcut.name);
            intent.putExtra("disableXinput", shortcut.getExtra("disableXinput", "0"));
            intent.putExtra("native_rendering", shortcut.getRendererNative());
            com.winlator.cmod.agvn.PreLaunchCheck.start(activity, shortcut, intent);
        } else {
            com.winlator.cmod.agvn.AgvnRelaunch.start(activity, shortcut);
        }
    }

    private void handleShortcutAction(Shortcut shortcut, String action) {
        Context context = getContext();
        if (context == null) return;

        if (LibraryComposeHost.ACTION_FAVORITE.equals(action)) {
            boolean favorite = "1".equals(shortcut.getExtra("favorite", "0"));
            shortcut.putExtra("favorite", favorite ? "0" : "1");
            shortcut.saveData();
            loadShortcutsList();
        }
        else if (LibraryComposeHost.ACTION_SETTINGS.equals(action)) {
            ShortcutSettingsComposeDialog.show(this, shortcut);
        }
        else if (LibraryComposeHost.ACTION_QUALITY.equals(action)) {
            com.winlator.cmod.agvn.AgvnQualityDialog.show(requireActivity(), shortcut, this::loadShortcutsList);
        }
        else if (LibraryComposeHost.ACTION_RUNNER.equals(action)) { // AGVN: "Cách chạy"
            com.winlator.cmod.agvn.AgvnRunModeDialog.show(requireActivity(), shortcut, this::loadShortcutsList);
        }
        else if (LibraryComposeHost.ACTION_RENAME.equals(action)) { // AGVN: "Đổi tên"
            com.winlator.cmod.agvn.AgvnRename.ask(requireActivity(), shortcut, this::follow);
        }
        else if (LibraryComposeHost.ACTION_SAVE_PROFILE.equals(action)) { // AGVN: "Lưu hồ sơ game"
            java.io.File saved = com.winlator.cmod.agvn.AgvnProfileSettings.save(shortcut);
            Toast.makeText(context, saved != null ? getString(R.string.agvn_profile_saved, saved.getPath())
                    : getString(R.string.agvn_profile_save_failed), Toast.LENGTH_LONG).show();
        }
        else if (LibraryComposeHost.ACTION_SAVE_EXPORT.equals(action)) {
            com.winlator.cmod.agvn.AgvnSaveDialogs.exportSaves(requireActivity(), shortcut);
        }
        else if (LibraryComposeHost.ACTION_SEND_LOGS.equals(action)) {
            com.winlator.cmod.agvn.AgvnLogShare.share(requireActivity(), shortcut);
        }
        else if (LibraryComposeHost.ACTION_SHARE_CONFIG.equals(action)) { // AGVN: "Chia sẻ cấu hình"
            com.winlator.cmod.agvn.AgvnConfigShare.share(requireActivity(), shortcut);
        }
        else if (LibraryComposeHost.ACTION_TAKE_CONFIG.equals(action)) { // AGVN: "Nhận cấu hình"
            Activity activity = requireActivity();
            com.winlator.cmod.agvn.AgvnConfigTake.open(activity, shortcut, () -> pickContentArchive(uri -> {
                if (uri != null) com.winlator.cmod.agvn.AgvnConfigTake.file(activity, shortcut, uri, () -> { if (isAdded()) loadShortcutsList(); });
            }), () -> { if (isAdded()) loadShortcutsList(); });
        }
        else if (LibraryComposeHost.ACTION_REPAIR.equals(action)) {
            com.winlator.cmod.agvn.AgvnRepairDialog.pick(requireActivity(), shortcut, null); // AGVN: "Tự sửa lỗi"
        }
        else if (LibraryComposeHost.ACTION_SAVE_IMPORT.equals(action)) {
            com.winlator.cmod.agvn.AgvnSaveDialogs.askImport(requireActivity(), shortcut, folder -> {
                shortcutForSaveImport = shortcut;
                savePickerLauncher.launch(folder);
            });
        }
        else if (LibraryComposeHost.ACTION_ICON.equals(action)) {
            shortcutForIconUpdate = shortcut;
            com.winlator.cmod.agvn.AgvnCoverPick.ask(requireActivity(), userPicture(shortcut),
                    () -> iconPickerLauncher.launch("image/*"), () -> { // AGVN: "Dùng lại bìa tự động"
                        loadShortcutsList();
                        refreshArtworkAndLauncherShortcuts(findShortcut(shortcut.file.getPath()));
                    });
        }
        else if (LibraryComposeHost.ACTION_REMOVE.equals(action)) {
            ContentDialog.confirm(context, R.string.do_you_want_to_remove_this_shortcut, () -> {
                if (removeShortcut(context, shortcut)) {
                    loadShortcutsList();
                    Toast.makeText(context, R.string.agvn_ui_library_shortcut_removed, Toast.LENGTH_SHORT).show();
                }
            });
        }
        else if (LibraryComposeHost.ACTION_CLONE.equals(action)) {
            ContainerManager containerManager = new ContainerManager(context);
            ArrayList<Container> containers = containerManager.getContainers();
            AlertDialog.Builder builder = new AlertDialog.Builder(context);
            builder.setTitle(R.string.agvn_ui_library_pick_environment);
            String[] containerNames = new String[containers.size()];
            for (int i = 0; i < containers.size(); i++) {
                containerNames[i] = containers.get(i).getName();
            }
            builder.setItems(containerNames, (dialog, which) -> // AGVN: a game of its own, "name (2)"
                    com.winlator.cmod.agvn.AgvnDuplicate.start(requireActivity(), shortcut, containers.get(which), () -> {
                        if (isAdded()) loadShortcutsList();
                    }));
            builder.show();
        }
        else if (LibraryComposeHost.ACTION_HOME.equals(action)) {
            if (shortcut.getExtra("uuid").equals("")) shortcut.genUUID();
            addShortcutToScreen(shortcut);
        }
        else if (LibraryComposeHost.ACTION_EXPORT.equals(action)) {
            exportShortcut(shortcut);
        }
    }

    private void exportShortcut(Shortcut shortcut) {
        SharedPreferences sharedPreferences =
                PreferenceManager.getDefaultSharedPreferences(getContext());
        String uriString = sharedPreferences.getString("shortcuts_export_path_uri", null);
        File shortcutsDir;

        if (uriString != null) {
            Uri folderUri = Uri.parse(uriString);
            DocumentFile pickedDir = DocumentFile.fromTreeUri(requireContext(), folderUri);
            if (pickedDir == null || !pickedDir.canWrite()) return;
            shortcutsDir = new File(FileUtils.getFilePathFromUri(requireContext(), folderUri));
        } else {
            shortcutsDir = new File(SettingsFragment.DEFAULT_SHORTCUT_EXPORT_PATH);
        }

        if (!shortcutsDir.exists() && !shortcutsDir.mkdirs()) return;
        File exportFile = new File(shortcutsDir, shortcut.file.getName());
        boolean containerIdFound = false;

        try {
            List<String> lines = new ArrayList<>();
            try (BufferedReader reader = new BufferedReader(new FileReader(shortcut.file))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("container_id:")) {
                        lines.add("container_id:" + shortcut.container.id);
                        containerIdFound = true;
                    } else {
                        lines.add(line);
                    }
                }
            }
            if (!containerIdFound) lines.add("container_id:" + shortcut.container.id);
            try (FileWriter writer = new FileWriter(exportFile, false)) {
                for (String line : lines) writer.write(line + "\n");
                writer.flush();
            }
            Toast.makeText(getContext(), exportFile.getAbsolutePath(), Toast.LENGTH_LONG).show();
        } catch (IOException ignored) {}
    }

    private static Bitmap centerCropSquare(Bitmap source) {
        if (source == null) return null;
        int size = Math.min(source.getWidth(), source.getHeight());
        int x = Math.max(0, (source.getWidth() - size) / 2);
        int y = Math.max(0, (source.getHeight() - size) / 2);
        if (x == 0 && y == 0 && source.getWidth() == source.getHeight()) return source;
        return Bitmap.createBitmap(source, x, y, size, size);
    }

    private Bitmap getLauncherShortcutBitmap(Context context, Shortcut shortcut, ShortcutManager shortcutManager) {
        String baseName = FileUtils.getBasename(shortcut.file.getPath());
        File userIconFile = new File(getImagesDir(false), baseName + ".user.png");
        File coverFile = new File(getImagesDir(true), baseName + ".png");
        File bannerFile = new File(getBannerDir(), baseName + ".png");
        File autoIconFile = new File(getImagesDir(false), baseName + ".png");

        Bitmap bitmap = null;
        boolean artwork = false;

        if (userIconFile.isFile()) {
            bitmap = BitmapFactory.decodeFile(userIconFile.getPath());
        }
        if (bitmap == null && coverFile.isFile()) {
            bitmap = BitmapFactory.decodeFile(coverFile.getPath());
            artwork = bitmap != null;
        }
        if (bitmap == null && bannerFile.isFile()) {
            bitmap = BitmapFactory.decodeFile(bannerFile.getPath());
            artwork = bitmap != null;
        }
        if (bitmap == null && autoIconFile.isFile()) {
            bitmap = BitmapFactory.decodeFile(autoIconFile.getPath());
        }
        if (bitmap == null) bitmap = shortcut.icon;
        if (bitmap == null) bitmap = BitmapFactory.decodeResource(context.getResources(), R.drawable.icon_wine);
        if (bitmap == null) return null;

        if (artwork) bitmap = centerCropSquare(bitmap);

        int maxWidth = Math.max(1, shortcutManager.getIconMaxWidth());
        int maxHeight = Math.max(1, shortcutManager.getIconMaxHeight());
        if (bitmap.getWidth() <= maxWidth && bitmap.getHeight() <= maxHeight) return bitmap;

        float scale = Math.min((float) maxWidth / bitmap.getWidth(), (float) maxHeight / bitmap.getHeight());
        int width = Math.max(1, Math.round(bitmap.getWidth() * scale));
        int height = Math.max(1, Math.round(bitmap.getHeight() * scale));
        return Bitmap.createScaledBitmap(bitmap, width, height, true);
    }

    private void refreshArtworkAndLauncherShortcuts(Shortcut shortcut) {
        libraryLoad.pictures();
        syncDynamicAppShortcuts();

        if (shortcut == null || shortcut.container == null) return;
        String uuid = shortcut.getExtra("uuid");
        if (uuid.isEmpty()) return;

        ShortcutManager shortcutManager = getSystemService(requireContext(), ShortcutManager.class);
        if (shortcutManager == null) return;

        Activity activity = requireActivity();
        DYNAMIC_SHORTCUT_EXECUTOR.execute(() -> { // AGVN: the pictures are read whole there, for every cover that is ready
            Bitmap bitmap = getLauncherShortcutBitmap(activity, shortcut, shortcutManager);
            if (bitmap == null) return;
            activity.runOnUiThread(() -> {
                if (isAdded()) updateShortcutOnScreen(shortcut.name, shortcut.name, shortcut.container.id,
                        shortcut.file.getPath(), Icon.createWithBitmap(bitmap), uuid);
            });
        });
    }

    private ArrayList<DynamicShortcutEntry> snapshotDynamicShortcuts() {
        ArrayList<DynamicShortcutEntry> snapshot = new ArrayList<>();
        File winlatorDir = new File(SettingsFragment.DEFAULT_WINLATOR_PATH);
        File iconDir = new File(winlatorDir, "icons");
        File coverDir = new File(winlatorDir, "covers");
        File bannerDir = new File(winlatorDir, "banners");

        for (Shortcut shortcut : allShortcuts) {
            if (shortcut == null || shortcut.file == null || shortcut.container == null) continue;

            String shortcutPath = shortcut.file.getPath();
            String storedUuid = shortcut.getExtra("uuid");
            String dynamicId = storedUuid.isEmpty()
                    ? "game-" + UUID.nameUUIDFromBytes(shortcutPath.getBytes(StandardCharsets.UTF_8))
                    : storedUuid;
            String baseName = FileUtils.getBasename(shortcutPath);

            snapshot.add(new DynamicShortcutEntry(
                    dynamicId,
                    shortcut.name,
                    shortcutPath,
                    shortcut.container.id,
                    "1".equals(shortcut.getExtra("favorite", "0")),
                    parseLastRunAt(shortcut),
                    new File(iconDir, baseName + ".user.png").getPath(),
                    new File(coverDir, baseName + ".png").getPath(),
                    new File(bannerDir, baseName + ".png").getPath(),
                    new File(iconDir, baseName + ".png").getPath(),
                    shortcut.icon
            ));
        }
        return snapshot;
    }

    private static String buildDynamicShortcutSignature(List<DynamicShortcutEntry> entries) {
        StringBuilder signature = new StringBuilder();
        for (DynamicShortcutEntry entry : entries) {
            File userIcon = new File(entry.userIconPath);
            File cover = new File(entry.coverPath);
            File banner = new File(entry.bannerPath);
            File autoIcon = new File(entry.autoIconPath);
            signature.append(entry.id).append('|')
                    .append(entry.name).append('|')
                    .append(entry.favorite).append('|')
                    .append(entry.lastRunAt).append('|')
                    .append(userIcon.lastModified()).append(':').append(userIcon.length()).append('|')
                    .append(cover.lastModified()).append(':').append(cover.length()).append('|')
                    .append(banner.lastModified()).append(':').append(banner.length()).append('|')
                    .append(autoIcon.lastModified()).append(':').append(autoIcon.length()).append(';');
        }
        return signature.toString();
    }

    private static Bitmap getDynamicShortcutBitmap(DynamicShortcutEntry entry,
                                                   ShortcutManager shortcutManager,
                                                   Context context) {
        Bitmap bitmap = null;
        boolean artwork = false;

        File userIcon = new File(entry.userIconPath);
        File cover = new File(entry.coverPath);
        File banner = new File(entry.bannerPath);
        File autoIcon = new File(entry.autoIconPath);

        if (userIcon.isFile()) bitmap = BitmapFactory.decodeFile(userIcon.getPath());
        if (bitmap == null && cover.isFile()) {
            bitmap = BitmapFactory.decodeFile(cover.getPath());
            artwork = bitmap != null;
        }
        if (bitmap == null && banner.isFile()) {
            bitmap = BitmapFactory.decodeFile(banner.getPath());
            artwork = bitmap != null;
        }
        if (bitmap == null && autoIcon.isFile()) bitmap = BitmapFactory.decodeFile(autoIcon.getPath());
        if (bitmap == null) bitmap = entry.fallbackIcon;
        if (bitmap == null) bitmap = BitmapFactory.decodeResource(context.getResources(), R.drawable.icon_wine);
        if (bitmap == null) return null;

        if (artwork) bitmap = centerCropSquare(bitmap);

        int maxWidth = Math.max(1, shortcutManager.getIconMaxWidth());
        int maxHeight = Math.max(1, shortcutManager.getIconMaxHeight());
        if (bitmap.getWidth() <= maxWidth && bitmap.getHeight() <= maxHeight) return bitmap;

        float scale = Math.min((float) maxWidth / bitmap.getWidth(), (float) maxHeight / bitmap.getHeight());
        int width = Math.max(1, Math.round(bitmap.getWidth() * scale));
        int height = Math.max(1, Math.round(bitmap.getHeight() * scale));
        return Bitmap.createScaledBitmap(bitmap, width, height, true);
    }

    /** AGVN: no game in the menu of the app's icon any more; the library puts them back once it may. */
    public static void clearIconMenu(Context context) {
        ShortcutManager shortcutManager = context.getApplicationContext().getSystemService(ShortcutManager.class);
        DYNAMIC_SHORTCUT_SYNC_GENERATION.incrementAndGet();
        DYNAMIC_SHORTCUT_EXECUTOR.execute(() -> {
            try {
                shortcutManager.removeAllDynamicShortcuts();
                lastDynamicShortcutSignature = "";
            } catch (Exception e) {
                Log.w(TAG, "Unable to clear dynamic app shortcuts", e);
            }
        });
    }

    private void syncDynamicAppShortcuts() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return;

        Context context = getContext();
        if (context == null) return;

        Context appContext = context.getApplicationContext();
        ArrayList<DynamicShortcutEntry> snapshot = com.winlator.cmod.agvn.AgvnPrivacy.hidesIconGames(context)
                ? new ArrayList<>() : snapshotDynamicShortcuts(); // AGVN: "Riêng tư"
        int generation = DYNAMIC_SHORTCUT_SYNC_GENERATION.incrementAndGet();

        DYNAMIC_SHORTCUT_EXECUTOR.execute(() -> {
            if (generation != DYNAMIC_SHORTCUT_SYNC_GENERATION.get()) return;

            ShortcutManager shortcutManager = appContext.getSystemService(ShortcutManager.class);
            if (shortcutManager == null) return;

            try {
                String signature = buildDynamicShortcutSignature(snapshot);
                if (signature.equals(lastDynamicShortcutSignature)) return;

                int maxCount = shortcutManager.getMaxShortcutCountPerActivity();
                if (maxCount <= 0 || snapshot.isEmpty()) {
                    if (generation != DYNAMIC_SHORTCUT_SYNC_GENERATION.get()) return;
                    shortcutManager.removeAllDynamicShortcuts();
                    lastDynamicShortcutSignature = signature;
                    return;
                }

                snapshot.sort((first, second) -> {
                    if (first.favorite != second.favorite) return first.favorite ? -1 : 1;
                    int recent = Long.compare(second.lastRunAt, first.lastRunAt);
                    if (recent != 0) return recent;
                    return first.name.compareToIgnoreCase(second.name);
                });

                ArrayList<ShortcutInfo> dynamicShortcuts = new ArrayList<>();
                int count = Math.min(maxCount, snapshot.size());
                for (int i = 0; i < count; i++) {
                    if (generation != DYNAMIC_SHORTCUT_SYNC_GENERATION.get()) return;

                    DynamicShortcutEntry entry = snapshot.get(i);
                    Bitmap bitmap = getDynamicShortcutBitmap(entry, shortcutManager, appContext);
                    if (bitmap == null) continue;

                    Intent intent = new Intent(appContext, XServerDisplayActivity.class);
                    intent.setAction(Intent.ACTION_VIEW);
                    intent.putExtra("container_id", entry.containerId);
                    intent.putExtra("shortcut_path", entry.shortcutPath);

                    dynamicShortcuts.add(new ShortcutInfo.Builder(appContext, entry.id)
                            .setShortLabel(entry.name)
                            .setLongLabel(entry.name)
                            .setIcon(Icon.createWithBitmap(bitmap))
                            .setIntent(intent)
                            .setRank(dynamicShortcuts.size())
                            .build());
                }

                if (generation != DYNAMIC_SHORTCUT_SYNC_GENERATION.get()) return;
                shortcutManager.setDynamicShortcuts(dynamicShortcuts);
                lastDynamicShortcutSignature = signature;
            } catch (Exception e) {
                Log.w(TAG, "Unable to sync dynamic app shortcuts", e);
            }
        });
    }

    private ShortcutInfo buildScreenShortCut(String shortLabel, String longLabel, int containerId, String shortcutPath, Icon icon, String uuid) {
        Intent intent = new Intent(getActivity(), XServerDisplayActivity.class);
        intent.setAction(Intent.ACTION_VIEW);
        intent.putExtra("container_id", containerId);
        intent.putExtra("shortcut_path", shortcutPath);
        return new ShortcutInfo.Builder(getActivity(), uuid)
                .setShortLabel(shortLabel)
                .setLongLabel(longLabel)
                .setIcon(icon)
                .setIntent(intent)
                .build();
    }

    private void addShortcutToScreen(Shortcut shortcut) {
        ShortcutManager shortcutManager = getSystemService(requireContext(), ShortcutManager.class);
        if (shortcutManager != null && shortcutManager.isRequestPinShortcutSupported()) {
            Bitmap bmp = getLauncherShortcutBitmap(requireContext(), shortcut, shortcutManager);
            if (bmp == null) return;

            shortcutManager.requestPinShortcut(buildScreenShortCut(shortcut.name, shortcut.name, shortcut.container.id,
                    shortcut.file.getPath(), Icon.createWithBitmap(bmp), shortcut.getExtra("uuid")), null);
        }
    }

    /** Deletes the game's entry (.desktop, with its .lnk and .bat) and its home-screen shortcut; its files stay. */
    public static boolean removeShortcut(Context context, Shortcut shortcut) {
        boolean fileDeleted = shortcut.file.delete();
        try {
            String basePath = shortcut.file.getPath().substring(0, shortcut.file.getPath().lastIndexOf("."));
            new File(basePath + ".lnk").delete();
            new File(basePath + ".bat").delete();
        } catch (Exception ignored) {}

        if (fileDeleted) DYNAMIC_SHORTCUT_EXECUTOR.execute(() -> { // AGVN: not the icon of a copy that shares its id
            if (!com.winlator.cmod.agvn.AgvnDuplicate.hasTwin(context, shortcut)) disableShortcutOnScreen(context, shortcut);
            com.winlator.cmod.agvn.AgvnRuntimeKept.forget(context, shortcut); // AGVN: the MFC, OpenAL or PhysX files kept for it
        });
        if (fileDeleted) com.winlator.cmod.agvn.AgvnGoodConfig.forget(context, shortcut); // AGVN: no "Tự sửa lỗi" state left for a game added under this name later
        return fileDeleted;
    }

    /** AGVN: the card of {@code game} has another environment or name now: the library shows it, picked as before. */
    public void follow(Shortcut game) {
        if (libraryController != null) libraryController.setSelectedShortcutPath(game.file.getPath());
        if (isAdded()) loadShortcutsList();
    }

    /** AGVN: the games picked in the library ("Chọn nhiều game"), removed after one question. */
    private void removeShortcuts(List<String> shortcutPaths) {
        Context context = requireContext();
        String msg = context.getString(R.string.agvn_ui_library_remove_many_question, shortcutPaths.size());
        ContentDialog.confirm(context, msg, () -> {
            int removed = 0;
            for (String path : shortcutPaths) {
                Shortcut shortcut = findShortcut(path);
                if (shortcut != null && removeShortcut(context, shortcut)) removed++;
            }
            loadShortcutsList();
            Toast.makeText(context, context.getString(R.string.agvn_ui_library_removed_many, removed), Toast.LENGTH_SHORT).show();
        });
    }

    public static void disableShortcutOnScreen(Context context, Shortcut shortcut) {
        ShortcutManager shortcutManager = getSystemService(context, ShortcutManager.class);
        try {
            shortcutManager.disableShortcuts(Collections.singletonList(shortcut.getExtra("uuid")), context.getString(R.string.shortcut_not_available));
        } catch (Exception e) {}
    }

    public void updateShortcutOnScreen(String shortLabel, String longLabel, int containerId, String shortcutPath, Icon icon, String uuid) {
        ShortcutManager shortcutManager = getSystemService(requireContext(), ShortcutManager.class);
        try {
            for (ShortcutInfo shortcutInfo : shortcutManager.getPinnedShortcuts()) {
                if (shortcutInfo.getId().equals(uuid)) {
                    shortcutManager.updateShortcuts(Collections.singletonList(
                            buildScreenShortCut(shortLabel, longLabel, containerId, shortcutPath, icon, uuid)));
                    break;
                }
            }
        } catch (Exception e) {}
    }
}
