/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

/**
 * The language a line of a game is written in, for the voice that reads it ({@link AgvnRenpyVoice}). Thai, Korean,
 * Japanese, Chinese and Russian have letters of their own, and so has Vietnamese; the other languages of the Latin
 * alphabet do not, so there the game's translation says, and a game in its own language is taken for English. Pure
 * Java.
 */
final class AgvnTextLanguage {
    static final String VIETNAMESE = "vi", ENGLISH = "en";
    /** Letters only Vietnamese has, beside the marked vowels of 1EA0 to 1EF9. */
    private static final String OWN = "ĐđƠơƯư";
    /** Marked letters Vietnamese shares with French, Portuguese and others. */
    private static final String SHARED = "ÀÁÂÃÈÉÊÌÍÒÓÔÕÙÚÝàáâãèéêìíòóôõùúýĂăĨĩŨũ";
    /** A line shorter than this may have no mark in Vietnamese either ("Hai anh em ta"). */
    private static final int SHORT = 25;

    private AgvnTextLanguage() {}

    /**
     * @param game the code of the translation the game shows ("vi", "id"), "" when it shows none or none known
     * @param last what the line before was, null for the first
     */
    static String of(String text, String game, String last) {
        int thai = 0, korean = 0, kana = 0, han = 0, russian = 0, latin = 0, own = 0, shared = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= 0x0E00 && c <= 0x0E7F) thai++;
            else if (c >= 0xAC00 && c <= 0xD7A3) korean++;
            else if (c >= 0x3040 && c <= 0x30FF) kana++;
            else if (c >= 0x4E00 && c <= 0x9FFF) han++;
            else if (c >= 0x0400 && c <= 0x04FF) russian++;
            else if (Character.isLetter(c)) latin++;
            if ((c >= 0x1EA0 && c <= 0x1EF9) || OWN.indexOf(c) >= 0) own++;
            else if (SHARED.indexOf(c) >= 0) shared++;
        }
        int most = Math.max(latin, Math.max(Math.max(thai, korean), Math.max(kana + han, russian)));
        if (most == 0) return last != null ? last : game.isEmpty() ? ENGLISH : game; // "...": any voice will do
        if (most == thai) return "th";
        if (most == korean) return "ko";
        if (most == russian) return "ru";
        if (most == kana + han) return kana > 0 || "ja".equals(game.isEmpty() ? last : game) ? "ja" : "zh";
        if (own > 0) return VIETNAMESE;
        if (!game.isEmpty()) return game;
        if (shared > 1 && shared * 8 >= latin) return VIETNAMESE; // "Tôi là sinh viên": one letter in four; French, in thirty
        return VIETNAMESE.equals(last) && latin < SHORT ? VIETNAMESE : ENGLISH;
    }
}
