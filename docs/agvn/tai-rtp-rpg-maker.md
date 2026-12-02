# Tải RTP của RPG Maker từ trang của hãng (C4)

Làm ngày 02/12/2026 ([`hoc-tu-app-khac.md`](./hoc-tu-app-khac.md), mục C4), trên nhánh `agvn/p98-rtp`. Chưa thử trên
máy thật.

## Vì sao

Game RPG Maker XP, VX và VX Ace thường không kèm hình và nhạc mặc định, mà dùng chung một gói gọi là RTP. Trên PC
người chơi cài RTP một lần. Trên điện thoại, đến giờ app chỉ báo "chép thư mục RTP từ máy tính vào
`AGVN-Player/RTP/<tên>`", và phần lớn người chơi không có máy tính để chép.

Hãng cho tải RTP miễn phí để chơi game, nhưng cấm người khác phát lại. Vì vậy app không gói RTP, mà tải thẳng từ
trang của hãng khi người chơi đồng ý.

## Người chơi thấy gì

1. Game "Chạy nhẹ" dừng vì thiếu file, và máy chưa có RTP mà game ghi trong `Game.ini`. Hộp báo lỗi có nút
   **"Tải RTP (23 MB)"** (dung lượng theo từng gói), cạnh "Chạy bằng Windows" và "Đóng".
2. Bấm: app hiện **giấy phép của hãng** (nguyên văn tiếng Anh, lấy từ trang của hãng), phía trên có vài dòng giải thích
   bằng ngôn ngữ của app. Máy đang dùng dữ liệu di động thì có thêm một dòng báo. Nút "Đồng ý và tải" và "Hủy".
3. "Đồng ý và tải": hộp tiến độ "Đã tải … / …", rồi "Đang cài … / …". Có nút "Hủy".
4. Xong: "Đã cài RTP … Hãy mở lại game." Bấm OK thì màn game đóng. Mở lại: game có RTP.

- Chưa bấm "Đồng ý và tải" thì app không tải gì.
- "Hủy", hoặc tải hỏng: quay lại hộp báo lỗi cũ. Phần đã tải được giữ, lần sau tải tiếp.
- Cài một lần dùng cho mọi game cần gói đó. Game đã có RTP thì không bao giờ thấy nút này.

## Ba gói app biết

| Game | Tên RTP trong `Game.ini` | Tệp của hãng | Tải | Sau khi cài |
|---|---|---|---|---|
| RPG Maker XP | `Standard` | `xp_rtp104e.exe` | 23 MB | 21 MB, 881 tệp |
| RPG Maker VX | `RPGVX` | `vx_rtp102e.zip` | 37 MB | 41 MB, 440 tệp |
| RPG Maker VX Ace | `RPGVXAce` | `RPGVXAce_RTP.zip` | 195 MB | 203 MB, 779 tệp |

- Địa chỉ: `https://assets.rpgmakerweb.com/<tệp>`, là đường tải trên trang chính thức
  `https://www.rpgmakerweb.com/run-time-package`. App không tải RTP từ nơi nào khác (`AgvnRtpRecipe.HOST`).
- Game ghi tên RTP khác (bản tiếng Nhật, RTP của bên thứ ba) thì không có nút tải, app báo cách chép như cũ.
- RPG Maker 2000 và 2003 chưa làm: app chưa chạy được hai loại game này bằng "Chạy nhẹ" (mục B4).
- Game đang "Chạy bằng Windows" mà thiếu RTP: chưa có nút này. RTP tải về nằm ở `AGVN-Player/RTP`, nơi Wine không tìm.

## Cách làm

Tệp của hãng là bộ cài cho Windows (Inno Setup). App **không chạy bộ cài**, chỉ đọc nó như một tệp nén:

- Bộ cài giữ mọi tệp trong một luồng nén LZMA. Với mỗi bộ cài, app có sẵn một "công thức"
  (`assets/agvn/rtp/xp.txt`, `vx.txt`, `ace.txt`): luồng nằm ở đâu, và từng tệp hình, nhạc, phông nằm ở đoạn nào của
  luồng, kèm CRC-32.
- App chỉ dùng công thức cho đúng tệp đó: tải xong app so dung lượng và SHA-256 với số trong công thức. Sai thì xóa và
  báo, không giải nén.
- Khi giải nén, từng tệp được so CRC-32. Tệp ra thư mục tạm `AGVN-Player/RTP/<tên>.part` trước, đủ hết mới đổi tên,
  nên RTP dở dang không bao giờ bị coi là RTP đủ.
- Thư viện Windows của trình chơi RPG Maker nằm trong bộ cài (`RGSS*.dll`) app không lấy ra: mkxp-z không cần.
- Thư mục `AGVN-Player/RTP/<tên>` đã có sẵn tệp của người chơi: app chỉ thêm tệp còn thiếu, không ghi đè.
- Xong thì xóa bộ cài đã tải (nằm trong `files/agvn-rtp` của app). Trước khi tải, app kiểm máy còn đủ chỗ cho cả bộ
  cài lẫn RTP sau khi cài, cộng 64 MB dư.
