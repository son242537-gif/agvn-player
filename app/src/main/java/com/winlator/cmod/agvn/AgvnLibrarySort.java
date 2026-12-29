/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.winlator.cmod.container.Shortcut;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToLongFunction;

/**
 * The order of the games in the library: by name as a person reads it, or the ones played or added last first. By the
 * code of its letters a name starting with a small letter or one with an accent stood behind "Z". A card made from now
 * on holds the day it came to the library; those from before have none.
 */
public final class AgvnLibrarySort {
    public enum Order {NAME, PLAYED, ADDED}

    static final String EXTRA_ADDED = "agvnAddedAt";

    private AgvnLibrarySort() {}

    /** By name without case and accents: "ân Oán" stands between "An" and "Ba". */
    public static <T> Comparator<T> byName(Function<T, String> name) {
        Map<String, String> keys = new HashMap<>(); // sorting asks for a name many times
        return Comparator.<T, String>comparing(t -> keys.computeIfAbsent(name.apply(t), AgvnGameTitle::searchKey)).thenComparing(name);
    }

    /** {@code games}, which stand by name, in {@code order}; those never played, or without a day, last and by name. */
    public static <T> List<T> sort(List<T> games, Order order, ToLongFunction<T> played, ToLongFunction<T> added) {
        if (order == Order.NAME) return games;
        List<T> out = new ArrayList<>(games);
        out.sort(Comparator.comparingLong(order == Order.PLAYED ? played : added).reversed());
        return out;
    }

    /** The game "Chơi tiếp" starts: the one played last; null when none was, or there is no other game to look past. */
    public static <T> T toContinue(List<T> games, ToLongFunction<T> played) {
        T last = null;
        for (T game : games) {
            long at = played.applyAsLong(game);
            if (at > 0 && (last == null || at > played.applyAsLong(last))) last = game;
        }
        return games.size() > 1 ? last : null;
    }

    /** The order the player chose last ({@code saved}); by name, as it always was, when there is none. */
    public static Order order(String saved) {
        for (Order order : Order.values()) if (order.name().equals(saved)) return order;
        return Order.NAME;
    }

    /** When the game came to the library, 0 when it is not known. */
    public static long addedAt(Shortcut s) {
        String day = s.getExtra(EXTRA_ADDED);
        return day.matches("\\d{1,18}") ? Long.parseLong(day) : 0;
    }

    /**
     * Gives the card {@code s}, just made, its id and its day, and saves it. A game added again over its card, which
     * had the extras {@code old}, is no new one: it keeps its day, or stays without.
     */
    public static Shortcut added(Shortcut s, Map<String, String> old) {
        boolean known = !s.getExtra("uuid").isEmpty();
        s.putExtra(EXTRA_ADDED, day(known, old, System.currentTimeMillis()));
        if (known) s.saveData();
        else s.genUUID(); // saves it
        return s;
    }

    static String day(boolean known, Map<String, String> old, long now) {
        return known ? old.get(EXTRA_ADDED) : String.valueOf(now);
    }
}
