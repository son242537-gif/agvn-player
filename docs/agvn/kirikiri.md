# Engine KiriKiri riêng (B5): chạy visual novel KiriKiri không cần Windows

Mục B5 của [`hoc-tu-app-khac.md`](./hoc-tu-app-khac.md). Anh Sơn quyết ngày 02/12/2026: dùng nguyên bản
`YuriSizuku/Kirikiroid2Yuri` ("Bản Yuri nguyên vẹn: nhanh nhất, lấy cái này"). Giấy phép và điều kiện:
[`LICENSES.md`](./LICENSES.md), mục "Xét từng món".

## Đang ở đâu (29/12/2026)

| Phần | Trạng thái |
|---|---|
| 1. Dựng engine cho Android arm64 từ mã nguồn | **Xong.** `scripts/agvn/kirikiri/build-krkr2.sh`, nguồn ghim trong `sources.lock`. Ra `libkrkr2yuri.so` 27,7 MB |
| 2. Cắt những thứ app không được có | **Xong**, trong `patches/0001-agvn-player.patch`; `check.sh` kiểm lại mỗi lần dựng |
| 3. App tự kiểm tra game có khoá không | **Xong**, có bài thử: `AgvnXp3Lock`, `AgvnKrkr2Game` |
| 4. Phần app, bản đầu: người chơi tự chọn trong "Cách chạy" | **Xong**: `AgvnKrkr2Activity`, tiến trình riêng `:krkr2`, mã Java của engine ở `app/src/krkr2` |
| 5. Thanh công cụ, phím, menu, hộp báo lỗi, nhật ký của AGVN | **Xong phần mã** (29/12/2026): `AgvnKrkr2Host`, `AgvnKrkr2Keys`, `AgvnKrkr2Log` |
| 6. Chạy trên máy thật | **Chưa.** Ở đây chỉ dựng, liên kết và biên dịch được; engine cần màn hình và OpenGL ES của điện thoại |

Bản đầu **không đổi gì với game đang có và game mới thêm**: game KiriKiri vẫn vào Windows như cũ. Engine riêng chỉ
chạy khi người chơi vào "Cách chạy" của game và chọn "Chạy nhẹ"; lựa chọn đó chỉ hiện khi app kiểm thấy không gói
`.xp3` nào của game bị khoá.

## Điều em phải báo anh về bản Yuri

Dùng nguyên bản thì nhanh, nhưng trong mã của họ có mấy thứ trái luật cứng của app. Em đã cắt, và ghi rõ ở đây vì
anh nói "nguyên vẹn":

1. **Bản gốc gửi tệp báo lỗi ra máy chủ của người khác.** Mỗi lần mở, nó gửi các tệp crash đã lưu tới
   `avgfun.net/upload_dump.php`. Luật cứng 3 của mình: app không tự gửi gì đi. Em bỏ hẳn phần này và bộ ghi crash.
2. **Nút mở trang web bên ngoài** (`zeas2.github.io`, "thư viện bản vá"). Em cho nút không làm gì.
3. **Mã unRAR** (giấy phép không đi cùng GPL). Em thay bằng bộ đọc RAR của libarchive.
4. **Trong mã Java của cocos2d-x** (khung mà engine dùng): kết nối tới dịch vụ game của Samsung, báo số liệu cho SDK
   của OPPO, bộ tải tệp qua HTTP. Em không đưa các lớp đó vào app, và bỏ các lời gọi tới chúng
   (`app/src/krkr2/NOTICE.md`).
5. Phần "dịch ngược" mà README của họ nhắc: em giữ nguyên như anh quyết.

Ngoài ra anh nên biết:

- **Thư viện bên trong khá cũ**: FFmpeg 3.3 (năm 2017) và bộ đọc ảnh của cocos2d-x (năm 2019), do engine viết cho
  đúng các bản đó. Chúng có lỗi bảo mật đã biết khi đọc tệp cố tình làm hỏng. Engine chỉ đọc tệp của game người chơi
  tự thêm, nên rủi ro thấp, nhưng nên thay dần sau khi engine chạy được.
