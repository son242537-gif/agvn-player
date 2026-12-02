# Engine KiriKiri riêng (B5): chạy visual novel KiriKiri không cần Windows

Mục B5 của [`hoc-tu-app-khac.md`](./hoc-tu-app-khac.md). Anh Sơn quyết ngày 02/12/2026: dùng nguyên bản
`YuriSizuku/Kirikiroid2Yuri` ("Bản Yuri nguyên vẹn: nhanh nhất, lấy cái này"). Giấy phép và điều kiện:
[`LICENSES.md`](./LICENSES.md), mục "Xét từng món".

## Đang ở đâu (02/12/2026)

| Phần | Trạng thái |
|---|---|
| 1. Dựng engine cho Android arm64 từ mã nguồn | **Xong.** `scripts/agvn/kirikiri/build-krkr2.sh`, nguồn ghim trong `sources.lock`. Ra `libkrkr2yuri.so` 27,7 MB |
| 2. Cắt những thứ app không được có | **Xong**, trong `patches/0001-agvn-player.patch`, và `check.sh` kiểm lại mỗi lần dựng |
| 3a. App tự kiểm tra game có khoá không | **Xong**, có bài thử: `AgvnXp3Lock`, `AgvnKrkr2Game` (chưa nơi nào gọi) |
| 3b. Phần app còn lại: mã Java của engine, activity, cách chạy "Chạy nhẹ" | **Chưa làm** (mục "Việc còn lại") |
| 4. Chạy trên máy thật | **Chưa.** Ở đây chỉ dựng và liên kết được |

Thư viện **chưa** nằm trong `app/src/main/jniLibs`, nên APK chưa đổi gì. Nó vào APK cùng lúc với phần 3b. Mọi thứ của
B5 nằm trên nhánh `agvn/p102-kirikiri`, **chưa gộp** vào nhánh phát hành.

## Điều em phải báo anh về bản Yuri

Dùng nguyên bản thì nhanh, nhưng trong mã của họ có mấy thứ trái luật cứng của app. Em đã cắt, và ghi rõ ở đây vì
anh nói "nguyên vẹn":

1. **Bản gốc gửi tệp báo lỗi ra máy chủ của người khác.** Mỗi lần mở, nó gửi các tệp crash đã lưu tới
   `avgfun.net/upload_dump.php`. Luật cứng 3 của mình: app không tự gửi gì đi. Em bỏ hẳn phần này và bộ ghi crash.
2. **Nút mở trang web bên ngoài** (`zeas2.github.io`, "thư viện bản vá"). Em cho nút không làm gì.
3. **Mã unRAR** (giấy phép không đi cùng GPL). Em thay bằng bộ đọc RAR của libarchive.
4. Phần "dịch ngược" mà README của họ nhắc: em giữ nguyên như anh quyết.

Ngoài ra anh nên biết:

- **Thư viện bên trong khá cũ**: FFmpeg 3.3 (năm 2017) và bộ đọc ảnh của cocos2d-x (năm 2019), do engine viết cho
  đúng các bản đó. Chúng có lỗi bảo mật đã biết khi đọc tệp cố tình làm hỏng. Engine chỉ đọc tệp của game người chơi
  tự thêm, nên rủi ro thấp, nhưng nên thay dần sau khi engine chạy được.
- **Giao diện menu của engine lấy từ APK phát hành của họ** (ảnh, chữ, tệp bố cục), vì công cụ làm ra chúng chỉ chạy
  trên PC. Script chỉ lấy tệp dữ liệu, không lấy mã hay thư viện nào từ APK đó.
- **APK sẽ nặng thêm khoảng 14 MB** (thư viện 11 MB sau khi nén, phông chữ 3 MB). Nếu anh muốn giữ APK nhẹ, engine
  này chuyển được sang "tải khi cần" như Proton 11.
