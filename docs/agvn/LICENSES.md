# Giấy phép của AGVN Player

Anh Sơn quyết định ngày 02/10/2026: app phát hành theo **GNU GPL phiên bản 3 hoặc mới hơn** (GPL-3.0-or-later).

## Tóm tắt

- **Cả app (file APK) và kho mã này:** GNU GPL 3 hoặc mới hơn.
  - Toàn văn ở [`COPYING`](../../COPYING).
  - Trong app: Giới thiệu → Giấy phép mã nguồn mở, cuối trang (`app/src/main/assets/agvn/gpl-3.0.txt`). Màn Giới thiệu
    ghi luôn địa chỉ mã nguồn.
- **Mã gốc của Winlator/Ludashi và mã AGVN viết thêm:** giấy phép MIT ([`LICENSE`](../../LICENSE)). MIT cho phép đưa vào
  app GPL.
  - Giữ nguyên dòng bản quyền của BrunoSX và StevenMXZ.
  - File AGVN mới ghi `Copyright (c) 2026 agvn.io — MIT License`.
- **Thành phần bên thứ ba** giữ giấy phép riêng, danh sách ở `app/src/main/assets/agvn/licenses.html`. Ví dụ:
  - Wine, Proton, VKD3D, PulseAudio: LGPL 2.1.
  - Proton 9.0 arm64ec (Wine chính): LGPL 2.1. Sau bản 0.1.148 app sửa hai chỗ của nó, trên máy, lúc mở game:
    - `win32u.so` (`AgvnWinePointer`): 25 lệnh trong `process_mouse_message`, làm như commit "win32u: Better handle
      flags for mouse in pointer messages." của Paul Gofman (Wine `b94237cd3486`,
      https://github.com/ValveSoftware/wine `a08e3a242e6c`).
    - `winex11.so` (`AgvnWineClip`): 13 lệnh trong `X11DRV_ClipCursor`, mã của AGVN.
  - Proton 10.0-4 arm64ec (Wine thứ hai, cho game có phim WMV3 mà Proton 9 không phát được): LGPL 2.1.
    App giữ nguyên gói `proton-10.0-4-arm64ec.wcp` của bản phát hành `build-bionic-layers-20260930-v9` tại
    https://github.com/The412Banner/proton-wine (SHA-256 ghim trong `scripts/agvn/pins.txt`); mã nguồn đúng bản này là
    nhánh `proton_10.0` của kho đó, dựng từ Proton 10 của Valve (https://github.com/ValveSoftware/wine). Trên máy, lúc
    mở game, app sửa 13 lệnh trong `X11DRV_ClipCursor` của `winex11.so` như ở Proton 9 (`AgvnWineClip`). Bản dựng 21 của
    cùng kho (`build-bionic-layers-20261222-v21`, commit 472879871) đã chuẩn bị, chưa bật
    ([`thanh-phan-tai-khi-can.md`](./thanh-phan-tai-khi-can.md)).
  - Proton 11.0-3 arm64ec (Wine thứ ba, từ 02/12/2026, cho game mà Proton 10 vẫn không phát được phim hay nhạc):
    LGPL 2.1. Không nằm trong APK: app tải khi game cần, từ bản phát hành `thanh-phan-1` của kho này, nơi anh Sơn đặt
    nguyên gói `proton-11.0-3-arm64ec.wcp` của bản phát hành `build-bionic-layers-20261124-v18` tại
    https://github.com/The412Banner/proton-wine (SHA-256 ghim trong `scripts/agvn/pins.txt`). Mã nguồn đúng bản này
    là nhánh `proton_11.0-3` của kho đó, dựng từ Proton 11 của Valve. Xem [`proton-11.md`](./proton-11.md). Bản dựng 21
    (`build-bionic-layers-20261222-v21`, commit b89448be0) đã chuẩn bị, chưa bật.
  - Wine Mono 9.3.1 (bộ chạy .NET cho Wine, chỉ giải nén cho game cần .NET): nhiều giấy phép, theo `COPYING` của nó.
    Phần Mono là MIT X11 hoặc LGPL; FNA là MS-PL và MIT; FAudio, SDL2 và các thư viện đi kèm FNA là zlib; WinForms và
    WPF là MIT; SharpZipLib là GPL có ngoại lệ. Wine Mono chạy riêng trong Wine, không liên kết vào app. App giữ
    nguyên file phát hành gốc `wine-mono-9.3.1-x86.tar.xz`. Mã nguồn đúng bản này là `wine-mono-9.3.1-src.tar.xz`
    trên trang phát hành https://github.com/wine-mono/wine-mono/releases/tag/wine-mono-9.3.1; kho mã:
    https://gitlab.winehq.org/mono/wine-mono. Bản 10.4.1 cho Proton 10 và 11 đã chuẩn bị, chưa bật: cùng nơi phát hành, thẻ
    `wine-mono-10.4.1`, mã nguồn `wine-mono-10.4.1-src.tar.xz`.
  - Phông DejaVu (có trong imagefs): giấy phép Bitstream Vera, phần DejaVu là public domain. Từ bản 0.1.40 app tạo
    trên máy bản đổi tên "Tahoma" và "Segoe UI" của DejaVu Sans cho chữ DirectWrite (`AgvnDwriteFonts`). Giấy phép cho
    sửa phông khi tên mới không chứa "Bitstream" hay "Vera"; dòng bản quyền và nguyên văn giấy phép trong phông được
    giữ. Mã nguồn: https://github.com/dejavu-fonts/dejavu-fonts.
  - Termux:X11, termux-packages, patchelf: GPL 3.
  - GameNative (https://github.com/utkarshdalal/GameNative, GPL 3, từ 15/12/2026): **một tệp** của app,
    `app/src/main/assets/agvn/html-rmmv-gfx.js`, được sửa từ `app/src/main/assets/html5/shims/packs/rmmv.js` của họ
    (commit 4129f19, 14/12/2026): shader bản đồ MV/MZ dựng highp, blur cường độ 0 một lượt, băng lỗi không nhận chạm.
    Tệp đó mang giấy phép GPL 3 (không phải MIT như các tệp AGVN khác), ghi công ở đầu tệp và ở màn giấy phép trong
    app. Các thứ khác học từ GameNative (`html-audio-compat.js`, `html-music.js`, `AgvnHtmlFiles.decode`, thứ tự bộ giải mã WMA ở
    `AgvnWine10.WMA_RANKS`) là viết lại, vẫn MIT.
  - Winlator-Ludashi (https://github.com/StevenMXZ/Winlator-Ludashi, GPL 3 từ 11/11/2026; phần app dùng làm gốc là bản
    trước ngày đó, MIT): các đoạn lấy **sau** ngày đó giữ GPL 3, tên commit ghi ở chú thích cạnh mã:
    - `387e33c4` (24/12/2026): cò L2/R2 của tay cầm gửi bằng phím (`ExternalController`), bộ đệm của `FakeInputWriter`.
    - `88d28ea` (13/12/2026): xin giữ chuột ngoài lại khi máy từ chối lần đầu (`AgvnMouseHold`, cả tệp theo GPL 3).
  - proot: GPL 2.
  - Bộ giải texture BCn của app (`libagvnbcn.so`, `app/src/main/cpp/agvn/bcn`): mã AGVN (MIT), viết theo ý của
    leegao/bcn_layer (https://github.com/leegao/bcn_layer, commit `68b7292f`): MIT, Copyright (c) 2025 Pipetto-crypto,
    bộ nén ASTC Copyright (c) 2026 Lee Gao. Hai bảng chia khối của BC6H và BC7 (`subsets.glsl`) lấy từ bộ giải của Granite
    trong kho đó: MIT, Copyright (c) 2020-2024 Hans-Kristian Arntzen.
  - Lớp chép hình của phim (`libagvnmovie.so`, `app/src/main/cpp/agvn/movie`): mã AGVN (MIT).
  - DXVK, D8VK, dxwrapper: zlib. DXVK-Sarek (phần tải thêm, `github.com/pythonlover02/DXVK-Sarek`): zlib. Với game
    Unreal phát phim bằng Electra, app đổi vài byte trong bản `d3d11.dll` của DXVK ở container (`AgvnDxvkKeyedMutex`).
  - Box64, FEX, Mesa, cnc-ddraw: MIT.
    - FEX 2611 đã chuẩn bị, chưa bật ([`thanh-phan-tai-khi-can.md`](./thanh-phan-tai-khi-can.md)): gói `gn-14` của
      https://github.com/GameNative/FEX, giữ nguyên tệp. Mã nguồn: FEX-2611.1 của https://github.com/FEX-Emu/FEX cùng
      các bản vá ở nhánh `gamenative` của kho đó (commit `a893e7fe`).
    - Turnip 26.3.4 đã chuẩn bị, chưa đăng ([`hieu-nang-moi-may.md`](./hieu-nang-moi-may.md), "Driver đồ họa tải thêm"): Mesa của
      https://gitlab.freedesktop.org/mesa/mesa cùng năm commit của nhánh chính ghi trong `scripts/agvn/turnip/sources.lock`,
      MIT; gói có tệp `NOTICE.txt`. OpenGL freedreno đi kèm (nếu dựng) thêm phần KGSL của Lucas Fryzek, lấy từ
      https://github.com/lfdevs/mesa-for-android-container (commit `6fb40f7c`), MIT như Mesa.
    - PanVK cho Mali đã chuẩn bị, chưa đăng: https://github.com/JimVulkan/mali-panvk bản 1.7.0, MIT; gói giữ `NOTICE.txt` của
      dự án. Số 1.34 của driver trong nhân lấy từ ghi chú của https://github.com/zenithblue-oss/panvk-kbase-android (không lấy mã).
    - RADV cho Xclipse đã chuẩn bị, chưa đăng: https://github.com/JimVulkan/radv-xclipse bản 1.9.5, MIT; gói giữ `NOTICE.txt`.
  - libadrenotools và liblinkernsbypass: BSD-2-Clause. Bản vá cho Android 17 (trong `app/src/main/cpp/agvn/adrenotools.cmake`)
    là của Henrik Rydgård: https://github.com/bylaws/liblinkernsbypass/pull/6 (commit `6b345182`) và
    https://github.com/hrydgard/libadrenotools (commit `8e71ddf1`), cùng giấy phép.
  - Ren'Py 8.5.3 ("Chạy nhẹ" cho game Ren'Py): MIT. `librenpython.so` của Ren'Py chứa thêm Python (PSF), SDL2 (zlib),
    pyjnius (MIT), FFmpeg và FriBiDi (LGPL 2.1), OpenSSL (Apache 2.0) cùng các thư viện khác. Danh sách đủ nằm trong
    `LICENSE.txt` của Ren'Py; app hiện nguyên văn file này ở cuối màn giấy phép. Mã nguồn:
    https://github.com/renpy/renpy và https://github.com/renpy/renpy-build.
  - Ren'Py 7.8.7 ("Chạy nhẹ" cho game Ren'Py 6 và 7, từ 02/12/2026): MIT, cùng nguồn và cùng bộ thư viện như trên, với
    Python 2.7.18 (PSF). `librenpython7.so` là tệp `librenpython.so` trong gói RAPT 7.8.7 chính thức, chỉ đổi tên tệp.
    `LICENSE.txt` của bản 7.8.7 cũng được hiện nguyên văn ở màn giấy phép, dưới dòng "Ren'Py 7.8.7 (Python 2.7)".
  - Ren'Py 8.6.2 (phần tải khi cần, cho game làm bằng Ren'Py 8.6; chưa phát hành): MIT, cùng nguồn và cùng bộ thư viện như
    8.5.3, với SDL3 (zlib) thay SDL2. `librenpython.so` lấy trong gói RAPT 8.6.2 chính thức, **có sửa**: tên gói của năm
    lớp Java SDL ghi trong đó, `org/libsdl/app` thành `org/libsd3/app`; mã Java SDL3 trong RAPT đổi tên gói theo
    (`app/agvn-renpy86.gradle`). `LICENSE.txt` của bản này nằm trong phần tải, và hiện ở màn giấy phép khi đã tải.
  - Godot Engine 4.7.2 ("Chạy nhẹ" cho game Godot 4): MIT. Phần Java là thư viện Android của chính Godot
    (`org.godotengine:godot`); `libgodot_android.so` được AGVN dựng lại từ mã nguồn chính thức (`disable_path_overrides=no`,
    thêm các bản vá trong `scripts/agvn/godot/patches`) và chứa thêm FreeType, HarfBuzz, ICU, mbedTLS, Swappy (Apache 2.0)
    cùng các thư viện khác. Giấy phép đầy đủ: `app/src/main/assets/agvn/godot-license.txt` (LICENSE.txt và COPYRIGHT.txt của
    Godot, giấy phép của Swappy), tạo bởi `scripts/agvn/godot/build-godot.sh`. Mã nguồn: https://github.com/godotengine/godot;
    bản vá và script dựng: `scripts/agvn/godot`.
    Godot 4.8 cho game chỉ bản đó đọc được (phần tải khi người chơi bấm, **chưa phát hành**) cũng dựng như vậy, có cả Spine; giấy phép
    nằm trong zip.
  - Spine Runtimes 4.2 (spine-cpp và spine-godot, dựng vào `libgodot_android.so` từ bản 0.1.31): **không phải mã nguồn
    mở**, giấy phép Spine Runtimes License Agreement của Esoteric Software. Phát hành cho người chơi không có giấy phép
    Spine thì AGVN phải có giấy phép Spine từ lúc đưa Spine vào (Section 2 của Spine Editor License Agreement). Phần này
    không theo GPL. Nguyên văn giấy phép nằm cuối `godot-license.txt`. Mã nguồn:
    https://github.com/EsotericSoftware/spine-runtimes (commit ghim trong `scripts/agvn/godot/sources.lock`), bản vá cho
    Godot 4.7: `scripts/agvn/godot/spine-patches`.
  - mkxp-z ("Chạy nhẹ" cho game RPG Maker XP/VX/VX Ace): GPL 3 hoặc mới hơn (dựng kèm shader GPLv3). `libmkxp-z.so`
    chứa thêm Ruby (Ruby License / BSD-2-Clause), SDL2, SDL_image, SDL_sound, SDL_ttf, PhysFS (zlib), OpenAL Soft và
    FluidSynth (LGPL 2.1), FreeType (FTL), pixman, fmt, libffi, libyaml (MIT), libogg/vorbis/theora, libjxl (BSD) cùng
    các thư viện khác. Danh sách và giấy phép đầy đủ: `app/src/main/assets/agvn/mkxp-z-license.txt`, tạo bởi
    `scripts/agvn/mkxp-z/licenses.sh`. Mã nguồn: https://github.com/mkxp-z/mkxp-z; bản vá và script dựng cho Android:
    `scripts/agvn/mkxp-z`.
  - Bản thay cho các DLL xử lý ảnh của script RPG Maker (`assets/agvn/mkxp-z/agvn_images.rb`, `agvn_images_tktk.rb`,
    `agvn_images_trgssx.rb`, từ 29/12/2026): **GPL 2 hoặc mới hơn**, không phải MIT. Viết lại bằng Ruby theo cách tính của
    mkxp-z cho PS Vita (https://github.com/Asukate/mkxp-z-vita, `binding/bitmap-dll.cpp` và
    `src/util/bitmap-dll-ops.h`, bản ngày 16/12/2026; của Asukate và các tác giả mkxp-z). Ghi công ở đầu tệp.
  - Ruby 1.9.3-p551 và Ruby 1.8.7-p374 (trong `libmkxp-z-19.so` và `libmkxp-z-18.so`, từ 02/12/2026: cùng mkxp-z và
    cùng các thư viện của `libmkxp-z.so`, với Ruby của đời RPG Maker cũ, cho game có script không chạy được trên Ruby
    3.1). Ruby 1.9.3: Ruby License hoặc BSD-2-Clause. Ruby 1.8.7: Ruby License hoặc GPL 2; app dùng theo Ruby License,
    riêng `regex.c` bên trong là LGPL 2.1. Bản dùng là bản phát hành chính thức ở cache.ruby-lang.org kèm bản vá của
    AGVN (công khai trong `scripts/agvn/mkxp-z/old-ruby`, đúng điều kiện "sửa thì phải công bố" của Ruby License).
    Nguyên văn giấy phép: `app/src/main/assets/agvn/mkxp-z-ruby-1.9-license.txt` và `mkxp-z-ruby-1.8-license.txt`.
  - EasyRPG Player 0.8.2 ("Chạy nhẹ" cho game RPG Maker 2000/2003, từ 02/12/2026): GPL 3 hoặc mới hơn.
    `libeasyrpg.so` còn chứa liblcf (MIT), ICU (Unicode License V3), SDL (zlib), pixman, libpng, FreeType, {fmt},
    libogg và libvorbis (BSD), mpg123 và FluidLite (LGPL 2.1), bộ đổi tần số của speexdsp (BSD), inih (BSD). Danh sách
    và giấy phép đầy đủ: `app/src/main/assets/agvn/easyrpg-license.txt`, tạo bởi `scripts/agvn/easyrpg/licenses.sh`.
    Mã nguồn: https://github.com/EasyRPG/Player; bản vá và script dựng cho Android: `scripts/agvn/easyrpg`.
  - Hai file của Ruby 3.1.3 cho `String#unicode_normalize` (`assets/agvn/mkxp-z/ruby/unicode_normalize/normalize.rb` và
    `tables.rb`, từ bản 0.1.53): giấy phép Ruby, như Ruby trong `libmkxp-z.so`; nguyên văn giấy phép có trong
    `mkxp-z-license.txt`. Xem `scripts/agvn/mkxp-z/README.md`.
  - Material Icons của Google (Copyright The Android Open Source Project, Apache 2.0): 54 biểu tượng, đường vẽ chép
    nguyên từ `androidx.compose.material:material-icons-extended` 1.7.8 vào
    `app/src/main/java/androidx/compose/material/icons` (cả thư viện có 11.400 lớp, app không cần).
  - Zip4j 2.11.5 (`net.lingala.zip4j:zip4j`, cho "Thêm từ tệp nén": đọc ZIP có mật khẩu và ZIP chia nhiều phần):
    Apache 2.0. Tệp 7z do Apache Commons Compress 1.28.0 đọc (Apache 2.0; kéo theo Commons IO 2.20.0, Commons
    Lang 3.18.0, Commons Codec 1.19.0, cùng giấy phép), nhờ XZ for Java 1.10 (0BSD).
    Mã nguồn: https://github.com/srikanth-lingala/zip4j.
  - 7-Zip 26.06 (chương trình dòng lệnh `7zz`, cho "Thêm từ tệp nén": RAR/RAR5, TAR và `.tar.gz/.xz/.zst`, ZIP nén
    Deflate64/LZMA/zstd, 7z nén PPMd/BCJ2): Copyright (C) 1999-2026 Igor Pavlov, **GNU LGPL 2.1 hoặc mới hơn**; riêng
    `CPP/7zip/Compress/Rar*` theo "GNU LGPL" kèm **"unRAR license restriction"**; `LzfseDecoder.cpp` và `C/ZstdDec.c`
    theo BSD 3-clause, `C/Xxh64.c` theo BSD 2-clause. **Anh Sơn đã đồng ý đưa vào app ngày 20/11/2026.**
    - Điều kiện unRAR, nguyên văn `DOC/License.txt` của mã nguồn: "The decompression engine for RAR archives was
      developed using source code of unRAR program. All copyrights to original unRAR code are owned by Alexander
      Roshal. The license for original unRAR code has the following restriction: The unRAR sources cannot be used to
      re-create the RAR compression algorithm, which is proprietary. Distribution of modified unRAR sources in separate
      form or as a part of other software is permitted, provided that it is clearly stated in the documentation and
      source comments that the code may not be used to develop a RAR (WinRAR) compatible archiver."
    - `DOC/unRarLicense.txt`, điều 2: "The unRAR sources may be used in any software to handle RAR archives without
      limitations free of charge, but cannot be used to re-create the RAR compression algorithm, which is proprietary."
      Điều 3: "The unRAR utility may be freely distributed. No person or company may charge a fee for the distribution
      of unRAR without written permission from the copyright holder."
    - Nghĩa là: app chỉ **giải nén** RAR; không ai được dùng mã này để viết lại thuật toán nén RAR hay làm chương
      trình nén tương thích RAR (WinRAR). Điều kiện này không có trong GPL, nên 7-Zip **không dựng vào mã của
      app**: nó đi kèm như một **chương trình chạy riêng, nguyên bản không sửa** (`libagvn7zz.so` trong
      `jniLibs/arm64-v8a`, app chạy nó thành tiến trình riêng và chỉ đọc kết quả in ra), giống proot ở mục "Chương
      trình chạy riêng" bên dưới. App không tạo tệp RAR.
    - Dựng bằng `scripts/agvn/7zip/build-7zz.sh` từ `7z2606-src.tar.xz` (SHA-256 ghi ở `sevenzip_src_sha256` trong
      `scripts/agvn/pins.txt`), không có bản vá. Mã nguồn: https://github.com/ip7z/7zip/releases/tag/26.06 (bản gốc:
      https://www.7-zip.org). Nguyên văn `DOC/License.txt`, `DOC/unRarLicense.txt` và GNU LGPL 2.1 (`DOC/copying.txt`):
      `app/src/main/assets/agvn/7zip-license.txt`, app hiện ở cuối màn giấy phép.

