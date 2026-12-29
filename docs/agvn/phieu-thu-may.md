# Phiếu thử máy

Lập ngày 29/12/2026. Phiếu gộp 183 ô thử nằm rải ở `tu-sua-loi.md`, `hieu-nang-moi-may.md` và `phases/`; tới nay chưa ô
nào được đánh dấu. Từ giờ ghi kết quả ở đây, ô cũ chỉ để tra chi tiết (danh sách ở cuối phiếu). Bản sau có phần nào phải
thử trên máy thì thêm một dòng vào lượt hợp với nó.

- Mỗi lượt là một lần cầm máy, với một hai game. Lượt trên chạm tới nhiều người chơi hơn lượt dưới, xếp theo 125 ca hỗ trợ
  về app từ 10/11 tới 24/12/2026. Riêng máy Mali (chừng bốn trong mười ca có ghi đời máy không phải Snapdragon) đứng cuối
  vì phải nhờ máy của người khác.
- Xong lượt nào ghi vào bảng: ngày, máy và bản app, ĐẠT hay HỎNG, tên ảnh. Ảnh để ở `C:\AGVN\phieu-thu`, đừng đưa vào kho
  mã: trong ảnh có tên game của khách. HỎNG thì "Gửi nhật ký" rồi hãy chơi lại.

| Lượt | Việc | Ngày | Máy, bản app | Kết quả | Ảnh |
|---|---|---|---|---|---|
| 1 | Game Windows đang chạy tốt | | | | |
| 2 | "Tự sửa lỗi" từ đầu tới cuối | | | | |
| 3 | Game mở không lên | | | | |
| 4 | RPG Maker MV, MZ | | | | |
| 5 | Ren'Py 8 và 7 | | | | |
| 6 | RPG Maker XP, VX, VX Ace, 2000, 2003 | | | | |
| 7 | Phim, Proton 10, Proton 11, .NET | | | | |
| 8 | Hết RAM, nóng, hết pin | | | | |
| 9 | Chữ, khung hình, thư mục có dấu | | | | |
| 10 | KiriKiri | | | | |
| 11 | Unreal, Godot | | | | |
| 12 | Quay video, TV, Big Picture | | | | |
| 13 | Bàn phím, chuột, tay cầm thật | | | | |
| 14 | Bản mới của game, mod, tệp nén, gói tải thêm | | | | |
| 15 | Máy Mali, PowerVR, máy yếu | | | | |
| 16 | Chế độ máy bay, trước mỗi bản | | | | |

**Đã thấy chạy trên POCO ngày 29/12/2026**, khi thử bản kế tiếp, nên không có trong phiếu: RPG Maker 2000 bằng EasyRPG và
Ruby 1.8.7 với game tự dựng, thanh "Thoát game?", nút tạm dừng, khung game nhỏ được phóng to, game MV/MZ thiếu tệp.

## 1. Game Windows đang chạy tốt

Cần một game Unity đã chơi được, có phim, có thanh trượt (âm lượng) để kéo.

1. Chơi 5 phút, qua một cảnh tối: không thanh hay hộp nào hiện lên. Dòng "Đang khởi động" mất khi game vào menu.
2. Kéo thanh trượt qua lại khoảng 20 lần rồi mới nhả: nó theo ngón tay tới lúc nhả. Nút trong menu chạm một lần ăn một lần.
3. Phim trong game có hình, có tiếng.
4. Sang app khác một phút rồi quay lại: game chạy tiếp, không bị hỏi, nhật ký không ghi `Đứng hình` cho lúc đó.
5. Lưu, bấm "Thoát game" rồi bấm Home ngay. Mở lại: save còn, nhật ký ghi `Thoát: game tự đóng sau … ms`.
6. Đang chơi thì vuốt tắt app rồi mở lại: không bị hỏi gì, nhật ký ghi `Người chơi vuốt tắt AGVN`.
7. Bật "Toàn màn hình cho mọi game", mở mỗi loại một game: kín màn hình, nút ở mép phải và mép dưới vẫn trúng.
8. Một game Windows 2D đời cũ (không dùng DirectX 9 trở lên hay OpenGL), bật HUD: có số FPS. Chọn HUD "Cổ điển", thoát,
   mở lại: HUD vẫn hiện.
9. "Cửa sổ nổi": ô nhỏ chỉ có hình game, không phím, không HUD, tiếng vẫn chạy. Tắt rồi mở màn hình: game chạy tiếp. Đóng
   ô nhỏ: hết tiếng. Phóng to lại: phím và HUD về đủ.
10. Bật "Tự ẩn phím ảo khi không chạm", để yên 5 giây rồi chạm đúng chỗ một nút: phím hiện lại, game không nhận nút đó.
    Chạm lần nữa: nút ăn.
11. Mở app ghi chú trong cửa sổ nổi của máy (không phải của app) cạnh game Windows, gõ vài chữ: ghi lại game chạy tiếp, đứng
    hay văng, và `adb shell dumpsys activity activities | grep -i resumed` lúc đó. Chạm lại vào game: phím ảo vẫn ăn. Chạy
    tốt thì mới thêm một dòng vào Hướng dẫn.
12. "Ưu tiên luồng chính của game", trên POCO và trên một máy MediaTek. Chọn game chậm vì CPU (HUD báo GPU dưới 85%), "Giới hạn
   FPS" để Tắt, rút sạc, máy nguội. Đứng một chỗ trong cảnh đông vật nhất: **tắt 3 phút, bật 3 phút, tắt 3 phút, bật 3 phút**,
   không thoát game, rồi tắt ô đó và "Gửi nhật ký". `su-kien.txt` có bốn dòng `Ưu tiên luồng chính của game …`, chép vào bảng.
   Nhân nào mạnh thì xem xung từng cụm trong `thiet-bi.txt`.

   | Máy, game | Quãng | FPS | Luồng chính (% một nhân) | Chạy trên nhân | Mức ưu tiên cao | Nhiệt pin |
   |---|---|---|---|---|---|---|
   | | tắt 1 | | | | | |
   | | bật 1 | | | | | |
   | | tắt 2 | | | | | |
   | | bật 2 | | | | | |

   Cả hai lần bật đều hơn hai lần tắt từ 5% FPS, trên cả hai máy: giữ ô này. "Mức ưu tiên cao" gần 0 khi bật là máy không cho.
13. "Khớp nhịp màn hình": một game Windows giữ được trên 40 FPS, "Giới hạn FPS" 30. Đứng ở một cảnh có chuyển động, chạy
   `python .\tools\agvn\do-nhip-khung.py 300` hai lần: ô đó tắt, rồi bật. Làm ở màn 60, 90 và 120 Hz (chọn trong Cài đặt của
   máy), rồi một lần 60 FPS trên màn 60 Hz. Chép hai số "đúng nhịp" và "đứng lâu hơn" vào bảng.

   | Máy, game, màn | Tắt: đúng nhịp / lâu hơn | Bật: đúng nhịp / lâu hơn | Dòng `Đứng hình` lúc bật |
   |---|---|---|---|
   | | | | |

   Sau đó chơi 30 phút với ô bật, "Gửi nhật ký". Dòng `Đứng hình` nào ghi `có thể do giới hạn FPS giữ game`, hoặc `game đứng
   chờ, gần như không chạy`, là lỗi của ô này: để tắt và gửi tệp. Không dòng nào như vậy, và "đúng nhịp" khi bật trên 97% mà
   hơn hẳn khi tắt ở cả ba tần số, thì có thể bật sẵn (`AgvnFramePacing.enabled`).
14. Hãng máy có tự hạ hình, khoá FPS của AGVN không (mục 5 ở cuối `hieu-nang-moi-may.md`). Hai, ba hãng máy, Android 13 trở lên.
    - Hãng đã đặt gì: `adb shell device_config get game_overlay com.agvn.player` (chép lại kết quả, `null` là không đặt gì).
      Chế độ đang dùng: dòng `chế độ game Android` trong `thiet-bi.txt`, và chỗ AGVN trong Game Turbo hay Game Booster của máy.
    - Chơi một game Windows, HUD bật, "Giới hạn FPS" Tắt. Mỗi chế độ của Game Turbo 3 phút ở cùng một cảnh, thoát game rồi
      mở lại sau mỗi lần đổi: ghi FPS và chụp màn hình, phóng to xem chữ có mờ đi không.
    - Muốn thấy cảnh "bị hạ" trông thế nào: `adb shell device_config put game_overlay com.agvn.player
      mode=2,downscaleFactor=0.7:mode=3,downscaleFactor=0.5` (một dòng), `adb shell cmd game mode performance com.agvn.player`,
      mở lại app. **Xong phải trả lại:** `adb shell cmd game mode standard com.agvn.player`, rồi `device_config put` đúng giá
      trị đã chép, hoặc `adb shell device_config delete game_overlay com.agvn.player` nếu lúc đầu là `null`.

    | Máy, Android | Hãng đặt sẵn | FPS và hình ở từng chế độ | Bị hạ hình hay khoá FPS? |
    |---|---|---|---|
    | | | | |

    Có máy bị: chọn B (từ chối). Không máy nào: để như bây giờ.
