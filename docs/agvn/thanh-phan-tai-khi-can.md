# Thành phần tải khi cần: Proton 10 và Wine Mono (C1)

Làm ngày 02/12/2026 ([`hoc-tu-app-khac.md`](./hoc-tu-app-khac.md), mục C1). Chưa thử trên máy thật. **Đang bật từ
bản 0.1.119** (anh Sơn nói "bật c1" ngày 03/12/2026): bản thử mã 133 là bản đầu tiên không gói sẵn hai thành phần.
Ổn trên bản thử thì bản cho mọi máy kế tiếp giữ nguyên; có vấn đề thì đổi `AGVN_OPTIONAL_PARTS` về `bundled` là quay
lại như cũ.

## Vì sao

APK nặng 718 MB, và mỗi lần cập nhật người chơi tải lại cả 718 MB. Trong đó có hai thành phần chỉ vài game cần:

| Thành phần | Dung lượng trong APK | Game nào cần |
|---|---|---|
| Proton 10 (Wine thứ hai) | 109 MB | Game có phim mà Proton 9 không phát được, hoặc game người chơi chuyển sang "Wine mới" |
| Wine Mono 9.3.1 (.NET) | 42 MB | Game viết bằng .NET (C#) |

Bỏ hai tệp này khỏi APK thì APK và mỗi lần cập nhật nhẹ đi 151 MB (đã đo trên bản dựng: phần assets từ 625 MB còn
474 MB). Máy nào cần thì tải riêng thành phần đó, một lần.

## Cách chạy

- **Công tắc:** `AGVN_OPTIONAL_PARTS` trong `gradle.properties`.
  - `bundled`: APK gói sẵn hai tệp. App không hỏi, không tải gì. Chạy y như các bản tới 0.1.118.
  - `download` (đang dùng từ 0.1.119): bản dựng vẫn tải và kiểm hai tệp theo `pins.txt`, nhưng không đưa vào APK.
    Script phát hành dừng nếu `thanh-phan-1` thiếu một trong hai tệp.
- **Khi APK không có thành phần mà game cần** (`AgvnParts`, `AgvnPartDialog`, `AgvnPartFetch`):
  1. App hỏi: tên thành phần, dung lượng, và báo nếu máy đang dùng dữ liệu di động. Nút "Tải" và "Để sau".
  2. Bấm "Tải": hộp tiến độ có nút "Hủy". Đứt mạng thì app tự thử lại 5 lần, lần sau tải tiếp phần còn thiếu.
  3. Tải xong app so dung lượng và SHA-256 với số ghi sẵn trong app (cùng số với `scripts/agvn/pins.txt`). Sai thì xóa.
  4. App giải nén như trước, rồi xóa tệp đã tải để trả chỗ.
- **Chỉ tải từ GitHub Releases của kho này**, ở bản phát hành có tag `thanh-phan-1` (`AgvnParts.TAG`). App chỉ gửi tên
  "AGVN-Player", không gửi gì về máy.
- **Máy đã cài Proton 10 hoặc Wine Mono từ trước** thì giữ nguyên, không bị hỏi gì.
- **"Để sau" hoặc tải hỏng:**
  - Proton 10: game chạy tiếp trên Proton 9 như đang chạy. Game đã chọn "Wine mới" trong "Tự sửa lỗi" sẽ được hỏi lại
    ở lần mở sau.
  - Wine Mono: game vẫn mở, và báo thiếu .NET như khi chưa cài. Lần mở sau app hỏi lại.

## Việc anh Sơn cần làm trước khi bật

**Từ 02/12/2026 có thêm Proton 11**, một thành phần không bao giờ gói trong APK ([`proton-11.md`](./proton-11.md)).
Lệnh trong tệp đó tạo `thanh-phan-1` với cả ba tệp; chạy lệnh đó thì bỏ qua bước 1 dưới đây.

1. **Đưa hai tệp lên Releases, một lần.** Sau một lần dựng bản trên PC, hai tệp đã nằm trong thư mục mã nguồn:

   ```powershell
   cd C:\AGVN\ap
   gh release create thanh-phan-1 `
     app\src\main\assets\agvn\proton-10.0-4-arm64ec.wcp `
     app\src\main\assets\wine-mono-9.3.1-x86.tar.xz `
     --repo son242537-gif/agvn-player --prerelease `
     --title "AGVN Player: thành phần tải khi cần (1)" `
     --notes "Proton 10.0-4 (arm64ec) và Wine Mono 9.3.1. AGVN Player tải các tệp này khi một game cần. Không cài bằng tay."
   ```

   `--prerelease` để đường dẫn "bản mới nhất" của app không bao giờ trỏ vào đây (giống bản thử). Đừng đổi tên hai tệp.
2. **Báo em bật công tắc** cho một bản thử (`AGVN_OPTIONAL_PARTS=download`), rồi thử theo mục dưới. Ổn thì mới bật cho bản
   phát hành.

Đổi phiên bản của một thành phần sau này: đưa tệp mới lên một tag mới (`thanh-phan-2`), sửa `AgvnParts.TAG`, dung
lượng và SHA-256. Test `thePartsAreTheOnesTheBuildPins` so các số đó với `pins.txt` và với tệp thật.

## Thử máy (bản dựng với `download`)

1. APK nhẹ hơn khoảng 150 MB so với bản thường.
2. Máy mới cài (hoặc xóa dữ liệu app). Mở một game .NET: app hỏi tải "Wine Mono 9.3.1" (khoảng 42 MB). Bấm "Tải":
   tiến độ chạy, rồi dòng "Đang cài .NET cho game", game vào. Mở lại game: không hỏi nữa.
3. Một game có phim WMV mà Proton 9 không phát: thanh cảnh báo mời "Wine mới". Bấm: app hỏi tải "Proton 10" (khoảng
   109 MB), tải xong thì cài và mở lại game trên Proton 10.
4. Đang tải thì tắt Wi-Fi 10 giây rồi bật lại: tải tiếp, không về 0.
5. Tắt mạng rồi bấm "Tải": app báo "không có mạng, hoặc không tới được GitHub". Bật mạng, mở lại game: app hỏi lại và
   tải tiếp phần đã có.
6. Bấm "Để sau" ở game .NET: game mở và báo thiếu .NET như cũ. Bấm "Hủy" giữa chừng: như "Để sau".
7. Máy đã có Proton 10 và Wine Mono từ bản trước, cập nhật lên bản này: các game đó mở như cũ, không bị hỏi.
8. Sau khi cài xong một thành phần: thư mục `files/agvn-parts` của app không còn tệp lớn.

## Mã

- `AgvnParts`: hai thành phần (tên, tệp, dung lượng, SHA-256, địa chỉ), kiểm APK có gói không, giải nén từ APK hoặc từ
  tệp đã tải.
- `AgvnPartFetch`: tải có nối tiếp và thử lại, kiểm SHA-256 (Java thuần). Test `AgvnPartFetchTest` với máy chủ giả
  `AgvnPartHost`: cắt mạng, từ chối, tệp sai.
- `AgvnPartDialog`: hộp hỏi, hộp tiến độ, lý do lỗi.
- Chỗ nối: `AgvnWine10.fetched` (gọi từ `AgvnMovieWatch` và `AgvnWine10Fix`), `AgvnWineMono.install`.
- `app/build.gradle`: `ignoreAssetsPattern` khi `AGVN_OPTIONAL_PARTS=download`.

## Thành phần tiếp theo có thể tách

Chưa làm, ghi lại để tính sau: bộ tiếng GeneralUser GS cho nhạc MIDI (32 MB, hiện chưa có trong APK, xem
[`nhac-midi.md`](./nhac-midi.md)); engine Godot (23 MB) và Ren'Py cho người chỉ chơi game Windows. Hệ tệp gốc của Wine
(185 MB) và Proton 9 (70 MB) thì mọi game Windows đều cần.
