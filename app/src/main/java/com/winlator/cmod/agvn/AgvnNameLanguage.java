/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import java.nio.charset.Charset;
import java.util.BitSet;
import java.util.List;

/**
 * Korean and Traditional Chinese file names of old ZIPs. Their bytes are nearly always valid GBK too, so names in them
 * were read as rare Chinese characters. A name's bytes alone cannot tell; its language can: read in the right charset,
 * most of its characters are common ones of that language, read in a wrong one hardly any is. So these two are taken only
 * when that is plain, and every other archive keeps the charset {@link AgvnArchiveNames#charsetFor} gave it: 93 000 sets
 * of the names of 195 Japanese and Chinese games, in GBK and Shift-JIS, all did. Pure Java (JVM-testable).
 */
final class AgvnNameLanguage {
    /** The 300 characters used most in program and game texts of each language. */
    private static final BitSet KOREAN = set("이다니하을기에지를용는수로스사가시습있서해의어정제할면화은도일트전드한자앱요합리세대크인고설으성보되그게록터파중동여금음모경나문비잠상데없거야장작않디"
            + "치위허라입레블프만메선플변려들오속버실번아소업우미표된행부포신간과통것호환유연패공린저운결했임택와적더른태력안때키내타까알확주션및러네었렌추생능바개함"
            + "계청배식튼체명됨마글원두워료처됩름진직단무페휴본형릭방재조초또필분완관브돼읽액삭색영줄겠얼든너래반발못림클젝될쪽예역복캐많열잘후령같막목렉구텍애릿탭근"
            + "권케뉴코새볼각링월값접콘굴불르템최악절항집립밀백언종활송슬락토검현창며회롤받말테카째출취걸루점외법누감옵맞증셀길턴건축매등급투륨물류량움준픽았높잡텐츠"),
            TRADITIONAL = set("的用式應程在可定使選裝已這能案置設要新中動個以一你取啟存鎖請不解有和面檔電開時更入許資將字無為示允話行上對建訊下到或會過是音法目顯器遊作功正通您我機畫"
            + "前按戲文數如專料錄安本幕鍵螢其單包者次除間位項連立網變線模件輸後碼載自手擇發於試分儲名路並制小服此版人控關重視所來統錯圖語進求務果出理系需確成同執他稱"
            + "多失接嗎限相體了鈕平知量大傳景度支配生提再改部未沒空題卡回停預增內編含誤工腦記援讀即權觸色查指與方它放敗主容透向息結點些最輕板構及型類輯現影從套狀譯快"
            + "清該換必步完介之始導管號續當問送們日至片列製意態翻直須檢像想月全效供滑刪播戶運閉收看頁驗帳加被高區性繼密標移但形證整原藏地紋覽然助言撥外框何家也聯告右"),
            SIMPLIFIED = set("的用在可应您设使以一置个能件和已有不时请文此动是许式中锁允解到数为这通将定更备面行要上新示我本开码电无会话正按或图选后视音对屏作该界存下性功其接显法启"
            + "语制了改试前如游来组小机出发据像幕网器息取间你位于过信重系所入们戏属样点建项单它目手字自务问分关量进成包安服模限次变方加大内并求运输多络名人当些部看除"
            + "读需标择统查录提句同消容号转连打换权即知向果确持他空指复平板钮放访错保度体未理移相之键台与控认创情配尝工装户载地支从最吗就密失但色档快现程供默闭菜卡而"
            + "全义频类者外题续例回没击也值场停脑储条子生常态口版添直完送删状型说然操联区表始播意再编证败被告传误验收里含月纹继享还活第让符星检因导调都管及清何效身想");
    /** Fewer different common characters may be chance. */
    private static final int ENOUGH = 3;

    static {
        SIMPLIFIED.set(0x3041, 0x30FF); // kana: a Japanese archive packed in China
    }

    private AgvnNameLanguage() {}

    /** Korean's or Taiwan's charset when {@code names} plainly are in it, else {@code guess}. */
    static Charset better(List<byte[]> names, Charset guess) {
        Charset best = guess;
        double share = Math.max(0.5, 1.5 * common(names, guess, SIMPLIFIED, 0));
        Charset korean = AgvnArchiveNames.charset("windows-949", "EUC-KR"), taiwan = AgvnArchiveNames.charset("windows-950", "Big5");
        double ko = common(names, korean, KOREAN, ENOUGH), tw = common(names, taiwan, TRADITIONAL, ENOUGH);
        if (ko >= share) best = korean;
        if (tw >= share && tw > ko) best = taiwan;
        return best;
    }

    /** The share of common characters among the different ones beyond ASCII; 0 when a name is not valid or they are under {@code atLeast}. */
    private static double common(List<byte[]> names, Charset cs, BitSet language, int atLeast) {
        if (cs == null) return 0;
        BitSet seen = new BitSet();
        for (byte[] name : names) {
            String s = AgvnArchiveNames.strict(name, cs);
            if (s == null) return 0;
            for (int i = 0; i < s.length(); i++) if (s.charAt(i) > 0x7F) seen.set(s.charAt(i));
        }
        int all = seen.cardinality();
        seen.and(language);
        int hits = seen.cardinality();
        return hits < atLeast || all == 0 ? 0 : (double) hits / all;
    }

    private static BitSet set(String characters) {
        BitSet set = new BitSet();
        for (int i = 0; i < characters.length(); i++) set.set(characters.charAt(i));
        return set;
    }
}