15. Game 3D quay góc nhìn khi giữ chuột (chạy bằng Windows): "Camera 3D" → "Kéo ngón tay để xoay", chọn đúng nút, kéo một mạch
   từ giữa tới mép. Góc nhìn dừng ở mép thì bật "Kéo tới mép màn hình vẫn xoay tiếp" và kéo lại: xoay tiếp sau một nhịp
   khựng ngắn, không lần nào giật ngược, không bấm nhầm vật ở giữa màn hình. Nhật ký ghi `con trỏ tới mép màn hình`.

## 2. "Tự sửa lỗi" từ đầu tới cuối

Cần một game DirectX đang chạy tốt.

1. Trong "Cấu hình", đổi sang một bản DXVK mà game không chạy được, rồi mở: hộp hỏi có "Dùng lại cấu hình đã chạy được".
   Bấm: game chạy lại.
2. ⋮ → "Tự sửa lỗi" → "Hình chập chờn, nhấp nháy" → "Thử cách 1": game mở lại, chơi 45 giây thì app hỏi còn lỗi không. Lúc ở
   app khác, hoặc game còn đứng ở màn tải, không tính.
3. "Vẫn còn lỗi": cấu hình về như trước, app đặt cách kế. Khoan mở lại, bấm "🩺 Tự sửa": app nói game chưa chạy lại với cách
   này. Ở thư viện bấm "Tự sửa lỗi" rồi "Chọn lỗi khác": cấu hình về như trước.
4. Thử tới hết: "Đã thử hết cách trong app", cấu hình đúng như lúc đầu. Các game khác không đổi gì.
5. "Màn hình đen dù game vẫn chạy", thử tới "Dùng WineD3D", rồi tự đổi về DXVK trong "Cấu hình" và chơi: "Chưa thử được".

## 3. Game mở không lên

1. Đổi tên thư mục game rồi mở: "Không tìm thấy file của game".
2. Đổi đuôi một tệp ảnh thành `.exe`, thêm vào rồi mở: "File chạy của game không đúng định dạng".
3. Game Unity văng mà đứng hình: "Game bị lỗi và đã dừng", 10 giây sau tự đóng; về thư viện có cách sửa, thử một cách.
4. Game báo "The current resolution is too low" ở Siêu nhẹ: thư viện có nút đổi "Đồ họa" sang Thấp, bấm thì game chạy.
5. Thiếu MFC, OpenAL, PhysX: cần một game 32-bit dùng MFC (exe nạp `mfc100.dll`...) và chép `vcredist_x86.exe` cùng đời vào
   thư mục game. Mở: tắt, thư viện nói "Game thiếu file mfc100.dll" có nút "Lấy mfc100.dll từ bộ cài…". Bấm: game chạy,
   `su-kien.txt` có dòng `Thư viện lấy từ bộ cài`, cạnh exe có `mfc100.dll`. Làm lại với `oalinst.exe` và một bộ cài PhysX:
   hai loại này chưa có bộ cài nào để thử trên PC.
6. "Cho game dùng bộ nhớ theo cách dễ tính hơn": một game Windows đang chạy tốt và một game hay văng bất chợt. Báo "Game tự tắt, văng ra",
   thử tới cách đó, mở lại. `moi-truong.txt` có `WINE_HEAP_DELAY_FREE=1` và `WINE_HEAP_ZERO_MEMORY=1`. Ghi FPS và RAM ở cùng một chỗ, trước
   và sau, rồi chơi game hay văng 30 phút: còn văng không.
7. Game có lớp bảo vệ (`gpShell.dll` cạnh file chạy): "Thêm game" có dòng "Lưu ý: game này có lớp bảo vệ…". Mở, đợi màn đen 20 giây,
   "Thoát game": thư viện nói "Game có lớp bảo vệ mà app chưa chạy được", chỉ có "Gửi nhật ký". Rồi thử chính game đó ở môi trường
   Proton 10 và Proton 11 (chưa ai thử): lên được hình ở bản nào thì ghi lại và gửi nhật ký, để bỏ lời báo cho bản đó.

## 4. RPG Maker MV, MZ ("Chạy nhẹ")

Cần một game MV, một game MZ. Phần vẽ bản đồ viết lại từ bản 0.1.145, game MV/MZ nào cũng dùng, chưa ai soi kỹ trên máy.

1. Chụp bản đồ ở hai, ba nơi, đi qua đi lại: không có đường kẻ mảnh giữa các ô, không ô nào thiếu hay sai hình.
2. Mở menu, chuyển cảnh, chỗ game làm mờ hình: không có sọc ngang.
3. Chạm vào dải giữa màn hình trúng như chỗ khác. Nhạc và tốc độ đi lại như trên PC.
4. Làm lại bước 1 trên một máy Mali, là loại máy từng có đường kẻ.
5. Bật HUD, kéo sang góc khác, thoát, mở lại: HUD ở góc đó, xoay dọc cũng vậy. Chạm nhanh vào HUD: game nhận cú chạm.
6. "Cửa sổ nổi": game chạy tiếp trong ô nhỏ, chỉ có hình. Tắt rồi mở màn hình: vẫn chạy. Đóng ô nhỏ: hết tiếng. Lúc còn ô
   nhỏ mà mở game khác trong app: game trước ra lại, có một dòng báo.
7. Mở app ghi chú trong cửa sổ nổi của máy cạnh game: ghi lại game chạy tiếp hay đứng, như bước 11 của lượt 1.
8. ☰ → "Chữ và plugin của game" → "Phần mở rộng (plugin) của game": tắt một plugin dễ thấy, "Lưu và mở game", nó không còn;
   mở lại danh sách, "Bật lại tất cả", nó trở lại. "Tự sửa lỗi" → "Lỗi khác" của game đó cũng có mục này.
9. Năm bản Việt hoá có câu tràn khung: bật lần lượt ba mục chữ. Câu dài sang dòng sau, không mất chữ, chữ đủ dấu, màu và biểu
   tượng trong câu còn đúng chỗ. Tắt cả ba: khung thoại như cũ.

## 5. Ren'Py 8 và 7 ("Chạy nhẹ")

Cần một game Ren'Py 8, hai game Ren'Py 7 (mới có một game chạy thử ngày 18/12).

1. Game Ren'Py 7: có hình, nhạc, chữ Việt đủ dấu; lưu, thoát, mở lại. "Chạy bằng Windows": save của bản Windows còn nguyên.
2. Game lớn đang nạp thì sang app khác 20 giây rồi quay lại: game vẫn vào.
3. "Đồ họa" ở Thấp: thư mục `game` có `zz_agvn_mem.rpy`. Kéo lên Cao, mở lại: tệp đó mất.
4. Game dừng vì lỗi script, thoát ra: thư viện hỏi "Game báo lỗi khi Chạy nhẹ" và có nút "Chạy bằng Windows".
5. Game chậm: bấm cách sửa trên thanh, "Mở lại game ngay": game tự mở lại và chơi được.
6. "Cửa sổ nổi" ở một game Ren'Py 8 và một game Ren'Py 7, các bước như bước 6 của lượt 4. Phóng to lại: chữ và hình nét như
   cũ. Sau đó "Chạy bằng Windows": game mở bằng Windows, không bị báo "Game trước vẫn đang chạy".
7. Bật "Tự ẩn phím ảo khi không chạm", đọc 5 phút: phím ẩn sau 5 giây. Chạm giữa màn hình: qua câu, phím hiện. Phím ẩn rồi
   chạm đúng chỗ "Tua" hay "Menu": chỉ hiện phím, câu chuyện đứng yên.

## 6. RPG Maker XP, VX, VX Ace, 2000, 2003 ("Chạy nhẹ")

1. Game VX Ace dừng vì lỗi script: "Thử Ruby đời cũ", game chạy, nhật ký ghi `ruby=1.9.3`. Chưa có kết quả máy nào.
2. Một game 2000, một game 2003 (game thật, nên có game tiếng Nhật): chữ đúng, có nhạc MIDI, đánh trận được, "Tua nhanh"
   được. Lưu rồi "Chạy bằng Windows": thấy save đó.
3. Game thiếu RTP: các bước ở `tai-rtp-rpg-maker.md`.

## 7. Phim, Proton 10, Proton 11, .NET

