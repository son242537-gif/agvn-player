# Học từ MTool, GVNVH18 Player và GameHub (01/12/2026)

Anh Sơn gửi APK của ba app khác để xem họ làm tốt hơn AGVN Player ở đâu, nhất là KiriKiri và Wolf RPG.

- **Cách làm:** chỉ đọc tệp trong APK (manifest, tên thư viện, chuỗi, tài nguyên). Không chạy thử gì, không có máy
  thật. Mỗi mục dưới đây ghi rõ là **đã thấy trong tệp** hay **suy đoán**.
- **Giới hạn:** không chép mã, script hay tệp nhị phân của họ vào AGVN (`LICENSES.md`). Chỉ học cách làm, phiên bản,
  cấu hình, và dùng thành phần mã mở.
- **Bản đã xem:** MTool 1.0.2311 cùng các plugin mkxp-z 0.2.612, Ren'Py 1.0.311, EasyRPG và bản Winlator 4.1.48 của
  họ; GVNVH18 Player 0.9.24; GameHub 6.3.2. AGVN lúc so là 0.1.115.

## Mỗi app là gì

- **MTool:** bản Android của công cụ dịch game trên PC.
  - Game MV/MZ chạy trong app chính, trên Chromium riêng của họ (có cả GeckoView và WebView hệ thống để đổi).
  - Plugin Ren'Py mang 28 bản runtime, từ 6.18.3 đến 8.6.1, mỗi bản có Python riêng (2.7, 3.9, 3.12).
  - Plugin mkxp-z có ba bản, với Ruby 1.8.7, 1.9.3 và 3.1.3, kèm sẵn RTP và bộ tiếng MIDI.
  - Plugin EasyRPG Player 0.8.1 cho RPG Maker 2000/2003.
  - **KiriKiri và Wolf chạy bằng Wine**, trên cùng nền Winlator Ludashi như AGVN. Hệ tệp gốc, phông, DXVK, Turnip
    trùng từng byte với của AGVN.
- **GVNVH18 Player:** app Kotlin riêng, APK 80 MB.
  - Có sẵn Ren'Py 8.6.2 và Ren'Py 7.8.7 (Python 2.7), KiriKiri bản địa (Kirikiroid2Yuri), WebView cho MV/MZ.
  - RGSS, Godot và Unity (Wine + Box64) là APK riêng, tải khi cần. Chưa xem được các APK đó.
- **GameHub:** APK 72 MB chỉ là vỏ. Toàn bộ phần giả lập và thành phần tải từ máy chủ của họ, nên chưa xem được
  phiên bản hay cấu hình. Dùng được là cách tổ chức.

## A. Làm được ngay, không cần đổi luật

Xếp theo giá trị cho người chơi. Mục nào cũng phải thử máy trước khi phát hành.

| # | Việc | Học từ | Căn cứ |
|---|---|---|---|
| A1 | Game KiriKiri chạy trên Proton 10, màn ảo bằng khổ game | MTool | Suy đoán, cần thử |
| A2 | Bộ tiếng MIDI (DLS) cho DirectMusic | MTool | Đã thấy |
| A3 | Wolf RPG: chạy cửa sổ (`WindowModeFlag=1` trong `Game.ini`) | MTool | Đã thấy |
| A4 | Mời mở rộng bộ nhớ cho game 32-bit khi hết bộ nhớ | MTool | Đã thấy |
| A5 | FEXCore 2605 | MTool | Đã thấy |
| A6 | Ren'Py: chờ khi mất tiêu điểm, nhận `.rpyc` đời cũ, xả đệm khi RAM thấp | GVNVH | Đã thấy |
| A7 | MV/MZ: phục hồi khi mất WebGL, bỏ qua lỗi "play() interrupted", kiểm tệp hỏng | GVNVH, MTool | Đã thấy |
| A8 | Chỉ báo "đang nạp" cho tới khung hình thật đầu tiên | MTool, GVNVH | Đã thấy |
| A9 | Nhắc khi âm lượng máy đang tắt | GVNVH | Đã thấy |
| A10 | Giữ để tua nhanh cho MV/MZ và RGSS | MTool, GVNVH | Đã thấy |
| A11 | "Chia sẻ cấu hình": xuất mọi cài đặt của game kèm tên GPU | GameHub | Đã thấy |
| A12 | Gọi đúng tên lý do Android tắt app số 9 (dùng quá tài nguyên) | GameHub | Đã thấy |

Ghi chú từng mục:

- **A1:** Proton 10 và 11 có phần giả lập đổi chế độ màn hình (`EmulateModeset`), Proton 9 không có. AGVN đã gói
  Proton 10.0-4 và đã ghi các khoá registry đó. Nếu KAG vào toàn màn hình trên Proton 10 mà không treo đen thì bỏ
  được việc nới màn ảo (`AgvnKirikiriScreen`). MTool mặc định Proton 11.
- **A2:** game Wolf (GuruGuruSMF) và RPG Maker cũ phát MIDI qua DirectMusic. Không có bộ tiếng thì nhạc im. MTool
  dùng GeneralUser GS 2.0.3 và khoá `GMFilePath` ở HKLM `Software\Microsoft\DirectMusic` (cả nhánh Wow6432Node).
  - **Đã làm 01/12/2026**, chưa thử máy: [`nhac-midi.md`](./nhac-midi.md). Thử trên Wine của máy chủ với đúng các DLL
    nhạc của Proton 9 và 10 trong app: không có bộ tiếng thì im, bộ tiếng SF2 cũng im, bộ tiếng DLS thì đúng nốt.
  - Kho chính thức của GeneralUser GS chỉ có SF2, và tệp DLS của MTool do họ tự chuyển (không lấy). Nên AGVN tự viết
    bộ chuyển SF2 sang DLS chạy trên máy, bắt đầu bằng bộ `wt_210k_G.sf2` 1,3 MB app đã có sẵn: APK không lớn thêm.
  - GeneralUser GS (32 MB, hay hơn nhiều) để thành phần tải khi cần ở đợt 3 (C1), qua cùng bộ chuyển.
  - Còn hở, ghi trong `nhac-midi.md`: game nạp `.mid` làm segment vẫn im trên Proton 9; đường `midiOut` của winmm
    mặc định tắt.
