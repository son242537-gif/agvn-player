/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** Parsed assets/agvn/device-tiers.json plus the pure classification logic (JVM-testable). */
public final class DeviceTierRules {
    static final class Rule {
        String pattern;
        String tier;
        /** The version of the rules that brought it, for a phone counted as stronger since; 0: there from the start. */
        int since;
    }

    static final class Ram {
        int flagshipMinMb = 7000;
        int trungBinhMinMb = 5000;
    }

    /** Launch preset for one tier. */
    public static final class Preset {
        public int fps;
        public String resolution;
        public int texturePool;
    }

    List<Rule> gpus = new ArrayList<>();
    List<Rule> socs = new ArrayList<>();
    Ram ram = new Ram();
    Map<String, Preset> presets = new LinkedHashMap<>();

    public static DeviceTierRules parse(String json) {
        DeviceTierRules rules = null;
        try {
            rules = new Gson().fromJson(json, DeviceTierRules.class);
        } catch (RuntimeException ignored) {}
        if (rules == null) rules = new DeviceTierRules();
        if (rules.gpus == null) rules.gpus = new ArrayList<>();
        if (rules.socs == null) rules.socs = new ArrayList<>();
        if (rules.ram == null) rules.ram = new Ram();
        if (rules.presets == null) rules.presets = new LinkedHashMap<>();
        return rules;
    }

    /** GPU rule first, then SoC rule, else TRUNG_BINH; the RAM total then caps the result. */
    public DeviceTier classify(String gpuRenderer, String socModel, long totalRamMb) {
        return classify(gpuRenderer, socModel, totalRamMb, newest());
    }

    /** As above by the rules of {@code version}, without those that came later ({@link Rule#since}). */
    DeviceTier classify(String gpuRenderer, String socModel, long totalRamMb, int version) {
        DeviceTier chip = match(gpus, gpuRenderer, version);
        if (chip == null) chip = match(socs, socModel, version);
        if (chip == null) chip = DeviceTier.TRUNG_BINH;
        return DeviceTier.weaker(chip, byRam(totalRamMb));
    }

    /** The version of these rules, which a game added now is marked with ({@link AgvnGameImporter#EXTRA_TIER_RULES}). */
    int newest() {
        int newest = 1;
        for (Rule r : gpus) if (r != null) newest = Math.max(newest, r.since);
        for (Rule r : socs) if (r != null) newest = Math.max(newest, r.since);
        return newest;
    }

    /** The version a game is marked with; 1 for one without a mark, added before there were any. */
    static int versionOf(String mark) {
        try {
            return Integer.parseInt(mark);
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    /** How {@link #classify} came to its tier, for thiet-bi.txt: what the GPU or chip gave, what the RAM allows. */
    public String why(String gpuRenderer, String socModel, long totalRamMb) {
        String gpu = "GPU \"" + (gpuRenderer != null ? gpuRenderer : "") + "\"";
        String soc = "chip \"" + (socModel != null ? socModel : "") + "\"";
        DeviceTier byGpu = match(gpus, gpuRenderer, newest()), bySoc = match(socs, socModel, newest());
        String chip = byGpu != null ? gpu + " → " + byGpu
                : bySoc != null ? gpu + " không khớp; " + soc + " → " + bySoc
                : gpu + ", " + soc + " không rõ → " + DeviceTier.TRUNG_BINH;
        return chip + "; RAM " + totalRamMb + " MB → " + byRam(totalRamMb) + "; lấy mức yếu hơn = "
                + classify(gpuRenderer, socModel, totalRamMb);
    }

    private DeviceTier byRam(long totalRamMb) {
        return totalRamMb >= ram.flagshipMinMb ? DeviceTier.FLAGSHIP
                : totalRamMb >= ram.trungBinhMinMb ? DeviceTier.TRUNG_BINH : DeviceTier.YEU;
    }

    public Preset preset(DeviceTier tier) {
        Preset p = presets.get(tier.name());
        if (p != null) return p;
        Preset fallback = new Preset();
        fallback.fps = tier == DeviceTier.YEU ? 24 : 30;
        fallback.resolution = tier == DeviceTier.YEU ? "854x480" : tier == DeviceTier.TRUNG_BINH ? "960x544" : "1280x720";
        fallback.texturePool = tier == DeviceTier.YEU ? 512 : tier == DeviceTier.TRUNG_BINH ? 768 : 1024;
        return fallback;
    }

    private static DeviceTier match(List<Rule> rules, String value, int version) {
        if (value == null || value.isEmpty()) return null;
        for (Rule r : rules) {
            if (r == null || r.pattern == null || r.since > version) continue;
            try {
                if (Pattern.compile(r.pattern, Pattern.CASE_INSENSITIVE).matcher(value).find())
                    return DeviceTier.fromName(r.tier, null);
            } catch (RuntimeException ignored) {}
        }
        return null;
    }
}