1. Phim đen ở Proton 9 → "Chạy lại bằng Wine mới": game tự mở lại, phim phát, save còn.
2. Phim vẫn lỗi → "Chạy lại bằng Proton 11", rồi các bước ở `proton-11.md`. Chưa có kết quả máy nào.
3. Game đen hoặc tự tắt ở Proton 10 → "Chạy bằng Wine cũ (Proton 9)": game về Proton 9, save còn.
4. Game .NET: lần đầu "Đang cài .NET cho game", lần sau không cài lại. Nhạc MIDI: các bước ở `nhac-midi.md`.
5. Phim của game Unreal đời mới trên Snapdragon: phim mở đầu và phim nền màn tiêu đề không sọc, đúng màu, không giật hơn
   trước. `su-kien.txt` ghi `hình của phim chép từng hàng (libagvnmovie.so)` và `chờ GPU ghi xong từng khung phim`. Vẫn sọc
   thì ghi lại dòng `Phim trong game: …`. Một phim 1920x1080 đã đạt trên POCO ngày 29/12/2026; cần thêm phim cỡ khác và một
   máy Adreno đời 6xx hoặc 7xx.
6. Môi trường dùng chung tệp của Wine (`AgvnWineLinks`), đang tắt. Tạo hai môi trường Proton 9, một cái bật "Môi trường nhẹ
   hơn khoảng 400 MB". So "Dung lượng" của hai cái, và chỗ trống của máy trước và sau: cái bật nhẹ hơn chừng 450 MB.
   Nhân bản 5 game vào cái bật (DirectX 9, 11, 12, game 32-bit, game DirectDraw), mỗi game chơi vài phút rồi đổi qua lại
   DXVK 1.10.3, 2.x, WineD3D và DDraw, mỗi lần mở lại. Rồi chạy `vcredist_x86.exe`, `vcredist_x64.exe` trong cái bật.
   Sau mỗi lần, `su-kien.txt` phải ghi `File của Wine đổi từ khi có môi trường: 0/…`, và game ở môi trường cũ vẫn chạy. Làm
   lại với Proton 10. Đạt hết thì đổi `AgvnWineLinks.EVERY` thành `true`.
7. "Chặn mạng của game" (`AgvnNoNetwork`): một game Windows có màn đăng nhập, bảng tin hay bảng xếp hạng. Tắt: game vào mạng
   như cũ. Bật, mở lại: game báo mất mạng ngay, không treo; chuột, bàn phím ảo, tay cầm, tiếng, phim vẫn chạy;
   `su-kien.txt` ghi `Chặn mạng của game (libagvnnonetwork.so)`, nhật ký Wine không có dòng `without the kernel's filter`.
   Bấm một nút mở trang web trong game: trình duyệt của máy không mở. Thử một máy Android 10 hay 11 (Linux cũ hơn 5.7).
8. Tiếng trễ và tiếng rè theo từng đường tiếng. Chưa khách nào báo trễ qua Bluetooth, nên đo trước rồi mới sửa tiếp. Cần một tai
   nghe Bluetooth thật, một máy thứ hai quay chậm 240 hình/giây, và một game Windows ở Proton 10 có tiếng ngay khi bấm
   (nút menu, tiếng súng).
   - Đổi đường tiếng: PulseAudio-GN và ALSA trong "Cấu hình". Đường thẳng: "Tự sửa lỗi" → "Không có tiếng, tiếng rè hoặc lắp" →
     "Phát tiếng thẳng ra Android". Mở lại game sau mỗi lần đổi. Đúng đường thì
     `adb shell dumpsys media.audio_flinger` có luồng của app lúc có tiếng.
   - Độ trễ: máy thứ hai quay cả ngón tay lẫn tiếng (loa máy; với tai nghe thì để một bên sát micro). Đếm số hình từ lúc nút
     đổi hình tới lúc sóng tiếng bật lên, chia 240. Đo 5 lần, lấy số giữa. Làm thêm một app khác (YouTube, một game Android) với
     cùng tai nghe: phần đó là của tai nghe, app không bớt được.
   - Rè: chơi cảnh nặng 5 phút trên một máy yếu, đếm số lần rè hay khựng tiếng.
   - Mỗi đường tiếng, lúc đang có nhạc: cắm rồi tháo tai nghe, bấm ⏸ 10 giây, sang app khác 1 phút, gọi vào máy. Sau mỗi lần
     tiếng phải còn, đúng cao độ (không nhanh, không chậm). Thử một game 32-bit và một máy Mali.

   | Máy, game | Đường tiếng | Trễ loa (ms) | Trễ Bluetooth (ms) | Số lần rè / 5 phút | Mất tiếng ở bước nào |
   |---|---|---|---|---|---|
   | | PulseAudio-GN | | | | |
   | | ALSA | | | | |
   | | Thẳng ra Android | | | | |

   Đường thẳng bớt trễ từ 40 ms trở lên hoặc hết rè, không mất tiếng ở bước nào: giữ cách sửa, và có thể thêm vào danh sách
   "Driver âm thanh". Mất tiếng hay lệch cao độ ở một bước: bỏ `audio-direct` khỏi `report-sound` trong `game-problems.json`.
9. Nhảy tới giữa phim trong game web, trên một máy WebView mới và một máy WebView cũ nhất đang có. Trên PC:
   `python tools\agvn\thu-phim\tao-thu-phim.py C:\AGVN\thu-phim --ffmpeg <ffmpeg.exe>`, chép thư mục đó vào máy, thêm vào app như
   một game web, mở, đợi 3 phút, chụp bảng. Dòng "Đang dùng" HỎNG ở ba phim đầu là đúng như dự đoán. Dòng "Từng khúc, WebView
   cắt" ĐẠT cả bốn ô trên mọi máy thì đổi `AgvnHtmlResponse.file` sang cách đó được; máy cũ HỎNG dòng này mà ĐẠT dòng "app
   cắt" thì phải đo lúc mở game rồi mới chọn. Sau khi đổi phải thử lại một game MV có phim ở màn tiêu đề.

## 8. Hết RAM, nóng, hết pin

1. Bật Tiết kiệm pin rồi mở game: hỏi một lần, "Chơi luôn" thì vào; trong 24 giờ không hỏi nữa.
2. Mở nhiều app nặng rồi mở game: "RAM trống chưa đủ". Đóng bớt app, "Kiểm tra lại": số MB tăng.
3. Chơi tới khi gần hết RAM: có thanh báo. Máy tắt game thì thư viện hỏi "Game tự tắt lúc máy gần hết RAM"; lần mở sau nhật
   ký ghi `Tiết kiệm RAM như Siêu nhẹ`. Game đen lâu vì đang tải thì không bị hỏi "Màn hình game vẫn đen".
4. Chơi tới khi máy nóng: "Máy đang nóng". "Máy bố, bố biết": 24 giờ tới không báo nữa.
5. Game nặng trên máy yếu: chừng 2,5 phút sau có "Game đang chạy chậm" với nút hạ "Đồ họa".
   - Bấm "Để app thử từng cách và đo", "Mở lại game ngay", vào lại đúng chỗ vừa chậm, chơi 5 phút: không có thanh "Game đang
     chạy chậm", mà có thanh ghi hai số FPS. So số sau với HUD.
   - Không nhanh hơn: thoát, xem "Cấu hình": như trước khi thử. Nhanh hơn: "Tự sửa lỗi" của game có dòng đầu "Trả lại như trước
     khi app chỉnh cho game nhanh hơn", bấm thì cấu hình về như lúc đầu.
   - Mở lại rồi thoát sau 2 phút, ba lần: lần thứ ba nhật ký ghi `Tự chỉnh khi chậm: chưa đo được`, cấu hình như cũ.
   - Làm trên hai máy khác chip. Chơi lại cùng một chỗ hai lần mà không đổi gì, ghi FPS cả hai lần: lệch quá 15% thì mức này
     còn thấp, phải nâng `AgvnTuneRules.BETTER`.
6. Game "Chạy nhẹ" trên màn 120 Hz: `adb shell dumpsys SurfaceFlinger | grep -i refresh` ra 60 Hz khi chơi, thoát thì như cũ.
7. Nghe điện thoại giữa game, một game Windows để PulseAudio rồi để ALSA: gọi vào máy, nghe 1 phút, cúp, quay lại game. Game
   chạy tiếp và **còn tiếng**. Làm lại: đang chơi thì cắm rồi rút tai nghe. Máy tự tắt game lúc đang gọi thì gửi nhật ký.
8. Nút tạm dừng ⏸: `adb shell dumpsys media.audio_flinger | grep -i -A3 standby` lúc đang chơi rồi sau khi bấm ⏸ 5 giây: đường tiếng
   của app nghỉ (`Standby: yes`), cả PulseAudio lẫn ALSA. Bấm ⏸ lần nữa: có tiếng lại ngay. Bấm ⏸, sang app khác, quay lại:
   game vẫn dừng, tiếng vẫn nghỉ. Bấm ⏸ rồi "Thoát game": thoát bình thường.
