/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.winlator.cmod.core.ProtonPackageManager;
import com.winlator.cmod.core.ProtonPackageManager.PackageInfo;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Arrays;

/** What was downloaded from somebody else's repository is what GitHub says it has there. */
public class AgvnGithubFileTest {
    private static final String REPO = "https://api.github.com/repos/some/drivers/";
    private static final String RELEASE = "https://github.com/some/drivers/releases/download/v26.2/Turnip.zip";
    private static final String KEPT = "https://github.com/some/drivers/raw/refs/heads/main/DXVK/dxvk%202.7+1.wcp";
    /** 3000 bytes, and what "sha256sum" and "git hash-object" say of them. */
    private static final byte[] DATA = String.join("", java.util.Collections.nCopies(500, "driver")).getBytes(StandardCharsets.US_ASCII);
    private static final String SHA256 = "sha256:1ec6aa145bfdc8a8d639ab6bf32f194bfda9f4a02e511e531aa40e049f1c0019";
    private static final String GIT = "4b81c429b4c21affc186355f1a227a9eb17e220e";
    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    private File file(byte[] data) throws Exception {
        File file = tmp.newFile();
        Files.write(file.toPath(), data);
        return file;
    }

    /** Only the whole and unchanged file matches. */
    private void check(AgvnGithubFile known) throws Exception {
        assertTrue(known.matches(file(DATA)));
        assertFalse("cut short", known.matches(file(Arrays.copyOf(DATA, DATA.length - 1))));
        byte[] changed = DATA.clone();
        changed[1234] ^= 1;
        assertFalse("changed", known.matches(file(changed)));
        assertFalse("not there", known.matches(new File(tmp.getRoot(), "nothing")));
    }

    @Test
    public void whereGitHubDescribesAFile() {
        assertEquals(REPO + "releases/tags/v26.2", AgvnGithubFile.api(RELEASE));
        assertEquals(REPO + "contents/DXVK?ref=main", AgvnGithubFile.api(KEPT));
        assertEquals(REPO + "contents/DXVK/new?ref=main",
                AgvnGithubFile.api("https://github.com/some/drivers/raw/main/DXVK/new/a.wcp"));
        assertEquals(REPO + "contents?ref=main",
                AgvnGithubFile.api("https://raw.githubusercontent.com/some/drivers/main/a.wcp"));
        for (String url : new String[]{"https://example.org/some/drivers/raw/main/a.wcp", "https://github.com/some/drivers",
                "http://github.com/some/drivers/raw/main/a.wcp", "https://github.com.example.org/a/b/raw/main/a.wcp", ""}) {
            assertNull(url, AgvnGithubFile.api(url));
            assertSame("nobody is asked", AgvnGithubFile.UNKNOWN, AgvnGithubFile.ask(url));
        }
    }

    @Test
    public void aFileOfARelease() throws Exception {
        String json = "{\"tag_name\":\"v26.2\",\"assets\":[{\"name\":\"other.zip\",\"size\":1,\"digest\":\"sha256:00\"},"
                + "{\"name\":\"Turnip.zip\",\"size\":3000,\"digest\":\"" + SHA256 + "\"}]}";
        check(AgvnGithubFile.read(RELEASE, json));
        check(AgvnGithubFile.ofRelease(3000, SHA256));
        for (AgvnGithubFile old : new AgvnGithubFile[]{ // from before June 2025: GitHub knows the size only
                AgvnGithubFile.read(RELEASE, json.replace("\"" + SHA256 + "\"", "null")), AgvnGithubFile.ofRelease(3000, "null")}) {
            assertNull(old.hash);
            assertTrue(old.matches(file(DATA)));
            assertFalse(old.matches(file(new byte[2999])));
        }
    }

    @Test
    public void aFileOfTheRepositoryItself() throws Exception {
        String json = "[{\"name\":\"dxvk 2.7+1.wcp\",\"size\":3000,\"sha\":\"" + GIT + "\",\"type\":\"file\"}]";
        check(AgvnGithubFile.read(KEPT, json));
        // Git LFS: git has a small text in place of the package
        assertSame(AgvnGithubFile.UNKNOWN, AgvnGithubFile.read(KEPT, json.replace("3000", "130")));
    }

    @Test
    public void aFileGitHubSaysNothingOfIsTakenAsBefore() throws Exception {
        for (String json : new String[]{"", "{}", "[]", "nonsense", "{\"assets\":[]}", "[{\"name\":\"another.wcp\",\"size\":1,\"sha\":\"0\"}]",
                "{\"message\":\"API rate limit exceeded\"}"}) {
            assertSame(json, AgvnGithubFile.UNKNOWN, AgvnGithubFile.read(KEPT, json));
        }
        assertTrue(AgvnGithubFile.UNKNOWN.matches(file(DATA)));
        assertTrue(AgvnGithubFile.ofRelease(-1, "").matches(file(DATA)));
    }

    /** Proton's packages have their hashes in the app, also the old one that comes in five parts. */
    @Test
    public void everyPartOfAProtonPackageIsChecked() throws Exception {
        for (PackageInfo p : ProtonPackageManager.getPackages()) {
            assertEquals(p.identifier, p.partSizes.length, p.sha256.length);
            for (String hash : p.sha256) assertTrue(p.identifier, hash.matches("[0-9a-f]{64}"));
        }
        File out = new File(tmp.getRoot(), "proton");
        try (AgvnPartHost host = new AgvnPartHost(DATA)) {
            String url = host.url(), good = host.sha256(), bad = good.replace('1', '2');
            long[] one = {DATA.length}, two = {DATA.length, DATA.length};
            assertTrue(ProtonPackageManager.downloadPackage(new PackageInfo("p", "p", "p", two, url, good, good), out, null));
            assertEquals(2 * DATA.length, out.length());
            assertFalse(ProtonPackageManager.downloadPackage(new PackageInfo("p", "p", "p", two, url, good, bad), out, null));
            assertFalse("nothing of it stays", out.exists());
            assertFalse(ProtonPackageManager.downloadPackage(new PackageInfo("p", "p", "p", one, url, bad), out, null));
            assertFalse("a package without its hash is not taken",
                    ProtonPackageManager.downloadPackage(new PackageInfo("p", "p", "p", one, url), out, null));
            assertFalse(out.exists());
        }
    }
}
