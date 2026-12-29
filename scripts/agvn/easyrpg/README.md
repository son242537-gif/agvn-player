# EasyRPG Player cho AGVN Player (RPG Maker 2000/2003 "Chạy nhẹ")

`build-easyrpg.sh` dựng **EasyRPG Player** cho Android arm64 thành `app/src/main/jniLibs/arm64-v8a/libeasyrpg.so`. Đây
là engine mã nguồn mở chạy game RPG Maker 2000 và 2003 mà không cần Windows. App gọi nó từ `AgvnEasyRpgActivity` trong
tiến trình riêng `:easyrpg` (xem `docs/agvn/engine-rieng.md`, đợt 5).

Script còn ghi `app/src/main/assets/agvn/easyrpg-license.txt`: giấy phép của EasyRPG Player và mọi thư viện nằm trong
`libeasyrpg.so`. Màn "Giấy phép mã nguồn mở" hiện nguyên văn tệp này, sau phần của mkxp-z.

## Nguồn và cách kiểm chứng (ai cũng làm lại được)

Mọi nguồn ghim trong `sources.lock`: nguồn git theo commit, tệp phát hành theo SHA-256.

| Thành phần | Nguồn | Vai trò |
|---|---|---|
| EasyRPG Player 0.8.2 | https://github.com/EasyRPG/Player, commit `49822362` | engine (GPL 3 hoặc mới hơn) |
| liblcf 0.8.2 | https://github.com/EasyRPG/liblcf, commit `2df84eb9` | đọc dữ liệu game (`RPG_RT.ldb`, `.lmu`, `.lsd`) |
| inih r62 | https://github.com/benhoyt/inih | đọc `RPG_RT.ini` |
| ICU 77.1 | tệp phát hành trên GitHub của unicode-org | bảng mã của game (Nhật, Hàn, Trung, Việt, Thái, Nga…) |
| SDL 2.28.1 | tệp mà bản dựng app đã ghim (`mkxpz_sdl2_sha256`) | cửa sổ, phím, âm thanh, OpenGL ES |
| pixman 0.46.4 | `archive.ubuntu.com` (cùng tệp mkxp-z dùng) | vẽ điểm ảnh |
| libpng 1.6.50, FreeType 2.14.3, {fmt} 11.2.0 | GitHub | ảnh PNG, phông của game, định dạng chữ |
| libogg 1.3.6, libvorbis 1.3.7 | GitHub của Xiph | nhạc Ogg |
| mpg123 1.33.3 | `archive.ubuntu.com`; SHA-256 khớp tệp `.dsc` có chữ ký của Ubuntu | nhạc MP3 |
| FluidLite | https://github.com/divideconcept/FluidLite | nhạc MIDI với bộ tiếng của app |
| speexdsp 1.2.1 | GitHub của Xiph | đổi tần số âm thanh (chỉ dùng `resample.c`) |
| Trình biên dịch | Android NDK 29.0.14206865 (`scripts/agvn/cloud-setup.sh`), API 28 | |

- zlib là của Android (`libz.so`), không dựng lại.
- **Không dựng:** HarfBuzz, lhasa (game trong tệp `.lzh`), nlohmann/json (lệnh JSON của bản vá Maniac), Opus,
  libxmp (nhạc tracker), libsndfile, WildMidi. Game dùng các thứ này hiếm; thêm sau nếu có game cần.
- Nhạc MIDI: FluidLite với bộ tiếng `wt_210k_G.sf2` của app; không nạp được thì EasyRPG dùng bộ tổng hợp FM có sẵn.
- WAV: bộ đọc có sẵn của EasyRPG (dr_wav).

### Dữ liệu ICU cắt gọn (`icu.sh`)

