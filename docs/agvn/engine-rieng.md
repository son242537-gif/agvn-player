# Engine riêng: Ren'Py, RPG Maker XP/VX/VX Ace và Godot

Anh Sơn quyết định ngày 02/10/2026:
- làm lại kế hoạch engine riêng, mỗi engine một đợt;
- mỗi đợt thử trên máy thật trước khi phát hành;
- hai engine: RPG Maker XP/VX/VX Ace và Ren'Py;
- app chuyển sang giấy phép GPL (xem [`LICENSES.md`](./LICENSES.md)).

## Vì sao

- **Hiện tại:** game Ren'Py và RPG Maker XP/VX/VX Ace chạy bằng Windows, tức Wine cộng giả lập x86. Cách này tốn RAM,
  nóng máy và hao pin.
- **Sau khi làm:** game chạy thẳng trên Android bằng engine gốc, như "Chạy nhẹ" của MV/MZ, nên nhẹ hơn nhiều.
- **Nguồn mã:** không dùng mã của JoiPlay (phần mềm đóng). Chỉ dùng mã nguồn mở lấy từ nguồn chính thức, khoá phiên
  bản bằng SHA-256.

## Thứ tự

| Đợt | Việc | Nhánh |
|---|---|---|
| 0 | Giấy phép GPL 3 cho cả app | `agvn/p49-gpl-license` |
| 1 | Ren'Py 8: game Python 3 (Ren'Py 8.x, phần lớn game mới) | `agvn/p50-renpy8` |
| 2 | Ren'Py 7: game Python 2 (Ren'Py 6.x và 7.x) | `agvn/p51-renpy7` |
| 3 | RPG Maker XP/VX/VX Ace bằng mkxp-z | `claude/great-goodall-qjemo1` |
| 4 | Godot 4 bằng Godot cho Android | `agvn/p54-godot-native` |
| 5 | RPG Maker 2000/2003 bằng EasyRPG Player | `agvn/p99-easyrpg` |

- **Ren'Py làm trước** vì Ren'Py có bản Android chính thức (RAPT), kèm thư viện dựng sẵn. Đợt này nhanh và ít rủi ro.
- **mkxp-z làm sau** vì chưa có bản Android chính thức: phải tự dựng Ruby, SDL2 và mkxp-z cho Android. Đây là việc lớn
  nhất.
- Anh muốn RPG Maker trước thì đổi thứ tự đợt 1–2 với đợt 3.

## Chung cho mọi đợt

- **Người chơi thấy gì:**
  - Game chạy "Chạy nhẹ" như MV/MZ.
  - Nút Quay lại mở menu: mở menu game, thoát, hoặc "Chạy bằng Windows". Đường lui này luôn có, và lối tắt nhớ lựa
    chọn.