- **Giao diện menu của engine lấy từ APK phát hành của họ** (ảnh, chữ, tệp bố cục), vì công cụ làm ra chúng chỉ chạy
  trên PC. Script chỉ lấy tệp dữ liệu, không lấy mã hay thư viện nào từ APK đó.
- **APK nặng thêm khoảng 15 MB** (thư viện 12 MB sau khi nén, phông chữ 3 MB). Nếu anh muốn giữ APK nhẹ, engine này
  chuyển được sang "tải khi cần" như Proton 11; anh nói thì em làm.
- **Engine chỉ chạy game không khoá.** Game thương mại có khoá XP3 riêng sẽ không chạy; app không kèm khoá nào. Game
  cần plugin `.dll` riêng (ngoài các plugin phổ biến engine đã có sẵn) cũng không chạy. Những game đó vẫn chạy bằng
  Windows như bây giờ.

## App nhận game thế nào

`AgvnKrkr2Game.canRun` trả lời "engine riêng đọc được game này không", ngay trên máy, từ chính tệp của game:

- có `data.xp3` chứa `startup.tjs` (hoặc thư mục `data/startup.tjs` cho game để rời);
- **không gói `.xp3` nào bị khoá** (`AgvnXp3Lock.check`): app đọc mục lục từng gói, giải nén tối đa ba tệp nhỏ nhất và
  so với mã kiểm (Adler-32) KiriKiri ghi sẵn trong mục lục. Lệch là gói đã bị xáo bằng khoá của game. `startup.tjs`
  còn phải trông giống một tệp script;
- gói có mục lục lạ (không phải kiểu của KiriKiri) cũng tính là không đọc được.

Không đoán theo tên game, và không chạy thử rồi mới biết.

## Thanh công cụ, phím, lỗi và nhật ký (29/12/2026)

Đều nằm ở phần app, thư viện `libkrkr2yuri.so` giữ nguyên.

- **Thanh, menu, phím ảo** (`AgvnLightTools`) như các game "Chạy nhẹ" khác, với bộ phím đọc truyện. Back mở menu của app.
  Menu có thêm "Thanh menu của game": menu cạnh màn hình của engine (menu mà cửa sổ game có trên máy tính, chuột, bàn
  phím, thoát của engine).
- **Phím tới game bằng cách nào** (`AgvnKrkr2Keys`): engine chỉ nghe phím Back (thành Esc) và xóa lùi của Android; Enter,
  Ctrl, Space, mũi tên thì bảng phím của nó đổi thành 0. Nút tay cầm lại tới được game, và mỗi nút là phím nào của máy
  tính thì do tệp `Kirikiroid2Preference.xml` trong thư mục game nói. Vì vậy app gửi phím dưới dạng nút tay cầm và ghi các
  dòng `KeyMap` đó trước khi mở game. Dòng nào có sẵn thì giữ nguyên, kể cả nút người chơi đã đổi; tệp đọc không ra thì
  không đụng. "Tua" giữ phím Ctrl như trên máy tính. Bàn phím thật và tay cầm (A, B, X, L1, R1, phím hướng) đi cùng
  đường này.
- **Chuột:** ngón tay là chuột như trước. Nút "Menu" là chuột phải: engine coi hai ngón chạm rồi nhả là chuột phải, nên
  app gửi đúng hai ngón đó vào giữa hình. "Lịch sử" là con lăn.
- **Game dừng vì lỗi** (`AgvnKrkr2Log.isError`): hộp lỗi của engine có tiêu đề bắt đầu bằng số bản của app và một nút OK,
  bấm OK là game đóng. App thay hộp đó bằng hộp của mình: lỗi gốc, "Chạy bằng Windows", "Gửi nhật ký", "Đóng" (engine
  tự thoát). Hộp của chính game và hộp có hai nút giữ như cũ.
