# Hiệu năng trên mọi dòng máy

AGVN mới được đo trên một máy (POCO F8 Pro, Adreno 830). Tài liệu này ghi những gì app tự chỉnh theo máy, cách
chỉnh cho máy khác khi có người thử, và việc còn lại xếp theo thứ tự nên làm.

## App tự chỉnh theo máy

### Mức máy (`assets/agvn/device-tiers.json`)

Mức máy quyết định thanh "Đồ họa" ở "Tự động" bắt đầu ở đâu: Mạnh là Cao, Trung bình là Trung bình, Yếu là Thấp.
Luật xét theo thứ tự: tên GPU (Vulkan của máy), rồi chip nếu tên GPU không khớp luật nào, rồi RAM giới hạn mức.

| GPU | Ví dụ chip | Mức |
|---|---|---|
| Adreno 725, 730, 732, 735, 740, 750, 825 trở lên | 8 Gen 1–3, 8s Gen 3, 7+ Gen 2–3, 8 Elite | Mạnh |
| Adreno 710, 720, 722, 810 | 6 Gen 1, 7s Gen 2, 7 Gen 3, 7s Gen 3, 6 Gen 4 | Trung bình |
| Adreno 650, 660 | 865, 870, 888 | Trung bình |
| Adreno 70x, Adreno 1xx–6xx còn lại (cả 642L) | 680, 695, 778G, 7 Gen 1, 855 | Yếu |
| Mali-G610/G615 từ 6 nhân (MC6) | Dimensity 8100–8350 | Trung bình |
| Mali-G7xx, Immortalis, Mali-G9xx | Dimensity 9000–9400, 8400, Tensor G2–G4 | Trung bình |
| Mali-G1 Ultra, Premium (từ 6 nhân) | Dimensity 9500 | Trung bình |
| Xclipse, Maleoon, PowerVR DXT-48/72 | Exynos 2200–2500/1480/1580, Kirin 9000S, Tensor G5 | Trung bình |
| Mali khác, PowerVR khác | Helio G85/G99, Dimensity 6xxx–7300, Exynos 1280/1380, Unisoc | Yếu |

RAM (tổng hệ thống báo, máy 8 GB báo khoảng 7,3 GB): dưới 5000 MB tối đa là Yếu, dưới 7000 MB tối đa là Trung bình.

Số Adreno không phải đời máy: 725–750 là GPU flagship các năm 2022–2024, còn 810 là GPU tầm trung. Bảng cũ (Adreno
7xx là Trung bình, 8xx là Mạnh) đưa 8 Gen 1–3 xuống Trung bình và 7s Gen 3 lên Mạnh; luật cũ còn bỏ sót tên có chữ
sau số (642L của 778G). Mali và Immortalis chưa lên Mạnh vì driver Mali chạy DXVK kém hơn Turnip; nâng khi có số đo.

Tới bản 0.1.148, Adreno 650, 660 và Mali-G1 bị tính là Yếu. Theo 3DMark Wild Life Extreme (nanoreview.net, nguồn phụ,
chưa đo máy thật), 870 được 1224 điểm, 888 được 1508, còn 7s Gen 2 (Adreno 710, Trung bình) được 792. Mali-G1 là đời
sau của Immortalis-G925, vốn đã là Trung bình. 888 không lên Mạnh vì chip này dễ nóng.

#### Nâng mức một dòng máy: chỉ cho game thêm từ lúc đó

Game để "Tự động" tính lại phần tiết kiệm RAM ở mỗi lần mở (`AgvnMemorySaver`). Nếu chỉ sửa luật, game đang chạy tốt sẽ
ăn thêm RAM ngay sau khi cập nhật app. Vì vậy:

- Luật nâng mức có `"since"`, là số bản của bảng luật (lần nâng này là 2). Luật cũ để nguyên bên dưới.
- Game mới thêm được ghi số bản lúc đó vào `agvnTierRules` của lối tắt. Game không có số này là game có từ trước. "Cập
  nhật" một game đã có thì giữ như cũ.
