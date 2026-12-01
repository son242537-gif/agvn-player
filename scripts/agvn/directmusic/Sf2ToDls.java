/* Copyright (c) 2026 agvn.io - MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.file.Files;

/** Runs the app's own converter on a PC: java com.winlator.cmod.agvn.Sf2ToDls in.sf2 out.dls */
public final class Sf2ToDls {
    public static void main(String[] args) throws Exception {
        AgvnSf2 sf2 = AgvnSf2.read(ByteBuffer.wrap(Files.readAllBytes(new File(args[0]).toPath())));
        int zones = 0;
        for (AgvnSf2.Preset p : sf2.presets) zones += p.zones.size();
        File out = new File(args[1]);
        int n = AgvnDls.write(sf2, out.getName(), "converted for a test", out);
        System.out.println(sf2.presets.size() + " presets, " + zones + " zones, " + sf2.samples.length + " samples -> "
                + n + " instruments, " + out.length() + " bytes");
    }
}
