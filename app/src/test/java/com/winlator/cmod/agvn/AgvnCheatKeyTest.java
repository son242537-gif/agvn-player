/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** "Mở cheat" is offered for the games AGVN's team gave a cheat, with the key their guide names, and for no others. */
public class AgvnCheatKeyTest {
    private static final String GUIDE = "HUONG DAN CHEAT - AGVN.txt";
    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private void put(String path, String text) throws Exception {
        put(path, text.getBytes(StandardCharsets.UTF_8));
    }

    private void put(String path, byte[] data) throws Exception {
        File f = new File(tmp.getRoot(), path);
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), data);
    }

    @Test
    public void theGuideNamesTheKey() {
        assertEquals("F1", AgvnCheatKey.keyIn("Bấm nút CHEAT ở góc trên bên phải màn hình, hoặc phím F1.\r\n"));
        assertEquals("F3", AgvnCheatKey.keyIn("Bấm nút CHEAT ở góc trên bên phải màn hình, hoặc phím F3."));
        assertEquals("F2", AgvnCheatKey.keyIn("Nhấn F2 hoặc bấm CHEAT ở góc trên bên phải."));
        assertEquals("F2", AgvnCheatKey.keyIn("Bấm CHEAT ở góc trên bên phải hoặc nhấn F2. F1 mở trợ giúp của game."));
        assertEquals("F12", AgvnCheatKey.keyIn("Mở bảng CHEAT: nhấn f12"));
        assertEquals("a line about something else names another key", "F5",
                AgvnCheatKey.keyIn("Nhấn F11 hoặc Alt+Enter: toàn màn hình.\nMở CHEAT: phím F5\n"));
        assertNull("no key named for it", AgvnCheatKey.keyIn("Bấm nút CHEAT ở góc trên.\nNhấn F11: toàn màn hình."));
    }

    /** The words of the guides that came with games; F1 opens the game's own help in several of them. */
    @Test
    public void theGuidesDoNotAllSayItAlike() {
        String[][] guides = {
                {"F2", "Vào màn chơi, bấm CHEAT ở góc trên bên phải. Nếu nút thu vào mép\nmàn hình, bấm mũi tên. "
                        + "Trên điện thoại chạm nút Cheat (phím F2) ở mép\nphải: con trỏ tự hiện để chạm vào bảng. "
                        + "F1 chỉ mở hướng dẫn của game."},
                {"F2", "- Chạm nút CHEAT ở góc trên-phải màn hình. 5 giây không dùng thì nút thu vào mép\n"
                        + "  để mở lại. Giữ và kéo nút CHEAT để dời chỗ. Có bàn phím thì F2 bật / tắt bảng."},
                {"F2", "• Bấm nút CHEAT ở góc trên bên phải màn hình (kéo thả được).\r\n"
                        + "  • Hoặc bấm phím F2 (game đã dùng phím F1 nên bảng dùng F2). Esc để đóng."},
                {"F2", "• Nhấn phím  F2  để mở / đóng bảng (F1 là phím của chính game nên\n"
                        + " bảng dùng F2), hoặc bấm nút  CHEAT  ở góc trên bên phải."},
                {"F2", "Esc mở cài đặt. F1 xem hướng dẫn. F2 mở hoặc đóng cheat."},
                {"F2", "- Bam phim F2, hoac bam nut \"CHEAT\" mau hong o goc tren ben phai man hinh."},
                {"F10", "• Cheat: nút CHEAT góc trên phải (hoặc F10) — xem trong thư mục game."},
                {"F11", "Vào ván rồi nhấn F11 để mở hoặc đóng bảng. Có thể bấm Esc rồi chọn CHEAT ở góc trên bên phải. "
                        + "F1 dùng cho hướng dẫn."},
                {"INSERT", "• Bấm nút CHEAT ở góc trên bên phải màn hình, hoặc phím Insert.\n"
                        + "KHÔNG gán F1–F6: đó là phím gỡ lỗi của game."},
                {"F1", "Chạm CHEAT hoặc dấu > ở mép trái. Giữ và kéo để di chuyển. Bàn phím dùng F1."},
                {"F1", "- Nút CHEAT ở góc trên-phải (tự ẩn sau 5 giây, rê chuột tới là hiện lại;\n"
                        + "  kéo để dời chỗ), hoặc bấm F1."},
                {"F1", "• Bấm nút CHEAT, hoặc phím F1.\n"
                        + "• Cheat ghi vào ván đang chơi. Muốn giữ lâu dài thì nhấn F6 lưu vào ô."},
        };
        for (String[] guide : guides) assertEquals(guide[1], guide[0], AgvnCheatKey.keyIn(guide[1]));
        // a key that is not the cheat's, though the guide names no other
        assertNull(AgvnCheatKey.keyIn("• Menu: tạm dừng, lưu, tải.  F1: cách chơi.\n• Cheat: mở bảng cheat."));
        assertNull(AgvnCheatKey.keyIn("Đã thử trên POCO F8 Pro.\nTrong bảng cheat có mục Khung hình."));
    }

    @Test
    public void itIsFoundBesideTheGameOrTheExe() throws Exception {
        put("one/" + GUIDE, "Bấm nút CHEAT, hoặc phím F3.");
        assertEquals("F3", AgvnCheatKey.find(new File(tmp.getRoot(), "one"), null));
        put("two/Game/Binaries/Win64/" + GUIDE, "Bấm nút CHEAT, hoặc phím F2.");
        File two = new File(tmp.getRoot(), "two");
        assertEquals("F2", AgvnCheatKey.find(two, new File(two, "Game/Binaries/Win64")));
        assertEquals("F2", AgvnCheatKey.find(null, new File(two, "Game/Binaries/Win64")));
    }

    @Test
    public void anotherGuideOfTheTeamsNamesItToo() throws Exception {
        put("one/HUONG-DAN.txt", "Chạm CHEAT ở mép trái. Bàn phím dùng F2.");
        assertEquals("F2", AgvnCheatKey.find(new File(tmp.getRoot(), "one"), null));
        put("two/" + GUIDE, "Bấm nút CHEAT ở góc trên.");
        assertEquals("no key in the cheat's guide: the team's rule", "F1",
                AgvnCheatKey.find(new File(tmp.getRoot(), "two"), null));
        put("three/HUONG-DAN.txt", "Bản Việt hoá. Nhấn F11: toàn màn hình.");
        assertNull("a translation alone", AgvnCheatKey.find(new File(tmp.getRoot(), "three"), null));
    }

    /** The key on its table counts, not the one in its log line, which stays F1 where the table was given another. */
    @Test
    public void aUnityCheatSaysItItself() throws Exception {
        String log = "\u4501da nap bang cheat AGVN (F1 hoac nut CHEAT)";
        assertEquals("F9", unity("a", "\u0100  ·  F9 mở / đóng bảng  ·  Esc đóng" + log));
        assertEquals("the length before a text reads as a letter", "F2",
                unity("b", "\u0100F2 bật/tắt  ·  Esc đóng" + log));
        assertEquals("F1", unity("c", "\u0100F1 / Esc đóng bảng" + log));
        assertEquals("a copy that failed", "F1", unity("d", ""));
    }

    /** What is found for a game whose AGVN.dll holds this text, which may start at an even byte or at an odd one. */
    private String unity(String game, String text) throws Exception {
        byte[] utf16 = text.getBytes(StandardCharsets.UTF_16LE), odd = new byte[utf16.length + 1];
        System.arraycopy(utf16, 0, odd, 1, utf16.length);
        put(game + "/Name_Data/Managed/AGVN.dll", utf16);
        put(game + "-odd/Name_Data/Managed/AGVN.dll", odd);
        String key = AgvnCheatKey.find(new File(tmp.getRoot(), game), null);
        assertEquals(key, AgvnCheatKey.find(new File(tmp.getRoot(), game + "-odd"), null));
        return key;
    }

    @Test
    public void withoutTheGuideTheCheatsFileSaysSo() throws Exception {
        String[] files = {"agvncheat.dll", "js/plugins/AGVN_Cheat.js", "www/js/plugins/AGVN_Cheat.js",
                "game/zz_agvn_cheat.rpyc", "agvn/agvn_cheat.js", "system/agvn_cheat.iet", "Name_Data/Managed/AGVN.dll"};
        for (int i = 0; i < files.length; i++) {
            put(i + "/" + files[i], "x");
            assertEquals(files[i], "F1", AgvnCheatKey.find(new File(tmp.getRoot(), String.valueOf(i)), null));
        }
    }

    @Test
    public void otherGamesHaveNone() throws Exception {
        put("game/Game.exe", "x");
        put("game/js/plugins/Cheat_Menu.js", "x"); // someone else's, with keys of its own
        put("game/Name_Data/Managed/Assembly-CSharp.dll", "x");
        put("game/agvn-profile.json", "{}");
        put("game/AGVN-cheat.log", "a cheat since taken out wrote it");
        File game = new File(tmp.getRoot(), "game");
        assertNull(AgvnCheatKey.find(game, game));
        assertNull(AgvnCheatKey.find(new File(tmp.getRoot(), "gone"), null));
        assertNull(AgvnCheatKey.find(null, null));
        assertTrue(game.isDirectory());
    }
}