- Tiết kiệm RAM, thanh "Đồ họa", "Về cấu hình gốc" và hai cách hạ, nâng Đồ họa của "Tự sửa lỗi" xét máy theo luật của số
  đó (`DeviceTierManager.forGame`). Người chơi muốn game cũ đẹp hơn thì kéo thanh "Đồ họa" lên Trung bình.
- Nâng dòng máy khác: thêm luật mới phía trên luật cũ, với `since` lớn hơn số lớn nhất đang có. Nâng lên Mạnh thì xem
  thêm `AgvnSharpScreen` và `AgvnRgssFiles`: hai chỗ đó chưa phân biệt game cũ, game mới.
- **Test:** `DeviceTierTest.onlyThesePhonesWereRaised`, `aGameThereBeforeKeepsItsStep`,
  `AgvnReimportTest.aGameThereBeforeStaysOneWhenAddedAgain`.

### DXVK theo Vulkan của máy (`AgvnDxvkPick`)

Container đầu tiên chọn DXVK theo việc Vulkan chạy được gì, không chỉ theo hãng GPU:

- Có Turnip (Adreno 6xx trở lên): DXVK 2.3.1.
- Không có Turnip, Vulkan của máy dưới 1.3 (Adreno 5xx, PowerVR GE8xxx, Xclipse đời đầu): DXVK 1.10.3, vì DXVK 2.x
  cần Vulkan 1.3.
- Mali: 1.10.3 như bản gốc. Máy không cho biết bản Vulkan: 2.3.1 như trước.

Container đã có giữ nguyên cài đặt. Lúc mở game, nếu game đặt DXVK 2.x mà driver Vulkan của máy ("System") dưới
1.3, lần chạy đó dùng 1.10.3 (`AgvnDxvkPick.fitLaunch`). Nếu không, DXVK 2.x không tạo được DirectX và game báo
thiếu DirectX 11. Turnip và driver tự cài thì giữ nguyên lựa chọn.

#### DXVK 2.7.1 và bản arm64ec: đo trước, mặc định chưa đổi

Hai bản dưới đây có thể tốt hơn 2.3.1 trên máy Snapdragon chạy Turnip, nhưng chưa đo trên máy nào, nên app chưa đặt sẵn
bản nào (soát ngày 29/12/2026). Đo từng bản riêng:

| Bản | Chọn ở "Phiên bản DXVK" của game | Khác 2.3.1 đang dùng ở đâu |
|---|---|---|
| 2.3.1 arm64ec | `2.3.1-arm64ec-gplasync`, có sẵn trong app. Cũng là cách sửa `dxvk-arm64ec` khi game chậm vì CPU | DXVK của game 64-bit chạy thẳng trên chip ARM, không qua giả lập. Game 32-bit không lợi gì, vì phần 32-bit của gói vẫn là mã x86 |
| 2.7.1 | "Tải thêm" rồi `2.7.1-gplasync`, đủ để đo. Gói từ bản chính thức: `scripts/agvn/dxvk/make-dxvk-part.py` | Xem dưới |

DXVK 2.7.1 so với 2.3.1, theo ghi chú phát hành và mã nguồn của DXVK:

- **Có thể tốt hơn:** quản lý bộ nhớ viết lại, ít phân mảnh và tự trả phần không dùng (2.5); ảnh save của vài visual novel
  hết đen (2.5); có bản sửa lỗi văng cho game AdvHD và cho game chạy ngôn ngữ tiếng Nhật (2.6); tự bật cách vẽ cho GPU di
  động (`dxvk.tilerMode`, từ 2.6: Turnip, Qualcomm, Mali).
- **Có thể kém đi:** không còn `dxvk.maxChunkSize` (từ 2.4.1, DXVK tự chọn cỡ khối), một trong hai phần tiết kiệm RAM mà
  app đặt cho DXVK; `dxvk.trackPipelineLifetime` vẫn còn. Vài game nặng CPU chậm hơn từ 2.5. Bộ đệm trạng thái
  (`DXVK_STATE_CACHE_PATH`) bị bỏ từ 2.7.
