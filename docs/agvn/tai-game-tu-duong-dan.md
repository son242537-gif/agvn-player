# "Tải game từ đường dẫn": app tự tải game từ Pixeldrain (C3)

Làm ngày 01/12/2026, từ việc học app khác ([`hoc-tu-app-khac.md`](./hoc-tu-app-khac.md), mục C3). Chưa thử trên máy
thật.

## Vì sao

Trên agvn.io, mỗi game có các dòng tải: Pixel, Drive, Buzz, MediaFire. Bấm vào một dòng thì ra đường dẫn tới nơi
giữ tệp. Trước đây người chơi tải bằng trình duyệt. Tệp vài GB, mạng điện thoại hay đứt, và nhiều trình duyệt tải
lại từ đầu. Tệp tải hỏng thì tới lúc giải nén mới biết.

Giờ app tự tải được tệp ở **Pixeldrain**: đứt mạng thì tải tiếp, tải xong thì so với dung lượng và mã SHA-256 mà
Pixeldrain công bố, rồi giải nén luôn.

## Vì sao bản đầu chỉ có Pixeldrain

Không phải ba nơi kia "không thể". Mỗi nơi vướng một chuyện khác nhau. Em kiểm ngày 01/12/2026 từ máy chủ, bằng
tài liệu công khai của họ và các địa chỉ công khai, chưa có đường dẫn game thật nào của AGVN ở ba nơi này.

| Nơi giữ tệp | App tự tải | Điều đã kiểm |
|---|---|---|
| Pixeldrain | Có | Có địa chỉ tải thẳng cho mọi người, tải tiếp được, cho biết dung lượng và SHA-256 |
| Google Drive | Chưa, làm được | Có địa chỉ tải thẳng của Google cho tệp chia sẻ công khai. Xem dưới |
| MediaFire | Không | Tài liệu của MediaFire: muốn lấy đường tải thẳng phải có `session_token`, tức là đăng nhập tài khoản |
| Buzz (buzzheavier) | Không | Trang trả về màn kiểm tra "Just a moment…" của Cloudflare cho mọi thứ không phải trình duyệt |

- **Google Drive:** làm được mà không cần tài khoản. Hai điều kém Pixeldrain:
  - Không có SHA-256 nếu không dùng khóa API của Google. App chỉ so được dung lượng; tệp hỏng thì bước giải nén vẫn
    bắt được nhờ mã kiểm của tệp nén.
  - Tệp nhiều người tải bị Google khóa khoảng một ngày ("quá nhiều người đã tải tệp này"). App không vượt được, chỉ
    báo lại.
  - Còn thiếu: một đường dẫn Drive thật của một game AGVN để thử trước khi đưa vào app.
- **MediaFire:** có hai đường, cả hai đều không hợp luật của app.
  - Đường chính thức (`file/get_links.php`) cần đăng nhập. Người chơi không có tài khoản, và luật cấm để mật khẩu hay
    token của anh trong APK.
  - Đường không chính thức là giả làm trình duyệt để đọc trang có quảng cáo của họ rồi lấy địa chỉ nút tải. Trang đổi
    là hỏng, và đó là lấy tệp theo cách họ không cho phép.
  - Phần hỏi thông tin tệp (`file/get_info.php`: tên, dung lượng, mã băm) thì không cần tài khoản.
- **Buzz:** chưa thấy cách nào cho một chương trình không phải trình duyệt. Trang tài liệu cho lập trình viên của họ
  cũng bị chặn bởi màn kiểm tra đó khi gọi từ máy chủ này.

Với nơi app chưa tải được, người chơi tải bằng trình duyệt như cũ, rồi bấm vào tệp đã tải và chọn AGVN Player (tính
năng đã có).

## Tệp tải bằng trình duyệt: app mời giải nén (02/12/2026)

Anh Sơn cho biết Pixeldrain và Drive là hai đường chậm nhất; MediaFire và Buzz nhanh hơn nhưng chỉ trình duyệt tải
được. Nên việc tải ở hai nơi đó vẫn là của trình duyệt trên máy, còn app lo phần sau:

- Người chơi tải game bằng trình duyệt, rồi mở lại AGVN Player.
- Thư viện hiện hộp "Tệp nén mới trong Download": tên tệp, dung lượng, nút "Giải nén" và "Bỏ qua".
- "Giải nén" chạy đúng như "Thêm từ tệp nén". "Bỏ qua" thì app không hỏi lại về tệp đó.

Luật của phần này (`AgvnNewArchives`, `AgvnNewArchive`):

