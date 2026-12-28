/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** In 53 of 125 cases the support bot could not open what the player sent: a log's main lines go beside the zip as text. */
public class AgvnLogSummaryTest {
    @Rule public TemporaryFolder tmp = new TemporaryFolder();
    private final Map<String, String> files = new LinkedHashMap<>();

    private String summary() throws Exception {
        File zip = tmp.newFile();
        try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(zip))) {
            for (Map.Entry<String, String> f : files.entrySet()) {
                out.putNextEntry(new ZipEntry(f.getKey()));
                out.write(f.getValue().getBytes(StandardCharsets.UTF_8));
                out.closeEntry();
            }
        }
        return AgvnLogSummary.of(zip);
    }

    private void phone(String at) {
        files.put(at, "AGVN Player: thông tin máy\nMáy: Xiaomi 24129PN74C · Android 16 (API 36)\nChip: SM8750 · qcom\n"
                + "GPU: Adreno (TM) 830\nCPU: 8 nhân\nRAM: tổng 10,9 GB · trống 4,1 GB\nMức máy: CAO\n");
    }

    /** A Windows game's package, as the app writes its files. */
    @Test
    public void theNewestRunAndWhatWentWrongInIt() throws Exception {
        files.put("20261212-010713/tom-tat.txt", "AGVN Player: nhật ký phiên chơi\nGame: Game A\nBắt đầu: 2026-12-12 01:07:13\n"
                + "Kết thúc (ghi lúc): 2026-12-12 01:08:41\nCách kết thúc: Người chơi thoát sau 88 giây; game không vẽ khung nào "
                + "trong 76 giây cuối\nApp: 0.1.130 (130)\nWine: proton-9.0-arm64ec\nMáy: Xiaomi 24129PN74C, Android 16\n"
                + "Nhật ký engine đã chép: 2 file\nRAM: RAM trống thấp nhất 3383 MB\n");
        files.put("20261212-010713/su-kien.txt", "[01:07:13] Cấu hình: DXVK 2.4\n[01:07:14] Rời app\n"
                + "[01:07:38] Cảnh báo nóng (CPU_CAPPED): CPU mạnh nhất tối đa 50% tốc độ\n[01:07:40] Đứng hình 900 ms\n"
                + "[01:08:40] Wine kết thúc, mã thoát 137 (app tắt game vì người chơi thoát)\n"
                + "[01:08:41] Tự sửa lỗi: chromium-frozen – Game đứng ở trang đầu hay màn hình tải\n");
        files.put("20261210-090000/tom-tat.txt", "Cách kết thúc: Game bị lỗi (crash)\n");
        phone("app/thiet-bi.txt");
        assertEquals("Chip: SM8750 · qcom\nGPU: Adreno (TM) 830\nRAM: tổng 10,9 GB · trống 4,1 GB\n"
                + "Lần chơi 20261212-010713\nCách kết thúc: Người chơi thoát sau 88 giây; game không vẽ khung nào trong 76 giây cuối\n"
                + "Wine: proton-9.0-arm64ec\nRAM: RAM trống thấp nhất 3383 MB\n"
                + "[01:07:38] Cảnh báo nóng (CPU_CAPPED): CPU mạnh nhất tối đa 50% tốc độ\n"
                + "[01:08:40] Wine kết thúc, mã thoát 137 (app tắt game vì người chơi thoát)\n"
                + "[01:08:41] Tự sửa lỗi: chromium-frozen – Game đứng ở trang đầu hay màn hình tải", summary());
    }

    /** "Chạy nhẹ": sent from the menu of the game that plays now; then after a run that stopped on an error. */
    @Test
    public void aLightGamesRun() throws Exception {
        files.put("app/chay-nhe.txt", "#AGVN Player\nrunner=renpy\nname=Game B\ngameDir=/storage/emulated/0/AGVN/B\nstarted=1\n"
                + "error=NameError\\: name 'quest_log' is not defined\nprocess=com.agvn.player\\:renpy\nstart=1766000000000\n");
        assertEquals("Đang chơi bằng Chạy nhẹ\nrunner=Ren'Py\nstarted=true\nerror=NameError: name 'quest_log' is not defined",
                summary());
        files.clear();
        files.put("20261214-103210/tom-tat.txt", "runner=rgss (mkxp-z)\nruby=3.1\ngame=/storage/emulated/0/AGVN/C\nrtp=[]\n"
                + "missingRtp=[RPGVXAce]\nend=error\n");
        files.put("20261214-103210/loi-game.txt", "Script 'Game_Map' line 12: NoMethodError occurred.\nundefined method 'x'\nb\nc\nd\n");
        files.put("20261214-103210/logcat-lan-choi.txt", "12-14 10:32:10.000 mkxp-z: start\n");
        assertEquals("Lần chơi 20261214-103210\nrunner=rgss (mkxp-z)\nruby=3.1\nmissingRtp=[RPGVXAce]\nend=error\n"
                + "Lỗi: Script 'Game_Map' line 12: NoMethodError occurred.\nLỗi: undefined method 'x'\nLỗi: b", summary());
    }

    /** The bundle of the settings and of the first set-up: no game yet, or the runs of several. */
    @Test
    public void theAppsOwnBundle() throws Exception {
        phone("thiet-bi.txt");
        files.put("cai-dat.txt", "a\nb\nđã bung imagefs, 41 giây\ntạo môi trường: cần 900 MB, trống 210 MB\n"
                + "dừng ở container_pattern.tzst: hết chỗ, cần 900 MB, trống 210 MB\n");
        assertTrue(summary(), summary().endsWith("RAM: tổng 10,9 GB · trống 4,1 GB\nđã bung imagefs, 41 giây\n"
                + "tạo môi trường: cần 900 MB, trống 210 MB\ndừng ở container_pattern.tzst: hết chỗ, cần 900 MB, trống 210 MB"));
        files.put("phien/Game A/20261212-010713/tom-tat.txt", "Cách kết thúc: Người chơi thoát game sau 23 giây\n");
        files.put("phien/Game B/20261211-110056/tom-tat.txt", "Cách kết thúc: Game bị lỗi (crash)\n");
        assertTrue(summary(), summary().endsWith("\nLần chơi 20261212-010713 (Game A)\nCách kết thúc: Người chơi thoát game sau 23 giây"));
    }

    /** It goes in a header and into one message: never more than that, and whole lines. */
    @Test
    public void itStaysShort() throws Exception {
        StringBuilder events = new StringBuilder();
        for (int i = 0; i < 50; i++) events.append("[10:00:").append(10 + i).append("] Game chậm: ").append("x".repeat(400)).append('\n');
        files.put("20261212-010713/su-kien.txt", events.toString());
        files.put("20261212-010713/tom-tat.txt", ("Cách kết thúc: " + "y".repeat(900) + "\n").repeat(5));
        String s = summary();
        assertTrue(s.length() + " characters", s.length() <= AgvnLogSummary.MAX && s.length() > AgvnLogSummary.MAX / 2);
        for (String line : s.split("\n")) assertTrue(line, line.length() <= 241 && !line.isEmpty());
        assertTrue(s, s.endsWith("…"));
        assertFalse("the last events, not the first", s.contains("[10:00:10]"));
        assertEquals("not a zip: nothing to say", "", AgvnLogSummary.of(tmp.newFile("broken.zip")));
        assertEquals("gone from the phone", "", AgvnLogSummary.of(new File(tmp.getRoot(), "gone.zip")));
    }
}
