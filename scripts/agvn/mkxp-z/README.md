# mkxp-z cho AGVN Player (RPG Maker XP/VX/VX Ace "Chạy nhẹ")

`build-mkxp-z.sh` dựng **mkxp-z** cho Android arm64 thành `app/src/main/jniLibs/arm64-v8a/libmkxp-z.so`. Đây là engine
mã nguồn mở chạy game RPG Maker XP (RGSS1), VX (RGSS2) và VX Ace (RGSS3) mà không cần Windows. App gọi nó từ
`AgvnRgssActivity` trong tiến trình riêng `:rgss` (xem `docs/agvn/engine-rieng.md`, đợt 3).

Script còn chép ra hai thứ:
- `app/src/main/assets/agvn/mkxp-z/*.rb`: ba script nạp trước của mkxp-z (CC0). Chúng thêm lại các hàm Ruby 1.8/1.9 mà
  script RGSS hay dùng, các tên hàm của mkxp cũ, và thay thế các lệnh Win32API phổ biến.
- `app/src/main/assets/agvn/mkxp-z-license.txt`: giấy phép của mkxp-z và mọi thư viện nằm trong `libmkxp-z.so`. Màn
  "Giấy phép mã nguồn mở" hiện nguyên văn file này ở cuối trang.

Cùng thư mục `assets/agvn/mkxp-z` còn có phần của AGVN, script này không chép và không xoá:
- `agvn_files.rb` (từ bản 0.1.53) và `agvn_names.rb` (từ bản 0.1.54): mở file của game khi tên file trên điện thoại
  viết khác tên game hỏi (dạng Unicode NFC/NFD, hoa thường của chữ ngoài A–Z, dấu Nhật kiểu Shift_JIS/CP932, tên bị
  giải nén sai bảng mã). Ghi `tim-tep.txt`. Xem `docs/agvn/tu-sua-loi.md`, "Game RPG Maker dừng ở màn tiêu đề: tên file
  viết khác trên điện thoại" và "Tên file bị giải nén sai bảng mã". Kiểm trên PC:
  `ruby scripts/agvn/mkxp-z/test-agvn-files.rb` (Ruby 3.1 trở lên).
- `ruby/unicode_normalize/normalize.rb` và `tables.rb`: nguyên văn từ Ruby 3.1.3 (thẻ `v3_1_3`, commit `1a6b1675`;
  giấy phép Ruby, có trong `mkxp-z-license.txt`). `String#unicode_normalize` của Ruby nạp chúng khi cần; mkxp-z không
  mang thư viện Ruby nào. SHA-256:
  - `normalize.rb`: `089c87f05934646902828f97385aa7843a4a79e6863d90a66033fdac3b1bc4a1`
  - `tables.rb`: `a19a5ccdc58df5ac5c21cb2068513c7c6772fd2dfcc6c2dcc06d8cb415a802eb`
- `agvn_fps.rb`: báo số khung hình mỗi giây của game cho HUD và "Tự sửa lỗi".
- `agvn_fast.rb` (01/12/2026): phím "Tua nhanh". Lúc tệp cờ của app còn đó (`AGVN_RGSS_FAST_FILE`), tệp dài bao nhiêu
  byte (2 đến 4) thì bấy nhiêu lần `Graphics.update` chỉ vẽ một, nên vòng lặp của game chạy nhanh gấp ngần ấy;
  `Graphics.frame_count` vẫn đếm đủ và `Graphics.wait` chờ ngắn lại đúng tỉ lệ. Nạp trước mọi script khác có bọc
  `Graphics.update`. Thử:
  `ruby scripts/agvn/mkxp-z/test-agvn-fast.rb`.
- `agvn_screen.rb` (29/12/2026): game tự đặt cỡ hình bằng `Graphics.resize_screen` thì khung hình và tỉ lệ chuột theo
  cỡ mới. mkxp-z chỉ tính lại hai thứ đó khi cửa sổ đổi cỡ, mà cửa sổ trên điện thoại luôn là cả màn hình. Thử:
  `ruby scripts/agvn/mkxp-z/test-agvn-screen.rb` (Ruby đời nào cũng được).
