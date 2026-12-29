# "Gửi cho AGVN": gửi nhật ký bằng một chạm (C6)

Quyết định của anh Sơn ngày 01/12/2026. Trước đây người chơi bấm "Gửi nhật ký", app lưu một tệp .zip vào Download,
rồi họ phải tự tìm tệp và tự chọn app để gửi. Nhiều người dừng ở bước đó. Giờ hộp "Đã lưu nhật ký" có thêm nút
**"Gửi cho AGVN"**. Nút "Chia sẻ" vẫn còn như cũ.

## Người chơi thấy gì

1. Bấm "Gửi nhật ký" (menu ⋮ của game, trang của game, menu bên khi đang chơi, menu "Chạy nhẹ", hoặc hộp "Tự sửa
   lỗi").
2. Hộp "Đã lưu nhật ký của game vào…" có ba nút: OK, "Gửi cho AGVN", "Chia sẻ".
   Tên tệp chỉ có ngày giờ (`AGVN-nhat-ky-20261229-101500.zip`): người khác mượn máy không thấy tên game. Tên game nằm
   ở dòng đầu của `app/thiet-bi.txt` trong gói.
   Đã từng gửi thì hộp này có thêm mã của 5 nhật ký gửi gần nhất, kèm ngày giờ và tên game (từ 29/12/2026).
3. Bấm "Gửi cho AGVN": app hỏi "Game đang bị gì?", người chơi chọn một dòng trong danh sách của "Tự sửa lỗi" (từ
   29/12/2026). Rồi một hộp nói rõ gói có gì, liệt kê 8 tệp đầu trong gói, và có ô ghi chú không bắt buộc (game
   lỗi gì, liên lạc qua đâu, tối đa 500 ký tự). Bấm huỷ thì không có gì được gửi. Gói lớn hơn 9 MB thì app gửi một
   bản bớt đi: bỏ tệp lớn của lần chơi cũ nhất trước, rồi tới lần kế, cuối cùng mới tới lần mới nhất và logcat. Tệp nhỏ
   (`tom-tat.txt`, `su-kien.txt`…) của mọi lần chơi vẫn còn. Hộp ghi tên các tệp bị bỏ, trong gói gửi đi có
   `app/bo-bot.txt` ghi lại, và gói đầy đủ vẫn ở Download (`AgvnLogFit`).
4. Bấm "Gửi cho AGVN" lần nữa: app gửi, rồi báo "Đã gửi nhật ký cho AGVN" và hiện **mã nhật ký** (6 chữ và số, ví dụ
   `K7M2QX`) với nút "Chép mã". Khi nhờ hỗ trợ, người chơi đưa mã này. App giữ mã ngay khi trạm trả lời
   (`AgvnLogCodes`), nên quên chép, hay xoay máy lúc đang gửi ở Big Picture (màn hình bị tạo lại, hộp này không hiện),
   thì bấm "Gửi nhật ký" lần nữa là thấy lại ở hộp bước 2. Hộp có mã cũng hỏi có xóa tệp vừa gửi khỏi máy
   không: "Giữ lại" (hay nút Back) thì tệp còn nguyên, "Xóa tệp" chỉ xóa đúng tệp đó. Nhật ký của game trong
   `AGVN-Player/logs/` vẫn còn, cần thì gom lại được. Chữ "agvn.io" trong hộp bấm được: mở trang "Hướng dẫn & Hỗ trợ"
   (`https://agvn.io/huong-dan`) bằng trình duyệt của máy. Luật dự án chỉ cho đường dẫn này ở hai chỗ, hộp này và màn
   "Giới thiệu" (`AgvnSiteLink`); màn "Giới thiệu" còn ghi địa chỉ mã nguồn, dạng chữ, không bấm được.
5. Gửi không được: app nói lý do, nhắc tệp vẫn nằm ở Download, và có nút "Chia sẻ" để gửi cách khác. Không hỏi xóa.

Lần cài đầu bị dừng thì dưới lý do cũng có nút "Gửi nhật ký", hộp "Chưa cài xong bộ chạy game" (sau "Cài lại Imagefs",
hoặc khi bản mới nâng bộ hệ thống) cũng vậy. Nút này mở thẳng hộp ghi chú ở bước 3, không hỏi "Game đang bị gì?"; mã
của các gói đã gửi nằm ở cuối hộp đó.
Gói có thêm `cai-dat.txt`: mỗi lần cài ghi chỗ trống của máy, từng phần đã bung và lý do dừng. Khi người chơi chưa cho
app quyền đọc tệp, gói nằm trong `Android/data/com.agvn.player/files` thay vì Download.

## Thứ được gửi, và gửi đi đâu

- **Chỉ khi người chơi bấm.** App không tự gửi gì, kể cả khi game văng.
- **Gói .zip** đúng như tệp trong Download: nhật ký các lần chơi của game đó, `app/logcat.txt`, `app/thiet-bi.txt` (tên
  máy, Android, GPU, RAM), nhật ký của engine và của game. Không có ảnh hay tệp nào khác trên máy.
- **Thông tin riêng bị lọc trước khi vào gói** (từ 29/12/2026, `AgvnLogPrivacy`): mọi tệp, của app, Wine hay game, đều đi qua
  một chỗ lọc, ở cả "Gửi nhật ký" của game lẫn gói của Cài đặt và của hộp báo app bị tắt. Trong gói, chỗ bị lọc ghi:
  `<email>`, `<account>` (tên tài khoản trên máy), `<ip>`, `<mac>`, `<login>` và `<token>` (phần đăng nhập, mã trong địa chỉ
  web), `<user>` (tên người dùng trong `C:\Users\…`, `/home/…`, `/Users/…`: thường là máy tính của người làm game).
  - Thứ cần để sửa lỗi còn nguyên: đường dẫn trong game, tên driver, mã lỗi, số phiên bản, cổng của chính máy
    (`127.0.0.1`), thư mục người dùng của Wine (`xuser`). Bốn số như `31.0.15.123` thường là phiên bản: app chỉ coi là địa
    chỉ mạng khi nó thuộc mạng trong nhà (`192.168…`), có cổng đi kèm, hoặc đứng sau một từ như "address", "connect to".
  - Nhật ký gốc trong `AGVN-Player/logs/` trên máy không đổi. Ghi chú người chơi tự gõ khi gửi cũng không bị lọc (họ có
    thể ghi cách liên lạc).
  - Chữ sao chép qua lại với Wine và địa chỉ web game mở thì app không ghi vào nhật ký nào.
- **Mấy dòng kèm theo** để đọc nhanh trong kênh: tên game, phiên bản app, tên máy và bản Android, ghi chú (mở đầu là
  điều người chơi chọn ở "Game đang bị gì?", luôn bằng tiếng Việt).
- **Bản tóm tắt chữ** (`AgvnLogSummary`, tối đa 1500 ký tự), để người hỗ trợ và bot hỗ trợ đọc được mà không cần mở
  .zip. Mọi dòng đều lấy từ gói: chip, GPU, RAM; lần chơi mới nhất kết thúc thế nào, lỗi game báo, 5 sự kiện đáng ngờ
  cuối cùng trong `su-kien.txt`; với gói gửi lúc cài app thì 3 dòng cuối của `cai-dat.txt`.
- **Mã nhật ký:** trạm tạo mã cho mỗi gói, ghi vào tin trong kênh ("Mã nhật ký: K7M2QX") và trả về cho app. Khách đưa mã
  thì tìm mã đó trong ô tìm kiếm của kênh là ra đúng tin.
- **Nơi nhận:** `https://nhat-ky.agvn.io/`, một trạm trung chuyển trên Cloudflare của anh Sơn. Trạm chuyển gói vào một
  kênh Discord. Trạm không lưu gì. Cách dựng trạm:
  [`tools/agvn/nhat-ky-worker/README.md`](../../tools/agvn/nhat-ky-worker/README.md).
- **Hộp gửi nói rõ điều đó** (từ 29/12/2026, `agvn_logs_to_agvn_message`, sáu thứ tiếng): gói, bản tóm tắt và ghi chú vào
  kênh nhận nhật ký của nhóm hỗ trợ AGVN trên Discord, nhóm đọc ở đó để tìm lỗi; muốn xóa gói đã gửi thì nhắn cho AGVN mã
  nhật ký.
- **Giữ bao lâu: anh Sơn chưa chốt.** Discord không tự xóa tin cũ, nên hộp gửi không hứa số ngày nào. Chốt được hạn và có
  cách xóa đúng hạn thì thêm một câu vào chuỗi trên, ở cả sáu thứ tiếng.
- **Không có khoá hay token nào trong APK.** Địa chỉ webhook của Discord là bí mật của trạm. Ai mở APK ra cũng chỉ thấy
  địa chỉ trạm, mà trạm chỉ nhận tệp .zip tối đa 9 MB, mỗi giờ 30 lần từ một địa chỉ mạng và 200 lần từ mọi nơi.

## Khi gửi không được

| App nói | Nguyên nhân |
|---|---|
| không có mạng, hoặc không tới được agvn.io | Máy mất mạng, hoặc trạm chưa dựng hay đang tắt |
| tệp nhật ký lớn hơn 9 MB | Discord chỉ nhận tệp tới 10 MB. App bỏ bớt tệp cũ, tệp lớn trước khi gửi, nên câu này chỉ hiện khi bỏ hết tệp lớn mà vẫn quá cỡ, hoặc không đọc được gói |
| vừa có quá nhiều nhật ký được gửi tới, hãy thử lại sau một giờ | Quá 30 lần một giờ từ một địa chỉ mạng (nhiều máy dùng chung 4G hay Wi-Fi có thể chung một địa chỉ), hoặc quá 200 lần một giờ cho cả trạm |
| trạm nhận nhật ký báo lỗi 502 | Discord từ chối hoặc không tới được Discord |
| trạm nhận nhật ký báo lỗi 503 | Trạm chưa có bí mật `DISCORD_WEBHOOK` |

## Mã

- `agvn/AgvnLogSend.java`: hộp hỏi, việc gửi, lý do lỗi. `agvn/AgvnLogShare.java`: thêm nút vào hộp "Đã lưu nhật ký".
  `agvn/AgvnSetupLogs.java`: nút khi app chưa cài xong. `agvn/AgvnLogFit.java`: bớt gói quá cỡ.
  `agvn/AgvnLogPrivacy.java`: lọc thông tin riêng. `agvn/AgvnLogSummary.java`: bản tóm tắt chữ. `agvn/AgvnLogSent.java`: hộp có mã sau khi gửi.
  `agvn/AgvnLogCodes.java`: mã của các gói gửi gần nhất (`files/agvn/log-codes.properties`).
  `agvn/AgvnSiteLink.java`: chữ "agvn.io" bấm được.
  `agvn/AgvnLightLog.java`: nhật ký riêng của từng game "Chạy nhẹ" (xem `tu-sua-loi.md`, mục "Game HTML không có chữ").
- `tools/agvn/nhat-ky-worker/worker.mjs`: trạm. Thử bằng `node tools/agvn/tests/nhat_ky_worker_sim.mjs`.
- Test: `AgvnLogPrivacyTest`, `AgvnLogSendTest`, `AgvnLogShareTest`, `AgvnLogFitTest`, `AgvnLogSummaryTest`, `AgvnLogCodesTest`,
  `AgvnLightLogTest`, `AgvnSiteLinkTest`.

## Thứ tự phát hành

**Dựng trạm trước, ra bản app sau.** Bản app có nút mà trạm chưa có thì người chơi bấm sẽ gặp "không tới được
agvn.io" (họ vẫn còn nút "Chia sẻ"). Lần có mã nhật ký cũng vậy: đưa `worker.mjs` mới lên trạm trước. App cũ gửi tới
trạm mới vẫn chạy như trước (không hiện mã). App mới gửi tới trạm cũ vẫn gửi được, chỉ không có mã và bản tóm tắt.

## Thử máy

1. Dựng trạm theo README. Mở `https://nhat-ky.agvn.io/` bằng trình duyệt: hiện dòng "AGVN Player: trạm nhận nhật ký".
2. Menu ⋮ của một game đã chơi → "Gửi nhật ký": hộp có ba nút OK, "Gửi cho AGVN", "Chia sẻ".
3. "Gửi cho AGVN": app hỏi "Game đang bị gì?". Chọn một dòng: hộp ghi tên gói, gói đi đâu, xin xóa thế nào, danh sách
   tệp, ô ghi chú. Bấm huỷ ở một trong hai hộp: kênh Discord không có tin mới.
4. Gõ ghi chú tiếng Việt có dấu kèm `@everyone`, bấm gửi: app báo đã gửi và hiện mã 6 chữ. "Chép mã" rồi dán vào ô tìm
   kiếm của kênh Discord: ra đúng một tin gồm tên game, mã, bản app, tên máy, ghi chú (mở đầu bằng dòng vừa chọn), bản
   tóm tắt trong khung chữ, không nhắc tên ai, kèm tệp .zip mở ra được. Đổi app sang tiếng Anh, gửi lại: dòng vừa chọn
   trong tin vẫn là tiếng Việt.
   Đóng hộp mà không chép mã, bấm "Gửi nhật ký" lần nữa: hộp "Đã lưu nhật ký" có mã đó. Ở Big Picture, xoay máy lúc đang
   gửi: hộp mã không hiện, nhưng bấm "Gửi nhật ký" lần nữa thì thấy mã của gói vừa gửi.
   Hộp có mã: bấm "Xóa tệp", mở Quản lý tệp xem Download: tệp vừa gửi đã mất, tệp khác còn nguyên. Gửi lần nữa rồi
   bấm "Giữ lại": tệp vẫn còn, tên tệp chỉ có ngày giờ.
   Bấm chữ "agvn.io" trong hộp đó, rồi trong menu ☰ → "Giới thiệu": trình duyệt mở trang "Hướng dẫn & Hỗ trợ", quay lại app
   thì hộp vẫn còn. Tắt mạng rồi bấm lại: trình duyệt báo mất mạng, app không văng.
5. Tắt mạng rồi gửi: app báo "không có mạng…", không hỏi xóa, tệp vẫn ở Download, nút "Chia sẻ" mở bảng chia sẻ.
6. Gửi 7 lần liền từ một mạng: lần nào cũng tới kênh.
7. Đang chơi game "Chạy nhẹ" (Ren'Py hoặc RPG Maker): menu → "Gửi nhật ký" → hỏi "Game đang bị gì?", gửi được, hiện mã,
   đóng hộp thì game chạy tiếp.
8. Xoay ngang máy, mở hộp ghi chú, bật bàn phím: vẫn cuộn được để thấy nút gửi.
9. "Chia sẻ" vẫn chạy như trước.
10. Cài mới app trên máy còn trống dưới 2 GB: màn hình đầu nói app cần bao nhiêu và máy còn bao nhiêu. Chưa bấm "Cho
    phép", bấm "Gửi nhật ký": hộp liệt kê `cai-dat.txt`, gửi được. Bấm "Gửi nhật ký" lần nữa: cuối hộp có mã vừa nhận.
    Tắt mạng gửi lại: nút "Chia sẻ" mở được gói.
11. Bật "Chia sẻ bộ nhớ tạm Android với Wine", sao chép một câu có một địa chỉ email, mở game Windows, dán câu đó trong
    game, rồi "Gửi nhật ký". Mở gói, tìm câu đó và email đó trong mọi tệp: không có. `app/thiet-bi.txt`,
    `su-kien.txt`, `tom-tat.txt` vẫn đủ phiên bản driver, đường dẫn và mã lỗi.