## Vì sao chuyển sang GPL

- App đã chứa mã của Termux:X11 (GPL 3).
- Engine riêng mkxp-z (RPG Maker XP/VX/VX Ace, GPL) là thư viện app nạp vào tiến trình của mình (`:rgss`), nên cả app
  phải theo GPL. Xem [`engine-rieng.md`](./engine-rieng.md). EasyRPG Player (RPG Maker 2000/2003, GPL 3 hoặc mới hơn,
  tiến trình `:easyrpg`) cũng vậy.

## Nghĩa là gì

- **Cho người chơi:** không đổi gì. App vẫn miễn phí.
- **Mã nguồn kèm mỗi bản:** mỗi bản phát hành phải có mã nguồn tương ứng.
  - Thẻ `v0.1.x` trên GitHub là mã của đúng APK đó: script `tools/agvn/dang-ban-cap-nhat.ps1` tạo release từ đúng
    commit đã dựng, và GitHub tự kèm "Source code".
  - Không được xoá hay ẩn kho mã.
- **Người khác dùng mã:** ai cũng được sao chép, sửa và phát hành lại app, miễn là giữ GPL và công khai mã của họ.
- **Khoá ký:** vẫn giữ riêng trên máy anh Sơn. GPL 3 chỉ bắt đưa thông tin cài đặt khi phần mềm được bán kèm thiết
  bị, không áp dụng cho app tải về riêng.