9. Pin qua đêm: sạc 100%, rút dây, tắt Wi-Fi. Đêm 1: mở game Windows, tắt màn hình, 8 giờ. Đêm 2: bấm ⏸ rồi tắt màn hình. Đêm 3:
   không mở app. Trước mỗi đêm `adb shell dumpsys batterystats --reset`, sáng ghi % pin và
   `adb shell dumpsys batterystats com.agvn.player`. Hai đêm đầu hơn đêm 3 từ 5% trở lên thì gửi các tệp đó. Sáng dậy game
   còn đó hay đã bị máy tắt cũng ghi lại.
10. Game tự chọn đồ họa theo bộ nhớ hình: 5 game (hai Unreal, hai Unity, một engine khác), mỗi game **xoá cài đặt đồ họa đã
    lưu** trước mỗi lần. "Bộ nhớ thiết bị tối đa" để 0, 4096 rồi 2048: ghi mức game tự chọn, FPS và một ảnh cùng một chỗ.
    Không game nào đổi mức thì bỏ cách "Báo cho game là máy có … MB bộ nhớ hình".

## 9. Chữ, khung hình, thư mục có dấu

1. Để game trong thư mục có dấu tiếng Việt: mở được, chữ trong menu và hộp thoại đủ dấu.
2. Game tiếng Nhật ra ô vuông: "Chữ lỗi, ô vuông, ký tự lạ" → "Chạy game bằng tiếng Nhật": chữ đúng.
3. Game 1280×720 ở Thấp: "Game bị tràn ra ngoài màn hình", bấm đổi màn hình, mở lại: thấy đủ. Đổi rồi vẫn tràn thì lần sau
   app thôi mời đổi và trả màn hình cũ.
4. Trả RAM của cửa sổ đã đóng, bộ vẽ Vulkan (mặc định): mở và đóng một hộp thoại của game hay của trình quản lý tệp 100 lần,
   rồi đổi cỡ màn hình của một game DXVK 10 lần trong cài đặt của nó. `adb shell dumpsys meminfo com.agvn.player`, dòng
   DMA-BUF (máy không có dòng đó thì `Gfx dev` và `EGL mtrack`), đo lúc đầu, sau 20 lần và sau 100 lần: từ lần 20 không tăng
   quá 40 MB. Không ô đen, không chớp đen lúc đổi cỡ, không văng. Thoát game: `su-kien.txt` có dòng "Hình của cửa sổ đã
   đóng hoặc đổi cỡ" với số đã trả.
5. Làm lại bước 4 với "Bộ dựng hình" EGL rồi DisplayX, chỉ phần hộp thoại: hình đúng, không văng.
6. Máy mạnh, một game Unity và một game Unreal: menu trong game, "Giới hạn FPS" 30 có dòng "Máy này khoẻ, bạn nên thử 60
   FPS". Kéo lên 60: dòng đó mất, game mượt hơn. Chơi 10 phút, ghi FPS và nhiệt.
7. Một game DXVK, ở thư viện: "Tự sửa lỗi" → "Hình có đốm đen, mảng đen, sọc hoặc sai màu" → "Thử driver bằng ảnh mẫu": dưới
   15 giây có câu trả lời, bấm OK thì về lại danh sách cách sửa. Làm với Turnip rồi với driver của máy. "Gửi nhật ký",
   `thiet-bi.txt` có dòng `Driver vẽ ảnh mẫu`: trên máy vẽ tốt là `sai 0 / 0 / 0 điểm`, và phần lớn trong 12 ảnh bị ngắt
   thật. Số ảnh bị ngắt là 0 thì phép thử chưa bắt được lỗi cần bắt trên máy đó: ghi lại đời máy. Nên có một máy
   Adreno 710, 720 hoặc 722.
8. Phông của app: 5 game Windows chữ đang đúng (một game cũ vẽ chữ kiểu Windows, một game Nhật, một game Trung, một game Việt hóa,
   một game Unity). "Chữ lỗi, ô vuông, ký tự lạ" → tới cách "Cho game dùng phông chữ có sẵn trong app". Chụp cùng một màn trước
   và sau: ghi game nào chữ đổi nét, mất dấu hay lệch dòng, và lần mở lâu thêm mấy giây. "Vẫn còn lỗi": chữ về như cũ.

## 10. KiriKiri

Cần ba game không khoá đang chạy tốt bằng Windows: một game thường, một game có phim mở đầu, một game có bản dịch tiếng
Việt. Chưa có kết quả máy nào.

1. Từng game: "Cách chạy" → "Chạy nhẹ", rồi các bước ở `kirikiri.md`, mục "Thử máy". Bước 11 (từng phím) trước tiên: phần
   phím làm theo mã nguồn và bảng phím trong thư viện, chưa nghe game nào trả lời.
2. **So với krkr2 2.0.0** (cài APK arm64 của dự án đó làm app riêng, chỉ trên máy thử; chưa đưa gì vào AGVN Player). Mỗi game
   chơi cùng một đoạn 10 phút ở cả hai, chép thư mục game làm hai bản để save không lẫn. Ghi:

   | Game | Bản | Vào tới menu (giây) | Chữ, dấu tiếng Việt, ngắt giữa từ | Phim | Nhạc, tiếng | Lưu, nạp | FPS, máy nóng | Lỗi |
   |---|---|---|---|---|---|---|---|---|
   | thường | đang có | | | | | | | |
   | thường | 2.0.0 | | | | | | | |
   | có phim | đang có | | | | | | | |
   | có phim | 2.0.0 | | | | | | | |
   | tiếng Việt | đang có | | | | | | | |
   | tiếng Việt | 2.0.0 | | | | | | | |

   Khi nào thì đổi engine: `kirikiri.md`, mục "So với krkr2 2.0".
3. Chạy bằng Windows, thêm mới một game 1280×720: hộp xem trước, phần "Chi tiết", ghi "Độ phân giải: 1280x1024", hình được phóng vừa màn hình.
4. Game đen mãi lúc mở: chừng 30 giây sau có "Đổi màn hình game thành 1280×1024". Bấm, mở lại: có hình.
5. Phim không phát: "Phim trong game không phát được" có "Bỏ qua phim" và "Chạy lại bằng Wine mới", thử cả hai.
6. "Vẽ phim của game KiriKiri trong khung hình của game": một game KiriKiri Z có phim mở đầu phát được. Báo "Hoạt ảnh, video hoặc hiệu
   ứng không chạy", chọn cách đó, mở lại: phim nằm trong hình game, có tiếng, hết phim vào menu. Ghi phim mượt hơn hay kém hơn.

## 11. Unreal, Godot

1. Thêm một game Unreal: app chọn đúng tệp `…-Shipping.exe`, vào chơi được; FPS, RAM, nhiệt không kém bản trước.
2. Unreal báo "Feature Level 11.0" hoặc "GameThread timed out", bấm OK: thư viện nói đúng lỗi, thử nút đầu.
   Unreal 5 tắt sớm và `su-kien.txt` ghi `Game nạp d3d12.dll của Wine`: nút "Cho game Unreal vẽ bằng DirectX 11" đứng trước nút VKD3D.
   Bấm, mở lại: game vào menu. Game báo không có DirectX 11 thì "Vẫn còn lỗi" bỏ tham số `-dx11`.
3. Godot chạy bằng Windows: "Game chậm, giật, lag" → cách đầu là "Chạy nhẹ". Save còn; "Vẫn còn lỗi" thì về Windows.
4. Godot "Chạy nhẹ" có đốm đen: cách đầu là đổi giữa Vulkan và OpenGL. Game có Spine: nhân vật Spine cử động.

## 12. Quay video, TV, Big Picture

1. Quay 30 giây ở một game Windows, một game web, một game KiriKiri (nút nằm trong thông báo). Dừng bằng app, bằng thông
   báo, bằng nút của Android: tệp nào trong `Movies/AGVN-Player` cũng mở được, hình khớp tiếng. Chưa có kết quả máy nào.
2. Từ chối quyền ghi âm: vẫn quay được, không tiếng. Đang quay mà vuốt tắt app: ghi lại tệp còn mở được không.
3. Bật Big Picture rồi để một game lỗi: hộp hỏi hiện ngay trong đó.
4. Quay cùng một cảnh, chọn "Hình vừa" rồi "Hình nét hơn": tệp mở được, cỡ hình và số MB mỗi phút gần đúng như hộp đã ghi, FPS
   trên HUD lúc quay kém lúc không quay bao nhiêu. Lần sau mở hộp: vẫn chọn như trước. Từ PC,
   `ffprobe -v error -select_streams v -show_entries stream=width,height,avg_frame_rate <tệp>` cho số khung thật mỗi giây.
   Mọi bước 1, 2, 4 tốt rồi mới làm tiếp phần thu micro và lưu 30 giây vừa chơi.