- Việc tải chạy khi hộp tiến độ đang mở. Người chơi rời app giữa chừng thì Android có thể dừng nó; phần đã tải vẫn
  còn, lần sau tải tiếp.
- App chỉ gửi tên "AGVN-Player" khi tải, không gửi gì về máy. Đứt mạng thì tự thử lại 5 lần và tải tiếp từ chỗ dở.

Nếu hãng đổi tệp trên trang: SHA-256 không còn khớp, app báo "Tệp tải về không phải bản RTP mà app biết" và không cài.
Khi đó làm lại công thức (mục dưới) và ra bản app mới.

## Giấy phép

Ghi ở [`LICENSES.md`](./LICENSES.md), mục "Xét từng món". Tóm tắt: hãng cho dùng RTP miễn phí để chơi game làm bằng
RPG Maker, cấm bán, phát lại, và cấm dịch ngược. App không phát lại (mỗi máy tự tải từ hãng), người chơi đọc và đồng ý
giấy phép trước khi tải, và app chỉ lấy tệp dữ liệu ra khỏi bộ cài chứ không dịch ngược chương trình nào.

## Làm lại công thức (khi hãng đổi tệp)

Cần `innoextract` trên máy dựng. Không chạy tệp nào tải về.

```bash
python3 scripts/agvn/rtp/make-recipe.py xp Standard xp_rtp104e.exe app/src/main/assets/agvn/rtp/xp.txt
python3 scripts/agvn/rtp/make-recipe.py vx RPGVX vx_rtp102e.zip RPGVX_RTP/Setup.exe app/src/main/assets/agvn/rtp/vx.txt
python3 scripts/agvn/rtp/make-recipe.py ace RPGVXAce RPGVXAce_RTP.zip RTP100/Setup-1.bin,RTP100/Setup.exe \
    app/src/main/assets/agvn/rtp/ace.txt
```

- Công cụ giải nén bộ cài bằng `innoextract`, rồi tìm từng tệp trong luồng LZMA. Mỗi dòng của công thức vì vậy đã
  được so với kết quả của `innoextract`, từng byte.
- Sau đó sửa ba dòng `rtp_*_sha256` trong `scripts/agvn/pins.txt`, và chạy test với bộ cài thật:

  ```bash
  AGVN_RTP_DOWNLOADS=/thư/mục/chứa/ba/tệp ./gradlew testReleaseUnitTest --no-daemon --tests '*AgvnRtpUnpackTest'
  ```

  Không đặt `AGVN_RTP_DOWNLOADS` thì test này tự bỏ qua. Đã chạy ngày 02/12/2026 với ba tệp tải từ trang của hãng: cả
  ba giải nén đúng.

## Thử máy

Cần một game XP, một game VX hoặc VX Ace không kèm RTP (thư mục game không có `Graphics/Titles` hay `Audio/BGM` đầy
đủ), và máy chưa có `AGVN-Player/RTP/<tên>`.

1. Mở game: hộp lỗi có nút "Tải RTP (…)". Bấm: thấy giấy phép tiếng Anh, cuộn được. Bấm "Hủy": về lại hộp lỗi.
2. Bấm lại, "Đồng ý và tải": tiến độ chạy, rồi "Đang cài". Xong báo "Đã cài RTP". Mở lại game: vào được, có hình và
   nhạc của RTP.
3. Mở game thứ hai cùng loại: vào thẳng, không hỏi gì.
4. Đang tải gói VX Ace (195 MB) thì tắt Wi-Fi 10 giây rồi bật lại: tải tiếp, không về 0.
5. Tắt mạng rồi bấm tải: báo "không có mạng, hoặc không tới được trang của RPG Maker". Bật mạng, bấm lại: tải tiếp.
6. Bấm "Hủy" giữa chừng: về hộp lỗi. Bấm tải lại: tiếp từ chỗ dở.
7. Sau khi cài: `AGVN-Player/RTP/Standard` (hoặc `RPGVX`, `RPGVXAce`) có `Graphics` và `Audio`; không còn thư mục
   `.part`; thư mục `files/agvn-rtp` của app không còn tệp lớn.
8. Game XP, VX, VX Ace có kèm RTP sẵn: mở như cũ, không thấy gì mới.

## Mã

- `AgvnRtpRecipe`: đọc công thức, từ chối đường dẫn ra ngoài thư mục RTP.
- `AgvnRtpUnpack`: giải nén theo công thức bằng `LZMAInputStream` của xz-java (đã có sẵn trong app).
- `AgvnRtp`: gói nào ứng với game nào, tải (dùng `AgvnPartFetch`), kiểm, giải nén, xóa bộ cài.
- `AgvnRtpDialog`: hộp giấy phép, hộp tiến độ, lý do lỗi.
- Chỗ nối: `AgvnRgssFailure.ask` và `AgvnRgssFailure.message`.
- Test: `AgvnRtpUnpackTest` (bộ cài tự làm trong test, và bộ cài thật khi có), `AgvnRtpTest` (tải từ máy chủ giả: đứt
  mạng, tệp sai, từ chối, hủy, giải nén hỏng thì giữ bộ cài).
- `scripts/agvn/rtp/make-recipe.py`: công cụ làm công thức.