Dữ liệu đầy đủ của ICU nặng 31 MB. liblcf chỉ cần: bảng chuyển mã (`ucnv`), đoán bảng mã (`ucsdet`, không cần dữ
liệu) và NFKC. Script dựng ICU cho máy dựng trước (bản dựng chéo nào của ICU cũng cần), rồi dùng công cụ `icupkg` của
chính ICU để bỏ mọi mục trừ:
- các bảng mã liblcf mở theo trang mã của game (`reader_util.cpp`): 932 (Nhật), 949 (Hàn), 936 và 950 (Trung), 874
  (Thái), 1250–1258 (có 1258 tiếng Việt), cùng bảng nền của chúng;
- các bảng mà phần đoán bảng mã có thể gọi tên thêm: EUC-JP, KOI8-R, ISO-8859-9;
- `cnvalias.icu` (tên gọi khác của bảng mã) và `nfkc.nrm`.

Còn lại 0,73 MB (22 mục thay vì 4203). `icu-check.cpp` chạy ngay trên máy dựng, chỉ với tệp dữ liệu đã cắt: mở từng
bảng mã theo đúng tên liblcf dùng, chuyển thử chữ Nhật, Hàn, Trung, Việt, Nga, Thái, Tây Âu, thử NFKC và đoán bảng mã
của một câu tiếng Nhật. Sai một bước là script dừng.

## Bản vá

- `sdl2-java-package.patch` (cho SDL): các lớp Java của SDL nằm ở gói `com.winlator.cmod.agvn.sdl`, cùng bộ lớp mà
  mkxp-z dùng (`app/agvn-rgss.gradle` tạo ra). SDL dựng không có HIDAPI (bộ lớp Java đó không khởi động nó) và không
  có mô-đun cảm biến (SDL 2.28 gọi một hàm NDK 29 đã bỏ; game không dùng cảm biến).
- `patches/0001-agvn-android.patch` (cho EasyRPG Player):
  - dựng một thư viện `libeasyrpg.so`, bỏ app Android của EasyRPG: không có trình duyệt game, không có hai hệ tệp
    `apk://` và `content://` (chúng gọi lớp Java của app đó). Thư viện chỉ xuất `JNI_OnLoad`, `SDL_main` và các hàm JNI;
  - lỗi nghiêm trọng (`Output::Error`) được ghi vào tệp `$AGVN_EASYRPG_ERROR_FILE`, rồi engine quay về `main()` và
    trả điều khiển cho app. App hiện lỗi bằng ngôn ngữ của mình và mời "Chạy bằng Windows" hoặc "Gửi nhật ký". Bản gốc
    hiện trang đỏ chờ phím [ENTER], phím mà điện thoại không có;
  - `nativeFps` cho HUD của app;
  - mã Android của EasyRPG 0.8.2 gọi SDL 3; bản vá đổi về tên hàm của SDL 2, bản mà app dùng chung với mkxp-z;
  - trận đánh của RPG Maker 2003: từ 0.8.2, game làm bằng bản 2003 tiếng Anh tự ở kiểu "chờ" (kẻ địch đứng yên khi người
    chơi chọn lệnh) như `RPG_RT.exe`, còn các bản trước không bao giờ tự chờ. App đặt biến `AGVN_EASYRPG_ATB_ACTIVE` cho
    game có trong thư viện từ trước, và trận đánh của các game đó giữ nguyên (`AgvnEasyRpgGame.battlesAsBefore`). Kiểu đã
    chọn trong game hay đã ghi trong save thì theo lựa chọn đó;
  - tệp WAV ghi sai một con số ở phần đầu (do vài công cụ cũ tạo ra) vẫn có tiếng như ở 0.8.1.1. Bộ đọc dr_wav 0.14 đi
    kèm 0.8.2 từ chối các tệp đó (`mackron/dr_libs`, lỗi số 370, còn mở ngày 29/12/2026). Khi EasyRPG đã sửa thì bỏ phần
    này của bản vá.
- `speexdsp/CMakeLists.txt` và `inih/CMakeLists.txt`: hai tệp dựng nhỏ của AGVN, vì bản dựng gốc của hai thư viện này
  là autotools và Meson; mỗi thư viện chỉ là một tệp C.