5. "Đưa hình ra TV", một game MV, một game MZ, một game Tyrano hoặc Twine. Chưa nối TV: menu không có mục này. Nối bằng dây
   HDMI, rồi bằng "Truyền màn hình" của máy: mục hiện ra. Không có TV thì thử trước bằng màn hình giả:
   `adb shell settings put global overlay_display_devices 1920x1080/240`, xong thì `adb shell settings delete global overlay_display_devices`.
   - Bật: TV chỉ có hình game, đầy màn; điện thoại có phím ảo trên nền đen. Game chạy tiếp, không nạp lại, có tiếng.
   - Phím ảo và tay cầm thật ăn. Vuốt: vòng tròn trên TV đi theo; chạm nhanh: bấm đúng chỗ vòng tròn; giữ yên rồi kéo: kéo
     được; chạm hai ngón: Hủy (MV, MZ) hoặc chuột phải; trượt hai ngón: lăn.
   - Mở menu, đóng menu. Sang app khác rồi quay lại: TV soi gương rồi lại có game. Tắt mục này: hình về điện thoại.
   - Rút dây khi đang chơi: hình về điện thoại, có dòng báo, game chạy tiếp. Bật lại rồi "Thoát game": app không văng.
   - Chỗ game cho gõ chữ trong ô của trang: hình về điện thoại kèm bàn phím, gõ xong hình tự ra lại TV.

## 13. Bàn phím, chuột, tay cầm thật

1. Bàn phím: chữ, mũi tên, Enter, Esc tới game; nhật ký ghi `Bàn phím "…": phím tới game`.
2. Chuột: con trỏ đi theo, bấm trái, phải, lăn được, kể cả sau khi mở rồi đóng menu bên. Chạm màn hình thì con trỏ ẩn.
3. Tay cầm: nút, D-pad, cần gạt đều ăn. Đang gán phím mà tắt tay cầm rồi xoay máy: app không văng.
4. "Tay cầm" trong menu, một game Windows, một game web, một game Ren'Py và một game Godot: bấm từng nút, dòng của nút đó
   sáng lên. Đổi A thành một phím, cần trái thành W A S D: game nhận phím, không nhận nút cũ. Giữ nút rồi mở menu: phím
   không bị kẹt. Thoát, mở lại: vẫn như đã đổi. "Mặc định": tay cầm chạy như trước.
5. Game Windows: đổi A và B cho nhau, cần phải thành di chuột, đảo lên xuống, kéo vùng chết lên 40%.
6. "Hai ngón như chuột" trong menu của game Chạy nhẹ (mặc định tắt). Ren'Py: trượt hai ngón trong Lịch sử thì danh sách
   lăn, ngoài màn truyện thì quay lại câu trước; chạm hai ngón mở menu game. Game web (Tyrano, Twine): trang lăn, chạm hai
   ngón là chuột phải. Godot: danh sách dưới ngón lăn. Một ngón vẫn chạm, kéo như thường; phím ảo bấm cùng lúc vẫn ăn.
   Bật thêm "Phóng to": hai ngón phóng hình. Game RPG Maker không có mục này.

## 14. Bản mới của game, mod, tệp nén, gói tải thêm

1. Thêm bản mới của một game đã chơi, ở thư mục khác (một game Unity, một game MV): "Đây là bản mới của", vào thấy save cũ.
2. Game có BepInEx: "Game đứng hình, treo" có "Chạy game không có mod". Thử, rồi "Vẫn còn lỗi": mod chạy lại.
3. Cài lại một bản DXVK, VKD3D hay Box64 đã có, rồi một tệp hỏng: app báo, không văng.
4. Đang giải nén một tệp từ 2 GB trở lên thì buộc dừng app, rồi mở lại: "Có phần giải nén dở" kèm dung lượng. "Giải nén
   lại": ra đủ game. Làm lại rồi bấm "Xóa": máy trống thêm đúng chừng đó. Làm lại rồi bấm Back: lần mở sau không hỏi nữa.
5. Game có tệp `.sha256` đi kèm: để tệp đó cạnh thư mục game. Chạm bìa game → "Nâng cao" → "Kiểm tra tệp của game": "Tệp của
   game còn đủ". Xóa một tệp, sửa một tệp rồi kiểm lại: nêu đúng hai tệp đó. Đang kiểm mà sang app khác: có thông báo phần
   trăm, rồi kết quả.
6. Tệp nén mới, tệp đã bỏ qua, trình chọn tệp nén: mục "Thử máy" ở `tep-nen-moi-trong-download.md`.
7. Đo xem 7-Zip giải `.7z` nhanh hơn bao nhiêu, trên một máy mạnh và một máy 4 GB RAM. Cần một tệp `.7z` không mật khẩu
   từ 2 GB trở lên trong Download; máy nguội, màn hình sáng.
   - Trong app: "Thêm từ tệp nén", bấm giờ từ lúc chọn tệp tới lúc hộp giải nén đóng.
   - Từ PC: `adb shell pm path com.agvn.player` ra đường dẫn của `base.apk`; thay `base.apk` bằng `lib/arm64/libagvn7zz.so`:
     `adb shell "time <đường dẫn đó> x -y -p -o/sdcard/Download/thu7z /sdcard/Download/<tệp>.7z"`.
   - Chạy trong từng thư mục game vừa ra, hai mã phải giống nhau:
     `find . -type f ! -name .nomedia -print0 | sort -z | xargs -0 sha256sum | sha256sum`.
   - Làm hai lần, lần sau đảo thứ tự. 7-Zip nhanh hơn rõ trên cả hai máy, hai mã giống nhau, máy 4 GB không tắt app nào:
     thêm `SEVEN_Z` vào `PROGRAM_FIRST` trong `AgvnUnpack.java` (một dòng). Không thì để như cũ.
8. Quản lý tệp: chép một thư mục game vài GB, khóa màn hình ba phút rồi mở lại: thông báo vẫn chạy phần trăm, chép xong đủ.
   Chép lần nữa, xoay máy giữa chừng: xong thì danh sách tự hiện thư mục mới. Cắt một game đã có trong thư viện sang thẻ nhớ
   rồi dán, sau đó đổi tên thư mục của nó: "Thư viện đã nhận chỗ mới của game", bìa còn, bấm Chơi vẫn vào, save còn.
   Đổi tên cả thư mục một game web không phải RPG Maker (TyranoBuilder): save cũng còn. Đang chép thì buộc dừng app, rồi
   mở lại: "Có phần chép dở" kèm dung lượng, bấm "Xóa" thì máy trống thêm chừng đó.
9. Chạm bìa game → "Nâng cao" → "Chép bản dịch, bản vá", chọn một tệp nén có vài tệp trùng tên với game: hộp hỏi nêu đúng nơi
   chép và các tệp sẽ bị thay. Chép, vào game thấy đổi. Chép thêm một bản nữa đè lên, rồi "Hoàn tác bản gần nhất" hai lần:
   game trở lại như lúc đầu. Thử thêm một game Ren'Py với bản dịch chỉ có `game/tl/<tên>/`: nơi chép đúng là `game/tl`, không
   thay tệp nào của game; vào chơi, thoát, hoàn tác, vào lại: game là bản gốc.
10. Cập nhật app bằng Wi-Fi: hộp tải ghi số MB. Khoá màn hình một phút, mở lại: số MB đã tăng. Tắt Wi-Fi 30 giây (tắt cả dữ liệu
    di động) rồi bật: tải tiếp, không về 0. Bấm "Tải ở nền", mở một game, chờ tải xong: chỉ có thông báo, không gì đè lên game; về
    thư viện thì app hỏi "Cài ngay". Làm lại, lần này thoát một game Windows khi chưa tải xong: về thư viện, app báo tải tiếp ở nền,
    số MB đi tiếp từ chỗ dở.
11. Làm lại khi chỉ có dữ liệu di động: app hỏi trước khi tải. Đang tải bằng Wi-Fi mà tắt Wi-Fi: hộp ghi đang chờ Wi-Fi, bấm "Dùng
    mạng di động" thì tải tiếp. Đang tải bằng Wi-Fi mà bật VPN: vẫn tải, không ghi mất Wi-Fi. Vừa giải nén game vừa tải:
    hai thông báo, "Hủy" cái nào dừng cái đó.
12. Cập nhật xong: Cài đặt → "Cập nhật ứng dụng" → "Bản này có gì mới" có ghi chú. Đổi app sang tiếng Anh: ghi chú tiếng Anh.
13. Máy đang ở bản liền trước (mã trên 162): hộp mời ghi "Chỉ cần tải khoảng … MB". Bấm "Cập nhật": tải vài chục MB, hộp ghi "Đang
    ghép bản mới" dưới một phút, rồi trình cài hiện như thường, cài được. Làm lại trên máy 4 GB RAM: app không văng. Bấm "Hủy" lúc
    đang ghép, rồi "Cập nhật" lần nữa: ghép lại từ đầu, cài được.
