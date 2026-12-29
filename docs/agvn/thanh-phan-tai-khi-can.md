# Thành phần tải khi cần: Proton 10 và Wine Mono (C1)

Làm ngày 02/12/2026 ([`hoc-tu-app-khac.md`](./hoc-tu-app-khac.md), mục C1). Chưa thử trên máy thật. **Đang bật từ
bản 0.1.119** (anh Sơn nói "bật c1" ngày 03/12/2026): bản mã 133 là bản đầu tiên không gói sẵn hai thành phần, và
theo lời anh cùng ngày nó ra thẳng cho mọi máy, không qua bản thử. Có vấn đề thì đổi `AGVN_OPTIONAL_PARTS` về
`bundled` và ra bản mã cao hơn là quay lại như cũ.

## Vì sao

APK nặng 718 MB, và mỗi lần cập nhật người chơi tải lại cả 718 MB. Trong đó có hai thành phần chỉ vài game cần:

| Thành phần | Dung lượng trong APK | Game nào cần |
|---|---|---|
| Proton 10 (Wine thứ hai) | 109 MB | Game có phim mà Proton 9 không phát được, hoặc game người chơi chuyển sang "Wine mới" |
| Wine Mono 9.3.1 (.NET) | 42 MB | Game viết bằng .NET (C#) |

Bỏ hai tệp này khỏi APK thì APK và mỗi lần cập nhật nhẹ đi 151 MB (đã đo trên bản dựng: phần assets từ 625 MB còn
474 MB). Máy nào cần thì tải riêng thành phần đó, một lần.

**Sau bản 0.1.148 có thêm hai tệp nhỏ** (`AgvnSmallParts`), cùng công tắc, cùng cách tải:

| Tệp | Dung lượng trong APK | Khi nào cần |
|---|---|---|
| `default_music.mp3` | 7,9 MB | Nhạc nền của Big Picture, màn hình này mặc định tắt |
| `proton-9.0-x86_64_container_pattern.tzst` | 8,7 MB | Tạo môi trường chạy mới bằng Proton 9 x86_64, bản Wine mà người chơi tự tải thêm |

- Mở Big Picture khi nhạc đang bật mà máy chưa có tệp: app hỏi tải một lần. Bấm "Để sau" thì nhạc nền tắt; bấm "Bật nhạc
  nền" thì app hỏi lại. Ai đã chọn MP3 riêng thì không bị hỏi.
- Tạo môi trường Proton 9 x86_64: app hỏi tải trước khi tạo. Bấm "Để sau" thì app báo không tạo được môi trường. Môi
  trường đã có từ trước không cần tệp này.
- Cả hai tệp tải về được giữ lại trên máy.

## Cách chạy

- **Công tắc:** `AGVN_OPTIONAL_PARTS` trong `gradle.properties`.
  - `bundled`: APK gói sẵn cả bốn tệp. App không hỏi, không tải gì. Chạy y như các bản tới 0.1.118.
  - `download` (đang dùng từ 0.1.119): bản dựng vẫn có đủ bốn tệp (hai tệp lớn tải về và kiểm theo `pins.txt`, hai tệp
    nhỏ nằm trong kho mã), nhưng không đưa vào APK. Script phát hành dừng nếu `thanh-phan-1` thiếu một trong bốn tệp.
- **Khi APK không có thành phần mà game cần** (`AgvnParts`, `AgvnPartDialog`, `AgvnPartFetch`):
  1. App kiểm chỗ trống **trước khi hỏi**: đủ cho tệp tải về và cho cả việc giải nén (Proton 10 khoảng 1 GB, Wine
     Mono khoảng 330 MB). Thiếu thì báo ngay, không tải gì.
  2. App hỏi: tên thành phần, dung lượng, và báo nếu máy đang dùng dữ liệu di động. Nút "Tải" và "Để sau".
  3. Bấm "Tải": hộp tiến độ có nút "Hủy". Đứt mạng thì app tự thử lại 5 lần, lần sau tải tiếp phần còn thiếu.
  4. Tải xong app so dung lượng và SHA-256 với số ghi sẵn trong app (cùng số với `scripts/agvn/pins.txt`). Sai thì xóa.
     Tệp trên GitHub có dung lượng khác số ghi sẵn thì app từ chối ngay từ đầu, không tải.
  5. App giải nén như trước. Tệp Proton 10, Proton 11 và DXVK Sarek tải về được xóa sau khi giải nén. Tệp Wine Mono (42 MB)
     được **giữ lại**: Wine Mono phải giải nén riêng cho từng bản Wine, và lại lần nữa mỗi khi app cài lại hệ tệp gốc; giữ
     tệp thì những lần đó không phải hỏi và tải lại.
- **Chỉ tải từ GitHub Releases của kho này**, ở bản phát hành có tag `thanh-phan-1` (`AgvnParts.TAG`). App chỉ gửi tên
  "AGVN-Player", không gửi đi thông tin gì của máy.
- **Máy đã cài Proton 10 hoặc Wine Mono từ trước** thì giữ nguyên, không bị hỏi gì. Ngoại lệ: máy có Wine Mono từ bản
  gói sẵn mà app phải cài lại hệ tệp gốc thì game .NET hỏi tải một lần (bản gói sẵn không để lại tệp nào để giữ).
- **"Để sau", "Hủy" hoặc tải hỏng:** lý do được báo trong một hộp có nút OK; game chỉ mở sau khi người chơi bấm OK.
  - Proton 10 (và Proton 11): game chạy tiếp trên bản Wine đang dùng. **App không hỏi lại ở mỗi lần mở.** Cách sửa
    "Chạy bằng Wine mới" coi như chưa thử (nó chưa chạy lần nào), nên "Tự sửa lỗi" sẽ mời lại khi lỗi còn; người chơi
    bấm lại thì app hỏi tải lại.
  - DXVK Sarek: như Proton 10, game chạy tiếp trên DXVK 1.10.3.
  - DXVK 3 và VKD3D 3: game chạy tiếp trên bản DXVK trước khi đổi.
  - Wine Mono: game vẫn mở, và báo thiếu .NET như khi chưa cài. Lần mở sau app hỏi lại, vì game .NET không chạy được
    khi thiếu nó.
  - Ren'Py 8.6.2: game chạy bằng Ren'Py có sẵn trong app nếu bản đó đọc được, không thì bằng Windows, và không hỏi lại.
- **Tệp tải dở** không ai tải tiếp trong 7 ngày thì app xóa lúc khởi động, trả chỗ cho máy.

Tám điểm trên do một lượt soát mã độc lập ngày 03/12/2026 tìm ra trước khi bật công tắc (bản đầu tải xong mới báo
hết chỗ, hỏi tải lại mãi sau "Để sau", và tải lặp vô hạn khi tệp trên GitHub sai dung lượng); đã sửa trên nhánh
`agvn/p107-c1-bat-c5-giay-phep`.

## Bản mới hơn, chưa bật

Sau bản 0.1.148 app nhận được bản cũ và bản mới của một thành phần cùng lúc, và có sẵn những phần dưới đây. Tất cả đang
**tắt**: chưa máy nào của mình chạy thử, và `thanh-phan-1` chưa có tệp. Khi tắt, app tải và cài đúng những bản như trước.

| Công tắc (`AgvnNewParts`) | Tệp trên `thanh-phan-1` | Dung lượng | Lấy ở đâu |
|---|---|---|---|
| `PROTON10` | `proton-10.0-4-arm64ec-21.wcp` | 94 825 553 byte | `The412Banner/proton-wine`, bản phát hành `build-bionic-layers-20261222-v21`, tệp `proton-10.0-4-arm64ec.wcp` |
| `PROTON11` | `proton-11.0-3-arm64ec-21.wcp` | 101 776 046 byte | cùng bản phát hành đó, tệp `proton-11.0-3-arm64ec.wcp` |
| `MONO` | `wine-mono-10.4.1-x86.tar.xz` | 39 590 692 byte | `wine-mono/wine-mono`, bản phát hành `wine-mono-10.4.1`, tệp cùng tên |
| `FEX` | `FEXCore-2611-gn-14.wcp` | 1 829 000 byte | `GameNative/FEX`, bản phát hành `gn-14`, tệp cùng tên |

Địa chỉ đầy đủ nằm trong `app/agvn-wine.gradle` (`newParts`), SHA-256 trong `scripts/agvn/pins.txt` và `AgvnNewParts`. SHA-256
lấy từ số GitHub tính cho tệp; với hai gói Proton, ghi chú phát hành ghi cùng số đó.

**Thử và bật, mỗi lần một phần:**

1. `.\gradlew.bat :app:downloadNewParts` tải tệp về `app\agvn-downloads` và kiểm SHA-256.
2. Dựng bản thử: đổi công tắc đó thành `true` và chép tệp vào thư mục `app\src\main\assets\agvn`. APK có sẵn tệp thì app
   không hỏi tải, nên thử được khi `thanh-phan-1` chưa có nó. Test `AgvnNewPartsTest` mở tệp thật ra đo.
3. Thử máy theo danh sách của phần đó ở dưới. Không ổn thì đổi công tắc về `false`.
4. Ổn thì xóa tệp khỏi `assets\agvn`, đưa lên Releases, rồi phát hành với công tắc `true`:
   `gh release upload thanh-phan-1 app\agvn-downloads\<tên tệp> --repo son242537-gif/agvn-player`. Đừng đổi tên tệp và đừng
   xóa tệp cũ trên đó: các bản app đã phát hành vẫn tải tệp cũ. Script phát hành dừng nếu công tắc đang bật mà
   `thanh-phan-1` chưa có tệp.

### Proton 10, bản dựng 21

Bản đang dùng là bản 9 (30/09/2026). Theo ghi chú của người dựng, từ đó tới bản 21 (22/12/2026): game nhận đúng ngôn ngữ của
nó (bản 9 bỏ qua `LC_ALL`), phát được thêm phim WMV và WMA, và save mã hóa không có IV không làm game tắt nữa. Tải về nhẹ hơn
(95 MB thay vì 114 MB); giải nén ra ước chừng vẫn 394 MB.

Bật rồi thì: game đang ở bản 9 **ở yên đó**, và chỉ khi gặp lỗi mới được mời bản 21 (`AgvnWineBuild`). Game đồng ý chuyển vào
container riêng "AGVN Proton 10 (21)" cùng save, và về lại đúng bản 9 được. Game ở Proton 9 được mời "Wine mới" thì vào thẳng
bản 21.

Bản 21 và 20 phần lớn chưa được người dựng thử trên máy; bản 19 (29/11/2026) thì đã, trên một máy Snapdragon 8 Elite. Muốn
bản 19: thay số 21, dung lượng, SHA-256 và địa chỉ trong `AgvnNewParts`, `AgvnWine10.BUILDS`, `pins.txt`, `agvn-wine.gradle`,
`AgvnWine10Test` và `AgvnNewPartsTest`. Tệp cùng tên ở bản phát hành `build-bionic-layers-20261129-v19`, 109 809 262 byte,
SHA-256 `6ef9e4f2d7b51d36ef9220698624daf03d3dee497aaaf35295db8db3f7d3f33f`.

Thử trên POCO, bản 21 rồi bản 19 nếu cần (`winever=` trong `tom-tat.txt` cho biết game chạy bản nào):

- [ ] Game Nhật đời cũ (chữ Shift-JIS) và game Trung đời cũ (GBK) đang ở bản 9 và bị chữ lạ: "Tự sửa lỗi" → "Chữ lỗi, ô
      vuông, ký tự lạ" → "Chạy bằng bản Proton 10 mới hơn". Chữ và tên tệp đúng, save còn.
- [ ] Game có phim WMV3 hoặc WMV9 cùng tiếng WMA, ở Proton 9: thanh phim → "Chạy lại bằng Wine mới". Phim chạy, có tiếng, bấm bỏ
      qua được, hết phim game đi tiếp.
- [ ] Một game Electron hoặc NW.js, một game DirectX 9 và một game DirectX 11 đang chạy tốt ở bản 9: chuyển sang bản 21, FPS
      không thấp hơn, cửa sổ và thanh tiêu đề bình thường (bản 19 trở đi vẽ kiểu Windows 10).
- [ ] Game ở bản 21 gặp lỗi: "Quay về Wine trước đó" đưa về bản 9 cùng save, và bản 21 không được mời lại cho game đó.
- [ ] Game đang ở bản 9 mà không bị lỗi: mở như cũ, không có câu hỏi nào.

### Proton 11, bản dựng 21

Bản đang dùng là bản 18 (24/11/2026), chưa chạy trên máy nào của mình. Theo ghi chú của người dựng, bản 21 tải về 102 MB thay
vì 117 MB, giải nén ra nhẹ hơn khoảng 290 MB (app ước chừng 456 MB thay vì 746 MB; `AgvnNewPartsTest` đo khi có tệp), và cũng
có cách sửa save mã hóa không có IV. Game ở bản 18 được mời bản 21 và quay về như với Proton 10 ở trên. Nên bật cùng lúc với
`PROTON10`: cùng nguồn, cùng một buổi thử.

Bản 19 của gói này: `build-bionic-layers-20261129-v19`, 117 664 240 byte, SHA-256
`bebf3122330d0df9ab98da3b9c79a9a5ac6af186e3e34f2fbc6e9f68eb4b0e04`.

Thử trên POCO, thêm vào danh sách trong [`proton-11.md`](./proton-11.md):

- [ ] Một game DirectX 11 (3D) hiện hình. Người dựng báo gói DroidDeck-Proton cùng bản 21 đen màn trong một game khi vẽ qua X11,
      là cách app mình vẽ; gói Proton 11.0-3 thì chưa ai thử.
- [ ] Máy có trang nhớ 4 KB (gần như mọi máy hiện nay) và, nếu mượn được, máy trang nhớ 16 KB: game vào được.
- [ ] FPS khi có và không có `WINE_FAST_YIELD=1` (xem [`proton-11.md`](./proton-11.md)).

### Wine Mono 10.4.1, cho Proton 10 và Proton 11

Game .NET (C#, Bakin, XNA) cần đúng bản Wine Mono mà Wine của nó tìm: Proton 9 tìm 9.3.1, Proton 10 và 11 tìm 10.4.1, ở mọi bản
dựng nói trên. Bật `MONO` không cần bật `PROTON10` hay `PROTON11`. Khi bật: game .NET được mời sang Proton 10 và 11 như game
khác, và lần mở đầu ở đó app hỏi tải tệp này rồi giải nén vào Wine đó. Tệp được giữ lại như bản 9.3.1. Dung lượng giải nén
chưa đo, app tính bằng bản 9.3.1 (235 MB); `AgvnNewPartsTest` đo khi có tệp.

Thử trên POCO, với hai game .NET 32-bit (một game Bakin, một game XNA hoặc WinForms):

- [ ] Ở Proton 10: lần mở đầu màn hình khởi động ghi "Đang cài .NET cho game", game vào được, `su-kien.txt` có "Đã cài Wine
      Mono 10.4.1 cho game cần .NET". Lần mở sau không cài lại. Bản phát hành thì hỏi tải "Wine Mono 10.4.1" trước; bản thử
      có sẵn tệp thì không hỏi.
- [ ] Cũng vậy ở Proton 11, và không hỏi tải lần nữa: tệp đã tải còn trên máy.
- [ ] Cùng game đó ở Proton 9: chạy như cũ với bản 9.3.1, không hỏi gì.
- [ ] Một chương trình .NET 64-bit, thứ chưa chạy được ở Proton 9 (`Could not load Mono into this process`): có chạy được ở
      Proton 10 với bản này không. Được thì hộp "Wine chưa chạy được phần .NET của game" nên mời Wine mới.

### FEX 2611, giả lập CPU

FEX dịch mã x86 của game sang mã của điện thoại. Mọi game đang chạy bản 2601 (07/01/2026), nằm sẵn trong APK. Gói này là
FEX 2611.1 cùng 26 bản vá của GameNative (22/12/2026, giấy phép MIT). Nó được dựng cho mọi chip ARMv8: một app khác từng
gói bản FEX dựng cho chip đời mới, và game văng trên Snapdragon 680 và 888. Theo ghi chú của người làm FEX và người làm
bản vá:

- Đoạn mã từng bị coi là "không được chạy" (lỗi của The Agnietta trong [`tu-sua-loi.md`](./tu-sua-loi.md)) được thử lại.
- DLL 32-bit nén mà FEX từ bản 2508 không nạp được thì nạp được.
- Từ bản 2604, FEX tốn ít RAM hơn, có game bớt vài trăm MB. Bản 2609 sửa mấy chỗ khoá chết.

Chưa máy nào của mình chạy gói này. Cũng chưa tìm thấy ai thử FEX từ bản 2609 trở lên với Proton 9, bản Wine app đang
dùng.

Bật `FEX` rồi thì:

- Cấu hình game và cấu hình môi trường, mục "Phiên bản FEXCore", có thêm `2611-gn` với chữ "Tải về". Chạm thì app tải và
  cài.
- "Tự sửa lỗi" và hộp hỏi sau khi game crash, tắt ngay hay đứng hình có thêm "Dùng giả lập CPU bản mới hơn (phải tải
  thêm)" (`fex-new`, `AgvnFexNew`), sau các cách không phải tải gì. Chỉ hiện khi FEX chạy mã của game: game 32-bit đang
  dùng WOWBox64 thì không.
- Chỉ riêng game đó đổi. Không giúp được, hoặc bấm "Để sau" lúc app hỏi tải, thì nó về đúng phiên bản nó dùng trước đó.
  Game khác và game mới thêm vẫn chạy 2601.

Lựa chọn trong cấu hình luôn tải từ `thanh-phan-1`, không lấy tệp nằm trong APK. Vì vậy với riêng phần này, nên đưa tệp
lên trước rồi mới dựng bản thử có `FEX = true`: các bản app đã phát hành không bao giờ hỏi tới tệp này.

Thử trên POCO:

- [ ] Cấu hình một game 32-bit: "Phiên bản FEXCore" → `2611-gn`, tải, lưu, mở game. Game vào được và `su-kien.txt` có
      "Giả lập 32-bit: FEXCore 2611-gn (libwow64fex.dll)". Mở một game khác cùng môi trường: dòng đó ghi 2601, game chạy
      như cũ.
- [ ] Game đang ở 2601: "Tự sửa lỗi" → "Game tự tắt, văng ra", đi tới cách này. App hỏi tải "FEX 2611" (1,8 MB). Bấm "Để
      sau": game mở bằng bản cũ, và lần mở sau không bị hỏi. Chọn lại cách này rồi bấm "Tải": game chạy bản mới. Bấm
      "Vẫn còn lỗi": game về bản cũ.
- [ ] Game ở báo cáo `emulator-noexec` (Pixel Game Maker MV 32-bit) qua được chỗ từng văng không.

**Phải đo gì trước khi game mới được dùng bản này làm mặc định.** Lấy 10 game, mỗi game chạy cả 2601 và 2611 ở cùng một
chỗ trong game, với cài đặt mặc định của app. Đo trên POCO và trên ít nhất một máy chip đời cũ (Snapdragon 6xx, tốt nhất
là 680, hoặc 888). Chạy máy đời cũ trước: bản dựng sai loại chip thì game văng ngay lúc mở.

| Game | Vì sao chọn |
|---|---|
| Unity 32-bit có phim | FEX #6216: game 32-bit có thể đứng khi phát phim. Bản sửa (#6220) chưa có trong gói này |
| Unity IL2CPP 64-bit từng đứng lúc nạp | lỗi khoá chết của mình (`deadlock` trong [`tu-sua-loi.md`](./tu-sua-loi.md)); FEX #6228: đếm lệch số nhân CPU làm game Unity văng, tới 2612.1 mới sửa |
| Unity Mono 64-bit nặng | RAM và FPS |
| Game 32-bit nhiều luồng, tự tạo mã khi chạy (Pixel Game Maker MV, NW.js 32-bit) | FEX #6197: bản 2611 văng với cách dò mã mà app đang dùng. Văng thì thử thêm `FEX_SMCCHECKS=full` trong biến môi trường của game |
| Game 32-bit đời cũ, DirectX 8 hoặc 9 | FEX #6180: có game đứng khi `FEX_X87REDUCEDPRECISION=1`, giá trị app đang đặt |
| Game 32-bit có DLL nén (ví dụ `bassmix.dll`) | bản vá mới cho loại này |
| KiriKiri 32-bit | loại game hay gặp |
| Electron hoặc NW.js 64-bit | Chromium |
| Unreal 64-bit | nhiều luồng, mã lớn |
| Game .NET 32-bit (Bakin hoặc XNA) | .NET tự tạo mã khi chạy |

Mỗi game ghi: số giây từ lúc bấm mở tới màn tiêu đề, FPS trung bình và thấp nhất trong 5 phút, RAM cao nhất (`ram.txt`),
số lần văng hay đứng trong 30 phút. Làm trên Proton 9; ba game đầu làm thêm trên Proton 10.

Chỉ đổi mặc định khi không game nào văng hay đứng mà 2601 không bị, không game nào chậm hơn hay tốn RAM hơn thấy rõ, và
máy chip đời cũ chạy được cả 10. Khi đó mới đổi `DefaultVersion.FEXCORE`, và đưa gói vào APK. Không đạt thì để nguyên là
lựa chọn. Hộp "No access to memory location" của RPG Maker VX Ace không tính: lỗi đó có ở mọi bản FEX (#5652).

### Bộ tiếng nhạc MIDI GeneralUser GS 2.0.3

Cho game RPG Maker 2000 tới VX Ace ở "Chạy nhẹ" ([`nhac-midi.md`](./nhac-midi.md)). Mã đã đủ (`AgvnMidiSound`). Công tắc là
dung lượng trong `AgvnMidiSound.PART`: còn 0 thì app không mời tải. Đọc phần giấy phép trong [`LICENSES.md`](./LICENSES.md)
trước: tác giả không chắc nguồn của mọi mẫu âm.

1. Tải `GeneralUser-GS.sf2` (32 319 396 byte) ở https://github.com/mrbumpy409/GeneralUser-GS, commit
   `97049183643d5fc5a9322a69c5b09efb667c6c3a` (bản 2.0.3, 23/02/2026), đổi tên thành `GeneralUser-GS-2.0.3.sf2`.
   Kiểm: `git hash-object GeneralUser-GS-2.0.3.sf2` phải ra `298b552d2e9d1307e03e5c5c99d2c046aaed9ec3`.
2. `Get-FileHash GeneralUser-GS-2.0.3.sf2 -Algorithm SHA256`, viết thường rồi điền cùng `32_319_396L` vào `AgvnMidiSound.PART`.
   Thêm một dòng "GeneralUser GS 2.0.3, S. Christian Collins" vào sáu tệp `assets/agvn/licenses*.html`, cạnh dòng SONiVOX.
3. Đưa lên trước khi phát hành bản có hai số đó:
   `gh release upload thanh-phan-1 GeneralUser-GS-2.0.3.sf2 --repo son242537-gif/agvn-player`.

Thử trên POCO:

- [ ] Một game RPG Maker XP và một game 2000/2003 có nhạc MIDI: nút Quay lại → "Nhạc MIDI hay hơn" → "Tải". Mở lại game: nhạc
      đầy đặn hơn, không rè, không vấp; so độ to với tiếng động trong game. HUD: RAM của game tăng khoảng 30 MB.
- [ ] Bấm dòng đó lần nữa → "Bỏ đi", mở lại game: nhạc như cũ.
- [ ] Game VX Ace chỉ có nhạc `.ogg`: menu không có dòng đó.

### Ruffle 0.8.0 (game Flash)

Cho game `.swf` ở "Chạy nhẹ" ([`engine-rieng.md`](./engine-rieng.md), mục "Game Flash bằng Ruffle"). Công tắc là dung lượng trong
`AgvnRuffle.PART`: còn 0 thì app không nhận game Flash và không mời tải.

1. Tải `ruffle-0.8.0-web-selfhosted.zip` (10,2 MB) ở https://github.com/ruffle-rs/ruffle/releases/tag/v0.8.0, giữ nguyên tên và
   nội dung. `Get-FileHash ruffle-0.8.0-web-selfhosted.zip -Algorithm SHA256` phải trùng mã trên trang đó (xem ngày 29/12/2026:
   `9c08a0220a79dbe410435499d576d7ce6d0f146b4691ceb1e4e4d46ed2cf0bc4`).
2. Mở zip xem `ruffle.js` có nằm ngay ở gốc không (app tìm ở đó), và tổng dung lượng giải nén dưới 48 MB.
3. Điền số byte và SHA-256 (viết thường) vào `AgvnRuffle.PART`. Thêm dòng "Ruffle 0.8.0, MIT hoặc Apache 2.0" vào sáu tệp
   `assets/agvn/licenses*.html`.
4. Đưa lên trước khi phát hành bản có hai số đó:
   `gh release upload thanh-phan-1 ruffle-0.8.0-web-selfhosted.zip --repo son242537-gif/agvn-player`.

Thử trên POCO:

- [ ] Thư mục chỉ có một tệp `.swf`: "Thêm game" thấy, mở thì hỏi tải Ruffle, tải xong game tự chạy. "Để sau" thì về thư viện.
- [ ] Phím mũi tên, Space và chạm đều ăn ngay từ đầu, cả sau khi mở và đóng menu. Hình giữ đúng tỉ lệ, có tiếng.
- [ ] Lưu trong game, đóng hẳn app, mở lại: save còn. "Xuất save" có tệp.
- [ ] Một game có chữ tiếng Việt hoặc tiếng Nhật; một game gọi thêm tệp `.swf` hay `.xml` bên cạnh.
- [ ] Game có cả exe và `.swf`: vẫn mở bằng Windows; "Cách chạy" có "Chạy nhẹ".

### wolf-web 0.9.5 (WOLF RPG)

Cho game WOLF RPG 2.x và 3.x ở "Chạy nhẹ" ([`engine-rieng.md`](./engine-rieng.md), mục "WOLF RPG bằng wolf-web"). Công tắc là
dung lượng trong `AgvnWolfWeb.PART`: còn 0 thì "Cách chạy" không có "Chạy nhẹ" cho game này.

1. **App cần thêm một thư viện trước.** wolf-web dùng bộ nhớ chung giữa các luồng; WebView chỉ cho khi app xin. Thêm
   `implementation 'androidx.webkit:webkit:1.18.0'` vào `app/build.gradle`, rồi trong `AgvnHtmlActivity.onCreate`, ngay trước
   `webView.loadUrl(first)`:

   ```java
   if (wolf && WebViewFeature.isFeatureSupported(WebViewFeature.CROSS_ORIGIN_ISOLATED_ALLOWLIST))
       WebViewCompat.getProfile(webView).setCrossOriginIsolatedAllowlist(Collections.singleton("https://" + host));
   ```

   Thiếu bước này, hoặc máy có WebView quá cũ, thì game dừng với thanh lỗi `WOLF_ISOLATION_REQUIRED` và nút "Chạy bằng Windows".
2. Tải `wolf-web.tar.gz` (22,9 MB) ở https://github.com/retrom-project/wolf-web/releases/tag/v0.9.5.
3. `python scripts/agvn/wolf/make-wolf-part.py <wolf-web.tar.gz>` kiểm SHA-256 của tệp đó (`wolf_web_tar_sha256` trong `pins.txt`), bỏ
   bộ tiếng MIDI đi kèm (GPL 2.0, app đã có bộ tiếng riêng) rồi làm `app/agvn-downloads/wolf-web-0.9.5.zip`.
4. Điền số byte và SHA-256 mà lệnh in ra vào `AgvnWolfWeb.PART`. Thêm dòng "wolf-web 0.9.5, MPL 2.0; phông Noto Sans CJK SC, OFL
   1.1" vào sáu tệp `assets/agvn/licenses*.html`.
5. Đưa lên trước khi phát hành bản có hai số đó:
   `gh release upload thanh-phan-1 app/agvn-downloads/wolf-web-0.9.5.zip --repo son242537-gif/agvn-player`.

Thử trên POCO và một máy Mali, với hai game 3.x (một game bản Pro) và một game 2.x:

- [ ] Game vẫn mở bằng Windows như cũ. "Cách chạy" có "Chạy nhẹ", hỏi về file lưu, mở thì hỏi tải rồi tự chạy.
- [ ] Hình đúng tỉ lệ, có nhạc và tiếng, phím và chạm ăn. Chữ của bản Việt hoá đúng dấu.
- [ ] Lưu trong game, đóng hẳn app, mở lại: save còn. "Xuất save" có thư mục `Save/agvn-chay-nhe`. Save của Windows còn nguyên.
- [ ] Đọ với Windows cùng một cảnh: fps, RAM, độ nóng sau 10 phút. Không hơn thì để tắt.
- [ ] Game có phim `.wmv`: phim bị bỏ qua mà game đi tiếp.

### OnscripterYuri 0.7.7beta (NScripter)

Cho game NScripter ở "Chạy nhẹ" ([`engine-rieng.md`](./engine-rieng.md), mục "NScripter bằng OnscripterYuri"). Công tắc là dung lượng
trong `AgvnOnsGame.PART`: còn 0 thì "Cách chạy" không có "Chạy nhẹ" cho game này. Chỉ nên làm khi đã có game NScripter thật để thử.

1. Dựng: `scripts/agvn/onscripter/build-onsyuri.sh` (Linux, WSL hoặc Git Bash; script tự tải mã nguồn đã ghim). Lần đầu có
   thể phải sửa script, xem `README.md` cạnh đó. Ra `app/agvn-downloads/onsyuri-0.7.7beta-arm64.zip`.
2. Điền số byte và SHA-256 mà script in ra vào `AgvnOnsGame.PART`. Thêm dòng "OnscripterYuri 0.7.7beta, GPL 2 hoặc mới hơn" vào sáu tệp
   `assets/agvn/licenses*.html`; toàn văn giấy phép nằm trong zip.
3. Đưa lên trước khi phát hành bản có hai số đó:
   `gh release upload thanh-phan-1 app/agvn-downloads/onsyuri-0.7.7beta-arm64.zip --repo son242537-gif/agvn-player`.

Thử trên POCO, một máy Android 17 (dự án có báo lỗi trắng màn trên Android 17 chưa ai trả lời) và một máy Mali:

- [ ] Game vẫn mở bằng Windows như cũ. "Cách chạy" có "Chạy nhẹ", hỏi về file lưu, mở thì hỏi tải rồi tự chạy.
- [ ] Chữ Nhật đúng, không ô vuông. Một game tiếng Trung hoặc bản dịch UTF-8 nếu có.
- [ ] Chạm để sang câu, giữ Ctrl để tua, nút chuột phải mở menu của game, lăn lên xem lại câu trước. Có nhạc và giọng đọc.
- [ ] Lưu trong game, đóng hẳn app, mở lại: save còn, nằm trong `agvn-chay-nhe` của thư mục game. Save của Windows còn nguyên.
- [ ] Tắt màn hình rồi mở lại giữa game; mở menu của app rồi "Thoát".

### Godot 4.8

Cho game Godot 4.8 ở "Chạy nhẹ", cạnh Godot 4.7.2 có sẵn trong APK ([`engine-rieng.md`](./engine-rieng.md), mục "Godot 4.8 cạnh 4.7.2").
Công tắc là dung lượng trong `AgvnGodotEngine.PART`: còn 0 thì game 4.8 chạy bằng Windows như trước.

1. Dựng trên Linux hoặc WSL (khoảng 10 phút trên 4 nhân; script tự tải mã nguồn Godot 57 MB và thư viện Android của Godot 101 MB, đã
   ghim SHA-256 trong `scripts/agvn/godot/sources-4.8.lock`): `scripts/agvn/godot/build-godot.sh 4.8`.
   Ra `app/agvn-downloads/godot-4.8-arm64.zip`. Bản vá Spine viết cho Godot 4.7, chưa thử với 4.8, nên có thể phải sửa thêm.
2. Điền số byte và SHA-256 mà script in ra vào `AgvnGodotEngine.PART`. Thêm dòng "Godot 4.8" vào sáu tệp `assets/agvn/licenses*.html`; toàn
   văn giấy phép (Godot, Swappy, Spine) nằm trong zip.
3. Đưa lên trước khi phát hành bản có hai số đó:
   `gh release upload thanh-phan-1 app/agvn-downloads/godot-4.8-arm64.zip --repo son242537-gif/agvn-player`.

Thử trên POCO, một máy Mali và một máy Android 10 hoặc 11:

- [ ] Game Godot 4.8: mở thì hỏi tải, tải xong tự chạy. `adb logcat -s godot AGVN` ghi `Godot Engine v4.8`.
- [ ] Chạm, phím ảo, nút chuột phải, cuộn, bàn phím chữ, menu của nút Quay lại, "Chạy bằng Windows" đều ăn.
- [ ] Save chung với bản Windows. Tắt màn hình rồi mở lại; bấm Home rồi quay lại: hình và nhạc còn.
- [ ] Bộ game Godot 4.x cũ (Party Me, Mii Chan): vẫn chạy bằng 4.7.2, không hỏi tải gì, log ghi `Godot Engine v4.7.2`.
- [ ] Nếu có game 4.8 dùng Spine 4.2: cảnh Spine hiện đúng.

### Khung chung cho một engine tải khi cần

Ruffle, wolf-web, OnscripterYuri và Godot 4.8 đều đi theo khung này. Engine sau làm đúng chừng đó việc, không thêm khung mới:

1. **Tệp:** một zip dựng bằng script trong `scripts/agvn/<engine>`, nguồn ghim SHA-256, có toàn văn giấy phép bên trong.
   `scripts/agvn/pack-part.py` làm zip lần nào cũng ra cùng mã và in số byte với SHA-256.
2. **Khai báo:** `AgvnParts.Part PART` trong lớp của engine, thêm vào `AgvnParts.ALL`. **Dung lượng 0 là công tắc tắt**: app
   không mời ở đâu cả. Điền số byte và SHA-256 là bật.
3. **Tải, giải nén, xoá zip:** `AgvnEnginePart` (`unpacked`, `bring`). Engine web lấy tệp qua `AgvnEnginePart.serve`. Engine là
   thư viện thì có một màn chờ nhỏ ở tiến trình của app như `AgvnOnsGate`, vì màn chơi SDL không đợi tải được.
4. **Nhận game:** `offered(engine, gameDir)` hỏi `PART.published()` trước, rồi loại game, rồi xem tệp của game có đọc được không. Gọi
   ở `AgvnRunMode.lightFor` và `AgvnHtmlGame.redirect`; không bao giờ là lựa chọn sẵn cho game mới thêm.
5. **Màn chơi:** tiến trình riêng, `AgvnLightTools` với một `Host`, `AgvnLightSession`, tên trong `AgvnLightDoctor.runnerName`,
   thông báo `AgvnKeepAlive`. Save để riêng nếu định dạng khác Windows (`AgvnRunMode.savesApart`).
6. **Giấy phép:** một mục trong `LICENSES.md`, một dòng trong sáu tệp `licenses*.html`.

`dang-ban-cap-nhat.ps1` không đăng bản app nào mời tải một gói mà `thanh-phan-1` chưa có. Từ 29/12/2026 nó xem cả các gói khai báo
trong lớp của engine; trước đó chỉ xem Proton, FEX, Wine Mono và Ren'Py. `AgvnEnginePartsTest` giữ các điểm 2, 4 và script khớp nhau.

Engine nào nên làm tiếp: [`engine-rieng.md`](./engine-rieng.md), mục "Game truyện Nhật khác".

## Việc anh Sơn cần làm trước khi bật

**Từ 02/12/2026 có thêm Proton 11**, một thành phần không bao giờ gói trong APK ([`proton-11.md`](./proton-11.md)).
Lệnh trong tệp đó tạo `thanh-phan-1` với cả ba tệp; chạy lệnh đó thì bỏ qua bước 1 dưới đây.

**Từ 29/12/2026 có thêm Ren'Py 8.6.2** (khoảng 26 MB, giải nén ra khoảng 60 MB), cũng không bao giờ gói trong APK. Mã đã
có sẵn, phần tải **chưa lên** Releases nên app chưa hỏi tải nó: các bước bật ở [`engine-rieng.md`](./engine-rieng.md),
mục "Ren'Py 8.6.2, phần tải khi cần".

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

**Hai tệp nhỏ: chưa đưa lên.** Bản kế tiếp sau 0.1.148 chỉ đăng được sau khi anh chạy lệnh này một lần (hai tệp có sẵn
trong kho mã, đừng đổi tên):

```powershell
cd C:\AGVN\ap
gh release upload thanh-phan-1 `
  app\src\main\assets\default_music.mp3 `
  app\src\main\assets\proton-9.0-x86_64_container_pattern.tzst `
  --repo son242537-gif/agvn-player
```

Đổi phiên bản của một thành phần sau này: làm như "Bản mới hơn, chưa bật" ở trên, tệp mới mang tên mới trên cùng
`thanh-phan-1`. Test `thePartsAreTheOnesTheBuildPins` và `AgvnNewPartsTest` so các số với `pins.txt` và với tệp thật.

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
8. Sau khi cài xong Proton 10: thư mục `files/agvn-parts` của app không còn tệp của nó. Sau khi cài Wine Mono: còn
   đúng một tệp `wine-mono-9.3.1-x86.tar.xz` (42 MB), cố ý giữ.
9. Máy còn trống dưới 1 GB, game cần Proton 10: app báo thiếu chỗ **ngay**, không tải gì.
10. Game được mời "Chạy bằng Wine mới" trong "Tự sửa lỗi", bấm, rồi bấm "Để sau" ở hộp tải: game mở trên bản Wine cũ,
    không có câu hỏi "lỗi còn không" về Wine mới. Mở lại game: **không** bị hỏi tải nữa. Vào "Tự sửa lỗi" với cùng lỗi:
    "Chạy bằng Wine mới" vẫn còn trong danh sách.
11. Tắt mạng, bấm "Tải": hộp báo không có mạng hiện và **ở lại** tới khi bấm OK, rồi game mới mở.
12. Bật "Mở chế độ Big Picture khi khởi động", mở lại app: app hỏi tải "Nhạc nền Big Picture" (khoảng 8 MB). Bấm "Tải":
    nhạc phát. Đóng rồi mở lại: nhạc phát ngay, không hỏi. Xóa dữ liệu app, làm lại và bấm "Để sau": im lặng, nút trong
    phần cài đặt của Big Picture ghi "Bật nhạc nền"; bấm nút đó thì app hỏi lại.
13. Tạo môi trường mới, chọn và tải "Proton 9 x86_64", bấm tạo: app hỏi tải "Gói khởi tạo Proton 9 x86_64" (khoảng 9 MB),
    tải xong thì môi trường được tạo và mở được. Tạo cái thứ hai: không hỏi nữa.

## Mã

- `AgvnParts`: các thành phần (tên, tệp, dung lượng, SHA-256, địa chỉ), kiểm APK có gói không, giải nén từ APK hoặc từ
  tệp đã tải. `AgvnSmallParts`: hai tệp nhỏ.
- `AgvnPartFetch`: tải có nối tiếp và thử lại, kiểm SHA-256 (Java thuần). Test `AgvnPartFetchTest` với máy chủ giả
  `AgvnPartHost`: cắt mạng, từ chối, tệp sai.
- `AgvnPartDialog`: hộp hỏi, hộp tiến độ, lý do lỗi.
- `AgvnOwnCopy`: các bản Proton người chơi tự tải thêm cũng được hỏi ở `thanh-phan-1` trước, không có mới lấy ở kho cũ
  ([`cap-nhat-ung-dung.md`](./cap-nhat-ung-dung.md), mục "Gói nền").
- Chỗ nối: `AgvnWine10.fetched` (gọi từ `AgvnMovieWatch` và `AgvnWine10Fix`), `AgvnWineMono.install`,
  `BigPictureActivity.playDefaultMp3FromAssets`, `ContainerManager.extractContainerPatternFile`.
- `app/build.gradle`: `ignoreAssetsPattern` khi `AGVN_OPTIONAL_PARTS=download`.

## Thành phần tiếp theo có thể tách

Chưa làm, ghi lại để tính sau: engine Godot (23 MB) và Ren'Py cho người chỉ chơi game Windows. Hệ tệp gốc của Wine
(185 MB) và Proton 9 (70 MB) thì mọi game Windows đều cần.

DXVK 2.7.1 cũng sẽ là một thành phần tải khi cần, nếu đo thấy hơn bản đang dùng. Script làm gói đã có, app chưa mời tải:
xem "DXVK 2.7.1 và bản arm64ec" trong [`hieu-nang-moi-may.md`](./hieu-nang-moi-may.md).

DXVK Sarek 1.15 (từ 29/12/2026) đã có đủ trong app: script làm gói, mục trong `AgvnParts` và cách sửa `dxvk-sarek`. App chưa
mời tải vì gói chưa đăng: `AgvnParts.SAREK` còn để dung lượng 0. Cách đăng: xem "DXVK-Sarek cho máy Mali" trong
[`hieu-nang-moi-may.md`](./hieu-nang-moi-may.md).

## Engine của "Chạy nhẹ" thành phần tải khi cần: chuẩn bị, chưa làm

Viết ngày 29/12/2026. App **chưa có** công tắc nào cho việc này: mọi engine vẫn nằm trong APK. Mục này ghi sẵn tách được
gì, nhẹ được bao nhiêu và hỏng gì khi không có mạng, để anh Sơn quyết.

Đo trên APK 0.1.148 (613 MiB). "Trong APK" là cỡ đã nén, tức phần người mới tải nhẹ đi:

| Engine | Tệp | Trong APK | Giải nén | Tách? |
|---|---|---|---|---|
| Ruby cũ của RPG Maker XP, VX, VX Ace | `libmkxp-z-18.so`, `libmkxp-z-19.so` | 12,7 MiB | 28,5 MiB | Nên tách đầu tiên |
| Ren'Py 7 | `librenpython7.so`, `assets/agvn/renpy7.zip` | 14,1 MiB | 36,4 MiB | Được |
| KiriKiri | `libkrkr2yuri.so`, `assets/agvn/krkr2/` | 14,5 MiB | 33,6 MiB | Được |
| Godot | `libgodot_android.so` | 23,3 MiB | 69,0 MiB | Được, khó nhất |
| Ren'Py 8, mkxp-z (Ruby 3.1), EasyRPG | | 34 MiB | | Giữ trong APK: loại game hay gặp nhất, hoặc quá nhỏ |

Tách cả bốn thì người mới tải nhẹ đi khoảng 65 MiB, còn chừng 548 MiB. Người đang dùng app gần như không được lợi: họ cập
nhật bằng tệp vá, và engine không đổi thì không nằm trong tệp vá.

**Hỏng gì khi không có mạng.** Trang tải hứa "Chơi không cần mạng" ([`cap-nhat-ung-dung.md`](./cap-nhat-ung-dung.md)). Tách
engine là một **ngoại lệ** của câu đó: cài app xong, tắt mạng, chép thêm một game loại này vào thì chưa mở bằng "Chạy nhẹ"
được cho tới khi có mạng một lần.

- Ruby cũ: chỉ mất cách sửa "đổi sang Ruby cũ" khi một game báo lỗi script. Game vẫn mở bằng Ruby 3.1.
- Ren'Py 7, KiriKiri, Godot: game có exe thì mở tạm bằng Windows, chậm hơn, và save hai bên có thể nằm ở hai chỗ. Game
  không có exe thì không mở được.
- Nếu làm thì phải thêm tên các engine này vào câu "phần tải thêm" của trang tải, và vào mục "Chế độ máy bay" của
  [`phieu-thu-may.md`](./phieu-thu-may.md), cùng lúc với bản đầu tiên không gói sẵn.

**Bẫy phải xử lý trước khi tách:**

1. **Người đã có game loại đó trong thư viện.** Bản mới cài đè là engine trong APK mất ngay, game hôm qua còn chơi được
   hôm nay đòi tải. Bản **trước** bản tách phải chép sẵn engine mà thư viện đang dùng ra thư mục của app, theo đúng tên và
   SHA-256 của phần tải.
2. **Đổi engine là tải lại trọn phần đó.** Phần tải không đi theo tệp vá. Mã Java và thư viện gọi nhau theo tên, nên app mới
   phải đi với đúng bản thư viện: tên tệp phải mang số phiên bản, tệp cũ trên `thanh-phan-1` giữ nguyên.
3. **Nạp thư viện từ thư mục của app** (`System.load` với đường dẫn đủ) thay cho `System.loadLibrary`. Ren'Py 8.6.2 đã
   viết theo cách này (`AgvnRenpy86`, `app/src/renpy86`), nhưng chưa chạy trên máy nào: thử nó trước.
   - Ruby cũ, Ren'Py 7: SDL nạp thư viện chính theo tên (`getLibraries`, `getMainSharedObject`), phải đổi cả hai chỗ.
     `AgvnRgssRuby.available` đã biết "không có thư viện thì không mời", nên phần này ít việc nhất.
   - KiriKiri: `AgvnKrkr2Activity` và `Cocos2dxActivity` cùng nạp theo tên, và đọc giao diện, phông từ `assets/agvn/krkr2`:
     hoặc để `assets` lại trong APK (3 MiB), hoặc sửa chỗ đọc.
   - Godot: thư viện Java của Godot tự nạp `godot_android` khi lớp của nó được dùng lần đầu, phải nạp trước bằng đường dẫn đủ
     và thử xem lần nạp theo tên sau đó có chịu không.
4. **Chỗ quyết định "Chạy nhẹ" lúc thêm game** (`AgvnRunMode.atImport`) đang coi engine lúc nào cũng có. Phải hỏi tải ở đó
   hoặc ở lần mở đầu, với "Để sau" đưa về Windows như Ren'Py 8.6.2.
5. **Giấy phép:** tệp giấy phép của engine ở lại trong APK. Phần tải của engine GPL cần kèm cách lấy mã nguồn như APK.

**Thứ tự đề nghị:** đưa Ren'Py 8.6.2 lên trước, vì nó dùng đúng cơ chế này mà không lấy đi gì của ai. Chạy ổn trên máy thật thì
tách Ruby cũ. Ren'Py 7, KiriKiri và Godot chỉ tách khi có số cho thấy người mới bỏ cuộc vì APK nặng: 65 MiB trên 613 MiB là
khoảng 11%, trong khi hệ tệp gốc và Proton 9 (254 MiB) vẫn phải tải.
