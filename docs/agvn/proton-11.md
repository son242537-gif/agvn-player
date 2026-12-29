# Proton 11: bản Wine thứ ba (B7)

Làm ngày 02/12/2026 theo quyết định của anh Sơn ("thêm proton 11"), trên nhánh `agvn/p101-proton-11`
([`hoc-tu-app-khac.md`](./hoc-tu-app-khac.md), mục B7). **Chưa chạy trên máy thật nào.**

## Nó là gì

App có hai bản Wine: Proton 9 (mọi game Windows mở bằng nó) và Proton 10 (game có phim mà Proton 9 không phát được).
Proton 11 là bản thứ ba, có phần phát phim và nhạc mới hơn cả hai (quartz, winegstreamer, DirectMusic). MTool chạy
game KiriKiri và Wolf trên Proton 11.

- **Gói dùng:** Proton 11.0-3 của Valve cho Android (arm64ec), do `The412Banner/proton-wine` dựng từ mã nguồn công
  khai. Đây cũng là nơi app lấy Proton 10. Tệp `proton-11.0-3-arm64ec.wcp` của bản phát hành
  `build-bionic-layers-20261124-v18`, 117 421 572 byte, SHA-256 ghim trong `scripts/agvn/pins.txt`
  (`proton11_wcp_sha256`). Mã nguồn đúng bản này: nhánh `proton_11.0-3` của kho đó.
- **Không lấy gì của MTool.** Em không cần tự dựng: bản công khai này có cùng gốc (Wine của Valve nhánh Proton 11).
- **Không nằm trong APK.** Gói nặng 117 MB, giải nén ra 746 MB, nên là thành phần "tải khi cần" như mục C1: app
  chỉ tải khi một game cần và người chơi đồng ý, từ bản phát hành `thanh-phan-1` của kho AGVN Player.

## Khi nào người chơi được mời

Proton 11 tốn một lần tải hơn 100 MB và khoảng 1,3 GB bộ nhớ máy, nên chỉ mời khi lỗi đã hiện ra và cách rẻ hơn đã
hết:

| Tình huống | Nơi mời |
|---|---|
| Game đang ở Proton 10 mà phim vẫn không phát | thanh cảnh báo phim: nút "Chạy lại bằng Proton 11" |
| Game đang ở Proton 10 mà vẫn tự tắt khi mở phim, Wine không khởi động, đứng ở trang đầu, đứng hình | "Tự sửa lỗi": "Chạy bằng Wine mới nhất (Proton 11, phải tải thêm)", sau mọi cách sửa không tốn gì |
| Người chơi báo "Không có tiếng, tiếng rè hoặc lắp" (game ở Proton 9 hay 10) | "Tự sửa lỗi", sau cách sửa tiếng rẻ hơn |
| Người chơi báo "Chữ lỗi, ô vuông, ký tự lạ" (game ở Proton 10 bản 9, bản không nhận ngôn ngữ của game) | "Tự sửa lỗi" |

- Game đang chạy tốt không thấy gì mới. Game mới thêm vẫn vào Proton 9.
- Bấm rồi: app hỏi tải (tên, dung lượng, cảnh báo dữ liệu di động), tải có nối tiếp, kiểm SHA-256, giải nén, tạo
  container "AGVN Proton 11", rồi chuyển game sang đó ở lần mở kế. Save đi theo như khi chuyển sang Proton 10.
- **Không hơn thì quay về:** game ở Proton 11 gặp lỗi sẽ thấy "Quay về Wine trước đó" trong "Tự sửa lỗi". Game về
  đúng container nó đã đi ra, và **không được mời Proton 11 nữa**.

## Lỗi của mã gốc phải sửa kèm

`WineInfo.fromIdentifier` (mã Winlator gốc) cắt 2 ký tự cuối của tên bản Wine, tức coi mã phiên bản luôn có một chữ
số (`-9` của Proton 10). Gói Proton 11 mang mã 18: tên không còn khớp, và game sẽ **chạy bằng tệp của Proton 9 trong
container của Proton 11** mà không báo gì. Đã sửa thành cắt cả cụm `-<số>`; Proton 9 và 10 ra kết quả như cũ. Có
test (`AgvnWine11Test`).

## Điều chưa biết, phải thử máy

- Bản dựng 21 (22/12/2026) đã chuẩn bị sẵn, chưa bật: "Bản mới hơn, chưa bật" trong
  [`thanh-phan-tai-khi-can.md`](./thanh-phan-tai-khi-can.md).