14. Một ZIP tên tiếng Nhật kiểu cũ mà chỉ 7-Zip đọc được. Trên PC (7-Zip cho Windows):
    `7z a -tzip -mm=Deflate64 -mcp=932 thu.zip <thư mục có tên tiếng Nhật>`. Giải nén trong app: tên tệp đúng tiếng Nhật.
15. Một ảnh đĩa `.iso` của game Nhật cũ trong Download: mở app thì không bị hỏi; "Thêm từ tệp nén" có liệt kê, chạm vào thì
    giải ra đủ tệp, tên đúng. Trên đĩa là bộ cài: app nói đó là bộ cài và hai cách làm.
16. Một bộ `Game.part1.zip` + part2 + part3 (mỗi tệp chừng 1 GB), máy trống ít hơn cỡ game nhưng nhiều hơn hai phần ba: app
    hỏi "Không đủ chỗ cho cả bộ". "Hủy": không tệp nào mất. Đồng ý, rồi khi part1 đã biến khỏi Download thì buộc dừng app (lần
    nữa: tắt nguồn). Mở lại: "Có phần giải nén dở" với "Giải nén tiếp"; bấm thì chạy tiếp từ phần còn lại, game đủ tệp và vào
    được, part3 còn nguyên tới lúc app hỏi xóa.
17. Máy Android 11 trở lên có thẻ nhớ: "Thêm game" và "Chọn thư mục khác" thấy thẻ và game trên thẻ. Máy gần đầy, giải nén
    một game: app mời "Giải nén vào thẻ nhớ"; đồng ý thì game nằm ở `AGVN` trên thẻ, thêm được, chơi được. Thẻ FAT32 với game
    có tệp trên 4 GB: app nói vì sao không được. Cắm USB thay thẻ: không mời.
18. Trang của game → "Nâng cao" → "Chuyển sang thẻ nhớ hoặc bộ nhớ máy" (máy không có thẻ: không có nút). Chuyển sang thẻ rồi
    chuyển về: mỗi lần đều vào được game, còn save, còn bìa. Máy Android 9 hoặc 10 có thẻ: app nói cần Android 11.
19. Máy Android 16 trở lên: giải nén một tệp từ 2 GB, về màn hình chính rồi khóa máy. Thanh trạng thái có số phần trăm,
    chạm vào ra thông báo có thanh tiến độ và "Hủy"; màn hình khóa cũng có. Xong thì mất. Máy của hãng không cho (hay người
    chơi đã tắt "Cập nhật trực tiếp" của app): vẫn là thông báo như cũ. Chép game trong Quản lý tệp cũng vậy.
20. "Thêm từ tệp nén", chọn một game `.xapk` hoặc `.apks`: app hỏi "Cài game", chạy phần trăm, Android hỏi cài, xong có
    "Đã cài xong". Game có ở màn hình chính, mở vào được. Làm lại với gói có `.obb`: hộp hỏi nói trước là Android không cho
    chép phần dữ liệu. Bấm "Hủy" giữa chừng, và bấm "Hủy" ở hộp hỏi của Android: không cài gì, không báo lỗi. Đang chuẩn bị
    mà sang app khác: có thông báo, quay lại thì app hỏi rồi mới cài. Gói tải dở: "Không đọc được gói này".
21. Một tệp nén có đúng một `.apk`, giải nén vào thẻ nhớ: "Cài đặt" vẫn ra hộp hỏi của Android.
22. "Thêm game" một game web đóng gói, mỗi kiểu một game: `package.nw` cạnh exe; cả game nằm trong exe của NW.js; exe
    đóng bằng Enigma Virtual Box. App hỏi "Bung ra để chạy nhẹ" với số chỗ cần. Bung: hộp thêm game ghi "Chạy nhẹ", vào
    game đủ hình, tiếng, lưu rồi mở lại còn save; thư mục game có thêm `agvn-web`, tệp exe không đổi. Đổi sang Windows ở
    trang của game: vẫn chạy, và với exe Enigma thì còn save của "Chạy nhẹ" (cùng nằm ở `www/save` cạnh exe). Thêm lại game
    đó và chọn "Chạy bằng Windows": như trước đây. Máy gần đầy: app nói thiếu bao nhiêu, không để lại tệp nào. Thay
    `package.nw` bằng bản khác rồi thêm lại game, hoặc chép bằng "Chép bản dịch, bản vá": app hỏi "Bung lại", xong thì chơi
    bản mới, save vẫn còn. Exe của bản mới tên khác (`Game 1.1.exe` thay `Game.exe`): app cũng hỏi. Đã chép một bản dịch rồi
    mới "Bung lại": "Gỡ" bản dịch đó không đụng tới bản mới. Đang bung mà tắt app: lần mở sau có hộp "Có phần chép dở"; tắt
    đúng lúc gần xong 100%: không có hộp đó, hoặc vẫn chơi được bản cũ hay bản mới, không lúc nào game mất trang.
23. Game web đóng gói đã có trong thư viện và đang chạy bằng Windows: đổi tên thư mục game trong Quản lý tệp của máy, "Thêm
    game" ở chỗ mới, chọn bung, rồi "Dùng lại mục cũ". Game vào "Chạy nhẹ"; lưu, rồi "Sao lưu" và "Xuất save" thấy save đó.
24. Driver tải thêm (chỉ khi gói đã đăng): game Windows → "Tự sửa lỗi" → "Hình có đốm đen, mảng đen, sọc hoặc sai màu", bấm "Vẫn còn lỗi" tới "Thử driver
    đồ họa …". App hỏi tải. Bấm "Để sau": game mở bằng driver cũ, lần sau không hỏi. Chọn lại rồi bấm "Tải": game vào được;
    `thiet-bi.txt` ghi driver mới là `ok`. Vào "Tự sửa lỗi" lần nữa: cách đầu là "Quay về driver đồ họa trước", bấm một lần là
    game chạy driver cũ. Game khác không đổi driver. Gói có OpenGL đi kèm: một game OpenGL (Godot 3) ở driver đó, `su-kien.txt`
    có "OpenGL: freedreno đi cùng driver …"; mở xen kẽ với một game OpenGL ở driver cũ, cả hai đều có hình. Bảng 20 loại game: "Driver đồ họa tải thêm" ở `hieu-nang-moi-may.md`.
25. DXVK 3 (chỉ khi hai gói đã đăng, máy Snapdragon có Vulkan 1.4): game Unity ở Proton 11 → "Tự sửa lỗi" → đen màn, có
    "Đổi sang DXVK 3.2.1", tải và cài được, game có hình. Game DirectX 12: tải thêm VKD3D 3.2. Chuyển game về Proton 9: vẫn mở
    được, bằng DXVK 2.3.1. Cùng game đó ở Proton 9 hay 10 thì nút không hiện.

## 15. Máy Mali, PowerVR, máy yếu

Nhờ hai, ba người chơi có máy Mali hoặc Adreno 6xx, 4-8 GB RAM: chơi 5 phút rồi "Gửi nhật ký". Xếp máy sai mức thì sửa
`device-tiers.json`. Khi gặp các cảnh dưới đây thì xin thêm ảnh:

1. Game DirectX đen cả màn: chừng 20 giây sau có "Bật Đồng bộ khung hình". Bấm: có hình.
2. Hộp "Assertion failed!", bấm OK: "Driver đồ họa bị lỗi khi game vẽ hình", thử nút đầu.
3. Godot tự tắt khi vẽ hình: app mời Vulkan, rồi Direct3D 11 (ANGLE).
4. Game nặng: "GPU hết bộ nhớ dựng hình" có nút hạ "Đồ họa".
5. Mali, DXVK Sarek (chỉ khi gói đã đăng): "Đổi sang DXVK Sarek" tải và cài được, game vào được, đúng màu. Rồi đo RAM một giờ
   theo mục "DXVK-Sarek cho máy Mali" của `hieu-nang-moi-may.md`.
6. Mali, bộ giải texture của app: đổi DXVK sang 2.3.1 và "Kiểu giả lập BCn" sang `compute2`: hình đủ, đúng màu như 1.10.3.
   Rồi DXVK 1.10.3 với `compute`, sau đó `astc`: so RAM, FPS, thời gian nạp, chữ nhỏ, ảnh trong suốt; 30 phút mỗi kiểu
   không treo. `wine-cuoi.txt` có dòng `AGVN BCn: …`.
7. Mali G57 và G610, Android 12 trở lên, driver mở PanVK (trước khi đăng gói: cài `panvk-mali-1.7.0.zip` từ tệp ở cấu hình driver của
   game): `thiet-bi.txt` trong "Gửi nhật ký" có dòng "driver Mali trong nhân (kbase)" kèm số. Một game đang đen màn, một game Unity, một game Unreal, một
   game DirectX 9: có hình không, màu đúng không, chơi 30 phút, có lúc RAM gần hết, máy không đứng. Rồi "Tự sửa lỗi": cách đầu là
   "Quay về driver đồ họa trước", bấm một lần thì game chạy lại như cũ.