- **A3:** MTool sửa giá trị này lúc game đọc tệp. AGVN ghi vào `Game.ini` lúc mở game thì là đổi cài đặt của game, như
  người chơi tự chọn trong `Config.exe`. Chỉ nên làm khi toàn màn hình của Wolf thật sự lỗi trên AGVN: cần một nhật ký.
- **A4:** Wine của AGVN cho sẵn mọi game 32-bit 4 GB địa chỉ, không cần đặt `WINE_LARGE_ADDRESS_AWARE=1` (đọc mã máy của
  `ntdll.so` ngày 29/12/2026). Xem mục "Game 32-bit: Wine của app cho sẵn 4 GB địa chỉ" trong `tu-sua-loi.md`.
- **A6:** Ren'Py 8.5.3 gốc thoát hẳn khi không lấy được tiêu điểm, và biên dịch lại mọi `.rpy` nếu `.rpyc` của bản
  Ren'Py khác. Phải tự viết trong `app/src/main/renpy/main.py`, không chép bản vá của họ. Giới hạn bộ đệm theo RAM
  máy như GVNVH thì trái luật "sửa cho mọi máy"; xả đệm khi RAM trống thật sự thấp thì không trái.
- **A7:** GVNVH tự hạ giới hạn texture xuống 2048 px sau khi mất ngữ cảnh WebGL rồi nạp lại. MTool kiểm trước khi mở:
  tệp rỗng, tệp toàn số 0, thiếu `www/index.html`, thư mục chỉ có các phần tệp nén.
- **A8:** cũng là góp ý trong báo cáo Wizard School (Unity vẽ một khung rồi nạp cảnh 46 giây, màn đen).
- **A9: đã làm 01/12/2026** (nhánh `agvn/p90-tien-ich`, chưa thử máy). Game mở lúc âm lượng nhạc của máy bằng 0, hoặc
  đang tắt tiếng: app hiện một dòng "Âm lượng của máy đang tắt…". Áp dụng cho game Windows và game "Chạy nhẹ". Nhắc tối
  đa một lần mỗi ngày, để người cố ý tắt tiếng không bị làm phiền (`AgvnVolumeHint`).
- **A12: đã làm 01/12/2026** (cùng nhánh, chưa thử máy). Android ghi lý do số 9 khi nó tắt app vì "dùng quá nhiều tài
  nguyên", thường là CPU của game còn chạy sau khi người chơi chuyển sang app khác. Trước đây `tom-tat.txt` ghi "Lý do
  khác (9)" và "Tự sửa lỗi" không nhận ra. Giờ có tên riêng, và khi app không ở trước màn hình thì được xếp vào lỗi
  "Máy tự tắt game khi bạn chuyển app" (mời cho AGVN chạy nền không hạn chế). Các lý do 7, 8, 11, 12, 14, 16 cũng có
  tên (`AgvnExitReason`, `AgvnEvidence.killedInBackground`).
  - Thử máy: mở một game, chuyển sang app khác vài phút cho tới khi Android tắt AGVN, mở lại. Nếu `tom-tat.txt` ghi
    `reason=9` thì hộp "Máy tự tắt game khi bạn chuyển app" phải hiện.
  - Thử máy A9: vặn âm lượng nhạc về 0, mở một game Windows rồi một game "Chạy nhẹ": dòng nhắc hiện một lần. Mở game
    khác ngay sau đó: không nhắc lại.

Phần còn lại của đợt 2, làm ngày 01/12/2026, chưa thử máy (bản thử mã 120):