- Gói v18 mới hơn gói Proton 10 app đang dùng (v9) hai tháng, và người dựng nó thử trên app khác (Bannerlator,
  GameNative). Em không chạy được nó ở đây. Nếu nó cần thứ gì app mình chưa có (ví dụ bản FEX mới hơn), game sẽ
  không khởi động trên Proton 11; khi đó "Quay về Wine trước đó" đưa game về, và nhật ký cho em biết thiếu gì.
- Proton 11 có chữa được phim và nhạc của game KiriKiri, Wolf hay không: mới là suy ra từ việc MTool dùng nó. Chưa đo
  trên game nào.

## `WINE_FAST_YIELD` không đặt cho Proton 11 (sau bản 0.1.148, chưa thử máy)

App đặt `WINE_FAST_YIELD=1` cho mọi game. Có biến này thì mỗi lần game bảo một luồng nhường CPU (`Sleep(0)`,
`SwitchToThread`), Wine cho luồng đó ngủ một chút (`usleep(0)`, trên Linux thường khoảng 50 micro giây), kể cả khi nó chỉ chờ
một khóa sắp mở. Từ bản dựng 17, Proton 11 có cách riêng: nhường thật (`sched_yield`), và chỉ khi một luồng đã nhường 50.000 lần
liền mà không ai nhận thì mỗi lần sau mới ngủ 0,25 ms, để nó không chiếm trọn một nhân (`sleep0_throttle` trong
`dlls/ntdll/unix/sync.c`, từ GameNative #119). Biến kia trả về trước chỗ đó nên thay mất cách này. Vì vậy app không đặt biến cho
game ở Proton 11 nữa. Proton 10 không có cách riêng này nên vẫn cần biến; Proton 9 không đọc biến.

Đây là suy ra từ mã nguồn, chưa đo. Để đo: một game nặng CPU ở Proton 11, chạy hai lần cùng một cảnh, một lần thêm
`WINE_FAST_YIELD=1` vào biến môi trường của game. Biến người chơi tự đặt vẫn tới Wine, nên đó cũng là đường lui cho một game chạy
kém hơn khi không có nó.

## `winedmo` của gói này chưa nạp được (29/12/2026)

`winedmo` là cách đọc AVI, WAV, MP3 mới của Media Foundation. Không nạp được thì Wine in `Failed to init unixlib` và phim
vẫn qua winegstreamer, nên game không hỏng thêm.

- Tệp trong gói v18 gọi khoảng 40 hàm của FFmpeg 8, mỗi hàm gắn tên phiên bản (`LIBAVCODEC_62`, `LIBAVFORMAT_62`,
  `LIBAVUTIL_60`). App có FFmpeg 7.1.1 (avcodec 61). Đổi tên thư viện của app không giúp được.
- Tệp của Proton 10 còn thiếu hẳn phần FFmpeg (không có `__wine_unix_call_funcs`), nên bản FFmpeg nào cũng không làm nó
  chạy; muốn có thì phải dựng lại Proton 10.
- Từ 18/12/2026 `GameNative/proton-wine` (nhánh `proton_11.0-3`, 7f5cae2, LGPL) dựng `winedmo` với đúng FFmpeg 7.1.1.
  Người làm chỉ thay một tệp này vào gói Proton 11 cũ hơn là phim phát được, trên một máy (Adreno 830) và một game.

Cách thay, khi có người thử máy được:

1. Lấy `lib/wine/aarch64-unix/winedmo.so` từ tệp `proton-11.0-3-arm64ec.wcp` ở kho đó, bản phát hành
   `proton-11.0-3-20261218` trở đi, hoặc dựng trên Linux: `bash build-scripts/build-step-arm64ec.sh --build-ffmpeg`.
2. Kiểm: `llvm-readelf -d winedmo.so` có `libavutil.so.59`, `libavcodec.so.61`, `libavformat.so.61`; `llvm-readelf
   --dyn-syms winedmo.so` có `__wine_unix_call_funcs`.
3. Giải nén gói v18, thay tệp, nén lại bằng `tar --zstd -cf <tên mới>.wcp -C <thư mục> .`. Tên phải khác tên cũ: bản app
   đã phát hành còn tải tệp cũ và kiểm SHA-256 của nó.
4. Sửa `AgvnWine11.ASSET`, dung lượng và SHA-256 trong `AgvnParts.PROTON11`, `proton11_wcp_sha256` trong
   `scripts/agvn/pins.txt`, `app/agvn-wine.gradle`; đưa tệp lên `thanh-phan-1`. Máy đã cài Proton 11 thì giữ tệp cũ.
5. Thử game có phim AVI, WMV và game tua phim. GameNative báo: tua phim DirectShow trong game 64-bit vẫn treo.

## Việc anh Sơn cần làm (một lần, trước khi đăng bản thử có B7)

Đưa gói Proton 11 lên bản phát hành `thanh-phan-1`. Lệnh đầu tải gói về PC và tự kiểm SHA-256; lệnh sau đưa lên:

```powershell
cd C:\AGVN\ap
git pull
.\gradlew.bat :app:downloadWine11
gh release create thanh-phan-1 `
  app\agvn-downloads\proton-11.0-3-arm64ec.wcp `
  app\src\main\assets\agvn\proton-10.0-4-arm64ec.wcp `
  app\src\main\assets\wine-mono-9.3.1-x86.tar.xz `
  --repo son242537-gif/agvn-player --prerelease `
  --title "AGVN Player: thành phần tải khi cần (1)" `
  --notes "Proton 11.0-3 và Proton 10.0-4 (arm64ec), Wine Mono 9.3.1. AGVN Player tải các tệp này khi một game cần. Không cài bằng tay."
```

- Lệnh này làm luôn việc của mục C1 (hai tệp sau), nên anh không phải chạy lệnh trong `thanh-phan-tai-khi-can.md` nữa.
- Nếu anh đã tạo `thanh-phan-1` rồi thì chỉ cần thêm tệp:
  `gh release upload thanh-phan-1 app\agvn-downloads\proton-11.0-3-arm64ec.wcp --repo son242537-gif/agvn-player`.
- Đừng đổi tên tệp. Chưa đưa lên thì nút Proton 11 trong app báo "GitHub báo lỗi 404" và game chạy như cũ.
- Script đăng bản (`tools\agvn\dang-ban-cap-nhat.ps1`) tự kiểm việc này: `thanh-phan-1` chưa có tệp Proton 11 thì
  nó dừng và nhắc, không đăng. Nhờ vậy không bản nào tới tay người chơi mà nút Proton 11 tải không được.

## Thử máy

Cần một game đang ở Proton 10 mà phim vẫn lỗi, hoặc một game KiriKiri hay Wolf không có nhạc.

1. Game ở Proton 10, phim không phát: thanh cảnh báo có nút "Chạy lại bằng Proton 11". Bấm: app hỏi tải "Proton 11"
   (khoảng 117 MB), tải xong hiện "Đang cài Wine mới nhất (Proton 11)…" tới 100%, rồi game mở lại.
2. Game vào được và chạy trên Proton 11: gửi nhật ký, `tom-tat.txt` có dòng `winever=Proton-11.0-3-arm64ec-18`.
   Phim phát được hay không: ghi lại cho em.
3. Save của game trước khi chuyển vẫn còn.
4. "Tự sửa lỗi" của game đó giờ có "Quay về Wine trước đó". Bấm, mở lại game: game về Proton 10, save còn, và
   "Tự sửa lỗi" không còn mời Proton 11.
5. Game KiriKiri hoặc Wolf không có nhạc, đang ở Proton 9: "Tự sửa lỗi" → "Không có tiếng…" → có nút "Chạy bằng Wine
   mới nhất (Proton 11, phải tải thêm)". Bấm, mở game từ thư viện: game chuyển sang Proton 11 (máy đã cài Proton 11
   ở bước 1 thì app không tải và không cài lại). Có nhạc hay không: ghi lại cho em.
