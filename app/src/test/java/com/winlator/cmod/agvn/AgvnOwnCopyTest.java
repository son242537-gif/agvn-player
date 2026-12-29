/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

/** What other people's repositories hold is taken from the project's own release when it has a copy: by the app, by the build. */
public class AgvnOwnCopyTest {
    private static final String OWN = "https://github.com/son242537-gif/agvn-player/releases/download/thanh-phan-1/";
    private static final String THEIRS = "https://github.com/someone/protons/releases/download/c/";
    private final List<String> asked = new ArrayList<>();
    private final List<String> there = new ArrayList<>();

    /** The answer to {@code file} from a made-up GitHub that has the addresses of {@link #there}. */
    private String get(String file) throws IOException {
        OkHttpClient client = new OkHttpClient.Builder().addInterceptor(new AgvnOwnCopy()).addInterceptor(chain -> {
            String url = chain.request().url().toString();
            asked.add(url);
            return new Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1)
                    .code(there.contains(url) ? 200 : 404).message("").body(ResponseBody.create(url, null)).build();
        }).build();
        try (Response response = client.newCall(new Request.Builder().url(THEIRS + file).build()).execute()) {
            return response.code() + " " + response.body().string();
        }
    }

    @Test
    public void theOwnCopyIsTakenWhereThereIsOne() throws Exception {
        there.add(THEIRS + "a.tar.zst.00");
        assertEquals("200 " + THEIRS + "a.tar.zst.00", get("a.tar.zst.00"));
        there.add(OWN + "a.tar.zst.00");
        assertEquals("200 " + OWN + "a.tar.zst.00", get("a.tar.zst.00"));
        assertEquals(List.of(OWN + "a.tar.zst.00", THEIRS + "a.tar.zst.00", OWN + "a.tar.zst.00"), asked);
    }

    @Test
    public void whereNobodyHasItTheAnswerIsTheirs() throws Exception {
        assertEquals("404 " + THEIRS + "gone.wcp", get("gone.wcp"));
    }

    @Test
    public void theListOfProtonsAndTheBuildAskThere() throws Exception {
        assertTrue(source("src/main/java/com/winlator/cmod/core/ProtonPackageManager.java")
                .contains(".addInterceptor(new com.winlator.cmod.agvn.AgvnOwnCopy())"));
        String build = source("build.gradle"), wine = source("agvn-wine.gradle");
        for (String pin : new String[]{"imagefs", "proton_arm64ec"})
            assertTrue(pin, build.contains(", \"" + pin + "_sha256\", ownCopy(\"goi-nen-1\")) { File target ->"));
        assertTrue(build.contains(", \"wine_mono_sha256\", ownCopy(\"" + AgvnParts.TAG + "\")) { File target ->"));
        for (String pin : new String[]{"proton10", "proton11"})
            assertTrue(pin, wine.contains(", \"" + pin + "_wcp_sha256\", wine10OwnCopy(\"" + AgvnParts.TAG + "\")) { File target ->"));
    }

    private static String source(String path) throws IOException {
        return new String(Files.readAllBytes(new File(path).toPath()), StandardCharsets.UTF_8);
    }
}