- **Bộ công cụ Chạy nhẹ** (anh Sơn chốt 02/10/2026: giống game Windows; `AgvnLightTools`), cho Ren'Py, RPG Maker
  XP/VX/VX Ace và game HTML (MV/MZ, Tyrano):
  - **Phím ảo:** đúng bộ phím game Windows cùng loại (`controls-*.icp`), cùng chỗ, cùng cỡ.
    - Ren'Py, Tyrano: Tiếp, Tua, Lịch sử, Menu, Esc, Space.
    - Ren'Py có thêm Lưu, Tải và Tự chạy trong cùng cột đó để đọc bằng một ngón tay (sau bản 0.1.148, `AgvnReadingKeys`):
      là lưu nhanh, tải nhanh và tự chuyển câu có sẵn của Ren'Py. "Tự chạy" sáng khi đang bật, kể cả khi bật bằng nút của
      game. MV/MZ có ba phím này khi người chơi tải bộ "AGVN · Visual novel" bằng 🗂 (`html-reading.js`): Lưu, Tải mở màn
      lưu và tải của game, Tự chạy bấm OK thay người chơi khi đã đủ thời gian đọc câu. KiriKiri chưa có.
    - RPG Maker và MV/MZ: D-pad, OK, Hủy, Chạy, Menu (Esc), Enter, Space.
    - Ren'Py nhận "Menu" là chuột phải và "Lịch sử" là lăn chuột lên, như trên PC. RPG Maker XP/VX/VX Ace nhận OK là
      Enter.
    - Phím có đánh dấu "Giữ" ("Tua", hoặc phím người chơi tự đánh dấu) chạm một lần là nằm xuống, chạm lần nữa là nhả,
      như ở game Windows. Giữ tay lâu hơn nửa giây thì thả tay là nhả, như trước. Rời app, mở menu, ẩn phím hay sửa phím
      thì phím đang nằm tự nhả. Phím riêng của game lưu từ bản 0.1.148 trở về trước chưa ghi "Giữ": app lấy theo bộ phím
      mà nó được sửa ra (`AgvnLightLayout.load`).
    - Game Godot và game web không phải RPG Maker: đặt ngón giữa hai mũi tên thì đi chéo (8 hướng). RPG Maker chỉ đi 4
      hướng nên giữ nguyên.
  - **Thanh trên cùng:** ⌨ bàn phím Android, ✎ sửa phím, 👁 ẩn/hiện phím (nhớ theo từng game), ⇄ đổi cột phím đọc
    truyện sang bên kia màn hình (nhớ theo từng game; bộ có cụm mũi tên thì không có nút này), ☰ menu. Thanh tự ẩn sau
    3 giây như ở game Windows.
  - **Chơi bằng tay cầm** (sau bản 0.1.148, cả game Windows; `AgvnPadPlay`): bấm nút đầu tiên trên tay cầm thật thì
    phím ảo tạm ẩn và app báo một dòng, rút tay cầm thì phím hiện lại. Phím đã ẩn bằng 👁 thì vẫn ẩn. Bấm 👁 Hiện
    lúc tay cầm đang nối thì từ đó phím ở lại trên màn hình trong game này, tới khi bấm 👁 Ẩn.
  - **"Tay cầm" trong menu** (29/12/2026, cả ở menu bên của game Windows, dưới "Rung"; `AgvnPadDialog`, `AgvnPadMap`): bấm
    một nút thật thì dòng của nút đó sáng lên, hai cần và L2/R2 hiện theo tay. Chạm vào một dòng để đổi nút đó, chỉ cho
    game này.
    - Nút đổi thành phím bàn phím hoặc nút chuột; cần và phím hướng đổi cả cụm bốn hướng (mũi tên, W A S D). Game Windows
      còn đổi được thành nút khác của tay cầm và thành di chuột. "Cần phải: đảo lên xuống" cũng theo từng game.
    - "Vùng chết của cần" (15 đến 60%) dùng cho mọi game, cho tay cầm cũ bị trôi cần. Không thấp hơn 15% được, vì
      `ExternalController` và phím ảo đã bỏ phần đó.
    - Chưa đổi gì thì sự kiện của tay cầm đi như trước, không qua lớp này. Game "Chạy nhẹ" tự đọc tay cầm: nút nào đổi thì
      game không nhận nút đó nữa mà nhận phím. Nút đã gán trong "Điều khiển" vẫn dùng khi game chưa có gì trong "Tay cầm".
    - "Camera 3D" có thêm "Đảo chiều lên xuống" cho ngón tay và cần xoay, không tính con quay.
  - **Không còn cây viết ✎ ở góc trên bên trái** (có từ 03/10/2026; anh Sơn bỏ ngày 31/10/2026 vì khi chơi game hành
    động, ngón cái hay chạm nhầm vào nó). Sửa phím ngay trên game bằng nút ✎ của thanh trên cùng, hoặc trong menu bên
    trái. HUD về lại góc trên bên trái.
  - **Menu bên trái** (nút Quay lại hoặc ☰): chơi tiếp, mở menu game, bàn phím, "Bấm gì ở game này", "Mở cheat" (game
    có cheat của nhóm), hiện phím ảo, độ mờ phím, "Rung khi chạm màn hình" (chung một công tắc với game Windows,
    `AgvnKeyVibration`), sửa phím, tốc độ tua (game RPG Maker), "Phóng to bằng hai ngón", "Xoay dọc", HUD, "30 FPS, mát
    máy" (RPG Maker MV/MZ), "Chụp ảnh game", "Quay video", "Gửi nhật ký", "Nạp lại game" (game web), "Chạy bằng Windows"
    (nếu có `.exe`), thoát game. Từ 29/12/2026 có "Hiện giờ" (giờ nhỏ ở giữa cạnh dưới, một công tắc cho mọi game,
    `AgvnClock`) và "Khóa chạm" (`AgvnTouchLock`): game vẫn chạy, tay cầm vẫn bấm được, còn ngón tay không chạm được gì;
    dòng chữ ở giữa cạnh trên chỉ cách mở: giữ ngón tay trên dòng đó 0,8 giây. Nút Quay lại làm dòng đó sáng lại. Game
    Windows có cả hai trong menu bên, mục màn hình, dưới "Phóng to bằng hai ngón". Cũng từ 29/12/2026, dưới "Bàn phím" có thêm cài đặt sẵn có của engine: "Chữ và giọng đọc"
    (Ren'Py, đợt 1), "Kiểu phóng to hình" (RPG Maker XP/VX/VX Ace, đợt 3), "Cài đặt của game (tiếng Anh)" (RPG Maker
    2000/2003, đợt 5).
    - "Cửa sổ nổi" (29/12/2026, `AgvnSmallWindow`; chỉ game web và Ren'Py, game Windows đã có trong menu bên): game chạy
      tiếp trong ô nhỏ của Android, chỉ còn hình game, không vẽ phím, thanh, HUD. Chỉ vào khi người chơi bấm. Đóng ô nhỏ
      hay tắt màn hình thì game dừng, cả game Windows. Ô nhỏ còn mở mà mở game khác: app đưa game trước ra lại và báo một
      dòng, vì mỗi engine chỉ chạy được một game một lúc.
    - "Đưa hình ra TV" (29/12/2026, `AgvnTvScreen`; chỉ game web, chỉ hiện khi máy đang nối TV hay màn hình khác, bằng dây hoặc
      bằng "Truyền màn hình" của máy): TV chỉ có hình game, điện thoại còn phím ảo trên một bàn di chuột màu đen
      (`AgvnTvPad`, `AgvnTvPointer`). Vuốt là đưa con trỏ, chạm nhanh là bấm chỗ con trỏ, giữ yên 0,3 giây rồi kéo là kéo trong
      game, hai ngón là chuột phải và lăn.
      - Trang được chuyển nguyên sang cửa sổ `Presentation` trên TV, không nạp lại. Cửa sổ đó không nhận tiêu điểm, nên tay
        cầm và bàn phím thật vẫn vào điện thoại rồi được chuyển cho trang.
      - Trang có ô gõ chữ đang chờ thì hình về điện thoại, gõ xong tự ra lại. TV ngắt thì hình về điện thoại, game chạy tiếp.
      - Lúc hình ở TV thì ẩn "Phóng to", "Hai ngón như chuột", "Cửa sổ nổi", "Chụp ảnh game" và "Quay video", vì các mục đó làm
        việc với hình trên điện thoại.
      - Chưa thử trên máy nào. Ren'Py, RPG Maker và Godot vẽ lên một surface, đổi cửa sổ thì engine mất surface; game Windows
        phải có bộ vẽ thứ hai: chưa làm.
    - "Tự ẩn phím ảo khi không chạm" (`AgvnKeysFade`, mặc định tắt, một công tắc cho mọi game Chạy nhẹ; game Windows có
      công tắc riêng): 5 giây không chạm thì phím mờ hẳn đi, chạm lại thì hiện. Ngón chạm trúng một nút đang ẩn chỉ làm
      phím hiện lại, không bấm nút đó và không tới game; chạm chỗ khác vẫn tới game như thường.
  - **"Đang nạp game…" và "Nạp lại game"** (game HTML, 29/12/2026; `AgvnHtmlLoading`, `html-loading.js`): game nặng màn
    hình đen rất lâu, người chơi tưởng treo. Quá 1,2 giây mà game chưa hiện gì thì cuối màn hình có dòng "Đang nạp
    game…", quá 20 giây thì dòng đó chỉ thêm nút "Nạp lại game". Dòng tự mất khi game hiện hình đầu tiên (MV/MZ: cảnh
    sau Scene_Boot đã bắt đầu; game khác: có chữ, ảnh, phim, hay canvas đã được vẽ), chậm nhất là 90 giây. "Nạp lại
    game" trong menu hỏi trước vì đoạn chưa lưu sẽ mất. Trang kẹt trong script không trả lời thì sau 3 giây app tắt
    trang (Android 10 trở lên), và game đóng như khi trang bị lỗi.
  - **"Phóng to bằng hai ngón"** (sau bản 0.1.148, cả ở menu bên của game Windows, dưới "Kính lúp"; `AgvnZoomView`,
    `AgvnZoom`): để đọc chữ nhỏ của game PC. Mỗi lần mở game là tắt.
    - Chụm hai ngón để phóng tới 4 lần, hai ngón hoặc một ngón trượt thì dời hình. Chạm trúng đúng chỗ đang thấy. Ngón nằm
      yên 0,3 giây rồi mới trượt thì là kéo trong game.
    - Hình là khung nhìn mà game vẽ lên, phóng to bằng cách của Android, nên engine nào và bộ vẽ nào (cả DisplayX) cũng dùng
      được mà không phải sửa. Phím ảo, thanh trên cùng, HUD giữ nguyên cỡ.
    - Lúc bật, ngón đầu tiên phải đợi xem có ngón thứ hai không (0,1 giây khi hình chưa phóng), nên game không nhận nhầm một
      cú bấm mỗi khi chụm. Chạm nhanh hai ngón vẫn là chuột phải; lăn chuột bằng hai ngón thì tắt mục này mới có.
    - Game Windows để "Bàn di chuột": lúc bật thì chạm đâu bấm đó, vì con trỏ có thể nằm ngoài phần đang thấy.
  - **"Hai ngón như chuột"** (29/12/2026, `AgvnZoomView.mouse`; game web không phải RPG Maker, Ren'Py, Godot): trượt hai
    ngón là lăn chuột, chạm hai ngón là chuột phải, tại chỗ hai ngón đặt xuống, như game Windows. Mặc định tắt vì chưa thử
    trên máy, nhớ theo từng game.
    - Một nấc lăn là 100/720 cạnh ngắn của hình, bằng `TouchpadView`. Ngón kéo xuống là lăn lên.
    - Lúc bật, ngón đầu tiên đợi 0,1 giây như "Phóng to bằng hai ngón"; ba ngón vẫn là của game. "Phóng to" đang bật thì hai
      ngón là phóng.
    - RPG Maker (MV/MZ, XP–VX Ace, 2000/2003) không có: hai ngón ở MV/MZ là Hủy của game.
  - **"Xoay dọc"** (sau bản 0.1.148, mọi game "Chạy nhẹ" trừ KiriKiri; `AgvnUpright`): cầm máy đứng, hình ở trên, phím ở
    dưới, để đọc truyện bằng một tay. Nhớ theo từng game; chưa bật thì game vẫn nằm ngang.
    - Hình rộng bằng màn hình, nằm dưới lỗ camera, giữa phần mà phím chừa ra. Trang chỉ nhận một khung có đúng tỉ lệ hình
      của game: gặp khung đứng của điện thoại, một trang làm cho PC tự bày lại hoặc thu nhỏ hình. Tỉ lệ thì hỏi trang
      (`AgvnHtmlKeys.PICTURE`: RPG Maker, Tyrano, rồi tới khung vẽ lớn nhất), trang không cho biết thì là 16:9. Ren'Py và
      RPG Maker XP–VX Ace, 2000/2003 nhận khung 4:3 (hình rộng hơn vẫn đủ bề ngang), Godot nhận khung 16:9.
    - Engine tự xin hướng màn hình khi mở cửa sổ game. SDL của RPG Maker XP–VX Ace, 2000/2003 xin mọi hướng, nên trước đây
      cầm máy đứng thì game tự xoay đứng, phím màn ngang nhỏ xíu đè lên hình (POCO, 29/12/2026): màn chơi nay không theo,
      như Ren'Py. Godot xin hướng ghi trong game: chỉ lúc đang bật mới không theo.
    - App xin `USER_PORTRAIT` chứ không xin `PORTRAIT`: gặp `PORTRAIT`, SDL coi khung rộng hơn cao là chưa sẵn sàng.
    - Bật rồi thì game phải chạy tiếp 10 giây, hoặc được rời đi bình thường, app mới nhớ. Game nào văng lúc xoay thì lần mở
      sau nằm ngang, không bị kẹt.
    - Màn dọc có bộ phím riêng. Lúc đầu là bộ của màn ngang dồn xuống đáy, phím to và cách mép như cũ; ✎ và ⇄ khi đang đứng
      chỉ đổi bộ này, "Mặc định" trả về như lúc đầu. 🗂 chỉ có khi nằm ngang, vì các bộ đã lưu là của màn ngang.
    - App xét theo hình dạng thật của màn: máy tính bảng không chịu xoay thì vẫn là phím màn ngang.
    - Chưa có ở KiriKiri (chưa thử engine đó ở màn dọc) và game Windows (phím ảo của Wine là bộ khác). Engine nào thử
      trên máy thấy hỏng thì cho `canTurn()` trong Host của engine đó trả về `false`.
  - **"Chụp ảnh game"** (sau bản 0.1.148, cả ở menu bên của game Windows; `AgvnShot`): lưu riêng hình của game, không có
    phím ảo, thanh trên cùng, HUD và viền đen. Lần đầu app hỏi lưu vào Thư viện ảnh (`Pictures/AGVN-Player`) hay thư mục
    của app (`AGVN-Player/screenshots`, Thư viện ảnh không thấy); nhấn giữ mục này để chọn lại. Chưa có ở game Windows chạy bằng DisplayX (app không đọc được hình, nên chỉ cách dùng 👁 rồi
    chụp bằng phím của máy).
  - **Mở menu hoặc sửa phím thì game tạm dừng** (sau bản 0.1.148, `AgvnLightTools.Host.pause`) ở game web (MV/MZ, Tyrano:
    trang đứng yên như lúc rời app) và RPG Maker 2000/2003 (cách dừng riêng của EasyRPG Player, như khi có hộp thoại che
    game). Đóng menu là chơi tiếp. Ren'Py, RPG Maker XP/VX/VX Ace và Godot vẫn chạy phía sau: các engine này không có
    cách dừng riêng, còn dừng hẳn như lúc rời app thì có máy mất hình hoặc mất tiếng.
  - **Sửa phím** (anh Sơn yêu cầu 03/10/2026: đổi, thêm, xoá phím như JoiPlay; `AgvnLightEditor`). Thanh công cụ giống
    hệt khi sửa phím game Windows:
    - kéo phím để dời; chạm một phím để chọn;
    - "+ Nút": chọn phím trên bàn phím vẽ sẵn, nút mới hiện giữa màn hình; "+ Mũi tên": thêm cụm mũi tên;
    - "Phím…": đổi phím đang chọn sang phím khác, đánh dấu "Giữ", hoặc "Đổi tên" chữ trên phím. Cụm mũi tên đổi được
      sang W A S D; ở game đi được 8 hướng thì cho nó đi 4 hướng cũng được;
    - － ＋ đổi cỡ, "Xóa" xoá phím đang chọn, "Mặc định" (hỏi trước) trả về bộ phím của AGVN, kể cả phím app thêm cho
      game đó ("Tua nhanh", "Chuột phải", "Lưu", "Tải", "Tự chạy"), ⇅ dời thanh xuống dưới;
    - "Hoàn tác" lùi lại từng bước, kể cả "Mặc định" (game Windows cũng có hai nút này; ở đó "Phím…" còn thêm được phím
      thứ hai cho một nút: "Bấm cùng lúc với…");
    - "Xong" hoặc nút Quay lại: lưu thành bộ phím riêng của game này, như game Windows có bộ phím riêng.
  - Bàn phím vẽ sẵn chỉ hiện phím game nhận được: RPG Maker XP/VX/VX Ace (mkxp-z) không có cột chuột, vì chuột của
    game là ngón tay chạm vào hình (đợt 3); game HTML chưa nhận các phím dấu câu và bàn phím số. Phím OK của AGVN là
    Enter ở RPG Maker XP/VX/VX Ace; phím Z người chơi tự chọn vẫn là Z.
  - Phím bấm nhanh tới mấy cũng được giữ 0,1 giây (`AgvnLightHold`, 29/12/2026): EasyRPG và mkxp-z đọc phím mỗi khung
    hình một lần, nên cú bấm lọt giữa hai lần đọc trước đó không tới game. Game đang chạy dưới 20 khung hình một giây (đo mỗi 5
    giây, `AgvnLightSlow`) thì giữ đủ hai khung của nó, lâu nhất 0,25 giây như game Windows. Trượt ngón trên cụm mũi tên thì đổi hướng ngay.
  - Bộ phím riêng nằm trong `files/agvn-light.properties` (`layout.<thư mục game>`, màn dọc là
    `layout.upright.<thư mục game>`, dạng `.icp`), vì Ren'Py và RPG Maker chạy ở tiến trình riêng. Game chưa có bộ phím
    riêng dùng bộ phím của loại game, với vị trí phím bản 0.1.6–0.1.8 đã lưu cho cả loại game (`keys.<loại>`).
  - **HUD** (góc trên bên trái, từ 29/12/2026 kéo đi đâu cũng được và lần sau nằm đúng chỗ đó, một chỗ cho mọi game,
    `AgvnLightHudDrag`): RAM của game (Ren'Py, RPG Maker), RAM trống, pin, nhiệt độ; FPS. Game Ren'Py chỉ hiện FPS lúc
    hình đang chuyển động, vì đứng yên thì nó không vẽ gì. Chạm vào HUD là chạm vào game phía dưới.
  - **Bàn phím ở game HTML:** chữ gõ được gửi vào trang thành phím bấm, cho game đọc phím (plugin nhập tên của MV).
- **Gửi nhật ký khi đang chơi:** "Gửi nhật ký" (menu ⋮ của game, menu Chạy nhẹ, hay mục dưới "Xem log" ở menu bên của
  game Windows) gom luôn phiên đang chạy: log engine và log Wine tới lúc đó, logcat của app (mkxp-z, SDL, Ren'Py,
  game HTML) và log của Ren'Py Chạy nhẹ. Không cần thoát game trước.
- **Save, "Nhập save" và "Xuất save"** (menu ⋮ của game; anh Sơn yêu cầu 06/10/2026, bản 0.1.24): save của game
  Chạy nhẹ nằm đúng chỗ bản PC để, nên hai nút này dùng được như ở game Windows (`AgvnSaveLocations`), và đổi qua lại
  "Chạy bằng Windows" vẫn còn save. Riêng Ren'Py 6/7 thì save Chạy nhẹ nằm ở thư mục của app, xem bên dưới.
  - Ren'Py: `game/saves`. RPG Maker XP/VX/VX Ace: file `Save*.rxdata/.rvdata/.rvdata2` trong thư mục game. RPG Maker
    2000/2003: `Save*.lsd` trong thư mục game, kèm `Save*.dyn` và `Save.lgs` nếu bản vá của game có ghi.
  - Ren'Py 6/7 Chạy nhẹ (`AgvnRenpySaves`): `AGVN-Player/renpy/<thư mục game>/renpy7/game/saves`, hoặc `.../game/saves`
    khi game còn chạy thử trên Ren'Py 8. Bản Windows không đọc được các save này, nên trong file .zip chúng nằm riêng
    (`renpy7/`, `renpy8/`). "Nhập save" chép vào chỗ game đang đọc; file .zip xuất từ bản Windows được chép thêm vào đó.
    Nhập save Chạy nhẹ cho game đang chạy bằng Windows thì app nhắc chọn lại Chạy nhẹ. Thêm bản mới của game cũng mang
    save này theo; bản mới làm bằng Ren'Py 8 nhận nó vào `game/saves`. Game thêm sau một game khác có thư mục cùng tên
    dùng `renpy/<thư mục game>-<8 ký tự>` (`AgvnGameIds`), nên hai game không đè save của nhau.
  - Godot: `AppData/Roaming/Godot/app_userdata/<tên dự án>` (hoặc thư mục riêng dự án chọn) trong container Wine. Tên dự
    án đọc trong `project.binary` của gói game (`AgvnGodotUserDir`), như Godot cho Windows tự đặt.
  - RPG Maker MV/MZ: thư mục `save` cạnh `index.html` (MV bản PC: `www/save`), file `file1.rpgsave`, `global.rpgsave`
    (MZ: `file1.rmmzsave`...). Chạy trong trình duyệt, engine vốn để save trong bộ nhớ trình duyệt, nơi không nút nào
    lấy ra được (bản 0.1.23 trở về trước báo "AGVN chưa nhập/xuất được save cho loại game này"). Giờ `html-compat.js`
    chuyển save qua app (`AgvnHtmlSaves`) thành file, đúng chữ bản PC ghi (UTF-8 như NW.js). Save trong trình duyệt từ
    trước được chép ra file ở lần mở đầu, khi thư mục `save` chưa có file nào. Thư mục đã có save (chép từ PC, hay vừa
    "Nhập save") thì lấy save trong thư mục, bỏ qua save cũ trong trình duyệt.
  - RPG Maker MV/MZ, dữ liệu riêng của plugin (thành tựu, thư viện CG, mở khoá chung mọi ván): nằm ở file bản PC ghi,
    cạnh save, như `mydata.rpgsave` hay `fileMy Plugin Data.rpgsave`. Xem "Dữ liệu riêng của plugin MV/MZ" bên dưới.
  - Game HTML khác (Tyrano, NW.js, Electron) giữ save trong bộ nhớ của trang (localStorage), mất theo khi dữ liệu của app
    bị xóa. Từ 29/12/2026 app chép cả bộ nhớ đó ra `agvn-page-save.json` trong thư mục game (`html-store.js`,
    `AgvnHtmlStore`): 2 giây một lần khi có gì đổi, và ngay khi rời game. Thư mục game không ghi được (thẻ nhớ trên
    Android 9 và 10) thì file nằm ở `AGVN-Player/web/<thư mục game>/`. "Xuất save", "Nhập save", "Khôi phục" và việc thêm
    bản mới dùng file này. Trước khi đọc nó, app tự chép lại từ trang (`AgvnHtmlStoreVisit`), nên game chưa mở lần nào từ
    lúc cập nhật app cũng có save để xuất. Bản mới của game Electron luôn vào thư viện ở chế độ chạy Windows, nơi nó
    không đọc file này: save của bản cũ vẫn được chép sang, và app nhắc chọn Chạy nhẹ để dùng.
    - Trang lấy file khi bộ nhớ của nó trống, hoặc khi "Nhập save" vừa đặt file vào (cạnh đó có `agvn-page-save.take` cho
      tới lần mở sau). Ngoài ra save trong trang là bản đúng, file chỉ ghi theo. File do nơi khác chép vào được giữ lại
      thành `agvn-page-save-<ngày giờ>.json` trước khi ghi đè: muốn dùng nó thì đổi lại tên cũ rồi "Nhập save".
    - Chưa có trong file: IndexedDB (localForage, Construct 3, game Unity hay Godot xuất ra web) và cookie. Trang có
      IndexedDB thì "Xuất save" và "Nhập save" nói ra.
    - Đổi cách chạy thì save đi theo, sau bản 0.1.148 (`AgvnPageSaveMove`, `AgvnWindowsPageSaves`), dù đổi ở "Cách chạy",
      ở "Chạy bằng Windows" trong game hay ở "Tự sửa lỗi". Bên kia chưa có save thì app tự mang sang; đã có save khác thì
      hỏi. File game ghi bằng `fs` trong thư mục game cũng tính là save bản Windows. Game chưa lưu gì ở Chạy nhẹ thì lần mở
      đầu lấy save bản Windows. "Tự sửa lỗi" đổi cách chạy mà chưa mở game ngay thì lần mở sau mới hỏi, mở từ đâu cũng vậy
      (`PreLaunchCheck`). Game Flash thì không: save Ruffle và Windows để riêng (`AgvnRunMode.savesApart`).
      - App chưa lấy đủ save của trang, hoặc máy đầy không ghi được (`AgvnPageSaveSwitch`): hộp hỏi "Thử lại" hay để save lại.
        Bấm Back ở hộp nào cũng là chưa trả lời: game chưa mở, lần mở sau hỏi lại (dấu `agvnPageMove` trong shortcut).
      - Save bị thay được giữ trong thư mục game: localStorage và `.sav` ở `agvn-page-save-<ngày giờ>.json`,
        `agvn-windows-save-<ngày giờ>.json`; file ở thư mục `agvn-light-save-<ngày giờ>/`, `agvn-windows-save-<ngày giờ>/`.
      - Game làm bằng cùng một công cụ có khi trùng tên trong `package.json` nên chung một chỗ lưu trên Windows. Trong thư
        viện có game khác trùng tên thì app không lấy, không ghi vào chỗ đó, và nói ra (`AgvnPageNames`). Ghi sang Windows
        chỉ thêm hoặc đổi khóa của trang, không bao giờ xóa khóa khác. Bản cũ và bản mới của một game (cùng tên, cùng tên
        exe) không tính là trùng (`AgvnGameVersions.otherGames`).
      - Đọc và ghi được: localStorage của NW.js (`AppData/Local/<tên>/User Data/Default`, hoặc `--user-data-dir`) và
        Electron (`AppData/Roaming/<tên>`), dạng LevelDB (`AgvnLevelDb`) hay SQLite của bản cũ (`AgvnOldChromeStore`);
        `.sav` cạnh file .exe của Tyrano có `configSave=file`; file script chính của game Electron ghi ở
        `AppData/Roaming/<tên>` (cần bật phần của bản máy tính, `AgvnHtmlMainPart`); file game ghi bằng `fs`.
      - File `fs` nào có chỗ trên Windows thì `AgvnPagePaths` định: `AppData`, `Documents`... ở thư mục người dùng Windows;
        game đã bung ra `agvn-web` thì cạnh file .exe. Với trang, thư mục người dùng, thư mục của exe và của trang đều là `/`:
        đường nào có thể là hai nơi thì xem Windows đang có thư mục đó ở đâu, không rõ thì để yên và nói ra. File có
        sẵn của game chỉ bị thay khi nằm trong thư mục `sav*` hoặc tên có `sav`; file khác thì để yên và app nói là không mang theo được.
      - Ghi sang Windows chỉ thêm một file `.log` vào LevelDB, không sửa file nào có sẵn. Game phải từng mở bằng Windows
        một lần thì mới có chỗ ghi; chưa thì app nói ra. `.sav` thì không cần.
      - "Nhập save" nhận `.sav` của Tyrano (`<tên>_tyrano_data.sav`, `_sf.sav`...) chép từ máy tính.
      - Save của JoiPlay: file nằm trong thư mục game (`save/`, `.sav`) đọc được như trên. localStorage của JoiPlay nằm
        trong vùng riêng của app đó, Android không cho app khác đọc, nên chưa mang sang được.
      - Test: `AgvnChromeStoreTest`, `AgvnWindowsPageSavesTest`, `AgvnPagePathsTest`. Thử máy: một game NW.js có save ở cả hai cách chạy, trong
        game bấm "Chạy bằng Windows", rồi làm lại bằng "Tự sửa lỗi": lần nào cũng hỏi, "Mang theo" thì Windows có save của
        Chạy nhẹ và save cũ nằm trong thư mục game.
    - Thư mục game chép về từ điện thoại có file này: bỏ nó ra trước khi đóng gói cho khách, không thì máy của khách lấy
      save của người thử.
  - File game HTML tự ghi bằng `fs` của Node (hình một plugin lưu lại, dữ liệu riêng), sau bản 0.1.148 (`AgvnHtmlDisk`,
    `html-disk.js`): nằm trong bộ nhớ của trang như trước, hoặc thành file thật trong `agvn-files/` của thư mục game khi
    người chơi bật ở menu ☰ → "Trang game". File thật không bị giới hạn 5 MB và hiện được bằng `<img>`.
    - Đọc theo thứ tự: `agvn-files/`, bộ nhớ của trang, rồi file của game. File của game không bao giờ bị sửa.
    - Đang tắt sẵn cho mọi game, vì chưa thử trên máy thật. Thử đúng rồi thì đổi `AgvnHtmlChoices.FILES_ADDED` thành
      `true`: game thêm từ đó về sau được bật sẵn. Tắt lại thì file đã có vẫn đọc được. Dòng này chỉ hiện sau khi game đã
      ghi file trong lần chơi đó.
    - "Xuất save", "Nhập save", "Chơi lại từ đầu" và bản mới của game có cả thư mục này (`web-files/` trong file .zip).
    - Test: `AgvnHtmlDiskTest`, `tools/agvn/tests/browser/disk_cases.js`. Thử máy: game có plugin lưu hình, bật, lưu một
      hình, thoát hẳn, mở lại, hình vẫn hiện.
  - Màn "Save của game" (mở từ trang của game, và từ "Cấu hình"; `AgvnGameSaves`, `AgvnSaveScreen`) là chỗ duy nhất cho save
    của một game, dù game chạy cách nào: save đang có, đã có bản sao lưu nào giống nó chưa, công tắc "Tự động sao lưu",
    "Sao lưu ngay", "Nhập save", và mọi bản sao lưu theo ngày giờ. File .zip khác trong thư mục không hiện.
  - "Khôi phục" ở một bản hỏi lại kèm ngày giờ hai bên và giữ save đang có trước khi thay
    (`<game>_truoc-khi-khoi-phuc_<giờ>.zip`, `AgvnSaveRestore`). Bản giữ lại nằm ngay đầu danh sách, nên đổi lại cũng bằng
    nút đó. Save trong file giống hệt save đang có thì app không thay và không giữ thêm bản nào. Bản sao lưu không có gì ở
    chỗ game đọc save (bản của app trước 12/2026 không lấy thư mục game) thì hộp hỏi và kết quả đều nói ra.
  - "Tự động sao lưu" (`AgvnSaveKeeper`) bật sẵn cho mọi game. Lúc game mở, app ghi một dấu trong `files/agvn/saves`. Khi
    thư viện hay Big Picture hiện lại, 3 giây sau, một luồng ưu tiên thấp chép save của các game có dấu, nếu chưa bản sao lưu
    nào giống nó (so cỡ và giờ của file, rồi mã kiểm CRC). Vì vậy game bị văng, bị Android tắt hay app bị vuốt tắt vẫn có bản
    sao. Đang có game chạy thì app không chép. Game mở lại trước khi kịp chép thì app chép song song lúc mở, và chỉ khi save
    không quá 20 MB. Save đổi trong lúc chép thì app bỏ bản đó, lần sau chép lại.
    - Giữ 3 bản `<game>_tu-dong_<giờ>.zip` mới nhất, tổng không quá 200 MB. `auto-latest.zip` của app cũ vẫn để nguyên.
    - Không tự chép: save trên 100 MB, máy còn dưới 500 MB trống, game chưa biết lưu ở đâu. Màn "Save của game" nói lý do.
    - Trước 12/2026 chỉ game chạy bằng Windows có, khi người chơi đã bật và thoát game bằng menu.
  - Thư mục bản sao lưu (`AgvnSaveFolder`) là `AGVN-Player/Saves/<tên game>`; file `.agvn-game` trong đó ghi mã (uuid) của
    game. Hai game trùng tên ở hai môi trường thì game sau dùng thư mục `<tên>-<8 ký tự đầu của mã>`. Bản sao lưu từ trước đó
    hiện ở cả hai, kèm câu "Có thể là save của game khác cùng tên". Thêm lại game đúng tên cũ thì thấy lại các bản cũ.
  - "Xóa save, chơi lại từ đầu" (cuối màn đó, `AgvnSaveReset`): chép save ra `<game>_truoc-khi-xoa_<giờ>.zip`, đọc lại bản
    đó từng byte, đúng hết mới xóa. "Khôi phục" ở bản đó lấy lại được.
    - Chỉ xóa file save ở chỗ chắc chắn là của game (`Location.sure`) và PlayerPrefs của game. Thư mục chỉ có tên gần giống thì
      để nguyên và nói ra; nhật ký, cỡ màn hình và mức hình của Unity cũng để nguyên. Có file không xóa được thì trả lại hết.
    - Ren'Py chạy bằng Windows ghi mỗi save ở hai nơi: thư mục trong `AppData/Roaming/RenPy` có save giống hệt save trong
      `game/saves` cũng bị xóa, nếu không game chơi tiếp bằng save ở đó.
    - RPG Maker MV/MZ: file `browser.agvn-part` trong thư mục save báo rằng thư mục trống là do người chơi muốn, để save cũ
      trong trình duyệt không bị chép ra lại (`AgvnHtmlSaves.any`). Game HTML khác
      thì có `agvn-page-save.take`: lần mở sau trang cũng xóa save của nó.
  - Các file `<game>_truoc-khi-*.zip` app giữ 5 bản mới nhất, và mọi bản trong 7 ngày (`AgvnSaveBackups.tidy`). Bản người
    chơi tự sao lưu và bản `truoc-khi-xoa` app không bao giờ xóa.
  - "Sao lưu ngay" và "Xuất save" ghi cùng một kiểu file .zip (`AgvnSaveSet`): save trong thư mục game (RPG Maker, Wolf,
    KiriKiri, Ren'Py...), save trong thư mục Windows và PlayerPrefs của Unity. Bộ đệm và báo cáo lỗi không lấy
    (`AgvnSaveNoise`). App không chắc game lưu ở đâu thì lấy mọi file game có thể đã ghi trong thư mục Windows, trừ file của
    Windows, bộ đệm, nhật ký và file của game khác, và nói ra điều đó. Bản sao lưu kiểu cũ (đường dẫn tính từ thư mục Windows,
    không có `agvn-save.txt`) vẫn dùng được: "Khôi phục" và "Nhập save" trả file về đúng chỗ của nó (`AgvnSavePutBack`).
  - Thư mục Windows (`AppData`, `Documents`, `Saved Games`) là của chung mọi game cùng container. Một thư mục trong đó
    là của game khi engine nói rõ chỗ (Unity, Unreal, Godot), hoặc khi tên nó đúng là tên game, tên thư mục game hay tên
    file chạy, sau khi bỏ dấu, số phiên bản và chữ nhóm phát hành thêm vào (`AgvnSaveNames`). Tên file chạy mà nhiều
    game có (`Game.exe`, `nw.exe`...) không được tính. Không có thư mục nào chắc chắn thì lấy tạm thư mục tên gần giống
    ("GTA San Andreas User Files"), còn "Sao lưu ngay" thì lấy mọi file game có thể đã ghi cho khỏi sót. Thư mục của game khác
    trong thư viện thì không lấy, cả lúc khôi phục bản sao lưu cả thư mục Windows: khi engine, tên game, tên file chạy của
    game kia nói vậy, hoặc tên thư mục giống game kia hơn (`AgvnSaveOwners`).
  - Khôi phục bản sao lưu cả thư mục Windows thì trả lại mọi file, trừ file của Windows, file tạm, lối tắt của thư viện, và
    những gì "Khôi phục" của bản 0.1.147 trở về trước từng bung nhầm vào đó (`agvn-save.txt`, `game/`, `profile/`,
    `registry/`; `AgvnSaveBackups`).
  - Game của engine app chưa biết chỗ save: chơi xong một lần, cùng lúc với "Tự động sao lưu", `AgvnSaveFind` tìm file game đã ghi
    trong thư mục game và trong thư mục Windows (giờ sửa từ lúc mở game trở đi; không đọc nội dung), bỏ nhật ký, bộ đệm, file chạy
    và file của game khác. Màn "Save của game" hiện các chỗ đó và hỏi chỗ nào là save; người chơi chưa trả lời thì chưa chỗ nào
    được tính. "Chỉ thư mục save" (`AgvnSavePickDir`) để chọn tay một thư mục trong hai nơi đó; thư mục có file của chính
    game (file chạy, script, dữ liệu của engine) hoặc quá 200 MB thì app không nhận. "Xóa save" nêu các file ở chỗ đã chỉ trước khi xóa.
    - Chỗ đã chỉ nằm ở `agvnSavePlaces` trên thẻ game (`AgvnSaveSpots`), ghi kiểu đường dẫn trong file .zip: `game/data/save`,
      hoặc `game/*save#.dat` khi file save nằm lẫn với file game (`#` là số bất kỳ). Từ đó mọi nút save chạy như với engine
      app biết. Chỗ này đi theo khi thêm lại game, thêm bản mới của game và trong file "Sao lưu cả thư viện".
  - "Sao lưu cả thư viện" (Cài đặt, phần save; `AgvnWholeMake`) ghi một file .zip ở chỗ người chơi chọn (`AgvnWholeCopy`): save
    của từng game (cùng kiểu "Xuất save"), bìa và biểu tượng người chơi tự đặt, cài đặt và mọi bộ phím. Không có
    file game, driver, bộ đệm hay nhật ký. Ghi xong app đọc lại file, thiếu thì bỏ. Save của game chưa biết lưu ở đâu
    mà quá 50 MB, và IndexedDB của game HTML, thì không có trong file, app nói tên các game đó.
  - "Khôi phục cả thư viện" (`AgvnWholeBack`, `AgvnWholePut`) tìm game của file trong thư viện và trong các thư mục "Thêm game"
    tìm thấy (`AgvnWholeMatch`): đúng tên thư mục và đúng file chạy thì nhận. Tên thư mục nhiều game cùng có (`Game`), bản khác số
    phiên bản, hoặc có hai nơi giống nhau thì app hỏi. Game chưa có trên máy thì để đó: chép thư mục game sang rồi mở lại file.
    - Save trên máy mới hơn thì giữ, save trong file thành một bản sao lưu của game. Game vừa thêm trên máy khác thì lấy save của file
      (ngày của file trong thư mục game có thể chỉ là ngày chép); save bị thay mà ngày mới hơn thì app nêu tên game và chỗ lấy lại.
    - Bản DXVK, VKD3D, D7VK, FEXCore, Box64 người chơi tự tải không có trong file. Máy chưa có bản đó thì game dùng bản có sẵn, app
      nêu tên bản cần tải lại (`AgvnWholeVersions`).
    - File làm trên máy khác thì bỏ các cài đặt tùy máy: cỡ màn hình, FPS, driver, mức chất lượng (`AgvnWholeGame.PHONE`).
- **Nhận diện:** `GameExeResolver` đã nhận ra engine (`RENPY`, `RPGMAKER`). Cần thêm phần đọc phiên bản:
  - Ren'Py: `renpy/__init__.py` hoặc thư mục `lib/py3-*` / `lib/py2-*`.
  - RPG Maker: RGSS1, 2 hay 3, theo `Game.ini` và `RGSS*.dll`.
  - Game chưa hỗ trợ thì vẫn chạy bằng Windows như cũ.
- **Tiến trình riêng:** engine chạy trong tiến trình riêng (`android:process`). Engine thoát hay văng thì app không
  chết theo.
- **Mỗi đợt:**
  - Làm trên một nhánh riêng, có test đơn vị và checklist thử máy.
  - Chỉ gộp vào bản phát hành sau khi anh Sơn thử xong trên máy thật.
- **Nguồn tải:**
  - Chỉ tải từ trang chính thức, và ghi phiên bản cùng SHA-256 vào `scripts/agvn/pins.txt`.
  - Không chạy mã tải về trên máy dựng khi anh Sơn chưa đồng ý.

## Đợt 0: GPL 3

- **Thay đổi:**
  - `COPYING`: toàn văn GPL 3.
  - Trong app: màn "Giấy phép mã nguồn mở" có toàn văn GPL 3 ở cuối, và câu giới thiệu đổi sang GPL 3.
  - `CLAUDE.md` và [`LICENSES.md`](./LICENSES.md) cập nhật theo.
- **Không đổi gì cho người chơi.** Đi cùng bản phát hành đầu tiên có engine riêng.

## Đợt 1: Ren'Py 8

- **Nguồn:** Ren'Py 8.5.3, phát hành ngày 16/05/2026. SHA-256 khớp `checksums.txt` của renpy.org.
  - `renpy-8.5.3-rapt.zip`: `8a12be34a2f5238d125ff6dd76a56772fd8e44838af864f81bca82c1059b00e6`.
  - `renpy-8.5.3-sdk.tar.bz2`: `eb0a9be7f0fb13632fe25ceade9a8bed5a1b4d6b6e83bd19eeeb29e1a1bb4a45`.
- **Có sẵn trong RAPT:**
  - `librenpython.so` cho arm64, 36 MB: gồm Python 3, phần C của Ren'Py và SDL2.
  - Mã Java: `SDLActivity`, `PythonSDLActivity`.
- **Có sẵn trong SDK:** `renpy/` (engine) và `lib/` (thư viện Python).
- **Đã làm** (nhánh `agvn/p50-renpy8`, chờ anh Sơn thử máy):
  - **Dựng app:** `app/agvn-renpy.gradle` tải RAPT và SDK, kiểm SHA-256 theo `scripts/agvn/pins.txt`, rồi lấy ra:
    - `librenpython.so` và mã Java SDL2, pyjnius đi kèm, giữ nguyên như Ren'Py dựng;
    - `assets/agvn/renpy8.zip`: phần engine (`renpy/` đã dịch sẵn, `lib/python3.12/`) cùng `main.py` của AGVN;
    - giấy phép của Ren'Py, hiện trong màn "Giấy phép mã nguồn mở".

    Máy dựng chỉ chép file ra khỏi gói, không chạy mã tải về.
  - **Trong app:** `AgvnRenpyActivity` chạy game trong tiến trình riêng `:renpy`. Lần đầu mở game Ren'Py, app giải
    nén engine (khoảng 23 MB) vào bộ nhớ trong của app. Các lần sau chỉ giải nén lại khi bản cập nhật app đổi engine.
  - **Nhận diện:** game Ren'Py 8 (có `lib/py3-*` hoặc `lib/python3.*`) được đặt "Chạy nhẹ" khi nhập game. Ren'Py 6, 7
    vẫn chạy bằng Windows. Game đã nhập trước bản này vẫn chạy Windows; nhập lại (Cập nhật) để chuyển.
  - **Game làm bằng Ren'Py 8.6 trở lên** (`AgvnRenpyNewer`, 29/12/2026): Ren'Py 8.5 không đọc được `.rpyc` mà 8.6
    ghi, nên game dừng ngay ở script đầu tiên ("Could not load file …/options.rpyc").
    - App đọc cả số phụ trong `game/script_version.txt`, rồi tìm script đã biên dịch mà thiếu tệp gốc `.rpy`, kể cả
      trong `.rpa`. Có thì game chạy bằng Windows, kèm một câu giải thích lúc thêm game và trong "Cách chạy".
    - Game kèm đủ tệp `.rpy` vẫn Chạy nhẹ: Ren'Py biên dịch lại chúng ở lần mở đầu.
    - Game đã đặt Chạy nhẹ từ trước tự sang Windows ở lần mở tiếp theo, câu giải thích hiện một lần.
    - Bản không có `.exe` vẫn thêm được; hộp "Game chưa mở được" nói lý do.
    - Đã thử trên PC với gói do chính Ren'Py 8.6.2 dựng (có `.rpy`, bỏ `.rpy`, script trong `.rpa`), mở bằng 8.5.3.
    - Khi phần Ren'Py 8.6.2 được bật (mục dưới), các game đó tự về Chạy nhẹ ở lần mở sau. Game của bản mới hơn nữa
      (8.7) vẫn theo cách trên.
  - **Save:** nằm trong `game/saves` của thư mục game, đúng chỗ bản PC và "Chạy bằng Windows" dùng. Đổi cách chạy vẫn
    còn save, và xuất/nhập save ở menu ⋮ dùng được như cũ.
  - **Nhật ký:** `log.txt`, `traceback.txt` ở `AGVN-Player/renpy/<tên thư mục game>/`; logcat thẻ `python`.
  - **Nút Quay lại:** cùng menu với MV/MZ:
    - "Mở menu trong game": phím Esc.
    - "Thoát game": game tự hỏi (app không hỏi thêm) và lưu dữ liệu như khi đóng cửa sổ trên PC.
    - "Chạy bằng Windows": lối tắt nhớ lựa chọn này.
  - **"Chữ và giọng đọc"** trong menu, cho cả Ren'Py 8 và Ren'Py 7 (`AgvnReadingPanel`, `agvn_reading.py`, 29/12/2026).
    Đều là cài đặt có sẵn của Ren'Py, trước đó nằm trong màn tiếng Anh chỉ mở được bằng Shift+A:
    - Cỡ chữ và giãn dòng (50–150%), phông chữ (của game, DejaVu Sans, OpenDyslexic), ngôn ngữ của game, "Trả chữ về
      như cũ". Game đổi ngay bên cạnh bảng. Ren'Py tự nhớ theo từng game.
    - "Đọc thoại bằng giọng máy": app đọc bằng giọng của máy đúng ngôn ngữ của chữ (`AgvnRenpyVoice`,
      `AgvnTextLanguage`). Ren'Py vốn đọc mọi thứ bằng giọng mặc định của máy, nên máy để tiếng Anh đọc chữ Việt bằng
      giọng Anh. Máy chưa có giọng đó thì app báo một lần, chỉ chỗ tải.
    - Giới hạn trên màn cảm ứng: máy đọc câu thoại mỗi lần chạm qua câu mới; nút và lựa chọn trong game không được đọc.
    - "Cài đặt khác (tiếng Anh)" mở màn của chính Ren'Py.
  - **Game mở lần đầu** tự vào bản dịch đúng ngôn ngữ của app, nếu game có (`agvn_language.py`, 29/12/2026). Game đã
    chơi thì giữ ngôn ngữ đang dùng; đổi lại trong "Chữ và giọng đọc".
  - **Game không mở được:** hộp "Game chưa mở được" nói lý do và cách làm tiếp bằng ngôn ngữ của app, câu gốc của
    Ren'Py để nhỏ bên dưới; có nút "Chạy bằng Windows" và "Gửi nhật ký cho AGVN" (`AgvnLightFailure`).
  - **Liên kết web trong game** (Patreon, Discord...): không mở, theo luật 3.
  - **compileSdk:** AGVN giữ 35; mã SDL của Ren'Py 8.5.3 biên dịch được với SDK 35.
  - **APK:** nặng thêm 22,6 MB (556,8 MB so với 534,2 MB của 0.1.5).
- **Thử máy:** cần 3 game Ren'Py 8 khác nhau.
  1. Cài đè bản đang dùng. Nhập 3 game; bảng xem trước, phần "Chi tiết", ghi "Cách chạy: Chạy nhẹ".
  2. Mỗi game:
     - mở game (lần đầu chờ app chuẩn bị Ren'Py);
     - chơi 10 phút, lưu, tải lại;
     - thử nút Quay lại với cả ba mục, rồi "Thoát game".
  3. Lưu khi "Chạy nhẹ", rồi "Chạy bằng Windows": vẫn thấy save đó.
  4. Bấm Home rồi quay lại game: game chạy tiếp, có tiếng.
  5. So RAM và nhiệt với khi chạy bằng Windows: `adb shell dumpsys meminfo com.agvn.player:renpy`.
  6. Game Ren'Py 7 vẫn chạy bằng Windows.
  7. Hồi quy: game MV/MZ "Chạy nhẹ" và game Windows vẫn chạy như cũ.
  8. Màn "Giấy phép mã nguồn mở" có phần Ren'Py.
  9. Một game dựng bằng Ren'Py 8.6.2, bỏ tệp `.rpy` (`build.classify('game/**.rpy', None)`):
     - bảng xem trước, phần "Chi tiết", có câu "Game được làm bằng bản công cụ mới mà Chạy nhẹ chưa hỗ trợ, nên app chạy game bằng
       Windows"; bấm Chơi thì vào Windows và lên được menu; "Cách chạy" ghi cùng câu đó;
     - cũng game đó nhưng kèm đủ tệp `.rpy`: "Cách chạy: Chạy nhẹ", lên được menu.
  10. Một game có bản dịch tiếng Việt (`game/tl/vietnamese`) mà máy chưa mở lần nào, app để tiếng Việt: game hiện tiếng
      Việt ngay. Đang ở một câu thoại, nút Quay lại → "Chữ và giọng đọc":
     - bấm + ở "Cỡ chữ" ba lần: chữ trong game to lên ngay, bảng vẫn mở; "Phông chữ" đổi phông, dấu tiếng Việt đủ;
     - bật "Đọc thoại bằng giọng máy", đóng bảng, chạm qua vài câu: máy đọc từng câu bằng giọng Việt. Máy chưa có giọng
       Việt: có dòng báo, "Chọn giọng đọc của máy" mở màn giọng nói của Android;
     - "Ngôn ngữ của game" → "gốc của game": chữ đổi về bản gốc, giọng đọc đổi theo;
     - "Cài đặt khác (tiếng Anh)": màn của Ren'Py mở ra, đóng được bằng nút "Return" của nó;
     - thoát game rồi mở lại: cỡ chữ, phông, ngôn ngữ, giọng đọc còn nguyên. "Trả chữ về như cũ": chữ như bản gốc.
  11. Một game đã chơi từ trước bằng tiếng Anh, có bản dịch tiếng Việt: mở lên vẫn là tiếng Anh.

### Ren'Py 8.6.2, phần tải khi cần (29/12/2026, chưa bật)

Mã đã xong và nằm sẵn trong app, nhưng chưa chạy tới lúc nào phần tải chưa lên Releases: khi đó mọi game chạy như trước.

- **Game nào** (`AgvnRenpy86`, `AgvnRenpy86Gate`), theo `game/script_version.txt`:
  - Dưới 8.6: vẫn Ren'Py 8.5.3 trong APK, không hỏi gì.
  - Từ 8.6: Ren'Py 8.6.2. Lần đầu app hỏi tải khoảng 26 MB, giải nén ra khoảng 60 MB, như Proton 11.
  - Từ 8.6 mà kèm đủ `.rpy`, lần chơi gần nhất trên 8.5.3 không lỗi: ở lại 8.5.3, không hỏi tải.
  - "Để sau", tải hỏng hoặc máy không có OpenGL ES 3.0 (Ren'Py 8.6 bắt buộc): như khi chưa có phần này, tức là 8.5.3
    nếu đọc được, không thì Windows. App nhớ Windows cho game đó và nói chỗ quay lại ("Cách chạy").
  - "Để sau" ở game mà 8.5.3 cũng chạy được (có đủ `.rpy`, nhưng lần chơi trước có lỗi): app nhớ câu trả lời, không hỏi
    lại mỗi lần mở. Chỉ hỏi lại khi app hoặc game lên bản mới, hoặc sau khi chọn lại "Chạy nhẹ" ở "Cách chạy".
- **Phần tải `renpy-8.6.2-arm64.zip`** (`app/agvn-renpy86.gradle`, task `packRenpy86`): `librenpython.so` trong RAPT
  8.6.2, engine và `lib/python3.12/` trong SDK, `LICENSE.txt`. `main.py` và `agvn_*.py` không nằm trong đó: app lấy từ
  `renpy8.zip` của APK, nên bản cập nhật app sửa chúng cho cả hai Ren'Py.
- **SDL 3:** Ren'Py 8.6 dùng SDL 3, mã Java trùng tên với SDL 2 (`org.libsdl.app`) mà các engine khác của app đang
  dùng. Hai bộ không nằm chung một APK được, nên bộ của SDL 3 đổi sang gói `org.libsd3.app`. Tên mới dài bằng tên cũ:
  `packRenpy86` ghi thẳng nó vào năm chỗ `librenpython.so` tìm lớp Java. Mã Python của Ren'Py gọi các lớp đó theo tên
  cũ, `agvn_sdl3.py` đổi hộ.
  - `AgvnRenpyActivity`, `AgvnRenpyHost`, `PythonSDLActivity` cho SDL 3 được viết ra lúc dựng từ chính ba tệp đang
    dùng, nên chỉ phải giữ một bản. Chúng và phần khai báo màn chơi (`app/src/renpy86`) chỉ vào APK khi phần tải đã bật.
- **Những chỗ app gắn vào Ren'Py**, đã đối chiếu với mã 8.6.2:
  - `.rpyc` (`agvn_rpyc.py`): 8.6.2 dùng dấu `_2026-08-05`, và nhận cả `.rpyc` của 8.5.3 trở về trước.
  - Giọng đọc (`agvn_reading.py`): 8.6 đưa thêm tốc độ đọc và hỏi máy đã đọc xong chưa.
  - Live2D: 8.6 báo thiếu thư viện bằng lỗi thay vì trả về False; câu giải thích của app vẫn hiện.
- **Đã thử trên PC** (bản Windows trong SDK, `scripts/agvn/renpy/test-main-sdk.py`), trên cả 8.5.3 và 8.6.2: `main.py`
  chạy hết mã init với game thường, toàn màn hình, Live2D và đọc thoại; script do 8.3.4 và 8.5.3 biên dịch (có và không
  có `.rpy`) chạy trên 8.6.2; save của hai bản đó mở được. Phần Android chưa chạy lần nào.
- **Các bước bật** (anh Sơn):
  1. `.\gradlew :app:packRenpy86`: tải RAPT và SDK 8.6.2 từ renpy.org, kiểm theo `pins.txt`, làm ra
     `app\agvn-downloads\renpy-8.6.2-arm64.zip`, in ra dung lượng và SHA-256.
  2. `gh release upload thanh-phan-1 app\agvn-downloads\renpy-8.6.2-arm64.zip --repo son242537-gif/agvn-player`
  3. Chép hai dòng vừa in vào `scripts/agvn/pins.txt` và `AgvnParts.RENPY86`. `AgvnRenpy86Test` so hai chỗ.
  4. Dựng bản thử, thử máy theo mục dưới. Script phát hành dừng nếu `thanh-phan-1` chưa có tệp.
- **Thử máy:**
  1. Game dựng bằng Ren'Py 8.6.2, bỏ `.rpy`: "Cách chạy: Chạy nhẹ"; bấm Chơi, app hỏi tải "Ren'Py 8.6.2". Bấm "Tải":
     tải, chuẩn bị, vào game. Mở lại: không hỏi nữa. `log.txt` ghi `Ren'Py 8.6.2`.
  2. Trong game đó: có tiếng và nhạc, bàn phím hiện khi nhập tên, "Chữ và giọng đọc", nút Quay lại, thoát và chơi tiếp
     bằng save, "Chạy bằng Windows" thấy save đó.
  3. Cũng game đó, cài mới, bấm "Để sau": vào Windows, có dòng chỉ "Cách chạy"; mở lại không hỏi; đổi về "Chạy nhẹ" thì
     hỏi tải lại.
  4. Game 8.6.2 kèm đủ `.rpy` đã chơi được trên 8.5.3 ở bản app trước: mở lên không hỏi gì, `log.txt` vẫn ghi 8.5.3.
  5. Game 8.3 và 8.5 có save cũ: mở như trước, `log.txt` ghi 8.5.3.
  6. Game 8.6.2 kèm đủ `.rpy`, máy chưa có phần tải: bấm "Để sau", game vào bằng 8.5.3. Mở lại: không hỏi nữa, kể cả khi
     lần trước có lỗi đã bấm bỏ qua ("Ignore").

  Nhật ký khi lỗi: `adb logcat -s python AGVN SDL`.

## Đợt 2: Ren'Py 7

- **Nguồn:** Ren'Py 7.8.7, phát hành cùng ngày với 8.3.7 (17/03/2025).
  - `renpy-7.8.7-rapt.zip`: `b212bba59594d976afaee4f30eb9ee2d0170bf030d240b0e165d8b422b722a3a`.
  - `renpy-7.8.7-sdk.tar.bz2`: `65466068af7c181a143f13d84b0ddf7a6aa58dd8d26e7ccd97cdcadecabcae5a`.
- **Vấn đề:** hai bản Ren'Py dùng chung tên lớp Java (`org.libsdl.app.SDLActivity`,
  `org.renpy.android.PythonSDLActivity`), nhưng mã có thể khác nhau, mà một APK chỉ chứa được một bản. Hai hướng giải:
  - dùng cặp 8.3.7 + 7.8.7, cùng mã Java (`renpy-8.3.7-rapt.zip`:
    `ea3a96dc59a276464fcec30eb5371e12178be563348b1e318a5f236c3511ef9f`);
  - hoặc kiểm tra xem mã Java của 8.5.3 có chạy được với thư viện của 7.8.7 không.

  Quyết định ở đầu đợt 2.
- **Thử máy:** 3 game Ren'Py 6 hoặc 7.
- **Trong lúc chờ (bản 0.1.87):** game Ren'Py 6/7 chạy thử được trên chính Ren'Py 8.5.3 của app, không thêm gì vào
  APK. Xem "Ren'Py 7 chạy thử trên Ren'Py 8" ở cuối tệp. Đợt 2 vẫn cần cho game mà cách thử này không chạy được.
- **Đã làm ngày 02/12/2026** (nhánh `agvn/p97-renpy7`, chưa thử máy): chọn hướng thứ hai, giữ Ren'Py 8.5.3.
  - **Đã so hai bản:** mã Java của RAPT 7.8.7 và 8.5.3 giống nhau, trừ một hàm mở trình soạn thảo có thêm ở 8.5.3 và
    một dòng ghi nhật ký. Các lớp SDL giống từng byte. `librenpython.so` của 7.8.7 (Python 2.7.18) có đúng 43 hàm JNI
    như của 8.5.3, và cần cùng các thư viện hệ thống. Nên không phải sao chép RAPT dưới tên gói khác như GVNVH.
  - **Bản dựng** (`app/agvn-renpy7.gradle`): tải RAPT và SDK 7.8.7 từ renpy.org, kiểm theo `pins.txt`
    (`renpy7_rapt_sha256`, `renpy7_sdk_sha256`), rồi làm ra:
    - `librenpython7.so`: tệp `librenpython.so` của RAPT 7.8.7, chỉ đổi tên tệp (25 MB);
    - `renpy7.zip`: `main.py`, `agvn7.py` và `agvn_live2d.py` của app, `agvn_mobile.py`, `agvn_reading.py`,
      `agvn_language.py` và `agvn_volume.py` (dùng chung với Ren'Py 8), `renpy.py`, `renpy/` (bản `.pyo` và `common/`)
      và `lib/python2.7/`: 1048 tệp, 13 MB;
    - `renpy7-license.txt`, hiện ở màn giấy phép.
    APK lớn thêm khoảng 16 MB.
  - **Trong app:** `AgvnRenpy7Activity` (lớp con của `AgvnRenpyActivity`) chạy trong tiến trình riêng `:renpy7`, nạp
    `librenpython7.so` và engine ở `files/renpy7`. Bộ phím, menu, HUD, nhật ký, "Thoát game", "Toàn màn hình" dùng
    chung mã với Ren'Py 8.
  - **Game nào chạy bằng Ren'Py 7** (`AgvnRenpy7.wanted`): game Python 2 mà runner là "Chạy nhẹ" (người chơi chọn
    trong "Tự sửa lỗi", hoặc hồ sơ ghi `"runner": "renpy"`), như điều kiện của cách chạy thử trước đây. Game Ren'Py 6/7
    mặc định vẫn chạy bằng Windows.
    - **Công tắc cho game mới** (29/12/2026): `AgvnRenpy7Default.ON`, một chỗ duy nhất, đang **tắt**. Bật thì game
      Ren'Py 6/7 **mới thêm** tự vào "Chạy nhẹ" khi qua hết các phép kiểm (`AgvnRenpy7Default.fits`):
      `game/script_version.txt` ghi 6.x đến 7.8; `.rpa` và `.rpyc` đúng dạng Ren'Py ghi ra (game sửa engine thì có
      dạng riêng); không có mô hình Live2D (`.moc3`), không có `.dll` / `.pyd` trong `game/`, không có
      `game/python-packages/`. Không qua thì vào Windows như cũ. Game đã có trong thư viện không bị đổi, bật hay tắt.
      Trước khi bật: chơi thử khoảng 8 game bằng "Cách chạy" → "Chạy nhẹ" (các bước ở "Thử máy" dưới đây).
    - "Cập nhật" một game đang ở "Chạy nhẹ" nhờ người chơi chọn (Ren'Py 6/7, KiriKiri, Electron) thì giữ "Chạy nhẹ"
      (`AgvnRunMode.atImport`, 29/12/2026). Trước đó game về Windows, và với Ren'Py 6/7 thì mất dấu save mới.
    - Game **đã chơi bằng cách chạy thử trên Ren'Py 8 và có save ở đó** thì giữ nguyên cách chạy thử: save đó do
      Ren'Py 8 ghi, Ren'Py 7 không đọc được.
    - Trên Ren'Py 7 thật, từ 0.1.146 save nằm riêng trong `AGVN-Player/renpy/<thư mục game>/renpy7/game/saves`
      (`AgvnRenpy7.home`), lần đầu chép từ `game/saves` của game. Câu cũ ở đây ("bản Windows đọc được và ngược lại")
      **sai một chiều**: save của bản Windows (ví dụ 7.4.11) thì 7.8.7 nạp được, nhưng save do 7.8.7 ghi làm bản
      Windows văng khi nạp (`ImportError: No module named revertable`, đo trên PC 18/12/2026).
  - **Tệp khởi động** (`app/src/main/renpy7/`): viết bằng phần chung của Python 2.7 và Python 3, để test chạy được trên
    máy dựng (`tools/agvn/tests/test_renpy7_start.py`, kèm phép soát không có cú pháp chỉ Python 3 mới có). Chờ app trở
    lại trước màn hình và xả đệm ảnh khi RAM thấp: dùng lại `agvn_mobile.py`, vì Ren'Py 7.8.7 có đúng hai chỗ đó.
    `.rpyc` của game Ren'Py 6.99–7.x được dùng luôn, vì 7.8.7 tính mã băm theo cách cũ.
  - **Live2D và âm lượng** (29/12/2026), như Ren'Py 8 đã có:
    - `agvn_live2d.py`: `live2dmodel.load()` của 7.8.7 cũng báo True từ lần gọi thứ hai dù không có thư viện. Game hỏi
      `has_live2d()` rồi dựng mô hình, hoặc dựng hai mô hình, thì văng ngay không có `traceback.txt` (chạy đúng như vậy
      trên bản PC của 7.8.7). Giờ `has_live2d()` là False, và mô hình bị từ chối bằng câu của app.
    - `agvn_volume.py`: `log.txt` ghi mức âm lượng ở mỗi lần mở, và "Đặt lại âm lượng của game" dùng được.
    - Hai tệp gắn vào module của Ren'Py đúng lúc Ren'Py nạp (`agvn7.WhenImported`), trước khi Ren'Py sao lưu các module.
    - Kiểm trên PC: `python3 scripts/agvn/renpy/test-agvn7-sdk.py <thư mục SDK 7.8.7>`.
  - **Điều chưa biết, phải thử máy:**
    - Thư viện 7.8.7 dựng bằng NDK r25c, căn trang 4 KB. Máy Android chạy trang 16 KB có thể không nạp được.
    - Hai thư viện Ren'Py nằm trong hai tiến trình riêng; em chưa chạy được trên máy nào.
  - **Thử máy:**
    1. Một game Ren'Py 6 hoặc 7 (thư mục `lib` có `py2-…`, `windows-i686`…), đặt chạy bằng "Chạy nhẹ" như cách chạy
       thử trước đây (lựa chọn trong "Tự sửa lỗi", hoặc hồ sơ ghi `"runner": "renpy"`). Game vào màn tiêu đề. `AGVN-Player/renpy/<tên game>/log.txt` ghi `Ren'Py 7.8.7` và `Python 2.7.18`.
    2. Lưu game, thoát bằng menu ☰ → "Thoát game". Tệp save nằm trong `AGVN-Player/renpy/<thư mục game>/renpy7/game/saves`.
       Mở lại: nạp được save.
    3. "Xuất save", xóa thư mục `renpy7` đó, "Nhập save" file .zip vừa xuất, mở lại game: ô save còn đủ.
    4. Một game Ren'Py 7 trước đây đã chạy thử trên Ren'Py 8 và có save: vẫn mở như cũ, save còn, `log.txt` ghi
       `Ren'Py 8.5.3`.
    5. Trong lúc game nạp, chuyển sang app khác 20 giây rồi quay lại: game vẫn vào.
    6. Bật "Toàn màn hình cho mọi game": hình phủ kín màn. Bộ phím ảo và phím Back mở menu như game Ren'Py 8.
    7. Một game Ren'Py 8: mở như cũ.
    8. Màn "Giấy phép mã nguồn mở": cuối trang có thêm "Ren'Py 7.8.7 (Python 2.7)".
    9. "Chữ và giọng đọc" như bước 10 của đợt 1.
    10. Kéo nhạc trong game về 0, "Thoát game". "Tự sửa lỗi" → "Không có tiếng…" → "Đặt lại âm lượng của game", mở lại:
        có nhạc. `log.txt` có dòng `AGVN: sound levels kept by the game: …` ở mỗi lần mở.
    11. Một game Ren'Py 7 có Live2D: không văng, hiện câu "Game cần Live2D…", bấm "Chạy bằng Windows" thì vào được.
    12. Game đang đặt "Chạy nhẹ", vào "Thêm game" bấm "Cập nhật" đúng thư mục đó: bảng xem trước ghi "Cách chạy: Chạy
        nhẹ", mở lại vẫn là Chạy nhẹ, save còn.

## Đợt 3: RPG Maker XP/VX/VX Ace (mkxp-z)

Anh Sơn chốt ngày 02/10/2026:
- làm đợt 3 ngay sau Ren'Py 8, trước Ren'Py 7;
- cho dựng mkxp-z trên máy cloud;
- game thiếu RTP: app tự tìm RTP, thiếu thì báo bằng tiếng Việt.

- **Nguồn:** mkxp-z 2.4.2 (commit `095b9cc3`), cùng Ruby 3.1.3, SDL2 2.28.1, OpenAL Soft, FluidSynth, PhysFS, FreeType,
  SDL_image/sound/ttf và các thư viện khác do mkxp-z ghim. Cách lấy nguồn, 5 bản vá và cách kiểm chứng ở
  [`scripts/agvn/mkxp-z/README.md`](../../scripts/agvn/mkxp-z/README.md).
- **Giấy phép:** mkxp-z dựng kèm shader GPLv3, nên là GPL-3.0-or-later, hợp với app (đợt 0). Giấy phép đủ của mkxp-z và
  mọi thư viện trong `libmkxp-z.so` nằm ở cuối màn "Giấy phép mã nguồn mở".
- **Đã làm** (nhánh `claude/great-goodall-qjemo1`, xếp trên chuỗi Ren'Py, chờ anh Sơn thử máy):
  - **Dựng:** `scripts/agvn/mkxp-z/build-mkxp-z.sh` ra `app/src/main/jniLibs/arm64-v8a/libmkxp-z.so`. Thư viện chỉ cần
    thư viện có sẵn của Android. SHA-256 ghi ở `mkxpz_so_sha256` trong `scripts/agvn/pins.txt`, bản dựng của app kiểm
    lại.
  - **Trong app:** `AgvnRgssActivity` chạy game trong tiến trình riêng `:rgss`. Lớp Java của SDL 2.28.1 do
    `app/agvn-rgss.gradle` lấy từ gói phát hành của SDL, đổi sang gói `com.winlator.cmod.agvn.sdl` để không đụng SDL
    của Ren'Py.
  - **Nhận diện:** game có `Game.ini` (hoặc `<tên exe>.ini`) với `RGSS1/2/3*.dll`, file `.rgssad/.rgss2a/.rgss3a` hay
    `Data/*.rxdata/.rvdata/.rvdata2` được đặt "Chạy nhẹ" khi nhập. RPG Maker 2000/2003 và MV/MZ không đổi. Game đã nhập
    trước bản này vẫn chạy Windows; nhập lại (Cập nhật) để chuyển.
  - **Bản cho điện thoại (không có `.exe`, kiểu gói JoiPlay):** quét tự động và "Chọn thư mục khác" đều nhận được game
    RPG Maker XP/VX/VX Ace, MV/MZ, Tyrano và Ren'Py 8 không có `.exe`. Trong "Chọn thư mục khác", chạm vào
    `index.html`, `Game.ini` hoặc file `.rgss*a` để thêm đúng game đó; trang lẻ, `.pck` và `.xp3` không kèm `.exe` cũng
    thêm được (`AgvnFileGame`, xem [`tu-sua-loi.md`](./tu-sua-loi.md)). Những game này chỉ chạy bằng Chạy nhẹ, nên menu
    và hộp thoại lỗi không có mục "Chạy bằng Windows".
  - **Quét sâu hơn:** gốc bộ nhớ quét 3 tầng (`RPG/Việt hoá/Game`), AGVN, Download, Games và thư mục tự chọn 4 tầng.
  - **Máy yếu và trung bình:** bật bỏ khung hình (`frameSkip`): khi máy chậm hơn trọn một khung hình, mkxp-z bỏ vẽ khung
    đó để game giữ đúng tốc độ thay vì chạy chậm lại; máy kịp thì không có tác dụng.
  - **Save:** nằm trong thư mục game như trên PC và khi "Chạy bằng Windows", nên đổi cách chạy vẫn còn save.
  - **RTP:** tìm theo thứ tự `AGVN-Player/RTP/<tên>` rồi RTP đã cài trong Wine của game. Không đóng RTP vào app.
    Từ 02/12/2026 app tải được ba gói RTP mặc định từ trang của hãng khi người chơi đồng ý
    ([`tai-rtp-rpg-maker.md`](./tai-rtp-rpg-maker.md)).
  - **Phím ảo:** D-pad và các nút OK, Hủy, Chạy, Menu (Esc), đặt đúng chỗ như bố cục RPG khi chạy Windows. OK gửi Enter, vì
    trong XP phím Z là nút chạy nhanh. Ẩn/hiện được trong menu nút Quay lại. Tay cầm và bàn phím thật cũng dùng được.
  - **Chạm vào hình** (29/12/2026): ngón tay đầu tiên trên hình là chuột trái của game, cho game có script chuột
    (`AgvnTouchMouse`, `AgvnRgssSurface`). mkxp-z bỏ qua chuột mà SDL dựng từ cú chạm, nên trước đó chạm vào hình
    không có tác dụng (báo cáo 05/12/2026). Cú chạm nhanh vẫn giữ nút 0,1 giây để game kịp thấy, ngón thứ hai không
    làm chuột nhảy chỗ, không phím nào được bấm kèm. Game không có script chuột thì không đổi gì.
  - **Game tự đặt cỡ hình** (`Graphics.resize_screen`, `agvn_screen.rb`, 29/12/2026): mkxp-z tính lại khung hình và
    tỉ lệ chuột theo cỡ mới. Cửa sổ trên điện thoại không đổi cỡ theo game, nên trước đó khung hình vẫn theo 544x416:
    hình hẹp và chạm lệch chỗ, trừ khi mở app lúc máy đang đứng rồi mới xoay ngang.
  - **Kiểu phóng to hình** (menu của nút Quay lại, `AgvnRgssScaling`, `agvn_scaling.rb`, 29/12/2026): mỗi game chọn một
    kiểu, hình đổi ngay lúc đang chơi và giữ cho các lần sau. Chưa chọn thì vẫn là Mềm như trước; app không tự đổi.
    Các bộ lọc có sẵn trong cả ba `libmkxp-z*.so`, và mkxp-z biên dịch chúng mỗi lần mở game, nên không phải dựng lại
    thư viện. Các bộ chạy khác chưa có ô chọn này.

    | Kiểu | `smoothScaling` | Số điểm của hình gốc đọc cho một điểm trên màn | Độ nét đo được |
    |---|---|---|---|
    | Mềm (mặc định) | 1, bilinear | 4 | 6,1 |
    | Nét | 2, bicubic | 16 | 6,6 |
    | Nét hơn | 3, Lanczos | 36 | 6,8 |
    | Viền trơn | 4, xBRZ | 14 đến 30 | 9,8 |
    | Ô vuông | 0, nearest | 1 | 10,6 |

    - Độ nét là chênh lệch độ sáng giữa hai điểm cạnh nhau (RMS), đo trên PC bằng chính các shader trong
      `libmkxp-z.so`: một cảnh có chữ và hình vẽ, 544x416 phóng lên 1412x1079. Cùng cảnh đó vẽ thẳng ở cỡ lớn là 10,7.
    - Đọc càng nhiều điểm càng tốn GPU. Thời gian mỗi khung trên điện thoại chưa đo.
  - **Script hỏi thư mục của Windows** (`ENV['APPDATA']`, `ENV['CommonProgramFiles']`…, `agvn_env.rb`, 29/12/2026):
    app cho sẵn các biến đó, trỏ vào ổ C Wine của game, đúng chỗ khi "Chạy bằng Windows". Trước đó các biến này
    trống, và một game XP dừng ngay lúc mở vì script âm thanh ghép chúng với tên thư mục (POCO, 16/12/2026).
    - Dữ liệu script để trong `AppData` dùng chung cho hai cách chạy, trừ script viết đường dẫn bằng `\`: trên Android
      đó là một phần của tên tệp, nên game vẫn đọc lại được nhưng bản Windows không thấy.
    - Script tự xoay xở khi thiếu biến (để dữ liệu trong thư mục game) thì từ bản này để ở `AppData` như trên PC.
    - `ENV['USERNAME']` là `xuser`, `ENV['COMPUTERNAME']` là `LOCALHOST`, như Wine đặt.
  - **DLL xử lý ảnh** (`agvn_images.rb`, `agvn_images_tktk.rb`, `agvn_images_trgssx.rb`, 29/12/2026): nhiều script mang
    theo `tktk_bitmap`, `bado_bmp` hay `TRGSSX` để cắt mảng, làm mờ, ghép, xoay, vẽ đa giác. Điện thoại không nạp được DLL
    Windows, trước đó hàm nào cũng trả 0 nên hình không đổi. Nay app làm thay bằng Ruby, cho cả ba bản Ruby.
    - Việc nào mkxp-z làm được trên GPU thì để GPU làm (ghép thường, kéo giãn, nghiêng, làm mờ). Việc tính từng điểm ảnh
      thì chậm: đo trên PC (Ruby 1.9.2, hình 640x480) đảo màu 0,04 giây, `ClipMask` 0,15, `Mosaic` 0,2, ghép cộng màu
      0,55. Điện thoại chậm hơn, chưa đo.
    - Script gọi ở mọi khung hình thì game sẽ giật. Hàm nào ăn hơn nửa thời gian trong khi game vẫn vẽ thì app thôi làm từ
      đó tới lúc thoát, game chạy như trước; `tim-tep.txt` có dòng `(RuntimeError: too slow at every frame, left alone)`.
    - Chưa có: hàm vẽ và đo chữ, `ClipBlt` của TRGSSX; `GetAddress`, `ChangeSize` của tktk_bitmap; Mode7 và KGL2 (nền
      nghiêng, ánh sáng). Script tự xoay xở khi thiếu TRGSSX (`rescue`) thì vẫn dùng cách của nó, vì cách đó có cả chữ.
  - **Nút Quay lại:** cùng menu với Ren'Py: mở menu game (nút B), ẩn/hiện phím ảo, thoát game, "Chạy bằng Windows".
  - **Game dừng vì lỗi:** app hiện lỗi gốc của game, gợi ý "Chạy bằng Windows". Nếu lỗi là thiếu file và máy chưa có RTP
    game cần, app chỉ chỗ chép RTP.
  - **Chữ và nhạc:** font dự phòng WenQuanYi Micro Hei đủ tiếng Việt và tiếng Nhật; nhạc MIDI qua FluidSynth với sound
    font có sẵn trong app. Nạp sẵn 3 script của mkxp-z cho tương thích (hàm Ruby cũ, Win32API), và các script của AGVN
    cho Win32API (tên DLL, đo màn hình, đọc `.ini`, bản 0.1.77; DLL dự phòng, `DL`, phím, bản 0.1.78) và cho file văn
    bản (`\r\n` như Windows, bản 0.1.78).
  - **Nhật ký:** `adb logcat -s mkxp SDL AGVN`. Game dừng vì lỗi thì lỗi gốc và bản tóm tắt (RGSS mấy, RTP tìm được
    hay thiếu) được lưu vào `AGVN-Player/logs/<tên game>/<giờ>/`, nên "Gửi nhật ký" ở menu ⋮ của game có cả lỗi này.
  - **Ảnh bìa và icon lấy từ chính game:** `.exe` của game Ren'Py và RPG Maker thường mang icon mặc định của engine, nên
    thư viện, danh sách "Thêm game" và lối tắt màn hình chính dùng ảnh của game:
    - Ren'Py: ảnh nền menu chính (`gui/main_menu`, rồi ảnh có tên kiểu `title`, `menu_bg`, rồi `presplash`), cả khi nằm
      trong gói `game/*.rpa`. Ảnh nền một màu (mặc định của Ren'Py) bị bỏ qua. Icon là `gui/window_icon` nếu nhà làm game
      tự vẽ; icon mặc định của Ren'Py (250x250) bị bỏ qua.
    - RPG Maker MV/MZ: ảnh tiêu đề `data/System.json` chỉ định trong `img/titles1`. Ảnh mã hoá (`.rpgmvp`, `.png_`) đọc
      được mà không cần khoá.
    - RPG Maker XP/VX/VX Ace: ảnh tiêu đề (`Graphics/Titles`, `Graphics/System/Title`, `Graphics/Titles1`), cả khi nằm
      trong gói `.rgssad/.rgss2a/.rgss3a`. Ảnh `Data/System` chỉ định được ưu tiên.
    - Icon của những game này là ô vuông giữa ảnh đó. Không có ảnh nào thì ảnh bìa vẽ chữ cái đầu của tên game, không vẽ
      icon mặc định của RPG Maker. Game đã nhập từ trước tự đổi ảnh bìa và icon một lần sau khi cập nhật app.
- **Thử máy:** cần một game XP, một game VX, một game VX Ace (tốt nhất một game dùng nhạc MIDI và một game cần RTP).
  1. Cài đè bản đang dùng. Nhập 3 game; bảng xem trước, phần "Chi tiết", ghi "Cách chạy: Chạy nhẹ".
  2. Mỗi game:
     - mở game, nghe nhạc nền và tiếng động;
     - đi bằng D-pad, giữ "Chạy", mở menu bằng "Hủy"/"Menu (Esc)", xác nhận bằng "OK";
     - chơi 10 phút, lưu, thoát, mở lại, tải save.
  3. Nút Quay lại: thử cả bốn mục.
  4. Lưu khi "Chạy nhẹ", rồi "Chạy bằng Windows": vẫn thấy save đó.
  5. Game cần RTP mà máy chưa có: app báo cách chép RTP. Chép RTP vào `AGVN-Player/RTP/<tên>`, mở lại: game chạy.
     Với RTP mặc định của XP, VX, VX Ace thì có nút "Tải RTP" (các bước thử ở `tai-rtp-rpg-maker.md`).
  6. Bấm Home rồi quay lại game: game chạy tiếp, có tiếng.
  7. So RAM và nhiệt với khi chạy bằng Windows: `adb shell dumpsys meminfo com.agvn.player:rgss`.
  8. Hồi quy: game RPG Maker 2000/2003, MV/MZ "Chạy nhẹ", Ren'Py 8 và game Windows vẫn chạy như cũ.
  9. Màn "Giấy phép mã nguồn mở" có phần mkxp-z.
  10. Thư viện và "Thêm game": game Ren'Py và RPG Maker (cả game đã nhập trước khi cập nhật) có ảnh bìa và icon là màn
      tiêu đề hoặc menu của game, không phải icon Ren'Py hay RPG Maker. Thử thêm một game Ren'Py đóng gói `.rpa` và một
      game MV có ảnh mã hoá.
  11. Bộ công cụ, ở một game Ren'Py, một game RPG Maker XP/VX/VX Ace và một game MV:
      - phím ảo hiện đúng chỗ như khi chạy Windows và bấm được; Tua (giữ, hoặc chạm một lần rồi chạm lại để dừng) tua
        chữ, Lịch sử lùi lại ở Ren'Py;
      - Ren'Py: "Lưu" rồi đọc tiếp vài câu, "Tải" hỏi rồi về đúng chỗ đã lưu; "Tự chạy" sáng và game tự sang câu, chạm vào
        game thì tắt; ⇄ đưa cả cột sang trái, mở lại game vẫn ở bên trái. Game MV: 🗂 → "AGVN · Visual novel" rồi thử ba
        phím đó;
      - ⌨ mở bàn phím, gõ tên được; 👁 ẩn phím, mở lại game vẫn ẩn;
      - ✎: kéo phím, － ＋, "Xong"; mở lại game thấy đúng vị trí mới;
      - góc trên bên trái không còn cây viết ✎ (sửa phím bằng ✎ của thanh trên cùng); HUD nằm ở góc đó;
      - ✎ "+ Nút" chọn phím A, "Phím…" đổi "Chạy" sang phím khác, "Xóa" một phím, "Xong": các phím mới bấm được
        trong game, mở lại game vẫn còn; game khác cùng loại vẫn giữ bộ phím của nó; "Mặc định" trả về như cũ;
      - game RPG Maker XP: phím OK vẫn xác nhận; thêm phím Z thì Z không phải Enter; bàn phím vẽ sẵn không có cột chuột;
      - nút Quay lại mở menu bên trái; thử từng mục; HUD hiện RAM, pin, nhiệt độ, FPS;
      - "Chụp ảnh game", cả ở một game Windows: lần đầu hỏi nơi lưu; ảnh chỉ có hình game, không có phím, thanh trên cùng,
        HUD; chọn "Thư mục của app" thì Thư viện ảnh không thấy ảnh đó;
      - "Phóng to bằng hai ngón", cả ở một game Windows (thử cả bộ vẽ DisplayX): chụm phóng to được và game không nhận cú
        bấm nào, chạm nút nhỏ trúng nút đó, một ngón trượt dời hình tới mép là dừng, giữ yên rồi trượt thì kéo trong game;
        tắt đi thì hình về như cũ;
      - "Xoay dọc", ở một game MV, một game MZ, một game Tyrano và một game dạng trang: máy đứng, hình rộng bằng màn hình và
        nằm dưới lỗ camera, phím ở dưới to như lúc nằm ngang và không đè lên hình; chạm vào hình trúng chỗ; menu, thanh trên
        cùng và HUD đủ chỗ. ✎ dời một phím rồi "Xong", mở lại game: vẫn đứng, phím ở chỗ mới. Tắt đi: nằm ngang với phím
        cũ. Game khác vẫn nằm ngang;
      - chưa bật "Xoay dọc", mở một game RPG Maker XP hoặc VX Ace và một game 2000/2003 lúc cầm máy đứng: game nằm ngang, và
        xoay máy kiểu nào cũng vẫn nằm ngang;
      - "Xoay dọc", ở một game Ren'Py 8, một game Ren'Py 6/7, một game RPG Maker XP hoặc VX Ace, một game 2000/2003 và một
        game Godot: như trên; hình không đen, không méo, nhạc không ngừng, cả khi bấm Home rồi quay lại và khi mở lại game.
        Ren'Py: "Chữ và giọng đọc" mở bảng ở dưới hình. Godot: chạm vào hình rồi bấm phím "Chuột phải" thì trúng chỗ vừa chạm;
      - game MV và game RPG Maker 2000/2003: lúc nhân vật hay quái đang đi thì mở menu, hình đứng yên (không đen), nhạc
        ngừng; bấm Home rồi quay lại lúc menu còn mở, game vẫn đứng; đóng menu thì chạy tiếp, nhạc trở lại. ✎ sửa phím
        cũng vậy, tới lúc bấm "Xong".
  12. Đang chơi, bấm "Gửi nhật ký" (menu bên của game, hoặc menu ⋮ ngoài thư viện): file zip có `app/logcat.txt` và
      log của phiên đang chạy.
  13. Game VX Ace có script chuột và tự đặt cỡ hình (1280x704), mở app lúc máy đang nằm ngang:
      - hình đủ rộng, đúng tỉ lệ, giống khi mở lúc máy đang đứng rồi xoay ngang;
      - chạm vào bản đồ thì nhân vật đi tới đó; chạm vào nút của game thì nút ăn đúng chỗ chạm; chạm vào hình lúc đang
        có hộp thoại không xác nhận thay phím OK (trừ khi script của game làm vậy với chuột);
      - giữ ▲ bằng một ngón, chạm vào hình bằng ngón khác: cả hai đều ăn; ✎ sửa phím: kéo phím không động tới game.
  14. Game XP có script âm thanh "Audio Extra", bản chưa vá: không còn dừng ở `Audio Extra (fixed) line 919` lúc mở.
      `tim-tep.txt` trong nhật ký có `Win32API giả: …!RGSSGetPathWithRTP`.
  15. "Kiểu phóng to hình", ở một game VX Ace, HUD đang bật:
      - nút Quay lại → "Kiểu phóng to hình" → chọn lần lượt năm kiểu: hình đổi ngay, game chạy tiếp, chữ rõ dần từ Mềm
        đến Nét hơn; ghi FPS và mức GPU của từng kiểu;
      - ở mỗi kiểu, mở menu game, một hộp thoại và một cảnh có màu phủ (đêm, chớp sáng): chữ và hình không vỡ, không
        lệch, nhất là kiểu Viền trơn;
      - thoát, mở lại: game giữ kiểu đã chọn, game khác vẫn là Mềm.
  16. Rei and the Floating City (nhật ký 08/11/2026 gọi `tktk_bitmap!ClipMask`), so với "Chạy bằng Windows": hình có cắt
      mảng giống nhau, menu và chuyển cảnh không giật hơn trước. "Gửi nhật ký": `tim-tep.txt` không còn dòng
      `Win32API giả: System/tktk_bitmap!ClipMask`; có dòng `too slow at every frame` thì báo lại. Thêm một game dùng
      `bado_bmp` hoặc `TRGSSX` nếu có.

## Đợt 4: Godot 4

Anh Sơn quyết định ngày 05/10/2026, sau khi Party Me (Godot 4.6) đứng hình trên máy Mali-G615 còn app MinHub chạy được:
- làm "Chạy nhẹ" cho game Godot; APK nặng thêm khoảng 24 MB là chấp nhận được;
- cho dựng Godot từ mã nguồn trên máy cloud.

- **Vì sao:** khi chạy bằng Windows, game Godot đi qua Wine và giả lập x86, rồi vẽ qua ANGLE (OpenGL ES trên Direct3D
  11), DXVK (Direct3D 11 trên Vulkan) và wrapper Vulkan. Mỗi hình mới phải dịch shader qua ba lớp. Party Me đứng hình
  10–17 giây lúc vào, rồi 1–5 giây liên tục. Zink và Vulkan đều tắt game trên Mali. "Chạy nhẹ" chạy chính gói game
  (`.pck`) bằng Godot cho Android, vẽ thẳng bằng OpenGL ES hoặc Vulkan của máy.
- **Nguồn:** phần Java là thư viện Android chính thức của Godot 4.7.2 (`org.godotengine:godot`, Maven Central, ghim
  `godot_aar_sha256`). Engine (`libgodot_android.so`) dựng lại từ mã nguồn phát hành của Godot bằng
  `scripts/agvn/godot/build-godot.sh`, vì bản chính thức từ 4.6 không mở gói game ngoài APK. Cách dựng, các bản vá và
  cách kiểm chứng ở [`scripts/agvn/godot/README.md`](../../scripts/agvn/godot/README.md).
- **Giấy phép:** Godot là MIT. Giấy phép đủ của Godot và các thư viện bên trong nằm ở cuối màn "Giấy phép mã nguồn mở".
- **Game nào chạy được** (`AgvnGodotLight.fit`, đọc thư mục của gói như Godot đọc):
  - Godot 4.0–4.7, ví dụ Party Me (4.6). Script dạng chữ (`.gd`) hay dạng mã nhị phân (`.gdc`) đều đọc được. Mã nhị
    phân của Godot 4.3 và 4.4 là bản cũ, mà Godot 4.5 trở lên không đọc được. Engine của app đọc được nhờ bản vá 0003
    (bản 0.1.28; trước đó những game này chạy bằng Windows). Xem "Game Godot 4.0–4.4 Chạy nhẹ" bên dưới.
  - Gói nằm trong `.exe` ("Embed PCK") hay file `.pck` cạnh `.exe`, theo đúng thứ tự Godot cho Windows tìm.
- **Vẫn chạy bằng Windows:**
  - game Godot 3;
  - game Godot viết bằng C# (.NET), tức có thư mục `data_*` chứa `GodotSharp.dll`, hoặc gói có file `.cs`;
  - gói hay file bị mã hoá: chỉ engine riêng của game có khoá;
  - game dùng thư viện native (GDExtension, ví dụ GodotSteam): thư viện đó dựng cho Windows, Android không nạp được;
  - game làm bằng Spine bản khác 4.2 (bản 0.1.31, `AgvnGodotModules`): engine của app có Spine 4.2, mà Spine chỉ đọc
    skeleton xuất từ đúng bản của nó. App nhận ra game Spine qua file `.spatlas`, `.spskel` hay `.spjson` trong
    `.godot/imported/` của gói, và đọc bản Spine từ skeleton đầu tiên;
  - Godot bản mới hơn 4.7. Godot 4.8 đã có mã, đang tắt (xem "Godot 4.8 cạnh 4.7.2" ngay dưới).
- **Godot 4.8 cạnh 4.7.2** (29/12/2026, đang tắt, `AgvnGodotEngine`):
  - Chỉ game Godot 4.8 dùng engine 4.8. Mọi game 4.0–4.7 giữ engine 4.7.2 trong APK, nên không game nào đang chạy tốt bị đổi.
  - Engine 4.8 là thành phần tải khi cần: engine (có Spine và các bản vá 0001, 0002, 0005) cùng phần Java của Godot 4.8. Phải mang theo
    phần Java vì hàm JNI hai bản khác nhau (`dispatchTouchEvent`, `dispatchMouseEvent` của 4.8 thêm tham số).
  - Lớp Java hai bản trùng tên, nên 4.8 chạy trong tiến trình riêng `:godot48` (`AgvnGodot48Activity`). Tiến trình đó có bộ nạp lớp tìm
    trong phần tải về trước rồi mới tới APK (`AgvnGodotEngine.Loader`, khai ở `appComponentFactory`; cần Android 10 trở lên). Các tiến
    trình khác vẫn dùng bộ nạp lớp của Android.
  - Đã đối chiếu mã Godot 4.8-stable: định dạng gói vẫn là 4, token script vẫn 101; cùng Kotlin 2.1.21 và AndroidX với 4.7.2; mọi hàm
    Java app gọi đều còn, trừ `dispatchMouseEvent` (app đã lo). Chưa dựng engine 4.8, chưa chạy trên máy nào.
  - `AgvnGodotEngine.PART` còn dung lượng 0 thì game 4.8 vẫn chạy bằng Windows như trước. Các bước bật:
    [`thanh-phan-tai-khi-can.md`](./thanh-phan-tai-khi-can.md).
- **Godot 3** (29/12/2026, chưa làm): 360 sổ của nhóm chỉ có một game Godot 3, nên vẫn chạy bằng Windows. Khi có nhiều game thì làm như 4.8:
  Godot 3.6.3 (`org.godotengine:godot:3.6.3.stable`) thành một phần tải, tiến trình riêng. Khác ở chỗ phần Java của 3.6 là đời cũ nên cần
  màn chạy game riêng, app phải đọc được gói định dạng 1, và ba bản vá 0001, 0002, 0005 phải viết lại cho 3.6.
- **Người chơi thấy lý do** (29/12/2026, `AgvnGodotReason`): khung xem trước lúc thêm game và "Cách chạy" nói game vướng
  điều nào ở trên. Game đang Chạy nhẹ mà bản cập nhật của nó cần thứ app không có thì lần mở sau chạy bằng Windows, kèm
  một câu báo. Trước đây chỉ logcat ghi lý do.
- **Bỏ qua thư viện Steam được không** (xem ngày 29/12/2026, chưa làm): được, với game không gọi thẳng tên nó.
  - Godot 4.7.2 tự bỏ qua thư viện không nạp được rồi chạy tiếp (`GDExtensionManager::load_extensions`).
  - Script viết `Steam.…` thì khi đó không nạp được ("Identifier "Steam" not declared in the current scope"). Script hỏi
    `Engine.has_singleton("Steam")` trước thì chạy tiếp như khi máy không mở Steam.
  - Hai game có GodotSteam đang ở máy của nhóm đều viết theo cách thứ hai. Một game còn mang Spine 4.2.43 dạng thư viện
    rời, mà engine của app có sẵn Spine 4.2.
  - Muốn app tự biết: đọc tên trong mọi `.gdc` của gói (nén zstd) và mọi cảnh, trừ phần chỉ editor dùng. Không chỗ nào
    gọi tên lớp của thư viện thì coi như không có thư viện đó. Phải thử trên máy thật trước khi bật.
- **Spine trong engine** (bản 0.1.31; anh Sơn quyết thêm ngày 08/10/2026):
  - **Vì sao:** Mii Chan (Godot 4.5.1 có spine-godot) Chạy nhẹ thì vào được menu, nhưng mọi cảnh Spine lỗi ("Cannot get
    class 'SpineSkeletonDataResource'") và phần quản lý game không nạp được.
  - **Làm thế nào:** `scripts/agvn/godot/build-godot.sh` dựng spine-godot 4.2 (spine-runtimes commit `e7dc1435`, ghim
    trong `sources.lock`) vào engine dạng module, với bản vá cho Godot 4.7 (`spine-patches/`). Chi tiết ở
    `scripts/agvn/godot/README.md`.
  - **Game nào:** game Spine 4.2.x Chạy nhẹ như mọi game Godot khác; game Spine bản khác vẫn chạy bằng Windows.
    `su-kien.txt` của game Godot có Spine ghi bản Spine và Chạy nhẹ có đọc được không (`Game Godot dùng Spine 4.2.43:
    Chạy nhẹ đọc được`).
  - **Giấy phép:** Spine Runtimes không phải mã nguồn mở. Phát hành app có Spine cho người chơi không có giấy phép
    Spine thì AGVN phải có giấy phép Spine (Essential trở lên) từ lúc đưa Spine vào ("Section 2" của Spine Editor
    License Agreement). Màn "Giấy phép mã nguồn mở" có nguyên văn giấy phép Spine Runtimes. Phần Spine không theo
    GPL.
- **Đã làm** (nhánh `agvn/p54-godot-native`, xếp trên bản 0.1.20, chờ anh Sơn thử máy):
  - **Trong app:** `AgvnGodotActivity` (lớp con `GodotActivity` của Godot) chạy game trong tiến trình riêng `:godot`.
    Dòng lệnh: `--main-pack <gói> --log-file AGVN-Player/godot/<thư mục game>/godot.log --fullscreen`. Có thêm
    `--max-fps` theo giới hạn FPS của mức đồ hoạ.
  - **Nhận diện:** game Godot được đặt "Chạy nhẹ" khi nhập, nếu Godot 4.7 chạy được nó. Game Godot đã nhập từ trước
    (chưa chọn cách chạy) tự chuyển ở lần mở tiếp theo; lối tắt nhớ lựa chọn này.
  - **Save và thiết lập:** cùng chỗ với "Chạy bằng Windows" (`AppData/Roaming/Godot/app_userdata/<project>` trong
    container Wine của game), nhờ bản vá 0001. Đổi cách chạy vẫn còn save.
  - **File cạnh `.exe`:** game nạp gói vá, DLC hay bản dịch đặt cạnh `.exe` vẫn tìm thấy (bản vá 0002).
  - **Cách vẽ:** dùng cách vẽ của chính game (Godot đổi Forward+ thành Mobile trên Android, tức Vulkan). Vulkan không mở
    được thì Godot tự quay về OpenGL ES.
  - **Phím ảo:** bộ phím chọn lúc nhập (mặc định là bộ 2D cho game Godot). Chạm vào màn hình là chuột trái. Phím ảo
    chuột phải và cuộn chuột bấm ở chỗ vừa chạm.
  - **Nút Quay lại:** cùng menu với Ren'Py và RPG Maker: mở menu game (Esc), ẩn/hiện phím, bàn phím, thoát, "Chạy bằng
    Windows". Godot không tự thoát khi bấm Quay lại.
  - **Game dừng trước khi hiện hình:** cùng hộp "Game chưa mở được" với Ren'Py; câu gốc lấy trong `godot.log`.
  - **Không mở trang web:** link game mở (`OS.shell_open`, ví dụ trang Steam) bị chặn.
  - **Nhật ký:** `adb logcat -s godot AGVN`; `AGVN-Player/godot/<thư mục game>/godot.log`. "Gửi nhật ký" kèm file này.
    Từ Android 11, khi app chỉ có quyền tệp kiểu cũ thì Godot không mở được tệp `.log` ở đó ("Failed to open log file for
    writing"). Khi đó Godot ghi vào thư mục riêng của app, app chép ra lúc game đóng và trước khi gửi nhật ký
    (`AgvnGodotLog`, 29/12/2026).
  - **FPS và nhắc game chậm** (29/12/2026): app đếm từng khung Godot vẽ (`AgvnGodotFrames`), không dùng `--print-fps` của
    Godot vì mỗi giây nó thêm một dòng vào nhật ký. HUD hiện FPS; dưới 20 FPS suốt một phút thì app nhắc như ở game khác.
- **Thử máy:** Party Me trên máy Mali-G615, thêm một game Godot 4.5–4.7 khác nếu có.
  1. Cài đè bản đang dùng. Mở Party Me đã nhập từ trước: game chạy "Chạy nhẹ". Có dòng `Godot 4.6.x game ... on Chạy
     nhẹ` trong `adb logcat -s AGVN`.
  2. Thời gian vào game và các lần đứng hình: so với `su-kien.txt` của bản 0.1.20 (đứng 10–17 giây lúc vào).
  3. Chơi 10 phút: chạm để bấm, kéo, chuyển cảnh, nghe nhạc. Lưu, thoát, mở lại, tải save.
  4. Save cũ khi chạy bằng Windows có trong game. Lưu khi "Chạy nhẹ", rồi "Chạy bằng Windows": vẫn thấy save đó.
  5. Nút Quay lại: thử từng mục. Esc mở menu game. Thoát game xong thì thư viện hiện lại.
  6. Bấm Home rồi quay lại game: game chạy tiếp, có tiếng.
  7. RAM và nhiệt: `adb shell dumpsys meminfo com.agvn.player:godot`; so với khi chạy bằng Windows.
  8. Chữ tiếng Việt của bản dịch AGVN hiện đúng; `godot.log` có `AGVN font` và `AGVN splash`.
  9. Hồi quy: Ren'Py 8, RPG Maker XP/VX/VX Ace, MV/MZ "Chạy nhẹ" và game Windows vẫn chạy như cũ.
  10. Màn "Giấy phép mã nguồn mở" có phần Godot.
  11. Các màn của app vẫn như cũ: thư viện, "Thêm game", menu ⋮ của game, cấu hình lối tắt, tạo container, Cài đặt.
      Thư viện Godot cần AndroidX Fragment 1.8.6 (trước là 1.4.0) và Kotlin stdlib 2.1.21, nên cả app dùng bản mới này.
  12. Thêm một game Godot 3, C# hay có GodotSteam: khung xem trước có câu "App chạy game này bằng Windows." kèm lý do;
      thêm xong, giữ vào game → "Cách chạy" nói cùng lý do đó.
  13. Bật HUD ở một game Godot: có FPS, đúng mức game đang vẽ. Một game nặng trên máy yếu, dưới 20 FPS hơn một phút: thanh
      "Game đang chạy chậm (… FPS)" hiện một lần; game chạy tốt thì không có thanh nào.
  14. Android 11 trở lên, tắt quyền "Truy cập mọi tệp" của app (còn quyền Bộ nhớ): chơi rồi thoát một game Godot,
      `AGVN-Player/godot/<thư mục game>/godot.log` là của lần chơi đó.

## Đợt 5: RPG Maker 2000/2003 (EasyRPG Player)

Làm ngày 02/12/2026 ([`hoc-tu-app-khac.md`](./hoc-tu-app-khac.md), mục B4), trên nhánh `agvn/p99-easyrpg`. Bản 0.8.1.1
đã chạy trên POCO với game tự dựng (2000 và 2003). Từ 29/12/2026 engine là bản 0.8.2, **chưa chạy trên máy thật nào**.

- **Vì sao:** game RPG Maker 2000/2003 chạy bằng Windows phải qua Wine và giả lập x86, dù bản thân game rất nhẹ
  (320×240, 60 khung hình). EasyRPG Player là engine mã mở viết lại `RPG_RT.exe`, có sẵn bản Android. MTool cũng dùng
  nó (bản 0.8.1) cho loại game này.
- **Nguồn và giấy phép:** EasyRPG Player 0.8.2 (GPL 3 hoặc mới hơn, hợp với app) cùng liblcf, ICU, SDL 2.28.1 và
  các thư viện âm thanh. Danh sách, cách ghim nguồn và bản vá: [`scripts/agvn/easyrpg/README.md`](../../scripts/agvn/easyrpg/README.md).
  Giấy phép đầy đủ nằm cuối màn "Giấy phép mã nguồn mở".
- **Dựng:** `scripts/agvn/easyrpg/build-easyrpg.sh` ra `app/src/main/jniLibs/arm64-v8a/libeasyrpg.so` (9 MB, căn trang
  16 KB). SHA-256 ghi ở `easyrpg_so_sha256` trong `scripts/agvn/pins.txt`; bản dựng của app kiểm lại
  (`app/agvn-easyrpg.gradle`). APK nặng thêm khoảng 9 MB. Dựng được trên Linux và trên Windows (Git Bash).
- **Nâng từ 0.8.1.1 lên 0.8.2 (29/12/2026):**
  - Engine tự nhận thêm game đã sửa: các bản Maniac mới, vài plugin của DynRPG, PowerMode, và `RPG_RT.exe` đã đổi giới
    hạn máu, sát thương, tiền. Máu của kẻ địch không còn bị chặn ở 99999. Game hỏng dữ liệu (nhóm quái không có, túi đồ
    lệch) không làm engine dừng. Bản gốc 0.8.2 làm mất tiếng vài tệp WAV cũ; bản vá của app giữ các tệp đó có tiếng.
  - **Trận đánh của RPG Maker 2003:** game làm bằng bản 2003 tiếng Anh nay tự ở kiểu "chờ" như trên Windows: kẻ địch
    đứng yên khi người chơi chọn lệnh. Chỉ game thêm vào thư viện từ bản này mới vậy; game có sẵn giữ kiểu cũ, kẻ địch
    vẫn đánh trong lúc chọn (`AgvnEasyRpgGame.battlesAsBefore`: thẻ không có `agvnEasyRpgOwnBattles` thì app đặt biến
    `AGVN_EASYRPG_ATB_ACTIVE`). Muốn đổi một game có sẵn: xóa khỏi thư viện (giữ thư mục game) rồi thêm lại. Game có
    lệnh đổi kiểu trong menu thì theo lựa chọn của người chơi.
  - **Đã kiểm trên PC** (hai bản EasyRPG dựng cho Windows, cùng mã và bản vá, không phải thư viện Android): cùng một
    chuỗi phím trên sáu game tự dựng (2000 và 2003, bản tiếng Nhật và tiếng Anh; đi lại, thoại, menu, trận đánh, lưu)
    cho hình giống nhau từng điểm, trừ số phiên bản ở màn tiêu đề và dải dưới cùng của màn lưu. Chữ Nhật, Hàn, Trung,
    Việt, Nga hiện như cũ. Save của bản này nạp được ở bản kia, cả hai chiều.
  - **Quay lại 0.8.1.1:** hoàn tác commit đưa thư viện mới vào (thư viện, `pins.txt`, giấy phép và phần app nằm chung
    một commit). Save của hai bản đọc được qua lại.
- **Trong app:**
  - **Nhận diện** (`AgvnEasyRpgGame`): thư mục có `RPG_RT.ldb` và `RPG_RT.lmt` (hoa thường thế nào cũng được). Game
    không kèm `RPG_RT.exe` (bản chép cho điện thoại) vẫn thêm được; khi đó không có "Chạy bằng Windows".
  - **Game mới thêm** chạy bằng "Chạy nhẹ" (runner `easyrpg`), trừ khi hồ sơ ghi `"runner": "wine"`.
  - **Game đã có trong thư viện, đang chạy bằng Windows, giữ nguyên.** App không tự chuyển. Người chơi chuyển trong
    "Cách chạy" của thư viện, hoặc khi "Tự sửa lỗi" mời.
  - **EasyRPG chưa làm được:** phim trong `Movie/` (nó bỏ qua đoạn đó và ghi "Movie playback is not implemented (yet)"),
    nên lúc "Thêm game" một game có phim (`.avi`, `.mpg`, `.mpeg`) app nói trước và hỏi chạy bằng cách nào
    (`AgvnImportFilms`, 29/12/2026; game không kèm `RPG_RT.exe` thì khung xem trước chỉ có dòng báo). Plugin của
    DynRPG (`dynloader.dll`; plugin là DLL của Windows) thì nó chỉ làm được vài cái đã tự viết lại, từ 0.8.2 có thêm hạt,
    thông số và đồng hồ; chính EasyRPG báo game dùng plugin khác có thể chạy không đúng.
  - **"Tự sửa lỗi"** mời "Chạy nhẹ" (`easyrpg-light`; XP/VX/VX Ace: `rgss-light`) cho game đang ở Windows khi nó tắt
    ngay hoặc văng; từ 29/12/2026 cả khi nó chậm, đen màn hay treo, trước các cách đổi DXVK và driver. Hồ sơ ghi
    `"runner": "wine"` thì không mời. Game đã dừng vì lỗi ở "Chạy nhẹ" rồi sang Windows từ hộp báo lỗi cũng không được
    mời lại, tới khi có bản app mới (`agvnLightFailed`, xem `tu-sua-loi.md`).
  - **Màn chạy game** (`AgvnEasyRpgActivity`, tiến trình riêng `:easyrpg`): dùng chung lớp Java của SDL với mkxp-z,
    và chung bộ công cụ "Chạy nhẹ" (`AgvnLightTools`): bộ phím RPG, thanh ⌨ ✎ 👁 ☰, menu nút Quay lại, HUD.
  - **Phím:** OK gửi Z, Hủy gửi X (mở menu khi ở bản đồ), Shift, phím số. "Tua nhanh" giữ phím F (x3) hoặc G (x10), hai
    phím tăng tốc có sẵn của EasyRPG. Engine không nhận chuột.
  - **"Cài đặt của game (tiếng Anh)"** trong menu (29/12/2026) mở màn cài đặt của EasyRPG, phím F1 trên PC: âm lượng,
    hình, phím, và phông cùng cỡ chữ ở mục "Engine". Phông để chọn là phông của Android (`--font-path /system/fonts`).
    Engine chỉ nhớ thay đổi khi chọn "<Save Settings>"; app nhắc câu này lúc mở.
  - **Save:** nằm trong thư mục game (`Save01.lsd`…), cùng chỗ và cùng định dạng với `RPG_RT.exe`. Đổi cách chạy vẫn
    còn save.
  - **Hình:** giữ tỉ lệ 4:3, điểm ảnh đều (`--scaling bilinear`). Bật "Toàn màn hình cho mọi game" thì kéo kín màn.
  - **Nhạc MIDI:** FluidLite với bộ tiếng `wt_210k_G.sf2` của app; MP3, Ogg, WAV đọc được.
  - **Bảng mã:** engine tự đoán (Nhật, Hàn, Trung, Việt, Thái, Nga, Tây Âu…), hoặc theo `RPG_RT.ini`.
  - **Chữ Thái:** phông có sẵn của EasyRPG không có chữ Thái, mỗi chữ hiện thành "?". Game có `Encoding=874` trong mục
    `[EasyRPG]` của `RPG_RT.ini` thì app đưa cho engine phông Thái của máy (`AgvnEasyRpgThai`, 29/12/2026), trừ khi người
    chơi đã chọn phông trong màn cài đặt. Engine không tự nhận ra chữ Thái: game thiếu dòng đó hiện chữ lạ, phải thêm dòng
    đó vào `RPG_RT.ini`.
  - **RTP:** engine tìm ở `AGVN-Player/RTP/2000` và `AGVN-Player/RTP/2003`. Thiếu RTP thì game vẫn chạy nhưng thiếu
    hình hoặc nhạc của RTP; engine hiện dòng cảnh báo. Từ 03/12/2026 (bản 0.1.119) app mời tải RTP 2000/2003 từ
    trang của hãng trước khi mở game cần nó: [`tai-rtp-rpg-maker.md`](./tai-rtp-rpg-maker.md). Tự chép vẫn được.
  - **Game dừng vì lỗi:** engine ghi lỗi ra tệp, app hiện hộp "Game bị dừng vì lỗi" với lỗi gốc, mời "Chạy bằng
    Windows" và "Gửi nhật ký" (cùng hộp với mkxp-z).
  - **Nhật ký:** engine ghi `AGVN-Player/easyrpg/<thư mục game>/easyrpg-player.log`; "Gửi nhật ký" kèm tệp này trong
    thư mục `easyrpg/`.
- **Điều chưa biết, phải thử máy:**
  - Thư viện 0.8.2 chưa chạy lần nào trên Android: máy dựng không chạy được thư viện Android, chỉ kiểm được phần liên
    kết, các hàm JNI, và dữ liệu bảng mã của ICU.
  - Cách engine trả lỗi về app dùng ngoại lệ C++ đi từ chỗ lỗi về `main()`. Nếu một lỗi xảy ra ở chỗ ngoại lệ không
    đi qua được, tiến trình game tắt mà không có hộp thoại (app coi như game tự tắt).
- **Thử máy:** cần một game RPG Maker 2000, một game 2003 (tốt nhất một game tiếng Nhật, một game có nhạc MIDI, một
  game có nhạc MP3).
  1. "Thêm game" với thư mục game: game được thêm, mở lên chạy bằng "Chạy nhẹ" (không thấy màn khởi động của Wine),
     vào màn tiêu đề trong vài giây, có hình và nhạc.
  2. Bộ phím ảo: đi lại, OK, Hủy mở menu, vào trận đánh. Giữ "Tua nhanh": game chạy nhanh hơn, thả ra thì về bình
     thường. Chạm hai lần: tua tới khi chạm lại.
  3. Lưu game, thoát bằng ☰ → "Thoát game", mở lại, nạp save. Trong thư mục game có `Save01.lsd`.
  4. Nút Quay lại: thử từng mục của menu. "Chạy bằng Windows": game mở bằng Wine và thấy save vừa lưu.
  5. Game tiếng Nhật: chữ hiện đúng, không thành ô vuông hay ký tự lạ.
  6. Bấm Home rồi quay lại game: game chạy tiếp, có tiếng.
  7. Một game 2000 và một game 2003 thêm bằng bản trước 0.1.118, rồi cập nhật app: mở game thì vẫn chạy bằng Windows như
     trước. Vào "Cách chạy" đổi sang "Chạy nhẹ": mở bằng EasyRPG, không thấy màn khởi động của Wine, và nạp được save
     của bản Windows. Menu → "Chạy bằng Windows": game về Windows, mở lại vẫn ở Windows. Game có phim (`Movie/*.avi`,
     `*.mpg`): xem phim có hiện khi chạy bằng Windows không.
  8. Game cần RTP mà máy chưa có: từ bản 0.1.119 app hỏi tải RTP trước khi mở (các bước thử ở
     `tai-rtp-rpg-maker.md`), cả với game cũ ở bước 7 sau khi đổi sang "Chạy nhẹ". Chọn "Chơi không cần RTP": game vẫn vào, thiếu vài hình hoặc
     nhạc. Tự chép RTP vào `AGVN-Player/RTP/2000` (hoặc `2003`) rồi mở lại: đủ hình và nhạc, app không hỏi nữa.
  9. "Gửi nhật ký" sau một lần chơi: gói có `easyrpg/easyrpg-player.log`.
  10. Hồi quy: một game RPG Maker XP/VX/VX Ace, một game Ren'Py 8 và một game Windows vẫn chạy như cũ. Màn "Giấy phép
      mã nguồn mở" có thêm phần "RPG Maker 2000/2003".
  11. So RAM và nhiệt với khi chạy bằng Windows: `adb shell dumpsys meminfo com.agvn.player:easyrpg`.
  12. Nút Quay lại → "Cài đặt của game (tiếng Anh)", lúc đang ở bản đồ và cả lúc ở màn tiêu đề: màn cài đặt mở ra.
      "Engine" → "Font 1": có danh sách phông của máy; mũi tên trái, phải đổi cỡ, OK để chọn. "<Save Settings>", thoát
      game rồi mở lại: phông vẫn giữ. Chọn "<Built-in Font>" để về như cũ.
  13. "Thêm game" với một game chưa có trong thư viện, có tệp phim trong `Movie/`: bấm "Nhập" thì có hộp nói Chạy nhẹ
      bỏ qua phim. Chọn "Chạy bằng Windows": game mở bằng Wine, "Cách chạy" đánh dấu Windows; xem phim có hiện không.
      Xóa game, thêm lại và chọn "Chạy nhẹ": game mở bằng EasyRPG. Bấm "Cập nhật" cho game đó: không hỏi nữa.
  14. Bản 0.8.2: cài đè lên bản app đang có 0.8.1.1, thử 5 game mẫu (2000 và 2003). Save cũ nạp được, chơi tiếp, lưu,
      thoát, nạp lại; nhạc và tiếng như trước, kể cả game cũ có tiếng `.wav`. Với một game làm bằng RPG Maker 2003 tiếng
      Anh có trận đánh: thẻ có sẵn từ trước thì để yên ở lượt chọn lệnh, kẻ địch vẫn đánh; xóa game khỏi thư viện (giữ
      thư mục) rồi thêm lại thì kẻ địch đứng yên chờ.
  15. Một game 2000 hoặc 2003 có chữ Thái, thêm `Encoding=874` vào mục `[EasyRPG]` của `RPG_RT.ini`: thoại và menu hiện chữ
      Thái, dấu nằm trên đúng chữ, không có "?"; dòng dài nhất vẫn nằm trong khung. Game tiếng Nhật vẫn như cũ.

## Đợt 6: Ruby đời cũ cho RPG Maker XP/VX/VX Ace

Làm ngày 02/12/2026 ([`hoc-tu-app-khac.md`](./hoc-tu-app-khac.md), mục B3), trên nhánh `agvn/p100-mkxpz-ruby-cu`.
**Chưa chạy trên máy thật nào.** Phần dựng thư viện và các kiểm tra trên máy dựng ghi ở
[`scripts/agvn/mkxp-z/old-ruby/README.md`](../../scripts/agvn/mkxp-z/old-ruby/README.md).

- **Vì sao:** "Chạy nhẹ" chạy script của game bằng Ruby 3.1. RPG Maker XP và VX viết cho Ruby 1.8, VX Ace cho Ruby
  1.9. Phần lớn script chạy được nhờ các script nạp trước, nhưng có thứ không bù được, như cú pháp chỉ Ruby 1.8 có
  (`when 1: lệnh`): game dừng ở hộp "Script của game dừng vì lỗi" ngay khi nạp. MTool mang ba bản mkxp-z vì lý do này.
- **Cách làm:** mkxp-z được dựng thêm hai lần, với Ruby 1.9.3 (`libmkxp-z-19.so`) và Ruby 1.8.7
  (`libmkxp-z-18.so`), từ bản phát hành chính thức của Ruby. APK nặng thêm khoảng 13 MB (30 MB trên máy sau khi
  cài).
- **Trong app (`AgvnRgssRuby`):**
  - **Mọi game vẫn mở bằng Ruby 3.1.** Game đang chạy tốt không đổi gì, không thêm câu hỏi nào.
  - Khi game dừng vì **lỗi script** (không phải thiếu RTP, không phải DLL của Windows), hộp báo lỗi có nút **"Thử
    Ruby đời cũ"** ở vị trí chính, "Gửi nhật ký" bên cạnh. Bấm thì game mở lại ngay bằng Ruby của đời máy nó: 1.8 cho
    XP và VX, 1.9 cho VX Ace.
  - Ruby cũ **được giữ** cho game đó khi nó chạy game xa hơn Ruby 3.1 ít nhất 15 giây (cộng dồn qua các lần chơi).
  - Ruby cũ **bị bỏ** khi nó dừng vì lỗi mà chưa đi xa hơn, hoặc khi hai lần mở liền đều tắt đột ngột. Game quay về
    Ruby 3.1, hộp báo lỗi nói rõ điều đó, và **không mời lại**. Lúc này nút "Thử chạy bằng Windows" trở lại như cũ.
  - Nhật ký ghi `ruby=1.8.7` hoặc `ruby=1.9.3` trong `tom-tat.txt` khi game chạy bằng Ruby cũ.
- **Khác với Ruby 3.1 khi chạy bằng Ruby cũ:** bộ script nạp trước là bản viết riêng (`assets/agvn/mkxp-z/old/`), đủ
  Win32API giả, màn hình, `.ini`, phím, chuột, DL, tua nhanh và HUD. Chưa có: tìm tệp khi tên bị sai bảng mã, và DLL
  riêng của game báo lỗi trong `rescue`. Game cần hai thứ đó có thể chạy kém hơn trên Ruby cũ.
- **Số bản Ruby script đọc được** (`RUBY_VERSION`, 29/12/2026): Ruby cũ báo đúng số của RPG Maker thật, `1.8.1` cho XP
  và VX, `1.9.2` cho VX Ace. Có script đoán đời game bằng số này; thấy `1.8.7`, một script ánh sáng tưởng game XP là
  VX Ace rồi gọi hàm không có. Ruby 3.1 vẫn báo số của nó: báo số cũ thì script chọn lối viết mà Ruby 3.1 không chạy.
  Dòng `ruby=` trong nhật ký vẫn là số thật của thư viện (`1.8.7`, `1.9.3`).
- **Ruby 1.8.7 khó tính hơn Ruby của RPG Maker XP ở một chỗ đã gặp:** biểu thức chính quy bắt đầu bằng `{`, như
  `/{(\d+)}/`, làm game dừng với lỗi "there's no previous pattern, to which '{' would define cardinality" (cùng game XP
  đó, script số 293; bản PC với `RGSS104E.dll` chạy qua). Từ 29/12/2026 `old/agvn_regexp.rb` đổi đúng dấu `{` mà Ruby
  1.8.7 từ chối thành `[{]` trước khi script chạy, cả khi script tạo biểu thức bằng `Regexp.new`, nên không phải dựng lại
  thư viện. `tim-tep.txt` ghi script và dòng đã đổi. Còn phải viết `\{` trong script: biểu thức có `#{…}` bên trong.
- **Điều chưa biết, phải thử máy:** hai thư viện chưa chạy lần nào trên điện thoại. Trên máy dựng em chạy được
  chính bản Ruby Android (qua giả lập) với script thử, nhưng không chạy được mkxp-z (cần màn hình và GPU của Android).
- **Thử máy:** cần một game XP hoặc VX và một game VX Ace đang dừng vì lỗi script khi "Chạy nhẹ". Dễ kiếm nhất là
  game XP báo `SyntaxError` ngay lúc mở.
  1. Mở game đó: hộp "Game bị dừng vì lỗi" có nút "Thử Ruby đời cũ". Bấm: game tự mở lại.
  2. Game vào được màn tiêu đề, có hình, có tiếng, phím ảo đi lại được, lưu và tải save được.
  3. Chơi quá nửa phút, thoát bằng menu của app, mở lại: game vẫn chạy bằng Ruby cũ, không hỏi gì.
  4. "Tua nhanh" và số khung hình trên HUD hoạt động như với game khác.
  5. Gửi nhật ký của game này: `tom-tat.txt` có dòng `ruby=1.8.7` (XP, VX) hoặc `ruby=1.9.3` (VX Ace).
  6. Một game dừng vì lỗi script mà Ruby cũ cũng không cứu được: sau khi bấm "Thử Ruby đời cũ", hộp lỗi hiện lại với
     câu "Ruby đời cũ cũng không chạy được game này…"; mở lần nữa thì hộp lỗi như cũ, không còn nút "Thử Ruby đời cũ".
  7. Một game XP/VX/VX Ace đang chạy tốt: không thấy gì khác trước.
  8. Game thiếu RTP: hộp vẫn mời "Tải RTP" như bản 0.1.118, không mời Ruby cũ.
  9. Game XP có script ánh sáng "Zeus Lights & Shadows", chạy bằng Ruby cũ: qua được script đó, không còn lỗi
     `undefined method 'create_weather'`. Với bản gốc của game thử ngày 16/12/2026 (script 293 chưa sửa), `tim-tep.txt`
     có dòng `Ruby 1.8: dấu "{" trong biểu thức (script 293 …, dòng 115) đọc như trên PC`.

## Save của game Chạy nhẹ (bản 0.1.24)

Chỗ để save của từng loại game: xem "Save, Nhập save và Xuất save" ở phần chung bên trên.

- **Thử máy:**
  1. Game MV "Chạy nhẹ" đã chơi và lưu bằng bản 0.1.23 (save còn trong trình duyệt): cài đè bản mới, mở game một lần,
     vào màn "Tải": save cũ vẫn còn. Thư mục `www/save` (game MV bản PC) hoặc `save` của game có `file1.rpgsave`,
     `global.rpgsave`, `config.rpgsave`.
  2. Lưu vào một ô mới, thoát. Menu ⋮ của game → "Xuất save": file .zip trong `AGVN-Player/Saves/<game>/` có
     `game/www/save/...` (hoặc `game/save/...`).
  3. Chép save của game đó từ PC (`www/save/*.rpgsave`, cả `global.rpgsave`: MV chỉ hiện những ô có trong file này)
     vào máy, rồi "Nhập save" chọn các file đó. Mở game: màn "Tải" có các save của PC.
     - Từ bản 0.1.92, khi save là tệp, MV nhận ô save như trên PC: ô có trong `global.rpgsave` với đúng `globalId` của
       game, không so tên ô (`pcSlots` trong `html-compat.js`). Xem "Game RPG Maker MV có plugin đổi tên ô save" trong
       `tu-sua-loi.md`.
  4. Game MZ: như các bước 1–3, với `save/*.rmmzsave`.
  5. Lưu khi "Chạy nhẹ", rồi "Chạy bằng Windows": thấy save đó, ở MV/MZ, Ren'Py, RPG Maker XP/VX/VX Ace và Godot.
  6. Godot (Party Me): "Xuất save" có `profile/AppData/Roaming/Godot/app_userdata/<tên dự án>/...`. "Nhập save" file
     .zip đó trên máy khác: save hiện trong game.
  7. Ren'Py, RPG Maker XP/VX/VX Ace "Chạy nhẹ": "Xuất save" rồi "Nhập save" trên máy khác: save hiện trong game.
  8. Game Tyrano, NW.js, Electron (29/12/2026): chơi, lưu, thoát. Thư mục game có `agvn-page-save.json`. Xóa dữ liệu của
     app, thêm lại game, mở: save còn đủ. "Xuất save" rồi "Nhập save" trên máy khác: lần mở sau có các save đó. Game đã
     chơi bằng bản app cũ, chưa mở lại lần nào: "Xuất save" vẫn cho file .zip có `web/agvn-page-save.json`.

### Giữ chỗ đang dở của game RPG Maker MV/MZ (29/12/2026)

Android tắt game chạy nền khi cần RAM, hoặc máy hết pin: đoạn chơi từ lần lưu cuối mất. Từ 29/12/2026 app giữ lại chỗ
người chơi đang đứng (`html-resume.js`, `AgvnHtmlResume`).

- **Khi nào giữ:** lúc rời game (về màn hình chính, mở app khác, tắt màn hình), và khi pin còn 10% trở xuống mà không
  cắm sạc, mỗi lần tụt thêm một phần trăm. Chỉ khi game đang yên trên bản đồ và cho phép lưu: không thoại, không sự kiện,
  không trận đánh, không đang chuyển bản đồ, không ở trong menu. Pin yếu mà game chưa yên thì app chờ tới lúc yên.
- **Để ở đâu:** `files/agvn/html-resume/<mã game>` của app, không phải một ô save. Màn "Tải" của game và "Xuất save" không
  thấy nó, save của người chơi không bao giờ bị ghi đè, số lần lưu của game không đổi.
- **Lần mở sau:** ở màn tiêu đề app hỏi một lần "Chơi tiếp chỗ đang dở?". "Chơi tiếp" nạp lại như màn "Tải" của game;
  "Bỏ qua", hoặc vào game bằng cách khác khi đã thấy câu hỏi, thì xóa. Thanh khác (thiếu RAM, máy nóng) hiện đè lên thì
  app hỏi lại khi thanh đó đóng. Người chơi thoát bằng nút "Thoát" của app thì lần sau không hỏi; thoát bằng "Thoát game an
  toàn" của thanh thiếu RAM thì app giữ chỗ trước rồi mới đóng game, lần sau có hỏi.
- **Đã lưu sau đó thì không hỏi:** có ô save (`file1.rpgsave`, `file1.rmmzsave`...) mới hơn chỗ đang giữ, kể cả lưu ở bản
  chạy bằng Windows, thì app xóa chỗ đó. Game không ghi được ra thư mục `save` thì app không so được.
- **Game tự lưu thì app không làm:** MZ có bật tự lưu, hoặc game có plugin tên "AutoSave".
- **Đã thử trên máy tính:** engine MV 1.6.1, 1.6.2 và MZ 1.7.0 trong trình duyệt: về đúng bản đồ, chỗ đứng, tiền, biến.
- **Thử máy:** vào game MV, đi vài bước trên bản đồ, về màn hình chính, vuốt AGVN khỏi danh sách app gần đây. Mở lại game:
  ở màn tiêu đề có câu hỏi, "Chơi tiếp" về đúng chỗ, nhạc và giờ chơi đúng. Màn "Tải" không có thêm ô nào.

### Lưu nhanh, Tải nhanh (29/12/2026)

Menu của nút Quay lại có hai dòng "Lưu nhanh" và "Tải nhanh", ở game mà engine có cách lưu an toàn của nó:

- **RPG Maker MV/MZ** (`AgvnHtmlQuick`, `html-resume.js`): lưu đúng những thứ màn "Lưu" của game lưu, vào một chỗ riêng của
  app (`files/agvn/html-quick/<mã game>`), mỗi game một chỗ. Màn "Tải" của game không thấy nó, save của người chơi không bị
  ghi đè. Chỉ lưu khi game đang yên trên bản đồ và cho phép lưu, như phần giữ chỗ đang dở ở trên; lúc khác app báo "Đoạn này
  chưa lưu được". Tải được khi đang ở bản đồ hoặc màn tiêu đề; app hỏi trước vì phần chơi sau đó sẽ mất.
- **Ren'Py:** là lưu nhanh, tải nhanh có sẵn của Ren'Py, như hai phím Lưu và Tải (`agvn_reading.py`), cho người chơi dùng bộ
  phím không có hai phím đó.
- **Engine khác chưa có:** RPG Maker XP/VX/VX Ace, 2000/2003, Godot, KiriKiri. App không biết chắc lúc nào lưu là an toàn, lưu
  sai lúc có thể hỏng cảnh.
- **Đã thử trên máy tính:** engine MV 1.6.1 và 1.6.2 trong trình duyệt: về đúng bản đồ, chỗ đứng, tiền, biến, từ bản đồ và từ
  màn tiêu đề. MZ chỉ mới thử bằng giả lập (`html_resume_sim.js`).
- **Thử máy:**
  1. Game MV rồi game MZ: đứng trên bản đồ, nút Quay lại → "Lưu nhanh": báo "Đã lưu nhanh". Đi sang bản đồ khác, nhặt đồ, rồi
     "Tải nhanh" → "Tải": về đúng bản đồ, chỗ đứng, tiền, đồ, nhạc. Màn "Tải" của game không có thêm ô nào.
  2. Đang có thoại, đang trong trận, trong menu của game: "Lưu nhanh" báo chưa lưu được, game chơi tiếp bình thường.
  3. Thoát hẳn, mở lại game, ở màn tiêu đề "Tải nhanh": về đúng chỗ. Game chưa lưu nhanh lần nào: báo chưa có bản lưu nhanh.
  4. Game Ren'Py: "Lưu nhanh" lúc đang thoại, đọc tiếp vài câu, "Tải nhanh": Ren'Py hỏi rồi về đúng câu.

### Khung đọc (29/12/2026)

Câu thoại đang hiện trong game được viết lại chữ to trong một khung ở phía trên màn hình (`AgvnReadFrame`), cho game PC chữ
nhỏ. App không dịch gì. Mặc định tắt, bật riêng cho từng game: menu của nút Quay lại → "Khung đọc". Dòng này chỉ có sau khi
game đã hiện câu thoại đầu tiên, nên game không nói được câu thoại cho app thì không có dòng nào thừa.

- **Trên khung:** tên người nói, "A−" "A+" (cỡ chữ, chung cho mọi game), "🔊" đọc to câu đang hiện và từng câu sau đó bằng
  giọng của máy, "📋" chép câu đang hiện, "▾" (hoặc chạm vào câu) mở danh sách 200 câu gần nhất, "✕" tắt. Trong danh sách:
  chạm một câu để nghe, giữ để chép; nút Quay lại thu danh sách. Danh sách chỉ nằm trong bộ nhớ, đóng game là hết.
- **Ren'Py** (cả 7 và 8): `agvn_reading.py` đứng trước `renpy.character.display_say`, nói câu cho `AgvnRenpyLines` rồi để
  Ren'Py hiện như cũ. Bỏ thẻ chữ bằng đúng hàm Ren'Py dùng khi đọc to.
- **RPG Maker MV/MZ** (`html-lines.js`): câu lấy từ cửa sổ thoại sau khi engine đã thay tên và biến, bỏ mã màu và mã chờ; có cả
  chữ cuộn. Cửa sổ thoại đóng quá 1,5 giây thì khung thu lại còn hàng nút.
- **Tyrano** (`html-lines.js`): thẻ `[text]`. Một trang thoại ghép từ nhiều thẻ nên câu dài dần ra; `AgvnLines` giữ là một câu.
- **Chưa có:** lời chọn, RPG Maker XP/VX/VX Ace, 2000/2003, Godot, KiriKiri; câu thoại mà plugin tự vẽ, không qua cửa sổ thoại.
- **Đã thử trên máy tính:** Tyrano 5 thật và hai game MZ thật trong trình duyệt (đúng câu, đúng tên, chữ cuộn); MV và Ren'Py
  bằng giả lập (`html_lines_sim.js`, `test_renpy_reading.py`). Hình dáng khung chưa xem trên máy nào.
- **Thử máy:** game Ren'Py, MZ, MV và Tyrano, mỗi loại một game:
  1. Bật "Khung đọc" lúc đang thoại: câu đang hiện có ngay trong khung, đọc tiếp thì khung đổi theo, chạm ngoài khung vẫn là
     chạm vào game. "A+" vài lần: chữ to lên, câu dài thì cuộn được trong khung.
  2. "▾": danh sách mở ở câu mới nhất, vuốt lên thấy câu cũ, chạm để nghe, giữ để chép rồi dán sang app khác. Nút Quay lại thu
     danh sách, bấm lần nữa mới mở menu.
  3. "🔊": đọc đúng giọng theo thứ tiếng của game; về màn hình chính thì ngừng đọc; thoát game không còn tiếng.
  4. "Xoay dọc" cùng khung đọc: khung nằm ngay dưới hình game. Xoay lại màn ngang: khung về phía trên.
  5. Tắt bằng "✕", đóng rồi mở lại game: khung vẫn tắt. Bật lại, đóng, mở: khung có từ câu đầu tiên.

## NScripter bằng OnscripterYuri (29/12/2026, đang tắt)

Game NScripter có thể chạy ở "Chạy nhẹ" bằng OnscripterYuri 0.7.7beta (GPL 2 hoặc mới hơn), trong tiến trình riêng `:onscripter`, cùng bộ lớp
SDL với EasyRPG Player. Windows vẫn là cách chạy mặc định; người chơi tự đổi ở "Cách chạy". Engine là thành phần tải khi cần;
`AgvnOnsGame.PART` còn dung lượng 0 thì không gì đổi. Cách dựng: `scripts/agvn/onscripter/README.md`. Các bước bật:
[`thanh-phan-tai-khi-can.md`](./thanh-phan-tai-khi-can.md). Tới ngày viết, nhóm chưa gặp game NScripter nào.

- **Nhận game** (`AgvnOnsGame`): engine NScripter và có một tệp kịch bản mà OnscripterYuri đọc được (`0.txt`, `nscript.dat`, `nscr_sec.dat`,
  `onscript.nt2`...).
- **Bảng mã:** app đọc kịch bản để biết chữ là tiếng Nhật (Shift-JIS), tiếng Trung (GBK) hay UTF-8 rồi báo cho engine. Game có tệp `ons_args`
  ghi sẵn thì theo tệp đó. Game không kèm `default.ttf` thì dùng phông của app.
- **Phím:** engine trên Android không nghe chuột, nên nút chuột phải là Esc (menu của game), lăn là xem lại chữ. Chạm ba ngón cũng là chuột phải.
- **Save:** ở `agvn-chay-nhe` trong thư mục game, có trong "Xuất save". Tách với save của Windows vì trùng tên tệp.
- **Giới hạn:** bản dịch làm bằng cách sửa exe thì engine không thấy chữ dịch; không có phim, không có nhạc MIDI.
- **Chưa có thư viện thật nên chưa chạy lần nào.** Trên máy tính đã thử: nhận game, bảng mã, dòng lệnh, bước ghép thư viện với mã giả.

## WOLF RPG bằng wolf-web (29/12/2026, đang tắt)

Game WOLF RPG Editor 2.x và 3.x có thể chạy ở "Chạy nhẹ" bằng wolf-web 0.9.5 (MPL 2.0), một engine viết lại bằng WebAssembly, trong
cùng WebView với game HTML. Windows vẫn là cách chạy mặc định: người chơi tự đổi ở "Cách chạy", app và "Tự sửa lỗi" không bao giờ tự
đổi. Engine là thành phần tải khi cần; `AgvnWolfWeb.PART` còn dung lượng 0 thì không gì đổi. Các bước bật:
[`thanh-phan-tai-khi-can.md`](./thanh-phan-tai-khi-can.md).

- **Nhận game** (`AgvnWolfGame`): engine WOLF RPG, có `Data` hoặc `Data.wolf` cạnh exe.
- **Chạy:** trang `assets/agvn/wolf.html`. Engine xin danh sách tệp của game, rồi đọc từng đoạn khi cần (mỗi lần tối đa 4 MB), nên tệp
  `.wolf` lớn không bị đọc cả vào RAM. Mọi câu trả lời kèm `Document-Isolation-Policy`, điều kiện để có bộ nhớ chung giữa các luồng.
- **Phím:** bộ phím RPG. Nút chuột trên màn hình được đổi thành con trỏ mà engine nghe được.
- **Save** (`AgvnWolfSaves`): engine giao save trong vòng một giây sau khi game lưu, app ghi thành tệp ở `Save/agvn-chay-nhe` trong thư mục
  game. Có trong "Xuất save" và bản sao của app. Save của Windows không bị ghi đè và không mang sang; "Cách chạy" nói rõ điều đó.
- **Nhạc MIDI:** bộ tiếng của app, hoặc bộ tiếng lớn mà người chơi đã tải.
- **Giới hạn của wolf-web 0.9.5:** bỏ qua phim WMV; tài liệu không nhắc tới bảng mã 1258, nên bản Việt hoá game 2.x có thể sai chữ.
- **Đã thử trên máy tính:** trang chạy trong trình duyệt thật với một engine giả (`wolf_cases.js`): bộ nhớ chung, đọc tệp, phím, save.
  **Chưa thử với engine thật.**

## Game truyện Nhật khác: kế hoạch từng engine (29/12/2026, chưa làm engine nào)

App nhận ra chín loại: Siglus từ trước, tám loại kia từ 29/12/2026 (`AgvnNovelEngine`). Cả chín đang chạy bằng
Windows, đã có sẵn tiếng Nhật và phím đọc truyện. Trong 360 sổ của nhóm có 2 game Artemis, 1 YU-RIS, 1 AliceSoft, không có game
nào của các loại khác. Vì vậy **chưa dựng engine nào**; bảng này để khi cần thì biết lấy gì.

| Loại | Engine mã mở (xem ngày 29/12/2026) | Giấy phép | Android | Khi cần thì |
|---|---|---|---|---|
| AliceSoft, tệp `.ald`, `System40.ini` | `kichikuou/xsystem35-sdl2` 2.21.0; dự án ghi 68 trong 80 game chạy trọn | GPL 2 hoặc mới hơn | có, từ Android 5, SDL3 | **làm trước:** chín nhất. Dự án nhận game bằng tệp nén hoặc ảnh đĩa, app phải chỉ thẳng thư mục game |
| AliceSoft, tệp `.afa`, `AliceStart.ini` | `nunuhara/xsystem4` 1.0.0; 56 trong 81 game, không có game sau Rance X | GPL 2 hoặc mới hơn | không nhắc tới | để Windows |
| YU-RIS | `NotFaceGUI/yuris-kernel` 0.6.2 | GPL 3 hoặc mới hơn | có, Android 7, thư viện `.so` với vỏ Java mỏng, phim qua FFmpeg | **làm thứ hai:** save ở `save/` trong thư mục game, thử xem có dùng chung với Windows được không |
| Artemis | `SIRENA-Core/artemis-compat`, chưa có bản phát hành | GPL 3 | dựng ra `libartemis.so` cho arm64 | đợi bản phát hành đầu tiên; nhóm gặp loại này nhiều nhất |
| Siglus, RealLive | `xmoezzz/siglus_rs` 1.1.0 | MPL 2 | có arm64 | khi có game thật. Game Siglus có khoá: engine tự dò khoá, đo xem mất bao lâu trên điện thoại |
| BGI | `xmoezzz/ethornell-rs`, `Cytlan/openbgi` (gắn vào exe, vẫn cần Windows) | chưa xem | chưa rõ | để Windows |
| CatSystem2 | `Alphaly2K/KatzeSystem2` và vài dự án nhỏ, chưa cái nào nói chạy trọn game | chưa xem | chưa rõ | để Windows |
| Majiro | `luoyily/Re_Majiro_` | chưa xem | chưa rõ | để Windows |
| LiveMaker | `GeMu404/livenyan`, cho Linux | chưa xem | không | để Windows |

- **Thế nào là cần thật:** ít nhất ba game khác nhau của cùng một loại mà khách hỏi tới hoặc nhóm nhận làm, và Windows chạy chậm
  hay lỗi. Ba game đó cũng là ba game để thử.
- **Giữ đường Windows:** người chơi tự chọn "Chạy nhẹ" trong "Cách chạy", app không tự chọn. Bản dịch nằm trong exe hay DLL thì
  engine ngoài không thấy, game hiện chữ gốc hoặc dừng: app phải nói trước điều này, như với NScripter.
- **Cách làm một gói:** [`thanh-phan-tai-khi-can.md`](./thanh-phan-tai-khi-can.md), mục "Khung chung cho một engine tải khi cần".

## Game Flash bằng Ruffle (29/12/2026, đang tắt)

Game là tệp `.swf` chạy ở "Chạy nhẹ" bằng Ruffle 0.8.0, gói web tự đặt của dự án đó, trong cùng WebView với game HTML. Ruffle
là thành phần tải khi cần (10,2 MB); chưa đưa lên Releases thì `AgvnRuffle.PART` có dung lượng 0 và không gì đổi: thư mục chỉ
có `.swf` vẫn không thêm được, như trước. Các bước bật: [`thanh-phan-tai-khi-can.md`](./thanh-phan-tai-khi-can.md).

- **Nhận game** (`AgvnFlashGame`): thư mục không thuộc engine nào khác, có tệp `.swf` thật ở ngay trong đó. Nhiều tệp thì chọn
  theo thứ tự: tệp mà trang HTML bên cạnh mở, tệp trùng tên exe, `main` / `index` / `game` / `start`, rồi tệp lớn nhất. Game
  Adobe AIR không nhận. Có exe thì game vẫn mở bằng Windows như cũ, "Chạy nhẹ" nằm trong "Cách chạy".
- **Chạy:** trang `assets/agvn/flash.html` do app phục vụ trong thư mục game, tệp của Ruffle ở `/__agvn/ruffle/`. Lần đầu app hỏi
  tải, giải nén vào `files/ruffle` rồi mở game. Chữ không kèm phông thì vẽ bằng phông của máy.
- **Phím:** bộ phím 2D (mũi tên, Z, X, C, Shift, Enter, Space, Esc). Chạm là chuột trái. Nút chuột trên màn hình chưa có tác dụng.
- **Save:** Ruffle giữ trong localStorage, nên có tệp save và xuất, nhập như game HTML khác (`AgvnHtmlStore`).
- **Nhật ký:** cảnh báo và lỗi của Ruffle vào "Gửi nhật ký" như lỗi trang.
- **Giới hạn của Ruffle 0.8.0:** ActionScript 1/2 gần đủ (99% ngôn ngữ, 82% API); ActionScript 3 còn thiếu (90%, 82%). Mạng bị chặn
  như mọi game web. Exe gộp sẵn Flash Player (projector) không có tệp `.swf` rời thì chưa mở được ở đây.
- **Đã thử trên máy tính:** trang chạy trong trình duyệt thật với một Ruffle giả (`flash_cases.js`): nạp, phím, save. **Chưa thử với
  Ruffle thật.**

## Dữ liệu riêng của plugin MV/MZ (09/10/2026)

Anh Sơn báo ngày 09/10/2026: game RPG Maker MV chơi bình thường, tới lúc mở một thành tựu thì dừng ở màn lỗi "Error:
Cannot write save/fileMy Plugin Data.rpgsave". Lỗi có từ bản 0.1.24 (mã 26), bản đầu đưa save ra file.
- **Nguyên nhân:** plugin lưu dữ liệu riêng bằng mã là chữ (`StorageManager.save('My Plugin Data', ...)`), thường tự
  đặt tên file bản PC (`localFilePath`) và khoá trình duyệt (`webStorageKey`).
  - `html-compat.js` chỉ đặt tên file cho mã là số, nên ra `fileMy Plugin Data.rpgsave` và bỏ qua tên plugin đặt.
  - `AgvnHtmlSaves` chỉ nhận chữ a–z, số, `_` và `-`, nên từ chối dấu cách. Lỗi ném ra từ lệnh của plugin, không ai bắt,
    nên game dừng. Lần mở sau, plugin đọc không được dữ liệu và tự đưa về rỗng.
- **Sửa (mọi game):**
  - Mã không phải số lấy đúng tên file bản PC: đường `localFilePath` trả về, bỏ thư mục `save` (`pcFile` trong
    `html-compat.js`). Tên đó không dùng được thì là `file<mã>.rpgsave`, ký tự lạ đổi thành `_`. Ô save số giữ tên
    cũ. MZ cũng vậy, theo `filePath`: `StorageManager.saveObject('My Data', ...)` ra `My Data.rmmzsave`.
  - Luật tên file (`AgvnHtmlSaves.FILE`, `html-compat.js` dùng đúng luật đó): chữ mọi thứ tiếng, số, dấu cách,
    `_ . ( ) [ ] -`, tới 60 ký tự; không thư mục, không ký tự Windows cấm. 60 ký tự để tên file cả đuôi `.agvn-part`
    lúc ghi vẫn dưới 255 byte.
  - Dữ liệu riêng của plugin không ghi được ra file thì vào bộ nhớ trình duyệt, theo khoá của plugin, và game chạy tiếp.
    Lần đọc sau lấy lại từ đó, rồi ghi ra file khi được. Ô save số không ghi được vẫn báo lỗi như trước (MV báo lưu
    thất bại).
  - **MV, mã là số nhỏ hơn -1 (sau bản 0.1.148):** cũng là dữ liệu riêng của plugin, chỉ -1 là cài đặt của game. Tới
    0.1.148 mọi số âm đều vào `config.rpgsave`: plugin giữ cờ chung mọi ván (`-15`, trên PC là `kns_global.rpgsave`) lưu
    cùng mỗi lần lưu game, nên âm lượng và "luôn chạy" về mặc định ở lần mở sau, còn đổi cài đặt thì mất cờ của plugin
    (báo cáo 11/12/2026).
    - Tên file là tên bản PC (`localFilePath`). Plugin không đặt tên thì engine trả `config.rpgsave` cho mọi số âm, nên
      app cho nó file riêng `file<mã>.rpgsave` (`file-15.rpgsave`), và khoá riêng khi phải vào bộ nhớ trình duyệt.
    - Dữ liệu plugin bản cũ đã ghi vào `config.rpgsave` vẫn đọc được, và được chép ra file riêng ngay lần đọc đầu. Chỉ
      nhận khi file đó không phải cài đặt: cài đặt của MV luôn có `alwaysDash` và `bgmVolume`.
  - **Plugin đọc dữ liệu riêng ngay lúc các plugin đang nạp (29/12/2026):** trên PC đó chỉ là đọc một file. Trong trình
    duyệt, khoá save của MZ có mã game lấy từ `data/System.json`, tệp chỉ có sau khi plugin nạp xong, nên game dừng ngay
    lúc mở: "Cannot read properties of null (reading 'advanced')". Nay save ra file có hiệu lực trước plugin đầu tiên (cả
    MV), mã game được đọc riêng cho câu hỏi đó, và chưa có save thì plugin nhận lỗi "Savefile not found" như trên PC.
  - Không đổi `path.join` cho giữ dấu `/` cuối như Node. Plugin tự ghi file bằng `fs` đang để dữ liệu trong trình duyệt
    theo đường cũ (`/savemydata.json`); đổi thì dữ liệu đó không đọc lại được.
- **Thử máy:**
  1. Bật plugin thử trong báo cáo (`My Plugin Data`, file `mydata.rpgsave`, khoá `Khoá riêng`) ở một game MV: vào bản
     đồ không có màn lỗi; có `www/save/mydata.rpgsave`; thoát app mở lại, logcat đếm tiếp (2, 3…), không về 1.
  2. Chép `www/save/mydata.rpgsave` sang bản PC của game: PC đếm tiếp, và ngược lại. "Xuất save" có file này.
  3. Đổi tên file trong plugin thử thành `my data (1).rpgsave`: vẫn ghi được.
  4. Ô save số như cũ: `file1.rpgsave`, `global.rpgsave`, `config.rpgsave`; save cũ trên máy tải được.
  5. Game MZ có plugin gọi `StorageManager.saveObject('My Data', {...})`: có `save/My Data.rmmzsave`, không "Cannot
     write".
  6. Thư mục game không ghi được: mọi thứ ở bộ nhớ trình duyệt như trước, không màn lỗi.
  7. Game MV có plugin lưu bằng số âm (`KNS_GlobalInfo`, `AnotherNewGame`...): đổi âm lượng BGM, lưu game, thoát, mở
     lại: âm lượng như đã đặt, cờ của plugin còn. `www/save` có cả `config.rpgsave` lẫn file riêng của plugin.

## Game RPG Maker MZ đứng ở cảnh đầu (bản 0.1.25)

Anh Sơn báo 07/10/2026 (POCO F8 Pro, bản 0.1.24): mọi game MZ "Chạy nhẹ" đứng ở cảnh đầu (màn đen, logo), chạm không
đi tiếp, và không có lỗi nào nên "Tự sửa lỗi" không biết.

- **Vì sao:** MZ chỉ cập nhật cảnh khi cửa sổ đang được chọn (`SceneManager.isGameActive` hỏi
  `window.top.document.hasFocus()`), như game trên PC đứng chờ khi người chơi chọn cửa sổ khác. Từ Android 9, ở chế độ
  chạm không view nào tự có focus, và chạm vào WebView cũng không cho focus, nên trang luôn trả lời "không được chọn":
  game vẫn vẽ nhưng cảnh không chạy tiếp. MV không hỏi điều này nên không bị.
- **Sửa:**
  - `html-compat.js` (mục 7): trang được coi là "đang được chọn" khi đang hiện (`document.hasFocus()` theo
    `document.visibilityState`). Hàm của MZ, cả khi plugin bọc lại, và plugin nào hỏi `hasFocus` đều theo đó, từ trước
    khi script đầu tiên của game chạy. Rời app thì trang ẩn và game vẫn dừng như trước.
  - `AgvnHtmlTyping`: WebView nhận focus khi game mở và mỗi lần cửa sổ có lại focus (đóng hộp thoại, kéo thanh thông
    báo, quay lại từ app khác), trừ lúc ô gõ chữ đang giữ để mở bàn phím ảo. Phím của bàn phím rời và tay cầm nhờ vậy
    tới được trang.
  - Không thêm bộ dò "cảnh đứng" cho "Tự sửa lỗi": sau khi sửa, `isGameActive()` chỉ còn sai khi plugin của game cố ý
    dừng cảnh (ví dụ lúc chiếu phim), nên bộ dò sẽ báo nhầm cho game đang chạy tốt.
  - Test: `tools/agvn/tests/html_focus_sim.js` chạy vòng cảnh của MZ trên trang không có focus (trước khi sửa: cảnh
    không chạy).
- **Thử máy:**
  1. Một game MZ bất kỳ: tự qua màn giới thiệu tới màn tiêu đề mà không cần chạm; vào chơi, lưu, tải được.
  2. Có bật nhật ký (DevTools): `SceneManager.isGameActive()` là `true` khi game đang hiện. Về màn hình chính thì game
     dừng (tiếng tắt, cảnh không chạy), quay lại thì chạy tiếp.
  3. Game MZ có ô nhập tên: bấm ⌨ rồi gõ: chữ vào ô, game vẫn chạy trong lúc gõ. Đóng bàn phím rồi bấm phím rời hay tay
     cầm: game nhận phím.
  4. Mở menu Chạy nhẹ (nút Quay lại) rồi đóng: game chạy tiếp, phím rời vẫn tới game.
  5. Hồi quy: game MV (tiếng, khung hình, save) và game Tyrano vẫn như cũ.

## Plugin dùng `process` của NW.js (bản 0.1.26)

Anh Sơn báo 07/10/2026 (POCO F8 Pro, bản 0.1.25): game RPG Maker có plugin đọc `process` ngay lúc nạp file (ví dụ
plugin sao lưu thư mục `data`: `path.dirname(process.mainModule.filename)`) dừng ở màn đen với chữ "ReferenceError /
process is not defined", và "Tự sửa lỗi" không biết game dừng vì đâu.

- **Vì sao:** `html-compat.js` có `require('fs'/'path'/'nw.gui'/'os')` nhưng không có `process`, để engine không tưởng
  mình chạy trên NW.js (`Utils.isNwjs()` hỏi `typeof process === "object"`) mà bỏ đường save của trình duyệt. Plugin
  viết cho NW.js thấy `require` nên dùng tiếp `process` và lỗi. Lỗi lúc nạp không qua `SceneManager.catchException`:
  MZ (`main.js`) giữ lỗi đầu tiên, nạp xong thì chỉ hiện màn lỗi và không chạy cảnh đầu. MV chạy tiếp, với plugin đó
  chạy dở.
- **Sửa (`html-compat.js`):**
  - `process` là một hàm, không phải object: `Utils.isNwjs()`, `main.js` và plugin nào thử `typeof process === "object"`
    vẫn thấy trình duyệt, nên save vẫn qua `AgvnSaves`. Có `mainModule.filename` (`/index.html`: thư mục `/` là thư mục
    game, như với `fs` và `path`), `platform` (`android`), `cwd()` (`/`), `env` (rỗng), `argv`, `versions` (không có
    `node` hay `nw`), `execPath`, `on`/`once`/`off`... (không làm gì, trả lại `process`), `exit` (không làm gì, như
    `nw.App.quit`), `nextTick`, `memoryUsage`, `stdout`/`stderr.write`.
  - `fs` có thêm `copyFileSync`, `renameSync`, `appendFileSync`, `rmSync`, `rmdirSync`, `lstatSync`, `accessSync` và
    bản bất đồng bộ. Bản chép được ghi vào localStorage như mọi file plugin ghi; `readdirSync` vẫn trả rỗng nên plugin
    sao lưu cả thư mục không chép gì.
  - Lỗi đầu tiên lúc nạp script được giữ kèm tên file và dòng. Khi MZ hiện màn lỗi mà chưa có cảnh nào chạy, lỗi đó vào
    `__agvnFatal` để "Tự sửa lỗi" nói được game dừng vì plugin nào. Game MV chạy tiếp sau lỗi đó nên không bị coi là
    dừng. App đọc `__agvnFatal` mỗi 2 giây (trước là 5), để người chơi thoát ngay khi thấy màn lỗi vẫn được hỏi, và để
    hiện thanh "Chạy bằng Windows" / "Gửi nhật ký" ngay trên game (`AgvnHtmlStop`).
  - Cần để ý: plugin chỉ thử `typeof process !== "undefined"` để biết có phải NW.js không giờ sẽ đi đường PC, dùng
    `fs`/`path` của app. Cách thử phổ biến (`Utils.isNwjs()`, `typeof process === "object"`, `process.versions.nw`)
    vẫn đi đường trình duyệt.
  - Test: `tools/agvn/tests/html_compat_sim.js` (plugin thử của báo cáo, các hàm `fs` mới), `html_load_error_sim.js`
    (lỗi lúc nạp ở MZ và MV). Cả hai không qua với `html-compat.js` của bản 0.1.25.
- **Thử máy:**
  1. Plugin thử (trong báo cáo) bật trong `plugins.js` của một game MZ và một game MV: game vào màn tiêu đề, không có
     màn lỗi; logcat có `[THU] base=/ platform=android cwd=/`.
  2. DevTools: `typeof process` là `"function"`, `Utils.isNwjs()` là `false`; MZ: `StorageManager.isLocalMode()` là
     `false`.
  3. Lưu ván: có `save/file1.rmmzsave` (MZ) hay `save/file1.rpgsave` (MV); save cũ trên máy tải được.
  4. Plugin cố tình lỗi khi nạp (`khongCo.x = 1;` ở đầu file) trong game MZ: vẫn hiện màn lỗi như cũ; thoát game sau
     vài giây, "Tự sửa lỗi" hiện `ReferenceError: khongCo is not defined (<tên file>.js:1)`.
  5. Hồi quy: game không dùng `process` không đổi gì (tiếng, khung hình, save, "Thoát game").

## Game Godot 4.0–4.4 Chạy nhẹ (bản 0.1.28)

Sau nhật ký Train45 ngày 07/10/2026 (game Godot qua Wine khựng 1–10 giây), anh Sơn bảo làm mọi cách để game chạy mượt
nhất. Game Godot 4.3 và 4.4 trước đây luôn chạy bằng Windows, chậm như vậy.

- **Vì sao chưa chạy được:**
  - Godot 4.3 và 4.4 mặc định xuất script dạng mã nhị phân phiên bản 100. Godot 4.5 đổi sang phiên bản 101 và chỉ
    đọc bản đó ("Binary GDScript is not compatible with this engine version").
  - Godot 4.0–4.3 ghi danh sách class của game (`class_name`, trong `.godot/global_script_class_cache.cfg`) thiếu
    hai mục mà Godot 4.4 trở lên đòi. Godot 4.7 bỏ qua mọi class trong danh sách đó, nên script dùng class của game
    bị lỗi. Lỗi này có cả ở game Godot 4.0–4.2 vốn đã Chạy nhẹ được.
- **Sửa (engine, `scripts/agvn/godot/patches`):**
  - `0003`: đọc cả script phiên bản 100. Đã so mã đọc của Godot 4.3, 4.4.1 và 4.7.2. Hai bản chỉ khác ở đầu file
    (thêm một số không dùng) và mã loại token: Godot 4.5 chèn `...` vào trước `:`, nên từ `:` trở đi mã của bản cũ
    nhỏ hơn 1. Mọi loại token của 4.4 đã được đối chiếu đúng với loại cùng tên ở 4.7. Phần đọc tên, hằng số
    (`decode_variant`), dòng và cột vẫn như 4.4.
  - `0004`: class thiếu hai mục `is_abstract` và `is_tool` vẫn được nhận, hai mục đó coi là `false`, giống Godot 4.3.
  - Đã kiểm thêm trong mã của Godot 4.7: gói `.pck` kiểu cũ (format 2, của Godot 4.0–4.4) và cache UID vẫn đọc như
    trước; scene và resource dạng nhị phân chỉ bị từ chối khi mới hơn engine.
  - Thư viện mới xuất đúng 1022 hàm như bản trước. Chỉ 6 file của Godot được biên dịch lại.
- **Trong app:** `AgvnGodotLight.fit` nhận script phiên bản 100 (`OLD_TOKENS`), cùng 101.
  - Game Godot 4.3, 4.4 thêm mới được đặt Chạy nhẹ lúc nhập.
  - Game đã nhập mà chưa chọn cách chạy tự chuyển ở lần mở tiếp theo.
  - Game đã đặt "Chạy bằng Windows" giữ nguyên. "Tự sửa lỗi" và hộp hỏi khi game chậm đề nghị "Chạy nhẹ" cho game đó.
  - Phiên bản script lạ (không phải 100, 101) vẫn chạy bằng Windows (`UNKNOWN_SCRIPTS`).
- **Không chắc chắn:** game Godot 4.0–4.4 chạy trên engine 4.7, không phải engine của chính game. Godot giữ tương thích
  giữa các bản 4.x nên phần lớn game chạy được, nhưng game dựa vào hành vi đã đổi có thể lỗi riêng.
  - Game dừng trước khi hiện hình: hộp "Game chưa mở được" nói lý do, kèm nút "Chạy bằng Windows".
  - Game vẫn chạy nhưng lỗi: "Tự sửa lỗi" có cách "Chạy bằng Windows".
- **Thử máy:** một game Godot 4.3 hoặc 4.4 (game xuất mặc định có file `.gdc`), thêm một game 4.0–4.2 dùng
  `class_name` nếu có.
  1. Thêm game: game được đặt Chạy nhẹ. `adb logcat -s AGVN` có `Godot 4.x.y game ... on Chạy nhẹ`, không có
     `goes to Wine`.
  2. Game vào màn tiêu đề và chơi được 10 phút. `godot.log` không có "Binary GDScript is not compatible", không có
     "Identifier ... not declared" hay "Could not find type".
  3. Game 4.3/4.4 đã nhập trước khi cập nhật:
     - chưa chọn cách chạy: lần mở tiếp theo tự Chạy nhẹ;
     - đã đặt "Chạy bằng Windows": "Tự sửa lỗi" → "Game chậm, giật, lag" có cách "Chạy nhẹ" đầu tiên. Thử cách đó:
       game mở bằng Godot cho Android.
  4. So với khi chạy bằng Windows: thời gian vào game, các lần khựng, RAM (`dumpsys meminfo com.agvn.player:godot`).
  5. Save khi chạy bằng Windows vẫn thấy khi Chạy nhẹ, và ngược lại.
  6. Hồi quy: Party Me (Godot 4.6) vẫn Chạy nhẹ như cũ. Game Godot 3 và game Godot C# vẫn chạy bằng Windows.

## Bộ phím chỉnh sẵn tới được game (bản 0.1.29)

Anh Sơn báo ngày 07/10/2026: chỉnh bộ phím "Nym" ở màn chỉnh phím của Winlator rồi vào game thì game không có phím.

Có hai chỗ app làm mất bộ phím đã chỉnh, và một trạng thái giữ phím ẩn:
- **Chỉnh từ trong game Windows** (menu bên trái → Điều khiển → ⚙, hay hộp "Điều khiển"): khi quay lại game, phím
  biến mất. Lỗi có từ Winlator gốc. Lúc quay lại, Winlator ẩn bộ phím rồi dựng lại danh sách hồ sơ, chọn theo bộ phím
  đang hiện. Lúc đó không còn bộ nào hiện, nên danh sách chọn "Tắt" và game chạy tiếp không có phím. Giờ màn chỉnh
  phím báo lại hồ sơ đang mở lúc đóng (`MainActivity.agvnReturnProfile`). Game hiện lại hồ sơ đó, kèm phần vừa chỉnh,
  và nhớ nó cho game (`XServerDisplayActivity.agvnShowEditedControls`).
- **Game "Chạy nhẹ"** (Ren'Py, RPG Maker, Godot, HTML) bỏ qua mục "Cấu hình phím ảo" trong cài đặt game. Game luôn
  dùng bộ phím AGVN theo loại game, nên bộ phím làm ở màn "Điều khiển" không bao giờ tới game.
  - Giờ bộ phím của game bắt đầu từ hồ sơ được chọn (`AgvnLightPick`). Chỉ nút và D-pad dùng được; cần analog và
    vùng chạm thì không, vì game "Chạy nhẹ" không có chuột ảo.
  - Bộ phím riêng sửa trong game (✎) vẫn được dùng nếu nó được làm từ hồ sơ đang chọn (`layoutBase.<game>` trong
    `agvn-light.properties`). Chọn hồ sơ khác thì game dùng hồ sơ mới.
  - "Mặc định" trong lúc sửa đưa phím về hồ sơ đang chọn.
  - "Tắt" mở game với phím ẩn. Để "Tự động" thì như trước: bộ phím AGVN theo loại game.
- **Phím đã ẩn** (👁 Ẩn) giữ ẩn ở mọi lần mở sau. Giờ chọn một bộ phím cho game trong cài đặt (trừ "Tắt") thì bộ phím
  hiện lại, ở cả game Windows lẫn "Chạy nhẹ".

- **Thử máy:**
  1. Game Windows: menu bên trái → Điều khiển → ⚙ → sửa một hồ sơ (thêm một nút) → quay lại game. Bộ phím vừa sửa hiện
     ngay, có nút mới. Thoát rồi mở lại game: vẫn bộ phím đó.
  2. Ở màn "Điều khiển" ngoài thư viện, tạo một hồ sơ có vài nút và D-pad. Vào cài đặt một game "Chạy nhẹ" (RPG Maker
     hoặc Ren'Py) → Điều khiển → "Cấu hình phím ảo" chọn hồ sơ đó. Mở game: thấy đúng các nút và D-pad đó, bấm được.
  3. Ở game đó, ✎ sửa một phím rồi "Xong". Mở lại game: thấy phím đã sửa. Đổi "Cấu hình phím ảo" sang hồ sơ khác:
     game dùng hồ sơ mới. Đổi về "Tự động": game dùng bộ phím AGVN như trước.
  4. Ẩn phím bằng 👁 trong một game, thoát. Chọn một bộ phím cho game đó trong cài đặt rồi mở game: phím hiện.
  5. Hồi quy: game "Chạy nhẹ" không chọn gì (Tự động) vẫn dùng bộ phím AGVN và bộ phím riêng đã sửa trước đây.

Anh Sơn báo lại ngày 09/10/2026: chỉnh bộ phím ở màn "Điều khiển", chọn nó trong cài đặt game, vào game vẫn mất.
- **Cập nhật app chép đè bộ phím:** Winlator gốc chép lại các hồ sơ đi kèm (RTS, Template (12 buttons), Virtual
  Gamepad, PC Gamepad) đè lên hồ sơ cùng id và cùng tên ở mỗi bản mới. Phím sửa trong các hồ sơ đó mất ở lần cập nhật
  sau, mà AGVN cập nhật nhiều lần mỗi ngày. Giờ cập nhật không chép đè nữa
  (`InputControlsManager.copyAssetProfilesIfNeeded`). Các hồ sơ này không đổi từ lúc tách nhánh.
- **Game "Chạy nhẹ" giữ bộ phím riêng cũ hơn:** bộ phím riêng sửa trong game (✎) được dùng khi nó làm từ hồ sơ đang
  chọn, kể cả khi người chơi sửa hồ sơ đó ở màn "Điều khiển" sau đó. Giờ app nhớ lúc lưu bộ phím riêng (`layoutAt.<game>`).
  Hồ sơ được lưu sau lúc đó thì game dùng hồ sơ (`AgvnLightPick.ownIsNewest`). Bộ phím AGVN còn nguyên như lúc cài
  (còn `agvnLayoutVersion`) không tính, vì bản cập nhật có thể ghi lại nó.
- **Thử máy:**
  1. Sửa phím của "PC Gamepad" ở màn "Điều khiển", chọn nó cho một game Windows, mở game: thấy phím đã sửa. Cập nhật
     app lên bản mới rồi mở lại game: phím đã sửa vẫn còn.
  2. Game "Chạy nhẹ" đã có bộ phím riêng (✎) làm từ hồ sơ X. Sửa X ở màn "Điều khiển", mở game: thấy X vừa sửa. ✎ sửa
     thêm trong game, mở lại: thấy bộ vừa sửa trong game.

## Bộ phím ảo của mỗi game: Sửa, Lưu, Tải (bản 0.1.56)

Anh Sơn báo ngày 19/10/2026: chỉnh bộ phím ở ngoài, vào game không chọn được bộ đó, hoặc mất luôn bộ đã chỉnh. Anh muốn
mỗi game có chỗ đặt phím ảo và chỗ tải: "set - lưu - tải".

- **Vì sao không chọn được hay mất:**
  - Game Windows: chọn bộ phím ở menu bên trái trong game chỉ đổi phím cho lần chơi đó. Mở lại thì game về bộ cũ.
  - Game Windows: ✎ Sửa trên một bộ không phải của riêng game thì chép bộ đó đè lên bộ riêng cũ của game (mỗi game chỉ
    có một bản). Phím đã chỉnh trước đó mất.
  - Game Windows: danh sách bộ phím chỉ đọc một lần lúc mở game. Bộ lưu ở chỗ khác lúc game đang chạy không có trong
    danh sách.
  - Game "Chạy nhẹ": trong game không có chỗ chọn bộ phím. Phím sửa trong game (✎) gắn với bộ đang chọn trong cài đặt.
    Đổi bộ trong cài đặt thì phím đã sửa không được dùng nữa, và không có cách lấy lại.
- **Từ bản 0.1.55, hộp "Bộ phím ảo"** (`AgvnKeySetDialog`): nút 🗂 trên thanh trên cùng của mọi game, và dòng
  "🗂 Bộ phím: tải, lưu" trong menu ☰ của game "Chạy nhẹ".
  - **Tải:** chạm tên một bộ. Game dùng bộ đó ngay và ở mọi lần mở sau, như chọn trong cài đặt game (`controlsProfile`).
    App bỏ `agvnControlsAuto` để AGVN không tự đổi bộ lúc mở game, và bỏ `agvnControlsHidden` để phím hiện.
  - **💾 Lưu…:** lưu phím đang dùng thành một bộ có tên (gợi ý tên game).
    - Mỗi bộ là một hồ sơ điều khiển (`files/profiles/controls-<id>.icp`, `AgvnKeySets`), nên có ở mọi game, ở màn
      "Điều khiển" và ở "Cấu hình phím ảo" trong cài đặt game.
    - Trùng tên một bộ của người chơi thì app hỏi trước khi ghi đè. Bộ của AGVN không bao giờ bị ghi đè: bộ mới được
      lưu thành "… (1)".
    - Phím của game "Chạy nhẹ" được lưu đủ các trường mà game Windows cần để mở bộ (`toggleSwitch`, `iconId`).
  - **✎ Sửa:** sửa phím ngay trên màn game, như nút ✎.
  - **⋮ cạnh mỗi bộ của người chơi** (sau bản 0.1.148, `AgvnKeySetMenu`): gửi, đổi tên, xóa. Bộ của AGVN không có nút này.
    - **Gửi cho bạn bè** mở bảng chia sẻ của Android với file `<tên bộ>.icp` (chép tạm trong cache của app, qua
      FileProvider). Màn "Điều khiển" cũng có nút này; "Xuất" ở đó vẫn chỉ chép file vào thư mục của app.
    - Bạn bè mở file bằng "Điều khiển" → "Nhập". Trùng tên một bộ đang có thì bộ mới thành "… (1)": hai người chơi cùng
      một game hay đặt cùng tên, trước đây bộ nhập vào chiếm chỗ bộ cũ trong danh sách. File không có phím thì app báo
      không nhập được (`AgvnKeySetFiles.received`).
    - **Đổi tên:** trùng thì thêm số. File giữ nguyên ngày giờ, nếu không thì game "Chạy nhẹ" có phím riêng làm từ bộ đó
      sẽ tưởng bộ vừa được sửa và cất phím riêng đi (`AgvnLightPick.ownIsNewest`).
    - **Xóa:** hỏi trước, không xóa bộ mà game đang mở dùng. Game khác đang dùng bộ đã xóa thì lần mở sau dùng bộ AGVN
      theo loại game (`AgvnKeySetFiles.gone`); trước đây game Windows như vậy mở lên không có phím nào. Game nhớ bộ phím
      bằng số, nên số của bộ đã xóa (ở đây hay ở "Điều khiển") không cấp lại cho bộ mới nào: app ghi số cao nhất đã xóa
      vào `files/agvn-key-sets.properties` (`AgvnKeySetFiles.nextId`). Trước đây game khác mở lên bằng phím của bộ mới.
- **Game Windows:**
  - Chọn bộ ở menu bên trái giờ được nhớ cho game (`AgvnControlsSets.sidebarPicked`). Chọn "Tắt" ở đó thì như 👁 Ẩn: bộ
    của game vẫn giữ.
  - ✎ Sửa luôn tạo bản mới ("Tên game (1)"...). Bản riêng cũ vẫn là một bộ để tải lại (`AgvnControlsFork.editable`).
    Rời ✎ mà không đổi gì thì bản mới bị xoá như trước.
  - Mở menu bên trái hay hộp 🗂 thì app đọc lại danh sách nếu thư mục hồ sơ đã đổi (`AgvnControlsSets.refresh`).
  - Bộ mang tên game là bộ riêng của game: sửa phím trong game đổi luôn bộ đó. Muốn giữ một bản cố định thì lưu với tên
    khác.
- **Game "Chạy nhẹ":**
  - Tải một bộ trong game ghi lựa chọn vào file `.desktop` của game (`AgvnDesktopExtras`), vì game chạy ở tiến trình
    riêng.
  - Phím riêng sửa trong game không bị bỏ nữa. Game chuyển sang bộ khác khi người chơi tải bộ khác trong game, chọn bộ
    khác trong cài đặt, hoặc lưu lại bộ đang chọn ở chỗ khác. Lúc đó app lưu phím riêng thành bộ mang tên game trước
    (`AgvnLightSets.keep`) và báo "Phím đã sửa trước đây của game được giữ thành bộ phím …". Đã có bộ đúng các phím đó
    thì app không lưu thêm.
- **Test:** `AgvnKeySetsTest`, `AgvnKeySetFilesTest`, `AgvnDesktopExtrasTest`,
  `AgvnLightToolsTest.settingsLiveInAFileEveryProcessReads`.
- **Thử máy:**
  1. Game Windows: ✎ sửa phím (thêm một nút) → Xong. 🗂 → 💾 Lưu… đặt tên "Thử A" → Lưu. 🗂 → chạm "AGVN · Máy tính":
     phím đổi ngay. Thoát, mở lại: vẫn "AGVN · Máy tính". 🗂 → chạm "Thử A": có lại nút vừa thêm.
  2. Game Windows: menu bên trái → chọn một bộ khác trong danh sách → đóng menu. Thoát, mở lại: vẫn bộ đó.
  3. Game Windows đã có bộ riêng (tên game): 🗂 → tải "AGVN · RPG", ✎ sửa một nút → Xong. 🗂 có cả bộ tên game cũ lẫn
     "Tên game (1)". Tải bộ cũ: đúng phím cũ.
  4. Game "Chạy nhẹ" (RPG Maker hoặc Ren'Py): ✎ sửa phím → Xong. ☰ → 🗂 Bộ phím → 💾 Lưu… đặt tên "Thử B". Mở một game
     Windows: 🗂 có "Thử B", tải được, các nút bấm được.
  5. Game "Chạy nhẹ" đã sửa phím trong game. Ngoài thư viện: cài đặt game → Điều khiển → "Cấu hình phím ảo" chọn một bộ
     khác → mở game. App báo phím cũ được giữ thành bộ tên game, game dùng bộ vừa chọn, 🗂 có bộ tên game và tải lại
     được.
  6. Game "Chạy nhẹ": 🗂 → tải một bộ: phím đổi ngay. Thoát, mở lại: vẫn bộ đó.
  7. 🗂 → ⋮ cạnh một bộ, ở một game Windows và một game "Chạy nhẹ":
     - "Gửi cho bạn bè" mở bảng chia sẻ, gửi được qua ứng dụng nhắn tin; ở máy kia, "Điều khiển" → "Nhập" file đó thì có
       đủ phím. Nút này ở màn "Điều khiển" gửi bộ đang chọn;
     - "Đổi tên": danh sách và menu bên đổi theo; ✎ sửa một nút của bộ đó rồi mở lại 🗂 vẫn là tên mới;
     - "Xóa" bộ đang dùng: app bảo tải bộ khác trước. Xóa một bộ khác: mất khỏi danh sách; game Windows từng chọn bộ đó mở
       lên có phím của AGVN, kể cả khi vừa lưu thêm một bộ mới sau lúc xóa.
  8. Hồi quy: game chưa chọn gì vẫn dùng bộ AGVN theo loại game. 👁 Ẩn vẫn giữ ẩn ở lần mở sau. ✎ rồi Xong mà không đổi
     gì thì không có bộ mới.

## Game NW.js dạng trang chạy nhẹ (bản 0.1.42)

Anh Sơn báo ngày 14/10/2026: Love My Back (`僕と両想いのオタク女子`, game NW.js: `index.html`, `script.js` 8 MB,
`asset/`, chưa rõ engine) trên realme RMX2103 (Adreno 610) đen màn hình 5 lần liền, cả trước lẫn sau khi đổi tên exe.
Qua Wine, NW.js vẽ bằng Chromium trên DXVK: thiết bị Direct3D 11 có, nhưng DXVK không lần nào tạo swapchain (không có
dòng `Presenter: Actual swap chain properties`), app và game dùng 2 GB RAM. Game MV trên OPPO CPH2333 (cùng Adreno 610)
chỉ 1/4 lần có swapchain. Cùng game đó, JoiPlay mở như một trang web.

- **Game nào (`AgvnNwjsGame`):** engine chưa rõ (`UNKNOWN`), cạnh exe có `package.json` mà `"main"` là một trang `.html`
  ngay trong thư mục game (`index.html`, `app://./index.html`, `./game.htm?x`), và đúng là NW.js: `package.json` có
  `"window"`, hoặc cạnh đó có `nw.dll`, `nw_elf.dll`, `nw.pak`, `resources.pak`. Game cần Node thật ở lại Windows:
  `"node-main"`, `"bg-script"`, thư mục `node_modules`, addon `.node` (như greenworks của Steam). Trang nằm ở thư mục
  con (`www/index.html`) cũng ở lại Windows, vì thư mục game là gốc của trang. RPG Maker MV/MZ và Tyrano giữ cách cũ.
- **Khi nào:** thêm game mới thì "Chạy nhẹ" (hộp xem trước, phần "Chi tiết", ghi "Cách chạy: Chạy nhẹ"). Game đã thêm từ trước, chưa
  chọn cách chạy, được chuyển ở lần mở sau, như game Godot (`AgvnNwjsLight`); logcat có `NW.js page game … moves to
  Chạy nhẹ`. Game đã chọn "Chạy bằng Windows" giữ Windows. Game lỗi khi chạy nhẹ: "Tự sửa lỗi" và hộp hỏi khi game tắt
  có "Chạy bằng Windows" như các game HTML khác.
- **Trong WebView:** mọi trang của game nạp `html-compat.js` trước mọi script (cả khi trang không tên `index.html`), với
  `window.__agvnNwjs`: có `require('fs'/'path'/'os'/'nw.gui')`, `process` như game MV, và thêm `nw` (`nw.Window.get()`
  với `on`, `enterFullscreen`, `setAlwaysOnTop`, `reload`..., `nw.App.manifest` đọc `package.json`, `nw.Screen`), cho
  script gọi thẳng `nw` mà không hỏi. Game MV và Tyrano không có `nw` như trước. Save: localStorage của trang, hay file
  ghi qua `fs` (cũng vào localStorage), được chép ra `agvn-page-save.json` (xem "Save, Nhập save và Xuất save" ở phần
  chung, cả cách mang save của bản Windows sang). File trong `save/`, `savedata/` của thư mục game thì `fs` đọc thẳng.
- **`nw.Window.open` (29/12/2026):** trước đây không có, game gọi tới là lỗi "is not a function". Điện thoại chỉ có một
  cửa sổ, nên trang được mở thay chỗ trang đang chạy khi game tự rời cửa sổ của mình trong 10 giây: đóng hoặc ẩn nó
  (`close`, `hide`, `window.close`), hay `package.json` để nó ẩn (`"show": false`) và nó mở trang kia ngay lúc đầu, như
  các trang mở đầu (launcher) vẫn làm. Cửa sổ phụ của một game đang chạy (hướng dẫn, công cụ) không hiện, game chạy
  tiếp, console ghi địa chỉ của nó. Test: `html_nwjs_sim.js`.
- **Game nhiều trang (`AgvnHtmlPages`, 29/12/2026):**
  - Trước đây chỉ trang mở đầu và các trang tên `index.html` có `html-compat.js`: game chuyển sang `game.html` thì từ đó
    `require`, `process`, `nw` không còn, trong khi trên PC trang nào cũng có. Nay mọi trang `.html` của game NW.js và
    Electron đều có, kể cả trang trong `<iframe>`. Game RPG Maker và Tyrano (cả bản đóng bằng Electron) giữ như cũ.
    Trang của game web thường không có lớp này, chỉ có `html-store.js` (save), `html-offline.js` (không đường ra mạng) và
    `html-lines.js` (khung đọc).
  - Chỉ tính lúc trang được mở. Script đọc một trang như văn bản (`fs`, `fetch`, `XMLHttpRequest`) vẫn nhận đúng nội
    dung của game. Trang trên 16 MB (trừ trang mở đầu) được đưa nguyên như trước, không có lớp vá.
  - Địa chỉ thư mục, cho mọi game chạy trong WebView: `/x/` là `x/index.html`, như máy chủ web. `/x` (không có `/` ở
    cuối) mở như một trang thì tự chuyển sang `/x/`, giữ phần `?…` và `#…`. Android không cho app trả lời bằng chuyển
    hướng (mã 3xx), nên câu trả lời là một trang nhỏ tự chuyển. `fs` hỏi một thư mục thì vẫn như trước: đó không phải
    tệp.
- **Tệp và phim của trang (sau bản 0.1.148), cho mọi game web:** trước đây bấm vào không có gì xảy ra.
  - Chọn tệp (`AgvnHtmlPicks`): ô `<input type="file">` mở trình chọn tệp của máy. Trang chỉ nhận tệp người chơi chọn.
  - Tải tệp về (`AgvnHtmlDownloads`, `html-files.js`): game xuất save bằng `<a download>` (`blob:`, `data:`) thì tệp nằm
    ở `save/export` trong thư mục game, không bao giờ ghi đè, và app báo tên cùng chỗ lưu. Không lấy gì từ mạng.
  - Phóng to phim (`AgvnHtmlVideo`): phim phủ kín màn hình, nằm dưới các phím ảo, bấm Back để đóng. Game xin phóng to cả
    trang thì vẫn bị từ chối như trước, vì trang đã đầy màn hình sẵn. Game RPG Maker không có phần này.
  - Test: `AgvnHtmlDownloadsTest`, `tools/agvn/tests/browser/files_cases.js`.
- **Trang không khai màu nền (sau bản 0.1.148, `AgvnHtmlPaper`, `html-paper.js`):** trên máy tính là giấy trắng chữ đen, ở đây
  nền đen nên không thấy chữ. App chỉ đổi nền sau trang sang trắng khi thấy chữ gần đen không có màu, hình hay canvas nào
  phía sau; trang của game giữ nguyên. Test: `tools/agvn/tests/browser/paper_cases.js`.
- **`__dirname`, `__filename` trong trang của game Electron (sau bản 0.1.148, `html-electron.js`):** chỉ thư mục của trang, như
  `fs` hiểu, để `path.join(__dirname, 'data')` tìm ra tệp của game.
- **Trang dàn cho cửa sổ máy tính (sau bản 0.1.148, `AgvnHtmlPcWindow`, `html-window.js`):** game NW.js hay Electron có
  ghi cỡ cửa sổ (`"window"` trong `package.json`, hoặc `new BrowserWindow({width: 1280, height: 720})`) mà trang không
  ghi bề rộng thì bị dàn theo màn điện thoại, chữ đè nhau hoặc tràn. Menu ☰ → "Trang game" có mục dàn trang ở đúng cỡ
  cửa sổ đó rồi thu vừa màn. Trang có `width` hay `initial-scale` trong thẻ viewport thì không có mục này.
  - Mục này đang tắt sẵn cho mọi game, vì chưa thử trên máy thật. Thử đúng rồi thì đổi `AgvnHtmlChoices.WINDOW_ADDED`
    thành `true`: game thêm từ đó về sau được bật sẵn, game đã có giữ như cũ.
  - Test: `AgvnHtmlPcWindowTest`, `tools/agvn/tests/browser/window_cases.js`.
- **Chữ trong khung thoại của game RPG Maker MV/MZ (sau bản 0.1.148, `AgvnHtmlWriting`, `html-writing.js`):** menu ☰ →
  "Chữ và plugin của game" có ba mục cho bản Việt hoá tràn khung, đều tắt sẵn, chỉ áp cho game đó: tự xuống dòng (câu dài
  hơn khung thì sang dòng sau, hết khung thì sang trang; nửa câu còn lại nối với dòng sau khi dòng đó bắt đầu bằng chữ
  thường), chữ to hơn 4 px (kèm tự xuống dòng), phông của máy (thay phông game khi thiếu dấu).
  - Chỉ trong khung thoại: mô tả vật phẩm, lựa chọn, bảng của plugin giữ như cũ.
  - Game có plugin tự xuống dòng (`WordWrap`, `VisuMZ_1_MessageCore`, `YEP_MessageCore`…) thì chỉ còn mục phông.
  - Test: `tools/agvn/tests/browser/writing_cases.js`, `AgvnHtmlPluginsTest`.
- **Nhạc nền vào sớm hơn, game RPG Maker MZ (sau bản 0.1.148, `AgvnHtmlMusic`, `html-music.js`):** mục thứ tư của menu đó,
  tắt sẵn; cách làm và số đo ở `hoc-tu-app-khac.md` mục F5.
- **Game Unity, Godot xuất ra web (sau bản 0.1.148):** các game này trông vào máy chủ web, ở đây là app.
  - Tệp nén `.gz` (`AgvnHtmlGzip`): WebView không tự giải nén thứ app trả về, nên app giải nén trước. Chỉ áp cho thư mục
    có `*.loader.js` (Unity 2020 trở lên) và cho tệp chỉ có ở dạng `.gz` (trang xin `a.json`, game có `a.json.gz`). Tệp
    `.gz` khác và `.unityweb` của Unity cũ được trả nguyên, vì game tự giải nén. Tệp `.br` (Brotli) chưa mở được: app
    chưa có bộ giải nén.
  - Bộ nhớ chung cho nhiều luồng (`AgvnHtmlThreads`): trang Godot xuất kèm luồng, hoặc trang có `coi-serviceworker`, được
    trả thêm `Document-Isolation-Policy`. Chrome vậy là đủ; WebView còn cần app gọi `setCrossOriginIsolatedAllowlist`
    của androidx.webkit 1.18, thư viện này chưa có trong app, nên các game đó chưa chạy được. Game khác không đổi.
  - Test: `AgvnHtmlExportTest`, `tools/agvn/tests/browser/export_cases.js`.
- **Test:** `AgvnNwjsGameTest`, `AgvnHtmlPagesTest`, `tools/agvn/tests/html_nwjs_sim.js`, `html_pages_sim.js`.
- **Thử máy:**
  1. Love My Back đã có trong thư viện (bản 0.1.41 trở về trước): mở game, game chạy trong "Chạy nhẹ" (thanh ⌨ ✎ 👁 ☰,
     không có Wine), vào được màn tiêu đề, có tiếng, chạm được. Thư viện ghi cách chạy "Chạy nhẹ".
  2. Thêm lại Love My Back: hộp xem trước, phần "Chi tiết", ghi "Cách chạy: Chạy nhẹ". Lưu ván, thoát, mở lại: ván còn.
  3. "Tự sửa lỗi" → "Lỗi khác" có "Chạy bằng Windows"; chọn thì lần sau game chạy bằng Wine và giữ như vậy.
  4. Hồi quy: một game RPG Maker MV (Chạy nhẹ) và một game Tyrano vẫn chạy, save như cũ; game Windows khác (Unity,
     Unreal) không đổi cách chạy.
  5. Một game NW.js hay Electron có nhiều trang (mỗi màn một thư mục, hay `index.html` rồi `game.html`), bản gốc chưa vá:
     chuyển qua từng trang và quay lại, trang nào cũng hiện, không trắng, không báo `require is not defined`.

## RPG Maker XP/VX/VX Ace "Chạy nhẹ" văng ngay khi mở (bản 0.1.42)

Báo cáo ngày 14/10/2026 (POCO F8 Pro, bản 0.1.32, `libmkxp-z.so` trùng SHA-256 với bản 0.1.41): mọi game XP/VX/VX Ace
mở bằng "Chạy nhẹ" đều văng khoảng 70 ms sau khi SDL gọi `SDL_main`, trước khi đọc tệp nào của game. Tombstone:
`SIGSEGV`, `fault addr 0x636f72705f707061`, tức là chữ `app_proc` bị đọc như một con trỏ.

- **Vì sao:** trên Android, PhysFS 3.2.0 coi tham số `argv0` của `PHYSFS_init` là con trỏ tới `PHYSFS_AndroidInit`
  (JNIEnv và Context). mkxp-z truyền `argv[0]` mà SDL đặt là chữ `"app_process"`, nên PhysFS đọc chữ đó như con trỏ.
- **Sửa (bản vá `0005-android-physfs-init`):** trên Android, `FileSystem` của mkxp-z gọi `PHYSFS_init(NULL)`. PhysFS lấy
  `/` làm thư mục gốc. mkxp-z không dùng thư mục đó: thư mục game, gói `.rgss*a` và RTP đều được gắn theo đường dẫn
  riêng. Trên các hệ khác, mã không đổi. `libmkxp-z.so` dựng lại, `mkxpz_so_sha256` mới trong `pins.txt`.
- **Game đã chuyển sang Windows vì lỗi này:** lối tắt giữ lựa chọn của người chơi. Khi game đó lỗi lúc chạy bằng
  Windows (crash, tắt ngay, hộp "No access to memory location."), "Tự sửa lỗi" có nút đầu "Chạy nhẹ" (fix
  `rgss-light`, xem "DLL ở bộ nhớ chung" trong `tu-sua-loi.md`).
- **Runner văng vì lỗi mã máy thì có nhật ký (`AgvnTombstone`):** trước đây tiến trình `:rgss` chết vì tín hiệu thì
  không để lại gì trong `AGVN-Player/logs/`, vì mkxp-z chưa kịp ghi lỗi. Nay khi thư viện mở lại, "Tự sửa lỗi" đọc lý do
  Android ghi lại. Runner Chạy nhẹ (mkxp-z, Ren'Py, Godot) bị crash thì phiên của nó trong
  `AGVN-Player/logs/<tên game>/<giờ mở>/` (từ 29/12/2026 lần chơi nào cũng có, `AgvnLightLog`) có:
  - `tom-tat.txt`: runner, thư mục game, đã lên màn đầu chưa, lý do kết thúc;
  - `loi-ma-may.txt` (Android 12 trở lên, crash mã máy): tín hiệu, địa chỉ lỗi, thông báo abort, rồi tối đa 16 dòng
    `#00 pc …` của luồng bị crash, đọc từ tombstone Android giữ lại.
  - "Gửi nhật ký" gửi kèm phiên này.
- **Test:** `AgvnTombstoneTest`.
- **Thử máy:** cần một game XP, một game VX, một game VX Ace.
  1. Mỗi game, mở bằng "Chạy nhẹ": vào được màn tiêu đề. `adb logcat -s mkxp SDL AGVN DEBUG` không có `SIGSEGV`.
  2. Đi hết danh sách "Thử máy" của đợt 3 ở trên. Bản này là lần đầu mkxp-z qua được bước khởi động trên điện thoại,
     nên lỗi nào hiện ra sau đó cũng cần ghi lại.
  3. Một game còn văng: mở lại thư viện, rồi "Gửi nhật ký" của game đó. File zip có `tom-tat.txt` và
     `loi-ma-may.txt` với dòng `signal …` và các dòng `#00 pc …`.

## Game MV đọc tệp theo thư mục có `package.json` (bản 0.1.56)

Báo cáo ngày 19/10/2026: một game RPG Maker MV có bộ chạy NW.js riêng (`package.json` và `nw.dll` ở thư mục game,
`"main": "www/index.html"`) đứng ở màn đen trên "Chạy nhẹ", không có bảng lỗi. Logcat:
`HTML game file missing: /lng.txt`, `Uncaught Error: ENOENT: lng.txt (…/__agvn/compat.js:76)`, rồi
`PluginManager.setup is not a function (…/js/main.js:5)`.

- **Vì sao:**
  - Đầu `js/rpg_managers.js` của game có `LngMode = fs.readFileSync("lng.txt", 'utf-8')`.
  - Trên PC, NW.js lấy thư mục có `package.json` làm thư mục làm việc, nên đọc được `<game>/lng.txt`.
  - Trên điện thoại, gốc của trang là `www/` (nơi có `index.html`). `fs` giả của `html-compat.js` hỏi `/lng.txt`,
    `www/` không có tệp đó, nên `readFileSync` ném lỗi. Cả tệp `rpg_managers.js` dừng ở dòng đó, nên `DataManager`,
    `PluginManager` và các lớp sau không có, và `main.js` văng.
- **Sửa (`AgvnNwjsGame.appDir`, `AgvnHtmlFiles.fileFor`):**
  - Tệp game hỏi mà `www/` không có thì app tìm thêm ở thư mục ngay trên, nếu thư mục đó có `package.json` và `www/`
    thì không. Đây là thư mục làm việc của NW.js.
  - Cách này cũng đúng cho plugin ghép `process.cwd()` với `www/data/…`.
  - Tệp có trong `www/` vẫn được lấy trước, như trước.
  - Game MZ và game NW.js dạng trang có `package.json` ngay cạnh trang, nên không tìm lên trên. Game web không có
    `package.json` cũng vậy: app không lấy tệp nào ngoài thư mục game.
  - Tệp game ghi (như `lng.txt` khi chọn ngôn ngữ) vẫn vào bộ nhớ của trang, như mọi tệp ghi bằng `fs` giả. Lần đọc sau
    lấy giá trị vừa ghi, kể cả sau khi game tự mở lại.
- **Test:** `AgvnHtmlCompatTest.aNameReadRelativeToAnMvGamesFolderIsFoundAboveWww`.
- **Thử máy:**
  1. Game MV có `<game>/lng.txt` và `www/js/rpg_managers.js` đọc nó ở dòng đầu: vào được màn tiêu đề.
  2. Chọn ngôn ngữ khác trong game (game ghi lại `lng.txt` rồi tự mở lại), thoát, mở lại: vẫn ngôn ngữ vừa chọn.
  3. Hồi quy: một game MV và một game MZ khác vẫn chạy và lưu save như trước (`www/save/`, `save/`).

## Game Ren'Py có Live2D văng ngay khi mở (bản 0.1.56)

Báo cáo ngày 19/10/2026 (POCO F8 Pro, Android 16, Adreno 830): mọi game Ren'Py dựng mô hình Live2D lúc khởi động
(`image … = Live2D(…)` trong khối init) đều văng sau màn tải, 4/4 lần. Tiến trình `:renpy` chết vì `SIGSEGV`, khung
trên cùng `pc 00000000`. Không có `traceback.txt`. `faulthandler` chỉ ra `renpy/gl2/live2d.py`, dòng 288, lúc dựng mô
hình.

- **Vì sao:** lỗi của chính Ren'Py 8.5.3, đọc từ mã nguồn trong SDK đã ghim:
  - App không có `libLive2DCubismCore.so` (Live2D Cubism Core), nên `live2dmodel.load()` trả False.
  - `onetime_init()` (`live2d.py`, dòng 82–89) bắt lỗi "Could not load Live2D", thêm một ghi chú rồi bỏ qua, không ném
    lại. Ren'Py coi như Live2D đã sẵn sàng.
  - `load()` (`live2dcsm.pxi`) đặt `did_load = True` trước khi nạp, nên từ lần gọi thứ hai luôn trả True.
  - Vì vậy `renpy.has_live2d()` báo True, và mô hình đầu tiên gọi một hàm `csm…` chưa nạp (con trỏ NULL).
- **Sửa (`main.py`, `check_live2d`):**
  - Khi Ren'Py nạp `renpy.gl2.live2d`, kể cả khi nạp lại game, app giữ kết quả lần đầu của `load()`. Nếu nạp thất bại
    thì `onetime_init()` ném lỗi, đúng ý Ren'Py.
  - `has_live2d()` báo False. Game nào có nhánh không dùng Live2D thì chạy tiếp.
  - Game dựng Live2D bất chấp thì dừng ở màn lỗi của Ren'Py, với câu "Game cần Live2D, mà bản Chạy nhẹ của AGVN Player
    không có thư viện Live2D Cubism Core…". Hộp "Game chưa mở được" hoặc "Tự sửa lỗi" có nút "Chạy bằng Windows". Bản
    Windows của game có sẵn `Live2DCubismCore.dll`: launcher của Ren'Py chép nó vào `lib/py3-windows-x86_64/` của mọi
    bản dựng (`launcher/game/install.rpy`).
  - Khi có thư viện thì không đổi gì.
- **Vì sao không kèm Cubism Core:** Cubism Core là phần mềm đóng của Live2D Inc. Giấy phép đã đọc ngày 03/12/2026
  (`LICENSES.md`, mục "Live2D Cubism Core"): app mở mô hình của game bất kỳ là "Expandable Application", phải được
  Live2D duyệt trước khi phát hành, không lợi nhuận cũng không được miễn. Nên app không kèm, và cũng không tải nó về.
- **`faulthandler.txt`:** `main.py` bật `faulthandler` của Python, ghi vào `AGVN-Player/renpy/<thư mục game>/`, cạnh
  `log.txt`. Tệp trống, trừ khi game văng vì lỗi mã máy: khi đó tệp có các dòng Python dẫn tới chỗ văng. "Gửi nhật ký"
  gửi kèm tệp khi nó có nội dung (`AgvnLiveLogs`).
- **Test (trên PC):** `python3 scripts/agvn/renpy/test-main.py` chạy `main.py` với một gói `renpy` giả, giữ đúng các
  hàm Live2D của Ren'Py 8.5.3. Không có thư viện: `has_live2d()` là False, mô hình bị từ chối kèm câu trên, kể cả sau
  khi nạp lại, và `faulthandler.txt` có, trống. Có thư viện: mô hình được dựng. Bỏ bản vá thì bộ kiểm báo lỗi:
  `has_live2d()` là True và mô hình được dựng, tức là văng trên máy.
- **Thử máy:**
  1. Game Ren'Py có `Live2D(…)` lúc init, mở bằng "Chạy nhẹ": không văng. Hiện màn lỗi Ren'Py, hoặc hộp "Game chưa
     mở được", với câu về Live2D. Bấm "Chạy bằng Windows": game chạy, Live2D chuyển động.
  2. Game Ren'Py có nhánh `if renpy.has_live2d():`: vào được game bằng "Chạy nhẹ", không có Live2D.
  3. Hồi quy: game Ren'Py không dùng Live2D chạy như trước. `AGVN-Player/renpy/<game>/faulthandler.txt` có và trống.

## Game Ren'Py không mở được ở bản 0.1.56, và khi bật "Toàn màn hình cho mọi game" (bản 0.1.57)

Báo cáo ngày 19/10/2026, cập nhật của báo cáo Live2D: ở bản 0.1.56 game Ren'Py đứng ngay lúc mở rồi bị tắt, không
riêng game Live2D. `log.txt` không được ghi lại, `faulthandler.txt` trống. Logcat:
`Cannot pickle renpy.gl2.live2dmodel.load = <function check_live2d.<locals>.checked_load …>`, rồi
`AttributeError: Can't get local object 'check_live2d.<locals>.checked_load'`. Cùng thư mục game, JoiPlay 1.21 vào
tới menu chính.

- **Vì sao:**
  - Ngay sau khi nhập các module của mình, Ren'Py sao lưu mọi giá trị trong các module `renpy.*` bằng pickle
    (`renpy/__init__.py`, `Backup.backup`). Khi nạp lại game, nó khôi phục từ bản sao lưu này.
  - Pickle không lưu được hàm tạo bên trong hàm khác. Bản vá Live2D của 0.1.56 gán đúng loại hàm đó vào
    `renpy.gl2.live2dmodel.load` và `renpy.gl2.live2d.onetime_init`, nên bản sao lưu lỗi và game dừng trước khi chạy
    mã init.
  - Bật "Toàn màn hình cho mọi game" cũng gặp đúng lỗi này **từ bản 0.1.39**: `main.py` gán một hàm như vậy
    (`stretch_to_screen.<locals>.whole`) vào `renpy.config.adjust_view_size`. Thử trên Ren'Py 8.5.3 bản Linux: game thường lỗi
    3/3 lần.
  - Bộ kiểm của 0.1.56 dùng `renpy` giả không có bước sao lưu, nên không bắt được.
- **Sửa (`main.py`):**
  - Các tên app gán (`renpy.gl2.live2dmodel.load`, `renpy.gl2.live2d.onetime_init`, `renpy.config.adjust_view_size`)
    được thêm vào `renpy.name_blacklist` trước khi gán. Đây là danh sách tên mà Ren'Py không sao lưu.
  - Khi nạp lại game, Ren'Py khôi phục bản sao lưu và giữ nguyên các tên đó. Thử trên Ren'Py bản Linux: sau
    `backup.restore()`, `load` và `onetime_init` vẫn là của app, và Live2D vẫn bị từ chối đúng câu.
  - Nếu một bản Ren'Py không có `name_blacklist` thì app không gán gì. Lỗi trong phần kiểm Live2D không bao giờ làm
    dừng Ren'Py.
- **Test:**
  - `python3 scripts/agvn/renpy/test-main.py`: bản `renpy` giả giờ có bước sao lưu và khôi phục như Ren'Py
    (`Backup`, `name_blacklist`). Với `main.py` của 0.1.56, bộ kiểm báo lỗi.
  - `python3 scripts/agvn/renpy/test-main-sdk.py <thư mục SDK>`: chạy `main.py` trên Ren'Py của SDK đó (từ 29/12/2026
    cả bản Windows, và cả 8.6.2), lệnh `lint`, với các game nhỏ.
    - Game thường: chạy hết mã init.
    - Game thường khi bật "Toàn màn hình cho mọi game": cũng vậy, và `config.adjust_view_size` là của app.
    - Game có `Live2D(…)` lúc init: `has_live2d()` là False, mô hình bị từ chối kèm câu tiếng Việt.
    - Không có dòng "Cannot pickle".
    - Với `main.py` của 0.1.56, mọi bước đều lỗi như báo cáo.
- **Thử máy:**
  1. Một game Ren'Py thường và một game có Live2D, mở bằng "Chạy nhẹ". Game thường vào tới menu chính, và `log.txt` có
     `Running init code` và `Interface start`. Game Live2D hiện màn lỗi hoặc hộp "Game chưa mở được" nói về Live2D.
  2. Bật "Toàn màn hình cho mọi game" rồi mở game Ren'Py thường: game vào được và phủ kín màn hình.

## Game MZ dừng vì ảnh thay thế của app: "ButtonSet image is too small" (bản 0.1.58)

Báo cáo ngày 19/10/2026 (bản 0.1.57): một game RPG Maker MZ chạy "Chạy nhẹ" màn đen, giữa màn hình là bảng
`Error` "ButtonSet image is too small". Cùng thư mục game chạy được trên PC (NW.js) và trên Chrome giả lập điện thoại.
Tệp `img/system/ButtonSet.png_` trên máy test đúng chuẩn MZ (528×96, md5 như bản PC).

- **Vì sao game dừng:**
  - MZ cắt các nút cảm ứng (Menu, Huỷ, lật trang…) từ `img/system/ButtonSet`. Ảnh phải rộng ít nhất 11 ô 48 px
    (528 px), nếu không `Sprite_Button.checkBitmap` (`rmmz_sprites.js`) ném lỗi. Các nút này chỉ có khi Touch UI bật, mà
    Touch UI mặc định bật trên điện thoại.
  - Ảnh thiếu hoặc ngắn hơn 32 byte thì app trả một ảnh trong suốt 1×1, mã hoá bằng khoá của game, để game không dừng
    (`AgvnHtmlStandIn`). Với ảnh nhân vật hay nền thì đúng ý. Riêng ảnh `ButtonSet` thì ảnh 1 px < 528 px, nên game dừng
    ở lỗi của MZ, và lỗi gốc bị che: trên PC là "Failed to load: img/system/ButtonSet.png_".
  - Lớp "chạy tiếp qua lỗi nhỏ" của `html-compat.js` không đỡ được lỗi này, vì đây là `Error` thường.
- **Vì sao app coi tệp là thiếu trên máy bị lỗi:** chưa biết, vì nhật ký chỉ ghi "missing". Lỗi hiện ra đã cho biết một
  điều: ảnh thay thế được mã hoá bằng khoá của game, tức là app đọc được `data/System.json`. Vậy nhiều khả năng app có
  quyền bộ nhớ, và tệp ButtonSet bị thiếu hoặc hỏng trong bản chép trên máy đó (giải nén dở, chép bị ngắt, tệp 0 byte).
- **Sửa (`html-compat.js`, mục 9):**
  - Ảnh `ButtonSet` hẹp hơn 11 ô được kéo giãn tới đúng cỡ trước khi các nút cắt ảnh, nên game chạy tiếp. Nút vẽ từ ảnh
    trong suốt thì không thấy, nhưng vẫn bấm được.
  - Ảnh đúng cỡ giữ nguyên. Ảnh 0×0 cũng không làm dừng game.
  - Chỉ thay hàm kiểm của chính engine (nhận ra qua chữ "too small"). Plugin đã thay hàm này thì giữ hàm của plugin.
  - Hàm được thay lúc `SceneManager.run`, khi mọi script và plugin đã nạp mà chưa có nút nào. Game khởi động cách khác
    thì lần dừng đầu tiên được đỡ trong `SceneManager.catchException`, và từ khung hình sau ảnh đã được kéo giãn.
  - MV không có hàm này nên không đổi gì.
- **Báo cho người chơi (`AgvnHtmlPictureNotice`):** ảnh đầu tiên trong `img/system/` bị thay (khung, nút, biểu tượng)
  làm hiện thanh "Game thiếu ảnh giao diện" trên màn game, mỗi phiên một lần. Thanh ghi tên tệp và lý do, kèm nhắc
  cấp quyền Truy cập tất cả tệp nếu app chưa có. Game vẫn chạy dưới thanh.
- **Lý do trong nhật ký (`AgvnHtmlStandIn.why`):**
  - Tệp ảnh bị thay và tệp game không tìm thấy (`chay-nhe.txt` của "Gửi nhật ký", logcat) giờ ghi kèm lý do.
    - `not-found in img/system`: thư mục đọc được nhưng không có tệp, kể cả khi bỏ qua hoa/thường.
    - `no-access to img/system`: không liệt kê được thư mục, thường do thiếu quyền bộ nhớ.
    - `short: 0 bytes`: tệp có nhưng quá ngắn.
    - `not-found (audio is a file)`: chỗ của thư mục là một tệp.
  - Danh sách ảnh bị thay giữ tối đa 12 ảnh, trước đây là 5.
  - `thiet-bi.txt` có dòng "Quyền bộ nhớ: có Truy cập tất cả tệp" hoặc "chưa có…".
- **Test:**
  - `node scripts/agvn/html/test-html-compat.js` chạy `html-compat.js` với các lớp MZ tối thiểu, `checkBitmap` đúng
    như MZ.
    - Ảnh 1×1, ảnh 264×48 (cỡ MV), ảnh 0×0: game không dừng, ảnh thành 528×96.
    - Ảnh 528×96 giữ nguyên.
    - Hàm kiểm của plugin giữ nguyên.
    - Sprite nạp sau `SceneManager`, không có `SceneManager.run`: lần dừng đầu được đỡ.
    - Game MV: không đổi gì.
    - Với `html-compat.js` của 0.1.57, các ca 1×1, 264×48, 0×0 đều dừng như báo cáo.
  - `AgvnLightNotesTest`: `aPictureShownEmptySaysWhy`, `thePlayerIsToldWhichFileAndWhy`. `AgvnHtmlCompatTest` kiểm mã
    mục 9 có trong tệp.
- **Thử máy:**
  1. Game MZ chạy được: đổi tên `img/system/ButtonSet.png_` (hoặc `ButtonSet.png`) rồi mở game, Touch UI để mặc định,
     vào bản đồ hoặc menu. Game không dừng. Thanh "Game thiếu ảnh giao diện" ghi
     `img/system/ButtonSet.png_ (không có trong img/system)`. "Gửi nhật ký" có `… (not-found in img/system)`.
  2. Trả lại tệp: nút hiện đúng ảnh, không có thanh.
  3. Game MV: chạy như cũ.

## Chạm vào ô nhập HTML của game MV/MZ không có tác dụng (bản 0.1.61 và 0.1.62)

Báo cáo ngày 20/10/2026 (Android 16 / HyperOS, "Chạy nhẹ"; bản gốc: `docs/agvn/bao-cao/2026-10-20-cham-o-nhap-html.md`):
game có màn nhập liệu dựng bằng thẻ HTML (`<input>`, `<textarea>`, nút "Xác nhận") đặt đè lên khung game, như màn đặt
tên nhân vật. Lúc mới hiện, ô tự có focus nên gõ được. Khi focus mất, chạm vào ô hay vào nút đều không có tác dụng, và
game đứng chờ mãi, không lỗi. Trên PC thì chạy bình thường.

- **Bản nào có gì:**
  - 0.1.61 (tag `4e0d438`): bọc hàm bắt chạm lúc `SceneManager.run`, `path.parse` / `path.format`, và `process.execPath`
    lấy từ lối tắt.
  - 0.1.62 (`4201b9e`): bọc ngay khi `rpg_core` / `rmmz_core` chạy xong, ô không đè nút nữa, `path.parse` giống hẳn Node,
    và exe chính của thư mục khi lối tắt chạy một công cụ (`AgvnHtmlExe`). Phần này được đẩy lên nhánh sau khi bản
    0.1.61 đã build, nên không có trong 0.1.61.

- **Vì sao:**
  - `TouchInput._onTouchStart` của MV (`rpg_core.js`) và MZ (`rmmz_core.js`) gắn trên cả trang. Chạm nào trong khung
    game cũng bị nó gọi `preventDefault()`.
  - Trên màn cảm ứng, `touchstart` bị chặn thì trình duyệt không chuyển focus cho ô và không gửi `click` cho nút. Ô và
    nút nằm đè lên khung game, nên không bao giờ nhận được chạm.
  - Engine không chặn chuột, nên trên PC bấm vào ô vẫn được.
  - Plugin đặt ô theo tỉ lệ khung game (`Graphics._realScale`), nhưng bề ngang ô cố định theo px. Trên điện thoại khung
    game thu nhỏ còn khoảng 0,5, nên ô đè lên nút bên cạnh.
- **Sửa (`html-compat.js`, mục 10):**
  - Chạm rơi vào ô nhập hay nút của trang thì để trình duyệt xử lý. Gồm `INPUT`, `TEXTAREA`, `SELECT`, `OPTION`,
    `BUTTON`, `LABEL`, phần tử `contenteditable`, và phần tử nằm trong chúng (chữ trong nút).
  - Chạm vào khung game, hay vào ảnh hoặc khung `div` của plugin, vẫn do engine xử lý như cũ.
  - Engine gắn hàm bắt chạm lúc `SceneManager.run` khởi động game. App bọc hàm ngay khi `rpg_core.js` / `rmmz_core.js`
    chạy xong (sự kiện nạp của từng script đi qua `document` trước khi `main.js` biết), và bọc lại lúc `SceneManager.run`,
    khi mọi plugin đã nạp. Plugin đã thay hàm này thì hàm của plugin được bọc luôn.
  - Game gắn hàm sớm hơn (khởi động ngay lúc nạp script): trong lúc chạm vào ô, engine thấy điểm chạm nằm ngoài khung
    game (`Graphics.isInsideCanvas`), nên cũng không chặn. Hai cách không chồng nhau: không chạm nào bị tính hai lần.
  - Chỉ đổi `touchstart`. `touchend` và `mousedown` của engine không chặn gì nên để nguyên.
  - Lớp phím ảo của app không cần đổi: chạm đầu tiên ngoài các phím đã được chuyển cho trang (`AgvnLightKeys`). Ô nằm
    ngay dưới một phím ảo thì phím nhận chạm: ẩn phím (👁) để chạm ô.
- **Ô đè lên nút (cũng mục 10):**
  - Chỉ khi game bị thu nhỏ (tỉ lệ dưới 0,95), và chỉ ô chữ đè lên nút của chính form nó. Xét khi ô có focus và khi
    màn hình xoay.
  - Nút ở bên phải: ô được thu hẹp để kết thúc trước nút 2 px. Bề ngang tính từ vị trí thật trên màn hình, nên ô không
    bao giờ co hai lần, và khi đã hết đè thì không đổi gì nữa.
  - Nút ở chỗ khác, hoặc plugin cứ đặt lại bề ngang ô (sau 3 lần): nút được đưa lên trên ô.
  - Không đổi cỡ nút. Game ở tỉ lệ đầy đủ không đổi gì. Console ghi một dòng `[AGVN] text box over its button, …`.
  - Không co cả ô theo `Graphics._realScale` như báo cáo gợi ý: kiểu tính của trình duyệt luôn ra px, nên không biết
    plugin nào đã tự co ô (co thêm thì ô nhỏ đi hai lần), và co chiều cao khi cỡ chữ cố định thì chữ bị cắt. App chỉ sửa
    đúng chỗ hỏng đo được: ô đè lên nút. Ô nằm trên nút thì trước đây nút không chạm được (thử trên Chromium).
- **Phát hiện phụ (mục 11, `AgvnHtmlExe`):**
  - `require('path')` thêm `parse` và `format`, giống Node với đường dẫn `/` (`\` coi như `/`, như trên PC).
  - `process.execPath` là tên exe thật của game, như `/Game_EN.exe`, nằm ở thư mục game `/`. App lấy exe mà lối tắt chạy
    trên Windows (dòng `Exec=`), và đặt vào `window.__agvnExe` trước `html-compat.js`.
  - Không đọc được, hoặc đó là công cụ (launcher, setup): exe chính trong thư mục game, như lúc thêm game (Game.exe trước
    Game_E.exe). Không có exe nào: `/Game.exe` như cũ.
  - Trước đây, game chọn ngôn ngữ theo `path.parse(process.execPath).name` bị dừng ở "path.parse is not a function" và
    rơi về ngôn ngữ mặc định.
- **Test:**
  - `node tools/agvn/tests/html_form_taps_sim.js` chạy hàm bắt chạm đúng như MV 1.6 và MZ.
    - Chạm vào ô, vào chữ trong nút, vào ô `contenteditable` hay thẻ chữ thường: `defaultPrevented` là `false`, game không nhận.
    - Chạm vào khung game hay `div` của plugin: vẫn bị chặn, và game nhận như cũ.
    - Hàm của plugin vẫn nhận mọi chạm vào game.
    - Kiểm thêm `path.parse`, `path.format` và `process.execPath`.
    - Với `html-compat.js` của 0.1.60, ca đầu trượt đúng như báo cáo.
  - `node tools/agvn/tests/html_touch_sim.js` cho chạm đi qua `window`, `document` và ô như trình duyệt (bắt rồi nổi bọt):
    - Hàm được bọc ngay sau khi `rpg_core` nạp; engine gắn hàm trước khi app bọc được: vẫn đúng, một chạm vào game là
      một lần chạm, không hai.
    - `path.parse` / `path.format` so với Node thật.
    - Ô đè nút: thu hẹp một lần, nút giữ nguyên. Game tỉ lệ 1: không đổi. Nút ở đầu ô, hoặc plugin cứ đặt lại bề ngang:
      nút được đưa lên trên.
  - Chromium thật (Playwright, chạm giả lập; chạy trong phiên làm việc, không có trong repo): trước khi sửa, chạm ô
    không có focus, chạm "OK" không gửi. Sau khi sửa cả hai được, ô không còn đè nút. Đúng cho MV, MZ, và khi engine gắn
    hàm sớm.
  - `test_toolkit.py` chạy hai tệp thử này.
  - `AgvnHtmlGameTest.thePageIsToldTheGamesExeByItsOwnName`, `AgvnHtmlCompatTest`
    (`theExeAPageGameRunsAsIsTheOneItsShortcutStarts`; mã mục 10, 11 có trong tệp).
- **Thử máy:**
  1. Mở game có màn nhập tên, để bàn phím ẩn đi, rồi chạm lại vào ô: bàn phím phải lên lại. Chạm "Xác nhận": game đi tiếp.
  2. Ô không đè lên nút "Xác nhận"; nút chạm trúng được.
  3. Có cổng gỡ lỗi (Cài đặt > Nhật ký): tạo `touchstart` có `target` là ô nhập rồi `dispatchEvent`.
     `event.defaultPrevented` phải là `false`. So `getBoundingClientRect()` của ô và nút: không chồng nhau.
  4. Trên bản đồ và trong menu, chạm để đi và để chọn vẫn như cũ, cả khi bật "Toàn màn hình cho mọi game".

## Ảnh lớn hơn GPU cho phép thành ô đen (bản 0.1.64)

Nhật ký Cultivator ngày 22/10/2026 (RPG Maker MV, "Chạy nhẹ" bằng WebView, Xiaomi 22041216G, Mali-G610 MC6). Bản đồ hiện
đúng, nhưng nhiều sự kiện (vật, người) là ô đen 48×48. Lúc vào bản đồ, trang ghi đúng một lỗi
`WebGL: INVALID_VALUE: texImage2D: width or height out of range (js/libs/pixi.js:541)`, rồi liên tục
`texture bound to texture unit N is not renderable`.

- **Vì sao:**
  - WebGL chỉ nhận ảnh có cạnh không quá `MAX_TEXTURE_SIZE` của GPU. Máy tính thường nhận 16384, nhiều điện thoại chỉ
    8192 hoặc 4096.
  - PIXI tải ảnh lên trong `GLTexture.upload`. Ảnh vượt cỡ thì WebGL từ chối, texture đó rỗng, và sprite nào lấy hình
    từ nó (sự kiện dùng hình ô của tileset, hay nhân vật) đều bị vẽ thành màu đen.
  - Bản đồ vẫn đúng vì tilemap của MV tự chép ảnh tileset vào texture riêng của nó.
  - Trên máy tính, NW.js nhận được ảnh đó nên game chạy bình thường.
- **Sửa (`html-compat.js`, mục 12):**
  - `texImage2D` (dạng 6 tham số, ảnh/canvas/video) và `texSubImage2D` ở toạ độ 0,0 của WebGL 1 và 2 được bọc lại.
  - Ảnh vượt `MAX_TEXTURE_SIZE` được vẽ vào một canvas thu nhỏ vừa cỡ đó (giữ tỉ lệ) rồi mới tải lên.
  - Toạ độ texture của PIXI là tỉ lệ trên ảnh, nên sprite vẫn lấy đúng phần của nó, chỉ kém nét hơn.
  - Mỗi ảnh được ghi một lần vào nhật ký của trang: `AGVN: <tên ảnh> <rộng>x<cao> larger than the GPU takes (<max>),
    drawn at …`.
  - Ảnh vừa cỡ, và các lời gọi tự cho kích thước và dữ liệu điểm ảnh, giữ nguyên.
- **Chưa rõ:** "không hiện chữ" trong báo cáo. Ảnh chụp vẫn có chữ trong khung thoại. Cần biết chữ nào bị mất (menu,
  tên trên bản đồ, lựa chọn...). Nếu chữ đó vẽ vào một ảnh quá cỡ (khung chữ rất dài của plugin) thì cũng được sửa
  theo cách trên.
- **Test:**
  - `node tools/agvn/tests/html_texture_sim.js`: tileset 768×12288 tải lên như PIXI, GPU nhận tối đa 8192.
    - Ảnh đi lên là bản 512×8192, được ghi tên một lần.
    - Lần tải lại cùng ảnh cũng được thu nhỏ.
    - Ảnh vừa cỡ, phần ảnh đặt lệch toạ độ và dạng 9 tham số giữ nguyên.
  - `test_toolkit.py` chạy tệp thử này; `AgvnHtmlCompatTest.bundledCompatScriptShrinksAPictureLargerThanTheGpuTakes`.
- **Thử máy:**
  1. Cultivator trên Mali-G610: các sự kiện trên bản đồ hiện hình thay vì ô đen.
  2. Nhật ký của trang (`chay-nhe.txt`, dòng `page=`) có dòng `AGVN: … larger than the GPU takes`, nói ảnh nào quá cỡ.
  3. Game MV/MZ khác đang chạy tốt: không có dòng đó, hình như cũ.

## Ảnh khung chữ để không mã hoá, chữ đen trên nền đen (bản 0.1.65)

Cultivator (RPG Maker MV, "Chạy nhẹ", 22/10/2026): chữ trong khung thoại và menu không thấy.

- **Vì sao:**
  - Game mã hoá ảnh (`hasEncryptedImages`) nhưng để `img/system/Window.png` không mã hoá. Trang hỏi
    `Window.rpgmvp`. App chỉ tìm đúng tên đó, không thấy, nên đưa ảnh rỗng 1×1 (`AgvnHtmlStandIn`). Nhật ký ghi
    `Window.rpgmvp … shown empty`.
  - RPG Maker MV lấy màu chữ từ chính ảnh khung này (`Window_Base.textColor` đọc điểm ảnh). Ảnh rỗng thì mọi màu là
    `#000000`, nên chữ đen trên nền đen.
- **Sửa (`AgvnHtmlStandIn.plainFor`, gọi trong `AgvnHtmlFiles.serve`):**
  - Khi tệp mã hoá thiếu, hoặc ngắn hơn 32 byte, app tìm tệp không mã hoá cùng tên: `.rpgmvp` → `.png`,
    `.rpgmvo` → `.ogg`, `.rpgmvm` → `.m4a`; MZ: `.png_`, `.ogg_`, `.m4a_` bỏ dấu `_`.
  - Có tệp đó thì app mã hoá nó bằng khoá của game (`data/System.json`) như RPG Maker vẫn làm: 16 byte đầu "RPGMV",
    rồi 16 byte đầu của tệp XOR với khoá. Engine giải mã ra đúng tệp gốc.
  - Không có tệp đó thì như trước: ảnh rỗng, và nhật ký ghi tên ảnh.
- **Test:** `AgvnHtmlStandInTest.aPlainFileTheGameLeftIsServedForItsEncryptedName`.
- **Thử máy:** Cultivator: chữ trong khung thoại và menu có màu như trên máy tính. Trong `chay-nhe.txt` không còn
  dòng `Window.rpgmvp … shown empty`.

## Ren'Py 7 chạy thử trên Ren'Py 8 (bản 0.1.87)

Báo cáo ngày 07/11/2026 (POCO, Adreno 830, app 0.1.85): một game Ren'Py 7.3.5 (2,6 GB, khoảng 12.000 câu dịch) chạy bằng
Windows mất 13,3 s mới tới menu. Exe 32-bit phải qua FEX, CPU có lúc chỉ còn 71 % vì nóng. Game Ren'Py 8 cùng cỡ chạy
"Chạy nhẹ" thì sẵn sàng sau khoảng 4 s.

- **Thử trên PC, với Ren'Py 8.5.3 bản Linux (`scripts/agvn/renpy/run-py2-test.sh`):**
  - Ren'Py 8.5.3 đọc được `.rpyc` của Ren'Py 7.3.5 (bộ đọc pickle của Python 2 có sẵn), và tự sửa cú pháp Python 2
    (`print x`, `<>`, `0777`, `` `x` ``: `renpy/compat/fixes.py`).
  - `the_question` của SDK 7.3.5, chỉ còn `.rpyc`: kiểm (lint) sạch.
  - Bản hướng dẫn của SDK 7.3.5 (129 `.rpyc`) nạp được, trừ `testcases.rpyc` (lệnh kiểm thử, game không có). Lỗi lúc
    chạy: `NameError: name 'file'`, rồi `'str' object has no attribute 'decode'`.
  - Game thử viết theo kiểu Python 2, biên dịch bằng chính Ren'Py 7.3.5: Ren'Py 8 dừng ở `long`. Còn phép chia `1280 / 2`
    thành `640.0`, mà Ren'Py đọc số thực là tỉ lệ màn hình, nên nút bị đẩy ra ngoài màn.
- **`agvn_py2.py` (nạp khi `AGVN_RENPY_PY2=1`):**
  - Hàm có sẵn của Python 2: `file`, `unicode`, `basestring`, `long`, `xrange`, `unichr`, `raw_input`, `reduce`,
    `intern`, `cmp`, `execfile`.
  - Phép chia kiểu Python 2 cho số nguyên, trong mã của game. Mã nào tự xin `from __future__ import division` thì giữ
    phép chia của Python 3.
  - `.decode()` của chữ trả lại chính nó. `open()`/`file()` gọi từ mã của game đọc ghi chữ như Python 2 (nhận cả bytes khi
    ghi); mã của Ren'Py và Python vẫn dùng `open()` gốc.
  - `iteritems`/`iterkeys`/`itervalues` cho dict của game (`RevertableDict`).
  - Kết quả: cả ba game kiểm sạch. Game thử cho 10/10 kết quả giống Ren'Py 7.3.5.
- **Ai bật:**
  - Người chơi: "Tự sửa lỗi" có nút "Thử Chạy nhẹ (Ren'Py 8) cho game Ren'Py 7" ở các lỗi game chậm, màn đen, văng,
    tắt ngay.
  - Hoặc người làm game: `"runner": "renpy"` trong `agvn-profile.json`.
  - App không tự chuyển. Game Ren'Py 7 đang chạy tốt bằng Windows vẫn ở đó.
  - Lỗi khi chạy thử thì "Tự sửa lỗi" của Chạy nhẹ có "Chạy bằng Windows". "Vẫn còn lỗi" trả cách chạy cũ.
- **File lưu riêng:** Ren'Py 8 đọc được file lưu của Ren'Py 7. Nhưng file nó ghi (pickle protocol 5), Ren'Py 7 không
  đọc được, kể cả `persistent`.
  - Vì vậy bản chạy thử lưu ở `AGVN-Player/renpy/<thư mục game>/game/saves` (`ANDROID_OLD_PUBLIC`).
  - Lần đầu, app chép `game/saves` của game sang. File lưu của bản Windows không bị đụng.
  - Chơi tiếp ở bản thử thì bản Windows không thấy phần chơi mới.
- **Ghi vào thư mục game:**
  - Game có `.rpy` thì Ren'Py 8 biên dịch lại và ghi đè `.rpyc`. Ren'Py 7 đọc không được thì tự biên dịch lại từ `.rpy`
    (đã xem mã 7.3.5).
  - `cache/screens.rpyb` cùng tên ở hai bản. Ren'Py 7 đọc lỗi thì bỏ qua và dựng lại.
- **Chưa làm:** đóng gói Ren'Py 7.8.7 cho Android (đợt 2), cho game mà cách thử này không chạy được: mô-đun `.py`
  Python 2 trong `game/`, hoặc mã Python 2 lạ hơn.
- **Test:**
  - `tools/agvn/tests/test_renpy_py2.py`.
  - `AgvnRenpyPy2Test`.
  - `scripts/agvn/renpy/run-py2-test.sh`: tải SDK 7.3.5 từ renpy.org, chạy ba game trên Ren'Py 8.5.3.