- **Cần thêm:** driver có `VK_KHR_maintenance5` (từ 2.7). Turnip 26.2.0 và v863 trong app có; driver của máy ("System") thì
  tùy máy. Thiếu thì DXVK báo "No adapters found", và "Tự sửa lỗi" đề nghị đổi về 1.10.3 (`dxvk-no-adapter`).

Cách đo, trên một máy Snapdragon mạnh và một máy yếu, đều chạy Turnip:

1. Chọn 10 game đủ kiểu: Unity 64-bit và 32-bit, Unreal 4 và 5, DirectX 9 (WOLF RPG), Direct3D 10 (SRPG Studio), visual
   novel có ảnh save, game có phim.
2. Mỗi game chạy lần lượt 2.3.1, 2.3.1 arm64ec, 2.7.1. Chỉ đổi "Phiên bản DXVK", rồi tắt "Async" và "Bộ đệm Async" (app
   tự bật chúng khi chọn bản có chữ `gplasync`). Tắt "Giới hạn FPS". Mỗi bản mở hai lần và lấy số của lần sau, vì lần đầu
   DXVK còn dựng shader.
3. Đứng ở cùng một cảnh 3 phút rồi ghi: FPS, GPU, CPU (HUD của game); RAM trống thấp nhất và RAM cao nhất của game
   (`tom-tat.txt` trong "Gửi nhật ký"); thời gian từ lúc bấm tới lúc có hình.
4. Nhìn hình: màu, nhấp nháy, ảnh save, phim.
5. Chạy lại 2–3 game ở Đồ họa Thấp để biết 2.7.1 tốn thêm bao nhiêu RAM. App chỉ đặt `dxvk.maxChunkSize` từ mức Trung
   bình trở xuống.

Bản nào hơn rõ về FPS hoặc RAM mà không game nào trong 10 game hỏng hay chậm đi thì đặt sẵn cho game mới thêm; game đã có
giữ nguyên. Việc còn lại lúc đó:

- **arm64ec:** lúc thêm game, `AgvnGameImporter` ghi bản này vào `dxwrapperConfig` của game mới (chỗ `old.isEmpty()`),
  khi container dùng Turnip và Wine arm64ec. Không phải tải gì.
- **2.7.1:** chạy `python scripts/agvn/dxvk/make-dxvk-part.py` (tải bản chính thức 10 MB, so SHA-256 với `pins.txt`, ra
  `app/agvn-downloads/dxvk-2.7.1.wcp`); đưa tệp lên `thanh-phan-1`; thêm nó vào `AgvnParts` như Proton 11, cài bằng
  `ContentsManager`. Lúc mở game, `AgvnDxvkPick.forLaunch` phải đổi về 2.3.1 khi driver thiếu `VK_KHR_maintenance5`, cũng
  như nó đang đổi về 1.10.3 khi Vulkan dưới 1.3.

#### DXVK-Sarek cho máy Mali: cách sửa tải thêm, chờ đăng gói

DXVK 1.10.3 (máy Mali, và máy có Vulkan dưới 1.3) không có bản mới nào từ 2022. DXVK-Sarek
(`github.com/pythonlover02/DXVK-Sarek`, giấy phép zlib, bản 1.15.0 ngày 13/12/2026) làm tiếp dòng này. Theo ghi chú phát
hành và mã nguồn của nó, so với 1.10.3:

- **Bộ nhớ (1.13, 1.14):** không xin sẵn khối cố định 128 MB nữa mà dùng cách chia bộ nhớ của DXVK 2.x. Tác giả ghi là hết
  tăng RAM dần khi chơi lâu.
- **Mali (1.10.7, 1.12):** chỉ khai những tính năng shader mà driver có, và sửa một lỗi đen màn riêng của Mali.
- Vẫn chỉ cần Vulkan 1.1, và vẫn chép texture bằng lệnh cũ, nên hai bộ giải BCn của app vẫn dùng được với nó.
- Tác giả không nhận báo lỗi từ máy Mali. AGVN **chưa đo trên máy Mali nào**.

