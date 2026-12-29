# Cập nhật ứng dụng ngay trong app

Điện thoại tự tải bản AGVN Player mới từ **GitHub Releases** của kho `son242537-gif/agvn-player`. Người chơi chỉ
cần bấm "Cập nhật", rồi bấm "Cập nhật" thêm một lần trên hộp thoại của Android. Không cần máy tính, cáp hay adb.

## Người chơi thấy gì

- **Tự kiểm tra:**
  - Mỗi ngày một lần, khi mở app, app xem có bản mới không.
  - Nếu có, app hiện "Có bản mới x.y.z" kèm ghi chú và dung lượng. Người chơi chọn "Cập nhật" hoặc "Để sau".
  - Bản ra từng đợt thì máy chưa tới lượt không thấy gì. Máy đang ở một bản biết là lỗi thì được báo ngay, kèm câu "Bản
    bạn đang dùng có lỗi, nên cập nhật."
  - Tắt được trong Cài đặt → Cập nhật ứng dụng.
- **Kiểm tra bằng tay:** Cài đặt → **Cập nhật ứng dụng** → **Kiểm tra cập nhật**. Luôn thấy bản mới nhất, không phải
  chờ tới lượt.
- **Đọc lại ghi chú:** Cài đặt → Cập nhật ứng dụng → **Bản này có gì mới**. Ghi chú nằm sẵn trong APK, không cần mạng, máy cài
  bằng tay cũng có.
- **Chấm đỏ:** khi có bản mới, nút "Cài đặt" (thanh dưới, thanh bên khi xoay ngang, biểu tượng ở thư viện) và mục
  "Cập nhật ứng dụng" có chấm đỏ. Chấm mất khi máy đã lên bản đó.
- **Thông báo của Android:** mỗi ngày một lần, app kiểm tra ngầm (cần mạng), kể cả khi người chơi không mở app. Có bản
  mới thì hiện thông báo "Có bản mới x.y.z", mỗi bản một lần. Chạm vào thông báo là app mở và hỏi "Cập nhật" luôn.
  Tắt "Tự kiểm tra" thì không kiểm tra ngầm nữa.
- **Lần đầu cập nhật:** Android hỏi quyền "Cài ứng dụng không rõ nguồn gốc" cho AGVN Player (chỉ một lần). App mở
  sẵn đúng màn hình đó. Bật xong, quay lại bấm "Cài tiếp".
- **Trong lúc tải:** hộp tải ghi số MB đã tải và tổng số MB. Bấm "Tải ở nền", rời app hay tắt màn hình thì vẫn tải tiếp;
  thanh thông báo có số MB và nút "Hủy". Tải xong lúc người chơi không nhìn hộp đó thì app báo bằng thông báo, và hỏi "Cài
  ngay" khi thư viện hiện lên, không tự mở trình cài đè lên game hay app khác.
- **App đóng lúc đang tải:** thoát một game Windows là app tự khởi động lại, việc tải dừng theo; vuốt tắt app cũng vậy. Thư viện
  hiện lên là app đọc lại `agvn-update.txt` rồi tải tiếp ở nền từ chỗ dở, dùng mạng di động thì hỏi lại. Bản đó đã rút hoặc đã
  có bản mới hơn thì không tải nốt. Bấm "Hủy", tải hỏng, hoặc app vừa văng thì không tự tải tiếp.
- **Chỉ tải phần thay đổi:** máy đang ở một trong vài bản gần nhất chỉ tải tệp vá, vài MB tới vài chục MB, và hộp mời ghi số
  đó. Tải xong app ghép nó với bản đang cài thành đúng tệp APK mới, không cần mạng (trên PC một, hai giây; điện thoại chưa đo). Máy ở bản cũ hơn,
  hoặc ghép không ra đúng tệp, thì tải trọn gói; đang dùng mạng di động thì app hỏi lại trước. Xem "Tệp vá" ở dưới.
- **Mạng di động:** máy đang dùng dữ liệu di động thì app nói còn phải tải bao nhiêu và hỏi trước. Đang tải mà mất Wi-Fi thì
  app chờ Wi-Fi, trong hộp có nút "Dùng mạng di động". Wi-Fi phát từ điện thoại khác hay Wi-Fi có bật VPN thì Android cũng coi là
  tính tiền: app hỏi một câu trước khi tải, đang tải thì không dừng.
- **Mất mạng giữa chừng:** app chờ tới mười phút, có mạng lại thì tự tải tiếp. Lâu hơn, hoặc bấm "Hủy", thì phần đã tải
  được giữ lại, lần sau tải tiếp.
- **Trình cài của máy không cài được** (từ bản 0.1.38, `AgvnUpdateRetry`): người chơi quay lại AGVN trong 30 phút mà
  máy vẫn là bản cũ thì app hỏi một lần "Bản mới chưa được cài" với nút "Cài cách khác". Cách khác là phiên cài đặt của
  Android (`AgvnSessionInstall`, PackageInstaller): app tự đưa tệp đã kiểm vào Android, Android vẫn hỏi người chơi trước
  khi cài. Nếu Android từ chối, app nói lý do của Android (thiếu bộ nhớ, tệp không hợp lệ...). Cách nào đã cài được bản
  mới thì lần sau app dùng cách đó trước. App không xét hãng máy; máy cài được bằng trình cài của máy thì không thấy gì
  khác.
- **Máy chặn cài** (Tự động chặn của Samsung, Play Protect, Google xác minh nhà phát triển): trang "Máy chặn cài app"
  trong Hướng dẫn nói từng trường hợp phải làm gì, và app có an toàn không. Nút "Xem hướng dẫn" mở trang đó có ở câu hỏi
  "Bản mới chưa được cài" (trình cài của máy không cho app biết lý do), ở câu hỏi đã bật "Cho phép từ nguồn này" chưa (Tự
  động chặn không cho bật), và ở lời báo khi phiên cài đặt của Android nói ai chặn (`AgvnInstallBlock`).
