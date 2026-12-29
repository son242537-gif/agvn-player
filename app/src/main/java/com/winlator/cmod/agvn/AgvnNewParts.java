/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

/**
 * Newer files of the parts the app downloads ({@link AgvnParts}), ready but not offered: no phone here has run them, and
 * the release the app downloads from does not hold them yet. Each has its own switch, to be turned on once its file is
 * there and has passed the list in docs/agvn/thanh-phan-tai-khi-can.md ("Bản mới hơn, chưa bật"). The older file stays on
 * that release under its own name: the app versions already out go on downloading it.
 *
 * <p>The comment after a switch names its file: tools/agvn/dang-ban-cap-nhat.ps1 reads both, and publishes no app that
 * offers a file the release lacks. The task downloadNewParts (app/agvn-wine.gradle) fetches the files.
 */
final class AgvnNewParts {
    static final boolean PROTON10 = false; // proton-10.0-4-arm64ec-21.wcp
    static final boolean PROTON11 = false; // proton-11.0-3-arm64ec-21.wcp
    static final boolean MONO = false; // wine-mono-10.4.1-x86.tar.xz
    static final boolean FEX = false; // FEXCore-2611-gn-14.wcp

    /**
     * Proton 10.0-4, build 21 (22/12/2026) from the maker of build 9. By its notes, since then a game runs in the language
     * it is given (LC_ALL, {@link AgvnWine10#ignoresLanguage}), more WMV and WMA movies play, and a save encrypted without
     * an IV opens.
     */
    static final AgvnParts.Part PROTON10_21 = new AgvnParts.Part("Proton 10 (21)", "agvn/proton-10.0-4-arm64ec-21.wcp",
            94_825_553L, "686a46f1134e113ffd7a1c3fe9927e09297a819ba555065f22ef105708ba5a6d", false);
    /**
     * Proton 11.0-3, build 21 (22/12/2026) from the maker of build 18: by its notes, about 290 MB less once unpacked, and
     * the same save opens.
     */
    static final AgvnParts.Part PROTON11_21 = new AgvnParts.Part("Proton 11 (21)", "agvn/proton-11.0-3-arm64ec-21.wcp",
            101_776_046L, "8100c42d418667a03b95887b3a79b05bc11420e8f0256f5e8fb37c4e30078041", false);
    /** Wine Mono as Proton 10 and 11 ask for it, whichever build; unpacked into each of them, so kept like the older one. */
    static final AgvnParts.Part MONO_10_4_1 = new AgvnParts.Part("Wine Mono 10.4.1", "agvn/wine-mono-10.4.1-x86.tar.xz",
            39_590_692L, "a16606ef0724202e6a6848ece6e0cbba64d11e2f11aefe744af1d93c6d9f99bb", true);
    /** FEX 2611.1 with GameNative's patches, a choice beside the FEX 2601 in the APK ({@link AgvnFexNew}). */
    static final AgvnParts.Part FEXCORE_2611 = new AgvnParts.Part("FEX 2611", "agvn/FEXCore-2611-gn-14.wcp",
            1_829_000L, "6d33d7e10379b8a7b7d19b96e760a4a566a936b69036ca274563457bb172ac38", false);

    private AgvnNewParts() {}
}