- **A6 (Ren'Py), cả ba việc** (`app/src/main/renpy/agvn_mobile.py`, `agvn_rpyc.py`):
  - Ren'Py 8.5.3 tự thoát nếu app không ở trước màn hình đúng lúc nó vẽ màn đầu ("App not focused at interface
    start, shutting down early"): người chơi liếc sang app khác lúc game nạp lâu, một hộp thoại che game, hoặc màn
    hình tắt. Giờ nó chờ app trở lại, bao lâu cũng chờ.
  - Android báo "sắp hết bộ nhớ" mà Ren'Py không làm gì. Giờ nó xả bộ đệm ảnh (tới 400 MB), nhiều nhất 30 giây một lần.
  - **Nhận `.rpyc` đời cũ** (01/12/2026, `agvn_rpyc.py`). Ren'Py ghi ở cuối mỗi `.rpyc` mã MD5 của tệp `.rpy` gốc.
    Mã khác thì nó biên dịch lại `.rpy`. Từ 8.4, mã được tính kèm một dấu riêng, nên game làm bằng Ren'Py 6.99 tới 8.3
    mà có kèm tệp `.rpy` (hay gặp ở bản Việt hóa) bị biên dịch lại toàn bộ lúc mở lần đầu: vài phút trên điện thoại, và
    tốn RAM mà máy yếu không có. Em đọc `renpy/script.py` ở từng bản phát hành trong kho công khai của Ren'Py:
    6.99 tới 8.3.7 và 7.8.7 tính `md5(rpy)`; 8.4 trước khi phát hành dùng dấu `_2025-06-10` rồi `_2025-06-16`; 8.4.0
    tới 8.5.3 dùng `_2025-07-06`. Giờ `.rpyc` nào khớp với `.rpy` theo một trong các cách cũ thì được dùng luôn.
    `.rpy` đã bị sửa sau đó (bản dịch, bản mod chép đè) thì không khớp và vẫn được biên dịch như trước. Game Ren'Py
    6.18 trở về trước (đọc `.rpy` kiểu văn bản) vẫn biên dịch lại như cũ. Đã chạy thử với đúng hàm
    `Script.load_appropriate_file` của Ren'Py 8.5.3.
  - Thử máy: mở một game Ren'Py lớn, trong lúc nó nạp thì chuyển sang app khác 20 giây rồi quay lại: game vẫn vào, không
    văng về thư viện. `log.txt` có dòng "the app is not in front…: waiting, not closing".
  - Thử máy (`.rpyc` đời cũ): một game Ren'Py 7 hoặc 8.0–8.3 có cả `.rpy` và `.rpyc` trong thư mục `game`, chưa mở lần
    nào trên bản này. Mở lần đầu: vào nhanh như các lần sau, `log.txt` có dòng "scripts compiled by an older Ren'Py
    are used as they are". Sửa một chữ trong một tệp `.rpy` rồi mở lại: chữ mới hiện trong game.
- **A7 (MV/MZ), ba việc:**
  - `html-recover.js`: lỗi "The play() request was interrupted" không còn làm game MZ dừng với màn lỗi.
  - `html-recover.js`: khi trình duyệt thu hồi bộ nhớ đồ họa (mất ngữ cảnh WebGL) và 5 giây sau chưa trả lại, trang
    game được nạp lại một lần: game về màn tiêu đề, save còn nguyên, có một dòng báo. Từ đó tới khi thoát game, ảnh
    lớn hơn 2048 px được thu nhỏ để đỡ tốn bộ nhớ. Mất lần nữa trong 3 phút thì không nạp lại, chỉ báo.
  - `AgvnHtmlBroken`: lúc mở game, app kiểm các tệp game không thể thiếu (các script mà `index.html` và `js/main.js`
    nêu tên, và `data/System.json`). Tệp nào thiếu, rỗng hoặc toàn số 0 thì báo ngay "Game tải về bị lỗi", kèm tên
    tệp, thay vì để màn đen.
  - Thử máy: mở một game MZ có phim hoặc nhiều âm thanh, chơi qua vài cảnh: không có màn lỗi "play()". Xoá nội dung một
    tệp `js/rpg_core.js` (để tệp 0 byte) rồi mở game: hộp báo hiện, nêu đúng tên tệp.
- **A8 (chỉ báo đang nạp)** (`AgvnLoadingHint`): game Windows vẽ bằng Vulkan/OpenGL, đã 3 giây không ra khung hình
  mới mà vẫn có một luồng chạy từ nửa nhân CPU trở lên, thì góc trên phải hiện "Game đang nạp… 0:07". Khung hình
  kế tiếp tới là dòng này biến mất. Không hiện với game chỉ vẽ khi hình đổi (visual novel đang chờ chạm), game đứng
  hẳn (CPU nghỉ), game đang tạm dừng, và lúc dòng "Đang khởi động" của app còn hiện.
  - Thử máy: Wizard School Exchange Student, lúc nạp cảnh màn đen 46 giây: dòng "Game đang nạp…" hiện và đếm giây,
    vào cảnh thì mất. Chơi bình thường 10 phút: dòng này không hiện lần nào.
- **A10 (tua nhanh)** (`AgvnFastForward`, `AgvnFastKey`, `html-fast.js`, `agvn_fast.rb`): game RPG Maker chạy bằng
  "Chạy nhẹ" (2000/2003, XP/VX/VX Ace và MV/MZ) có thêm phím ảo "Tua nhanh" ở mép trái, trên phím mũi tên. Giữ phím thì
  game chạy nhanh gấp 3, thả ra là về bình thường. Tiếng giữ nguyên tốc độ. Game mà người chơi đã tự xếp phím thì được
  thêm phím này một lần; xoá đi thì không thêm lại. Ren'Py không có vì đã có chức năng bỏ qua thoại của riêng nó.
  - **Khoá và chọn tốc độ (sau bản 0.1.148):** chạm hai lần vào phím là khoá tua, chạm lại là tắt. Đang tua thì góc trên
    phải luôn có chữ "Đang tua x3"; lúc đang khoá, chạm vào chữ đó cũng tắt, kể cả khi đã ẩn phím. Rời game hoặc sửa phím là hết khoá.
    Menu bên trái có "Tốc độ tua": x2, x3, x4; game 2000/2003 chỉ có x3 và x10, là hai phím tăng tốc có sẵn của EasyRPG.
    Tốc độ nhớ theo từng game. Trong lúc khoá, app không coi game là chậm ("Tự sửa lỗi").
  - **Máy yếu, game MV/MZ:** bước nào của game đã tốn quá 12 ms thì không chạy thêm bước nữa (luôn còn ít nhất x2). MV bù
    giờ bằng cách chạy thêm bước, nên game có mỗi bước 6 ms mà tua x3 chỉ còn 4 hình mỗi giây; có giới hạn này thì còn
    37 hình, nhanh gấp 2. Số đo từ vòng lặp thật của MV với đồng hồ giả lập, chưa đo trên máy.
  - Thử máy: một game MV hoặc MZ, một game XP/VX/VX Ace và một game 2000/2003:
    - giữ "Tua nhanh" lúc đi bộ và lúc đánh nhau: nhanh rõ rệt, có chữ "Đang tua", thả ra thì bình thường và hết chữ;
    - chạm hai lần: vẫn nhanh khi đã thả tay, chữ có thêm "Chạm để tắt"; chạm phím một lần, hoặc chạm vào chữ: hết tua;
    - đang khoá thì kéo thanh thông báo xuống rồi đóng lại: vẫn đang tua. Bấm Home rồi quay lại: hết tua, hết chữ;
    - đổi "Tốc độ tua" trong menu, thoát, mở lại game: tốc độ còn nguyên;
    - bấm ✎ xoá phím, mở lại game: phím không quay lại.
- **A11 (chia sẻ cấu hình)** (`AgvnConfigShare`): menu ⋮ của game có "Chia sẻ cấu hình". App gom cài đặt riêng của
  game, cài đặt của container và thông tin máy (tên máy, GPU, RAM, bản app) thành văn bản rồi mở bảng chia sẻ của
  Android. Không có đường dẫn thư mục nào của máy trong văn bản, và app không tự gửi đi đâu.
  - Thử máy: ⋮ → "Chia sẻ cấu hình" → chọn Zalo hoặc ghi chú: văn bản có tên game, các dòng `tên=giá trị`, và tên GPU.
    Game có bộ phím riêng thì gửi thành một tệp `.txt`, vì ứng dụng nhắn tin cắt bớt đoạn chữ dài.
  - Chiều nhận (`AgvnConfigTake`, `AgvnConfigRead`, `AgvnConfigRules`): menu ⋮ → "Nhận cấu hình" → dán đoạn chữ hoặc mở
    tệp. App cho xem sẽ đổi gì rồi mới dùng; vào lại mục này có "Trả lại như trước khi nhận", chỉ trả những mục chưa ai
    chỉnh lại. Chỉ nhận cài đặt và giá trị mà app biết, bỏ phần còn lại và báo số mục đã bỏ. Máy khác GPU thì bỏ những
    cài đặt chỉ hợp với máy gửi (`AgvnWholeGame.PHONE`). Không tự đổi Wine hay cách chạy, chỉ nói là khác.

## B. Việc lớn: thêm runtime mã mở

| # | Việc | Giấy phép | Lợi |
|---|---|---|---|
| B1 | Ren'Py 7.8.7 (Python 2.7) làm runtime thứ hai | MIT, PSF | Game Ren'Py 6/7 khỏi qua Wine |
| B2 | Thêm một Ren'Py 8.3 (Python 3.9) | MIT, PSF | Game mang gói Python biên dịch cho 3.9 |
| B3 | mkxp-z với Ruby 1.9.3 và 1.8.7 | GPL 2+, BSD | Script XP/VX chạy đúng đời Ruby |
| B4 | EasyRPG Player cho RPG Maker 2000/2003 | GPL 3+ | Khỏi qua Wine |
| B5 | KiriKiri bản địa từ Kirikiroid2Yuri | Cần xét | Lớn nhất cho visual novel Nhật |
| B6 | Bản thay cho tktk_bitmap, bado_bmp, TRGSSX (làm 29/12/2026, trừ hàm vẽ chữ); còn Mode7, KGL2 | GPL 2+ | Game RGSS dùng các DLL này |
| B7 | Vá Wine: quartz, winegstreamer, dmsynth, dmime | LGPL | Phim và MIDI trong KiriKiri, Wolf |
| B8 | Chơi thẳng từ tệp ZIP | Của mình | Đỡ tốn chỗ, đỡ bước giải nén |
| B9 | Giả lập Steam cho game Ren'Py | Của mình | Game gọi Steam API khỏi lỗi |

- **B1:** mã xong 02/12/2026 trên nhánh `agvn/p97-renpy7`, chưa thử máy: Ren'Py 7.8.7 (Python 2.7) chạy trong tiến
  trình riêng, dùng chung phần Java với Ren'Py 8.5.3. Chi tiết và các bước thử máy ở `engine-rieng.md`, "Đợt 2".
  Ghi chú cũ: `engine-rieng.md` đã có "Đợt 2: Ren'Py 7". GVNVH giải bài trùng tên lớp Java bằng một bản sao RAPT dưới tên
  gói khác, chạy trong tiến trình riêng. Tốn khoảng 30 MB.
- **B3:** mã xong 02/12/2026 trên nhánh `agvn/p100-mkxpz-ruby-cu`, **chưa thử máy**. mkxp-z dựng thêm với Ruby 1.9.3
  (`libmkxp-z-19.so`) và Ruby 1.8.7 (`libmkxp-z-18.so`), có Zlib, bảng mã và bản vá cho bộ dọn rác (trên Android nó
  không đọc được thanh ghi qua `jmp_buf`; Ruby 1.9.3 vì thế bỏ sót đối tượng khi một fiber nhường hoặc một luồng đang
  chờ). Mọi game vẫn mở bằng Ruby 3.1; game dừng vì lỗi script thì hộp lỗi mời "Thử Ruby đời cũ", giữ khi nó đi xa
  hơn, bỏ và không mời lại khi không hơn. APK nặng thêm khoảng 13 MB. Chi tiết dựng:
  [`scripts/agvn/mkxp-z/old-ruby/README.md`](../../scripts/agvn/mkxp-z/old-ruby/README.md); trong app và các bước thử
  máy: `engine-rieng.md`, "Đợt 6".
- **B4:** mã xong 02/12/2026 trên nhánh `agvn/p99-easyrpg`, chưa thử máy: EasyRPG Player 0.8.1.1 dựng từ mã nguồn
  thành `libeasyrpg.so` (9 MB), chạy trong tiến trình riêng `:easyrpg`. Game 2000/2003 mới thêm chạy bằng "Chạy nhẹ";
  từ 29/12/2026 cả game cũ chưa ai chọn cách chạy. Chi tiết và các bước thử máy ở `engine-rieng.md`, "Đợt 5". Tải RTP
  2000/2003 từ trang của hãng: có mã ngày 03/12/2026 (nhánh `agvn/p103-rtp-2000`, `tai-rtp-rpg-maker.md`), chưa thử máy.
- **B2:** có thể chữa lỗi Summer Time Saga (`No module named 'saga'`) nếu gói đó là `.pyc` của Python 3.9. Mới là
  suy đoán; phải xem thư mục `game` của game trước.
- **B5:** đã xem mã nguồn ngày 02/12/2026 (`zeas2/Kirikiroid2` và bản nối dài `YuriSizuku/Kirikiroid2Yuri`).
  **Anh Sơn quyết ngày 02/12/2026: dùng nguyên bản Yuri** ("mình không lợi nhuận, cứ làm"), kể cả các phần README của
  họ ghi là thêm "bằng dịch ngược"; ghi ở `LICENSES.md`, mục "Xét từng món". Phần RAR vẫn phải bỏ vì giấy phép unRAR
  không đi cùng GPL trong một thư viện.
  **02/12/2026: engine đã dựng được từ mã nguồn** (`scripts/agvn/kirikiri`), thư viện 27,7 MB; app tự kiểm tra game
  có khoá hay không; và có bản đầu của phần app: người chơi chọn "Chạy nhẹ" trong "Cách chạy" của game KiriKiri
  không khoá. Game đang có và game mới thêm vẫn vào Windows như cũ. **Chưa chạy trên máy nào.**
  Trong mã của bản Yuri có phần gửi tệp báo lỗi ra máy chủ bên ngoài và một đường dẫn ra trang web: đã cắt theo luật
  cứng 3. Chi tiết và việc còn lại: [`kirikiri.md`](./kirikiri.md). 03/12/2026: menu của engine có tiếng Việt
  (nhánh `agvn/p105-kirikiri-tieng-viet`, bản 0.1.119). Những điều đã biết từ trước:
  - Giấy phép của engine là giấy phép Kirikiri Z (kiểu BSD 3 điều khoản), dùng được trong app GPL 3. Phần phát phim
    lấy từ Kodi (GPL 2 hoặc mới hơn), cũng hợp.
  - Phải bỏ khi dựng: `unrar` và phần RAR của p7zip mà engine liên kết để đọc game nén (giấy phép unRAR không đi
    cùng GPL trong một thư viện). FFmpeg phải dựng kiểu LGPL.
  - Thư viện kèm: cocos2d-x 3.17 (MIT), OpenCV (Apache 2.0), FFmpeg, oboe, OpenAL Soft, libarchive, SDL2… đều hợp.
  - **Điểm cần anh cân nhắc:** README của bản Yuri ghi một số tính năng được thêm "bằng dịch ngược" bản APK gốc, vì
    tác giả gốc không công bố đủ mã plugin. Dùng bản gốc `zeas2/Kirikiroid2` thì tránh được, nhưng bản đó cũ (không
    chạy trên Android mới nếu không sửa) và thiếu vài plugin.
  - Engine chỉ đọc được gói XP3 không khoá, hoặc gói có `xp3filter.tjs` do người chơi tự thêm. Game thương mại có
    khoá riêng không chạy; app không kèm khoá nào.
  - Khối lượng: khoảng 200 nghìn dòng C++ cùng cocos2d-x, FFmpeg và OpenCV. Đây là mục lớn nhất trong cả danh sách.
- **B7:** mã xong 02/12/2026 trên nhánh `agvn/p101-proton-11`, **chưa thử máy**, theo quyết định của anh Sơn cùng
  ngày ("thêm proton 11"). Chi tiết, lệnh anh cần chạy và các bước thử máy: [`proton-11.md`](./proton-11.md).
  - APK của MTool ghi kho `github.com/zths/mtool-proton-wine`: Wine của Valve nhánh `proton_11.0` (LGPL 2.1), thêm
    phần chạy trên Android lấy từ `AndreVto/proton-wine` và biến `WINLATOR_LOCALE` chọn trang mã. Tức "vá quartz,
    winegstreamer, dmsynth, dmime" thực chất là **dùng Proton 11**: phần phim và nhạc mới nằm sẵn trong đó.
  - Không phải tự dựng: `The412Banner/proton-wine`, nơi app lấy Proton 10, có bản Proton 11.0-3 công khai cùng gốc
    Valve. App dùng nguyên gói đó, ghim SHA-256. Không lấy tệp nào của MTool.
  - Proton 11 là bản Wine thứ ba, luôn "tải khi cần" (117 MB, giải nén 746 MB), mời khi game ở Proton 10 vẫn lỗi
    phim, hoặc khi người chơi báo không có tiếng. Không hơn thì game quay về và không được mời lại.
  - Sửa kèm một lỗi của mã gốc: tên bản Wine có mã phiên bản hai chữ số bị đọc sai, game sẽ chạy nhầm tệp Proton 9.

## C. Việc cần đổi luật (anh Sơn đã đồng ý cả nhóm, 01/12/2026)

Luật mới đã ghi vào `CLAUDE.md` (mục "Fixes Apply to Every Phone", luật cứng 3, "Publish an Update") và `LICENSES.md`
(mục "Xét từng món").

| # | Việc | Luật đang chặn | Lợi |
|---|---|---|---|
| C1 | Tải thành phần tuỳ chọn từ GitHub Releases của mình | "Không liên kết ngoài" | APK 718 MB nhỏ lại |
| C2 | Danh mục hồ sơ game cập nhật qua Releases | Như trên | Hồ sơ mới không chờ bản app |
| C3 | Trình duyệt tải game, app mời giải nén tệp nén mới trong Download (không tải game trong app) | Không đụng luật | Khỏi phải tìm tệp đã tải |
| C4 | Tải RTP từ trang chính thức khi game cần | Như trên | Khỏi bắt người chơi tự chép |
| C5 | Gói Live2D Cubism Core | "Không mã đóng" | Game Live2D chạy bằng Chạy nhẹ |
| C6 | Gửi nhật ký một chạm | "Không thu thập" | Người chơi báo lỗi dễ hơn |
| C7 | App tự thử trên máy thay vì chờ lỗi đầu tiên | "Không bật theo máy" | Khỏi lần văng đầu |
| C8 | Kênh "bản thử" tự nguyện | "Một kênh duy nhất" | Lỗi không lên thẳng mọi máy |

Lý lẽ từng mục ở phần trả lời anh ngày 01/12/2026. C5 vướng ngoài luật của mình: giấy phép của Live2D không cho
(đọc ngày 03/12/2026, xem dưới). C6 đã có
mã ([`gui-nhat-ky.md`](./gui-nhat-ky.md)): trạm nhận ở `nhat-ky.agvn.io` giữ webhook Discord, APK không có khoá nào.

## Thứ tự làm (anh Sơn: làm cả A, B, C, chậm mà chắc)

Mỗi đợt lên **bản thử** trước (`dang-ban-cap-nhat.ps1 -BanThu`), anh Sơn thử máy, ổn mới phát hành cho mọi máy. Bản dự
phòng để quay về là 0.1.115 (`cap-nhat-ung-dung.md`, mục "Quay về bản cũ").

| Đợt | Việc | Trạng thái |
|---|---|---|
| 0 | Lưới an toàn: nhánh dự phòng, cách quay về, kênh bản thử (C8), luật mới | Xong 01/12/2026, chưa thử máy |
| 1 | KiriKiri và Wolf trên Wine: A1–A5 | Đang làm trên nhánh `agvn/p88-kirikiri-wolf`: A2 và A4 xong, chưa thử máy |
| 2 | Ren'Py, MV/MZ và tiện ích: A6–A12 | Xong 01/12/2026, chưa thử máy |
| 3 | Tệp nén mới trong Download (C3), phép thử trên máy (C7), hồ sơ game qua Releases (C2), tải thành phần khi cần (C1), RTP (C4) | C3 xong; C7 xong phần OpenGL trên Adreno 825; C1 bật từ bản thử 133; C4 có mã, chờ thử máy (bản thử code 128); C2 có mã 03/12/2026, chưa thử máy |
| 4 | Runtime mới, từng cái một: B1, B2, B4, B3, B9, B8, B6, B7, B5 | B1, B4, B3, B7 và bản đầu của B5 có mã, vào bản 0.1.118 cho mọi máy (mã 132, anh Sơn bảo phát hành 03/12/2026); phiên cloud chưa có kết quả thử máy; còn lại chưa làm |

Ba mục nhóm C chưa làm được ngay dù luật đã cho:

- **C3 (game tải về):** xong 02/12/2026 theo cách khác với dự định
  ([`tep-nen-moi-trong-download.md`](./tep-nen-moi-trong-download.md)). agvn.io chỉ dẫn đường tới tệp ở Pixeldrain,
  MediaFire, Drive, Buzz. Bản 0.1.116 (code 124) có "Tải game từ đường dẫn" (app tự tải từ Pixeldrain); anh Sơn cho
  gỡ từ 0.1.117 vì Pixeldrain là đường chậm nhất. Giờ trình duyệt của máy tải, app thấy tệp nén mới trong Download và mời giải nén.
  App không tải game, không có trình duyệt trong app. Chưa thử máy.
- **C1 (tải thành phần khi cần):** mã xong 02/12/2026 cho Proton 10 và Wine Mono, APK nhẹ đi 151 MB
  ([`thanh-phan-tai-khi-can.md`](./thanh-phan-tai-khi-can.md)). **Bật từ bản 0.1.119** (mã 133, cho mọi máy)
  theo lời anh Sơn ngày 03/12/2026; hai tệp đã có trên `thanh-phan-1`. Chưa thử máy.
- **C4 (RTP):** mã xong 02/12/2026 cho RPG Maker XP, VX, VX Ace ([`tai-rtp-rpg-maker.md`](./tai-rtp-rpg-maker.md)).
  Game "Chạy nhẹ" dừng vì thiếu RTP thì có nút "Tải RTP": người chơi đọc và đồng ý giấy phép của hãng, app tải bộ cài
  từ trang của hãng, kiểm SHA-256 rồi lấy hình và nhạc ra, không chạy bộ cài. Giấy phép đã xét ở `LICENSES.md`.
  Chưa thử máy. Chưa có cho game "Chạy bằng Windows" và cho RPG Maker 2000/2003 (đợi B4).
- **C2 (danh sách cấu hình game qua Releases):** mã xong 03/12/2026 trên nhánh `agvn/p104-profile-list`, chưa thử máy
  ([`ho-so-game-qua-releases.md`](./ho-so-game-qua-releases.md)). Anh Sơn đưa tệp `game-profiles.json` lên bản phát
  hành `ho-so-game` bằng một lệnh `gh`; máy nào bấm "Kiểm tra cập nhật" thì nhận, khi danh sách đó mới hơn danh sách
  máy đang có. Lần kiểm tra tự động mỗi ngày không đọc danh sách. Game đã có trong thư viện không đổi gì.
- **C5 (Live2D Cubism Core):** đã đọc giấy phép ngày 03/12/2026 (`LICENSES.md`, mục "Live2D Cubism Core"): **chưa
  làm được.** Live2D xếp app kiểu AGVN Player (mở mô hình của game bất kỳ) vào loại "Expandable Application": phải
  nộp đơn và được họ duyệt trước khi phát hành, không lợi nhuận cũng không được miễn. Game Ren'Py có Live2D vẫn chạy
  bằng Windows như bây giờ. Làm tiếp hay không tuỳ anh Sơn có nộp đơn cho Live2D không.
- **C6 (gửi nhật ký một chạm):** mã xong 01/12/2026 ([`gui-nhat-ky.md`](./gui-nhat-ky.md)). Chờ anh Sơn dựng trạm
  theo `tools/agvn/nhat-ky-worker/README.md` rồi thử máy. Dựng trạm trước, ra bản app có nút sau.
- **C7 (app tự biết trước):** phần đầu xong 01/12/2026 (`tu-sua-loi.md`, mục "Adreno 8xx: driver OpenGL freedreno").
  Máy Adreno 825 chạy OpenGL qua Zink từ game đầu, và lỗi freedreno được nhớ theo bản driver chứ không theo bản app.
  Phép thử Vulkan cho từng driver đã có từ trước (`DriverSafety`). Còn lại: một phép thử OpenGL thật chạy trên máy
  (cần máy thật để kiểm, vì thử sai sẽ đẩy máy đang chạy tốt sang Zink).

## D. Không làm

- Chép DLL móc của MTool (`krkr2Hook.dll`, `wolfHook*.dll`), tệp exe Wolf riêng và phần sửa chuột của họ: mã đóng.
- Dịch trực tuyến, vá qua mạng, báo lỗi bằng AI, tài khoản, Steam/Epic, đồng bộ đám mây, cộng đồng, quảng cáo.
- Trình duyệt trong app tới trang ngoài, cập nhật bắt buộc.
- Gói RTP của Enterbrain vào APK: dữ liệu có bản quyền riêng (khác với C4, tải từ trang chính thức).
- Bản sửa bật theo chip máy, như MTool làm với Xiaomi XRing.
- Sinh khung hình của GameHub: mã đóng, ít lợi cho visual novel.
- GeckoView làm trình duyệt thứ hai: thêm hơn 100 MB, ít lợi trên máy yếu.

## E. Chưa biết

- MTool chọn Proton nào cho từng engine, và ép locale gì cho KiriKiri: nằm trong mã JS bị khoá.
- Các shim MV/MZ và script Ruby nạp trước của MTool: cũng bị khoá.
- Proton 10 hay 11 có thật sự chữa được KAG treo toàn màn hình: phải thử máy.
- MTool có chạy được KiriKiri 2.30 bản Trung đang lỗi ở AGVN: app của họ ghi "chưa hỗ trợ các bản KiriKiri 2 cũ".
- Runtime RGSS, Godot, Unity của GVNVH; mọi phiên bản thành phần của GameHub.
- Tốc độ và độ tương thích thật của cả ba app: không có số đo nào.
- Các biến heap của Proton mà GameHub đặt (`WINE_HEAP_DELAY_FREE`...): Wine của AGVN có đọc (29/12/2026, `ntdll.dll` của cả ba
  Proton), nay là cách sửa `heap-safe`. Còn chưa biết: nó làm game chậm đi bao nhiêu trên máy.

## F. Winlator-Ludashi (bản gốc) và GameNative, đọc mã nguồn 15/12/2026

Anh Sơn đưa báo cáo của một phiên khác (dựa trên ghi chú phát hành) và bảo "kiểm tra và nâng cấp". Phần dưới là từ
**mã nguồn** hai kho công khai, đọc ngày 15/12/2026: `StevenMXZ/winlator-ludashi` (229 commit gần nhất, tới 13/12) và
`utkarshdalal/gamenative` (commit 4129f19, 14/12, GPL-3.0).

### F1. Winlator-Ludashi sau điểm mình tách (b8048ac): 181 commit

- **Đã lấy (0.1.144):** app văng lúc mở game khi mạng không có máy chủ DNS (`3b05b1e`). Mã của AGVN có đúng dòng đó
  (`dnsServers.get(0)`); sửa bằng `AgvnDns` (viết lại, không chép).
- **Không bê sang được:** các bản sửa hiển thị mà báo cáo nhắc (lớp phủ đen, vị trí cửa sổ, con trỏ nhân đôi:
  `fc14bae`, `f9318d9`, `a4c4123`, `9ed9079`…) nằm trong "X++" và "DisplayX", lõi hiển thị viết lại bằng mã gốc mà họ
  thêm ngày 10/11 trong các commit gộp rất lớn. AGVN vẫn dùng X server Java cũ, không có các tệp đó.
- **Đã có cách riêng ở AGVN:** thiết bị nhập ảo của Xiaomi bị nhận là tay cầm (`e104c8d`; AGVN: `AgvnGamepadCheck`).
- **Đã lấy sau bản 0.1.148, chưa thử máy:** chuột ngoài không chạy trên vài máy. `88d28ea` (máy từ chối cho game giữ
  chuột thì xin lại) nằm trong `AgvnMouseHold`. `4f9d0f8` và `451fa23` gọi `requestFocus` cho vùng chạm, vì Android đưa
  chuột bị giữ tới ô đang được chọn; ở AGVN làm vậy thì bộ phím ảo mất cần analog của tay cầm và ô gõ chữ mất bàn phím,
  nên thay bằng cách không đổi ô được chọn: không ô nào nhận chuột thì chính màn game nhận (`onTrackballEvent`).
- **Đã lấy sau bản 0.1.148:** cò L2/R2 của tay cầm gửi bằng phím, như Switch Pro (`387e33c4`).
- **Chưa lấy:** D-pad của tay cầm nguồn hỗn hợp (`8fd8ec0`), phím từ thiết bị lai (`6479646`). AGVN đã có cách riêng
  (`AgvnInputDevices.gamepadKey`, `AgvnGamepadCheck`) và chưa có báo cáo nào về các lỗi này.
- **Không cần:** kho GOG/itch/Steam, LSFG/WFG (sinh khung hình), PulseAudio 17. Cập nhật gia tăng đã làm
  ngày 29/12/2026, sau khi đo trên APK thật: mục "Tệp vá" trong `cap-nhat-ung-dung.md` (mã viết riêng).
- Ludashi đổi sang GPLv3 từ 11/11/2026 (`7fbbe7c`); commit trước đó vẫn MIT. Lấy mã sau mốc đó phải ghi trong
  `LICENSES.md`.

### F2. GameNative: phần chạy game HTML5 (`app/gamenative/html5`, khoảng 26.700 dòng Kotlin + 9.600 dòng JS)

Lối của họ giống "Chạy nhẹ": WebView + các shim JS nạp trước game. Khác: họ có WebView riêng (Chromium 109/124) nên
vài bản sửa là cho đúng bản đó; AGVN dùng WebView của máy.

| Thứ họ sửa (tệp) | AGVN |
|---|---|
| Hàm Web Audio đã bị bỏ (`web-audio-compat.js`): Construct 2 gọi `setVelocity` mỗi lần cập nhật âm thanh, đứng vòng lặp | **Đã thêm 0.1.144** (`html-audio-compat.js`, viết lại) |
| Tên tệp có `%` (`url-sanitize.js`, OMORI) | AGVN giải mã bằng `URLDecoder`, gặp `%` lẻ thì bỏ giải mã cả đường dẫn. **Đã sửa 0.1.144** (`AgvnHtmlFiles.decode`) |
| MV dùng `.m4a` trên điện thoại, game chỉ có `.ogg` | Đã có (`desktopMv`) |
| Canvas không co theo màn hình | Đã có (`html_stretch_sim`) |
| Texture lớn hơn 4096 đen | Đã có (`html_texture_sim`) |
| `makeSavefileInfo` mất `this` | Đã có |
| **Đường nối ô bản đồ trên Mali** (`packs/rmmv.js` dòng 437-533): shader tilemap của MV/MZ không khai precision, Mali tính bằng fp16, mép ô lấy nhầm điểm ảnh ô bên cạnh | **Chưa có.** Đáng lấy nhất cho máy Mali. Mã đụng sâu vào PIXI 4/5 (dựng lại shader, bỏ VAO); phải thử trên máy Mali trước khi cho mọi game |
| **Nhạc MZ lên chậm** (dòng 254-326): MZ giải mã cả tệp rồi mới phát; họ cho BGM/BGS đi qua `vorbisdecoder.js` của chính engine, phát sau đoạn 5 giây đầu (máy yếu: 23 giây xuống vài giây) | Có công tắc, tắt sẵn (F5). Cần đo trên máy yếu |
| `decodeAudioData` song song treo hoặc lỗi (`audio-decode-serial.js`): xếp hàng giải mã, hai làn | Chưa có; chưa có báo cáo ở AGVN; đổi cách nạp âm thanh của mọi game |
| `latencyHint: 'playback'` (`audio-latency.js`) | Không lấy cho mọi game: thêm độ trễ tiếng |
| BlurFilter cường độ 0 gây sọc ngang (OMORI) | Chưa có, hẹp |
| Bộ đệm TextPicture của MZ, nền đen và poster video, service worker | Chưa xét kỹ |
| Lưu game: LevelDB, OPFS, đồng bộ đám mây Steam | Không cần (AGVN lưu thành tệp) |

### F3. Đọc tiếp cùng ngày (anh Sơn: "cứ đọc hết rồi nâng cấp một lượt")

- **Bộ đệm shader "dùng chung" của GameNative** (`shadercache/`, `api/ShaderCacheApi.kt`): ghi pipeline bằng Fossilize,
  **tải lên máy chủ của họ** rồi máy khác tải về. **Không lấy:** trái luật "không gửi gì khỏi máy" của AGVN, và cần máy
  chủ. Phần dùng tại chỗ thì AGVN đã có: `DXVK_STATE_CACHE_PATH` và bộ đệm shader của Mesa.
- **Bộ đệm mã FEX** (`utils/FexCodeMaps.kt`, `FexCodeCaches.kt`, `api/CodeMapApi.kt`): FEX ghi "code map", app **tải lên
  máy chủ** (kèm Play Integrity, tài khoản), và biên dịch thành bộ đệm trên máy. Chỉ bật khi người dùng đồng ý tải lên;
  cần bản FEX có hỗ trợ (họ dùng 2611, AGVN đang 2601). **Không lấy** phần tải lên. Phần biên dịch tại chỗ cần đổi bản
  FEX gói trong app: phải thử máy, để riêng một đợt.
- **GNAudio, bỏ libredirect:** nằm trong nền glibc và tệp nhị phân của imagefs của họ; AGVN chạy bionic, không có
  libredirect. Không áp dụng.
- **Winlator chính gốc** (`brunodev85/winlator`, LGPL 2.1): kho chính chỉ có 150 tệp; app, **Vortek** và **Gladio** là
  ba kho con công khai (`winlator-app`, `vortek`, `gladio`). Vortek là ICD Vulkan chuyển lệnh sang tiến trình Android,
  cho nền glibc + Box64. AGVN (bionic) dùng Wrapper cho việc đó. Muốn dùng phải dựng lại cho bionic và thay lớp đồ hoạ:
  **không phải việc của một đợt nâng cấp, và chưa đọc mã hai kho con.**

### F4. Đã lấy ở 0.1.145 (sửa từ mã GameNative, GPL 3, ghi trong `LICENSES.md`)

`assets/agvn/html-rmmv-gfx.js`, nạp cho mọi game "Chạy nhẹ" HTML, chỉ có tác dụng khi trang có đúng phần engine:

- shader bản đồ của MV (`PIXI.tilemap.TileRenderer.onContextChange`) và MZ (`Tilemap.Renderer._createShader`) dựng
  với `highp`: hết đường nối ô trên Mali (theo GameNative: RG557, Mali-G615). Adreno vốn đã tính 32-bit nên không đổi;
- `BlurFilter` cường độ 0 vẽ một lượt (sọc ngang ở OMORI);
- `#ErrorPrinter` không nhận chạm.

**Chưa máy AGVN nào chạy.** Thử: `tools/agvn/tests/html_rmmv_gfx_sim.js` (PIXI 4 và 5 giả lập). Thử máy: một game MV
và một game MZ trên máy Mali: bản đồ không còn đường kẻ, không ô nào vẽ sai; cùng hai game trên máy Adreno: y như cũ.
Console có dòng "[AGVN] RPG Maker: shader bản đồ (MV|MZ) dựng với highp…".

### F5. Chưa lấy, có lý do

- **Nhạc MZ phát sớm** (BGM/BGS qua `vorbisdecoder.js`): đổi đường âm thanh của mọi game MZ, giải mã bằng một nhân thay cho
  bộ giải mã của máy. Lợi trên máy rất yếu, có thể tốn CPU hơn trên máy khác; phải đo trước. Từ 29/12/2026 có trong app
  dưới dạng công tắc theo game, tắt sẵn (`html-music.js`, viết lại): ☰ → "Chữ và plugin của game". Game MZ nào phải chờ
  nhạc từ 1 giây trở lên cũng ghi một dòng "nhạc nền: chờ … giây" vào nhật ký, bật hay tắt.
  - Động cơ MZ thật trong Chrome trên PC, bài 500 giây (8 MB): từ lúc gọi nhạc tới lúc có tiếng 1,8 giây còn dưới 0,2;
    giải mã xong cả bài 1,7-2,0 giây so với 2,2-2,4.
  - Bài không có thẻ lặp: động cơ coi phần đã giải mã là cả bài, nên đoạn đầu phát lại chồng lên giữa bài khi máy giải mã
    chậm hơn phát. App báo trước độ dài thật (đọc ở trang Ogg cuối). Bài nối từ giữa chừng (sau trận đấu, tải save) chờ
    giải mã tới chỗ đó. Bài ngắn hơn 512 KB, không phải Vorbis, hay bộ giải mã đó không đọc được thì trả lại máy.
- **Xếp hàng `decodeAudioData`:** trên máy nhiều nhân, giải mã song song nhanh hơn xếp hàng; AGVN chưa có báo cáo treo.
- **`latencyHint: playback`:** thêm độ trễ tiếng cho mọi game.
- **Bộ đệm TextPicture, nền đen/poster video:** sửa cho Chromium 109/124 của họ; AGVN dùng WebView của máy.