8. Galaxy có Xclipse, Android 14 trở lên, driver mở RADV (`radv-xclipse-1.9.5.zip`, cài từ tệp): làm như bước 7, thêm một game 3D
   nhiều ảnh lớn. Trên 950 hoặc 960, một game DirectX 12 bật được dò tia: game báo máy không có, máy không treo.

**Làm nét hình trên máy tầm trung: đo trước, mặc định chưa đổi.** Máy mạnh mở game với bước làm nét SGSR bật sẵn, máy khác
thì người chơi tự bật ở "Chỉnh đồ họa". Đo trên hai máy hạng Trung bình (một Snapdragon như 7s Gen 3 hay 870, một Mali), game
Windows, "Bộ dựng hình" Vulkan, "Đồ họa" Trung bình, "Giới hạn FPS" tắt, máy nguội, HUD hiện FPS và GPU:

1. Ba game: một game 3D làm GPU chạy trên 90%, một game 3D nhẹ, một visual novel nhiều chữ.
2. Mỗi game đứng ở một cảnh 3 phút khi tắt "Làm nét hình", 3 phút khi bật, rồi đổi thứ tự và làm lại: ghi FPS và % GPU.
3. Chụp cùng một cảnh lúc tắt và lúc bật: chữ có rõ hơn không, có viền trắng quanh chữ không.
4. Chơi game nặng 20 phút mỗi kiểu: ghi nhiệt độ và FPS lúc cuối.

| Ngày | Máy, GPU | Game | FPS tắt / bật | GPU % tắt / bật | Nhiệt tắt / bật | Chữ rõ hơn? |
|---|---|---|---|---|---|---|
| | | | | | | |

Cả hai máy mất dưới 3% FPS ở game nặng và chữ rõ hơn thật thì mới bật sẵn, chỉ cho game mới thêm, ở mức Trung bình
(`AgvnSharpScreen.startMode`). Mất từ 3% trở lên ở một máy thì giữ như bây giờ.

**Phím ảo và HUD có làm chậm game không.** App chỉ vẽ lại phần phím vừa đổi, và HUD chừng ba lần một giây, nhưng chưa đo trên
máy Mali nào. Đo trên một máy Mali và trên POCO, cùng một game 3D Windows, cùng một cảnh, máy nguội, "Giới hạn FPS" tắt, cần ảo
bật. Game phải chạy dưới số Hz của màn hình, nếu không thì chậm đi cũng không thấy.

1. Người chơi tự đo được, không cần PC: bật HUD, đứng yên 60 giây, đọc FPS; rồi đặt ngón lên cần ảo và xoay nhẹ liên tục 60 giây
   (nhân vật quay tại chỗ), đọc FPS. Làm hai lượt, lượt sau đổi thứ tự.
2. Tách nguyên nhân: ẩn phím bằng 👁, xoay ngón y như vậy 60 giây ở nửa phải màn hình (cảnh quay theo), đọc FPS vào cột "Chỉ
   chạm". Cũng tụt như lúc giữ cần thì là do cú chạm và cảnh động, không phải do vẽ phím.
3. Có PC thì lấy số của Android, đúng hơn HUD và đo được cả lúc tắt HUD. Mỗi lần đo:
   `adb shell "dumpsys SurfaceFlinger --timestats -clear -enable; sleep 60; dumpsys SurfaceFlinger --timestats -dump" > do.txt`,
   rồi đọc `averageFPS` của lớp SurfaceView thuộc `com.agvn.player`. Đo năm lần: ẩn phím bằng 👁 và tắt HUD; chỉ hiện phím; chỉ
   bật HUD; giữ cần; giữ cần và bật HUD. Xong thì `adb shell dumpsys SurfaceFlinger --timestats -disable`.

| Ngày | Máy, GPU | Game | Tắt hết | Chỉ phím | Chỉ HUD | Giữ cần | Giữ cần + HUD | Chỉ chạm |
|---|---|---|---|---|---|---|---|---|
| | | | | | | | | |

Giữ cần kém "chỉ phím" từ 10% trở lên ở cả hai lượt, mà "chỉ chạm" không kém, thì mới đáng đổi cách vẽ phím
(`InputControlsView.onDraw`). Kém dưới 5% thì đóng mục này.

## 16. Chế độ máy bay, trước mỗi bản

Trang tải ghi "Chơi không cần mạng", nên bản nào cũng phải thử lại điều đó. Cần mỗi cách chạy một game đã chơi được: Windows,
RPG Maker MV hoặc MZ, Ren'Py, RPG Maker XP/VX/VX Ace, RPG Maker 2000/2003, KiriKiri, Godot, Electron.

1. Cài bản mới, bật chế độ máy bay, tắt cả Wi-Fi, rồi vuốt tắt app và mở lại: thư viện hiện như thường, không hộp báo lỗi nào.
2. Mở lần lượt từng game, chơi một phút, lưu, thoát, mở lại: save còn, không game nào chờ lâu hơn lúc có mạng hay đòi mạng.
   Làm nhanh bằng cáp: `adb shell cmd connectivity airplane-mode enable` (Android 11 trở lên), chạy `thu-tren-may.py` với danh
   sách game thường dùng, rồi `adb shell cmd connectivity airplane-mode disable`.
3. Thêm một game mới từ tệp nén: giải nén, thêm, mở được.
4. Game cần phần tải thêm mà máy chưa có (Proton 10, Proton 11, .NET, RTP): app nói không có mạng, không văng, không đứng.
5. "Kiểm tra cập nhật": app nói không kết nối được, app vẫn dùng bình thường.
6. Bản nào cũng thử thêm một máy vừa xoá dữ liệu app: cài bộ chạy game và mở game đầu tiên không cần mạng.

Đo nhạc của game RPG Maker MZ, trên một máy yếu (tốt nhất là Mali), cùng một game có bài nhạc dài từ 3 phút:

1. Mở game, vào tới bản đồ, đổi bản đồ có nhạc khác, vào rồi ra một trận đấu. "Gửi nhật ký": dòng `nhạc nền: chờ … giây` ghi
   chờ bao lâu, riêng giải mã bao lâu. Không có dòng nào: mọi bài đều có tiếng trong 1 giây, thôi không cần công tắc.
2. ☰ → "Chữ và plugin của game" → bật "Nhạc nền vào sớm hơn", làm lại y hệt. So hai con số; bấm giờ thêm bằng tai.
3. Vẫn bật: nghe một bài chạy hết rồi lặp lại (không khựng, không hai đoạn chồng nhau), nhạc sau trận đấu nối đúng chỗ, tiếng
   động không trễ. Xem FPS và nhiệt sau 10 phút so với lúc tắt.
4. Chờ trên 2 giây khi tắt, và khi bật còn dưới 1 giây mà FPS không kém: báo lại để app mời bật khi game chờ lâu.

## Hai tuần một lần: thử trước WebView sắp ra

Game MV, MZ, HTML và Electron "Chạy nhẹ" trong WebView của máy, do Google tự cập nhật. Từ 08/09/2026 (bản 153) cứ hai tuần
có một bản mới; bản 153, 154 từng làm vài app khác đen từng mảng (phiếu 566667041 của Chromium). Bản Beta có trước khoảng hai
tuần: hỏng thì còn kịp sửa trước khi tới khách.

**Cài một lần**, trên máy Android 10 trở lên không có save quý:

1. Google Play → cài "Android System WebView Beta" (`com.google.android.webview.beta`).
2. Tùy chọn cho nhà phát triển → "Triển khai WebView" (WebView implementation) → chọn bản Beta. Không thấy mục đó thì từ PC:
   `adb shell cmd webviewupdate set-webview-implementation com.google.android.webview.beta`
3. Mở một game web, "Gửi nhật ký": `thiet-bi.txt` ghi `WebView (game HTML): <số> · com.google.android.webview.beta`.

Để máy đó ở bản Beta luôn. Đổi về bản thường là hạ phiên bản, và WebView xoá dữ liệu trang web của từng app trên máy: save
MV, MZ nằm trong thư mục game nên còn, save của game web khác thì mất.

**Mỗi lần:** cập nhật bản Beta trong Google Play, cắm máy vào PC, chạy
`python .\tools\agvn\thu-tren-may.py "@C:\AGVN\game-webview.txt"`. Tệp đó có năm dòng `html=<tên trong thư viện>`, mỗi loại
trong bảng một game. ĐẠT ở đây chỉ là game lên và có hình: xem ảnh trong `build\thu-tren-may` tìm mảng đen, thiếu chữ, lệch
hình, rồi chơi mỗi game một phút (bản đồ, hộp thoại, phim, lưu và nạp). HỎNG mà trên máy có WebView thường vẫn tốt là lỗi sắp
tới tay khách, sửa ngay.