- **Sau khi cập nhật:** game, save và cài đặt vẫn giữ nguyên, vì đây là cài đè cùng chữ ký, không phải gỡ ra cài lại.
- **Gỡ app** (Android 11 trở lên): máy hỏi có "Giữ lại … dữ liệu ứng dụng" không, ô này không đánh dấu sẵn. Đánh dấu
  thì cài lại app là còn thư viện, cài đặt và save nằm trong app. Không đánh dấu thì mất hết như trước. Thư mục game và
  `AGVN-Player/Saves` trên bộ nhớ máy còn trong cả hai trường hợp. Giữ lại có cái giá của nó:
  - Dữ liệu giữ lại chiếm vài GB bộ nhớ dù app không còn trên máy.
  - Cài đặt đang hỏng cũng được giữ. App lỗi, gỡ ra để cài lại cho sạch thì đừng giữ.
  - Máy từ chối bản có mã thấp hơn, hoặc ký bằng khoá khác, cho tới khi xoá dữ liệu đã giữ: cài lại app, gỡ lần nữa và
    không đánh dấu.
  - Có máy Xiaomi không hiện câu hỏi (có người ghi nhận trên Android 10). Gỡ bằng adb hay chợ ứng dụng cũng không hỏi.
    Không hỏi là mất hết.
  - Android 10 đã có câu hỏi này nhưng app không bật: máy có thẻ nhớ thì trình gỡ của Android 10 tự đóng ngay lúc tính
    dung lượng, và không gỡ được app nữa (`hasFragileUserData` trong `AndroidManifest.xml`, `values-v30/agvn_bools.xml`).
- **Không cài được không cần hỏi:** app giữ mức Android 9 (targetSdk 28) như Winlator, nên Android luôn bắt bấm
  xác nhận.
- **Không ép cập nhật** (luật của anh Sơn, 09/10/2026): người chơi tự chọn "Cập nhật" hay "Để sau", tắt được "Tự
  kiểm tra", và bản cũ vẫn chạy bình thường. App không tự tải, không tự cài. Mọi thay đổi ở phần cập nhật phải giữ
  đúng điều này.

## Hai kênh: bản cho mọi máy và bản thử

Quyết định của anh Sơn ngày 01/12/2026, thay cho "một kênh, không có bản thử" trước đó.

- **Bản cho mọi máy:** mỗi bản là một release `v0.1.3`, `v0.1.4`… trên GitHub. App đọc release mới nhất ("Latest").
- **Bản thử:** một pre-release duy nhất, thẻ cố định `ban-thu`, mỗi lần đăng thay bản thử trước. GitHub không bao giờ
  coi pre-release là "Latest", nên máy thường không thấy nó.
  - Chỉ máy có người chơi tự bật "Nhận bản thử" (Cài đặt → Cập nhật ứng dụng) mới đọc thêm
    `releases/download/ban-thu/agvn-update.txt`, và nhận bản nào có mã cao hơn trong hai bản.
  - Trong app, bản thử có tên dạng `0.1.116-thu118` (phiên bản, rồi mã), để đọc nhật ký biết ngay là bản thử.
  - Thẻ `ban-thu` trỏ đúng commit đã dựng bản thử đang đăng, nên mã nguồn của bản thử vẫn công khai.
- **Mã phiên bản tăng chung cho cả hai kênh.** Bản cho mọi máy đăng sau một bản thử phải có mã cao hơn bản thử đó, để
  máy đang dùng bản thử chuyển sang được. Script tự kiểm điều này.
- **Cách dùng:** việc lớn hoặc chưa thử trên máy thì đăng bản thử trước. Ổn vài ngày, không ai báo lỗi, mới tăng mã và
  đăng cho mọi máy.

```powershell
# Đăng bản thử (cùng nhánh, cùng gradle.properties; tên trong app tự thêm -thu<mã>)
powershell -ExecutionPolicy Bypass -File .\tools\agvn\dang-ban-cap-nhat.ps1 -BanThu
```

## Ra bản từng đợt

Bản cho mọi máy có thể báo cho một phần số máy trước, để một bản lỗi không tới mọi máy cùng lúc:

```powershell
powershell -ExecutionPolicy Bypass -File .\tools\agvn\dang-ban-cap-nhat.ps1 -TiLe 20         # đăng, báo cho 20% số máy
powershell -ExecutionPolicy Bypass -File .\tools\agvn\doi-ti-le.ps1 -Ban 0.1.149 -TiLe 100   # sau đó báo cho mọi máy
```

- **Giữa hai lệnh chờ một hai ngày**, xem nhật ký khách gửi. Lệnh thứ hai chỉ sửa một dòng trong tệp phiên bản, không
  dựng lại gì. Có lỗi nặng thì rút bản đó (mục dưới), đừng hạ tỉ lệ. Không ghi `-TiLe` thì mọi máy được báo ngay.
- **Máy nào được báo trước:** mỗi máy tự bốc một số từ 0 tới 99 rồi giữ lại (`AgvnUpdateTurn`). Kiểm tra cập nhật không
  gửi số đó đi; nó chỉ có trong nhật ký mà người chơi tự gửi (`agvn_update_draw`). Mỗi bản bắt đầu từ những số khác, để
  không phải lúc nào cũng cùng một nhóm máy gặp lỗi trước. Tăng tỉ lệ thì máy đã được báo vẫn được báo.
- **Không phải chờ tới lượt:** ai tự bấm "Kiểm tra cập nhật", máy bật "Nhận bản thử", và máy đang ở một bản biết là lỗi.
  Link tải chung cũng ra bản mới ngay.
- **Bản biết là lỗi:** script đăng bản tự ghi mọi bản đã rút bằng `rut-ban.ps1`. Bản lỗi mà không rút thì ghi thêm lúc
  đăng bản sửa: `-BanLoi 0.1.149`. Những bản sau đó tự ghi tiếp.
- Trong `agvn-update.txt`, đó là hai dòng `share=20` và `bad=0.1.149,0.1.150-thu165`. Thiếu dòng `share=` hoặc ghi sai
  số thì app coi như 100.
- **Máy ở bản mang mã 162 trở về trước** không hiểu hai dòng này nên vẫn được báo ngay. Vì vậy bản đầu tiên có tính năng
  này còn tới mọi máy cùng lúc, từ bản kế tiếp mới ra từng đợt được.

## Tệp vá