- App chỉ đọc tên, dung lượng và giờ sửa của các tệp trong thư mục Download. Không dùng mạng.
- Chỉ mời tệp nén (ZIP, RAR, 7z, tar) từ 16 MB trở lên; bộ nhiều phần tính là một, cộng dung lượng các phần.
- Mỗi tệp chỉ mời một lần. Tệp người chơi đã tự giải nén (bấm vào tệp, hoặc "Thêm từ tệp nén") thì không mời.
- Chưa mời khi tệp vừa được ghi trong 5 giây qua, hoặc khi trình duyệt còn đang tải dở một tệp khác trong Download
  (tên kiểu `.crdownload`, `.part`, `.tmp`… mới ghi trong 10 phút), vì đó có thể là phần còn thiếu của cùng bộ.
- Lần đầu app nhìn vào Download: tệp nén cũ hơn một ngày được coi là đã biết, không bao giờ mời. Tệp trong vòng một
  ngày thì mời, vì người mới thường tải game trước rồi mới mở app. Người đang dùng app mà vừa giải nén một tệp trong
  ngày sẽ bị hỏi lại đúng một lần về tệp đó sau khi cập nhật.
- Không mời khi app đang tự tải một game, hoặc khi chưa cài đặt xong lần đầu.

Thử máy:

1. Tải một game bằng trình duyệt từ MediaFire hoặc Buzz. Mở AGVN Player: hộp "Tệp nén mới trong Download" hiện tên
   và dung lượng. Bấm "Giải nén": hỏi mật khẩu, giải nén, hiện màn cài đặt game.
2. Tải một game khác, mở app, bấm "Bỏ qua". Thoát ra rồi mở lại app: không hỏi lại. "Thêm game" → "Thêm từ tệp nén"
   vẫn thấy tệp đó.
3. Đang tải dở trong trình duyệt mà mở app: chưa hỏi. Tải xong, mở lại app: hỏi.
4. Tải xong, bấm vào thông báo của trình duyệt và chọn AGVN Player (cách cũ): giải nén như trước, và app không hỏi
   thêm lần nữa về tệp đó.
5. Sau khi cập nhật lên bản này: các tệp nén cũ trong Download không bị hỏi.
6. Tải một tệp zip nhỏ (dưới 16 MB) hoặc một tệp mp4: app không hỏi.

## Người chơi thấy gì

Có hai cách đưa đường dẫn cho app:

- **Chia sẻ từ trình duyệt:** mở trang Pixeldrain của game, bấm Chia sẻ, chọn "Tải game từ đường dẫn" (AGVN Player).
- **Dán trong app:** "Thêm game" → "Tải game từ đường dẫn". Nếu vừa sao chép một đường dẫn Pixeldrain thì ô đã có sẵn.

Sau đó:

1. App hỏi Pixeldrain về tệp, rồi hiện: tên tệp, dung lượng, bộ nhớ còn trống. Có thêm dòng nhắc khi: đã tải dở
   từ trước, bộ nhớ sắp đầy, máy đang dùng dữ liệu di động, Pixeldrain đang giới hạn tốc độ (kèm thời gian ước tính).
2. Bấm "Tải": hộp tiến độ có dung lượng, tốc độ, thời gian còn lại. "Ẩn" thì tải tiếp ở nền, có thông báo. "Dừng"
   thì app hỏi giữ hay xóa phần đã tải.
3. Tải xong: app kiểm tra tệp, đổi tên thành tệp nén trong thư mục Download, rồi giải nén như "Thêm từ tệp nén"
   (hỏi mật khẩu, hỏi có xóa tệp nén không).
4. Đang ở app khác hoặc đang chơi game: thông báo "Đã tải xong… Chạm để giải nén". Về thư viện là app giải nén.

Không có gì được tải trước khi người chơi bấm "Tải".

## Khi không tải được

| App nói | Nguyên nhân |
|---|---|
| Không thấy đường dẫn Pixeldrain nào | Đường dẫn của nơi khác, hoặc không phải đường dẫn |
| Đường dẫn này dẫn tới một danh sách tệp | Đường dẫn dạng `/l/` hoặc `/d/` của Pixeldrain |
| Pixeldrain không còn tệp này | Tệp đã bị gỡ (lỗi 404) |
| Pixeldrain đang đòi xác nhận "không phải người máy" | Pixeldrain bật captcha cho tệp hoặc cho địa chỉ mạng. Chỉ trình duyệt làm được |
| Không đủ bộ nhớ để tải | Chỗ trống ít hơn phần còn phải tải cộng 64 MB |
| Tệp … không phải tệp nén game | Tên tệp không phải ZIP, RAR, 7z, tar |
| Không có mạng, hoặc không tới được Pixeldrain | Đã thử lại 5 lần liền mà không thêm được byte nào |
| Tệp tải về không khớp với tệp trên Pixeldrain | Sai dung lượng hoặc sai SHA-256. App xóa tệp đó |

Khi đứt mạng giữa chừng, app tự thử lại, chờ lâu dần (3, 6, 9, 12 giây). Lần nào tải thêm được thì đếm lại từ đầu.
Hết lượt thì báo, phần đã tải vẫn còn, bấm "Thử lại" là tải tiếp.

## Thứ đi ra mạng

