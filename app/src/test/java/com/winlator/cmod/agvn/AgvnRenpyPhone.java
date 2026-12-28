/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** For {@link AgvnRenpySavesTest}: a Ren'Py game on one phone, with its own folder and the app's for it. */
final class AgvnRenpyPhone {
    final File game, publicDir;
    boolean light;
    private final File profile, saves;

    /** {@code profile}: the Windows user folder; {@code saves}: where the zips go. */
    AgvnRenpyPhone(File root, File profile, File saves, String name, String lib, boolean light) {
        game = new File(root, name + "/vn");
        publicDir = new File(root, name + "/AGVN-Player/renpy/vn");
        this.profile = profile;
        this.saves = saves;
        this.light = light;
        assertTrue(new File(game, "game").mkdirs() && new File(game, lib).mkdirs());
    }

    File own(String save) {
        return new File(game, "game/saves/" + save);
    }

    File seven(String save) {
        return new File(publicDir, "renpy7/game/saves/" + save);
    }

    File trial(String save) {
        return new File(publicDir, "game/saves/" + save);
    }

    List<AgvnSaveLocations.Location> places() {
        List<AgvnSaveLocations.Location> places = new ArrayList<>(AgvnSaveLocations.inGameFolder(game, "RENPY"));
        AgvnRenpySaves.add(places, game, publicDir, light);
        return places;
    }

    String names() {
        StringBuilder names = new StringBuilder();
        for (AgvnSaveLocations.Location p : places()) names.append(p.zipPath).append(' ');
        return names.toString().trim();
    }

    File export() throws Exception {
        File zip = new File(saves, "Vn_save_20261229-0102" + (10 + saves.list().length) + ".zip");
        AgvnSaveTransfer.export(places(), Collections.emptyList(), "Vn", zip);
        return zip;
    }

    AgvnSavePutBack game() {
        AgvnSavePutBack game = new AgvnSavePutBack("Vn", places(), new AgvnSaveOwners(
                new AgvnSaveOwners.Game("Vn", new File("Game.exe"), null, ""), Collections.emptyList()), profile, null, null);
        game.light = light;
        return game;
    }

    /** "Nhập save" with {@code picked}; the zip of the saves from before is kept.zip. */
    int take(File picked) throws Exception {
        return game().run(Collections.singletonList(AgvnSaveTransfer.file(picked)), new File(saves, "kept.zip"));
    }

    /** What the first start on "Chạy nhẹ" with Ren'Py 7 does before the game reads its saves. */
    void start() {
        AgvnRenpyPy2.prepareSaves(game, AgvnRenpy7.home(publicDir));
    }

    static void write(File f, String text) throws Exception {
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }
}