Engine gọi đúng một hàm Java: `getRtpPath()` của màn chạy game (`filefinder_rtp.cpp`, mã gốc). `AgvnEasyRpgActivity`
trả về `AGVN-Player/RTP`; engine tìm RTP ở `AGVN-Player/RTP/2000` và `AGVN-Player/RTP/2003`.

## Cách chạy

Linux x86_64 (máy cloud hoặc WSL):

```bash
apt-get install -y git python3-venv ninja-build cmake patch make curl g++
./gradlew :app:downloadRgssSdl --no-daemon   # nếu chưa có app/agvn-downloads/SDL2-2.28.1.tar.gz
bash scripts/agvn/easyrpg/build-easyrpg.sh   # khoảng 15 phút với 4 nhân, cần khoảng 3 GB đĩa (build/agvn-easyrpg)
```

Windows, trong Git Bash (từ 29/12/2026): cần Android SDK có NDK ghim ở `sources.lock` và gói `cmake;3.22.1` (có sẵn
Ninja), Python 3, và Zig 0.13.0 làm trình biên dịch cho phần ICU chạy trên máy dựng (Windows không có sẵn trình biên
dịch). Không cần cài gì vào hệ thống:

```bash
export ANDROID_HOME=<thư mục Android SDK, dạng C:/...>
export PYTHON=<đường dẫn python.exe> ZIG=<đường dẫn zig.exe>   # khi hai lệnh python3, zig không có sẵn
./gradlew :app:downloadRgssSdl --no-daemon   # nếu chưa có app/agvn-downloads/SDL2-2.28.1.tar.gz
bash scripts/agvn/easyrpg/build-easyrpg.sh
```

**Cùng nguồn thì ra cùng một tệp**, dựng ở thư mục nào cũng vậy: thư viện không ghi tên thư mục, trình biên dịch hay mã
riêng của lần dựng (`-ffile-prefix-map`, `-fno-ident`, `--build-id=none`). Muốn kiểm thư viện đang có trong app, chạy
lại script rồi xem `git status`: `libeasyrpg.so` và `pins.txt` không đổi. Đã kiểm trên Windows ngày 29/12/2026: dựng ở
hai thư mục ra cùng một tệp. Chưa dựng lại trên Linux để so.

Trước khi thay tệp, script tự kiểm:
- `libeasyrpg.so` chỉ cần thư viện có sẵn trên Android (libc, libm, libdl, liblog, libandroid, libz, libGLESv1_CM,
  libGLESv2, libOpenSLES), không còn RUNPATH;
- có `SDL_main`, `JNI_OnLoad`, hàm JNI của gói `com.winlator.cmod.agvn.sdl` và `nativeFps` của `AgvnEasyRpgActivity`;
  không còn tên lớp Java của SDL gốc (`org.libsdl.app`) hay của app EasyRPG (`org.easyrpg`);
- có bảng mã tiếng Nhật của ICU, lời gọi `getRtpPath` và tên hai biến `AGVN_EASYRPG_ERROR_FILE`,
  `AGVN_EASYRPG_ATB_ACTIVE`.

Xong việc, script ghi SHA-256 của `libeasyrpg.so` vào `easyrpg_so_sha256` trong `scripts/agvn/pins.txt`. Bản dựng của
app (`app/agvn-easyrpg.gradle`) và test `AgvnEasyRpgGameTest` kiểm SHA-256 này, nên phải commit thư viện và `pins.txt`
cùng lúc. Thư viện căn trang 16 KB (mặc định của NDK 29).

## Chưa kiểm được trên máy dựng

Máy cloud không chạy được thư viện Android, nên những điều sau phải thử trên điện thoại (các bước ở
`docs/agvn/engine-rieng.md`, đợt 5): game vào được màn tiêu đề, có hình và tiếng, phím ảo tới game, lưu và nạp save,
lỗi của engine hiện thành hộp thoại của app.
