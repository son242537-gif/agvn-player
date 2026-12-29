# Tệp nén game mới trong Download: app mời giải nén (C3)

Quyết định của anh Sơn ngày 02/12/2026. Chưa thử trên máy thật.

## Vì sao

Trên agvn.io, mỗi game có các dòng tải: Pixel, Drive, Buzz, MediaFire. Bấm vào một dòng thì ra đường dẫn tới nơi
giữ tệp. Anh Sơn cho biết MediaFire và Buzz là hai đường nhanh, Pixeldrain và Drive là hai đường chậm nhất.

**App không tự tải game.** Trình duyệt trên máy tải, ở nơi nào người chơi chọn. App lo phần sau: khi người chơi mở
lại AGVN Player, app thấy tệp nén mới trong thư mục Download và mời giải nén ngay, khỏi phải tìm tệp.

## Người chơi thấy gì

- Tải game bằng trình duyệt, rồi mở lại AGVN Player.
- Thư viện hiện hộp "Tệp nén mới trong Download": tên tệp, dung lượng, nút "Giải nén" và "Bỏ qua".
- "Giải nén" chạy đúng như "Thêm từ tệp nén" (tệp có mật khẩu thì app thử các mật khẩu đã nhớ rồi tới chữ vừa chép,
  không đúng mới hỏi; thấy game rồi mới hỏi có xóa tệp nén không). "Bỏ qua" thì app không hỏi lại về tệp đó; tệp nằm ở đầu
  màn "Thêm game", mục "Tệp nén chưa giải nén", tới khi được giải nén.
- "Thêm từ tệp nén" xếp tệp mới nhất lên đầu, trên các thư mục, kèm dung lượng và ngày.
- Cách cũ vẫn còn: bấm vào tệp đã tải (hoặc thông báo của trình duyệt) rồi chọn AGVN Player.
- Đang giải nén mà app bị tắt (vuốt tắt, hết pin): lần mở app sau hiện hộp "Có phần giải nén dở" kèm dung lượng, có nút
  "Giải nén lại" (khi tệp nén còn trong máy) và "Xóa". Đóng hộp thì app không hỏi lại về phần đó. Đang dán trong Quản lý
  tệp, đang chép bản vá, hay đang bung game web để "Chạy nhẹ", mà app bị tắt cũng vậy: hộp "Có phần chép dở", chỉ có "Xóa".
- Bộ nhiều tệp nén riêng (`Game.part1.zip`, part2...) mà máy không đủ chỗ cho cả tệp nén lẫn game: khi xóa dần thì vừa, app
  hỏi đúng một câu "Không đủ chỗ cho cả bộ", nói rõ thấy mấy tệp và tệp cuối là tệp nào. Chỉ khi người chơi đồng ý, app mới giải xong tệp nào xóa tệp đó, trừ tệp cuối.
  Dừng giữa chừng thì phần đã giải được giữ lại, và hộp "Có phần giải nén dở" có nút "Giải nén tiếp".
- Máy không đủ chỗ mà thẻ nhớ còn đủ: app mời giải nén vào `AGVN` trên thẻ. Android 9 và 10 không cho app ghi vào thẻ, và
  thẻ FAT32 không chứa được tệp trên 4 GB: khi đó app chỉ nói lý do, không thử (`AgvnMemoryCard`, `AgvnUnpackRoom`).
- Chuyển một game đã thêm giữa bộ nhớ máy và thẻ: chạm bìa game → "Nâng cao" → "Chuyển sang thẻ nhớ hoặc bộ nhớ máy"
  (`AgvnCardMove`; nút chỉ hiện khi máy có thẻ). App chép, kiểm rồi mới xóa chỗ cũ, và thư viện nhận chỗ mới. Game nằm
  chung thư mục với thứ khác (ngay trong Download, AGVN) thì app không chuyển. Test: `AgvnMemoryCardTest`.

## Luật của phần này

Mã: `AgvnNewArchives` (chọn tệp nào để mời, xếp thứ tự, Java thuần), `AgvnNewArchive` (đọc Download, hộp hỏi),
`AgvnWaitingArchives` (tệp đã bỏ qua, ở màn "Thêm game"). Test: `AgvnNewArchivesTest`.

- App chỉ đọc tên, dung lượng và giờ sửa của các tệp trong thư mục Download. Không dùng mạng.
- Chỉ mời tệp nén (ZIP, RAR, 7z, tar) từ 16 MB trở lên; bộ nhiều phần tính là một, cộng dung lượng các phần.
  Ảnh đĩa `.iso` không mời, vì cũng hay là game của máy khác (PSP, PS2): người chơi tự chọn ở "Thêm từ tệp nén".
  Gói game Android `.xapk`, `.apks`, `.apkm` cũng vậy: không mời, chọn thì app cài gói đó thay vì giải nén (`AgvnApkInstall`).
- Mỗi tệp chỉ mời một lần. Tệp người chơi đã tự giải nén (bấm vào tệp, hoặc "Thêm từ tệp nén") thì không mời.
- Màn "Thêm game" chỉ hiện tệp đã mời mà chưa giải nén, hai tệp mới nhất (xoay ngang: một).
- Chưa mời khi tệp vừa được ghi trong 5 giây qua, hoặc khi trình duyệt còn đang tải dở một tệp khác trong Download
  (tên kiểu `.crdownload`, `.part`, `.tmp`… mới ghi trong 10 phút), vì đó có thể là phần còn thiếu của cùng bộ.