6. Bấm "Để sau" ở hộp hỏi tải: game mở như cũ, và app **không** hỏi lại ở lần mở sau (sửa ngày 03/12/2026). "Tự
   sửa lỗi" vẫn mời "Chạy bằng Wine mới nhất" khi lỗi còn.
7. Máy còn dưới 1,3 GB trống: app báo không cài được và game chạy như cũ.
8. Một game đang chạy tốt ở Proton 9 và một game ở Proton 10: không thấy gì khác trước. Thêm game mới: vẫn vào
   Proton 9, kể cả khi đã có container "AGVN Proton 11".

## Mã

- `AgvnWine11`: tên gói, cài, container, nơi quay về. `AgvnWine11Fix`: nút `wine-11`, tải và cài trước khi mở game.
- `AgvnParts.PROTON11`: thành phần tải khi cần, không bao giờ gói trong APK.
- `AgvnWine10.newer`: các chỗ hỏi "game có ở Proton 9 không" nay tính cả Proton 11 (`AgvnMedia32`,
  `AgvnMediaFoundation`, `AgvnWine10Fix`, `AgvnMovieWatch`); `AgvnWine10.find(…, false)` chỉ trả container Proton 9.
- `AgvnFixes`, `AgvnFixApply`: `wine-11`, và `wine-old` cho game ở Proton 11. `game-problems.json`: `wine-11` ở 5
  lỗi có `wine-new`, ở "Không có tiếng" và ở "Chữ lỗi", luôn đứng sau các cách sửa không tốn gì (test giữ thứ tự này).
