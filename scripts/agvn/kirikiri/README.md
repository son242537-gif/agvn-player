# Engine KiriKiri cho AGVN Player (visual novel KiriKiri 2 / KiriKiri Z "Chạy nhẹ")

`build-krkr2.sh` dựng engine **Kirikiroid2** (bản nối dài `YuriSizuku/Kirikiroid2Yuri`) cho Android arm64 thành
`app/src/main/jniLibs/arm64-v8a/libkrkr2yuri.so`, đặt các tệp của chính engine (màn hình menu, ảnh, chữ, phông) vào
`app/src/main/assets/agvn/krkr2/`, và ghi `app/src/main/assets/agvn/krkr2-license.txt` (giấy phép của engine và mọi thư
viện trong `libkrkr2yuri.so`, hiện ở màn "Giấy phép mã nguồn mở"). Đây là mục B5 của
[`docs/agvn/hoc-tu-app-khac.md`](../../../docs/agvn/hoc-tu-app-khac.md); quyết định dùng bản này và các điều kiện kèm
theo ghi ở [`docs/agvn/LICENSES.md`](../../../docs/agvn/LICENSES.md), mục "Xét từng món". Trạng thái, phần app và các
bước thử máy: [`docs/agvn/kirikiri.md`](../../../docs/agvn/kirikiri.md).

```bash
export ANDROID_HOME=/opt/android-sdk
bash scripts/agvn/kirikiri/build-krkr2.sh        # lần đầu khoảng 45 phút, 3 GB trong build/agvn-krkr2
AGVN_KRKR2_ONLY=deps bash scripts/agvn/kirikiri/build-krkr2.sh   # chỉ dựng các thư viện phụ
```

Thư viện đã commit sẵn; bản dựng app kiểm nó theo `krkr2_so_sha256` trong `scripts/agvn/pins.txt`
(`app/agvn-krkr2.gradle`). Chỉ dựng lại khi đổi phiên bản hoặc bản vá; script báo SHA-256 mới để ghi vào `pins.txt`,
rồi commit thư viện, assets, tệp giấy phép và `pins.txt` cùng nhau. Mã Java mà thư viện gọi theo tên nằm ở
`app/src/krkr2` (xem `NOTICE.md` ở đó).

## Nguồn (ghim trong `sources.lock`)

| Thành phần | Nguồn | Giấy phép | Vai trò |
|---|---|---|---|
| Kirikiroid2Yuri 1.4.0beta | GitHub `YuriSizuku/Kirikiroid2Yuri`, commit `6e61ce3b` | kiểu BSD 3 điều khoản (Kirikiri Z); phần phát phim từ Kodi, GPL 2 hoặc mới hơn | engine |
| cocos2d-x 3.17.2 | GitHub `cocos2d/cocos2d-x` | MIT | cửa sổ, vẽ, menu của engine |
| Thư viện kèm của cocos2d-x (`v3-deps-158`) | GitHub `cocos2d/cocos2d-x-3rd-party-libs-bin` | zlib, libpng, libtiff, libwebp, FreeType, Chipmunk, Bullet: mỗi cái theo giấy phép riêng, đều tự do | **tệp `.a` do dự án cocos2d-x dựng sẵn** (năm 2019) |
| FFmpeg 3.3 (bản của `zeas2`) | GitHub `zeas2/ffmpeg` | LGPL 2.1 hoặc mới hơn | phim và nhạc trong game |
| OpenCV 4.7.0 (chỉ `core`, `imgproc`) | GitHub | Apache 2.0 | co giãn, làm mờ, bẻ hình |
| SDL 2.0.14 | GitHub `libsdl-org/SDL` | zlib | âm thanh, luồng |
| oboe 1.7.0, OpenAL Soft 1.23.0 | GitHub | Apache 2.0; LGPL 2 | phát tiếng |
| libogg 1.3.5, libvorbis 1.3.7, opus 1.3.1, opusfile 0.12 | GitHub của Xiph | BSD | nhạc Ogg và Opus |
| libjpeg-turbo 2.1.5.1 | GitHub | BSD, IJG | ảnh JPEG |
| libarchive 3.6.2, lz4 1.9.4 | GitHub | BSD | đọc tệp nén |
| p7zip 16.02 (`7za`) | SourceForge, SHA-256 `5eb20ac0…` | LGPL 2.1; phần C là của công | đọc tệp 7z. Không có mã RAR |
| oniguruma (bản của `krkrz`) | GitHub | BSD | biểu thức chính quy của TJS |
| Trình biên dịch | Android NDK 29.0.14206865, API 28 | | |

