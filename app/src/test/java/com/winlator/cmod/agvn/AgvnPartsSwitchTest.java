/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The switch that leaves Proton 10, Wine Mono, Big Picture's music and the files a new Proton 9 x86_64 environment
 * starts from out of the APK (AGVN_OPTIONAL_PARTS in gradle.properties): what the build drops, and that no build
 * without them is published before the release they are downloaded from holds them.
 */
public class AgvnPartsSwitchTest {
    private static final AgvnParts.Part[] SWITCHED = {AgvnParts.PROTON10, AgvnParts.MONO, AgvnParts.MUSIC,
            AgvnParts.PREFIX_X86_64};

    private static String source(String path) throws Exception {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
    }

    @Test
    public void theBuildLeavesOutThePartsTheAppCanDownloadAndNothingElse() throws Exception {
        Matcher m = Pattern.compile("ignoreAssetsPattern = \"([^\"]*)\" \\+\\s*\"([^\"]*)\" \\+\\s*\"([^\"]*)\"")
                .matcher(source("build.gradle"));
        assertTrue(m.find());
        // AAPT's own list first, whole: a shorter one would pack files it leaves out today, a longer one drop some
        assertEquals("!.svn:!.git:!.ds_store:!*.scc:.*:<dir>_*:!CVS:!thumbs.db:!picasa.ini:!*~", m.group(1));
        assertEquals(":!" + AgvnParts.PROTON10.file + ":!" + AgvnParts.MONO.file + ":!" + AgvnParts.MUSIC.file + ":!"
                + AgvnParts.PREFIX_X86_64.file, m.group(2) + m.group(3));
        // Proton 11 is never in the assets, so it needs no line here
        assertTrue(source("build.gradle").contains(
                "(project.findProperty(\"AGVN_OPTIONAL_PARTS\") ?: \"bundled\").toString() == \"download\""));
    }

    @Test
    public void theSwitchIsOneOfItsTwoWords() throws Exception {
        Matcher m = Pattern.compile("(?m)^AGVN_OPTIONAL_PARTS=(\\S+)\\s*$").matcher(source("../gradle.properties"));
        assertTrue(m.find());
        assertTrue(m.group(1), m.group(1).equals("download") || m.group(1).equals("bundled"));
    }

    @Test
    public void aBuildWithoutThePartsIsPublishedOnlyWhenTheReleaseHoldsThem() throws Exception {
        String script = source("../tools/agvn/dang-ban-cap-nhat.ps1");
        int asks = script.indexOf("gh release view " + AgvnParts.TAG + " --repo $Repo --json assets");
        int guard = script.indexOf("if ($props | Select-String '^AGVN_OPTIONAL_PARTS=download\\s*$') {");
        assertTrue("the release's files are read, then looked through", asks > 0 && guard > asks);
        int list = script.indexOf("foreach ($part in @(", guard);
        assertTrue(list > guard);
        String looked = script.substring(list, script.indexOf(")) {", list));
        for (AgvnParts.Part p : SWITCHED) assertTrue(p.file, looked.contains("'" + p.file + "'"));
        assertTrue(script.contains("if ($parts -notmatch [regex]::Escape($part)) {"));
        assertTrue(script.contains("Release " + AgvnParts.TAG + " chưa có tệp $part"));
        // before anything is built or uploaded
        assertTrue(guard < script.indexOf("gh release create $tag"));
        // the files' names on the release are the ones the app asks for
        for (AgvnParts.Part p : SWITCHED) {
            assertEquals(AgvnUpdateInfo.RELEASES + "download/" + AgvnParts.TAG + "/" + p.file, p.url());
        }
    }
}