Hai bản liền nhau giống nhau gần hết: bộ hệ thống, Proton, engine không đổi từng byte. Đo ngày 29/12/2026 trên các APK dựng thử
(593 tới 643 MB), tệp vá gồm cả chữ ký mới:

| Đổi gì giữa hai bản | Tệp vá |
|---|---|
| Chỉ mã của app | 3,1 MB |
| Mã, bộ chạy Ren'Py 7 và 8, EasyRPG | 28,5 MB |
| 0.1.148 lên bản dựng ngày 29/12 (việc của hai tuần, 372 tệp) | 34,5 MB |

- **Script đăng bản tự làm** (`ban-va.ps1`, `ban-va.py`): cho bản thử đang đăng và bốn bản gần nhất, kể cả bản đã rút. Làm xong
  nó ghép lại rồi so với APK mới, khác một byte thì bỏ. Tệp `ban-va-tu-ma-<mã cũ>.bin` nằm cạnh APK trên release, mỗi tệp
  một dòng `patch=<mã cũ> <cỡ APK cũ> <cỡ tệp vá> <SHA-256 tệp vá>` trong `agvn-update.txt`.
- **APK của các bản cũ** cần để so nằm ở `app\agvn-downloads\ban-cu`. Chưa có thì script tải về, mỗi bản khoảng 600 MB, một
  lần. Đăng xong, script giữ APK vừa đăng ở đó và bỏ những bản không dùng nữa. `-DryRun` cũng làm tệp vá.
- **Không làm được thì không sao:** script nhắc, vẫn đăng, máy ở bản đó tải trọn gói. Tệp vá nặng quá nửa APK cũng bỏ.
- **Trên máy** (`AgvnUpdatePatch`): đúng mã, đúng cỡ APK đang cài và còn đủ chỗ mới dùng tệp vá. APK ghép xong phải đúng
  SHA-256 ghi trong `agvn-update.txt`, nếu không thì bỏ và tải trọn gói. GitHub bận hay lỗi tạm thời (429, 5xx) thì app báo,
  "Thử lại" vẫn tải tệp vá. Chỗ trống cần lúc cập nhật vẫn khoảng hai lần cỡ APK.
- **Từ bản nào:** app mang mã 162 trở về trước không biết tệp vá. Bản đầu tiên có tính năng này vẫn phải tải trọn, từ bản kế
  tiếp mới nhẹ.
- **Đổi gói nền** (imagefs, Proton) hay một engine thì tệp vá lớn thêm bằng cỡ gói đó.

## Quay về bản cũ khi bản mới lỗi

**Việc đầu tiên: rút bản lỗi**, để không máy nào nhận thêm nó. Khoảng một phút, không phải dựng gì (thêm `-DryRun` để
xem trước sẽ làm gì):

```powershell
powershell -ExecutionPolicy Bypass -File .\tools\agvn\rut-ban.ps1 -Ban 0.1.149          # bản cho mọi máy
powershell -ExecutionPolicy Bypass -File .\tools\agvn\rut-ban.ps1 -Ban 0.1.149-thu163   # bản thử
```

- **Bản cho mọi máy:** bản liền trước trở lại làm "Latest". Máy chưa cập nhật thôi được mời bản lỗi, link tải chung ra
  lại bản trước. Chấm đỏ mất ở lần kiểm tra kế tiếp của máy, trong vòng một ngày.
- **Bản thử:** `agvn-update.txt` của nó không còn dòng `apk=`, nên máy bật "Nhận bản thử" chỉ thấy bản cho mọi máy. Cỡ và
  SHA-256 còn trong đó, để bản sau vẫn có tệp vá cho máy đang ở bản thử này.
- **Không cứu được máy đã lên bản lỗi**, và máy đang tải dở nó ngay lúc đó: Android không cho lùi. Những máy này chỉ
  hết lỗi khi có bản mới mang mã cao hơn bản bị rút. Script đăng bản tự đòi mã như vậy, và ghi bản đã rút vào tệp phiên
  bản để các máy này được báo ngay, kể cả khi bản mới ra từng đợt.
- Không xoá APK nào: bản bị rút vẫn ở trang Releases, tên có thêm "(đã rút)".

Android không cài đè bản có mã thấp hơn, nên "quay về" nghĩa là **phát hành lại mã nguồn cũ với mã phiên bản cao hơn**.

- **Bản dự phòng hiện tại:** 0.1.147 (mã 161), commit `c3e5e3df`, chọn ngày 29/12/2026. Mọi máy nhận nó từ 19/12, hơn
  4.400 lượt tải trong chín ngày, và tới 25/12 chưa ca hỗ trợ nào cho thấy app hỏng với mọi game.
  - Nhánh giữ mã nguồn: `agvn/backup-0.1.147` (cũng là thẻ `v0.1.147`).
  - APK đã ký, đường dẫn cố định, không đổi khi có bản mới:
    `https://github.com/son242537-gif/agvn-player/releases/download/v0.1.147/AGVN-Player.apk`
    (SHA-256 `71fb55ddea6724ca99a088f6a3d3b11d1a5a50f82db76d5b616ea2426005b8b4`).
  - Bản dự phòng trước đó vẫn còn: 0.1.115 (mã 117), nhánh `agvn/backup-0.1.115`, APK ở trang của thẻ `v0.1.115`
    (SHA-256 `5094fa791f335b0b9cb029538e41d722fe364384b9e0e66b4e09bd3dcf92bd1c`).
- **Một game không lên hình từ khi cập nhật:** app tự nhận ra sau hai lần mở và mời "Chạy như trước khi cập nhật app" nếu
  driver, DXVK, FEXCore hay Box64 của lần chạy tốt còn trong máy (xem `tu-sua-loi.md`, "App biết gì về từng game").
- **Một máy muốn quay về ngay:** gỡ app rồi cài APK ở đường dẫn trên. Máy hỏi "Giữ lại … dữ liệu ứng dụng" thì đừng
  đánh dấu: còn dữ liệu của bản mới, cũng như khi không gỡ, Android từ chối cài bản mã thấp hơn. Vì vậy cài đặt, thư viện
  và save nằm trong app sẽ mất, nên sao lưu trước (Cài đặt →
  "Sao lưu cả thư viện"; bản chưa có nút đó thì sao lưu save từng game); thư mục game trên bộ nhớ máy vẫn còn, thêm lại là được.