- zlib khi liên kết là bản trong bộ thư viện kèm của cocos2d-x.
- Bản dựng gốc của họ dùng NDK 25. Với NDK 29 phải sửa ba chỗ nhỏ, đều ghi chú trong `deps.sh`: một dòng của
  rapidjson (năm 2015), hai cờ nới lỏng cho FFmpeg 3.3 (mã năm 2017), và tắt phần cảm biến của SDL.

## AGVN đã cắt gì khỏi bản gốc (`patches/0001-agvn-player.patch`)

Anh Sơn chọn dùng nguyên bản Yuri. Bốn thứ dưới đây vẫn phải bỏ vì luật cứng của app và vì giấy phép; chúng không
thuộc phần anh đã quyết:

1. **Gửi tệp báo lỗi ra máy chủ bên ngoài.** Bản gốc, mỗi lần mở, gửi các tệp crash đã lưu tới
   `avgfun.net/upload_dump.php` (`DumpSend.cpp`). Luật cứng 3: app không gửi gì đi. Tệp đó không còn được dựng, và
   bộ ghi crash (breakpad) cũng bỏ; lỗi của engine nằm trong nhật ký của máy, thứ AGVN Player vẫn giữ cho người chơi.
2. **Đường dẫn ra trang web.** Nút "thư viện bản vá" mở `zeas2.github.io` trong trình duyệt. Nay nút không làm gì.
3. **unRAR.** Bản gốc đọc tệp RAR bằng mã của RARLAB, giấy phép không đi cùng mã GPL trong một thư viện. Nay tệp RAR
   do libarchive đọc (BSD). AGVN Player vốn tự giải nén game trước khi thêm vào thư viện, nên engine hiếm khi cần.
4. **Mạng trong FFmpeg** (`--disable-network`): engine không cần tải phim từ mạng.

Bản vá thêm hai thứ để chạy trong AGVN Player:

- Engine hỏi activity tệp khởi động của game (`KR2Activity.getStartupPath()`) và mở thẳng game đó, không hiện màn
  chọn thư mục của Kirikiroid2.
- Engine tìm tệp của mình trong `assets/agvn/krkr2/` của APK.

`check.sh` kiểm lại sau mỗi lần dựng: thư viện chỉ cần thư viện hệ thống của Android, căn trang 16 KB, có đủ hàm JNI,
**không còn** chuỗi nào của bốn thứ đã cắt, và có hai thứ đã thêm.

## Điều cần biết trước khi phát hành

- **Chưa chạy trên máy nào.** Ở đây chỉ dựng và liên kết được; engine cần màn hình và OpenGL ES của điện thoại.
- **Thư viện nặng 27,7 MB**, cùng 7,5 MB assets mà 7,3 MB là phông `DroidSansFallback.ttf`: APK nặng thêm khoảng
  15 MB sau khi nén.
- **Assets lấy từ APK phát hành của bản Yuri** (`apk-assets.py`, chỉ đọc như tệp ZIP, không chạy gì): các tệp
  `ui/*.csb` phải làm bằng Cocos Studio trên PC từ nguồn `project/ui` trong kho của họ, ở đây không làm lại được.
  Script chỉ nhận tệp dữ liệu (ảnh, XML, phông, `.csb`), gặp loại khác là dừng.
- **Tệp của riêng AGVN** nằm ở `scripts/agvn/kirikiri/assets/` và được chép đè lên sau bước trên: hiện có
  `locale/vi_vn.xml`, chữ tiếng Việt cho menu của engine. Sửa chữ thì sửa ở đây rồi chép sang
  `app/src/main/assets/agvn/krkr2/locale/` (bài thử `AgvnKrkr2LocaleTest` so hai tệp).
- **Thư viện cũ.** FFmpeg 3.3 (2017) và các tệp `.a` của cocos2d-x (zlib, libpng, FreeType… năm 2019) có lỗi bảo
  mật đã biết khi đọc tệp ảnh hay phim cố tình làm hỏng. Engine chỉ đọc tệp của game người chơi tự thêm. Thay bằng
  bản mới là việc nên làm sau khi engine chạy được trên máy: FFmpeg cần sửa mã phát phim, các thư viện ảnh thì dựng
  lại từ nguồn là được.
- Dựng lại từ đầu: xoá `build/agvn-krkr2`.
