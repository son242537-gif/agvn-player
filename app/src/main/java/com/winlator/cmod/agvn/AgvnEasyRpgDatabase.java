/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Which RPG Maker made a game of EasyRPG Player ({@link AgvnEasyRpgGame}), read from its database RPG_RT.ldb: the
 * "system" part of an RPG Maker 2003 database says 2003 in one of its fields, an RPG Maker 2000 one has no such
 * field. {@link AgvnEasyRpgRtp} offers the RTP of that maker. Pure Java.
 */
final class AgvnEasyRpgDatabase {
    private static final int SYSTEM = 0x16, LDB_ID = 0x0A, SYSTEM_LIMIT = 1 << 20;

    private AgvnEasyRpgDatabase() {}

    /** 2000 or 2003, the RPG Maker of the game's database; 0 when it cannot be read. */
    static int maker(File gameDir) {
        File ldb = AgvnRgssGame.child(gameDir, AgvnEasyRpgGame.DATABASE);
        if (ldb == null) return 0;
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(ldb), 1 << 16))) {
            byte[] name = new byte[(int) Math.min(64, ber(in))];
            in.readFully(name);
            if (!"LcfDataBase".equals(new String(name, StandardCharsets.US_ASCII))) return 0;
            for (long id = ber(in); id != 0; id = ber(in)) { // chunks: a number, a length, the content
                long length = ber(in);
                if (id != SYSTEM) {
                    for (long left = length; left > 0; ) {
                        long n = in.skip(left);
                        if (n <= 0) return 0;
                        left -= n;
                    }
                    continue;
                }
                if (length > SYSTEM_LIMIT) return 0;
                byte[] system = new byte[(int) length];
                in.readFully(system);
                return system(system);
            }
            return 2000;
        } catch (IOException | RuntimeException e) {
            return 0;
        }
    }

    /** The database's "system" part: RPG Maker 2003 writes 2003 into one of its fields, RPG Maker 2000 has none. */
    private static int system(byte[] system) {
        DataInputStream fields = new DataInputStream(new ByteArrayInputStream(system));
        try {
            for (long field = ber(fields); field != 0; field = ber(fields)) {
                long size = ber(fields);
                if (field == LDB_ID) return ber(fields) == 2003 ? 2003 : 2000;
                if (fields.skip(size) != size) break;
            }
        } catch (IOException end) {
            return 2000; // the part ends without its closing zero
        }
        return 2000;
    }

    /** A number as RPG Maker 2000 writes them: seven bits a byte, the top bit set on all but the last. */
    private static long ber(DataInputStream in) throws IOException {
        long value = 0;
        for (int i = 0; i < 9; i++) {
            int b = in.readUnsignedByte();
            value = value << 7 | (b & 0x7f);
            if ((b & 0x80) == 0) return value;
        }
        throw new IOException("not a number");
    }
}
