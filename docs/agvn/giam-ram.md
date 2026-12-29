# Giảm RAM khi hạ thanh "Đồ họa"

Điện thoại dùng chung RAM cho CPU và GPU. Vì vậy texture và bộ đệm đồ hoạ của game là RAM thật: trong
`dumpsys meminfo`, chúng nằm ở các dòng `GL mtrack` và `Gfx dev`. Không lớp dịch nào (DXVK, VKD3D, Zink) tự thu nhỏ
được texture mà game đã tạo. Muốn bớt RAM thì phải bảo engine của game dùng ít đi, hoặc bớt phần mà chính lớp dịch
giữ lại. Tài liệu này ghi lại AGVN làm gì ở từng mức và vì sao.

## AGVN làm gì ở từng mức

| Thành phần | Siêu nhẹ | Thấp | Trung bình | Cao, Rất cao |
|---|---|---|---|---|
| FPS lúc vào game (mọi loại game; chỉnh lại được trong game) | 20 | 24 | 30 | Cao: 30. Rất cao: không giới hạn |
| DXVK 2.3.1 (*): khối bộ nhớ 16 MB (`dxvk.maxChunkSize=16`) | có | có | có | không |
| DXVK 2.3.1 (*): giải phóng pipeline library không dùng (`dxvk.trackPipelineLifetime=True`) | có | có | không | không |
| Ren'Py: bộ đệm ảnh (`config.image_cache_size_mb`), trong Wine và "Chạy nhẹ" | 128 MB | 192 MB | 256 MB | để game tự chọn |
| Unity: mức chất lượng thấp nhất của game | có | có | không | không |
| Unreal: texture pool (`r.Streaming.PoolSize`); với driver của máy (Mali, Qualcomm) là một phần tư, ít nhất 64 MB | 384 MB | 512 MB | 768 MB | Cao: 1024 MB. Rất cao: 1536 MB |
| Zink (OpenGL): vùng đệm bộ đệm GPU đã dùng xong | 256 MB | 256 MB | 256 MB | 256 MB |

(*) Hai dòng này không có tác dụng với DXVK 1.10.3, tức trên máy Mali và máy có Vulkan dưới 1.3: xem "DXVK 1.10.3" ở mục
"Chi tiết".

Mức "Tự động" dùng mức gợi ý cho máy: máy yếu là Thấp, máy tầm trung là Trung bình, máy flagship là Cao. Khi app nâng mức
một dòng máy, game có từ trước vẫn theo mức cũ (xem `hieu-nang-moi-may.md`).

## Khi game từng hết RAM trên máy

Ở bất kỳ mức nào, app dùng phần tiết kiệm RAM của Siêu nhẹ cho một game đã từng bị tắt vì hết RAM trên máy này
(`AgvnMemorySaver.ranOut`). Độ phân giải và FPS vẫn theo mức đã chọn. "Tự sửa lỗi" gặp lỗi `memory`, `gpu-memory`,
`killed-low-memory` hoặc `low-ram-end` thì đánh dấu game (`agvnRamShort` trong lối tắt), và hộp hỏi báo "Từ lần mở sau,
app tự dùng mức tiết kiệm RAM cao nhất mà game này có".

Chỉ lỗi thật của chính game đó mới làm app giảm thêm, trên mọi máy. RAM hay GPU của máy thì không. Bản 0.1.17 còn giảm
như Siêu nhẹ cho mọi game DirectX trên máy dưới 9 GB RAM chạy driver của máy (Mali, và Qualcomm khi không dùng Turnip),
dù người chơi chọn mức nào. Kết quả là cả những game vẫn chạy tốt cũng bị giảm chất lượng (máy Mali-G615 chọn mức
FLAGSHIP vẫn bị giảm). Bản sau bỏ cách đó, theo nguyên tắc của người bảo trì (05/10): sửa lỗi phải áp dụng chung, không
hy sinh game khác để sửa lỗi riêng của một máy.

| Engine | Phần giảm |
|---|---|
| DXVK 2.3.1 (game DirectX 8–11: Unity, Unreal, game khác). Máy Mali chạy 1.10.3 thì không có phần này | Khối bộ nhớ 16 MB, giải phóng pipeline library không dùng |
| Unity | Mức chất lượng thấp nhất của game |
| Unreal | Texture pool của Siêu nhẹ (384 MB), trên driver của máy là một phần tư: 96 MB |
| Ren'Py (Wine và "Chạy nhẹ") | Bộ đệm ảnh 128 MB, chỉ khi game từng hết RAM (ảnh Ren'Py không phải BCn) |
| FEX (mọi game Windows trên Proton arm64ec) | Bảng tra mã đã dịch nhỏ hơn (sau bản 0.1.148). Không mức nào của thanh bật phần này, vì có thể làm game khựng nhẹ |
| Zink (OpenGL) | Như mọi mức |