- **Nhật ký:** lỗi vào thư mục nhật ký của game (`loi-game.txt`), kèm `krkr.console.txt`, là `krkr.console.log` của engine
  đổi từ UTF-16 sang UTF-8. "Gửi nhật ký" có thêm thư mục `krkr2/`.
- **FPS** trong thanh thông số: số khung engine vẽ. Dưới 20 suốt một phút thì app báo "game chậm" như các game "Chạy
  nhẹ" khác.
- **"✕ Thoát"** đóng ngay như vuốt tắt app, sau khi app nhắc lưu. Muốn game tự làm nốt việc lúc đóng (có game nhớ đoạn đã
  đọc ở lúc này) thì thoát trong menu của game.

## Còn thiếu

1. Chữ tiếng Việt cho menu của engine **có từ 03/12/2026** (bản 0.1.119), chưa thử máy: tệp `locale/vi_vn.xml` (119 mục,
   bản gốc để ở `scripts/agvn/kirikiri/assets/`), và app báo cho engine ngôn ngữ người chơi chọn trong AGVN Player
   (`AgvnKrkr2Game.localeName`). Ngôn ngữ engine không có chữ (Thái, Indonesia, Filipino) thì menu bằng tiếng Anh.
2. **Mời trong "Tự sửa lỗi" và làm mặc định cho game mới.** Chỉ làm sau khi engine đã chạy tốt trên máy thật, và anh
   quyết.
3. "Xoay dọc", "Tự chạy" và "Lưu nhanh" của app.
4. Phím ngoài các phím ở trên (F1 tới F12, chữ cái): engine không có nút nào còn trống cho chúng, bảng chọn phím không đưa
   ra.
5. Thay FFmpeg 3.3 và các thư viện ảnh bằng bản mới. Phải dựng lại thư viện trên Linux; nếu chọn engine đời mới ở mục dưới
   thì không cần.

## So với krkr2 2.0