Trong app, đây là cách sửa `dxvk-sarek` (`AgvnSarek`, `AgvnParts.SAREK`) cho game Windows đang mở bằng DXVK 1.10.3, khi máy
hết RAM, driver không cấp bộ nhớ đồ họa, driver lỗi lúc vẽ, hoặc người chơi báo đen màn. Không game nào tự đổi sang. Chưa
tải hay chưa cài được thì game chạy 1.10.3 như cũ và app không hỏi lại ở mỗi lần mở.

**Nút này còn ẩn vì gói chưa đăng.** App từng gói sẵn bản 1.11.1 và phải bỏ, vì Windows Defender báo nhầm. Để mở nút:

1. `python scripts/agvn/dxvk/make-dxvk-part.py sarek`: tải bản chính thức (10 MB), so SHA-256 với `pins.txt`
   (`dxvk_sarek_tar_sha256`, là số GitHub ghi cho tệp đó; tệp chưa được tải về để so), ra
   `app/agvn-downloads/dxvk-sarek-1.15.0.wcp`, rồi in dung lượng và SHA-256 của gói.
2. Quét gói, rồi giải nén nó ra một thư mục trống và quét cả thư mục đó:
   `& "$env:ProgramFiles\Windows Defender\MpCmdRun.exe" -Scan -ScanType 3 -File <đường dẫn>`. Có báo thì **không đăng**.
3. Cài thử gói trong app, máy nào cũng được: Cài đặt → "Nâng cao (cho người rành)" → "Tải thêm Wine / Proton / DXVK /
   driver" → "Gói trên máy". Mục DXVK phải có thêm `1.15.0-sarek`; không có thì **không đăng**. Giải nén được trên PC
   chưa đủ: app chỉ tạo thư mục nào có mục riêng trong gói. Thử xong bấm "Xóa", kẻo máy đó không hỏi tải khi thử nút.
4. `gh release upload thanh-phan-1 app\agvn-downloads\dxvk-sarek-1.15.0.wcp --repo son242537-gif/agvn-player`
5. Ghi dung lượng và SHA-256 của gói vào `AgvnParts.SAREK`. Test `AgvnSarekTest` so hai số đó với gói vừa làm.

Đo trên một máy Mali trước khi nghĩ tới việc đặt sẵn cho game mới thêm: cùng một game Unity 64-bit, cùng một cảnh, chơi một
giờ với 1.10.3 rồi một giờ với Sarek, mỗi 10 phút ghi RAM của game (`ram.txt` trong "Gửi nhật ký") và FPS; làm thêm một game
Unreal và một game DirectX 9, nhìn màu và nhấp nháy. README của Sarek khuyên `DXVK_FRAME_RATE_PACING=sliced` khi chạy qua
Box64 hay FEX: thử sau cùng, một mình nó. Sarek hơn rõ về RAM mà không game nào hỏng thì mới đặt sẵn.

- **Test:** `AgvnSarekTest`, `tools/agvn/tests/test_dxvk_part.py`.

### OpenGL cho game Godot (`AgvnGlDriver.forGodot`)

Game Godot 4 dùng "Compatibility" và Godot 3 dùng GLES3 đều đòi OpenGL 3.3. Nếu không có, game dừng với hộp
"Unable to initialize video driver … OpenGL 3.3". Trên Zink (máy không có Turnip), app đặt
`MESA_GL_VERSION_OVERRIDE=3.3` và `MESA_GLSL_VERSION_OVERRIDE=330` cho game Godot, trừ khi người chơi đã tự đặt.
Turnip dùng freedreno, vốn đã đặt 3.3.

### Game "Chạy nhẹ"