Game chưa từng hết RAM thì giữ phần tiết kiệm của mức đã chọn. Trên driver của máy, texture pool của Unreal vẫn là một
phần tư (xem bảng trên), vì đó là cách tính đúng RAM chứ không phải giảm thêm. `su-kien.txt` của phiên chơi ghi "Tiết
kiệm RAM như Siêu nhẹ: game từng bị tắt vì hết RAM trên máy này" khi app giảm.

"Đồng bộ khung hình" và "Tắt Present Wait" là cách một người chơi Mali-G615 (7,2 GB) mở được Support Pregnancy School
(Unreal): với mặc định, game đen màn hình rồi không vào được. Bản 0.1.18 tự bật hai mục này cho mọi game DirectX trên
máy như vậy. Bản sau chỉ đề nghị chúng trên thanh "Màn hình game vẫn đen" của game DirectX, trên mọi máy (xem
`tu-sua-loi.md`).

App chưa giảm được texture của Godot, KiriKiri, RPG Maker (XP/VX/VX Ace, MV/MZ) và game HTML: chưa có thiết lập nào
app ghi được từ bên ngoài game cho phần này.

## Chi tiết

- **Giới hạn FPS:**
  - Thanh chỉ đặt mức bắt đầu của "Giới hạn FPS" trong game.
  - X server giữ nhịp khung hình ở tầng Present, nên áp được cho OpenGL, WineD3D, VKD3D và DXVK (`PresentExtension`).
  - Mặc định nhịp này là bộ hẹn giờ của bản gốc. Ô "Khớp nhịp màn hình (thử nghiệm)" ngay dưới thanh, lưu riêng cho
    từng game, cho nhịp bám vsync của màn hình (`AgvnVsyncLimiter`): mỗi khung đứng yên đúng N nhịp màn hình, game được
    trả buffer ngay lúc khung trước lên màn. Khi đó FPS thật chỉ là ước số của tần số màn: màn 60 Hz chạy 60, 30 hoặc
    20; màn 120 Hz thêm 40 và 24. Mức không chia đều được làm tròn về ước số gần nhất, không vượt quá mức đã chọn hơn
    10% (24 và 27 trên màn 60 Hz thành 20), và ô "Giới hạn FPS" hiện cả hai số, ví dụ "25 → 20 FPS".
  - Ô này còn thử nghiệm: ngày 01/10 một game đứng hình 5–9 giây, hai lần trong 30 giây, khi bật. Có hai nguyên nhân:
    - Đứng 5 giây rồi chạy lại, lặp mãi: lỗi của bản đầu, đánh rơi bộ đệm khi một khung chậm rồi tới một khung nhanh, game
      hết bộ đệm và chờ tới lúc bộ giới hạn tự dừng. Đã sửa ở `e8d0ded1`, có bài thử `AgvnFramePacingTest`.
    - Phần còn lại, có cả lần 9 giây (app đã trả hết bộ đệm ở giây thứ 5 mà gần 4 giây sau mới có khung), nhiều khả năng là
      game tự nạp: đo lại cũng trong ngày 01/10 thì luồng chính của chính game đó bận khoảng 95% một nhân trong cả năm lần đứng, và
      lúc dùng bộ hẹn giờ cũng đứng. Không rõ lần 9 giây là bản app trước hay sau khi sửa.
    - Muốn bật sẵn thì phải đo trước: bật và tắt, 30 FPS trên màn 60, 90, 120 Hz, bằng `tools/agvn/do-nhip-khung.py` (lượt 1
      của `phieu-thu-may.md`). Chỉ gợi ý tần số quét cho Android (`setFrameRate`) thì không đủ, app đã làm việc đó khi bật.
  - Mỗi lần game ngừng gửi khung hình từ 1 giây trở lên, nhật ký của lần chơi (và logcat, thẻ `AGVN`) có một dòng
    "Đứng hình …" ghi giới hạn FPS đang chạy theo cách nào. Với khớp nhịp, dòng đó còn cho biết app có giữ bộ đệm nào của game không, tức đứng hình do
    app hay do game (`AgvnFrameStalls`). Cuối dòng là lúc đó game làm gì (`AgvnStallCause`, game Windows): luồng chính bận
    thì game đang nạp hay tính, giới hạn FPS không gây ra được. Lúc app dừng game (người chơi rời app hoặc tắt màn hình,
    hay bấm nút tạm dừng ⏸) không tính là đứng hình: nhật ký ghi "Rời app…" và "Game chạy tiếp sau N giây dừng…" (`AgvnGamePause`). Bản
    0.1.21 trở về trước tính cả lúc đó vào "Đứng hình".
  - Trong game, người chơi nâng, hạ hoặc tắt được. Khi tắt, game và menu cheat tự chỉnh FPS.
  - "Tự hạ FPS khi nóng" (`AgvnHeatFps`, sau bản 0.1.148, chưa thử máy) là công tắc ngay dưới "Giới hạn FPS", dùng chung
    cho mọi game, tắt sẵn:
    - Máy nóng thì game đang chạy hạ một nấc, còn 60, 45, 30 hoặc 20 FPS: nấc đầu tiên thấp hơn mức game đang đạt ít
      nhất 15%. App không hạ thêm nấc nữa. Nóng là lúc thanh báo nóng hiện (CPU bị hạ xung khi máy nóng, hoặc Android
      báo sắp hạ xung), hoặc pin từ 45 °C.
    - Máy nguội suốt 1 phút (pin dưới 40 °C, headroom dưới 0,70) thì game trở lại mức của người chơi. Mỗi lần phải hạ
      lại, app chờ máy nguội lâu gấp đôi rồi mới trả, tới 16 phút.
    - Mức lưu cho game không đổi. Người chơi tự đổi "Giới hạn FPS" lúc đang hạ, kể cả chọn đúng mức app đang giữ, thì app
      để yên tới hết lần chơi. Đổi thứ khác ở đó ("Khớp nhịp màn hình") thì game vẫn chạy ở mức đã hạ.
    - Game chạy mỗi khung hình một bước (`AgvnFrameLock`: GameMaker, Wolf RPG, RPG Maker tới VX Ace, SRPG Studio) không
      có công tắc này và không bao giờ bị hạ, vì cả game sẽ chậm lại.
    - `su-kien.txt` ghi mỗi lần hạ và mỗi lần trả lại, kèm nhiệt độ. **Test:** `AgvnHeatStepTest`, `AgvnHeatRulesTest`.
    - App hỏi Android còn bao nhiêu phần nhiệt (headroom) 10 giây một lần, như Android khuyên (`ThermalMonitor`). Trước
      đây app hỏi 2 giây một lần, và máy nào chỉ trả lời khi được hỏi thưa thì không bao giờ cho số.
  - AGVN không còn ghi `DXVK_FRAME_RATE`: DXVK khoá cứng mức này, trong game không nâng lên được. Game cũ có biến này
    được chuyển sang "Giới hạn FPS" khi mở (`AgvnQuality.upgrade`).
  - Cách này cần bật "Dùng tiện ích DRI3".
