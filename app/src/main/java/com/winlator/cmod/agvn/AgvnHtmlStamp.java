/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.BitSet;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.zip.DeflaterOutputStream;

/**
 * data/Stamp.json, the list of a game's files that DKTools, a plugin of RPG Maker MV and MZ, looks names up in where
 * there is no NW.js ("File System: Nwjs + Stamp", its default). It writes the list only in the editor's test run, so a
 * game made for Windows ships without one, and works there because the plugin asks the disk itself. In "Chạy nhẹ" the
 * game then had no file and no folder for the plugin: DKTools_Localization stopped it with "Localization file does not
 * exist: locales/vi.json" (RPG Maker MV 1.6.1, 11/12/2026), and pictures and sounds of the chosen language were not
 * found. {@link AgvnHtmlFiles} answers for a missing one with this: what the game folder holds now. Nothing is written to
 * it, and a game that has its own list keeps it.
 *
 * The form: a tree by the parts of each path, {@code {"img": {"__stats__": {"type": "directory"}, "a.png": {"__stats__":
 * {"type": "file"}}}}} (a list made on a PC has each file's size and dates too, which the plugin uses only in NW.js),
 * packed as each engine's own library does it: lz-string and base64 in MV, zlib with every byte a character in MZ.
 */
final class AgvnHtmlStamp {
    private static final String LIST = "/data/Stamp.json", PLUGIN = "/js/plugins/DKTools.js", MZ = "/js/rmmz_core.js";
    /** A name with an ending is a file, with no look at the disk for each of thousands; "v1.2" may be a folder. */
    private static final Pattern FILE = Pattern.compile("\\.[A-Za-z][A-Za-z0-9_]*$");

    private AgvnHtmlStamp() {}

    /** The list for {@code urlPath}, which the game in {@code root} lacks; null for any other file, or with no DKTools. */
    static byte[] bytesFor(File root, String urlPath) {
        if (!LIST.equals(urlPath) || AgvnHtmlFiles.resolve(root, PLUGIN) == null) return null;
        Log.i("AGVN", "HTML game file list for DKTools, made by the app: " + urlPath);
        String json = json(root);
        return AgvnHtmlFiles.resolve(root, MZ) != null ? zipped(json) : lzBase64(json).getBytes(StandardCharsets.US_ASCII);
    }

    static String json(File root) {
        StringBuilder json = new StringBuilder("{");
        list(json, root, AgvnWebPackPlace.beside(root), true);
        return json.append('}').toString();
    }

    /**
     * Adds what {@code dir} holds. {@code top}: the game folder itself, whose node_modules the plugin leaves out too, and
     * whose save files are the app's to give (the plugin keeps its own choice of language in the browser's storage).
     * {@code loose}: the same folder beside the exe, of a game whose pages were unpacked ({@link AgvnWebPackPlace#beside}); else null.
     */
    private static void list(StringBuilder json, File dir, File loose, boolean top) {
        Set<String> names = new TreeSet<>(String.CASE_INSENSITIVE_ORDER.thenComparing(Comparator.naturalOrder())); // as Windows lists them
        for (File from : new File[]{dir, loose}) {
            String[] in = from != null ? from.list() : null;
            if (in != null) names.addAll(Arrays.asList(in));
        }
        for (String name : names) {
            if (top && (name.equals("save") || name.equals("node_modules") || name.equals(AgvnWebPack.FOLDER))) continue;
            File f = new File(dir, name), beside = loose != null ? new File(loose, name) : null;
            boolean folder = !FILE.matcher(name).find() && (f.isDirectory() || beside != null && beside.isDirectory());
            if (json.charAt(json.length() - 1) != '{') json.append(',');
            json.append('"').append(name.replace("\\", "\\\\").replace("\"", "\\\"").replaceAll("\\p{Cntrl}", "?"))
                    .append("\":{\"__stats__\":{\"type\":\"").append(folder ? "directory" : "file").append("\"}");
            if (folder) list(json, f, beside, false);
            json.append('}');
        }
    }

    /** As MZ's pako makes a text of it ({@code {to: 'string'}}) and saves it: zlib's bytes, each a character, in UTF-8. */
    private static byte[] zipped(String json) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (DeflaterOutputStream zip = new DeflaterOutputStream(out)) {
            zip.write(json.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            return null; // never: it writes to memory
        }
        return new String(out.toByteArray(), StandardCharsets.ISO_8859_1).getBytes(StandardCharsets.UTF_8);
    }

    /**
     * {@code text} as lz-string's compressToBase64 packs it (LZ78, github.com/pieroxy/lz-string; written here from its
     * format): the code of the longest phrase met before, a bit wider each time the codes fill up, and a character met
     * for the first time after code 0 (8 bits) or 1 (16 bits); 2 ends it.
     */
    static String lzBase64(String text) {
        Bits out = new Bits();
        int[] codes = new int[0x10000]; // of each character met
        BitSet unwritten = new BitSet(); // of those, the ones not written yet
        Map<Long, Integer> phrases = new HashMap<>(); // the code of a phrase, by that of all but its last character, and it
        int next = 3, phrase = 0;
        char first = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (codes[c] == 0) {
                codes[c] = next++;
                unwritten.set(c);
            }
            Integer longer = phrases.get((long) phrase << 16 | c);
            if (phrase != 0 && longer == null) {
                out.phrase(phrase, first, unwritten, codes);
                phrases.put((long) phrase << 16 | c, next++);
            }
            if (longer == null) first = c;
            phrase = longer != null ? longer : codes[c];
        }
        if (phrase != 0) out.phrase(phrase, first, unwritten, codes);
        out.add(2, out.width);
        do out.add(0, 1); while (out.count % 16 != 0); // whole characters of 16 bits, as every version of it reads
        return Base64.getEncoder().encodeToString(out.bytes.toByteArray());
    }

    /** What lz-string writes, one bit after the other. */
    private static final class Bits {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        int count, last;
        int width = 2, room = 2; // of a code, in bits, and how many more fit before the next bit

        void add(int value, int size) { // its lowest bit first
            for (int i = 0; i < size; i++) {
                last = last << 1 | value >> i & 1;
                if (++count % 8 == 0) bytes.write(last);
            }
        }

        /** The phrase with code {@code code}; {@code first} is its first character, all of it when not yet written. */
        void phrase(int code, char first, BitSet unwritten, int[] codes) {
            if (code == codes[first] && unwritten.get(first)) {
                unwritten.clear(first);
                add(first < 256 ? 0 : 1, width);
                add(first, first < 256 ? 8 : 16);
                grow();
            } else {
                add(code, width);
            }
            grow();
        }

        private void grow() {
            if (--room == 0) room = 1 << width++;
        }
    }
}
