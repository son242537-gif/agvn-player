/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.content.Context;

import com.winlator.cmod.R;

import java.util.HashMap;
import java.util.Map;

/**
 * The words on the on-screen keys in the player's language. AGVN's layouts (controls-*.icp) have them in Vietnamese, and
 * so has every set made from one, on the phone or by a friend: they are translated as they are drawn, the sets stay as
 * they are. Any other text, one the player wrote among them, shows as it is.
 */
public final class AgvnKeyLabels {
    private static final Map<String, Integer> WORDS = new HashMap<>();

    static {
        WORDS.put("Bắn", R.string.agvn_nc_face_fire);
        WORDS.put("Ngắm", R.string.agvn_nc_face_aim);
        WORDS.put("Nhảy", R.string.agvn_nc_face_jump);
        WORDS.put("Ngồi", R.string.agvn_nc_face_crouch);
        WORDS.put("Chạy", R.string.agvn_nc_face_run);
        WORDS.put("Hủy", R.string.agvn_nc_face_cancel);
        WORDS.put("Lịch sử", R.string.agvn_nc_face_history);
        WORDS.put("Tiếp", R.string.agvn_nc_face_next);
        WORDS.put("Tua", R.string.agvn_nc_face_skip);
        WORDS.put("C.phải", R.string.agvn_key_mouse_right_short);
        WORDS.put("Cuộn↑", R.string.agvn_key_scroll_up_short);
        WORDS.put("Cuộn↓", R.string.agvn_key_scroll_down_short);
        WORDS.put("Xóa", R.string.agvn_key_backspace_short);
    }

    private AgvnKeyLabels() {}

    /** The string for a word of AGVN's layouts; 0 for any other text. */
    static int res(String text) {
        Integer res = WORDS.get(text);
        return res != null ? res : 0;
    }

    /** {@code text} of a key as the player reads it. */
    public static String shown(Context ctx, String text) {
        int res = res(text);
        return res != 0 ? ctx.getString(res) : text;
    }

    /** What the key gets when the player leaves the box that showed {@code text} with {@code typed} in it. */
    public static String kept(Context ctx, String text, String typed) {
        return typed.equals(shown(ctx, text)) ? text : typed;
    }
}