- **DXVK 2.3.1:**
  - Theo mặc định, DXVK xin bộ nhớ theo khối 64 MB cho mỗi loại bộ nhớ của Turnip, và giữ lại một khối trống mỗi
    loại. Khối 16 MB bớt phần xin thừa này.
  - Theo mặc định, DXVK chỉ giải phóng pipeline library cho game 32-bit. Ở Siêu nhẹ và Thấp, nó làm vậy cho mọi game.
    Đổi lại, game có thể khựng nhẹ khi gặp lại shader cũ.
  - Nguồn: `dxvk.conf` và `src/dxvk/dxvk_memory.cpp` của bản v2.3.1.
- **DXVK 1.10.3 (máy Mali, máy có Vulkan dưới 1.3): không bớt được gì ở lớp này.**
  - Bản này không đọc `DXVK_CONFIG` (chỉ đọc tệp `DXVK_CONFIG_FILE` chỉ tới, hoặc `dxvk.conf` cạnh game). Ghi ra tệp cũng
    vô ích: nó chưa có `dxvk.maxChunkSize` và `dxvk.trackPipelineLifetime`. Sáu mục `dxvk.*` của nó không mục nào bớt
    được bộ nhớ trên điện thoại (`src/dxvk/dxvk_options.cpp`). Cỡ khối ghi cứng trong mã: 128 MB, hoặc 64 MB cho phần CPU cũng đọc được (game
    32-bit: 16 MB), và giữ lại một khối trống mỗi loại.
  - Còn hai mục bớt được bộ nhớ thật, app cố ý không dùng. `d3d11.disableMsaa` bỏ khử răng cưa, hình xấu đi, và chỉ game
    có bật khử răng cưa mới bớt. `d3d9.evictManagedOnUnlock` bỏ bản sao texture ở RAM, rồi chép ngược từ GPU về khi game
    cần lại: trên Mali, texture nén đã được giải ra lớn gấp 4–8 lần mà hai bộ giải của app chỉ lo chiều chép lên, nên chép
    ngược sẽ ghi tràn ra ngoài vùng nhớ của game (bộ giải mới `libagvnbcn.so` thì bỏ lệnh chép ngược đó).
  - Trên máy Mali, phần bớt RAM còn lại là của engine (Unity, Unreal, Ren'Py) và của FEX. Muốn bớt ở lớp DirectX thì phải
    đổi DXVK: DXVK-Sarek có cách chia bộ nhớ mới, đang chờ đăng (`hieu-nang-moi-may.md`).
- **Ren'Py:**
  - AGVN ghi file `game/zz_agvn_mem.rpy`, chạy ở `init 999`, tức sau code của game. Ở mức Cao, AGVN xoá file này cùng
    với `.rpyc` mà Ren'Py dịch ra.
  - Mặc định của Ren'Py là 300–400 MB, và một số game tự nâng lên rất cao.
  - File nằm trong thư mục game, nên cũng có tác dụng khi chạy game bằng app khác.
- **Unity:**
  - AGVN ghi giá trị `HKCU\Software\<công ty>\<tên game>\UnityGraphicsQuality_h1669003810 = 0` vào `user.reg` của
    container. Công ty và tên game lấy từ hai dòng đầu của `<exe>_Data/app.info`.
  - Ở mức cao hơn, AGVN xoá giá trị này, nhưng chỉ khi chính AGVN đã ghi nó.
  - Mức thấp nhất của Unity thường giảm độ phân giải texture và tắt bóng. Game có menu cài đặt riêng có thể ghi đè.
- **Unreal trên driver của máy:**
  - Unreal tính texture theo cỡ nén BCn. Driver của máy (Mali, và Qualcomm khi không dùng Turnip) không đọc được BCn,
    nên wrapper giải nén texture ra lớn gấp 4–8 lần. Texture pool vì vậy chiếm RAM gấp ít nhất 4 lần con số đặt.
  - AGVN đặt pool bằng một phần tư mức của thanh, ít nhất 64 MB và không lớn hơn mức gốc (`AgvnBcn.texturePool`). Game
    dùng "Kiểu giả lập BCn: astc" thì bằng một nửa. Turnip đọc BCn trực tiếp nên giữ nguyên mức.
  - Ví dụ ngày 05/10: Legend Cleaner (Unreal) trên máy Mali-G610 7,2 GB lên 4,1 GB khi đang tải rồi bị tắt vì hết RAM.
  - Đổi lại, texture của game Unreal trên các máy này mờ hơn. Mức mới chưa được đo trên máy thật.
- **FEX (bộ dịch lệnh CPU), chỉ cho game từng hết RAM:**
  - Mỗi luồng của game có hai bảng tra mã đã dịch: bảng thứ nhất tới 16 MB, bảng thứ hai tới 128 MB. App bỏ bảng thứ
    hai (`FEX_DISABLEL2CACHE=1`) và cho bảng thứ nhất lớn dần từ 128 KB (`FEX_DYNAMICL1CACHE=1`).
  - Nhóm làm FEX ghi là bớt được hàng trăm MB, đổi lại game có thể khựng nhẹ. Từ FEX 2604, hai mục này bật sẵn cho mọi
    game. App đang kèm FEX 2601 và chỉ bật khi game đã hết RAM thật (`AgvnMemorySaver.applyFex`).
  - Bảng thứ nhất chỉ lớn lên, không nhỏ lại (`FEX_DYNAMICL1CACHEDECREASECOUNTHEURISTIC=0`). Ở FEX 2601, bảng nhỏ lại
    rồi thì game có thể chạy nhầm mã cũ mà nó đã sửa (Unity Mono, .NET). FEX sửa lỗi này ngày 26/08/2026.
    "Preset FEXCore" nào bật bảng lớn dần ("Hiệu năng", hoặc preset người chơi tự tạo) cũng được đặt như vậy, cho mọi
    game (`AgvnMemorySaver.keepFexTable`): trước đây các preset này để bảng nhỏ lại.
  - Biến đã đặt trong biến môi trường của container, của game hoặc trong hồ sơ của game thì giữ nguyên. Giá trị trong
    "Preset FEXCore" thì không, kể cả preset người chơi tự tạo: preset tự tạo luôn ghi cả hai mục này, bằng 0 khi người
    chơi không chạm tới, nên app không biết đó có phải là ý của người chơi. Bỏ chọn "Tiết kiệm RAM tối đa" trong "Đồ
    họa" cũng tắt phần này. Game bị đánh dấu vì GPU hết bộ nhớ dựng hình (`gpu-tiler`) không dùng phần này: máy không
    thiếu RAM.
  - Nguồn: `FEXCore/Source/Interface/Core/LookupCache.h` và `Config.json.in` của bản FEX-2601.
  - **Test:** `AgvnMemorySaverTest.aGameThatRanOutOfRamGetsFexsSmallerTables`, `aFexPresetsTableThatGrowsNeverShrinks`,
    `aGpuShortOfTilerMemoryIsNotAPhoneShortOfRam`.
  - **Thử máy (chưa đo):** mở một game có ô "Tiết kiệm RAM tối đa" trong "Đồ họa": `moi-truong.txt` có ba biến trên.
    Game khác thì không có. Rồi đặt `FEX_DISABLEL2CACHE=0` và `FEX_DYNAMICL1CACHE=0` trong biến môi trường của game đó,
    chơi lại cùng cảnh, so `ram.txt` và FPS. Làm với một game Unity và một game 32-bit.
- **Zink:** bản vá `scripts/agvn/zink/patches/0007-agvn-cap-buffer-cache.patch`. Trên POCO F8 Pro, bộ nhớ GPU của một
  game OpenGL giảm từ 2,78 GB xuống 2,52 GB.

## RAM trống cần có trước khi chơi

Trước khi mở game, app so RAM trống của máy với mức game cần. Thiếu thì hiện hộp "RAM trống chưa đủ", có nút "Vẫn chơi"
(`PreLaunchCheck`, mức nằm trong `RamGuard`). Mở từ thư viện, từ biểu tượng ngoài màn hình chính hay từ Big Picture đều được
kiểm (`AgvnStartCheckActivity`). Mức lấy theo cách chạy của chính lần mở đó, kể cả khi game vừa được
chuyển sang "Chạy nhẹ" (`AgvnLightRecheck`). Trước đây mọi game dùng chung mức của Windows.

| Cách chạy | Mức | Căn cứ |
|---|---|---|
| Windows | 1536 MB; game Unreal: texture pool cộng 1024 MB | đo trên POCO F8 Pro |
| Chạy nhẹ: Ren'Py | 1024 MB | POCO F8 Pro, bản 0.1.148, 29/12/2026, PSS: một game Ren'Py 8 ở màn tiêu đề 906 MB (game 868, app 38) |
| Chạy nhẹ: game HTML | 1024 MB | cùng lần đo: bốn game 159–312 MB, chưa tính tiến trình riêng của trang web |
| Chạy nhẹ: RPG Maker (2000 đến VX Ace), Godot, KiriKiri | 1024 MB | **chưa đo**, tạm lấy như Ren'Py |

Đo một engine: chơi game nặng nhất của engine đó 10 phút, chạy `adb shell dumpsys meminfo`, rồi ở mục "Total PSS by
process" cộng các dòng `com.agvn.player` (gồm `:renpy`, `:renpy7`, `:rgss`, `:easyrpg`, `:krkr2`, `:godot`); game HTML
cộng thêm dòng `sandboxed_process` của trang. Lớn hơn mức trên thì nâng mức đó trong `RamGuard`. Chỉ hạ mức của một
engine sau khi đã đo như vậy: số 906 MB của Ren'Py mới là ở màn tiêu đề, chưa phải sau 10 phút chơi.

### Mức RAM cho mỗi app (Android 17 trở lên)

Từ Android 17, máy có thể chỉ cho mỗi app dùng một mức RAM, dù máy còn bao nhiêu RAM trống. App và mọi tiến trình Wine
của game tính chung; bộ nhớ của driver GPU và DMA-BUF không tính. Quá mức thì máy làm app chậm lại, rồi tắt app, hoặc chỉ
tắt tiến trình game. App không nâng được mức này. Mức Google đề xuất
(`source.android.com/docs/core/perf/memory-limiter`), hãng máy có thể đặt khác:

| RAM của máy | App đang mở | Đang ở app khác | Swap thêm |
|---|---|---|---|
| 4 GB | 2 GB | 1 GB | 1 GB |
| 6 GB | 4 GB | 2 GB | 2 GB |
| 8 GB | 5 GB | 3 GB | 3 GB |
| 12 GB | 8 GB | 4 GB | 4 GB |
| 16 GB | 10 GB | 5 GB | 5 GB |

- **Trước khi mở game:** từ Android 17 QPR2, app hỏi được mức này (`AgvnRamLimit`, bằng `MemoryBudgetManager`). Phần còn
  lại ít hơn mức game cần thì hiện hộp "Máy giới hạn RAM của mỗi app", một lần cho mỗi game, và không hiện với game đã
  từng chạy tốt trên máy.
- **Sau khi game bị tắt:** hộp hỏi ghi "Game dùng quá mức RAM máy cho phép" (`killed-ram-limit`), và từ lần mở sau game
  tiết kiệm RAM như Siêu nhẹ. App nhận ra nhờ lý do Android ghi lại: mã 17 từ Android 17 QPR2, trước đó là mã 13 kèm chữ
  `MemoryLimiter`. Khi chỉ tiến trình game bị tắt, app dựa vào số `oom_kill` trong `memory.events` của chính nó.
- `thiet-bi.txt` có dòng "RAM Android cho app dùng nhiều nhất" khi máy cho hỏi.
- **Chưa thử trên máy Android 17 thật.** Cách thử: đang chơi một game Windows, chạy
  `adb shell am memory-limiter manual <pid của app> <số MB nhỏ hơn mức đang dùng>`, rồi xem hộp hỏi ở thư viện và
  `adb shell dumpsys activity exit-info com.agvn.player`.

## Khi game vẫn bị tắt vì hết RAM

Thanh "Đồ họa" chỉ bớt được những phần trong bảng trên. Nếu game cần nhiều RAM hơn máy còn trống, hệ thống tắt tiến
trình game, thường không để lại dòng lỗi nào. App nhận ra trường hợp này và hỏi "Game tự tắt lúc máy gần hết RAM"
(`tu-sua-loi.md`). Khi RAM trống dưới hai lần mức cảnh báo, app đọc RAM mỗi giây thay vì 5 giây, để không bỏ sót game
dùng hết RAM giữa hai lần đo (`AgvnMemoryWatch`).

Ví dụ ngày 04/10: With The Devilish Her (Unity 2021.3, bản Việt hoá GameHub) trên Xiaomi 23090RA98G (Mali-G610, RAM
7,2 GB, còn trống 3,0 GB trước khi chơi). App và game lên 4,0–4,2 GB RSS, RAM trống xuống 0,4–0,7 GB. Cả bốn lần chơi,
game đều bị tắt ở cùng một cảnh, khoảng 2,5 phút sau khi mở.

Ví dụ ngày 05/10: Lg Light (Lifeguard Holic 1.2, Unity 6, bản Việt hoá GameHub "Siêu nhẹ") trên OPPO PKC110 (Mali-G925,
RAM 11,1 GB, còn trống 5,3 GB). Game chưa qua được màn tải lần nào: app và game lên 5,6–7,1 GB trong khoảng một phút,
rồi game bị tắt (lần cuối Android tắt luôn cả AGVN). Game đã tiết kiệm RAM như Siêu nhẹ từ trước, và người chơi hạ màn
hình từ 1600×900 xuống 640×360, mà RAM vẫn lên 5,8 rồi 6,8 GB: phần lớn RAM là texture, không phải màn hình. Hết RAM
khi đã tiết kiệm như vậy thì "Tự sửa lỗi" không đề nghị hạ Đồ họa nữa (`tu-sua-loi.md`).

- **Người chơi:**
  - Đóng các app khác hoặc khởi động lại máy trước khi chơi.
  - Lưu game trước đoạn hay bị tắt.
  - Khi thanh "Game đang dùng quá nhiều RAM" hiện, lưu game rồi thoát.
- **Người làm bản vá game Unity:**
  - GPU Mali không đọc được texture BCn (DXT1, DXT5, BC7), nên wrapper giải nén chúng ra RGBA8, lớn gấp 4–8 lần.
    Driver Qualcomm cũng vậy. Turnip thì đọc được BCn, nên game vừa RAM trên POCO F8 Pro vẫn có thể hết RAM trên máy
    Mali có cùng dung lượng RAM.
  - Cụ thể, app có hai bộ giải BCn, cả hai giải lúc game chép texture lên GPU (`vkCmdCopyBufferToImage`): wrapper
    (`libvulkan_wrapper.so`, bằng CPU) và lớp `libbcn_layer.so` (bằng compute shader, bật khi `ENABLE_BCN_COMPUTE=1`).
    BC1 lớn gấp 8, BC2, BC3, BC7 gấp 4 ở cả hai. BC4, BC5 gấp 2 ở wrapper (ra R8, RG8), nhưng lớp compute giải mọi
    loại ra 4 kênh (RGBA8, BC6H ra RGBA16F). Phần này chỉ bớt khi game nạp ít texture hơn, hoặc texture nhỏ hơn (nửa
    cỡ là một phần tư số điểm ảnh). Texture không nén (RGBA32) trên Mali tốn bằng BCn đã giải nén. Bộ giải thứ ba,
    `libagvnbcn.so` (29/12/2026), chỉ chạy khi người chơi chọn; xem "Texture nén BCn với DXVK 2.x" trong `tu-sua-loi.md`.
  - Trong game, GPU Mali có `SystemInfo.graphicsDeviceVendor` là `ARM` (Player.log ghi `Vendor: ARM`). RAM của máy là
    `SystemInfo.systemMemorySize`.
  - `QualitySettings.masterTextureLimit` chỉ thu nhỏ texture có mipmap. Ảnh CG và sprite thường không có mipmap nên vẫn
    được nạp đủ cỡ.
  - Chỉ nạp thứ gì khi cần. Bản vá ở ví dụ trên nạp sẵn 3 gói DLC lúc mở game, và Player.log có hai lần dòng
    `Warmed 38 gallery thumbnail(s)`.
  - `tools/agvn/do-bo-nho-anh.py` đo bộ nhớ texture của game trên PC. Số đo là cỡ texture khi GPU đọc được BCn, chưa
    tính phần lớn thêm trên Mali.

## Những cách không giúp hoặc chưa làm

- **Giới hạn VRAM báo cho game:** `WRAPPER_VMEM_MAX_SIZE`, `dxgi.maxDeviceMemory`, `VideoMemorySize` của WineD3D.
  Cách này chỉ giúp những game tự chọn chất lượng theo VRAM. Lần đo với game Unreal DX11 trong `device-findings.md`
  không bớt được RAM. Với WineD3D, d3d8/d3d9 còn có thể báo lỗi hết bộ nhớ. Sau bản 0.1.148, "Tự sửa lỗi" cho lỗi
  "Game chậm, giật, lag" có nút đặt số này (`AgvnVramTold`); mặc định vẫn là 0. Game nào đổi mức thật thì chưa đo:
  phiếu thử máy, lượt 8.
- **Một số tuỳ chọn DXVK 2.3.1:**
  - `dxvk.maxMemoryBudget` chỉ dùng để gỡ lỗi.
  - `d3d9.textureMemory` không đổi lượng bộ nhớ dùng thật.
  - `samplerLodBias` vẫn giữ nguyên texture đầy đủ trong bộ nhớ.
- **VKD3D-Proton, Mesa, Turnip:** không có biến môi trường nào giới hạn bộ nhớ.
- **Chưa làm, cần máy thật để đo:**
  - Đổi BCn sang ASTC thay vì giải nén ra RGBA8 (lớn gấp 4–8 lần), như wrapper của GameNative: app có rồi, từ 29/12/2026,
    ở bộ giải `libagvnbcn.so` ("Kiểu giả lập BCn: astc"). Người chơi bật bằng nút "Nén lại ảnh của game" (`bcn-astc`) khi
    game hết RAM trên máy Mali; không game nào tự bật. Cỡ của ảnh 256×256 (đo trên PC): BC1 32 KB, giải ra 256 KB, ASTC
    64 KB; BC3 và BC7 64 KB, 256 KB, 64 KB; BC4 và BC5 gấp 2 ở cả hai kiểu của bộ giải này. Cần đo trên máy Mali: RAM và
    FPS cùng một cảnh với `compute` và `astc`. Bớt RAM rõ mà không chậm thì mới tính tới việc đặt sẵn cho game mới.
  - Trên Mali, bộ giải BCn bằng compute và bộ giải BCn của wrapper đang cùng bật (`ENABLE_BCN_COMPUTE` và
    `WRAPPER_EMULATE_BCN=3`). Lớp compute giải BC4, BC5 ra RGBA8, tốn gấp đôi hoặc gấp bốn bộ giải của wrapper. Từ
    29/12/2026, game Windows bị tắt vì hết RAM trên máy Mali có thêm nút "Đổi cách giải nén ảnh" trong "Tự sửa lỗi"
    (`bcn-cpu`, `AgvnBcn.cpuHelps`): riêng game đó chỉ dùng bộ giải của wrapper ("Kiểu giả lập BCn: software"). Mặc định
    vẫn là `compute`, vì chưa đo trên máy nào:
    - Chỉ game có nhiều BC4, BC5 (thường là normal map của game 3D) mới bớt được RAM. Texture loại khác tốn bằng nhau.
    - Lúc nạp cảnh, bộ giải của wrapper giữ thêm một vùng đệm bằng cỡ đã giải nén cho mỗi lần chép, tới khi GPU chép
      xong. RAM lúc đó có thể cao hơn, và game nạp lâu hơn.
    - Nút chỉ hiện khi game chạy DXVK 1.x với kiểu `compute`. Hai bộ giải này chỉ bắt lệnh `vkCmdCopyBufferToImage`, còn
      DXVK 2.3.1 chép texture bằng `vkCmdCopyBufferToImage2`.
    - Cần đo: cùng một game 3D, cùng một cảnh, với từng kiểu: RAM khi đã vào màn chơi, RAM cao nhất lúc nạp, thời gian
      nạp. Bớt RAM rõ thì giữ nút; không bớt thì bỏ.
  - Cờ V8 `--optimize-for-size` cho game NW.js (RPG Maker MV/MZ, Tyrano).
  - Giảm số luồng dịch shader của DXVK.

## Thanh "Game đang dùng quá nhiều RAM" không quay lại sau "Để sau" (bản 0.1.44)

Anh Sơn báo ngày 14/10/2026: thông báo hết RAM cứ hiện lại sau khi tắt. Có hai chỗ báo:

- **Thanh RAM (`AgvnMemoryWatch`, `AgvnMemoryRules`):** báo khi RAM trống dưới một phần mười RAM của máy (600 MB–1,2 GB),
  hai lần đo liền nhau, mỗi lần đo cách 5 giây. Sau mỗi lần báo, thanh nghỉ 5 phút, **trừ khi RAM trống dưới một nửa
  mức đó**. Máy chạy game nặng có thể ở dưới nửa mức đó suốt lúc chơi mà game vẫn chạy được. Vì vậy cứ bấm "Để sau"
  thì 10 giây sau thanh lại hiện.
- **Hộp "Sắp hết RAM" (`GameSessionGuard`):** báo khi RAM trống dưới 300 MB, nghỉ 5 phút. Thanh RAM luôn báo trước nó,
  nên đây là thông báo thứ hai cho cùng một việc, cứ 5 phút lại hiện.

Từ bản 0.1.44:
- Thanh RAM chỉ báo lại sớm khi RAM trống **giảm còn dưới một nửa so với lúc báo lần trước**. Ví dụ báo lúc còn 420 MB
  thì lần sau báo khi xuống dưới 210 MB. Ở yên một mức thấp thì 5 phút mới báo lại một lần.
- Người chơi bấm "Để sau": thanh không hiện lại trong lần chơi đó, trừ khi RAM trống lại giảm còn một nửa như trên.
- Hộp "Sắp hết RAM" bỏ, chỉ còn thanh RAM. Hộp "Máy đang nóng" vẫn giữ như cũ.
- Mức báo không đổi, và `su-kien.txt` vẫn ghi mỗi lần báo. "Tự sửa lỗi" vẫn đọc RAM trống như trước.
- **Test:** `AgvnMemoryWatchTest.ramThatStaysLowIsToldOnceAndLaterIsKept`.
- **Thử máy:** mở một game nặng tới khi thanh RAM hiện, bấm "Để sau", chơi tiếp 10 phút: thanh không hiện lại (trừ khi
  RAM trống giảm còn một nửa). Không còn hộp "Sắp hết RAM" có đếm ngược 30 giây.