- **Engine chỉ chạy game không khoá.** Game thương mại có khoá XP3 riêng sẽ không chạy; app không kèm khoá nào. Game
  cần plugin `.dll` riêng (ngoài các plugin phổ biến engine đã có sẵn) cũng không chạy. Những game đó vẫn chạy bằng
  Windows như bây giờ.

## Việc còn lại (phần 3), theo thứ tự

1. **Mã Java của engine vào app**, giữ đúng tên gói vì thư viện gọi theo tên:
   - `org.cocos2dx.lib.*` từ cocos2d-x 3.17.2 (`cocos/platform/android/java/src`, MIT). **Không lấy**
     `Cocos2dxDownloader`, `Cocos2dxHttpURLConnection`, `Cocos2dxWebView*`, `Cocos2dxVideo*`: không có chúng thì phần
     mạng còn sót trong thư viện không thể chạy.
   - `org.tvp.kirikiri2.KR2Activity` và `MediaStoreHack` từ `project/android/app/java` của bản Yuri, thêm hàm tĩnh
     `getStartupPath()` trả về tệp khởi động của game (bản vá phía C++ đã gọi sẵn hàm này), bỏ phần xin quyền
     `READ_PHONE_STATE`.
   - Thư viện được nạp theo tên trong `onLoadNativeLibraries()`; activity của AGVN ghi đè để nạp `krkr2yuri`.
2. **Activity của AGVN** (`AgvnKrkr2Activity`), tiến trình riêng `:krkr2`, màn ngang, như `AgvnEasyRpgActivity`.
3. **Nhận game: đã xong** (`AgvnKrkr2Game.canRun`, `AgvnXp3Lock.check`, bài thử `AgvnKrkr2GameTest`). Game chạy
   được bằng engine riêng khi có `data.xp3` chứa `startup.tjs` (hoặc thư mục `data/startup.tjs`), và **không gói
   `.xp3` nào của nó bị khoá**. App kiểm ngay trên máy: đọc mục lục từng gói, giải nén vài tệp nhỏ nhất và so với mã
   kiểm (Adler-32) KiriKiri ghi sẵn trong mục lục; lệch là gói có khoá, game ở lại Windows. Không đoán theo tên
   game. Việc còn lại là gọi hàm này ở mục 4.
4. **Cách chạy**: thêm `RUNNER_KRKR2` vào `AgvnHtmlGame`; `AgvnRunMode`; "Cách chạy" của game; và một cách sửa trong
   "Tự sửa lỗi" cho game KiriKiri đang lỗi trên Windows. **Game mới thêm vẫn vào Windows như cũ** cho tới khi engine
   đã chạy tốt trên máy thật; khi đó anh quyết có cho nó làm mặc định hay không.
5. Assets vào `app/src/main/assets/agvn/krkr2/`, thư viện vào `jniLibs` với SHA-256 trong `scripts/agvn/pins.txt`,
   tệp giấy phép `krkr2-license.txt` cho màn "Giấy phép mã nguồn mở".
6. Chữ tiếng Việt cho menu của engine (`locale/`), nút quay về thư viện, nhật ký của engine vào "Gửi nhật ký".

## Thử máy (khi phần 3 xong)

Cần hai, ba game KiriKiri: một game miễn phí hoặc bản dịch không khoá, một game thương mại.

1. Game không khoá: "Cách chạy" có "Chạy nhẹ". Chọn, mở game: vào thẳng game, không qua màn chọn thư mục.
2. Chữ, ảnh, nhạc, tiếng, phim mở đầu. Ghi lại thứ nào thiếu.
3. Lưu và nạp lại; thoát rồi mở lại vẫn còn save. Save của bản Windows có dùng chung được không: ghi lại.
4. Game có khoá: app không mời "Chạy nhẹ", game chạy bằng Windows như trước.
5. Một game KiriKiri đang chạy tốt bằng Windows: không thấy gì đổi, không có hộp hỏi nào mới.
6. Tắt mạng rồi mở game: chạy như thường (engine không dùng mạng).