- **Màn hình 60 Hz** (`AgvnRefreshCap`): Ren'Py và game HTML vẽ theo mỗi nhịp màn hình. Màn 90/120/144 Hz làm chúng
  vẽ gấp 2–3 lần mà game không mượt hơn (game chỉ chuyển động 60 lần/giây), nên chỉ thêm nóng và tốn pin. RPG Maker MV
  đời đầu còn chạy nhanh gấp đôi. Khi các game này chạy, app xin màn hình chế độ 60 Hz cùng độ phân giải. RPG Maker
  XP/VX/VX Ace (mkxp-z) giữ nguyên, vì XP chạy 40 FPS và chỉ màn 120 Hz chia đều được. Bật "Tần số quét cao" trong
  Cài đặt thì app không đổi màn hình.
- **Bộ đệm ảnh Ren'Py**: "Chạy nhẹ" giờ cũng giới hạn như trong Wine (`AgvnMemorySaver.applyRenpyLight`). Siêu nhẹ là
  128 MB, Thấp 192 MB, Trung bình 256 MB; Cao và Rất cao để game tự chọn (xem `giam-ram.md`).

- **Canh nóng máy và thiếu RAM** (29/12/2026, `AgvnLightGuards`): mọi game "Chạy nhẹ" dùng bộ công cụ chung có thanh
  "Game đang dùng quá nhiều RAM" như game Windows (`AgvnMemoryWatch`), và một thanh báo nóng theo cùng luật
  (`AgvnHeatRules`, `SessionGuard`). Thanh báo nóng hiện một lần mỗi phiên, đo 10 giây một lần, chỉ khi game đang trên
  màn hình; "Máy bố, bố biết" tắt nó 24 giờ. Không dùng hộp thoại, vì hộp thoại làm vài engine dừng. Game HTML chạy
  trong tiến trình của WebView mà app không đo được, nên thanh RAM của nó chỉ nói RAM trống. Số đo lúc nóng nằm trong
  `app/chay-nhe.txt`.
- **"30 FPS, mát máy"** (29/12/2026, `AgvnLightCool`, `html-cool.js`): công tắc trong menu của game RPG Maker MV/MZ, mặc
  định tắt, nhớ theo từng game; thanh báo nóng cũng mời bật. Trang vẽ 30 khung một giây thay vì 60, còn game vẫn chạy
  đúng tốc độ: hai engine này tính theo đồng hồ nên mỗi khung chạy hai bước. MV đếm giờ chơi theo số khung vẽ, nên app
  cộng bù. MV đời đầu và game có plugin thay vòng lặp chính chỉ chạy một bước mỗi khung, sẽ chậm một nửa: app đếm số
  bước, thấy vậy thì trả về 60 khung và nói cho người chơi. Không có cho RPG Maker XP/VX/2000, Ren'Py, Godot, và game
  HTML khác: chúng đếm giờ theo khung, hoặc chỉ vẽ khi có gì đổi.

### Nói trước máy có chơi được không (`AgvnGameFit`)

Người chơi hay hỏi máy mình có chơi được game này không. Khi thêm game mới, cuối hộp xem trước có thêm một câu: có lẽ
chạy tốt, có lẽ chạy được (bị giật hoặc tự tắt thì hạ "Đồ họa"), có lẽ nặng, hoặc có lẽ không chạy được. Câu này hiện sau
một lát, vì app phải đọc file game. Đây là câu đoán, không chặn việc thêm game. Game đã có trong thư viện thì không có.

- App xét engine, cách chạy, mức máy, GPU, Vulkan và RAM của máy. Với game Unity, app xét thêm cỡ thư mục `<tên>_Data`,
  không tính phim và âm thanh.
- "Có lẽ không chạy được" chỉ có hai trường hợp, đều kể ở `tu-sua-loi.md`: game Unity, Unreal trên PowerVR thiếu tính năng
  DirectX 10/11 cần, và game 32-bit dùng DirectX trên Mali có Vulkan dưới 1.2.
- Chưa biết game nào giống vậy chạy ra sao thì app không nói gì. Ví dụ: Adreno 5xx, 845 và 850, Xclipse, Maleoon, game
  web và Godot trên máy yếu, engine lạ.
