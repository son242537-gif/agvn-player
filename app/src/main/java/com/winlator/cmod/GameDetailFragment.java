package com.winlator.cmod;

import android.app.Activity;
import android.content.Intent;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Environment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.winlator.cmod.container.Container;
import com.winlator.cmod.container.ContainerManager;
import com.winlator.cmod.container.Shortcut;
import com.winlator.cmod.contentdialog.ContentDialog;
import com.winlator.cmod.core.FileUtils;
import com.winlator.cmod.ui.library.GameDetailCallbacks;
import com.winlator.cmod.ui.library.GameDetailComposeHost;
import com.winlator.cmod.ui.library.GameSavesComposeDialog;
import com.winlator.cmod.ui.shortcut.ShortcutSettingsComposeDialog;

import java.io.File;

public class GameDetailFragment extends Fragment {
    private String shortcutPath;
    private Shortcut shortcut;

    public GameDetailFragment() {
        this("");
    }

    public GameDetailFragment(String shortcutPath) {
        this.shortcutPath = shortcutPath;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup parent,
                             @Nullable Bundle savedInstanceState) {
        ContainerManager manager = new ContainerManager(requireContext());
        shortcut = null;
        File card = new File(shortcutPath); // AGVN: only this game: the whole library was read for it, with every icon
        for (Container container : manager.getContainers()) {
            if (card.isFile() && container.getDesktopDir().equals(card.getParentFile())) {
                shortcut = new Shortcut(container, card);
                break;
            }
        }

        if (shortcut == null) {
            getParentFragmentManager().popBackStack();
            return new FrameLayout(requireContext());
        }

        ((AppCompatActivity) requireActivity()).getSupportActionBar().setTitle(shortcut.name);
        String baseName = FileUtils.getBasename(shortcut.file.getPath());
        File userArtwork = new File(SettingsFragment.DEFAULT_WINLATOR_PATH,
                "icons/" + baseName + ".user.png");
        File banner = new File(SettingsFragment.DEFAULT_WINLATOR_PATH,
                "banners/" + baseName + ".png");
        File cover = new File(SettingsFragment.DEFAULT_WINLATOR_PATH,
                "covers/" + baseName + ".png");
        String artworkPath = userArtwork.isFile() ? userArtwork.getPath()
                : banner.isFile() ? banner.getPath()
                : cover.isFile() ? cover.getPath() : null;
        Bitmap fallback = shortcut.icon;

        View content = GameDetailComposeHost.create(
                requireContext(),
                shortcut.name,
                artworkPath,
                fallback,
                "1".equals(shortcut.getExtra("favorite", "0")),
                new GameDetailCallbacks() {
                    @NonNull
                    @Override
                    public Shortcut shortcut() {
                        return shortcut;
                    }

                    @Override
                    public void onPlay() {
                        reloadShortcut();
                        runShortcut();
                    }

                    @Override
                    public void onConfigure() {
                        ShortcutSettingsComposeDialog.show(GameDetailFragment.this, reloadShortcut());
                    }

                    @Override
                    public void onArguments() {
                        runContainer();
                    }

                    @Override
                    public void onSaves() {
                        GameSavesComposeDialog.show(requireActivity(), reloadShortcut());
                    }

                    @Override
                    public void onFavorite(boolean favorite) {
                        reloadShortcut().putExtra("favorite", favorite ? "1" : "0");
                        shortcut.saveData();
                    }

                    @Override
                    public void onRemove() {
                        ContentDialog.confirm(requireContext(), R.string.do_you_want_to_remove_this_shortcut, () -> {
                            // AGVN: as the library removes it: its .lnk and home-screen icon left here started a game that is gone
                            if (ShortcutsFragment.removeShortcut(requireContext(), shortcut)) getParentFragmentManager().popBackStack();
                        });
                    }

                    // AGVN: as in the game's menu in the library
                    @Override
                    public void onRepair() {
                        com.winlator.cmod.agvn.AgvnRepairDialog.pick(requireActivity(), reloadShortcut(), null);
                    }

                    @Override
                    public void onQuality() {
                        com.winlator.cmod.agvn.AgvnQualityDialog.show(requireActivity(), reloadShortcut(), null);
                    }

                    @Override
                    public void onSendLogs() {
                        com.winlator.cmod.agvn.AgvnLogShare.share(requireActivity(), reloadShortcut());
                    }
                }
        );
        content.post(this::applyDetailChrome);
        return content;
    }

    /** AGVN: the game as its file holds it now (AgvnShortcutReload): a fix put on it since this page showed is kept. */
    private Shortcut reloadShortcut() {
        shortcut = com.winlator.cmod.agvn.AgvnShortcutReload.of(shortcut);
        return shortcut;
    }

    /** AGVN: the card of this game has another environment or name now ({@code now}): the page goes on with it. */
    public void follow(Shortcut now) {
        shortcut = now;
        shortcutPath = now.file.getPath();
        if (!isAdded() || isStateSaved()) return;
        getParentFragmentManager().beginTransaction().detach(this).commitNow();
        getParentFragmentManager().beginTransaction().attach(this).commitNow();
    }

    private void runShortcut() {
        Activity activity = requireActivity();
        if (!XrActivity.isEnabled(requireContext())) {
            Intent intent = new Intent(activity, XServerDisplayActivity.class);
            intent.putExtra("container_id", shortcut.container.id);
            intent.putExtra("shortcut_path", shortcut.file.getPath());
            intent.putExtra("shortcut_name", shortcut.name);
            intent.putExtra("disableXinput", shortcut.getExtra("disableXinput", "0"));
            intent.putExtra("native_rendering", shortcut.getRendererNative());
            com.winlator.cmod.agvn.PreLaunchCheck.start(activity, shortcut, intent);
        } else {
            XrActivity.openIntent(activity, shortcut.container.id, shortcut.file.getPath());
        }
    }

    private void runContainer() {
        Activity activity = requireActivity();
        if (!XrActivity.isEnabled(requireContext())) {
            Intent intent = new Intent(activity, XServerDisplayActivity.class);
            intent.putExtra("container_id", shortcut.container.id);
            activity.startActivity(intent);
        } else {
            XrActivity.openIntent(activity, shortcut.container.id, null);
        }
    }

    private boolean isLandscape() {
        return getResources().getConfiguration().orientation == Configuration.ORIENTATION_LANDSCAPE;
    }

    private void applyDetailChrome() {
        if (!(getActivity() instanceof MainActivity)) return;
        MainActivity activity = (MainActivity) getActivity();
        activity.setDetailMode(true);
        if (isLandscape()) {
            activity.setBottomNavigationVisible(false);
            activity.setMainToolbarVisible(false);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        applyDetailChrome();
    }

    @Override
    public void onPause() {
        // AGVN: held sideways too, or the hidden bar keeps the arrow for the library, where a tap on it asks for the language
        if (getActivity() instanceof MainActivity) ((MainActivity) getActivity()).setDetailMode(false);
        super.onPause();
    }
}
