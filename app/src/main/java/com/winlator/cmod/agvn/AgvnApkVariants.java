/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * toc.pb of a package made with bundletool: the same parts may be in it once per range of Android versions
 * (splits/base-master.apk, splits/base-master_2.apk), and Android refuses an install with two of one name. Read by hand,
 * by the numbers of bundletool's commands.proto and targeting.proto. Pure Java (JVM-testable).
 */
final class AgvnApkVariants {
    /** One set of parts, from an Android version on. */
    private static final class Variant {
        final Set<String> paths = new HashSet<>();
        int minSdk;
    }

    private AgvnApkVariants() {}

    /** Those of {@code apks} that are only for other Android versions than {@code sdk}; none when {@code toc} does not tell. */
    static Set<String> notFor(byte[] toc, int sdk, Set<String> apks) {
        List<Variant> variants = new ArrayList<>();
        try {
            for (byte[] message : fields(toc, 1)) { // BuildApksResult.variant
                Variant v = new Variant();
                for (byte[] apkSet : fields(message, 2)) // .apk_set
                    for (byte[] apk : fields(apkSet, 2)) // .apk_description
                        for (byte[] path : fields(apk, 2)) v.paths.add(new String(path, StandardCharsets.UTF_8));
                v.paths.retainAll(apks); // the whole apps for old phones are variants too
                for (byte[] targeting : fields(message, 1)) // .targeting.sdk_version_targeting.value.min.value
                    for (byte[] versions : fields(targeting, 1))
                        for (byte[] version : fields(versions, 1))
                            for (byte[] min : fields(version, 1)) v.minSdk = (int) number(min);
                if (!v.paths.isEmpty()) variants.add(v);
            }
        } catch (RuntimeException e) { // not as expected: all of them, as without it
            return Collections.emptySet();
        }
        Variant best = null;
        for (Variant v : variants) if (v.minSdk <= sdk && (best == null || v.minSdk > best.minSdk)) best = v;
        Set<String> others = new HashSet<>();
        if (best == null) return others; // for newer phones only: Android says so
        for (Variant v : variants) others.addAll(v.paths);
        others.removeAll(best.paths);
        return others;
    }

    /** The messages and texts with the number {@code wanted} in {@code message}. */
    private static List<byte[]> fields(byte[] message, int wanted) {
        List<byte[]> out = new ArrayList<>();
        int[] at = {0};
        while (at[0] < message.length) {
            long key = varint(message, at);
            int from = at[0], length = 0;
            switch ((int) (key & 7)) {
                case 0: varint(message, at); continue;
                case 1: length = 8; break;
                case 5: length = 4; break;
                case 2:
                    length = Math.toIntExact(varint(message, at));
                    from = at[0];
                    break;
                default: throw new IllegalArgumentException("wire type " + (key & 7));
            }
            if (length < 0 || length > message.length - from) throw new IllegalArgumentException("cut short");
            at[0] = from + length;
            if (key == ((long) wanted << 3 | 2)) out.add(Arrays.copyOfRange(message, from, at[0]));
        }
        return out;
    }

    /** The value of an Int32Value; 0 is not written. */
    private static long number(byte[] message) {
        int[] at = {0};
        return message.length > 0 && varint(message, at) == 1 << 3 ? varint(message, at) : 0;
    }

    private static long varint(byte[] b, int[] at) {
        long value = 0;
        for (int shift = 0; shift < 64; shift += 7) {
            int c = b[at[0]++];
            value |= (long) (c & 0x7F) << shift;
            if (c >= 0) return value;
        }
        throw new IllegalArgumentException("no number");
    }
}