- Hai loại yêu cầu tới `pixeldrain.com`: hỏi thông tin tệp (`/api/file/<mã>/info`) và tải tệp (`/api/file/<mã>`).
- App chỉ gửi tên "AGVN-Player". Không gửi tên máy, không tài khoản, không cookie.
- App chỉ nhận đường dẫn của đúng tên miền `pixeldrain.com`. Tên miền khác của Pixeldrain chưa nhận, vì từ máy chủ
  này em chưa kiểm được chúng là của ai.

## Câu luật đã sửa, chờ anh Sơn xác nhận

`CLAUDE.md` trước ghi "AGVN's games, only from agvn.io". Anh Sơn cho biết (01/12/2026) agvn.io chỉ có đường dẫn tới
tệp ở nơi khác. Em sửa thành: game của AGVN, từ đường dẫn người chơi đưa cho app, chỉ tải ở Pixeldrain; nơi khác để
trình duyệt lo. Anh thấy chưa đúng ý thì báo, em sửa lại câu chữ hoặc gỡ tính năng.

## Còn hở

- **Chưa thử với tệp game thật của AGVN.** Em thử bằng một tệp 80 MB trên Pixeldrain: hỏi thông tin được, tải từng
  khúc được. Tệp đó bị giới hạn 1 MB/giây; nếu game 5,29 GB cũng vậy thì mất khoảng 90 phút, app có báo trước.
- **Pixeldrain có thể bật captcha** cho tệp bị tải nhiều mà ít người mở trang. Người chơi chia sẻ từ trang Pixeldrain
  thì đã mở trang. Vì vậy em **chưa làm** nút "mở thẳng bằng app" trên agvn.io: nút đó bỏ qua trang Pixeldrain.
- **Giới hạn mỗi ngày của Pixeldrain** (trang agvn.io có nhắc): app không vượt được, chỉ báo đúng điều Pixeldrain nói.
- **Bộ tệp nhiều phần** (`.part1.rar`…): tải từng đường dẫn một. Đủ các phần trong Download thì giải nén như cũ.
- Mỗi lúc chỉ tải một tệp.

## Mã

- `AgvnGameLink`: nhận ra đường dẫn, đọc câu trả lời của Pixeldrain, đặt tên tệp an toàn.
- `AgvnGameFetch`: hỏi thông tin, tải có nối tiếp và thử lại, kiểm SHA-256.
- `AgvnGameJob`: một lượt tải, từ byte đầu tới tệp nén đã kiểm. `AgvnGameWhy`: lý do lỗi bằng lời cho người chơi.
- `AgvnGameDownload`: nối với thư viện. `AgvnGameDownloadService`: chạy nền có thông báo.
- `AgvnGameLinkDialog`, `AgvnGameProgress`: các hộp thoại. `AgvnGameLinkActivity`: nhận đường dẫn chia sẻ.
- Test: `AgvnGameLinkTest`, `AgvnGameFetchTest` (có máy chủ giả `AgvnGameHost`: cắt mạng, từ chối, tệp sai).

## Thử máy

1. Trình duyệt: mở agvn.io, bấm dòng "Pixel" của một game, ở trang Pixeldrain bấm Chia sẻ → có mục "Tải game từ
   đường dẫn" của AGVN Player. Chọn: app mở, hiện tên tệp, dung lượng, bộ nhớ trống.
2. Bấm "Tải": hộp tiến độ chạy, có tốc độ và thời gian còn lại. Ghi lại tốc độ và Pixeldrain có giới hạn không.
3. Bấm "Ẩn", chuyển sang app khác: thông báo "Đang tải … %" vẫn tăng.
4. Tắt Wi-Fi 10 giây rồi bật lại: tải tiếp, không về 0%.
5. Tắt Wi-Fi hơn 1 phút: app báo "Chưa tải xong", có dòng "Phần đã tải … được giữ lại". Bật mạng, "Thử lại": tải tiếp.
6. Bấm "Dừng": app hỏi giữ hay xóa. Chọn "Giữ lại", dán lại đường dẫn: hộp có dòng "Đã có sẵn …".
7. Tải xong: app tự kiểm tra rồi hỏi mật khẩu giải nén, giải nén, hiện màn cài đặt game.
8. Đang chơi một game khác lúc tải xong: có thông báo "Đã tải xong". Thoát game về thư viện: app giải nén.
9. "Thêm game" → "Tải game từ đường dẫn": sao chép đường dẫn Pixeldrain trước thì ô đã điền sẵn.
10. Chia sẻ một đường dẫn Drive hoặc MediaFire: app nói chỉ tải được Pixeldrain và chỉ cách dùng trình duyệt.
11. Xoay máy khi đang tải: hộp tiến độ hiện lại, không tải lại từ đầu.
12. Một game Pixeldrain báo "hết dung lượng tải hôm nay": app báo gì. Chụp màn hình gửi em.
