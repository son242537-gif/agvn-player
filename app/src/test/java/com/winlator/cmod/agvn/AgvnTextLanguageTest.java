/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Which voice reads a line of a game: by its letters, and by the game's translation where letters do not tell. */
public class AgvnTextLanguageTest {
    @Test
    public void aLanguageWithLettersOfItsOwn() {
        assertEquals("vi", AgvnTextLanguage.of("Chỉ khi nghe tiếng bước chân, tôi mới nhận ra là giờ học đã xong.", "", null));
        assertEquals("th", AgvnTextLanguage.of("ฉันมีเรื่องอื่นในใจ", "", null));
        assertEquals("ko", AgvnTextLanguage.of("수업이 끝났다.", "", null));
        assertEquals("ru", AgvnTextLanguage.of("Когда мы вышли из университета", "", null));
        assertEquals("ja", AgvnTextLanguage.of("さて、エイリーン教授の授業は面白い。", "", null));
        assertEquals("zh", AgvnTextLanguage.of("我心里还有很多其他的想法", "", null));
        assertEquals("a name in another alphabet", "ja", AgvnTextLanguage.of("Sylvie「こんにちは、元気ですか」", "", null));
        assertEquals("by the text, not by the translation chosen", "vi", AgvnTextLanguage.of("Được rồi.", "en", null));
    }

    @Test
    public void aJapaneseLineWithoutKana() {
        assertEquals("ja", AgvnTextLanguage.of("全然集中", "ja", null));
        assertEquals("the line before was", "ja", AgvnTextLanguage.of("了解", "", "ja"));
        assertEquals("the game is in Chinese now", "zh", AgvnTextLanguage.of("了解", "zh", "ja"));
    }

    /** English, Indonesian, Filipino, Spanish: the same letters, so the game's translation says which. */
    @Test
    public void theTranslationTellsTheLatinAlphabetApart() {
        assertEquals("id", AgvnTextLanguage.of("Kelas Profesor Eileen biasanya menarik.", "id", null));
        assertEquals("fr", AgvnTextLanguage.of("Elle a été à l'école là-bas.", "fr", null));
        assertEquals("en", AgvnTextLanguage.of("It's only when I hear the sounds of shuffling feet.", "", null));
        assertEquals("en", AgvnTextLanguage.of("A café, a cliché, and nothing else to say about it.", "", null));
    }

    /** A game made in Vietnamese has no translation to tell, and some of its lines have none of its own letters. */
    @Test
    public void aGameWrittenInVietnamese() {
        assertEquals("vi", AgvnTextLanguage.of("Tôi là sinh viên khoa Toán.", "", null));
        assertEquals("a short line without marks", "vi", AgvnTextLanguage.of("Hai anh em ta", "", "vi"));
        assertEquals("a long one is English", "en", AgvnTextLanguage.of("He went on to say that it was late", "", "vi"));
        assertEquals("en", AgvnTextLanguage.of("Hai anh em ta", "", "en"));
    }

    @Test
    public void aLineWithoutLettersKeepsTheVoice() {
        assertEquals("vi", AgvnTextLanguage.of("...!?", "", "vi"));
        assertEquals("id", AgvnTextLanguage.of("123", "id", null));
        assertEquals("en", AgvnTextLanguage.of("", "", null));
    }
}