- **Mọi máy quay về, không ai phải gỡ app:**
  1. Phiên cloud tạo commit trên nhánh `agvn/backup-0.1.147`: chỉ tăng `AGVN_VERSION_CODE` lên cao hơn mọi bản đã
     đăng (cả bản thử, cả bản đã rút) và đặt `AGVN_VERSION_NAME` mới, kèm ghi chú phát hành. Nhánh này mang script và cách
     dựng của lúc đó: thiếu nhiều bước kiểm, và trên PC dừng ở "'glslangValidator' is not recognized". Nên lấy thêm vào
     cùng commit:

     ```
     git checkout 3d5fb5d6 -- "tools/agvn/*.ps1" tools/agvn/chay-thu-nhe.py
     git checkout 3d5fb5d6 -- tools/agvn/tests/test_renpy7_start.py app/src/main/cpp/CMakeLists.txt
     ```

     Lấy đúng ở commit đó, đừng lấy ở nhánh phát hành: ở đó các tệp này đổi theo mã mới, bài thử của 0.1.147 hỏng và
     script dừng. Đã thử trên PC với 0.1.147: mọi bài thử nhẹ đạt, hai bài thử Java đọc script đạt, phần C++ dựng được. Cả
     APK thì chưa dựng, chờ lần thử ở cuối mục này. Bản dự phòng chọn sau này có sẵn các tệp đó thì bỏ hai lệnh trên.
  2. Trên PC: `git fetch origin`, `git checkout agvn/backup-0.1.147`, `git pull origin agvn/backup-0.1.147`, rồi chạy
     script như thường, thêm `-TangToiDa 200`: 0.1.147 nặng hơn các bản sau 0.1.148 từ 48 MB trở lên, không thêm thì script
     dựng xong mới dừng.
  3. Máy nào cũng nhận nó như một bản cập nhật bình thường. Cài đặt và game của người chơi giữ nguyên.
- **Bản vá gấp trong lúc nhánh chính đang có việc lớn chưa thử:** cũng làm trên nhánh dự phòng, chỉ lấy đúng commit
  cần vá, rồi phát hành từ đó.
- **Xem lại mỗi tháng:** bản nào đã chạy ổn vài ngày trên mọi máy, không ai báo lỗi nặng, thì thành bản dự phòng mới.
  Đừng chọn bản vừa ra, vì có lỗi vài ngày sau mới lộ. Tạo nhánh tại đúng commit của nó bằng
  `git push origin v<phiên bản>:refs/heads/agvn/backup-<phiên bản>`, rồi sửa mục "Bản dự phòng hiện tại" ở trên và dòng
  "Going back" trong `CLAUDE.md`. Script đăng bản nhắc việc này khi bản dự phòng đã cũ hơn một tháng.
- **Chọn xong thì thử một lần:** làm bước 1 và 2 ở trên nhưng đăng bằng `-BanThu`. Trên một máy đã bật "Nhận bản thử", có
  game và save, cập nhật ngay trong app, rồi mở lại game và nạp save cũ. Như vậy lúc cần mới chắc là quay về được.

## Đăng bản mới (trên PC của anh Sơn)

**Chuẩn bị một lần:**

1. Cài Git và GitHub CLI: `winget install --id Git.Git -e` và `winget install GitHub.cli`, rồi mở PowerShell mới.
   Script dừng ngay nếu PowerShell không thấy `git`.
2. Đăng nhập: `gh auth login`.
3. Có khoá ký ở `C:\AGVN\Keys\keystore.properties`. Có thể đặt đường dẫn khác bằng `-Keystore` hoặc biến
   `AGVN_KEYSTORE_PROPS`.

**Mỗi lần ra bản:**

1. Trước đó, phiên làm việc trên cloud chuẩn bị hai thứ trên nhánh:
   - tăng `AGVN_VERSION_CODE` và `AGVN_VERSION_NAME` trong `gradle.properties`;
   - viết ghi chú cho người chơi vào `docs/agvn/release/ghi-chu-phat-hanh-v<phiên bản>.txt`, và bản tiếng Anh vào tệp
     cùng tên đuôi `.en.txt`. Có người dịch thì thêm `.th.txt`, `.in.txt`, `.tl.txt`, `.zh.txt`. App hiện đúng tiếng khách
     đang chọn, không có thì tiếng Anh, không có nữa thì tiếng Việt. Thiếu tệp nào script vẫn đăng, chỉ nhắc khi thiếu bản
     tiếng Anh. App từ bản mã 162 trở về trước luôn hiện tiếng Việt.
   - Bản này sửa được lỗi mà khách đã gửi nhật ký thì ghi mã nhật ký vào cuối dòng nói về lỗi đó, trong mọi tệp ghi chú,
     ví dụ: `- Game Unity đứng ở màn tải trên máy Mali. Đã sửa lỗi của nhật ký K7M2QX, P4XD9T.` Khách có mã đó thì biết lỗi của
     mình đã được đọc và đã sửa. Chỉ ghi mã, đừng ghi tên game hay tên khách.
   - Ghi chú trong các tệp này cũng được gói vào APK (`app/agvn-notes.gradle`), nên viết xong rồi mới dựng. `-Notes` và
     `-NotesFile` chỉ đổi chữ ở hộp mời cập nhật.
2. Trong `C:\AGVN\ap`, sau khi đã `git fetch` và checkout đúng nhánh (commit phải có trên GitHub), chạy:

```powershell
powershell -ExecutionPolicy Bypass -File .\tools\agvn\dang-ban-cap-nhat.ps1

# Chỉ dựng và tạo file, không đăng
powershell -ExecutionPolicy Bypass -File .\tools\agvn\dang-ban-cap-nhat.ps1 -DryRun
```

Windows mặc định không cho chạy file `.ps1` ("running scripts is disabled on this system"). `-ExecutionPolicy Bypass`
chỉ cho phép trong lần chạy đó, không đổi cài đặt của máy.

Script làm những việc sau:

1. Đọc phiên bản trong `gradle.properties`. Mã phải lớn hơn bản đang đăng, vì Android chỉ cài đè bản có mã lớn hơn.
   Nếu chưa tăng, script dừng và báo.
2. Dừng nếu còn tệp chưa commit, vì APK phải đúng là mã của commit mà release trỏ tới. Tệp mới nằm ngoài `app/` (ghi
   chú, nhật ký) thì không sao.
3. Chạy mọi bài thử: game web, Ren'Py, bộ công cụ, bản dịch (`tools/agvn/chay-thu-nhe.py`, khoảng một phút, cần
   Python và node), rồi bài thử Java cùng lượt dựng APK ký bằng khoá phát hành (`-PagvnRequireReleaseSigning=true`).
4. Kiểm APK vừa dựng: ký đúng khoá ghi ở `release_cert_sha256` trong `scripts/agvn/pins.txt`, đúng tên gói và mã phiên
   bản, không nặng hơn bản đang đăng quá 15 MB. Bản nào cần nặng hơn thật thì thêm `-TangToiDa <số MB>`.
5. Quét virus bằng Windows Defender: APK và bốn gói app tải thêm khi cần (Proton 10, Proton 11, Wine Mono, gói khởi tạo
   Proton 9 x86_64), cùng mọi gói mới vừa bật để mời khách tải, khoảng năm phút. PC chưa có gói Proton 11 thì lượt dựng ở
   bước 3 tải về (117 MB), chưa có gói mới bật thì script lấy ở `thanh-phan-1`. Có cảnh báo thì
   dừng, nói tên cảnh báo và tệp nào bị báo. Thiếu một gói, hoặc quét không được, cũng dừng, không coi là sạch: trước
   mỗi lần quét, script thử máy quét bằng một tệp mẫu vô hại. Các tệp được chép tạm sang `C:\Users\Public` để quét, vì
   tệp nằm trong `C:\_gamesafe_work` (Dev Drive) thì Defender báo sạch mà không xem. Kiểm kỹ rồi và chắc là báo nhầm thì
   chạy lại, thêm `-ChoQuaQuet "<tên cảnh báo>"`; cảnh báo tên khác vẫn làm script dừng.
6. Tạo `build\agvn-update\AGVN-Player.apk` và `agvn-update.txt` (mã, tên, đường tải, dung lượng,
   SHA-256, ghi chú, thêm tỉ lệ số máy và các bản lỗi nếu có), cùng các tệp vá (mục "Tệp vá").
7. Đăng release `v<phiên bản>`. Release được tạo ở dạng nháp, tải đủ các file lên rồi mới công bố. Nhờ vậy điện
   thoại không bao giờ thấy thông tin trỏ tới một APK chưa có.
8. Kiểm lại như một điện thoại (`kiem-ban-dang.ps1`): đọc `agvn-update.txt` ở địa chỉ công khai, tải APK nó chỉ, so
   dung lượng, SHA-256, khoá ký, mã phiên bản, các tệp vá, và link tải chung. Hỏng thì script nói hỏng gì và lệnh rút bản đó.

Bước nào từ 1 tới 6 hỏng thì script dừng ngay, chưa có gì lên GitHub. `-DryRun` cũng qua đủ các bước đó.

**Chạy thử trên điện thoại trước khi đăng.** Chạy script trên với `-DryRun`, cắm điện thoại có sẵn game, rồi:

```powershell
python .\tools\agvn\thu-tren-may.py --cai build\agvn-update\AGVN-Player.apk "@C:\AGVN\game-thu.txt"
```

- Nó cài đè bản mới, mở thư viện, rồi mở lần lượt từng game trong danh sách, chờ từ nửa phút tới hai phút rưỡi, chụp
  hình và in ĐẠT hoặc HỎNG kèm lý do (văng, app báo lỗi, màn hình một màu, chạy nhầm cách). Có game HỎNG thì chưa đăng.
- Danh sách mỗi dòng một `cách=tên thẻ` (`windows=...`, `html=...`, `renpy=...`; `-h` in ra đủ tám cách), mỗi cách chạy
  ít nhất một game. Tệp này để ngoài kho mã vì có tên game.
- ĐẠT chỉ có nghĩa là game lên và có hình, nên vẫn phải xem lại hình trong `build\thu-tren-may`.
- Chạy thêm một lượt ở chế độ máy bay (lượt 16 của [`phieu-thu-may.md`](./phieu-thu-may.md)): trang tải hứa "Chơi không cần
  mạng".
- Điện thoại đang có người dùng (khoá của phiên khác, game đang mở) thì nó không đụng vào, chỉ báo BẬN.
- Một máy không nói thay cho chip khác, nhất là Mali: bản đổi phần đồ hoạ vẫn đi bản thử trước.

Muốn cài bằng cáp thì dùng đúng APK trong `build\agvn-update`. Bản dựng tay bằng `gradlew` cũng dùng mã trong
`gradle.properties`, nhưng chỉ ký khoá phát hành khi tìm thấy `keystore.properties`. Không có thì nó ký khoá debug,
và Android báo `INSTALL_FAILED_UPDATE_INCOMPATIBLE` khi cài đè. Chạy một lần
`setx AGVN_KEYSTORE_PROPS "C:\AGVN\Keys\keystore.properties"` rồi mở cửa sổ PowerShell mới để bản dựng tay cũng ký đúng khoá.

## Mỗi tuần: ca hỗ trợ trên 1.000 lượt tải

Để thấy bản mới có làm khách đỡ hỏng hay không. Xuất sổ ca hỗ trợ ra tệp CSV có ba cột "ngày", "bản", "nhóm" (thêm "xong"
cũng được), để ngoài kho mã vì đó là chuyện của khách. Excel thì lưu kiểu "CSV UTF-8". Rồi chạy:

```powershell
python .\tools\agvn\bang-do.py C:\AGVN\ca-ho-tro.csv
```

Script đọc lượt tải công khai trên GitHub (máy mới cài và máy cập nhật đều tính) rồi in bảng theo bản, theo nhóm lỗi, theo
tuần. GitHub chỉ cho tổng số tới lúc đó, nên bảng theo tuần có từ lần chạy thứ hai: chạy mỗi tuần một lần, cùng một ngày
trong tuần. Giữ nguyên tên nhóm (kẹt lúc mở, màn đen hoặc văng, lỗi script, chạm và phím, hình và phim, cài và cập nhật,
chậm và nóng) thì bốn tuần liền mới so được trước và sau một đợt sửa.