## Khi lấy thêm mã của người khác

- **Được dùng:** chỉ mã có giấy phép tương thích GPL 3, gồm MIT, BSD, zlib, Apache 2.0, LGPL, "GPL 2 hoặc mới hơn"
  và GPL 3.
- **Chương trình chạy riêng** (ví dụ proot, 7-Zip) chỉ đi kèm app, không ảnh hưởng giấy phép của app.
- **Không dùng:**
  - Mã đóng, ví dụ JoiPlay và MTool. Xem cách họ làm, phiên bản và cấu hình họ dùng thì được
    (`hoc-tu-app-khac.md`); chép mã, script hay tệp chạy của họ thì không.
  - Mã có giấy phép cấm sửa hoặc cấm thương mại.
- **Bộ nhạc cụ MIDI `wt_210k_G.sf2`** (SONiVOX EAS GM Wavetable, Copyright 1993 Sonic Network, Inc.): Creative Commons
  Attribution 3.0, nguyên văn ở `app/src/main/assets/soundfonts/wt_210k_G_LICENSE.txt`. Winlator đã gói sẵn tệp này.
  CC BY cho phép chuyển thể, miễn ghi công: AGVN chuyển nó sang DLS trên máy (`docs/agvn/nhac-midi.md`), và ghi công ở
  màn giấy phép cùng trong chính tệp DLS (mục `ICOP`).