- Luật rút ra từ các game đã biết kết quả, liệt kê trong `AgvnGameFitTest`. Có kết quả mới, nhất là khi app đoán sai, thì
  thêm vào đó trước, rồi sửa `AgvnGameFit.of` cho tới khi mọi game đều khớp. Turnip mới mở được thêm GPU nào thì thêm GPU
  đó vào `AgvnGameFit.TURNIP`.

### Tiết kiệm pin (`AgvnPowerSave`)

Tiết kiệm pin hạ xung CPU trên hầu hết máy, game giả lập chậm thấy rõ. Nếu nó đang bật lúc mở game (Windows hay
"Chạy nhẹ"), app báo một lần. App không tự tắt nó.

### Pin khi app chạy nền

Người chơi báo AGVN tốn pin khi chạy nền (09/10/2026). Rời một game Windows (về màn hình chính, tắt màn hình) thì app
dừng các tiến trình Wine, nhưng ba thứ vẫn chạy cho game, và dịch vụ giữ app sống làm chúng chạy mãi:
- **Âm thanh:** PulseAudio không phải tiến trình Wine, nên không dừng theo game. Luồng AAudio của nó vẫn phát im lặng.
  Giờ app dùng `pactl` của bản PulseAudio đi kèm để tạm nghỉ âm thanh khi game dừng (`suspend-sink`), rồi mở lại khi
  quay về (`AgvnAudioRest`). `module-aaudio-sink` dừng hẳn luồng AAudio khi nghỉ. Sau
  bản 0.1.148, nút ⏸ và đường tiếng ALSA (`ALSAClient`) cũng nghỉ như vậy. Bản PulseAudio cũ không có `pactl`
  thì vẫn như trước.
- **Bộ giữ chuột của X server** (`CursorLocker`) chạy 60 lần mỗi giây từ lúc mở game tới khi app khởi động lại. Giờ nó
  nghỉ khi game dừng, và chạy theo khoảng nghỉ cố định nên không chạy bù một loạt khi quay lại.
- **Bộ canh crash Unity** không đọc nhật ký của game khi game đang dừng.
- **Dịch vụ "AGVN Player đang chạy"** chỉ chạy khi có game (Windows, HTML). Trước đây thư viện bật nó ngay khi mở app,
  nên app luôn được tính là đang chạy nền, kể cả khi không có game nào.

### thiet-bi.txt: để chỉnh cho máy chưa đo

"Gửi nhật ký" của game (kể cả khi game đang chạy) có thêm `app/thiet-bi.txt`. File `thiet-bi.txt` của "Xuất nhật ký
lỗi" trong Cài đặt có thêm các dòng này:

- máy, chip, GPU, Vulkan của máy;
- xung tối đa từng cụm nhân CPU;
- RAM tổng, RAM trống, ngưỡng Android bắt đầu đóng app;
- các tần số quét của màn hình;
- nhiệt pin, trạng thái nhiệt, headroom;
- Tiết kiệm pin, chế độ game của Android, máy có ADPF hay không;
- driver đã thử được hay lỗi;
- mức máy và vì sao. Ví dụ: `GPU "Adreno (TM) 830" → FLAGSHIP; RAM 11000 MB → FLAGSHIP; lấy mức yếu hơn = FLAGSHIP`.

Tên GPU được nhớ trong `files/agvn-device.properties`. Nhờ vậy tiến trình riêng của Ren'Py và mkxp-z biết mức máy
mà không phải nạp driver Vulkan.

Mỗi phiên chơi game Windows còn có `wine-cuoi.txt`: 300 dòng cuối Wine và game in ra, kể cả khi tắt debug Wine
và game tự thoát. Trong đó có câu lỗi của game (ví dụ Godot báo "OpenGL 3.3"), dòng DXVK báo GPU và lỗi, dòng lỗi
của Mesa/Zink (`AgvnWineTail`).