`2468785842/krkr2` là engine cùng gốc, viết lại trên SDL3, mã riêng theo MIT, có bản Android arm64. Bản 2.0.0 ra ngày
29/12/2026 và dự án gọi là bản ổn định; trước đó một ngày còn là bản xem trước. Ghi chú của chính bản đó: cảnh nặng còn khựng,
tốc độ trên Android chưa đo, chuột phải bằng nhiều ngón và phím Back cần thử máy, chưa có `process.dll` và `proxyfs.dll`.
[Phiếu 58](https://github.com/2468785842/krkr2/issues/58) còn mở: `TextRender` ngắt dòng giữa từ với chữ Latin, tức là cả
tiếng Việt. Vì vậy chưa đổi engine; phiếu so sánh ở [`phieu-thu-may.md`](./phieu-thu-may.md), lượt 10.

- **Đổi khi:** cả ba game chạy được trên bản mới, không game nào kém bản đang có, và phiếu 58 đã đóng hoặc game có bản dịch
  tiếng Việt không bị ngắt giữa từ.
- **Đổi thế nào:** dựng thư viện từ mã nguồn trên Linux như `scripts/agvn/kirikiri`, làm thành phần tải khi cần
  (`AgvnEnginePart`), giữ engine cũ tới khi bản mới chạy tốt ở máy khách. Phần app (`AgvnKrkr2Game`, `AgvnXp3Lock`, thanh công
  cụ) dùng lại được; `AgvnKrkr2Keys` thì không cần nữa vì SDL3 nghe được bàn phím.

## Thử máy

Cần hai, ba game KiriKiri: một game miễn phí hoặc bản dịch không khoá, một game thương mại.

1. Game không khoá, đang chạy bằng Windows: giữ lâu vào game → "Cách chạy" → có "Chạy nhẹ". Chọn, mở game: vào thẳng
   game, không qua màn chọn thư mục của Kirikiroid2.
2. Chữ, ảnh, nhạc, tiếng, phim mở đầu. Ghi lại thứ nào thiếu hoặc sai. Nếu màn hình đen hoặc app thoát: gửi nhật ký.
3. Lưu và nạp lại; thoát (Back → "Thoát game") rồi mở lại vẫn còn save. Thoát bằng menu của chính game rồi mở lại: đoạn đã đọc
   vẫn tua được. Save của bản Windows có dùng chung được không: ghi lại.
4. Chuyển sang app khác rồi quay lại: game còn đó (có thông báo "đang chạy" của AGVN Player).
5. Đổi lại "Chạy bằng Windows" trong "Cách chạy": game chạy như trước.
6. Game có khoá: "Cách chạy" **không** có "Chạy nhẹ". Game chạy bằng Windows như trước.
7. Một game KiriKiri đang chạy tốt bằng Windows: không thấy gì đổi, không có hộp hỏi nào mới. Thêm một game KiriKiri
   mới: vẫn vào Windows.
8. Tắt mạng rồi mở game bằng "Chạy nhẹ": chạy như thường (engine không dùng mạng).
9. "Cài đặt" → "Giấy phép mã nguồn mở": cuối phần engine có mục KiriKiri.
10. (Từ 0.1.119) App đang để tiếng Việt: menu của engine (Back → "Thanh menu của game") bằng tiếng Việt, đủ dấu, không có ô vuông thay
    chữ. Đổi app sang English rồi mở lại game: menu bằng tiếng Anh.
11. Từng phím trên màn hình: "Tiếp" sang câu sau; "Tua" chạy chữ nhanh, chạm lần nữa thì dừng; "Lịch sử" mở câu cũ; "Esc" và
    "Menu" làm như chuột phải trên máy tính. Phím nào không ăn: "Gửi nhật ký" và gửi `Kirikiroid2Preference.xml` trong thư mục
    game.
12. Bàn phím thật hoặc tay cầm: Enter hoặc A sang câu sau, Ctrl hoặc R1 giữ thì tua, mũi tên chọn được câu trả lời.
13. Chép game ra một bản, xóa một tệp `.ks` hoặc một ảnh trong thư mục `data` của bản chép (game để rời) rồi chơi tới đó: hộp
    của app hiện lỗi gốc, có "Chạy bằng Windows". Bấm "Đóng": game đóng, thư viện không hỏi thêm. "Gửi nhật ký" có
    `loi-game.txt` và `krkr.console.txt`.

## Mã

- `scripts/agvn/kirikiri/`: `build-krkr2.sh`, `deps.sh`, `check.sh`, `licenses.sh`, `apk-assets.py`, `sources.lock`,
  `patches/`, `README.md` (nguồn và giấy phép từng thư viện).
- `app/src/krkr2/java`: mã Java của cocos2d-x và của bản Yuri, giữ tên gói gốc; `app/src/krkr2/NOTICE.md` ghi nguồn
  và những chỗ AGVN sửa. `app/agvn-krkr2.gradle` thêm thư mục này và kiểm `libkrkr2yuri.so` theo `krkr2_so_sha256`.
- `AgvnKrkr2Activity` (mở game, báo app biết lượt chơi kết thúc thế nào), `AgvnKrkr2Host`, `AgvnKrkr2Keys`,
  `AgvnKrkr2Log`, `AgvnKrkr2Game`, `AgvnXp3Lock`, `AgvnXp3`.
- `AgvnHtmlGame.RUNNER_KRKR2`, `AgvnRunMode.lightFor` (cuối danh sách: chỉ "Cách chạy" dùng), `AgvnKeepAlive.Krkr2`.
- Bài thử: `AgvnKrkr2GameTest`, `AgvnKrkr2WiringTest`, `AgvnKrkr2LocaleTest`, `AgvnKrkr2KeysTest` (đọc cả bảng phím trong
  thư viện), `AgvnKrkr2LogTest`.
