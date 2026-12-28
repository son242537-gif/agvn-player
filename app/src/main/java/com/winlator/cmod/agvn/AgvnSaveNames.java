/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The names a save folder is known by. A folder was taken for a game's when its name held one of the game's, or the
 * other way round, and "Game" is one: the program of most RPG Maker games is Game.exe. Such a game was given "My Games"
 * and every other folder with "game" in it, so its backup held the saves of other games and a restore put those back
 * over newer ones. Names are now compared whole: as they are, and without what differs between two names of one game (its
 * version, what a pack or a build adds, the number Ren'Py ends a folder with). Names many programs share tell nothing.
 */
final class AgvnSaveNames {
    /** Programs, engines and folders that games of every kind have. */
    private static final Set<String> COMMON = words("game games mygame mygames thegame newgame gamestart startgame start "
            + "play player main index app application program project project1 myproject newproject test demo launcher loader "
            + "boot bootstrap setup install config settings client default common new newfolder download downloads pc win "
            + "windows windowsnoeditor win32 win64 x64 x86 bin binaries build release www package nw nwjs electron python "
            + "pythonw java javaw renpy rpgrt rpgmaker rmmzgame wolf wolfrpg unity unreal unrealgame ue4game ue5game godot "
            + "gamemaker krkr krkr2 krkrz kirikiri tvpwin32 tvpwin64 siglusengine reallive bgi cmvs32 cmvs64 nscripter "
            + "advplayer tyrano tyranoscript flashplayer save saves savedata savegame savegames data user users userdata "
            + "local roaming locallow documents microsoft temp");
    /** What a pack ("…-VIET-HOA-AGVN-PLAYER") or a build ("…-Win64-Shipping") adds at the end, besides AgvnGameTitle's. */
    private static final Set<String> ADDED = words("viet vi vh player sieu nhe full final crack cracked patched fixed steam "
            + "win windows win32 win64 x64 x86 shipping");

    private AgvnSaveNames() {}

    private static Set<String> words(String list) {
        return new HashSet<>(Arrays.asList(list.split(" ")));
    }

    /** What {@code name}, of a game, a program (without ".exe") or a folder, is compared by; empty for a common one. */
    static Set<String> of(String name) {
        Set<String> out = new LinkedHashSet<>();
        add(out, name);
        List<String> words = new ArrayList<>(Arrays.asList(AgvnGameVersions.key(AgvnGameTitle.pretty(name)).split(" ")));
        for (int last = words.size() - 1; last > 0; last--) { // "summer 1623456789": Ren'Py's number, or a date
            if (!ADDED.contains(words.get(last)) && !words.get(last).matches("\\d{5,}")) break;
            words.remove(last);
        }
        add(out, String.join("", words));
        return out;
    }

    private static void add(Set<String> out, String name) {
        String key = AgvnGameTitle.searchKey(name).replaceAll("[^\\p{L}\\p{N}]+", "");
        if (!key.isEmpty() && !COMMON.contains(key)) out.add(key);
    }

    /** True when one name is the other and more ("Summer" and "Summer Days"), but not the next game of a series. */
    static boolean related(Set<String> some, Set<String> others) {
        for (String a : some) for (String b : others) if (longer(a, b) || longer(b, a)) return true;
        return false;
    }

    private static boolean longer(String name, String part) {
        return part.length() >= 5 && name.contains(part) && !name.replace(part, "").matches("\\d+");
    }
}