- `AgvnWineBuild`: nhiều bản dựng của Proton 10 hay 11 trên một máy, nơi quay về và số bản đã thử.
- `app/agvn-wine.gradle`: `downloadWine11` (không bản dựng nào phụ thuộc vào nó).

## DXVK 3 và VKD3D 3 chỉ đi với Proton 11 (29/12/2026, gói chưa đăng)

DXVK 3 đòi Wine 10.1 và driver có Vulkan 1.4. Trên Proton 9 nó văng ngay (thiếu `D3DKMTOpenResource2` của `gdi32`), Proton 10
là Wine 10.0. Nên cặp này bị khóa ở hai nơi (`AgvnDxvk3`):

- **Lúc mời:** "Tự sửa lỗi" chỉ hiện "Đổi sang DXVK 3.2.1" cho game ở Proton 11, driver có Vulkan 1.4 và đủ
  `VK_EXT_robustness2`, `VK_EXT_transform_feedback`, `VK_EXT_depth_clip_enable`, và cho lỗi mà đổi DXVK có thể chữa. Khi hai gói
  chưa đăng thì không hiện ở đâu.
- **Mỗi lần mở:** game đã đặt bản này mà sang Wine khác, đổi driver, hoặc gói bị gỡ thì lần mở đó dùng lại bản DXVK
  trước khi đổi (không biết thì 2.3.1) và VKD3D 2.14.1. DXVK 3 người chơi tự cài (tên khác) thì app không động tới.

Game chỉ có DirectX 11 trở xuống tải một gói; game DirectX 12 tải thêm VKD3D 3.2. Không hơn thì "Tự sửa lỗi" đưa nút về 2.3.1
lên đầu. Lớp trung gian (wrapper) bình thường báo Vulkan 1.3 cho game; ở bản này app bảo nó báo 1.4. Theo mã nguồn thì nó
nhận số nào cũng được và chuyển phần còn lại từ driver, nhưng **chưa ai thử**: máy đầu tiên báo "No adapters found" thì tìm
ở đó trước. DXVK 3.2.1 có sẵn cách tránh lỗi văng của Turnip cũ với nhiều game Unity; Turnip 26.3 thì đã sửa.

Làm gói rồi đăng:

1. `python scripts/agvn/dxvk/make-dxvk-part.py dxvk3` (tải 19 MB từ `doitsujin/dxvk`) và
   `python scripts/agvn/dxvk/make-dxvk-part.py vkd3d3` (6 MB từ `HansKristian-Work/vkd3d-proton`, cần `pip install zstandard`).
   Script so SHA-256 với `pins.txt`, ra `dxvk-3.2.1.wcp` và `vkd3d-proton-3.2.wcp` trong `app/agvn-downloads`, in dung lượng
   và SHA-256 của gói.
2. Thử trên một máy Snapdragon có Vulkan 1.4 trước khi đăng: cài hai gói bằng "Tải thêm" → "Gói trên máy", một game Unity, một
   game Unreal và một game DirectX 12 ở Proton 11. Chuyển một game về Proton 9 rồi mở: `adb logcat -s AGVN` phải có
   "DXVK 3 needs Proton 11".
3. `gh release upload thanh-phan-1 app\agvn-downloads\dxvk-3.2.1.wcp app\agvn-downloads\vkd3d-proton-3.2.wcp --repo son242537-gif/agvn-player`
4. Ghi dung lượng và SHA-256 vào `AgvnParts.DXVK3` và `AgvnParts.VKD3D3`. Cả hai phải có thì app mới mời.

Test: `AgvnDxvk3Test`, `tools/agvn/tests/test_dxvk_part.py`.