- Lần đầu app nhìn vào Download: tệp nén cũ hơn một ngày được coi là đã biết, không bao giờ mời. Tệp trong vòng một
  ngày thì mời, vì người mới thường tải game trước rồi mới mở app. Người đang dùng app mà vừa giải nén một tệp trong
  ngày sẽ bị hỏi lại đúng một lần về tệp đó sau khi cập nhật.
- Không mời khi chưa cài đặt xong lần đầu, hoặc khi app chưa có quyền truy cập tệp.
- Phần giải nén dở là thư mục ẩn `.<tên>.agvn-dang-giai-nen` trong thư mục AGVN của bộ nhớ trong hoặc thẻ nhớ. App tìm một lần mỗi khi mở, ngoài
  luồng giao diện, và chỉ xóa đúng thư mục kiểu đó khi người chơi bấm (`AgvnUnpackLeftover`, `AgvnUnpackStopped`; test:
  `AgvnUnpackLeftoverTest`). Khi tệp nén bị xóa dần, thư mục đó có sổ `.agvn-da-xong` (`AgvnUnpackSpent`): tệp nén chỉ bị xóa
  sau khi phần của nó đã kiểm, đã ghi hẳn xuống bộ nhớ và đã vào sổ; app không tự xóa thư mục còn sổ như vậy (test:
  `AgvnUnpackSpentTest`, có mất điện ở từng bước). Phần chép dở nằm ở nơi đang dán (`.agvn-dang-dan`) hoặc trong thư mục game
  (`.agvn-ban-va/moi`): app ghi lại chỗ khi bắt đầu, và chỉ xem những chỗ đã ghi.

## Thử máy

1. Tải một game bằng trình duyệt từ MediaFire hoặc Buzz. Mở AGVN Player: hộp "Tệp nén mới trong Download" hiện tên
   và dung lượng. Bấm "Giải nén": hỏi mật khẩu (đã chép sẵn mật khẩu thì không hỏi), giải nén, hiện màn cài đặt game.
2. Tải một game khác, mở app, bấm "Bỏ qua". Thoát ra rồi mở lại app: không hỏi lại. "Thêm game": tệp đó nằm ở đầu màn,
   chạm là giải nén, xong thì không còn ở đó. "Thêm từ tệp nén": tệp mới nhất nằm đầu, có dung lượng và ngày.
3. Đang tải dở trong trình duyệt mà mở app: chưa hỏi. Tải xong, mở lại app: hỏi.
4. Tải xong, bấm vào thông báo của trình duyệt và chọn AGVN Player (cách cũ): giải nén như trước, và app không hỏi
   thêm lần nữa về tệp đó.
5. Sau khi cập nhật lên bản này: các tệp nén cũ trong Download không bị hỏi.
6. Tải một tệp zip nhỏ (dưới 16 MB) hoặc một tệp mp4: app không hỏi.
7. "Thêm game" không còn nút "Tải game từ đường dẫn", và bảng Chia sẻ của trình duyệt không còn mục đó của AGVN Player.

## Đã thử rồi gỡ: app tự tải từ Pixeldrain

Bản 0.1.116 đã phát hành (code 124) và các bản thử trước nó (code 121 đến 123) có "Tải game từ đường dẫn": người
chơi chia sẻ hoặc dán đường dẫn Pixeldrain, app tải (đứt mạng thì tải tiếp), so dung lượng và SHA-256, rồi giải nén.
Anh Sơn cho gỡ ngày 02/12/2026; bản 0.1.117 không còn mục đó:

- Pixeldrain là một trong hai đường chậm nhất. Tệp em thử bị giới hạn 1 MB/giây; game 5,29 GB sẽ mất khoảng 90 phút.
- Hai đường nhanh (MediaFire, Buzz) thì app không tự tải được, xem bảng dưới. Trình duyệt tải được cả bốn nơi.

Mã đã gỡ nằm trong lịch sử git (commit `4fc211ad`), cần thì lấy lại được.

## Điều đã kiểm về bốn nơi giữ tệp (01/12/2026)

Kiểm từ máy chủ, bằng tài liệu công khai của họ và các địa chỉ công khai, chưa có đường dẫn game thật nào của AGVN.

| Nơi giữ tệp | Một chương trình tự tải được không | Điều đã kiểm |
|---|---|---|
| Pixeldrain | Được | Có địa chỉ tải thẳng cho mọi người, tải tiếp được, cho biết dung lượng và SHA-256 |
| Google Drive | Được | Có địa chỉ tải thẳng của Google cho tệp chia sẻ công khai. Không có SHA-256 nếu không dùng khóa API |
| MediaFire | Không | Tài liệu của MediaFire: muốn lấy đường tải thẳng phải có `session_token`, tức là đăng nhập tài khoản |
| Buzz (buzzheavier) | Không | Trang trả về màn kiểm tra "Just a moment…" của Cloudflare cho mọi thứ không phải trình duyệt |

Hai cách "làm như trình duyệt" đã được cân nhắc và không làm:

- **App giả làm trình duyệt ở phía sau:** Buzz chặn bằng màn kiểm tra cần trình duyệt thật; với MediaFire thì đó là lấy
  tệp mà bỏ qua trang của họ, cách họ không cho phép, và trang đổi là hỏng.
- **Nhúng trình duyệt thật vào app:** quảng cáo của các trang đó sẽ hiện trong AGVN Player (trái luật "không quảng cáo,
  không trang ngoài"), và không bớt bước nào vì người chơi vốn đang ở trình duyệt khi bấm dòng tải trên agvn.io.