## Gói nền: làm nhẹ, và giữ bản của mình

APK gói sẵn hai gói lớn mà mọi game Windows cần: bộ hệ thống (`imagefs.tar.zst`) và Proton 9. Bản dựng tải chúng từ kho
của người khác, và phân nửa bộ hệ thống là phần gỡ lỗi mà chỉ người viết các thư viện đó cần.

`scripts/agvn/goi-nen/lam-goi-nen.py` làm hai gói nhẹ hơn từ hai gói gốc, trên PC, không tải và không đăng gì. Đo ngày
29/12/2026:

| Gói | Trong APK | Trên máy, sau khi bung | Phần gỡ lỗi |
|---|---|---|---|
| `imagefs.tar.zst` | 193,4 → 103,4 MB | 893 → 438 MB | 428,3 → 0 MB |
| `proton-9.0-arm64ec.tar.zst` | 73,6 → 68,4 MB | 516 → 496 MB | 24,6 → 5,0 MB |

- Phần Android nạp vào bộ nhớ của mỗi thư viện y nguyên từng byte, và mọi tên hàm còn đủ, vì nhật ký văng của Wine ghi
  "mô-đun!tên hàm". Script tự so lại từng tệp sau khi nén, hỏng một tệp là dừng.
- `win32u.so` của Proton 9 để nguyên: app sửa nó lúc chạy và nhận ra nó bằng SHA-256. Sau này sửa thêm một tệp của Wine
  theo cách đó thì ghi cả hai mã, vì máy cài từ trước giữ tệp gốc.
- MangoHud và một lớp Vulkan không ai mở được thì bỏ hẳn.

**Chốt trước: 18 phông của Microsoft trong `imagefs`** (`usr/share/fonts/truetype/ms`). Đưa nguyên gói lên kho của mình là
chính mình phát lại phông của họ. Thêm `--bo-phong-microsoft` thì script bỏ chúng ra (gói còn 80,5 MB, trên máy còn 386 MB),
nhưng chưa có phông nào thay: đó là phông tiếng Hàn (`malgun.ttf`), Nhật (`YuGothR.ttc`), Trung (`simsun.ttc`), Thái
(`LeelawUI.ttf`)..., và môi trường Windows không có bản thứ hai. Nên chọn phông mở để thay rồi hãy bỏ.

**Việc của anh, một lần:**

1. Làm hai gói, khoảng mười phút. Gói mới nằm trong `app\agvn-downloads\goi-nen`, gói gốc được giữ ở `goc` trong đó, đừng xoá:

   ```powershell
   cd C:\AGVN\ap
   python -m pip install zstandard
   python .\scripts\agvn\goi-nen\lam-goi-nen.py
   ```

2. Chép hai gói mới đè lên `app\src\main\assets`. Trên một nhánh thử, sửa `scripts/agvn/pins.txt` và `AgvnSystemSetup` đúng
   như những dòng script in ở cuối, rồi commit, **chưa push**. Đừng tăng `ImageFsInstaller.LATEST_VERSION`: tăng thì mọi máy
   phải bung lại từ đầu mà không được gì. Máy đã cài giữ bộ hệ thống cũ, chỉ lợi phần APK nhẹ.
3. Dựng bằng `dang-ban-cap-nhat.ps1 -DryRun`, cài trên một máy **chưa có app** (hoặc đã xoá dữ liệu app). Mở mỗi loại một
   game: Unity, Unreal, RPG Maker chạy bằng Windows, game có phim, game 32-bit, game OpenGL. Game nào văng thì xem nhật ký
   còn tên hàm.
4. Ổn thì đưa hai gói lên kho, rồi mới push commit đó. Push trước thì PC khác không tìm đâu ra gói đúng mã:

   ```powershell
   gh release create goi-nen-1 `
     app\agvn-downloads\goi-nen\imagefs.tar.zst `
     app\agvn-downloads\goi-nen\proton-9.0-arm64ec.tar.zst `
     --repo son242537-gif/agvn-player --prerelease `
     --title "AGVN Player: gói nền để dựng app (1)" `
     --notes "Bộ hệ thống và Proton 9 của https://github.com/stevenmx2/winlator-imagefs-v2, đã bỏ phần gỡ lỗi bằng scripts/agvn/goi-nen. Giấy phép: docs/agvn/LICENSES.md. Chỉ dùng khi dựng app, không cài bằng tay."
   ```

5. Thử như một PC mới: đổi tên hai gói trong `app\src\main\assets`, rồi chạy
   `.\gradlew.bat downloadImageFS downloadProton "-PagvnAssetCache=C:\AGVN\thu-tai"`. Hai gói phải về đủ, không có dòng lỗi nào.

**Nhớ khi dựng lại bộ hệ thống từ nguồn** (hai gói trên chỉ làm nhẹ gói cũ, chưa có việc này): `libgnutls.so` 3.8.9 trong đó dựng
không có mã tăng tốc AES của chip ARM. Game Windows ở Proton 9 giải mã save kiểu AES-CBC mà không đưa IV thì thư viện tự dừng, game
văng lúc nạp save. Dựng GnuTLS từ 3.8.9 trở lên với tăng tốc phần cứng (đừng `--disable-hardware-acceleration`), hoặc để `bcrypt`
của Proton 9 đặt IV toàn số 0 như gói Proton 10, 11 mới đã làm. Kiểm bằng một chương trình Windows nhỏ gọi `BCryptDecrypt` AES-CBC với
`pbIV` rỗng: trước thì văng, sau thì trả đúng chữ. Chưa khách nào báo lỗi này, nên không dựng lại chỉ vì nó. Có khách báo trước
lúc đó: chuyển game sang gói Proton 10 mới ([`thanh-phan-tai-khi-can.md`](./thanh-phan-tai-khi-can.md)).

**Vì sao cần bản của mình:** tài khoản giữ hai gói đã đổi tên một lần; kho đó mất thì PC mới không dựng được app. Từ sau
bản 0.1.148, bản dựng hỏi `goi-nen-1` trước, và hỏi `thanh-phan-1` cho Proton 10, Proton 11, Wine Mono. Chưa có tệp, hoặc tệp
không đúng `pins.txt`, thì nó lấy ở chỗ cũ như trước. Đổi gói lần nữa thì mở `goi-nen-2` và sửa tên trong
`app/build.gradle`; đừng đè tệp lên release cũ. Chỉ muốn có bản dự phòng, chưa đổi gói: làm bước 4 với hai tệp trong `goc`.

**Các bản Proton người chơi tự tải thêm** (danh sách trong `ProtonPackageManager`) cũng nằm ở tài khoản đó. App hỏi
`thanh-phan-1` trước, theo đúng tên tệp, không có mới lấy ở chỗ cũ. Đưa bản của mình lên lúc nào cũng được, không cần ra
bản mới; so SHA-256 với danh sách trước, vì app không nhận tệp sai:

```powershell
$d = "C:\AGVN\proton-them"
gh release download c --repo stevenmx2/winlator-imagefs-v2 --dir $d -p proton-9.0-x86_64.tar.zst
gh release download d --repo stevenmx2/winlator-imagefs-v2 --dir $d -p proton-wine-10.0-5-arm64ec.tar.zst `
  -p proton-10.0-5-x86_64.wcp -p proton-wine-11.0-1-arm64ec.wcp.xz
gh release download protons-zst-latest --repo stevenmx2/winlator-imagefs --dir $d -p "proton-10-arm64ec.tar.zst.*"
Get-FileHash $d\* | Format-List Path, Hash
gh release upload thanh-phan-1 (Get-ChildItem $d).FullName --repo son242537-gif/agvn-player
```

