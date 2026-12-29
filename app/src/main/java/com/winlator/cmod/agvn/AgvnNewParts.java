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

    /**
     * Proton 10.0-4, build 21 (22/12/2026) from the maker of build 9. By its notes, since then a game runs in the language
     * it is given (LC_ALL, {@link AgvnWine10#ignoresLanguage}), more WMV and WMA movies play, and a save encrypted without
     * an IV opens.
     */
    static final AgvnParts.Part PROTON10_21 = new AgvnParts.Part("Proton 10 (21)", "agvn/proton-10.0-4-arm64ec-21.wcp",
            94_825_553L, "686a46f1134e113ffd7a1c3fe9927e09297a819ba555065f22ef105708ba5a6d", false);

    private AgvnNewParts() {}
}