## Khi người chơi máy khác báo game chậm

Game chậm đều dưới 20 FPS thì app tự hỏi người chơi ngay trên game: GPU hay CPU đang bận, kèm nút sửa (xem
`tu-sua-loi.md`). Nếu người chơi vẫn báo chậm:

1. Xin họ "Gửi nhật ký" ngay lúc game đang chậm, rồi mở `app/thiet-bi.txt`.
2. Nếu "Tiết kiệm pin BẬT", nhờ họ tắt rồi thử lại.
3. Nếu mức máy sai (dòng "Mức máy" nói vì sao):
   - sửa luật trong `device-tiers.json` (nâng mức thì làm theo mục "Nâng mức một dòng máy" ở trên);
   - thêm đúng tên GPU hoặc chip đó vào `DeviceTierTest`;
   - nâng `AGVN_VERSION_CODE`, rồi phát hành.
4. Nếu "Driver đã thử" có lỗi, hoặc game đen màn hình trên Mali/PowerVR: xem `logcat.txt` và mục "Còn lại" bên dưới.

## Còn lại, theo thứ tự nên làm

1. **Nhiệt cho game "Chạy nhẹ":** có cảnh báo RAM và nhiệt từ 29/12/2026 (xem 'Game "Chạy nhẹ"' ở trên). Còn thiếu: game
   KiriKiri, vì màn của nó không dùng bộ công cụ chung; và "30 FPS, mát máy" cho game không phải RPG Maker MV/MZ.
2. **Ưu tiên nhân CPU mạnh:** có từ sau bản 0.1.148, tắt sẵn (`AgvnMainFirst`): ô "Ưu tiên luồng chính của game (thử
   nghiệm)" dưới "Giới hạn FPS", lưu riêng từng game, đặt luồng chính của game ở `nice -2`.
   - Trước đây tệp này viết nhánh `agvn/p44-game-cpu` "đo trên POCO thấy có lợi": không đúng, nhánh đó chưa có số FPS
     trước và sau. Số nó có: app khác để luồng chính ở `nice -2` thì luồng nằm trên nhân 6-7 trong 35/40 lần xem, còn AGVN ở
     `nice 0` thì ở nhân 5.
   - Hai phần kia của nhánh không lấy: ADPF một mình không đổi gì, và HyperOS gỡ việc ghim nhân hơn 600 lần mỗi phút.
   - `su-kien.txt` ghi một dòng cho mỗi quãng chơi bật và tắt: FPS, luồng chính bận bao nhiêu, chạy trên nhân nào. Phiếu
     đo A/B ở lượt 1 của `phieu-thu-may.md`, cần POCO và một máy MediaTek. Cả hai máy không hơn ít nhất 5% FPS thì bỏ ô này.
3. **Máy RAM 3–4 GB:** mức "Siêu nhẹ" tự động cho máy dưới 4,5 GB RAM. Cần đo trước trên một máy 4 GB: chữ ở
   640×360 có thể khó đọc.
4. **Mali/PowerVR:**
   - BCn đang được giải nén hai lần (wrapper và DXVK) khi không có Turnip;
   - nên ẩn driver không dùng được;
   - nên nhớ lần chuyển driver để khỏi báo mỗi lần mở game;
   - nên cảnh báo khi chọn DXVK 2.x hoặc VKD3D.
   Mọi việc ở đây cần một máy Mali để thử.