## Link tải cho người chơi

Link tải chính thức, chốt từ 01/10/2026 và không đổi nữa. Bấm là tải ngay bản mới nhất, không mở trang GitHub:

https://github.com/son242537-gif/agvn-player/releases/latest/download/AGVN-Player.apk

Link chạy được vì mọi release đều có file tên đúng `AGVN-Player.apk` (script tự đặt). Không bao giờ đổi tên file này.

- Dùng làm nút "Tải AGVN Player" trên agvn.io, hoặc cho một địa chỉ ngắn như `agvn.io/tai` chuyển hướng về đây.
  Ra bản mới không phải đổi link.
- Dung lượng ghi bằng tay ở hai chỗ, đoạn dưới đây và `release/HUONG-DAN-CAI-AGVN-PLAYER.txt`, rồi ở trang web. APK
  lệch quá 20 MB so với số đó thì script đăng bản nhắc sửa. Sửa cả ba đúng lúc đăng bản chính, kể cả khi ra từng đợt, vì
  link trên đổi sang bản mới ngay lúc đó. Đừng sửa trước; đăng bản thử thì link không đổi nên cũng chưa sửa.
- **Bản kế tiếp phải sửa:** nó chỉ còn chừng 593 MB (máy đếm kiểu 1024 ghi 565), và nhẹ hơn nữa nếu đã đổi gói nền. Để
  số cũ thì người chơi tưởng tệp tải dở, xoá đi tải lại mãi. Lấy đúng số script in ra.

Chữ đặt cạnh nút tải trên agvn.io, chép nguyên sang trang đó. Phần lớn ca cài hỏng là do tệp tải dở từ trình duyệt:

> - **Nặng khoảng 640 MB** (có máy ghi 613 MB, vẫn là đủ). Nên dùng Wi-Fi, để màn hình sáng, chờ trình duyệt báo tải
>   xong rồi mới mở.
> - **Máy cài được:** Android 9 trở lên, bản 64-bit, còn trống ít nhất 4 GB cộng dung lượng game. RAM từ 6 GB và chip
>   Snapdragon là tốt nhất.
> - **Máy không cài được:** Android 8 trở xuống, và máy chạy Android 32-bit (thường là máy giá rẻ ít RAM, có khi vẫn
>   còn mới). Máy 32-bit thì lúc cài báo "không tương thích với điện thoại", tải lại cũng không cài được.
> - **Chơi không cần mạng:** cài app và chép game vào máy xong là tắt mạng vẫn chơi được. Chỉ cần mạng khi tải game, cập nhật
>   app, và khi một game cần phần tải thêm mà máy chưa có (Proton 10, Proton 11, .NET, RTP của RPG Maker): app hỏi trước, mỗi
>   phần tải một lần. Game vốn phải chơi online thì vẫn cần mạng.
> - **Chrome hỏi "Tệp này có thể gây hại":** chọn "Vẫn tải xuống". Mọi file APK tải từ web đều bị hỏi như vậy.
> - **Bấm mà không tải** (đang mở trong Facebook, Messenger hay Zalo): bấm ⋮ → "Mở bằng trình duyệt", rồi bấm lại.
> - **Cài mà báo "gói có vẻ không hợp lệ" hoặc "sự cố khi phân tích cú pháp gói":** thường là file tải dở. Xem dung
>   lượng của nó, nhẹ hơn hẳn số ở trên là tải dở. Xoá file đó, rồi tải lại từ đầu bằng Chrome.
> - **Đã có app rồi** thì không cần tải ở đây: trong app, vào Cài đặt → "Cập nhật ứng dụng". Đứt mạng thì app tải tiếp
>   phần còn lại, và tự kiểm file trước khi cài.

## An toàn

Trước khi hỏi Android cài, app kiểm tra:

- `agvn-update.txt` chỉ được trỏ tới APK nằm trong release của chính kho này, qua https;
- APK tải về, hay ghép từ tệp vá, đúng dung lượng và SHA-256 ghi trong `agvn-update.txt`;
- APK đúng là AGVN Player (`com.agvn.player`), đúng mã phiên bản, và mới hơn bản đang cài;
- APK ký cùng khoá với app đang cài. Android cũng tự từ chối bản khác khoá; app kiểm trước để báo lỗi dễ hiểu hơn.

Khoá ký chỉ nằm trên PC của anh Sơn. Kẻ xấu có sửa được file trên GitHub cũng không ký được APK hợp lệ, nên điện
thoại không cài.