| Ngày | Số WebView | MV | MZ | HTML, Tyrano | Có phim hoặc 3D | Electron | Ảnh, ghi chú |
|---|---|---|---|---|---|---|---|
| | | | | | | | |

## Mỗi mốc Android mới: phiếu thử sớm

Làm mỗi khi Android ra một bản beta hay bản chính thức, và khi có máy đời mới trong tay. Lỗi thấy ở đây thì sửa trước
khi khách lên bản đó. `targetSdk` giữ 28: từ 29 trở lên, Android không cho app chạy chương trình nằm trong thư mục dữ
liệu của app, tức là Wine và Box64.

### A. Lớp vẽ ANGLE

ANGLE vẽ OpenGL ES bằng Vulkan, thay cho driver OpenGL ES của hãng. Android 15 trở lên có thể có sẵn nó. Theo Google, từ
2026 phần lớn máy mới chạy đa số app OpenGL ES qua ANGLE, từ 2028 là mọi app
(<https://developer.android.com/games/develop/vulkan/overview>). Thử được ngay trên máy đang có, qua cáp:

1. **Máy có ANGLE không:** `adb shell "find /system/lib64 -name 'lib*_angle.so'; pm list packages | grep -i angle"`.
   Không ra dòng nào thì **đừng bật**: Android 16 tắt app ngay lúc nó mở OpenGL ES (`Failed to load ANGLE.`).
2. **Bật cho riêng app** (hai lệnh đầu), rồi đóng hẳn app để lần mở sau dùng ANGLE:

   ```
   adb shell settings put global angle_gl_driver_selection_pkgs com.agvn.player
   adb shell settings put global angle_gl_driver_selection_values angle
   adb shell am force-stop com.agvn.player
   ```

3. **Chắc là đã bật:** `adb logcat -d -s GraphicsEnvironment`, hoặc `app/logcat.txt` trong "Gửi nhật ký", có
   `ANGLE Developer option for 'com.agvn.player' set to: 'angle'`. Chưa bật thì là `com.agvn.player is not listed in
   per-application setting`.
4. **Tắt khi thử xong** (cài đặt này còn cả sau khi khởi động lại máy), rồi đóng hẳn app như trên:

   ```
   adb shell settings delete global angle_gl_driver_selection_pkgs
   adb shell settings delete global angle_gl_driver_selection_values
   ```

Mỗi engine chơi 5 phút, một lần tắt và một lần bật ANGLE, cùng một game, cùng một cảnh:

| Engine | Vẽ bằng | Nhìn kỹ | Tên driver ghi ở đâu |
|---|---|---|---|
| Ren'Py 8, Ren'Py 7 | OpenGL ES | chữ, chuyển cảnh, làm mờ, phim, tua nhanh | `log.txt`: `Renderer:` |
| RPG Maker XP/VX/VX Ace | OpenGL ES | đổi tông màu, chớp màn hình, trận đánh, chữ nhỏ | logcat: `GL Renderer` |
| RPG Maker 2000/2003 | OpenGL ES (SDL) | bản đồ, hộp thoại, chuyển cảnh | không ghi, xem bước 3 |
| KiriKiri | OpenGL ES | nhân vật chồng lớp, chuyển cảnh, phim | không ghi, xem bước 3 |
| Godot 4 | Vulkan; OpenGL ES khi game chọn "Compatibility" | ánh sáng, hạt, chữ; chọn một game "Compatibility" | `godot.log`: `Using Device` |
| Game web (MV/MZ, Tyrano, Electron) | WebView, vẽ trong tiến trình của app | bản đồ, hiệu ứng, phim, ảnh rất lớn | không ghi, xem bước 3 |
| Game Windows | Vulkan; OpenGL ES chỉ khi "Bộ dựng hình" là EGL hoặc DisplayX | không cần thử, trừ hai kiểu đó | `logcat.txt`: `Winlator_Renderer: GPU` |

Ở mọi engine: hình đúng màu, không sọc, không ô đen; mượt như khi tắt ANGLE; Home rồi quay lại vẫn còn hình; xoay máy;
lưu và tải. Hỏng khi bật ANGLE mà tắt thì không: gửi nhật ký, ghi vào bảng ở mục C.

### B. Android mới

**Trên máy ảo của PC:** chỉ thử phần mở app và game "Chạy nhẹ"; game Windows cần máy thật. Lấy ảnh Google APIs x86_64
của bản beta trong SDK Manager. App chỉ có mã arm64, nên `adb shell getprop ro.product.cpu.abilist` phải có `arm64-v8a`.

1. `adb shell getprop ro.build.version.min_supported_target_sdk` ra `28` (Android 16 và 17 đều là 28). **Số lớn hơn 28
   thì mỗi lần mở app, Android báo app được làm cho Android đời cũ:** phải tính cách trước khi khách lên bản đó.
2. Cài được, cả cài mới lẫn cài đè. `INSTALL_FAILED_DEPRECATED_SDK_VERSION` là Android không còn cho cài targetSdk 28
   (Android 15 đến 17 chỉ chặn dưới 24).
3. Mở lần đầu: cài xong phần hệ thống, xin quyền tệp, vào thư viện. Cài đè: game, save và cài đặt còn nguyên.
4. Thêm một game Ren'Py, một game RPG Maker XP/VX/VX Ace, một game web, chạy "Chạy nhẹ" mỗi game một phút, thoát.
5. "Gửi nhật ký" được; `app/logcat.txt` không có dòng `denied` nào của `hiddenapi`, không có `UnsatisfiedLinkError`.

**Trên máy thật,** thêm các bước:

6. Ba game Windows: DirectX 11, 32-bit, có phim. Vào được, hình và tiếng đúng, FPS như máy thử trước đó.
7. Đang chơi thì Home, mở app khác 10 phút, quay lại: game còn, không khựng lâu. Android 18 siết RAM của app chạy nền
   có dịch vụ loại `specialUse`, là loại của app này; `adb shell am memory-limiter status` cho biết máy có bật chưa.
   Game bị tắt thì "Tự sửa lỗi" phải nói đúng lý do ("Game dùng quá mức RAM máy cho phép").
8. Làm mục A, bắt đầu từ bước 1: máy mới có thể đã dùng ANGLE sẵn (`adb shell getprop ro.hardware.egl` ra `angle`).

### C. Kết quả

Mỗi lượt một dòng. Ô ghi "đạt", hoặc lỗi gì và tên thư mục nhật ký. Lượt nào chưa có ngày là **chưa thử**.

| Ngày | Máy, Android, bản app | ANGLE | Mở app (B1–B5) | Ren'Py 8 / 7 | RPG Maker XP/VX/Ace | RPG Maker 2000/2003 | KiriKiri | Godot | Game web | Game Windows |
|---|---|---|---|---|---|---|---|---|---|---|
| | POCO F8 Pro, Android 16 | tắt | | | | | | | | |
| | POCO F8 Pro, Android 16 | bật | | | | | | | | không cần |
| | Máy ảo, Android 18 Beta 2 (17/12/2026) | tắt | | | | | | | | không chạy ở đây |
| | Máy thật, Android 18 | tắt | | | | | | | | |
| | Máy thật, Android 18 | bật | | | | | | | | không cần |

## Ô cũ nằm ở lượt nào

`tu-sua-loi.md`, số dòng ở commit `20930b8e`: **1:** 1005 1016 1023 1025 1027 1031 1033 1069 1071 1072 1085 1107 1109 1110
1114 1116 1122 1135 1160 1170 1174 1175 1181 1192 1197 1237 1245. **2:** 974 1136 1143 1146 1149 1151 1153 1155 1157 1183
1215 1219 1248 1252. **3:** 971 1014 1084 1105 1124 1129 1131 1133 1207 1253. **4:** 1000 1234. **5:** 998 1002. **6:**
1001 1029. **7:** 1059 1100 1104 1195. **8:** 975 993 995 1075 1089 1091 1093 1096 1098. **9:** 1006 1008 1010 1018 1022
1078 1240 1250. **10:** 1036 1041 1043 1046 1053 1063 1067. **11:** 978 986 1138 1141 1185 1210 1223 1227. **12:** 1004.
**13:** 1199 1202 1203 1204 1231 1243. **14:** 989 1162 1165 1169 1189. **15:** 980 983 990 1073 1080 1087 1118 1166 1213.
Bỏ 1048 1051 1056 1058 1061, vì từ 0.1.45 game mới lại vào Proton 9.

`hieu-nang-moi-may.md`: lượt 1, 4, 5, 6, 8, 15. `phases/` là ô của bản 0.1.0: phần còn nghĩa ở lượt 8, 11, 14, 15; phần
còn lại đã dùng hằng ngày, hoặc script đăng bản tự kiểm.