- `agvn_scaling.rb` (29/12/2026): đổi cách phóng to hình (`Graphics.smooth_scaling` của mkxp-z, 0 đến 4) ngay khi người
  chơi chọn trong menu lúc game đang chạy. Lúc mở, game có kiểu đã giữ cho nó trong `mkxp.json`. Chọn kiểu khác thì app
  ghi tệp `AGVN_RGSS_SCALING_FILE`, dài hơn số của kiểu đó một byte. Thử:
  `ruby scripts/agvn/mkxp-z/test-agvn-scaling.rb` (Ruby đời nào cũng được).
- `agvn_env.rb` (29/12/2026): các biến thư mục của Windows (`APPDATA`, `CommonProgramFiles`, `USERPROFILE`, `TEMP`,
  `SystemRoot`…), chỉ đặt khi máy chưa có, trỏ vào ổ C Wine của game (`AGVN_RGSS_DRIVE_C`), và tên người dùng, tên máy
  như Wine đặt (`USERNAME` = `xuser`, `COMPUTERNAME` = `LOCALHOST`). Tên viết hoa hay thường
  đều tra được, như Ruby trên Windows. Trên điện thoại chúng trống, nên script ghép chúng với tên tệp làm game dừng.
  Thử: `ruby scripts/agvn/mkxp-z/test-agvn-env.rb` (Ruby đời nào cũng được).
- `agvn_images.rb`, `agvn_images_tktk.rb`, `agvn_images_trgssx.rb` (29/12/2026, GPL 2 hoặc mới hơn): bản thay cho
  `tktk_bitmap`, `bado_bmp` và phần hình của `TRGSSX`, các DLL xử lý ảnh mà script mang theo. Xem
  `docs/agvn/engine-rieng.md`, "DLL xử lý ảnh". Thử: `ruby scripts/agvn/mkxp-z/test-agvn-images.rb` (Ruby đời nào cũng
  được).
- `agvn_win32.rb`, `agvn_win32_screen.rb`, `agvn_win32_ini.rb` (từ bản 0.1.77): nạp ngay sau `win32_wrap.rb`, không
  sửa file đó. Tên DLL viết kiểu nào (`USER32.DLL`, `System/KGL2.klib`) cũng tra được, không bao giờ làm văng game; hàm
  không có bản giả trả 0 (chuỗi rỗng khi script khai hàm trả về chuỗi, kiểu `P`) và ghi một dòng
  `Win32API giả: <dll>!<hàm>` vào `tim-tep.txt`. Các hàm đo màn hình, cửa sổ và
  đọc `.ini` trả lời như PC có màn hình là màn điện thoại. Xem `docs/agvn/tu-sua-loi.md`, "Game RPG Maker VX Ace văng lúc
  nạp script vì Win32API". Kiểm trên PC: `ruby scripts/agvn/mkxp-z/test-agvn-win32.rb`.
- `agvn_win32_rescue.rb`, `agvn_win32_input.rb`, `agvn_dl.rb`, `agvn_text_files.rb` (từ bản 0.1.78):
  - DLL của game được thử trong `rescue` thì báo lỗi như Windows, để script dùng cách dự phòng của nó;
  - phím đọc qua `GetKeyboardState` vào bộ nhớ `DL` (thư viện của Ruby 1.9 mà Ruby 3.1 không có);
  - file văn bản đọc như Windows (`\r\n` thành `\n`).
  Xem `docs/agvn/tu-sua-loi.md`, "Lona RPG trên Chạy nhẹ". Kiểm trên PC:
  `ruby scripts/agvn/mkxp-z/test-agvn-text-files.rb` và `ruby scripts/agvn/mkxp-z/test-agvn-dl-input.rb`.
  Từ bản 0.1.84, `agvn_text_files.rb` cũng ghi một chuỗi byte ra file đúng các byte đó, như Windows.
