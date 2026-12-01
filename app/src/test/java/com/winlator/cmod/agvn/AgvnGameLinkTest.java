/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import com.winlator.cmod.R;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;

/** "Tải game từ đường dẫn": which links the app takes, and what it reads from the host's answer. */
public class AgvnGameLinkTest {
    /** Pixeldrain's answer about a file, as it came on 01/12/2026. */
    private static final String INFO = "{\"success\":true,\"id\":\"sqMa9vcz\",\"name\":\"Game-1.0.zip\","
            + "\"size\":79850917,\"views\":1,\"bandwidth_used\":159701834,\"downloads\":2,"
            + "\"date_upload\":\"2026-12-01T15:12:16.844Z\",\"mime_type\":\"application/zip\","
            + "\"thumbnail_href\":\"/file/sqMa9vcz/thumbnail\","
            + "\"hash_sha256\":\"D64DFC8E5A4A874D6294A5EAE98062C26D17673454FED72F8F29F4119410E6BB\","
            + "\"delete_after_downloads\":0,\"availability\":\"\",\"availability_message\":\"\","
            + "\"embed_domains\":[\"*\"],\"can_edit\":false,\"can_download\":true,\"show_ads\":true,"
            + "\"download_speed_limit\":1048576}";

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void aSharedTextGivesThePixeldrainFile() {
        AgvnGameLink link = AgvnGameLink.find("Game ABC ~ pixeldrain\nhttps://pixeldrain.com/u/AbCd1234?x=1");
        assertEquals("AbCd1234", link.id);
        assertEquals("https://pixeldrain.com/u/AbCd1234", link.page());
        assertEquals("https://pixeldrain.com/api/file/AbCd1234", link.api());
        assertEquals("xyz12345", AgvnGameLink.find("http://www.PixelDrain.com/api/file/xyz12345?download").id);
        assertEquals(AgvnGameLink.Kind.FILE, AgvnGameLink.kind("xem https://pixeldrain.com/u/AbCd1234 nhé"));
    }

    @Test
    public void otherHostsAndListsAreNotDownloaded() {
        assertNull(AgvnGameLink.find("https://drive.google.com/file/d/1AbC/view"));
        assertNull(AgvnGameLink.find("https://pixeldrain.com.evil.example/u/AbCd1234"));
        assertNull(AgvnGameLink.find("https://evil.example/pixeldrain.com/u/AbCd1234"));
        assertNull(AgvnGameLink.find(null));
        assertEquals(AgvnGameLink.Kind.OTHER, AgvnGameLink.kind("https://www.mediafire.com/file/abc/Game.zip"));
        assertEquals(AgvnGameLink.Kind.LIST, AgvnGameLink.kind("https://pixeldrain.com/l/AbCd1234"));
        assertEquals(AgvnGameLink.Kind.NONE, AgvnGameLink.kind("mật khẩu: agvn"));
        assertEquals(R.string.agvn_link_list, AgvnGameLinkDialog.none("https://pixeldrain.com/l/AbCd1234"));
        assertEquals(R.string.agvn_link_none, AgvnGameLinkDialog.none(""));
    }

    @Test
    public void theHostsAnswerIsRead() throws IOException {
        AgvnGameLink.Info info = AgvnGameLink.info(INFO);
        assertEquals("Game-1.0.zip", info.name);
        assertEquals(79850917L, info.size);
        assertEquals("d64dfc8e5a4a874d6294a5eae98062c26d17673454fed72f8f29f4119410e6bb", info.sha256);
        assertEquals("", info.availability);
        assertEquals(1048576L, info.speedLimit);
    }

    @Test
    public void aNameMayHoldAnythingAJsonStringCan() throws IOException {
        String json = "{ \"success\" : true, \"name\" : \"T\\u00ean \\\"game\\\", {1} [2] \\\\ \\\"size\\\":5.zip\" ,"
                + "\n \"size\": 6000000000, \"hash_sha256\": \"xyz\","
                + " \"availability\": \"file_rate_limited_captcha_required\"}";
        AgvnGameLink.Info info = AgvnGameLink.info(json);
        assertEquals("Tên \"game\", {1} [2] \\ \"size\":5.zip", info.name);
        assertEquals(6000000000L, info.size);
        assertEquals("a hash that is not one is not checked against", "", info.sha256);
        assertEquals("file_rate_limited_captcha_required", info.availability);
        String no = "{\"name\":\"a.zip\",\"size\":5,\"can_download\":false}";
        assertEquals("refused", AgvnGameLink.info(no).availability);
    }

