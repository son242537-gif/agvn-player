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
| 12 | Quay video, Big Picture | | | | |
| 13 | Bàn phím, chuột, tay cầm thật | | | | |
| 14 | Bản mới của game, mod, tệp nén, gói tải thêm | | | | |
| 15 | Máy Mali, PowerVR, máy yếu | | | | |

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
8. "Ưu tiên luồng chính của game", trên POCO và trên một máy MediaTek. Chọn game chậm vì CPU (HUD báo GPU dưới 85%), "Giới hạn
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
9. "Khớp nhịp màn hình": một game Windows giữ được trên 40 FPS, "Giới hạn FPS" 30. Đứng ở một cảnh có chuyển động, chạy
   `python .\tools\agvn\do-nhip-khung.py 300` hai lần: ô đó tắt, rồi bật. Làm ở màn 60, 90 và 120 Hz (chọn trong Cài đặt của
   máy), rồi một lần 60 FPS trên màn 60 Hz. Chép hai số "đúng nhịp" và "đứng lâu hơn" vào bảng.

   | Máy, game, màn | Tắt: đúng nhịp / lâu hơn | Bật: đúng nhịp / lâu hơn | Dòng `Đứng hình` lúc bật |
   |---|---|---|---|
   | | | | |

   Sau đó chơi 30 phút với ô bật, "Gửi nhật ký". Dòng `Đứng hình` nào ghi `có thể do giới hạn FPS giữ game`, hoặc `game đứng
   chờ, gần như không chạy`, là lỗi của ô này: để tắt và gửi tệp. Không dòng nào như vậy, và "đúng nhịp" khi bật trên 97% mà
   hơn hẳn khi tắt ở cả ba tần số, thì có thể bật sẵn (`AgvnFramePacing.enabled`).
10. Hãng máy có tự hạ hình, khoá FPS của AGVN không (mục 5 ở cuối `hieu-nang-moi-may.md`). Hai, ba hãng máy, Android 13 trở lên.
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

## 5. Ren'Py 8 và 7 ("Chạy nhẹ")

Cần một game Ren'Py 8, hai game Ren'Py 7 (mới có một game chạy thử ngày 18/12).

1. Game Ren'Py 7: có hình, nhạc, chữ Việt đủ dấu; lưu, thoát, mở lại. "Chạy bằng Windows": save của bản Windows còn nguyên.
2. Game lớn đang nạp thì sang app khác 20 giây rồi quay lại: game vẫn vào.
3. "Đồ họa" ở Thấp: thư mục `game` có `zz_agvn_mem.rpy`. Kéo lên Cao, mở lại: tệp đó mất.
4. Game dừng vì lỗi script, thoát ra: thư viện hỏi "Game báo lỗi khi Chạy nhẹ" và có nút "Chạy bằng Windows".
5. Game chậm: bấm cách sửa trên thanh, "Mở lại game ngay": game tự mở lại và chơi được.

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
5. Môi trường dùng chung tệp của Wine (`AgvnWineLinks`), đang tắt. Tạo hai môi trường Proton 9, một cái bật "Môi trường nhẹ
   hơn khoảng 400 MB". So "Dung lượng" của hai cái, và chỗ trống của máy trước và sau: cái bật nhẹ hơn chừng 450 MB.
   Nhân bản 5 game vào cái bật (DirectX 9, 11, 12, game 32-bit, game DirectDraw), mỗi game chơi vài phút rồi đổi qua lại
   DXVK 1.10.3, 2.x, WineD3D và DDraw, mỗi lần mở lại. Rồi chạy `vcredist_x86.exe`, `vcredist_x64.exe` trong cái bật.
   Sau mỗi lần, `su-kien.txt` phải ghi `File của Wine đổi từ khi có môi trường: 0/…`, và game ở môi trường cũ vẫn chạy. Làm
   lại với Proton 10. Đạt hết thì đổi `AgvnWineLinks.EVERY` thành `true`.
6. "Chặn mạng của game" (`AgvnNoNetwork`): một game Windows có màn đăng nhập, bảng tin hay bảng xếp hạng. Tắt: game vào mạng
   như cũ. Bật, mở lại: game báo mất mạng ngay, không treo; chuột, bàn phím ảo, tay cầm, tiếng, phim vẫn chạy;
   `su-kien.txt` ghi `Chặn mạng của game (libagvnnonetwork.so)`, nhật ký Wine không có dòng `without the kernel's filter`.
   Bấm một nút mở trang web trong game: trình duyệt của máy không mở. Thử một máy Android 10 hay 11 (Linux cũ hơn 5.7).
7. Tiếng trễ và tiếng rè theo từng đường tiếng. Chưa khách nào báo trễ qua Bluetooth, nên đo trước rồi mới sửa tiếp. Cần một tai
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

## 8. Hết RAM, nóng, hết pin

1. Bật Tiết kiệm pin rồi mở game: hỏi một lần, "Chơi luôn" thì vào; trong 24 giờ không hỏi nữa.
2. Mở nhiều app nặng rồi mở game: "RAM trống chưa đủ". Đóng bớt app, "Kiểm tra lại": số MB tăng.
3. Chơi tới khi gần hết RAM: có thanh báo. Máy tắt game thì thư viện hỏi "Game tự tắt lúc máy gần hết RAM"; lần mở sau nhật
   ký ghi `Tiết kiệm RAM như Siêu nhẹ`. Game đen lâu vì đang tải thì không bị hỏi "Màn hình game vẫn đen".
