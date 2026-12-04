# Engine KiriKiri riêng (B5): chạy visual novel KiriKiri không cần Windows

Mục B5 của [`hoc-tu-app-khac.md`](./hoc-tu-app-khac.md). Anh Sơn quyết ngày 02/12/2026: dùng nguyên bản
`YuriSizuku/Kirikiroid2Yuri` ("Bản Yuri nguyên vẹn: nhanh nhất, lấy cái này"). Giấy phép và điều kiện:
[`LICENSES.md`](./LICENSES.md), mục "Xét từng món".

## Đang ở đâu (02/12/2026)

| Phần | Trạng thái |
|---|---|
| 1. Dựng engine cho Android arm64 từ mã nguồn | **Xong.** `scripts/agvn/kirikiri/build-krkr2.sh`, nguồn ghim trong `sources.lock`. Ra `libkrkr2yuri.so` 27,7 MB |
| 2. Cắt những thứ app không được có | **Xong**, trong `patches/0001-agvn-player.patch`; `check.sh` kiểm lại mỗi lần dựng |
| 3. App tự kiểm tra game có khoá không | **Xong**, có bài thử: `AgvnXp3Lock`, `AgvnKrkr2Game` |
| 4. Phần app, bản đầu: người chơi tự chọn trong "Cách chạy" | **Xong**: `AgvnKrkr2Activity`, tiến trình riêng `:krkr2`, mã Java của engine ở `app/src/krkr2` |
| 5. Chạy trên máy thật | **Chưa.** Ở đây chỉ dựng, liên kết và biên dịch được; engine cần màn hình và OpenGL ES của điện thoại |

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

## Bản đầu chưa có gì

1. **Thanh công cụ và phím ảo của AGVN** (`AgvnLightTools`). Game chơi bằng chạm, theo cách của engine; menu là menu
   của engine (nút Back của máy).
2. ~~Chữ tiếng Việt cho menu của engine.~~ **Có từ 03/12/2026** (bản 0.1.119), chưa thử máy: tệp
   `locale/vi_vn.xml` (119 mục, bản gốc để ở `scripts/agvn/kirikiri/assets/`), và app báo cho engine ngôn ngữ người
   chơi chọn trong AGVN Player (`AgvnKrkr2Game.localeName`). Ngôn ngữ engine không có chữ (Thái, Indonesia, Filipino)
   thì menu bằng tiếng Anh. Không phải dựng lại thư viện: engine tự tìm tệp theo tên ngôn ngữ.
3. **Nhận ra game dừng vì lỗi.** Engine tự hiện hộp báo lỗi của nó rồi thoát; app chưa phân biệt với thoát thường, nên
   chưa tự mời "Chạy bằng Windows". Người chơi đổi lại trong "Cách chạy". Engine sập hẳn thì app biết (như các "Chạy
   nhẹ" khác).
4. **Mời trong "Tự sửa lỗi" và làm mặc định cho game mới.** Chỉ làm sau khi engine đã chạy tốt trên máy thật, và anh
   quyết.
5. **Nhật ký riêng của engine trong "Gửi nhật ký".** Lỗi của engine hiện có trong nhật ký của máy (logcat).
6. Thay FFmpeg và các thư viện ảnh bằng bản mới.

## Thử máy

Cần hai, ba game KiriKiri: một game miễn phí hoặc bản dịch không khoá, một game thương mại.

1. Game không khoá, đang chạy bằng Windows: giữ lâu vào game → "Cách chạy" → có "Chạy nhẹ". Chọn, mở game: vào thẳng
   game, không qua màn chọn thư mục của Kirikiroid2.
2. Chữ, ảnh, nhạc, tiếng, phim mở đầu. Ghi lại thứ nào thiếu hoặc sai. Nếu màn hình đen hoặc app thoát: gửi nhật ký.
3. Lưu và nạp lại; thoát (Back → menu của engine → thoát) rồi mở lại vẫn còn save. Save của bản Windows có dùng
   chung được không: ghi lại.
4. Chuyển sang app khác rồi quay lại: game còn đó (có thông báo "đang chạy" của AGVN Player).
5. Đổi lại "Chạy bằng Windows" trong "Cách chạy": game chạy như trước.
6. Game có khoá: "Cách chạy" **không** có "Chạy nhẹ". Game chạy bằng Windows như trước.
7. Một game KiriKiri đang chạy tốt bằng Windows: không thấy gì đổi, không có hộp hỏi nào mới. Thêm một game KiriKiri
   mới: vẫn vào Windows.
8. Tắt mạng rồi mở game bằng "Chạy nhẹ": chạy như thường (engine không dùng mạng).
9. "Cài đặt" → "Giấy phép mã nguồn mở": cuối phần engine có mục KiriKiri.
10. (Từ 0.1.119) App đang để tiếng Việt: menu của engine (nút Back) bằng tiếng Việt, đủ dấu, không có ô vuông thay
    chữ. Đổi app sang English rồi mở lại game: menu bằng tiếng Anh.

## Mã

- `scripts/agvn/kirikiri/`: `build-krkr2.sh`, `deps.sh`, `check.sh`, `licenses.sh`, `apk-assets.py`, `sources.lock`,
  `patches/`, `README.md` (nguồn và giấy phép từng thư viện).
- `app/src/krkr2/java`: mã Java của cocos2d-x và của bản Yuri, giữ tên gói gốc; `app/src/krkr2/NOTICE.md` ghi nguồn
  và những chỗ AGVN sửa. `app/agvn-krkr2.gradle` thêm thư mục này và kiểm `libkrkr2yuri.so` theo `krkr2_so_sha256`.
- `AgvnKrkr2Activity` (mở game, báo app biết lượt chơi kết thúc thế nào), `AgvnKrkr2Game`, `AgvnXp3Lock`, `AgvnXp3`.
- `AgvnHtmlGame.RUNNER_KRKR2`, `AgvnRunMode.lightFor` (cuối danh sách: chỉ "Cách chạy" dùng), `AgvnKeepAlive.Krkr2`.
- Bài thử: `AgvnKrkr2GameTest`, `AgvnKrkr2WiringTest`, `AgvnKrkr2LocaleTest`.