- **Bộ nhạc cụ MIDI GeneralUser GS 2.0.3** (S. Christian Collins, https://schristiancollins.com/generaluser; phần tải khi
  người chơi bấm, **chưa phát hành**): giấy phép riêng của tác giả, `documentation/LICENSE.txt` trong
  https://github.com/mrbumpy409/GeneralUser-GS. Xem ngày 29/12/2026:
  - Dùng tự do để làm nhạc, kể cả bán; được đưa vào phần mềm và được sửa. Trang web khác thì dẫn tới trang của tác giả hoặc
    tự giữ một bản, không trỏ thẳng vào tệp tải của tác giả. App tải từ Releases của kho này nên đúng điều này.
  - Tác giả nói rõ mình **không chắc chắn 100% nguồn của mọi mẫu âm**. Một phần tự thu, phần còn lại lấy từ các bộ SoundFont
    cho tải miễn phí trên mạng; theo tác giả thì không có mẫu nào từ SoundFont hay đĩa mẫu bán ra, và từ năm 2000 chưa ai
    khiếu nại. Ai thấy mẫu có bản quyền thì báo để tác giả thay.
  - Vì vậy có thể phải gỡ sau này. Gỡ: xóa tệp trên Releases và đưa `AgvnMidiSound.PART` về dung lượng 0; game dùng lại
    `wt_210k_G.sf2`.
