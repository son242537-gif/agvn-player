# OnscripterYuri cho AGVN Player (NScripter "Chạy nhẹ")

`build-onsyuri.sh` dựng **OnscripterYuri 0.7.7beta** cho Android arm64 thành `app/agvn-downloads/onsyuri-0.7.7beta-arm64.zip`: thư viện
`libonsyuri.so` và `LICENSE.txt` (giấy phép của engine và mọi thư viện nằm trong đó). Đây là engine mã nguồn mở chạy game NScripter mà
không cần Windows. Zip là thành phần app tải khi cần; app gọi nó từ `AgvnOnsActivity` trong tiến trình riêng `:onscripter` (xem
`docs/agvn/engine-rieng.md`, mục "NScripter bằng OnscripterYuri").

**Chưa dựng thật lần nào** (29/12/2026): lúc viết không được tải mã nguồn. Đã thử bước dựng SDL và bước ghép thư viện với mã giả thay cho
OnscripterYuri; các bước còn lại viết theo tệp CMake của từng dự án. Lần dựng đầu có thể phải sửa vài chỗ.

```bash
scripts/agvn/onscripter/build-onsyuri.sh     # Linux, WSL hoặc Git Bash; cần NDK 29, cmake, ninja, git, curl, python3
```

- Nguồn ghim trong `sources.lock`: nguồn git theo commit, tệp phát hành theo SHA-256. SDL 2.28.1 là tệp bản dựng app đã ghim, cùng bản
  vá tên gói Java với EasyRPG Player.
- Tất cả nằm trong một thư viện. SDL và OnscripterYuri đều có `JNI_OnLoad`; script đổi tên hai hàm đó, `agvn_jni.c` gọi cả hai.
- Lớp Java mà engine gọi là `com.winlator.cmod.agvn.ONScripter` (đặt bằng `SDL_JAVA_PACKAGE_PATH`, không cần bản vá).
- **Không dựng:** nhạc MIDI (cần bộ tiếng nhạc cụ riêng), nhạc tracker, FLAC, Opus. Phim bị bỏ qua.