4. Chơi tới khi máy nóng: "Máy đang nóng". "Máy bố, bố biết": 24 giờ tới không báo nữa.
5. Game nặng trên máy yếu: chừng 2,5 phút sau có "Game đang chạy chậm" với nút hạ "Đồ họa".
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
4. Phông của app: 5 game Windows chữ đang đúng (một game cũ vẽ chữ kiểu Windows, một game Nhật, một game Trung, một game Việt hóa,
   một game Unity). "Chữ lỗi, ô vuông, ký tự lạ" → tới cách "Cho game dùng phông chữ có sẵn trong app". Chụp cùng một màn trước
   và sau: ghi game nào chữ đổi nét, mất dấu hay lệch dòng, và lần mở lâu thêm mấy giây. "Vẫn còn lỗi": chữ về như cũ.

## 10. KiriKiri

1. "Cách chạy" → "Chạy nhẹ", rồi các bước ở `kirikiri.md`. Chưa có kết quả máy nào.
2. Chạy bằng Windows, thêm mới một game 1280×720: hộp xem trước, phần "Chi tiết", ghi "Độ phân giải: 1280x1024", hình được phóng vừa màn hình.
3. Game đen mãi lúc mở: chừng 30 giây sau có "Đổi màn hình game thành 1280×1024". Bấm, mở lại: có hình.
4. Phim không phát: "Phim trong game không phát được" có "Bỏ qua phim" và "Chạy lại bằng Wine mới", thử cả hai.
5. "Vẽ phim của game KiriKiri trong khung hình của game": một game KiriKiri Z có phim mở đầu phát được. Báo "Hoạt ảnh, video hoặc hiệu
   ứng không chạy", chọn cách đó, mở lại: phim nằm trong hình game, có tiếng, hết phim vào menu. Ghi phim mượt hơn hay kém hơn.

## 11. Unreal, Godot

1. Thêm một game Unreal: app chọn đúng tệp `…-Shipping.exe`, vào chơi được; FPS, RAM, nhiệt không kém bản trước.
2. Unreal báo "Feature Level 11.0" hoặc "GameThread timed out", bấm OK: thư viện nói đúng lỗi, thử nút đầu.
   Unreal 5 tắt sớm và `su-kien.txt` ghi `Game nạp d3d12.dll của Wine`: nút "Cho game Unreal vẽ bằng DirectX 11" đứng trước nút VKD3D.
   Bấm, mở lại: game vào menu. Game báo không có DirectX 11 thì "Vẫn còn lỗi" bỏ tham số `-dx11`.
3. Godot chạy bằng Windows: "Game chậm, giật, lag" → cách đầu là "Chạy nhẹ". Save còn; "Vẫn còn lỗi" thì về Windows.
4. Godot "Chạy nhẹ" có đốm đen: cách đầu là đổi giữa Vulkan và OpenGL. Game có Spine: nhân vật Spine cử động.

## 12. Quay video, Big Picture

1. Quay 30 giây ở một game Windows, một game web, một game KiriKiri (nút nằm trong thông báo). Dừng bằng app, bằng thông
   báo, bằng nút của Android: tệp nào trong `Movies/AGVN-Player` cũng mở được, hình khớp tiếng. Chưa có kết quả máy nào.
2. Từ chối quyền ghi âm: vẫn quay được, không tiếng. Đang quay mà vuốt tắt app: ghi lại tệp còn mở được không.
3. Bật Big Picture rồi để một game lỗi: hộp hỏi hiện ngay trong đó.

## 13. Bàn phím, chuột, tay cầm thật

1. Bàn phím: chữ, mũi tên, Enter, Esc tới game; nhật ký ghi `Bàn phím "…": phím tới game`.
2. Chuột: con trỏ đi theo, bấm trái, phải, lăn được, kể cả sau khi mở rồi đóng menu bên. Chạm màn hình thì con trỏ ẩn.
3. Tay cầm: nút, D-pad, cần gạt đều ăn. Đang gán phím mà tắt tay cầm rồi xoay máy: app không văng.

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

## 15. Máy Mali, PowerVR, máy yếu

Nhờ hai, ba người chơi có máy Mali hoặc Adreno 6xx, 4-8 GB RAM: chơi 5 phút rồi "Gửi nhật ký". Xếp máy sai mức thì sửa
`device-tiers.json`. Khi gặp các cảnh dưới đây thì xin thêm ảnh:

1. Game DirectX đen cả màn: chừng 20 giây sau có "Bật Đồng bộ khung hình". Bấm: có hình.
2. Hộp "Assertion failed!", bấm OK: "Driver đồ họa bị lỗi khi game vẽ hình", thử nút đầu.
3. Godot tự tắt khi vẽ hình: app mời Vulkan, rồi Direct3D 11 (ANGLE).
4. Game nặng: "GPU hết bộ nhớ dựng hình" có nút hạ "Đồ họa".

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