- **Ruffle 0.8.0**, trình phát Flash (https://ruffle.rs, https://github.com/ruffle-rs/ruffle; phần tải khi người chơi bấm,
  **chưa phát hành**): MIT hoặc Apache 2.0, tùy chọn; đi được cùng app GPL 3. App dùng nguyên gói web của dự án, không
  lấy dòng mã nào vào APK. `LICENSE.md` của bản 0.8.0 ghi các thư viện bên trong: phần lớn MIT, Apache 2.0, BSD; `wgpu` và
  `symphonia` là MPL 2.0. Khi tải gói về phải xem trong zip có kèm giấy phép không; thiếu thì đưa thêm vào màn giấy phép.
- **wolf-web 0.9.5**, engine WOLF RPG (https://github.com/retrom-project/wolf-web; phần tải khi người chơi bấm, **chưa phát hành**):
  MPL 2.0, đi được cùng app GPL 3. Zip của app giữ nguyên các tệp dựng sẵn, `LICENSE`, `THIRD-PARTY-NOTICES.md` và mã nguồn
  (`wolf-source.tar.gz`) của dự án. Trong đó có phông Noto Sans CJK SC (OFL 1.1, kèm `FONT-OFL.txt`). Bộ tiếng TimGM6mb (GPL 2.0) của gói
  gốc bị bỏ ra: app dùng bộ tiếng của mình.
- **OnscripterYuri 0.7.7beta**, engine NScripter (https://github.com/YuriSizuku/OnscripterYuri; phần tải khi người chơi bấm, **chưa phát
  hành**): đầu các tệp mã ghi "GPL 2 hoặc mới hơn", đi được cùng app GPL 3. Thư viện còn có SDL, SDL_image, SDL_ttf, SDL_mixer (zlib),
  FreeType (FTL), libjpeg-turbo (IJG, BSD), bzip2, Lua (MIT). `scripts/agvn/onscripter` giữ nguồn ghim và ghi `LICENSE.txt` vào zip.
- **Xét từng món** (quyết định của anh Sơn, 01/12/2026): thư viện hoặc dữ liệu có bản quyền riêng nhưng nhà làm cho
  phát lại miễn phí, ví dụ Live2D Cubism Core và gói RTP của RPG Maker.
  - Trước khi gói vào APK hay cho app tải về, đọc giấy phép của món đó và ghi vào tệp này: tên, phiên bản, nguồn chính
    thức, điều khoản cho phép, và cách nó đi cùng app GPL 3 (tiến trình riêng hay cùng tiến trình).
  - Chưa ghi ở đây thì chưa dùng. Đã xét: gói RTP của RPG Maker (dùng được, dưới đây); Live2D Cubism Core (**chưa
    dùng được**, dưới đây).
- **Live2D Cubism Core** (xét ngày 03/12/2026, mục C5 của [`hoc-tu-app-khac.md`](./hoc-tu-app-khac.md)): **chưa
  dùng được. Không gói vào APK, không cho app tải về, cho tới khi Live2D đồng ý bằng văn bản.**
  - **Món gì:** thư viện đóng `libLive2DCubismCore.so` trong bộ "Cubism SDK for Native" của Live2D Inc. Game Ren'Py
    có Live2D cần nó để chạy bằng "Chạy nhẹ".
  - **Đã đọc:** "Live2D Proprietary Software License Agreement" bản 2.1, sửa ngày 03/02/2025
    (`https://www.live2d.com/eula/live2d-proprietary-software-license-agreement_en.html`), và trang tóm tắt
    `https://www.live2d.com/en/sdk/license/`.
  - **Điều khoản chặn:**
    1. Điều 1.5 gọi là "Expandable Application" mọi sản phẩm "uses and generates any indefinite number of models by
       adding or combining files or data", hoặc "containing multiple or other works in one title, or accessible to
       such works through one title (e.g. collection of relevant works or portal)". AGVN Player đúng là loại này: nó
       mở mô hình của bất kỳ game nào người chơi thêm vào, và nhiều game qua một app.
    2. Điều 2.1: muốn phát hành Expandable Application thì phải nộp đơn trước, được Live2D duyệt, rồi ký một hợp đồng
       phát hành riêng. Live2D có toàn quyền từ chối.
    3. Điều 2.2 miễn hợp đồng và phí cho cá nhân, doanh nghiệp doanh thu dưới 10 triệu yên, nhưng trang giấy phép ghi
       rõ "(except Expandable Application)". **App không lợi nhuận cũng không được miễn.**
    4. Điều 6.2 cấm phát lại hay gói kèm ngoài những gì giấy phép cho. Điều 5.3.2 cấm phát phần mã được-phát-lại theo
       cách khiến một giấy phép kiểu mã nguồn mở áp lên nó; APK của mình là GPL 3.
    5. Điều 6.8 cấm dùng cho tác phẩm phạm luật, nêu đích danh tội phát tán văn hoá phẩm khiêu dâm theo luật hình sự
       Nhật. Live2D có thể viện điều này khi xét đơn của một app chạy game người lớn.
  - **Nếu cứ gói:** Live2D có quyền yêu cầu GitHub gỡ bản phát hành. Releases của kho này là nơi mọi máy lấy bản cập
    nhật, nên một lần gỡ ảnh hưởng mọi người chơi.
  - **Các đường còn lại:**
    1. Anh Sơn nộp đơn "Expandable Applications" cho Live2D (biểu mẫu ở trang giấy phép trên). Được duyệt và ký thì
       làm C5 theo điều kiện họ đưa.
    2. Giữ như bây giờ: game Ren'Py có Live2D chạy bằng Windows. Bản Windows của game có sẵn
       `Live2DCubismCore.dll` do chính nhà làm game phát hành (`engine-rieng.md`, mục "Game Ren'Py có Live2D").
    3. Để người chơi tự tải SDK từ trang Live2D rồi app lấy thư viện ra (kiểu RTP): **không nên.** Giấy phép cấp cho
       người làm tác phẩm, không cấp cho người chơi, và app vẫn là Expandable Application do mình phát hành.
  - **Không dính tới điều này:** game MV/MZ có Live2D tự mang `live2dcubismcore.min.js` trong thư mục game, do nhà
    làm game phát hành. App chỉ chạy tệp của game, không kèm gì của Live2D.
  - Đây là cách đọc của em, không phải ý kiến của Live2D hay của luật sư.
- **Gói RTP của RPG Maker 2000 và 2003** (xét ngày 03/12/2026): cùng hãng, cùng nguồn, cùng điều khoản với ba gói
  dưới đây, và app làm đúng những việc ghi ở đó. Khác một chỗ: trang của hãng không hiện giấy phép cho hai gói này,
  nên app lấy nguyên văn giấy phép ở trang đầu của chính bộ cài ("RPG MAKER 2000 Runtime Package - End User License
  Agreement (July 7th, 2015)", bản 2003 ngày 20/04/2015) và hiện nó trước khi tải. SHA-256: `rtp_2000_sha256`,
  `rtp_2003_sha256` trong `scripts/agvn/pins.txt`.
- **Gói RTP của RPG Maker XP, VX, VX Ace** (xét ngày 02/12/2026, [`tai-rtp-rpg-maker.md`](./tai-rtp-rpg-maker.md)):
  - **Món gì:** bộ hình, nhạc và phông dùng chung của game RPG Maker. Bản XP 1.04, VX 1.02, VX Ace 1.00, bản tiếng
    Anh. Giấy phép ghi chủ bản quyền là ENTERBRAIN, INC.
  - **Nguồn chính thức:** `https://www.rpgmakerweb.com/run-time-package`, tệp ở `https://assets.rpgmakerweb.com/`.
    SHA-256 của ba tệp ghi trong `scripts/agvn/pins.txt` (`rtp_xp_sha256`, `rtp_vx_sha256`, `rtp_ace_sha256`).
  - **Giấy phép cho gì:** dùng miễn phí, "only for the purpose to play the game created and distributed by RPG MAKER
    … users".
  - **Giấy phép cấm gì:** "shall not reverse engineer, de-compile, or disassemble the RTP SOFTWARE", và "shall not
    sell, distribute, assign, lease, sublicense, encumber, or otherwise transfer the RTP SOFTWARE and/or its data"
    khi chưa có văn bản đồng ý của hãng.
  - **App làm gì cho khớp:**
    - Không gói RTP vào APK, không đặt RTP ở Releases hay máy chủ nào của AGVN. Mỗi máy tự tải từ trang của hãng.
    - Trước khi tải, app hiện nguyên văn giấy phép của hãng (lưu ở `app/src/main/assets/agvn/rtp/*-license.txt`, có
      ghi nguồn và ngày đọc). Người chơi bấm "Đồng ý và tải" thì mới tải. Người đồng ý giấy phép là người chơi.
    - RTP chỉ dùng để chơi game RPG Maker trên máy đó.
    - App không chạy và không dịch ngược bộ cài. Nó lấy các tệp dữ liệu (hình, nhạc, phông) ra khỏi bộ cài như một
      chương trình giải nén. Thư viện `RGSS*.dll` của hãng nằm trong bộ cài thì app không lấy ra.
  - **Điểm cần anh Sơn biết:** giấy phép viết cho việc cài bằng bộ cài của hãng trên Windows. Việc app tự lấy tệp ra
    khỏi bộ cài không bị điều khoản nào cấm theo cách em đọc (giải nén không phải dịch ngược), nhưng đó là cách đọc
    của em, không phải ý kiến của hãng hay của luật sư. Nếu hãng yêu cầu thì gỡ tính năng này là một commit, và
    không có dữ liệu nào của hãng nằm trong kho mã hay APK.
  - **Đi cùng app GPL 3 thế nào:** RTP là dữ liệu của game, nằm ở bộ nhớ chung của máy (`AGVN-Player/RTP`), không
    thuộc APK và không liên kết với mã của app.
- **Kirikiroid2Yuri, engine KiriKiri cho Android** (quyết định của anh Sơn, 02/12/2026; mục B5 của
  [`hoc-tu-app-khac.md`](./hoc-tu-app-khac.md)). **Dựng từ mã nguồn và đã vào app (02/12/2026)** dưới dạng một cách chạy người chơi tự
  chọn; trạng thái ở [`kirikiri.md`](./kirikiri.md), nguồn và giấy phép từng thư viện ở
  `scripts/agvn/kirikiri/README.md`, nguyên văn các giấy phép ở `assets/agvn/krkr2-license.txt` (màn "Giấy phép mã
  nguồn mở").
  - **Món gì:** `YuriSizuku/Kirikiroid2Yuri`, bản nối dài của `zeas2/Kirikiroid2`. Mã nguồn công khai trên GitHub.
  - **Giấy phép ghi trong kho:** engine theo giấy phép Kirikiri Z (kiểu BSD 3 điều khoản); phần phát phim lấy từ Kodi
    (GPL 2 hoặc mới hơn). Cả hai đi được cùng app GPL 3.
  - **Điểm đã cân nhắc:** README của bản Yuri ghi một số tính năng được thêm "bằng dịch ngược" bản APK Kirikiroid2
    gốc, vì tác giả gốc không công bố đủ mã plugin. Em đã nêu rủi ro này và hai cách tránh (dùng bản gốc, hoặc bỏ các
    phần đó). **Anh Sơn chọn dùng nguyên bản Yuri**, vì app không vì lợi nhuận và đây là đường nhanh nhất.
  - **Đã bỏ khi dựng** (bản vá `scripts/agvn/kirikiri/patches`, kiểm lại sau mỗi lần dựng):
    - `unrar`: giấy phép unRAR không đi cùng mã GPL trong một thư viện; đây là chuyện tương thích giấy phép, không
      thuộc phần anh đã quyết. Tệp RAR do libarchive (BSD) đọc. p7zip dựng bản `7za`, vốn không có mã RAR.
    - **Phần gửi tệp báo lỗi tới máy chủ bên ngoài** (`avgfun.net`) và bộ ghi crash breakpad: luật cứng 3.
    - **Đường dẫn mở trang web bên ngoài** (`zeas2.github.io`): luật cứng 3.
    - Phần mạng của FFmpeg. FFmpeg dựng kiểu LGPL (không `--enable-gpl`, không `--enable-nonfree`).
    - Trong mã Java của cocos2d-x: kết nối tới dịch vụ game của Samsung, lời gọi SDK của OPPO, bộ tải tệp qua HTTP,
      WebView (`app/src/krkr2/NOTICE.md`).
  - **Tệp không dựng lại được ở đây**, lấy nguyên từ nguồn chính thức và ghim SHA-256 hoặc commit:
    - assets của engine (ảnh, chữ, tệp bố cục menu, phông DroidSansFallback) lấy từ APK phát hành 1.3.9 của bản Yuri;
      chỉ nhận tệp dữ liệu, không lấy mã hay thư viện nào trong APK đó;
    - các thư viện `.a` mà dự án cocos2d-x dựng sẵn (zlib, libpng, libtiff, libwebp, FreeType, Chipmunk, Bullet).
  - **Thư viện cũ:** FFmpeg 3.3 (2017) và các thư viện ảnh của cocos2d-x (2019) có lỗi bảo mật đã biết khi đọc tệp
    cố tình làm hỏng. Engine chỉ đọc tệp của game người chơi tự thêm. Nên thay bằng bản mới sau khi engine chạy được.
  - **App không kèm khoá giải mã nào.** Engine chỉ đọc gói XP3 không khoá, hoặc gói có `xp3filter.tjs` do người chơi
    tự thêm.
  - **Nếu có yêu cầu gỡ:** engine là một thư viện và một cách chạy riêng; gỡ là bỏ thư viện và tắt cách chạy đó, game
    KiriKiri quay về chạy bằng Windows.
- **Nguồn tải:** chỉ tải từ nguồn chính thức, và ghi phiên bản cùng SHA-256 vào `scripts/agvn/pins.txt`.