- `agvn_dl_cfunc.rb`, `agvn_win32_mouse.rb`, `agvn_win32_text.rb`, `agvn_ruby19.rb` (từ bản 0.1.88), cho script gọi
  hàm Windows qua `DL` lúc nạp (Rei and the Floating City):
  - `DL.dlopen`, `DL::Handle`, `DL::CFunc`, `DL::CPtr[...]` và các hằng `DL::TYPE_*` gọi tới cùng bản giả của `Win32API`;
  - `CAMouse` giả (cửa sổ game là 42), `ShowCursor` trả đúng bộ đếm như Windows;
  - `MultiByteToWideChar` và `WideCharToMultiByte`; `GetWindowLong`;
  - `nil.to_s`, `true.to_s`, `false.to_s` không đóng băng; `File.basename` hiểu `\` như Ruby trên Windows;
  - `Win32API` bị `freeze` vẫn gọi được.

  Kiểm trên PC: `ruby scripts/agvn/mkxp-z/test-agvn-dl-cfunc.rb`.
- `agvn_ruby19_cvars.rb` (từ bản 0.1.95): khối `class << X` không nằm trong lớp hay module nào mà có biến `@@` được
  bọc thành `class Object; class << X` … `end; end` trên đúng các dòng cũ, trước khi script chạy (mkxp-z giải nén sẵn
  mọi script vào `$RGSS_SCRIPTS[i][3]` trước các script nạp trước). Ruby 1.9 của RGSS coi biến đó là của `Object`; Ruby 3
  báo `class variable access from toplevel` (7 Girls War, "プチスロット"). Ghi `tim-tep.txt`. Kiểm trên PC:
  `ruby scripts/agvn/mkxp-z/test-agvn-ruby19-cvars.rb`.
- `agvn_bools.rb` (từ bản 0.1.85): các thuộc tính có/không của RGSS (`Sprite#visible=`, `Window#active=`,
  `Font#bold=`…) nhận mọi giá trị như Windows. mkxp-z chỉ nhận `true`, `false` và `nil`, còn lại báo
  `Argument 0: Expected bool`. Kiểm trên PC: `ruby scripts/agvn/mkxp-z/test-agvn-bools.rb`.

## Nguồn và cách kiểm chứng (ai cũng làm lại được)

| Thành phần | Nguồn | Kiểm chứng |
|---|---|---|
| mkxp-z 2.4.2 | commit `095b9cc3` của https://github.com/mkxp-z/mkxp-z (nhánh chính ngày 01/10/2026) | Script lấy đúng commit này. |
| Ruby 3.1.3, SDL2 2.28.1, OpenAL Soft, FluidSynth và khoảng 20 thư viện khác | do mkxp-z quản lý bằng file `.wrap` của meson, mỗi nguồn ghim một SHA-256 | `fetch-subprojects.py` kiểm từng file với SHA-256 trong `.wrap` của mkxp-z, sai một byte là dừng. |
| Trình biên dịch | Android NDK 29.0.14206865 (`scripts/agvn/cloud-setup.sh`), API 28 | |
| meson | 1.9.1 từ PyPI, cài vào thư mục làm việc | |

Một số nguồn không tải thẳng được trên máy cloud (chính sách mạng chặn tarball theo thẻ của GitHub,
`gitlab.freedesktop.org`, `cairographics.org`, `freedesktop.org`, `wrapdb.mesonbuild.com`, `skia.googlesource.com`).
`sources.lock` ghi cách lấy từng nguồn:
- `git`: clone đúng commit của thẻ rồi dựng lại tarball như GitHub làm (`git archive | gzip -n`). File ra **giống từng
  byte** file GitHub, nên khớp SHA-256 gốc của mkxp-z. FreeType lấy từ bản sao trên GitHub, file vẫn khớp SHA-256 của
  bản trên GitLab.
- `url`: cùng một file ở nơi khác (`archive.ubuntu.com`), cũng phải khớp SHA-256 gốc.
- File vá của wrapdb lấy từ trang phát hành GitHub của wrapdb. `skcms` (submodule của libjxl) lấy từ bản sao của
  Google trên GitHub.

## Bản vá (`patches/`, áp theo thứ tự, không cho phép xê dịch dòng)

1. `0001-android-build`: dựng `libmkxp-z.so` thay cho file chạy. `SDLActivity` của Android nạp thư viện này và gọi
   `SDL_main`. SDL được liên kết trọn để giữ các hàm JNI, và chỉ xuất `JNI_OnLoad`, `SDL_main` cùng các hàm JNI
   (`android/exports.map`). Bản vá còn:
   - dùng bộ ba hệ đích `aarch64-linux-android`: nhờ vậy Ruby dùng coroutine arm64, vì Android không có
     `pthread_cancel`;
   - thêm tên thư viện FluidSynth cho Android;
   - đưa OpenSL ES của NDK cho OpenAL Soft. NDK không có file pkg-config cho OpenSL ES, nên thiếu bước này thì game
     **không có tiếng**.
2. `0002-sdl-java-package`: các lớp Java của SDL chuyển sang gói `com.winlator.cmod.agvn.sdl`. Nhờ vậy SDL của
   mkxp-z và SDL nằm trong `librenpython.so` của Ren'Py (gói `org.libsdl.app`) cùng có mặt trong app được.
   `app/agvn-rgss.gradle` lấy các lớp Java của đúng SDL 2.28.1 từ gói phát hành của SDL rồi đổi tên gói tương ứng.