App không gửi gì về máy điện thoại, chỉ tải các file công khai. Đây là ngoại lệ đã được anh Sơn đồng ý, ghi ở quy
định 3 trong `CLAUDE.md`. Lần kiểm tra ngầm mỗi ngày (`AgvnUpdateJob`) cũng chỉ đọc `agvn-update.txt` như vậy. Bản ra
từng đợt thì máy tự xét đã tới lượt mình chưa, không hỏi ai.

## Mã nguồn

- `app/src/main/java/com/winlator/cmod/agvn/`:
  - `AgvnUpdateInfo`: đọc `agvn-update.txt`;
  - `AgvnUpdateTurn`: bản ra từng đợt đã tới lượt máy này chưa;
  - `AgvnUpdater`: đọc bản mới, kiểm APK, dọn file;
  - `AgvnUpdateDownload`, `AgvnUpdateFetch`, `AgvnUpdateService`: tải ở nền, chờ mạng, tải tiếp (bằng `AgvnPartFetch`);
  - `AgvnUpdateAsked`: bản đang tải dở khi app đóng, để tải tiếp;
  - `AgvnUpdatePatch`: ghép APK mới từ bản đang cài và tệp vá;
  - `AgvnUpdateDialogs`: mục Cài đặt và kiểm tra mỗi ngày;
  - `AgvnUpdateBox`: hộp tải; `AgvnUpdateEnd`: tải xong hay hỏng thì nói ở đâu;
  - `AgvnUpdateInstall`: hỏi trước khi dùng mạng di động, và mở trình cài của Android;
  - `AgvnReleaseNotes`: ghi chú của bản đang cài;
  - `AgvnInstallBlock`: ai chặn một phiên cài đặt, đọc từ mã Android trả về;
  - `AgvnUpdateBadge` và `AgvnUpdateDot.kt`: chấm đỏ;
  - `AgvnUpdateJob`: kiểm tra ngầm mỗi ngày (JobScheduler) và thông báo.
- Quyền `REQUEST_INSTALL_PACKAGES` và `cache-path` `updates/` trong `res/xml/file_paths.xml` (FileProvider có sẵn).
- `tools/agvn/dang-ban-cap-nhat.ps1`: script đăng bản. `kiem-ban-dang.ps1` kiểm bản đang đăng (chỉ đọc, chạy lúc nào
  cũng được), `doi-ti-le.ps1` đổi tỉ lệ số máy được báo, `rut-ban.ps1` rút bản lỗi, `ban-va.ps1` và `ban-va.py` làm tệp vá,
  `ham-chung.ps1` là phần dùng chung.
  Bài thử `test_dang_ban.py`, `test_doi_ti_le.py` và `test_rut_ban.py` chạy chúng với một thư mục đóng vai trang
  Releases, không đụng tới GitHub.

## Khi có lỗi

- **"không cùng chữ ký":** máy đang cài một bản dựng ký khoá khác, ví dụ bản debug. Cài bản ký khoá phát hành bằng
  adb một lần, từ đó cập nhật trong app được.
- **"Chưa có bản cập nhật nào được đăng":** chưa có release nào có `agvn-update.txt`.
- **HyperOS/MIUI** có thể hiện thêm màn hình quét an toàn của Xiaomi trước khi cài. Chỉ cần bấm tiếp.
- **Google xác minh nhà phát triển:** từ tháng 1/2027, Google mở dần ra mọi nước, cho mọi cách cài. App của người chưa
  đăng ký thì máy không cho cài lẫn cập nhật, trừ khi người chơi tự bật một mục trong Tuỳ chọn cho nhà phát triển, chờ
  24 giờ, rồi mở lại mục đó để xác nhận và chọn 7 ngày hoặc vô thời hạn. Hết hẳn chỉ khi anh Sơn đăng ký tên gói
  `com.agvn.player` và khoá ký với Google (Android Developer Console: xác minh danh tính, 25 USD). Đăng ký rồi thì bỏ hai
  bước về việc này ở `agvn_guide_install_steps`.
- **"App not installed as package appears to be invalid" hoặc "APK contains no signature files" khi cài từ file:**
  - Thường do file APK trên máy hỏng hoặc chưa tải đủ: tải bằng app tăng tốc, mạng chập chờn, hoặc chép qua Zalo, Drive,
    thẻ nhớ. Trình cài vẫn đọc được tên và biểu tượng app, nhưng khi kiểm chữ ký trên cả file thì sai.
  - Xoá file đó, tải lại bằng Chrome từ link chính thức, chờ tải xong hẳn, rồi cài từ thông báo tải xong hoặc app Quản
    lý tệp của máy.
  - Muốn chắc file trên GitHub không hỏng: tải về PC, so SHA-256 với dòng `sha256=` trong `agvn-update.txt`, rồi chạy
    `apksigner verify --min-sdk-version 21 --print-certs`. Phải ra v1 và v2 đúng, khoá `9531477b…`. Bản 0.1.10 đã kiểm
    như vậy ngày 03/10 và không lỗi.
  - Một số trình cài chỉ đọc chữ ký kiểu cũ (v1, các file trong `META-INF`). Bản 0.1.6 chỉ có chữ ký kiểu mới (v2),
    nên từ bản sau 0.1.6, APK có cả hai.
  - Người đang có app thì cập nhật ngay trong app: app tự kiểm tra SHA-256 trước khi cài.
- **OnePlus, OPPO, realme, vivo báo "Parsing failed: APK contains no signature files" cả khi cập nhật trong app
  (10/10/2026, bản 0.1.37):** file đúng (app đã kiểm SHA-256), nhưng trình cài của các máy này không cài được APK 715 MB
  do một app khác (AGVN, ZArchiver) đưa qua dạng `content://`. Cùng file đó chép từ máy khác sang rồi mở thì cài được.
  Từ bản 0.1.38, sau lần cài hỏng app hỏi "Cài cách khác" và cài bằng phiên cài đặt của Android, nên trình cài của máy
  không phải đọc file từ app khác. Máy đang kẹt ở bản cũ hơn thì cài tay bản 0.1.38 một lần: chép file từ máy tính hay
  máy khác sang, rồi mở bằng app Quản lý tệp của máy.