5. **Chế độ game của Android: chờ anh chốt (29/12/2026), chưa khai báo gì.** Hai ghi chú của mình ngược nhau: chỗ này
   từng muốn khai báo `game_mode_config` để Game Turbo, Game Booster chỉnh được FPS và độ phân giải; danh sách nâng cấp
   (X20) muốn khai báo để máy đừng tự chỉnh. Ghi chú cũ hiểu sai: **không cần khai báo thì máy đã chỉnh được rồi**.
   - Theo tài liệu Android (Game Mode interventions; Android 13 trở lên, vài máy Android 12): app là game mà không khai
     báo gì thì hãng máy được tự hạ độ phân giải và khoá FPS của app. App đã nhận là game (`appCategory`, `isGame`).
   - Tệp `game_mode_config` chỉ dùng để **từ chối**: `allowGameDownscaling="false"`, `allowGameFpsOverride="false"`. Khai
     `supportsPerformanceGameMode`, `supportsBatteryGameMode` cũng làm máy thôi chỉnh, nhưng là hứa app tự lo hai chế độ
     đó, mà app chưa có gì cho chúng.
   - Tệp này không chặn được bộ tăng tốc riêng của hãng, nên đừng hứa với khách là "hết bị khoá FPS".

   | | A. Để như bây giờ | B. Từ chối |
   |---|---|---|
   | Được | Máy yếu có thể nhanh hơn nhờ hãng hạ hình | Hình và FPS chỉ theo "Đồ họa" và "Giới hạn FPS" của app |
   | Mất | Hình mờ, FPS bị khoá mà app không biết; hạ hình lần hai sau "Đồ họa" | Máy yếu mất phần nhanh hơn đó |

   Đề nghị: **giữ A cho tới khi đo**, rồi chọn B nếu có máy thật sự bị hãng hạ hình hay khoá FPS lúc chơi. Chưa thấy máy
   nào như vậy, và khách chưa báo. Cách đo ở lượt 1 của `phieu-thu-may.md`. Chọn B thì thêm hai chỗ: tệp
   `res/xml/game_mode_config.xml` có hai dòng `false` ở trên, và thẻ `<meta-data android:name="android.game_mode_config"
   android:resource="@xml/game_mode_config" />` trong `<application>` của `AndroidManifest.xml`.
6. **Mức Mạnh cho Mali/Immortalis đời mới** (Dimensity 9300–9500): chỉ nâng khi đã đo được 30 FPS ổn định.

## Thử trên máy

Kết quả ghi ở [`phieu-thu-may.md`](./phieu-thu-may.md), nơi gộp các ô này với những phần khác chưa thử.

- [ ] POCO F8 Pro: `thiet-bi.txt` ghi `Mức máy: FLAGSHIP`, đúng GPU, xung CPU và tần số quét; game Windows vẫn như cũ.
- [ ] Ren'Py "Chạy nhẹ" trên màn 120 Hz: lệnh `adb shell dumpsys SurfaceFlinger | grep -i "refresh"` cho thấy 60 Hz
      khi đang chơi và trở lại bình thường khi thoát. Bật "Tần số quét cao" trong Cài đặt thì màn hình giữ 120 Hz.
- [ ] RPG Maker MV/MZ "Chạy nhẹ": 60 Hz khi chơi, nhạc và tốc độ game như cũ.
- [ ] RPG Maker XP "Chạy nhẹ": màn hình giữ nguyên tần số.
- [ ] Ren'Py "Chạy nhẹ", "Đồ họa" ở Thấp: có `game/zz_agvn_mem.rpy` (192 MB). Kéo lên Cao rồi mở lại game: file mất.
- [ ] Bật Tiết kiệm pin rồi mở một game Windows và một game "Chạy nhẹ": mỗi game báo một lần.
- [ ] "Gửi nhật ký" từ menu bên của game Ren'Py/RPG Maker "Chạy nhẹ" có `app/thiet-bi.txt` với tên GPU.
- [ ] Máy Snapdragon 865, 870, 888 hoặc Dimensity 9500 đã có game, cập nhật app: `thiet-bi.txt` ghi `Mức máy: TRUNG_BINH`.
      Game cũ để "Tự động" thì thanh "Đồ họa" vẫn gợi ý Thấp, và `moi-truong.txt` của game DirectX vẫn có
      `dxvk.trackPipelineLifetime=True`. Thêm một game mới: bảng xem trước, phần "Chi tiết", ghi "Trung bình".
- [ ] Máy khác (nếu có người thử): gửi `thiet-bi.txt` để chỉnh `device-tiers.json`.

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