3. `0003-sdl-ttf-android`: trên Android, CMake của SDL_ttf đi nhánh riêng cho dự án Android: dựng thư viện chia sẻ
   kèm FreeType 2.10.4 của nó, đè lên FreeType của mkxp-z. Bản vá cho SDL_ttf dựng như trên các hệ khác.
4. `0004-error-file`: khi game dừng vì lỗi, mkxp-z ghi nội dung lỗi vào file `$AGVN_MKXPZ_ERROR_FILE`. App đọc file này
   để phân biệt game lỗi với người chơi tự thoát, rồi gợi ý "Chạy bằng Windows" hoặc cách thêm RTP.
5. `0005-android-physfs-init`: trên Android, PhysFS coi `argv0` của `PHYSFS_init` là con trỏ `PHYSFS_AndroidInit`,
   còn `argv[0]` của SDL là chữ `"app_process"`. Vì vậy trước bản vá, mọi game văng (SIGSEGV) trước khi đọc tệp nào.
   Bản vá truyền NULL trên Android: PhysFS lấy `/` làm thư mục gốc, và mkxp-z không dùng thư mục đó.
6. `0006-sprite-disposed-viewport` (bản 0.1.63): sprite có viewport đã huỷ thì thôi vẽ, như RGSS trên Windows.
   Trước bản vá, mỗi khung hình mkxp-z hỏi viewport đó có hiện không, và viewport đã huỷ trả lời bằng lỗi
   `RGSSError: disposed viewport` từ `Graphics.update` hay `Graphics.transition`. Script huỷ viewport trước sprite của
   nó rất hay gặp (báo cáo ngày 21/10/2026: một script hiệu ứng ánh sáng của game VX Ace). Plane, Window, Tilemap không
   hỏi viewport khi chuẩn bị vẽ, nên chỉ Sprite đổi.

## Cách chạy (Linux x86_64: máy cloud hoặc WSL)

```bash
apt-get install -y git python3-venv ninja-build cmake pkgconf patch ruby bison make binutils
bash scripts/agvn/mkxp-z/build-mkxp-z.sh   # khoảng 30–40 phút với 4 nhân, cần khoảng 6 GB đĩa
```

Trước khi thay file, script tự kiểm:
- `libmkxp-z.so` chỉ cần thư viện có sẵn trên Android (libc, libm, libdl, liblog, libandroid, libGLESv2), không còn
  RUNPATH;
- có `SDL_main`, `JNI_OnLoad` và hàm JNI của gói `com.winlator.cmod.agvn.sdl`, không còn gói `org.libsdl.app`;
- OpenAL có OpenSL ES.

Xong việc, script ghi SHA-256 của `libmkxp-z.so` vào `mkxpz_so_sha256` trong `scripts/agvn/pins.txt`. Bản dựng của
app kiểm SHA-256 này, nên phải commit thư viện và `pins.txt` cùng lúc.

## Lúc chạy trên điện thoại

- App ghi `mkxp.json` vào `files/rgss` của app rồi đặt `SRCDIR` trỏ tới đó. mkxp-z đọc file này, chuyển vào thư mục
  game và đọc `Game.ini` của game.
- **RTP:** tìm theo thứ tự `AGVN-Player/RTP/<tên RTP>`, rồi RTP đã cài trong Wine của game (`C:\Program Files
  (x86)\Common Files\Enterbrain\RGSS[2|3]\<tên>`). RTP không được đóng kèm app vì là phần mềm của Kadokawa có giấy phép
  riêng.
- **Font dự phòng:** WenQuanYi Micro Hei có sẵn trong thư viện, đủ chữ tiếng Việt lẫn tiếng Nhật. Game có thư mục
  `Fonts/` thì dùng font của game.
- **Nhạc MIDI:** FluidSynth với sound font `soundfonts/wt_210k_G.sf2` có sẵn trong app.
- **Nhật ký:** `adb logcat -s mkxp SDL AGVN`. Lỗi làm game dừng còn được lưu vào `AGVN-Player/logs/<tên game>/<giờ>/`
  (`loi-game.txt`, `tom-tat.txt`, và `tim-tep.txt` khi `agvn_files.rb` có ghi), để "Gửi nhật ký" gửi kèm.