    @Test
    public void aRefusalIsNotAFile() {
        String gone = "{\"success\":false,\"value\":\"not_found\",\"message\":\"The entity could not be found\"}";
        assertEquals("not_found", AgvnGameLink.refusal(gone));
        assertEquals("", AgvnGameLink.refusal("<html>502 Bad Gateway</html>"));
        for (String bad : new String[]{gone, "", "<html>", "{\"success\":true,\"name\":\"a.zip\"}", "{\"size\":5}"}) {
            try {
                AgvnGameLink.info(bad);
                fail(bad);
            } catch (IOException expected) {
                // not a file's facts
            }
        }
    }

    @Test
    public void theFileNameStaysInTheFolder() {
        assertEquals("Game 1.0.zip", AgvnGameLink.fileName("Game 1.0.zip"));
        assertEquals("a_b__.zip", AgvnGameLink.fileName("a:b*?.zip"));
        String out = AgvnGameLink.fileName("../../data/x.zip");
        assertFalse(out, out.contains("/") || out.startsWith("."));
        assertEquals("game", AgvnGameLink.fileName(" "));
        assertEquals("game", AgvnGameLink.fileName(null));
        StringBuilder longName = new StringBuilder();
        for (int i = 0; i < 300; i++) longName.append('a');
        String cut = AgvnGameLink.fileName(longName + ".part1.rar");
        assertTrue(cut, cut.length() <= 120 && cut.endsWith(".part1.rar"));
    }

    @Test
    public void aTakenNameGetsANumber() throws IOException {
        File folder = tmp.newFolder();
        assertEquals("Game.zip", AgvnGameJob.free(folder, "Game.zip").getName());
        assertTrue(new File(folder, "Game.zip").createNewFile());
        assertEquals("Game (1).zip", AgvnGameJob.free(folder, "Game.zip").getName());
        assertTrue(new File(folder, "Game (1).zip").createNewFile());
        assertEquals("Game (2).zip", AgvnGameJob.free(folder, "Game.zip").getName());
        assertTrue(new File(folder, "Game").createNewFile());
        assertEquals("Game (1)", AgvnGameJob.free(folder, "Game").getName());
    }

    @Test
    public void theRoomNeededIsWhatIsStillToCome() throws IOException {
        AgvnGameLink.Info info = AgvnGameLink.info(INFO);
        assertEquals(info.size + AgvnGameJob.MARGIN, AgvnGameJob.need(info, 0));
        assertEquals(1000 + AgvnGameJob.MARGIN, AgvnGameJob.need(info, info.size - 1000));
        assertEquals(AgvnGameJob.MARGIN, AgvnGameJob.need(info, info.size));
    }

    @Test
    public void aFailureIsSaidInThePlayersWords() {
        assertEquals(R.string.agvn_link_err_not_found, AgvnGameWhy.of(new AgvnGameFetch.Refused(404, "not_found")));
        assertEquals(R.string.agvn_link_err_captcha,
                AgvnGameWhy.of(new AgvnGameFetch.Refused(403, "file_rate_limited_captcha_required")));
        assertEquals(R.string.agvn_link_err_captcha, AgvnGameWhy.of(new AgvnGameFetch.Refused(403, "")));
        assertEquals(R.string.agvn_link_err_damaged, AgvnGameWhy.of(new AgvnGameFetch.Refused(0, AgvnGameJob.DAMAGED)));
        assertEquals(R.string.agvn_link_err_damaged,
                AgvnGameWhy.of(new AgvnGameFetch.Refused(200, AgvnGameFetch.CHANGED)));
        assertEquals(R.string.agvn_link_err_server, AgvnGameWhy.of(new AgvnGameFetch.Refused(502, "")));
        assertEquals(R.string.agvn_link_err_write, AgvnGameWhy.of(new FileNotFoundException("open failed: EACCES")));
        assertEquals(R.string.agvn_link_err_write, AgvnGameWhy.of(new IOException("write failed: ENOSPC (No space)")));
        assertEquals(R.string.agvn_link_err_network,
                AgvnGameWhy.of(new java.net.UnknownHostException("pixeldrain.com")));
        assertEquals(R.string.agvn_link_err_network, AgvnGameWhy.of(null));
    }

    @Test
    public void theSpeedShownDoesNotJump() {
        assertEquals(1000.0, AgvnGameProgress.smooth(0, 1000), 0.001);
        assertEquals(1150.0, AgvnGameProgress.smooth(1000, 2000), 0.001);
        assertEquals("a tick with nothing new keeps most of it", 850.0, AgvnGameProgress.smooth(1000, 0), 0.001);
        assertEquals(1000.0, AgvnGameProgress.smooth(1000, -5), 0.001);
    }
}
