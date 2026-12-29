# Tự sửa lỗi

Khi game gặp lỗi hoặc chạy chậm, app tự nhận ra và hỏi người chơi theo mẫu: "Máy của bạn đang bị… Bạn có thể…". Áp
dụng cho game Windows và game "Chạy nhẹ" (Ren'Py, RPG Maker XP/VX/VX Ace, RPG Maker MV/MZ và Tyrano). Mỗi cách sửa
là một nút. Bấm nút là app đổi cấu hình của riêng game đó rồi mở lại game. Người chơi không cần vào "Cấu hình".

## Khi nào app hỏi

| Lúc | Ở đâu | Ví dụ |
|---|---|---|
| Trước khi vào game | Hộp hỏi | Tiết kiệm pin đang bật: "Mở cài đặt Tiết kiệm pin" hoặc "Chơi luôn". Sau "Chơi luôn", 24 giờ tới app không hỏi lại. |
| Đang chơi, máy nóng | Hộp báo, tự đóng sau 30 giây | "Máy đang nóng". Nút "Máy bố, bố biết" tắt mọi báo nóng (hộp này và thanh "Máy đang nóng lên") trong 24 giờ (`AgvnHeatAck`). Công tắc "Tự hạ FPS khi nóng" trong game, tắt sẵn: xem `giam-ram.md`. |
| Đang chơi | Thanh trên game; game vẫn chạy bên dưới | Game chậm đều suốt 1 phút. Sau khi bấm một cách sửa, thanh hỏi "Mở lại game ngay" (nhớ lưu game trước) hay "Để lần sau". |
| Game vừa thoát hoặc bị lỗi | Hộp hỏi ở thư viện (hoặc Big Picture) | Game tắt ngay khi mở, crash, thiếu DirectX, thiếu file `.dll`; game "Chạy nhẹ" báo lỗi script, bị tắt đột ngột, bị treo. Bấm một cách sửa là game mở lại ngay. |
| Android đã tắt game | Hộp hỏi khi về thư viện (trong 24 giờ) | Máy hết RAM; app dùng quá mức RAM máy cho phép (Android 17); HyperOS tắt game khi chuyển sang app khác. |
| Game Windows vừa hiện khung | Thanh trên game | Khung game nhỏ hơn màn hình: app phóng cho vừa luôn. Khung game lớn hơn màn hình: app đề nghị đổi màn hình game. Xem "Vừa màn hình" bên dưới. |
| Bất cứ lúc nào, người chơi thấy lỗi | Nút "Tự sửa lỗi" trong menu ⋮ của game ở thư viện, nút "🩺 Tự sửa" trên thanh trong game | Hình chập chờn, đốm đen, chữ lỗi, không có tiếng: những lỗi app không tự thấy được. Người chơi chọn lỗi, app thử lần lượt từng cách. Xem "Người chơi báo lỗi" bên dưới. |
| Bất cứ lúc nào, người chơi gõ lỗi để tìm | Ô tìm ở đầu Hướng dẫn; nút kính lúp trong cài đặt của game mở ô đó | "khong co tieng" → "Không có tiếng, tiếng rè hoặc lắp" và cách mở "Tự sửa lỗi" cho lỗi đó. Tìm trong tên và lời giải thích của mọi lỗi, mọi mục có dấu "?" và các bài hướng dẫn (`AgvnHelpSearch`), không cần mạng. Cách khách hay gọi một lỗi ("lag", "văng") ở mảng `agvn_nc_search_words`. |
| Game Windows vẫn đen màn hình | Thanh trên game | Khoảng 20 giây sau khi mở (lâu hơn nếu game thường mở chậm), game vẫn chưa hiện hình, và có dấu hiệu màn hình chưa đủ lớn cho game (khổ game KiriKiri, game KiriKiri chưa đọc được khổ, khung game bị cắt, Wine từ chối độ phân giải game xin): app đề nghị màn hình lớn hơn. Không có dấu hiệu đó: app mời "Chạy nhẹ" nếu game có, không thì game DirectX được đề nghị "Bật Đồng bộ khung hình". Xem "Màn hình đen" bên dưới. |
| Game Windows đứng hẳn lúc nạp | Thanh trên game | 40 giây game không vẽ gì và luồng chính không chạy chút nào: app mời "Mở lại game". Xem "Game đứng hẳn lúc nạp" bên dưới. |

Mỗi lỗi chỉ hỏi một lần. Cách sửa đã thử mà vẫn lỗi thì lần sau không hiện lại, cho đến khi game chạy tốt một
lần. Lần chơi mà game đứng hình ít nhất 10 giây trước khi tắt, dù người chơi bấm ít nhất 5 lần, không tính là chạy tốt
(`AgvnEvidence.frozeAtEnd`): ngày 05/10, Party Me (Godot) trên máy Mali-G615 ba lần đứng hình 17–24 giây rồi tự tắt, và
bản 0.1.17 tính lần dài 88 giây là chạy tốt, nên quên các cách vẽ đã thử và đổi qua đổi lại. `su-kien.txt` ghi "Game
đứng hình … giây trước khi tắt". Thanh game chậm có nút "Để vậy, không hỏi lại" cho riêng game đó.

Thư viện và Big Picture đều hỏi, tùy màn hình nào đang mở: hộp hỏi chỉ hiện ở màn hình đang ở trên cùng.

### Game dừng ở bước nào, và mỗi nút làm gì (từ 29/12/2026)

- **Bước dừng** (`AgvnStartStep`): game Windows hỏng lúc mở thì hộp hỏi có thêm một dòng: Windows chưa chạy lên được;
  Windows đã chạy nhưng game chưa hiện cửa sổ nào; game có cửa sổ nhưng chưa vào được; hay game đã lên hình rồi mới tắt,
  sau mấy giây. `su-kien.txt` ghi cùng bước đó và thời gian từng bước (`AgvnLaunchSteps.reached`) ngay sau tên lỗi. Không
  nói gì khi app không thấy được hình của game, khi Android tắt app, hay khi game đã chơi được một phút.
- **Tên nút bằng lời thường:** nút không còn nói "LRZ", "UBWC", "shader", "Esync"... Bản DXVK, Gmem, WineD3D, FEXCore, Present
  Wait vẫn ở trong ngoặc. Dòng "Tự sửa lỗi" trong `su-kien.txt` ghi thêm mã của cách sửa (`turnip-nolrz`), nên đọc nhật ký
  thì tra theo mã, không theo tên nút. Những chỗ dưới đây kể lại phiên chơi cũ vẫn giữ tên nút lúc đó:

| Mã | Tên cũ | Tên bây giờ |
|---|---|---|
| `dxvk-other`, `dxvk-old` | Đổi DXVK sang bản … | Vẽ hình bằng bản khác (DXVK …) |
| `dxvk-arm64ec` | Dùng DXVK chạy thẳng trên chip ARM | Vẽ hình nhẹ máy hơn (DXVK …) |
| `wined3d`, `dxvk-back` | Dùng WineD3D thay DXVK; Dùng lại DXVK | Vẽ hình bằng cách cũ (WineD3D); Quay lại cách vẽ hình nhanh (DXVK) |
| `render-sysmem`, `render-gmem`, `render-auto` | …trong bộ nhớ (sysmem); chế độ dựng hình Gmem; để Turnip tự chọn | Vẽ cả khung hình một lần; Vẽ hình theo từng mảnh nhỏ (Gmem); Để driver tự chọn cách vẽ hình |
| `turnip-nolrz`, `turnip-noubwc` | Tắt LRZ; Tắt nén hình UBWC | Bỏ một bước vẽ tắt của driver; Tắt nén hình của driver |
| `async-off`, `bcn-full` | Tắt DXVK async; Giải nén mọi texture BCn | Chờ dựng xong hình mới hiện; App tự mở hình nén của game |
| `present-wait-off` | Tắt Present Wait | Không chờ màn hình hiện xong từng khung (Present Wait) |
| `emulator-stable`, `emulator-fast`, `emulator-order` | Dùng giả lập CPU ổn định hơn; nhanh hơn; giữ đúng thứ tự bộ nhớ | Chạy game kiểu chắc chắn hơn; kiểu nhanh hơn; Giữ đúng thứ tự đọc ghi bộ nhớ |
| `emulator-wowbox64`, `emulator-fexcore` | Chạy phần 32-bit của game bằng … thay … | Đổi bộ chạy phần 32-bit của game (sang …) |
| `esync-off` | Tắt Esync | Cho các phần của game chờ nhau theo cách cũ |
| `godot-*`, `renpy-angle` | Cho game Godot chạy bằng …; Ren'Py vẽ bằng ANGLE | Đổi cách vẽ hình của game (…) |
| `media-old`, `vk-no-shared`, `large-address` | Đọc phim bằng cách cũ của Wine; Tắt bộ nhớ đồ họa chia sẻ; …dùng tới 4 GB bộ nhớ | Mở phim trong game bằng cách cũ; Cho game dùng loại bộ nhớ hình thông thường; Cho game này dùng nhiều bộ nhớ hơn (tới 4 GB) |

- **Nút "?"** cạnh mỗi cách sửa (`AgvnFixHelp`): nói cách đó làm gì và đổi lại là gì, bằng vài câu. Ở "Tự sửa lỗi" có một nút
  "?" cạnh "Thử cách 1", nói về mọi cách trong danh sách. Cách sửa mới trong `game-problems.json` phải có lời giải thích:
  `AgvnFixHelpTest` hỏng nếu thiếu. Đổi tên một nút thì sửa cả lời giải thích của lỗi nhắc tên nút đó, đủ sáu tiếng.

## Khi nào app tự làm, không hỏi (từ 29/12/2026, `AgvnAutoStart`)

Vài chỗ trong app tự mở lại game Windows, hoặc tự thử một cách sửa, khi game không lên. Mỗi chỗ tự quyết thì game có thể
bị đóng mở mãi, hoặc một lần mở đổi hai thứ và không ai biết thứ nào giúp. Nên tất cả đi qua một cửa, theo một luật:

- **Mỗi lần bấm "Chơi", app tự mở lại nhiều nhất một lần.** Lần mở do app tự làm mà vẫn hỏng thì app dừng ở đó, để người
  chơi quyết. "Mở lại game ngay" là người chơi bấm, tính như một lần bấm "Chơi".
- **Thứ tự cố định.** Tự mở lại: Wine treo lúc mở (`AgvnSilentStart`: mở lại không có "Tra tệp nhanh"), rồi driver OpenGL
  không mở được GPU (`AgvnOpenGlCheck`: mở lại qua Vulkan). Lần người chơi bấm "Chơi" thì thử một thứ: tắt "Tra tệp nhanh"
  sau hai lần không lên hình (`AgvnSafeStart`, lần thứ ba), không thì cách sửa đầu tiên cho lỗi đã gặp hai lần
  (`AgvnAutoFix`, bên dưới). Lần mở do app tự làm không thử thêm gì mới.
- **Ghi lại trước khi đóng game:** lần mở sau đổi gì thì app ghi trước, nên dù app không được tự mở lại, lần bấm "Chơi" kế
  tiếp vẫn chạy theo cách mới. Khi không được tự mở lại thì app nói ra: Wine treo thì dòng ở góc màn hình bảo thoát rồi bấm
  "Chơi" lại; driver OpenGL thì thư viện hiện hộp "App vừa đổi cách vẽ hình của máy này" (`opengl-switched`) kèm nút "Mở
  lại game".
- **Tắt được cho từng game:** "Tự sửa lỗi" của game (menu ⋮ ở thư viện, hay "🩺 Tự sửa" trong game) có nút "Tắt tự thử".
  Tắt rồi thì nút đó thành "Bật tự thử" (extra `agvnAutoStart=0` của game; thêm lại game vẫn giữ).

`su-kien.txt` của lần mở do app tự làm có dòng "Lần mở này do app tự mở lại, không phải người chơi bấm". Test:
`AgvnAutoStartTest`.

### Hỏng giống nhau hai lần: lần sau app tự thử một cách (`AgvnAutoFix`, `AgvnAutoRules`)

App nhận ra phần lớn lỗi nhưng chỉ hiện nút. Người chơi không bấm nút nào thì lần nào cũng gặp đúng lỗi cũ.

1. Cùng một lỗi làm hỏng cùng một game Windows ở hai lần mở liền nhau, cài đặt của game không đổi. Chỉ tính lần game hỏng
   lúc mở: không lên, tự tắt trong phút đầu, hay đứng hình khi chưa chơi được một phút. Không tính: người chơi vừa bấm gì
   đó rồi game mới tắt, app đang dừng game, Android tắt app, game còn đang tải, game đã có hình rồi đứng yên mà người chơi
   mới bấm 1 đến 4 lần đã thoát (`surelyAtStart`): game chỉ vẽ khi có gì mới, như game bài, trông cũng y như vậy. Lần đó
   app vẫn hỏi, nhưng không tự đổi cài đặt.
2. Hộp hỏi ở thư viện vẫn hiện các nút như trước, thêm một dòng "Bấm Chơi lần nữa, app sẽ tự thử: …" và nút "Đừng tự thử
   với game này" (tắt luôn như "Tắt tự thử"). Người chơi bấm một nút sửa trong hộp, kể cả "Mở lại game", thì lần mở đó
   chỉ làm đúng nút đó, app không tự thử kèm.
3. Lần bấm "Chơi" sau, app đặt cách đầu tiên trong danh sách của lỗi mà app được tự làm, và hiện một dòng nói rõ.
   - Game chạy được một phút: giữ cách đó.
   - Game lại hỏng lúc mở: trả mọi cài đặt về như trước, hộp hỏi nói "App đã tự thử: …" và cách tiếp theo.
   - Không biết được gì (người chơi thoát ngay): thử tiếp ở lần mở sau. Lần thử không lên hình mà app bị vuốt tắt: trả về.
4. Người chơi tự đổi cài đặt của game thì app bỏ dự định, không ghi đè.

App được tự làm (`AgvnAutoRules.FIXES`): dùng lại cấu hình đã chạy được, chạy như trước khi cập nhật app, đổi bản DXVK, đổi driver, về DXVK, để Turnip tự
chọn, cách vẽ khác của Godot, tắt một bước sửa shader, WOWBox64 hay FEXCore cho phần 32-bit, bật thư viện Windows, cách đọc
phim cũ, tắt bộ nhớ đồ họa chia sẻ, tắt Present Wait, cho Unreal chờ lâu hơn, trả lại 4 GB địa chỉ cho game 32-bit đang bị giữ ở 2 GB. Những cách làm
game chậm hơn hay tốn thêm RAM (`SLOWER`: giả lập CPU ổn định, giữ thứ tự bộ nhớ, tắt Esync, WineD3D, Đồng bộ khung hình,
chất lượng của riêng game Unity, nâng Đồ họa, không cho game Unity dọn bộ nhớ) chỉ khi game chưa từng chạy tốt với đúng cài đặt này. **Không bao giờ tự làm:** về cấu hình
gốc, chuyển Wine, "Chạy nhẹ" hay "Chạy bằng Windows" (save đi theo), tắt mod, đổi file chạy, hạ Đồ họa, tải thêm phần, ghi
file vào thư mục game. Cách mới không có tên trong hai danh sách đó thì chỉ là nút.

Lần thử này nằm ở `report.*` như lần thử của lỗi người chơi báo, có thêm `report.auto`: thanh trong game không hỏi "Còn lỗi
không?", và "Tự sửa lỗi" vẫn mở danh sách lỗi như thường. Người chơi báo một lỗi khác lúc game đang chạy được nhờ cách này
thì cách này ở lại. Test: `AgvnAutoFixTest` (thử, giữ, trả lại, và năm game hay hỏng), `AgvnAutoRulesTest`
(lần nào được đếm, cách nào app được tự làm).

## Lỗi app nhận ra (`assets/agvn/game-problems.json`)

### Game Windows

| Lỗi | App nhận ra nhờ | Cách sửa (theo thứ tự) |
|---|---|---|
| Game cần Steam | Wine báo thiếu `steam_api.dll` | Gửi nhật ký |
| Thiếu file `.dll` | Wine: `Library X.dll (which is needed by …) not found` | Bật thư viện Windows chứa file đó (DirectX, XAudio, VC++ 2010); thiếu MFC, OpenAL hay PhysX mà trong thư mục game có bộ cài của nó: lấy thư viện từ bộ cài đó đặt cạnh file chạy, không chạy bộ cài, không thay file nào của game (`AgvnRuntimeFiles`, sau bản 0.1.148); gửi nhật ký |
| File `.dll` hỏng hoặc sai 32/64-bit | Wine: lỗi `c000007b` | Gửi nhật ký |
| Game có lớp bảo vệ mà app chưa chạy được (sau bản 0.1.148) | File chạy của game nạp `gpShell.dll` (`AgvnGuarded` đọc bảng import) và game tắt hay bị thoát khi chưa hiện hình. Lớp này nạp một bản `ntdll.dll` riêng rồi nhảy vào mã `syscall` x64 trong đó; Wine arm64ec với FEX không chạy được (game Unity, Snapdragon 8 Elite, 14/12/2026). Hộp xem trước khi thêm game cũng báo | Gửi nhật ký. Không cách nào trong app giúp được; muốn chạy phải dựng lại FEX và Wine |
| Game cần .NET | Wine: `Wine Mono is not installed`: file chạy của game, hoặc chương trình nó mở, viết bằng .NET (C#) mà Wine chưa có Wine Mono. Xem "Game .NET (Wine Mono)" bên dưới | Cài .NET cho game (Wine Mono); game ở Proton 10 hay 11: chạy bằng Wine cũ (Proton 9); gửi nhật ký. Hộp hỏi cũng gợi ý thêm lại game bằng file chạy chính nếu thư mục còn file `.exe` khác |
| Wine chưa chạy được phần .NET của game | Wine: `Could not load Mono into this process` hoặc `mscoree.dll not found, IL-only binary`: có Wine Mono rồi mà Wine không nạp được | Gửi nhật ký, kèm gợi ý file chạy như trên |
| Driver đồ họa bị lỗi khi game vẽ hình | Hộp "Assertion failed!" của Wine nhắc `winevulkan/loader_thunks.c` và một hàm Vulkan (`vkCreateShaderModule`...): driver bị lỗi ngay trong lúc game nhờ nó dựng hình | GPU Mali, lỗi lúc tạo shader: tắt bước sửa shader "hằng số", rồi bước "cắt hình". Đổi bản DXVK, đổi sang DXVK Sarek (khi có, xem dưới bảng), đổi driver, chạy bằng Wine cũ (Proton 9) khi game đang chạy Proton 10, dùng WineD3D. Game Godot: bỏ cách vẽ đã đổi, chạy bằng Direct3D 11 (ANGLE), hai bước sửa shader, đổi driver |
| Game cần DirectX 11 mức 11.0 | Hộp của game Unreal: "A D3D11-compatible GPU (Feature Level 11.0, Shader Model 5.0) is required to run the engine.", hay câu đó bằng tiếng khác (game Nhật: "D3D11 互換の GPU (機能レベル 11.0、…) が…必要です", từ bản 0.1.35): DXVK hay WineD3D, với driver đang chọn, chưa tới mức DirectX 11 game cần (thiếu tessellation...). Bản DXVK nào cũng cần các tính năng đó. Zink không chạy (dòng bên dưới) thì app nói đúng lý do đó trước | Dùng lại DXVK khi game đang chạy WineD3D, đổi driver. Hộp hiện khi game chạy WineD3D thì từ đó app không đề nghị WineD3D cho game này với driver này nữa (`AgvnOpenGlCheck`, nhớ theo driver và bản app, từ bản 0.1.35) |
| Game Unreal tự dừng vì chờ vẽ hình quá lâu | Hộp "LowLevelFatalError … GameThread timed out waiting for RenderThread after 120.00 secs": phần vẽ hình của Unreal 4 bận liền 120 giây (tải, dựng shader và texture lần đầu trên máy chậm), và Unreal tự dừng (`g.TimeoutForBlockOnRenderFence`). Game không hỏng | Cho game chờ lâu hơn: thêm `-nothreadtimeout` vào tham số chạy của game (bản 0.1.34) |
| Godot không mở được OpenGL | Câu lỗi của Godot (nhật ký `godot.log` hoặc hộp "Unable to initialize video driver"), hoặc game Godot tắt trước khi hiện hình | Chạy Godot bằng Vulkan (Godot 4) hoặc GLES2 (Godot 3), bằng Direct3D 11 (ANGLE, Godot 4.4 trở lên), bỏ cách vẽ đã đổi, đổi driver |
| Godot không mở được OpenGL lẫn Direct3D 11 | Hộp lỗi của Godot 4.4 trở lên: "...required OpenGL 3.3 or Direct3D 11 version" | Chạy bằng Vulkan, bỏ cách vẽ đã đổi, đổi driver |
| Godot không mở được Vulkan | Hộp lỗi của Godot: "...required Vulkan version" | Bỏ cách vẽ đã đổi, chạy bằng Direct3D 11 (ANGLE), đổi driver |
| Game Godot tự tắt sau khi đổi cách vẽ | App đã đổi cách vẽ của game, rồi game tự tắt trong một phút đầu mà không để lại câu lỗi nào | Chạy bằng Direct3D 11 (ANGLE), bỏ cách vẽ đã đổi, đổi driver |
| Game bị tắt khi vẽ hình (OpenGL qua Zink) | Zink báo `vkCreateGraphicsPipelines failed` rồi game tự tắt; hay gặp ở GPU Mali, vì Zink thiếu vài tính năng trên đó | Game Godot: chạy bằng Vulkan (Godot 4) hoặc GLES2 (Godot 3), bằng Direct3D 11 (ANGLE), bỏ cách vẽ đã đổi. Mọi game: đổi driver |
| Driver đồ họa thiếu tính năng DirectX 11 | DXVK: `D3D11CoreCreateDevice: Requested feature level not supported`: driver không đủ tính năng cho mức DirectX nào game xin (vẽ khung dây, geometry shader, transform feedback...) | Đổi driver, dùng WineD3D (trừ khi OpenGL đã không chạy với driver này), gửi nhật ký. Không đổi bản DXVK: bản nào cũng cần các tính năng đó |
| Wine lỗi khi game gọi dịch vụ của Windows (bản 0.1.52) | Wine: một lỗi truy cập bộ nhớ (`EXCEPTION_ACCESS_VIOLATION`) có khung `L"rpcrt4.dll"` trong backtrace, thường ngay sau đó game đứng màn hình đen (Unreal tự bắt lỗi, Wine không in lỗi nào của nó); tìm cả khi game không tự tắt | Chạy bằng Wine cũ (Proton 9), giả lập CPU ổn định, gửi nhật ký |
| Game khoá chết, đứng hình (bản 0.1.63) | Wine: `err:sync:RtlpWaitForCriticalSection section … wait timed out in thread …, blocked by …` lần thứ hai cho cùng một luồng và một khoá, tức luồng đó chờ khoá hơn 1 phút. App bật sẵn kênh `err+sync` khi nhật ký Wine tắt, và ghi `[AGVN] Khoá chết: …` vào dòng cuối của Wine và `su-kien.txt` (`AgvnLockWatch`); tìm cả khi người chơi tự thoát hay vuốt tắt app. Xem "Game khoá chết khi nạp cảnh" bên dưới | Giả lập CPU giữ đúng thứ tự bộ nhớ, tắt Esync, giả lập CPU ổn định hơn, chạy bằng Wine cũ (Proton 9), chạy không có mod, gửi nhật ký |
| Bản 32-bit của game không dùng được bộ nhớ đồ họa (bản 0.1.51) | DXVK: `DxvkMemoryAllocator: Mapping memory failed with VK_ERROR_MEMORY_MAP_FAILED`: chương trình 32-bit không nhận được bộ nhớ đồ họa với driver này (Mali), nên không có DirectX; tìm cả khi game không tự tắt | Chạy bản 64-bit của game (nếu có), đổi driver, đổi loại bộ nhớ đồ họa (kiểu 1 rồi kiểu 2, từ 29/12/2026), dùng WineD3D, gửi nhật ký. Không đổi bản DXVK: bản nào cũng cần bộ nhớ đó |
| Máy không chạy được OpenGL với driver này | Mesa: `failed to load driver: zink`: Zink không khởi động được trên driver Vulkan của game, nên game OpenGL và WineD3D không vẽ được | Dùng lại DXVK (game đang dùng WineD3D), đổi driver, gửi nhật ký. Từ đó app không đề nghị WineD3D với driver này nữa (`AgvnOpenGlCheck`, nhớ theo driver và bản app), dù game kết thúc thế nào (từ 09/10/2026, cả khi người chơi tự thoát) |
| Không tạo được DirectX / thiếu DirectX 11 | Câu lỗi của DXVK, Unity (`InitializeEngineGraphics failed`) | Đổi bản DXVK, đổi driver (Turnip ↔ System), dùng WineD3D. "Đổi bản DXVK" chỉ hiện khi bản kia chạy được: DXVK 2.x cần Vulkan 1.3, nên với driver của máy (System) thấp hơn, lúc mở game vẫn chạy 1.10.3 và nút đó không hiện (`AgvnDxvkPick.sameAtStart`) |
| DXVK không đọc được texture nén (bản 0.1.45) | DXVK: `D3D11: Cannot create shader resource view`, rồi game tự tắt (game Unreal hiện hộp "LowLevelFatalError … CreateShaderResourceView … failed with error E_INVALIDARG"). Ca đầu, 15/10/2026: Av Director Life, Mali-G925, DXVK 2.3.1. Xem "Texture nén BCn với DXVK 2.x" bên dưới | Đổi DXVK về 1.10.3 (fix `dxvk-old`, có cả khi "Đổi DXVK" đã thử), nén lại ảnh của game (`bcn-astc`, máy Mali, từ 29/12/2026), đổi driver (Turnip tự đọc được BCn), gửi nhật ký |
| Game Unreal báo lỗi rồi tự tắt (bản 0.1.46) | Hộp "The UE-… Game has crashed and will close" của Unreal. Hộp này không phải hộp thông báo của Windows nên Wine không ghi; app đọc tiêu đề của nó từ cửa sổ X (`AgvnUnrealBox`, `WM_NAME`), ghi vào `su-kien.txt` và vào dòng cuối của Wine (`[AGVN] Unreal crash box: …`). Câu lỗi trong hộp thì app chưa đọc được. Dòng của DXVK (`dxvk-view`…) nói rõ hơn thì app báo lỗi đó trước | Đổi DXVK, đổi driver, giả lập CPU ổn định hơn, chạy bằng Wine cũ (Proton 9), về cấu hình gốc, gửi nhật ký |
| Driver đồ họa lỗi giữa chừng | `VK_ERROR_DEVICE_LOST`, khi game tự tắt; từ 29/12/2026 cả khi game đứng mà không tắt (đen từ đầu, chưa vẽ gì, hoặc không có khung hình mới từ 10 giây) rồi người chơi thoát (`AgvnGpuLost`) | Bỏ một bước vẽ sớm (Adreno 725/730), để Turnip tự chọn chế độ dựng hình, đổi driver, đổi DXVK, hạ Đồ họa. Máy Adreno 6xx mà game chưa vẽ được gì trên DXVK 2.x: đổi DXVK lên đầu, và thanh màn hình đen cũng hỏi cách đó trước; đỡ hay không thì hỏi lại như mọi cách. Chưa thử máy |
| Hết bộ nhớ đồ họa / hết RAM | DXVK, Unity, Unreal báo hết bộ nhớ; DXVK không gắn được bộ nhớ cho texture (`Failed to bind device memory`, xem ví dụ Boxman bên dưới) | Hạ Đồ họa. Hết bộ nhớ đồ họa trên máy Mali còn có "Nén lại ảnh của game" (`bcn-astc`), "Đổi cách giải nén ảnh" (`bcn-cpu`) và đổi sang DXVK Sarek (khi có). Từ lần mở sau, game tự tiết kiệm RAM như Siêu nhẹ (`giam-ram.md`) |
| GPU hết bộ nhớ dựng hình (bản 0.1.30) | Driver Mali báo `GROUP_ERROR_TILER_HEAP_OOM` từ 20 lần trong một phiên, khi game đang chạy (xem ví dụ Thanh Âm Mùa Hạ bên dưới) | Hỏi ngay trên thanh trong game: hạ Đồ họa. Từ lần mở sau, game tự tiết kiệm RAM như Siêu nhẹ. Phiên đó không được tính là chạy tốt |
| File game hỏng | Unity: `is corrupted` | Gửi nhật ký (cần chép lại game) |
| Không tìm thấy file của game | Hộp "File not found." của Wine: file chạy của game, hoặc file game cần, không còn ở chỗ cũ. File chạy không còn thì từ 29/12/2026 app báo ngay lúc bấm "Chơi", chưa mở Wine (`AgvnGamePlace`) | Gửi nhật ký (cần chép lại game, hoặc "Trỏ lại thư mục" nếu thư mục game đã được đổi tên hay dời) |
| Game không mở được thư viện DLL của nó (bản 0.1.42) | Hộp "No access to memory location." của Wine (dòng `MSGBOX_OnInit`, có cả khi tắt nhật ký Wine). Ca đầu, 14/10/2026: game RPG Maker VX Ace ở `Download`, Proton 10 + FEX. `DllMain` của `RGSS301.dll` gặp lỗi truy cập bộ nhớ, ngay sau dòng `noexec filesystem, mapped … without PROT_EXEC`. Xem "DLL ở bộ nhớ chung" bên dưới | Chạy nhẹ (game RPG Maker XP/VX/VX Ace), chạy phần 32-bit bằng WOWBox64, chạy bằng Wine cũ (Proton 9), gửi nhật ký |
| File chạy của game không đúng định dạng | Hộp "Bad EXE format" của Wine: file được mở không phải chương trình Windows mà Wine chạy được (file hỏng hoặc chép chưa xong, chương trình 16-bit hay DOS, không phải file chạy của game). Trước đây app chỉ báo "Game tắt ngay sau khi mở" | Gửi nhật ký (cần chép lại game, hoặc thêm lại game bằng đúng file chạy) |
| Game Unity crash rồi đứng hình | Unity tự bắt crash nên Wine không thấy gì: nhật ký Unity (`Player.log`) có `Crash!!!` và "A crash has been intercepted by the crash handler". App đọc nhật ký này cả lúc game đang chạy (xem ví dụ Become A Vtuber bên dưới) | Giả lập CPU ổn định hơn, vẽ bằng một luồng, Wine cũ (Proton 9), đổi DXVK, đổi driver, về cấu hình gốc, gửi nhật ký |
| Game crash | Wine in báo cáo crash, hoặc game tự tắt trong phút đầu với mã lỗi của Windows (0xC…) | Chạy nhẹ (game RPG Maker XP/VX/VX Ace đang chạy Windows), đổi DXVK, giả lập CPU ổn định hơn, vẽ bằng một luồng (game Unity), đổi driver, về cấu hình gốc |
| Game tự tắt lúc máy gần hết RAM | Game tự đóng, không crash, không câu lỗi, trong khi 30 giây trước đó RAM trống đã xuống dưới mức của thanh cảnh báo RAM (một phần mười RAM của máy, từ 600 MB đến 1,2 GB), kể cả khi game chưa kịp hiện hình | Dùng lại cấu hình đã chạy được, hạ Đồ họa, nén lại ảnh hoặc đổi cách giải nén ảnh (chỉ máy Mali), đổi sang DXVK Sarek (khi có), gửi nhật ký. Từ lần mở sau, game tự tiết kiệm RAM như Siêu nhẹ. Game đã tiết kiệm như vậy mà vẫn hết RAM: không đề nghị hạ Đồ họa nữa |
| Game không chịu độ phân giải nhỏ ("The current resolution is too low") | Game tắt trước khi hiện hình, màn hình dưới 480 dòng | Nâng Đồ họa (thường là Thấp 854×480), dùng lại cấu hình đã chạy được |
| Game không chạy với cấu hình mới | Lần trước chạy được, đổi cấu hình xong thì tắt trước khi hiện hình | Dùng lại cấu hình đã chạy được, về cấu hình gốc |
| Game tắt ngay, không rõ lỗi | Game tắt trước khi hiện hình | Chạy nhẹ (game RPG Maker XP/VX/VX Ace đang chạy Windows), về cấu hình gốc, đổi DXVK, đổi driver, gửi nhật ký |

Ví dụ ngày 06/10 (bản 0.1.20): Thorn Sin (Unity 2020.3, DirectX 11) trên Xiaomi 24094RAD4G, GPU PowerVR BXM-8-256,
driver Vulkan 1.1. Cả năm lần chơi, game chạy bằng WineD3D và tắt ở "Failed to initialize graphics": WineD3D vẽ bằng
OpenGL, mà Zink không khởi động được trên driver đó (`failed to load driver: zink`). DXVK cũng không giúp được: theo mã
nguồn DXVK 1.10.3 (`D3D11Device::GetDeviceFeatures`), DirectX 11 cần geometry shader ở mọi mức, vẽ khung dây
(`fillModeNonSolid`) từ mức 9.1 và transform feedback từ mức 10.0; driver PowerVR này thiếu ít nhất hai thứ sau. "Tự
sửa lỗi" chỉ biết "Game báo thiếu DirectX", và vì game đang dùng WineD3D nên hộp hỏi chỉ còn "Gửi nhật ký". Giờ app nói
đúng lý do, đề nghị đưa game về DXVK, và không đề nghị WineD3D với driver đó nữa. Máy chỉ có driver như vậy thì không
chạy được game DirectX 10/11. Game "Chạy nhẹ" (Ren'Py, RPG Maker, Godot) không cần DirectX nên vẫn chạy.
Thêm game Unity hay Unreal trên máy như vậy thì app nói trước là có lẽ không chạy được (`AgvnGameFit`, xem
`hieu-nang-moi-may.md`).

Ví dụ ngày 09/10 (bản 0.1.32): Support Pregnancy School (Unreal) trên Samsung Galaxy M34 (Exynos 1280, GPU Mali-G68,
driver Vulkan 1.1, 7,2 GB RAM), Proton 10. Ở Đồ họa Thấp (854×480), game chạy bằng DXVK 1.10.3 nhưng màn hình đen: GPU
bận 70–98%, không ra khung hình nào trong 35–55 giây cuối, app và game dùng 3 GB RAM. Người chơi báo "Màn hình đen dù
game vẫn chạy", và "Tự sửa lỗi" thử từng cách:
- "Đổi DXVK sang bản 2.3.1": không đổi được gì, vì DXVK 2.x cần Vulkan 1.3 nên lúc mở game app vẫn chạy 1.10.3. Hai lần
  chơi phí công. Giờ nút này không hiện khi bản kia không chạy được với driver của game.
- "Dùng WineD3D": Zink không chạy trên driver này (`failed to load driver: zink`), nên WineD3D không có OpenGL, và
  Unreal hiện hộp "A D3D11-compatible GPU (Feature Level 11.0, Shader Model 5.0) is required to run the engine."
  (ảnh anh Sơn gửi). Phiên đó kết thúc bằng lệnh thoát của app (mã 137) mà không có câu hỏi nào, nên bản 0.1.32 không
  ghi nhận Zink lỗi. Giờ app ghi nhận ngay khi thấy dòng đó, dù game kết thúc thế nào, và không đề nghị WineD3D với
  driver này nữa.
- "Về cấu hình gốc": game dừng ngay lúc mở, `"d3d11.dll" failed to initialize` (thư mục game có sẵn `d3d11.dll` riêng,
  gói GameHub). Nhật ký không cho biết vì sao: logcat đã hết chỗ từ 13:07.

Màn hình đen ở DXVK thì chưa rõ lý do: game có thể vẫn đang tải và dựng shader (Unreal trên GPU Mali yếu, texture BCn
phải giải nén), hoặc bị kẹt. Thử để game chạy 3–5 phút một lần ở Đồ họa Thấp.

Nhật ký thứ hai của máy này (09/10, 14:23–14:35, vẫn bản 0.1.32) có năm lần chơi:
- Lần "Dùng WineD3D" thật ra chạy DXVK: `moi-truong.txt` có `DXVK_CONFIG`, không có `WINE_D3D_CONFIG`, và giống hệt
  cấu hình app trả về sau đó. Cách sửa đã mất trước khi game mở. App vẫn hỏi về WineD3D, người chơi bấm "Vẫn còn lỗi",
  nên app bỏ một cách chưa chạy. Lý do và cách sửa: "Người chơi báo lỗi" bên dưới (bản 0.1.34).
- "Về cấu hình gốc": hộp "Assertion failed! … vkCreateShaderModule" (driver Mali không dựng được shader của DXVK), rồi
  màn hình đen; bật "Đồng bộ khung hình" cũng không hơn, và app báo đã thử hết cách.
- Lần cuối, với cấu hình trước khi thử: đứng hình 25 giây, không ra khung hình nào trong 40 giây cuối, RAM còn 600 MB.

Nhiều khả năng máy này không chạy được game: WineD3D cần Zink mà driver thiếu tính năng Zink cần, còn DXVK thì lỗi
shader hoặc đen màn hình.

Nhật ký thứ ba (09/10, 17:02–17:59, vẫn bản 0.1.32): lần 17:14 chạy 29 phút và tới được menu, nhưng nền phía sau vẫn
đen; lúc cuối GPU bận 64–94% mà không ra khung hình nào trong 60 giây. Bật lại bước sửa shader "cắt hình", giải nén BCn
bằng CPU, đổi tên `d3d11.dll` của gói GameHub: mỗi lần chỉ chạy 1,5–4 phút, vẫn đen. Lần cuối (không còn `d3d11.dll`
của gói, BCn bằng CPU) Unreal hiện hộp "GameThread timed out waiting for RenderThread after 120.00 secs" rồi tự dừng.
Bản 0.1.34 nhận ra hộp đó và đề nghị thêm `-nothreadtimeout` vào tham số chạy để Unreal chờ thay vì tự dừng. Người
chơi có đổi "Mức tính năng VKD3D" (9_1, 11_0), nhưng mức đó chỉ dùng cho game DirectX 12, không đổi gì với game
DirectX 11 này.

Ví dụ ngày 10/10 (bản 0.1.27): MK Days (Unreal, gói Việt hoá có cheat AGVN) trên Xiaomi 23090RA98G (Dimensity 7200,
GPU Mali-G610, driver của máy, Vulkan 1.3). Hai lần đầu chạy Proton 10 với DXVK, lần thứ ba chạy Proton 9: cả ba lần
đều hiện hộp "Assertion failed! … vkCreateShaderModule" (dòng 3520 của Proton 10, dòng 3275 của Proton 9), nên đổi
Wine không giúp được. Cả ba lần hai bước sửa shader cho Mali vẫn bật, và người chơi vuốt tắt AGVN thay vì bấm OK, nên
bản 0.1.27 không hỏi gì (từ bản 0.1.33 app vẫn hỏi sau khi vuốt tắt). Lần thứ tư người chơi tự chọn WineD3D: Zink chạy
nhưng thiếu ba tính năng trên Mali-G610 (`logicOp`, `fillModeNonSolid`, `shaderClipDistance`), và Unreal hiện hộp
DirectX 11 mức 11.0 bằng tiếng Nhật. App chưa đọc được câu tiếng Nhật nên báo nhầm "Game tắt ngay sau khi mở". Từ bản
0.1.35 app nhận ra câu đó bằng mọi thứ tiếng (trong hộp lỗi có "D3D11", mức 10.x hay 11.x rồi shader model 4.x hay
5.x), và không đề nghị WineD3D cho game này với driver này nữa. Với game này nên thử: dùng lại DXVK, tắt bước sửa
shader "hằng số", rồi bước "cắt hình".

Ví dụ ngày 06/10 (bản 0.1.23): Become A Vtuber (Unity 6, DirectX 11) trên Redmi K30 5G, GPU Adreno 620, chạy bằng
Proton 10. Cả năm lần chơi, game crash ở cùng một chỗ (`UnityPlayer.dll+0x8d8b1a`) lúc tải cảnh đầu; dòng cuối trước
crash là cảnh báo về ảnh `mini game1_great`. Người chơi đã đổi bản Turnip và bật DXVK async mà chỗ crash không đổi.
Unity tự bắt crash này (`Player.log` có `Crash!!!`, danh sách module, ngăn xếp và "A crash has been intercepted by the
crash handler"), nên Wine không báo gì và game đứng hình mãi. Người chơi rời app rồi vuốt tắt AGVN, nên "Tự sửa lỗi"
không hỏi gì. Giờ app đọc nhật ký Unity mỗi 3 giây trong lúc game chạy (`AgvnUnityCrashWatch`). Thấy crash thì app ghi
vào `su-kien.txt`, hiện thanh "Game bị lỗi và đã dừng" và đóng game sau 10 giây. 10 giây này chỉ tính lúc người chơi ở
trong app. Về thư viện, app hỏi `unity-crash`, nút đầu là giả lập CPU ổn định hơn: chỗ crash nằm trong mã của Unity,
phần app chạy qua giả lập CPU (FEX), còn đổi driver hay DXVK async thì chỗ crash vẫn vậy. Phiên đã bị vuốt tắt sau
crash cũng được hỏi ở lần mở app sau, và `tom-tat.txt` ghi "Game bị lỗi (crash) – Unity báo crash trong …; sau đó: …".
Nếu Unity kịp ghi báo cáo (`error.log` trong thư mục `Crashes` mà nhật ký nhắc), app chép nó vào phiên chơi thành
`unity-crash.txt`, và tóm tắt ghi thêm tên lỗi, như "Access Violation 0xc0000005, đọc 0x0". Unity cũng bắt cả crash lúc
game đang thoát. Thoát bằng app thì crash đó không tính (`AgvnClosing`, xem "Thoát game"); thoát từ menu của chính game
thì app không biết, nên hộp hỏi có câu "Nếu chính bạn vừa thoát game thì bỏ qua thông báo này", như thông báo hết RAM.

Ví dụ ngày 06/10 (bản 0.1.23): Boxman (Unity 2019.4, DirectX 11) trên Galaxy SM-S947B, GPU Samsung Xclipse 960, driver
của máy, Proton 10. Cả năm lần chơi, DXVK không gắn được bộ nhớ cho một texture (`DxvkImage::DxvkImage: Failed to bind
device memory`); Unity không tạo được texture đó (`d3d11: failed to create 2D texture … [D3D error was 80070057]`, lần
đầu là ảnh 4096×8192), rồi Unity tự bắt crash và game đứng hình (bốn lần), hoặc đứng 20 giây rồi người chơi thoát. Lúc
đó DMA-BUF (bộ nhớ đồ họa) của game lên tới khoảng 1 GB. Đổi giả lập CPU hay Wine không giúp được lỗi này, nên từ bản
0.1.28 dòng đó thuộc lỗi `gpu-memory` (xét trước `unity-crash`): app đề nghị hạ Đồ họa, và từ lần mở sau dùng mức tiết
kiệm RAM cao nhất của game (Unity ở chất lượng thấp nhất: texture nhỏ hơn, ít bộ nhớ đồ họa hơn).

Ví dụ ngày 07/10 (bản 0.1.28): Thanh Âm Mùa Hạ (Unreal, `GalHome-Win64-Shipping.exe`, có mod UE4SS) trên Xiaomi
25060RK16C, GPU Mali-G925-Immortalis, driver của máy. Bốn trong năm lần chơi, driver Mali báo `Received a
GROUP_ERROR_TILER_HEAP_OOM error` khoảng 0,6 giây một lần (30–80 lần trong `wine-cuoi.txt`). Đó là lúc GPU hết bộ nhớ
để chia hình thành từng ô màn hình (tiler heap), nên phải vẽ mỗi khung hình thành nhiều phần. Lúc đó:
- game khựng 1–5 giây liên tục, có lúc đen màn hình;
- game và app dùng tới 5,5–5,9 GB RAM, máy chỉ còn 0,6–0,7 GB trống;
- người chơi tự thoát sau hơn một phút.

Lần chơi duy nhất không có lỗi này chỉ dùng 2,7 GB.

Trước bản 0.1.30, người chơi tự thoát sau một phút thì app coi là lần chạy tốt và lưu cấu hình đó. Giờ thì khác:
- `AgvnWineTail` đếm mọi dòng `TILER_HEAP_OOM`, kể cả những dòng bị gộp trong `wine-cuoi.txt`;
- từ 20 lần, thanh trong game hỏi ngay ("GPU hết bộ nhớ dựng hình", lỗi `gpu-tiler`, `when: live`) và đề nghị hạ
  Đồ họa. Từ lần mở sau, game dùng mức tiết kiệm RAM cao nhất (`AgvnMemorySaver.markRamShort`; với Unreal là texture
  pool nhỏ hơn);
- phiên đó không được tính là chạy tốt (`AgvnEvidence.good`);
- `su-kien.txt` ghi số lần.

Lỗi này chỉ nhận ra qua dòng driver in ra, không dựa vào loại GPU. Máy nào báo thì được hỏi, máy chạy tốt không bị
hỏi.

Khi máy hết RAM, hệ thống có thể tắt riêng tiến trình game mà không tắt AGVN. Lúc đó Wine kết thúc với mã 0, còn Wine,
DXVK và engine của game đều không kịp ghi gì. Trước đây app coi đó là game thoát bình thường và còn lưu cấu hình đó là
cấu hình chạy tốt. Ví dụ ngày 04/10: game Unity trên máy Mali-G610 7,2 GB bị tắt ở cùng một cảnh trong cả bốn lần
chơi, 7–17 giây sau thanh cảnh báo RAM, khi RAM trống chỉ còn 0,4–0,7 GB. Người chơi tự thoát từ menu của game lúc RAM
đang thấp cũng gặp thông báo này, nên trong thông báo có câu "Nếu chính bạn vừa thoát game thì bỏ qua thông báo này".

App xét lỗi theo thứ tự: lỗi có câu lỗi hay báo cáo crash của Wine trước, rồi tới hết RAM, rồi mới tới các lỗi chỉ đoán
từ cách game tắt (tắt trước khi hiện hình, màn hình nhỏ). Ngày 05/10, Lg Light (Lifeguard Holic, Unity 6) trên máy
Mali-G925 11,1 GB không qua được màn tải trong cả năm lần chơi: game lên tới 5,6–7,1 GB rồi bị tắt khi RAM trống chỉ
còn 170–370 MB. Bản 0.1.17 đọc hai lần trong đó thành "Game tắt ngay sau khi mở" (đề nghị về cấu hình gốc, đổi DXVK,
đổi driver) và "Game không chạy ở độ phân giải 640×360" (đề nghị nâng Đồ họa, và nhớ 640×360 là màn hình game không
chịu). Không cách nào trong đó bớt được RAM.

Game đã tiết kiệm RAM như Siêu nhẹ (vì từng hết RAM) mà vẫn hết RAM thì hộp hỏi nói rõ điều đó ("…dù game đã chạy với
mức tiết kiệm RAM cao nhất…", `low-ram-saved`, `killed-low-memory-saved`, `killed-ram-limit-saved`) và không đề nghị hạ Đồ họa. Lúc đó hạ Đồ họa
chỉ đổi màn hình và FPS, gần như không bớt RAM: Lg Light lên 5,8 GB ở 1600×900 và 6,8 GB ở 640×360. Còn lại là đóng
app khác, khởi động lại máy, dùng lại cấu hình đã chạy được (nếu có), nén lại ảnh hoặc đổi cách giải nén ảnh (chỉ máy
Mali, xem `giam-ram.md`), đổi sang DXVK Sarek (khi có) và gửi nhật ký. Nếu vẫn vậy, game cần nhiều RAM hơn máy còn trống.

App biết game Godot là bản nào (4.6, 3.5...) nhờ dòng đầu nhật ký của Godot (`godot.log`, app chép vào thư mục phiên
chơi), hoặc nhờ phần đầu file `.pck` của game (file `.pck` riêng hoặc gắn trong file `.exe`).

Game Godot đóng gói trong một file `.exe` (không có file `.pck` riêng) trước đây bị nhận là game không rõ engine, nên
thiếu OpenGL 3.3 qua Zink và không có cách sửa nào của Godot. Giờ app nhận ra nó lúc thêm game và lúc mở game (gói của
Godot nằm ở cuối file `.exe`), hoặc khi hộp lỗi của game là câu của Godot.

"Direct3D 11 (ANGLE)": Godot 4.4 trở lên vẽ được bằng ANGLE, tức OpenGL ES dựng trên Direct3D 11. Như vậy game đi qua
DXVK chứ không qua Zink, hợp với GPU Mali, nơi Zink thiếu tính năng. Nếu ANGLE không mở được, Godot tự quay về OpenGL
như cũ. App chỉ đổi cách vẽ bằng tham số chạy game (`--rendering-method gl_compatibility --rendering-driver
opengl3_angle`), và mỗi lần chỉ giữ một cách vẽ đã đổi.

DXVK-Sarek người chơi tự cài (nút "Cài thêm" ở mục DXVK) giờ cũng được tắt một bước sửa shader của wrapper
(`WRAPPER_NO_PATCH_OPCONSTCOMP`), như upstream vẫn làm với bản Sarek của họ. Bước này chạy đúng lúc game tạo shader
(`vkCreateShaderModule`). Một máy Mali-G925 dùng Sarek tự cài đã bị lỗi driver ở đúng bước đó.

"Đổi sang DXVK Sarek" (`dxvk-sarek`, từ 29/12/2026) là phần tải thêm cho game đang mở bằng DXVK 1.10.3, tức mọi máy Mali
và máy có Vulkan dưới 1.3: khi hết RAM hay hết bộ nhớ đồ họa, driver không cấp bộ nhớ, driver lỗi khi vẽ hình, hoặc người
chơi báo đen màn. Bấm nút thì lần mở đó app hỏi tải rồi cài; không tải thì game chạy 1.10.3 như cũ và nút vẫn còn. **Nút
chưa hiện ở bản nào**, vì gói tải thêm chưa đăng: xem "DXVK-Sarek cho máy Mali" trong `hieu-nang-moi-may.md`.

"Đổi sang DXVK 3.2.1" (`dxvk-3`, từ 29/12/2026, cũng chờ đăng gói) chỉ hiện cho game ở Proton 11 trên driver có Vulkan 1.4; game
rời Proton 11, hoặc gói không tải về được, thì tự về bản DXVK trước khi đổi. Vì sao và cách đăng: "DXVK 3 và VKD3D 3 chỉ đi với Proton 11" trong `proton-11.md`.

Wrapper Vulkan đi kèm app (`libvulkan_wrapper.so`, hàm `wrapper_CreateShaderModule`) chỉ sửa shader khi GPU là Mali
(driver ARM). Nó chép shader ra rồi chạy hai bước: đổi `OpConstantComposite` thành `OpSpecConstantComposite`, và bỏ
`ClipDistance`/`CullDistance`. Mỗi bước có một công tắc (`WRAPPER_NO_PATCH_OPCONSTCOMP`,
`WRAPPER_NO_REMOVE_CLIP_DISTANCE`; số khác 0 là tắt). Khi game Mali bị "Assertion failed!" lúc tạo shader, hộp hỏi có
“Tắt bước sửa shader "hằng số" của GPU Mali” và “Tắt bước sửa shader "cắt hình" của GPU Mali” (`AgvnWrapperPasses`). Mỗi nút ghi công tắc vào
biến môi trường của riêng game đó. Nút đã thử mà vẫn lỗi thì lần sau hộp hỏi nút còn lại, nên hai bước được thử lần lượt.
Thư mục game dài thì dòng Wine ghi chữ trong hộp bị cắt giữa tên hàm (`vkCreateShaderMo`) hoặc trước tên hàm; hai
nút vẫn được hỏi (`AgvnWrapperPasses.creatingShader`).

### Game "Chạy nhẹ"

| Lỗi | App nhận ra nhờ | Cách sửa |
|---|---|---|
| Game báo lỗi script | Ren'Py ghi `traceback.txt` trong lúc chơi; game MV/MZ hiện màn hình lỗi hoặc thiếu file ảnh, dữ liệu (`html-compat.js` giữ câu lỗi) | Chạy bằng Windows, gửi nhật ký |
| Trang game HTML bị tắt | WebView của Android mất trang game (thường do hết RAM), lần thứ hai trong một lần chơi | Đóng app khác rồi mở lại game, gửi nhật ký, chạy bằng Windows |
| Game bị tắt đột ngột | Android ghi tiến trình của Ren'Py hoặc mkxp-z bị lỗi (`CRASH`, `CRASH_NATIVE`). Từ bản 0.1.42, phiên đó được lưu vào `AGVN-Player/logs/<tên game>/<giờ>/`: `tom-tat.txt`, và với lỗi mã máy, `loi-ma-may.txt` (tín hiệu, địa chỉ lỗi, các dòng `#00 pc …` đọc từ tombstone của Android 12 trở lên, `AgvnTombstone`) | Chạy bằng Windows, gửi nhật ký |
| Game bị treo | Android ghi tiến trình không phản hồi (`ANR`) | Chạy bằng Windows, gửi nhật ký |

Lỗi mà bộ chạy game đã tự giải thích kèm cách sửa thì không hỏi lại ở thư viện: lỗi của mkxp-z (kể cả hướng dẫn chép
RTP), Ren'Py hay Godot dừng trước màn hình đầu. Hộp báo lỗi đó có sẵn nút "Gửi nhật ký cho AGVN".

Trang game HTML bị tắt lần đầu (từ 29/12/2026, `AgvnHtmlReload`): app nạp lại game ngay tại chỗ, một lần cho mỗi lần bấm
"Chơi". Game về màn tiêu đề, save còn nguyên, ảnh lớn hơn 2048 px được thu nhỏ (như khi mất WebGL), và một dòng báo cho
người chơi. Trang bị tắt lúc người chơi đang ở app khác thì chỉ nạp lại khi họ quay về. Bị tắt lần nữa thì dừng hẳn và về
thư viện: khuyên đóng app khác trước, vì chạy bằng Windows còn tốn RAM hơn. "Tắt tự thử" của game tắt luôn việc này. Game
Tyrano không có `html-compat.js` nên nạp lại mà không thu nhỏ ảnh. Test: `AgvnHtmlReloadTest`.

Game Tyrano dạng thư mục (sau bản 0.1.148, `AgvnHtmlChoices`) có thêm hai phần thuần trình duyệt: `html-recover.js` (mất
hình quá 5 giây thì nạp lại trang) và `html-stop.js` (lỗi làm game dừng thì báo). Không có `require`, `process`, `nw`: phần
đó từng làm một game Tyrano mất jQuery.

- Áp cho game thêm từ nay về sau, và cho game đã có mà trang vừa báo một lỗi không ai bắt (`Uncaught …`), từ lần mở sau.
- Canvas bị mất nhỏ hơn nửa màn hình thì không nạp lại: chữ và ảnh của game nằm ngoài canvas, truyện vẫn đi tiếp.
- **Đường lùi:** menu ☰ → "Trang game" → bỏ chọn, chỉ cho game đó.
- Test: `AgvnHtmlChoicesTest`, `tools/agvn/tests/browser/tyrano_cases.js`.

Tắt thử plugin của game RPG Maker MV/MZ (sau bản 0.1.148, `AgvnHtmlPlugins`, `html-plugins.js`): "Tự sửa lỗi", kể cả
"Lỗi khác", có "Tắt thử phần mở rộng (plugin) của game" khi game báo lỗi script, bị treo, thiếu tệp, hoặc người chơi tự
báo. Menu ☰ → "Chữ và plugin của game" cũng mở được danh sách đó.

- Chọn là bật, bỏ chọn là tắt. Plugin có tên trong lỗi nằm đầu danh sách, và lúc đó thanh báo lỗi trong game có nút "Tắt thử
  phần lỗi".
- Chỉ tắt lúc chạy: app đổi `status` trong `$plugins` trước khi engine đọc, `js/plugins.js` của game không bị sửa.
- **Đường lùi:** mở lại danh sách, chọn lại, hoặc "Bật lại tất cả".
- Test: `AgvnHtmlPluginsTest`, `tools/agvn/tests/browser/plugin_cases.js`.

Game web dừng vì lỗi thì có ngay một thanh ở mép trên màn hình game (`AgvnHtmlStop`), chậm nhất 2 giây sau khi trang
giữ lỗi trong `__agvnFatal`:

- Các nút: "Chạy bằng Windows" (khi thư viện cũng sẽ mời: game có exe, và chưa thử Windows mà vẫn lỗi), "Gửi nhật ký",
  "Đóng". Game Electron hay bị treo khi chạy bằng Windows, nên "Gửi nhật ký" đứng trước. Game thiếu tệp thì không mời
  Windows, vì ở đó cũng thiếu đúng tệp ấy.
- Các nút nằm trên một hàng để thanh thấp, không che dòng lỗi và nút Retry của engine ở giữa màn hình. Bấm Retry mà
  game chạy tiếp thì thanh tự tắt và lỗi đó được quên đi.
- Người chơi đã bấm một nút trên thanh thì thư viện không hỏi lại lỗi đó; riêng lỗi thiếu tệp thư viện vẫn chỉ cách tải
  lại game.
- MV thiếu một bản đồ hay tệp dữ liệu engine chờ (`data/Map002.json`): app trả mã 404, MV coi như đã nạp nên game đứng im
  mãi mà không báo gì. `html-rpg-files.js` cho engine biết như trên PC: engine xin lại bản đồ 3 lần, rồi hiện "Failed to
  load" kèm nút Retry (MV 1.5.0 trở về trước không có nút), và thanh này hiện lên. Yêu cầu của plugin vẫn nhận mã 404,
  âm thanh thiếu vẫn được bỏ qua.
- MZ thiếu tệp hiệu ứng của một hoạt cảnh (`effects/Tên.efkefc`): game chạy tiếp, hoạt cảnh đó chỉ còn tiếng và chớp
  màu. Trước đây engine chờ tệp đó mãi: cảnh có nạp trước nó không vào được, trận đánh dùng nó đứng im. Tên tệp nằm
  trong `app/chay-nhe.txt` như mọi tệp thiếu.
- WebView của máy cũ hơn bản 94 (9/2021) và có script của game nó không đọc được (`SyntaxError`, kể cả của một plugin
  lúc nạp): thanh nói rõ phần nào đã cũ, bản mấy (`AgvnOldWebView`). Máy có cửa hàng Google thì có thêm nút "Cập nhật"
  mở đúng trang của nó. Máy không có, hoặc WebView là của hãng máy, thì mời như trên. Android 8 và 9 được cập nhật tới
  bản 138, vẫn mới hơn mức này.
- Game NW.js và Electron không có màn lỗi như RPG Maker. `html-stop.js` coi trang là đã dừng khi có lỗi không ai bắt, và
  suốt khoảng 15 giây trang không nhúc nhích, lại không có gì để xem hoặc vòng vẽ đã chết vì lỗi. `<canvas>` có sẵn
  trong trang mà chưa script nào vẽ lên cũng là không có gì để xem. Game vẫn chạy sau lỗi thì không hiện gì.

### Cả hai loại game

| Lỗi | App nhận ra nhờ | Cách sửa |
|---|---|---|
| Máy hết RAM nên Android tắt game | Lý do Android ghi lại (`LOW_MEMORY`) | Hạ Đồ họa (game Windows và Ren'Py), nén lại ảnh hoặc đổi cách giải nén ảnh (game Windows trên máy Mali), đổi sang DXVK Sarek (khi có), gửi nhật ký. Từ lần mở sau, game tự tiết kiệm RAM như Siêu nhẹ. Game đã tiết kiệm như vậy mà vẫn bị tắt: dùng lại cấu hình đã chạy được, nén lại ảnh hoặc đổi cách giải nén ảnh (Mali), đổi sang DXVK Sarek (khi có), gửi nhật ký, không đề nghị hạ Đồ họa nữa |
| Game dùng quá mức RAM máy cho phép (Android 17 trở lên) | Lý do Android ghi lại (`MEMORY_LIMITER`), hoặc nhân hệ điều hành đã tắt tiến trình game trong lúc chơi (`AgvnRamLimit`) | Như trên, trừ hai cách về ảnh và DXVK Sarek (Android không tính bộ nhớ của driver đồ họa vào mức này). Hộp hỏi nói rõ đóng bớt app khác không giúp được. Xem `giam-ram.md` |
| Máy tắt game khi chạy nền | Lý do Android ghi lại (`SIGKILL` khi game chạy nền) | Mở cài đặt pin của AGVN |
| Game chậm vì GPU | GPU từ 85% trở lên | Hạ Đồ họa, thử chế độ dựng hình Gmem, để Turnip tự chọn, bỏ bớt khung hình (RPG Maker) |
| Game chậm vì CPU | Một nhân CPU từ 90% trở lên | DXVK chạy thẳng trên chip ARM (bản arm64ec), giả lập CPU nhanh hơn, bỏ bớt khung hình (RPG Maker), tắt Tiết kiệm pin |
| Game chậm, máy giấu mức bận của GPU | CPU không bận, nên nhiều khả năng là GPU | Hạ Đồ họa, thử Gmem, DXVK arm64ec, bỏ bớt khung hình |
| Game chậm, không biết GPU hay CPU | Game HTML trên máy giấu mức bận của GPU | Như trên |

Người chơi tự vuốt tắt AGVN khỏi danh sách app gần đây thì không phải lỗi. Khi đó AGVN tự tắt mình (`SIGKILL`, giống
như máy tắt), nên trước khi tắt nó ghi lại là người chơi vuốt tắt, cùng các dòng cuối của Wine (`wine-cuoi.txt`).
Lần mở sau, `tom-tat.txt` ghi "Người chơi vuốt tắt AGVN khỏi danh sách app gần đây", và app chỉ hỏi khi các dòng đó tự
nói lên một lỗi (hộp "Assertion failed!" của driver Vulkan, hộp DirectX 11 của game Unreal). Ngày 09/10/2026, Support
Pregnancy School (Unreal, Mali-G615, Proton 10) hiện hộp `vkCreateShaderModule`, người chơi vuốt tắt AGVN, và trước
bản sửa không có cách sửa nào được đưa ra (`AgvnDoctor.afterKill`). Muốn thoát game thì bấm "✕ Thoát" trên
thanh ⌨ ✎ 👁 ⛶ của game PC, hoặc "Thoát" trong menu bên trái (game PC và "Chạy nhẹ"); app hỏi lại "Thoát game?".

"Game chậm" là game chạy đều dưới mức của nó suốt 1 phút. Màn hình đứng yên (visual novel chờ bấm) và mức "Giới hạn
FPS" người chơi tự đặt không tính.

- **Game Windows:** dưới 20 FPS.
- **RPG Maker XP/VX/VX Ace:** dưới 3/4 tốc độ của game, tức dưới 30 với XP, dưới 45 với VX. FPS lấy từ
  `agvn_fps.rb`, một script nhỏ mkxp-z nạp trước game. HUD giờ cũng hiện FPS của game RPG Maker.
- **Game HTML:** dưới 45 FPS.
- **Godot:** dưới 20 FPS (từ 29/12/2026; trước đó app không đếm được khung hình của Godot).
- **Ren'Py:** chỉ vẽ khi có gì chuyển động, nên app chỉ đo FPS lúc đó (`Motion` trong `agvn_mobile.py`, 29/12/2026; phim
  không tính). Dưới 20 FPS mỗi khi hình chuyển động, trong ít nhất nửa phút, là chậm. Không đo được thì chỉ tính khi một
  nhân CPU bận suốt.
- **Mọi game "Chạy nhẹ":** gần như đứng hình (dưới 5 FPS) suốt một phút mà một nhân CPU vẫn bận suốt cũng là chậm.

Cách sửa nào không đổi được gì thì không hiện. Ví dụ:
- không có nút đổi driver khi máy chỉ có một driver dùng được;
- không có nút hạ Đồ họa xuống mức game đã từ chối;
- không có nút "Chạy bằng Windows" cho bản game không có `.exe`;
- game "Chạy nhẹ" không có các nút chỉnh Wine.

### Để app thử từng cách và đo

Thanh "Game đang chạy chậm" của game Windows có thêm nút "Để app thử từng cách và đo" (`AgvnTune`, `AgvnTuneRules`).
Không bấm thì không có gì đổi; game không chậm thì không thấy nút này. Bấm thì:

1. App đổi **một** thứ rồi mời mở lại game. Thứ tự: chế độ Gmem, DXVK arm64ec, giả lập CPU nhanh hơn, sau cùng mới hạ
   Đồ họa một mức. Chỉ những cách hợp với chỗ đang nghẽn (GPU hay CPU), và chưa đo lần nào với game này.
2. Lần chơi sau, từ giây thứ 90, app đọc FPS mỗi 5 giây tới khi đủ 3 phút liền, rồi lấy phút chậm nhất so với phút chậm
   trước khi đổi. Màn hình đứng yên, lúc máy nóng, lúc app đang hạ FPS vì nóng không tính. App không biết người chơi có
   trở lại đúng chỗ đã chậm hay không, nên thanh dặn trước điều đó.
3. Nhanh hơn ít nhất 15% và ít nhất 2 FPS thì giữ. Không thì cấu hình về như cũ. Thanh nói cả hai số FPS, và mời thử cách
   kế tiếp nếu còn cách mà game còn chậm.
4. Game gặp lỗi khi đang thử, hoặc ba lần chơi liền đều quá ngắn để đo (kể cả lần app bị vuốt tắt hay bị máy tắt): cấu
   hình về như cũ.

Cách đã giữ thì trả lại được ngay trên thanh, sau này là dòng đầu trong "Tự sửa lỗi" của game. Cài đặt nào người chơi tự
đổi sau đó thì để yên. Đang có một cách khác được thử cho lỗi người chơi báo thì không có nút này. Nhật ký ghi "Tự chỉnh khi
chậm: …" cho từng bước. Hai mức 15% và 2 FPS là ước lượng, chưa đo trên máy nào.

## Mức bận của GPU

App đọc mọi file mà kernel các dòng GPU ghi mức bận, giống HUD của Winlator:
- Adreno (`kgsl`);
- Mali (`utilization`, `gpuinfo`);
- MediaTek (`ged`, `mtk_mali`);
- PowerVR, Exynos;
- mọi nút `devfreq` có tên giống GPU.

Máy nào giấu hết các file này thì app dựa vào CPU: CPU không bận mà game vẫn chậm thì nhiều khả năng do GPU, và app
nói đúng như vậy. Trừ game tự giữ nhịp (`AgvnSlowWatch.ownPace`): ít nhất 9 trong 12 lần đo ở cùng một mức 10, 12, 15
hoặc 20 FPS (lệch không quá 0,5) và luồng bận nhất dưới 50% một nhân. Máy làm không kịp thì FPS lên xuống, không đứng
yên một mức. Ngày 17/12/2026, một game tự giữ 19,97 FPS, luồng bận nhất 17% một nhân, bị báo "Game đang chạy chậm".

## Người chơi báo lỗi (thử lần lượt, giữ cách hết lỗi)

App tự thấy các lỗi để lại dấu vết: crash, game tắt ngay, màn hình đen lúc mở, game chậm, hết RAM, phim không
chạy, Unity tự bắt crash. Còn hình chập chờn, đốm đen, chữ lỗi hay mất tiếng thì không để lại gì trong nhật ký, và
app không nhìn ra chắc chắn từ hình. Với những lỗi đó, người chơi nói app biết game đang bị gì, rồi app tự chữa:

1. Chọn "Tự sửa lỗi" trong menu ⋮ của game ở thư viện hoặc ở trang của game, hay bấm "🩺 Tự sửa" trên thanh trong
   game. App hỏi "Game đang bị gì?" (các lỗi `report-*` trong `game-problems.json`).
2. App nói lỗi đó thường do đâu và liệt kê các cách nó sẽ thử, theo thứ tự (chỉ những cách đổi được gì đó cho game
   này). Bấm "Thử cách 1": app đổi cấu hình của riêng game đó rồi mở lại game.
3. Sau khi game hiện hình và chạy được 45 giây (thời gian người chơi rời app không tính), thanh trên game hỏi "Còn lỗi
   … không?" (`AgvnRepairAsk`). Game "Chạy nhẹ" thì người chơi trả lời ở thư viện: bấm lại "Tự sửa lỗi".
   - **Hết lỗi rồi:** app giữ cách đó, và cấu hình này thành cấu hình đã chạy được của game.
   - **Vẫn còn lỗi:** app trả mọi cấu hình về như trước khi thử cách đầu tiên, rồi đặt cách tiếp theo và hỏi "Mở lại
     game ngay". Hết cách: cấu hình về như cũ, app mời "Gửi nhật ký".
   - **Hỏi lần sau:** lần mở game sau app hỏi lại.
   - **Thoát game mà chưa trả lời** (từ 29/12/2026, `AgvnRepairAsk.leave`): về thư viện app hỏi đúng câu đó, một lần cho
     mỗi cách. Bấm "Để sau" thì lần mở game sau thanh hỏi lại. Trước đó thư viện không hỏi gì, mà game còn hỏng thì người
     chơi có thể không mở lại nữa. Lần chơi đó để lại lỗi app nhận ra được thì app hỏi về lỗi đó, chưa hỏi câu này.
   - **Game đang không vẽ gì thì chưa hỏi (bản 0.1.50):** tới lúc hỏi mà 5 giây qua game không vẽ khung nào, có thể game
     đang tải. App chờ game vẽ lại rồi mới hỏi. Game đứng yên 3 phút liền thì app hỏi luôn (`AgvnRepairAsk.waitsForFrames`;
     thời gian app dừng game không tính). `su-kien.txt` ghi một dòng "Tự sửa lỗi: game không vẽ khung nào từ … giây (có
     thể đang tải)…". Nhật ký Immoral Bathhouse (Unity, Adreno 725, 17/10/2026): game vẽ logo, rồi không vẽ gì 2–2,5 phút
     trong lúc tải cảnh đầu. App hỏi ở giây 45, người chơi bấm "Vẫn còn lỗi" cho 4 cách liền, và mỗi lần mở lại cắt ngang
     lúc game đang tải.

**Cách từng giúp trên máy này đứng trước** (từ 29/12/2026, `AgvnFixMemory`). Lỗi của driver thường gặp ở nhiều game, mà
mỗi game lại phải thử lại từ đầu những cách không giúp gì trên máy đó. App nhớ, cho từng loại lỗi, cách gần nhất đã giúp
trên máy: người chơi bấm "Hết lỗi rồi", lần app tự thử mà game chạy được, hay một nút ở hộp hỏi rồi lần chơi sau chạy tốt.
Game khác gặp cùng lỗi thì cách đó lên đầu, chỉ sau "Mở lại game" suông. Chỉ đổi thứ tự, không tự đặt gì lên game. Chỉ nhớ
những cách phụ thuộc máy (driver, bản DXVK, cách vẽ, đường tiếng: `OF_THE_PHONE`), không nhớ cách theo game hay cách làm game
chậm hẳn. Không giúp được game sau thì app quên. File `files/agvn/doctor/phone.properties`, không gửi đi đâu.

App chỉ hỏi về một cách khi game đã chạy lại với cách đó (bản 0.1.27; `AgvnRepair.ran`: giờ đặt cách, `report.at`, so
với lần mở game gần nhất, `lastRunAt` của lối tắt). Trước đó, bấm lại "Tự sửa lỗi" hay "🩺 Tự sửa" thì hộp nói "game
chưa chạy lại với cách này" và chỉ có "Mở lại game ngay" (trong game) hoặc "Chơi thử với cách này" (ở thư viện), cùng
"Chọn lỗi khác". Nhật ký Isekai NTR Inn (07/10/2026) cho thấy vì sao: người chơi bấm "Vẫn còn lỗi" cho "Về cấu hình gốc"
11 giây sau khi app đặt cách đó, lúc game vẫn chạy với cấu hình cũ, nên app bỏ một cách chưa ai thử và báo "đã thử hết".

Game cũng phải chạy với đúng cách đang thử (bản 0.1.34). Nhật ký Support Pregnancy School trên Galaxy M34 (09/10/2026,
bản 0.1.32) cho thấy cách sửa có thể mất trước khi game mở: app đang thử "Dùng WineD3D" mà game chạy DXVK, đúng cấu
hình trước lần thử. Thư viện và trang game (bấm ảnh game) giữ cài đặt game đọc lúc chúng hiện, và mỗi lần lưu thì ghi
lại cả bản đó: cách sửa đặt sau đó (trong game, của "Tự sửa lỗi" hay hộp hỏi sau khi chơi, hay dấu hết RAM của game bị
vuốt tắt) bị ghi đè khi bấm tim, chỉnh "Cấu hình", hay bấm "Chơi" ở thư viện. Hai việc đã sửa:
- Thư viện và trang game đọc lại file cài đặt của game trước khi làm gì với game (`AgvnShortcutReload`).
- Lúc game mở, app xem cách đang thử có trong cấu hình game không (`AgvnRepairCheck`; các cách đổi một công tắc:
  WineD3D, về DXVK, DXVK khác, driver khác). Không có (người chơi tự đổi trong "Cấu hình", hay bị ghi đè) thì app không
  hỏi về cách đó và không tính là đã thử. `su-kien.txt` có "Tự sửa lỗi: game chạy không có …", và thanh "Chưa thử được:
  …" mời thử cách còn lại đầu tiên (thường chính là cách đó). Ở thư viện, bấm "Tự sửa lỗi" thì app báo như vậy rồi
  hiện lại danh sách cách còn lại.
- Từ 29/12/2026 app cũng xem game chạy bằng gì (`AgvnRepairCheck.onEngine`). Mỗi cách "Chạy nhẹ" chỉ tính là có bật khi
  game chạy đúng engine của cách đó (RPG Maker XP/VX, RPG Maker 2000/2003, Ren'Py, Godot, trang web); "Chạy bằng bản
  Windows" và mọi cách đổi cài đặt của Wine chỉ khi game chạy Windows. Trước đó mọi cách này đều được trả lời là có bật,
  nên người chơi đổi "Cách chạy" giữa lúc thử vẫn bị hỏi "Còn lỗi không?" về một engine mà game không chạy.

Cách đang thử mà game tự tắt (hay crash) trước một phút thì app không chờ hỏi nữa (bản 0.1.45, `AgvnRepairEnd`). Thanh
chỉ hỏi sau 45 giây chơi, nên trước đây một cách làm game tắt sớm hơn thì không bao giờ được hỏi và cứ ở lại trên game:
Av Director Life (15/10/2026) giữ "Đổi DXVK sang bản 2.3.1" và tắt ở mọi lần mở (xem "Texture nén BCn với DXVK 2.x").
Giờ, khi game có bật cách đó và tự tắt trong 60 giây đầu, app làm như khi người chơi bấm "Vẫn còn lỗi": tính là cách đó
không giúp, trả cấu hình về như trước khi sửa. Về thư viện, app mở lại lỗi người chơi đã báo, nói cách nào vừa làm game
tự tắt sau bao nhiêu giây, và có nút thử cách tiếp theo. Người chơi tự thoát game thì app vẫn hỏi như trước. Thanh màn
hình đen chuyển game sang Proton 9 ("Chạy bằng Wine cũ") lúc đang thử một cách cũng trả cách đó về trước khi chuyển.
Phiên mà app có lúc dừng game (người chơi rời app, hay bấm ⏸) thì không tính theo cách này (bản 0.1.46,
`AgvnSessionTrack.stopped`): ở bản 0.1.45, Rj01608199 chết mỗi lần người chơi quay lại app (xem "Game chết khi quay lại
app"), và hai cách bị tính là không giúp sau "42 giây", trong đó 28 giây game đang bị dừng.

Chỉ game được báo lỗi bị đổi, và chỉ sau khi người chơi báo. Cách không giúp được không ở lại trên game, nên game không
phải trả giá (chậm hơn, nóng hơn) cho một cách sửa vô ích. App ghi mọi bước vào `su-kien.txt` của phiên chơi ("Tự sửa
lỗi: người chơi báo …, thử: …"). Trạng thái nằm cùng file của "Tự sửa lỗi" (`files/agvn/doctor/`, các khóa
`report.*`): lỗi đang sửa, cách đang thử, các cách đã thử và cấu hình trước khi thử (`AgvnRepair`).

| Người chơi chọn | App thử, theo thứ tự |
|---|---|
| Hình chập chờn, nhấp nháy | Tắt DXVK async; bật Đồng bộ khung hình; Godot: Chạy nhẹ, cách vẽ khác; Turnip vẽ cả khung hình trong bộ nhớ (sysmem); tắt LRZ của Turnip; đổi DXVK; đổi driver; về cấu hình gốc |
| Hình có đốm đen, mảng đen, sọc hoặc sai màu | Godot: Chạy nhẹ, cách vẽ khác; tắt LRZ của Turnip; tắt nén hình UBWC; sysmem; giải nén mọi texture BCn (GPU không phải Turnip); bật Đồng bộ khung hình; đổi DXVK; đổi driver; để game Unity tự chọn chất lượng; WineD3D; về cấu hình gốc |
| Màn hình đen dù game vẫn chạy | Đồng bộ khung hình; Godot: Chạy nhẹ, cách vẽ khác; sysmem; nâng Đồ họa; đổi DXVK; đổi driver; WineD3D; chạy không có mod; về cấu hình gốc |
| Game chậm, giật, lag | Godot: Chạy nhẹ; hạ Đồ họa; DXVK chạy thẳng trên chip ARM; chế độ Gmem; để Turnip tự chọn; giả lập CPU nhanh hơn; báo cho game bộ nhớ hình nhỏ hơn (4096 MB máy mạnh, 2048 MB máy khác; game Unreal, Unity và game chưa rõ engine, không cho game DirectX 8, 9: `AgvnVramTold`); bỏ bớt khung hình (RPG Maker); mở cài đặt Tiết kiệm pin |
| Game đứng hình, treo | Giả lập CPU ổn định hơn; chạy không có mod; giả lập CPU giữ đúng thứ tự bộ nhớ; tắt Esync; game Unity: vẽ bằng một luồng; Godot: Chạy nhẹ; tắt DXVK async; Godot: cách vẽ khác; đổi DXVK; đổi driver; về cấu hình gốc |
| Game tự tắt, văng ra | Giả lập CPU ổn định hơn; để game Unity tự chọn chất lượng; chạy không có mod; game Unity: vẽ bằng một luồng; Godot: Chạy nhẹ, cách vẽ khác; đổi DXVK; đổi driver; dùng bộ nhớ dễ tính hơn; về cấu hình gốc |
| Không có tiếng, tiếng rè hoặc lắp | Game có tệp `.mid`: bật bộ phát MIDI của app, rồi Proton 10 ở cuối (`nhac-midi.md`); đổi giữa PulseAudio và ALSA; game ở Proton 10, 11: phát thẳng ra Android; KiriKiri: vẽ phim trong khung hình; về cấu hình gốc |
| Chữ lỗi, ô vuông, ký tự lạ | Chạy game bằng tiếng Nhật; bằng tiếng Trung; cho game thấy phông có sẵn trong app và quy tắc làm mịn chữ (`AgvnFontConfig`, chỉ khi bấm vì chữ có thể đổi nét); game ở Proton 10 (bản 9 không nhận ngôn ngữ nào): Proton 11 thay cho hai cách đó; về cấu hình gốc |
| Hình mờ, vỡ hoặc quá nhỏ | Nâng Đồ họa; Godot: Chạy nhẹ; để game Unity tự chọn chất lượng |
| Hoạt ảnh, video hoặc hiệu ứng không chạy (bản 0.1.28) | Godot: Chạy nhẹ, cách vẽ khác; KiriKiri: vẽ phim trong khung hình; tắt DXVK async; nâng Đồ họa; để game Unity tự chọn chất lượng; đổi DXVK; đổi driver; WineD3D; về cấu hình gốc |
| Chạm, bấm không ăn (bản 0.1.31) | Gửi cú chạm như chuột thật, hoặc như trước với game đang bật cách đó; chạy bằng bản Windows (game Chạy nhẹ); về cấu hình gốc |
| Lỗi khác | Dùng lại cấu hình đã chạy được; về cấu hình gốc; giả lập CPU ổn định hơn; Godot: Chạy nhẹ, cách vẽ khác; đổi DXVK; đổi driver; chạy không có mod |

Mọi lỗi đều kết thúc bằng "Gửi nhật ký". Game "Chạy nhẹ" có thêm "Chạy bằng bản Windows" khi thư mục có file `.exe`.
Không có "Wine cũ (Proton 9)" trong danh sách: chuyển game sang Wine khác thì không trả về như cũ được, nên cách này
chỉ có ở hộp hỏi tự động (crash, game tắt ngay).

Các cách sửa mới (`AgvnRepairFixes`), mỗi cách đổi một cấu hình của riêng game:

- **Turnip: sysmem, tắt LRZ, tắt UBWC** (`TU_DEBUG`, cờ cũ của game giữ nguyên). Đây là các nguyên nhân hay gặp của
  hình chập chờn, đốm đen, sai màu trên Adreno. Chỉ có khi game chạy driver Turnip.
  - **Adreno 710, 720, 722** (Snapdragon 6 Gen 1, 7s Gen 2, 7 Gen 3, 7 Gen 4; sau bản 0.1.148, chưa thử máy): báo đốm đen,
    sọc thì sysmem được thử **đầu tiên** (`AgvnTurnipTiles`). Trên đúng các chip này Turnip có lỗi để lại ô hình cũ khi
    vẽ từng ô trong bộ nhớ GPU; Mesa sửa trong tháng 12/2026 (commit `65dba12a`), Turnip 26.2.0 của app cũ hơn. Không
    bật sẵn, vì cách này có thể làm game chậm hơn và chưa ca nào của khách được chứng minh là do lỗi đó. Game mà người
    chơi tự chọn Gmem hay Autotuner ở "Chế độ dựng hình" thì giữ thứ tự thường. Khi Turnip của app đã có bản sửa thì bỏ
    lớp này.
  - **Adreno 725, 730** (`turnip-noearly`, từ 29/12/2026, chưa thử máy): bước "early preamble" của Turnip làm hình sai và
    có thể treo GPU trên hai chip này (Mesa issue 15568). `IR3_SHADER_DEBUG=noearlypreamble` bỏ bước đó, gần như không
    chậm hơn, nên đứng **đầu tiên** cho đốm đen, sọc và cho "Driver đồ họa bị lỗi khi chạy game", sớm cho hình chập chờn.
  - **Adreno 725, 730, 750** (`turnip-flush`, chưa thử máy): hình vỡ thoáng qua từng khung chỉ hết với `TU_DEBUG=flushall`
    (Mesa issue 15792), nhưng game đang 60 FPS còn 15–18. Nên gần cuối danh sách, và nút nói rõ game chậm đi nhiều. App
    không bao giờ tự bật cách này. Chip khác không thấy hai cách trên.
  - **Adreno 740** (Snapdragon 8 Gen 2; `turnip-ubwchint`, chưa thử máy): thanh giờ, pin hay thanh nút của máy nháy khi
    game chạy, vì Turnip và driver của máy đặt khác nhau một bit của GPU (`TP_UBWC_FLAG_HINT`). Riêng chip này có thêm
    mục "Thanh giờ, pin hoặc thanh nút của máy nhấp nháy khi chơi" trong "Game đang bị gì?"; cách 1 đặt
    `FD_DEV_FEATURES=enable_tp_ubwc_flag_hint=1`, chỉ với Turnip kèm app (Turnip không biết tên đó sẽ tắt game). App
    không tự bật: không có gì cho biết máy nào cần, và bật nhầm thì hình có thể lỗi. Chưa khách nào báo.
  - Thử máy (Adreno 710 thật): game có sọc hay ô vỡ, "Tự sửa lỗi" → "Hình có đốm đen, mảng đen, sọc hoặc sai màu": cách 1
    là "Vẽ cả khung hình một lần". So hình và FPS trước và sau; "Vẫn còn lỗi" trả lại như cũ.
- **"Thử driver bằng ảnh mẫu"** (`AgvnDriverTestDialog`, chưa thử máy): nút trong "Tự sửa lỗi" ở thư viện, cho ba lỗi hình
  (chập chờn, đốm hay sọc, đen màn) của game Windows dùng DXVK. Driver của game vẽ một ảnh 2048×2048 biết trước từng điểm:
  vẽ liền, vẽ hai lượt, rồi 12 lần trong lúc một việc gấp hơn liên tục ngắt GPU. Lỗi của Turnip trên Adreno 710, 720, 722
  chỉ ra khi GPU bị ngắt (Mesa `65dba12a`). Chạy trong tiến trình `:driver`, nên driver treo hay văng thì app vẫn còn. App chỉ
  nói kết quả, không tự đổi driver; `thiet-bi.txt` có dòng `Driver vẽ ảnh mẫu`. Vẽ đúng chưa phải là driver không có lỗi:
  game dùng nhiều lệnh hơn ảnh mẫu. Không ảnh nào bị ngắt thật thì app nói chưa thử được. Thử phần vẽ trên PC: `scripts/agvn/drivertest/run-test.sh`.
- **"Thử driver đồ họa …"** (`driver-part`, `AgvnDriverFix`, chưa thử máy, còn ẩn vì chưa gói nào được đăng): một driver phải
  tải, cho lỗi nào có cách "Đổi driver đồ họa" (`driver-other`). Đang ở driver tải thêm thì `driver-other` đứng đầu và là đường
  về; đã thử mà vẫn lỗi thì tới các cách khác. Turnip tải thêm mang theo được OpenGL freedreno của riêng nó (`AgvnGlPair`). Gói, chip và cách bật: "Driver đồ họa tải thêm" trong [`hieu-nang-moi-may.md`](./hieu-nang-moi-may.md).
- **Tắt DXVK async** (`async=0`): DXVK dựng xong pipeline rồi mới vẽ, nên không có vật thể nhấp nháy hay hiện thiếu.
  Lúc đầu game có thể giật hơn. Chỉ có khi async đang bật.
- **Giải nén mọi texture BCn** (`bcnEmulation=full`): cho driver không đọc được texture nén (không phải Turnip).
- **Để game Unity tự chọn chất lượng** (`agvnUnityOwnQuality=1`): ở Đồ họa Thấp và Siêu nhẹ, app ép Unity mở game ở
  mức chất lượng thấp nhất (`AgvnUnityQuality`); cách này bỏ việc đó cho riêng game, Đồ họa vẫn giữ màn hình và FPS
  của mức đã chọn. Hộp hỏi "Game bị lỗi và đứng hình" (Unity tự bắt crash) cũng đề nghị cách này đầu tiên.
- **Cho game Unity vẽ hình bằng một luồng** (`unity-gfx-direct`, tham số `-force-gfx-direct`, sau bản 0.1.148, chưa thử
  máy): Unity vẽ ngay trong luồng chính, không còn luồng vẽ riêng để crash hay để hai luồng chờ nhau. Game nặng chạy
  chậm hơn, nên app không đặt sẵn khi thêm game: chỉ mời khi game Unity crash, tắt ngay, khoá chết, đứng hình (hộp hỏi
  tự động), hay khi người chơi báo "Game đứng hình, treo", "Game tự tắt, văng ra". Không giúp được thì tham số được bỏ.
- **Dùng giả lập CPU bản mới hơn** (`fex-new`, `AgvnFexNew`, sau bản 0.1.148, **chưa bật**): FEX 2611 thay FEX 2601 cho
  riêng game đó. Có ở các lỗi crash (cả khi Unity hay Unreal tự bắt lỗi), tắt ngay, khoá chết, đứng hình, "Giả lập
  32-bit không chạy được mã của game", và khi người chơi báo "Game đứng hình, treo", "Game tự tắt, văng ra"; luôn đứng
  sau giả lập CPU ổn định hơn và WOWBox64, hai cách không phải tải gì. Không có ở lỗi "Game không mở được thư viện DLL
  của nó" của RPG Maker VX Ace: lỗi đó có ở mọi bản FEX. Gói, cách bật và những gì phải đo: "FEX 2611" trong
  [`thanh-phan-tai-khi-can.md`](./thanh-phan-tai-khi-can.md).
- **Đổi cách phát tiếng:** PulseAudio ↔ ALSA.
- **Phát tiếng thẳng ra Android** (`audio-direct`, `AgvnDirectAudio`, sau bản 0.1.148, **chưa thử máy**): dùng
  `winedirectaudio.drv` có sẵn trong gói Proton 10 (bản 9) và Proton 11 (bản 18), không tải gì. Wine đưa tiếng thẳng cho AAudio
  ngay trong tiến trình của game, không qua PulseAudio hay ALSA của app. Có thể bớt trễ và bớt rè trên máy yếu, chưa có số đo;
  phần trễ của tai nghe Bluetooth thì vẫn còn. Game ở Proton 9 không có cách này, và game quay về Proton 9 thì tự dùng lại
  PulseAudio. Không phải lựa chọn trong "Cấu hình" cho tới khi đo xong (lượt 7 của `phieu-thu-may.md`).
- **Luật theo loại game, học từ danh sách công khai của người chơi Linux** (`AgvnEngineRules`, sau bản 0.1.148, **chưa thử máy**).
  Đọc ngày 29/12/2026: umu-protonfixes (BSD-2, chừng 370 tệp, mỗi tệp cho một game) và script của Proton. Chỉ lấy cách lặp lại ở
  nhiều game và app chưa có; không chép mã, không lấy bản sửa riêng của game nào. Cả ba chỉ là nút bấm, app không tự bật:
  - **Dùng bộ nhớ dễ tính hơn** (`heap-safe`: `WINE_HEAP_DELAY_FREE=1`, `WINE_HEAP_ZERO_MEMORY=1`; Proton đặt cho 8 và 3 game):
    game văng bất chợt vì đọc bộ nhớ đã trả hay chưa ghi. Có ở crash, crash của Unity, tắt ngay, "Game tự tắt, văng ra". `ntdll.dll`
    của Proton 9, 10, 11 trong app đều có hai biến này (đọc chuỗi trong tệp).
  - **Unreal vẽ bằng DirectX 11** (`ue-dx11`: `-dx11`): khi game đã nạp DirectX 12 rồi tắt sớm, trước khi thử VKD3D. Danh sách không có
    luật này; đây là tham số của chính Unreal, thêm vì UE5 tự chọn DirectX 12 khi thấy nó.
  - **Phim KiriKiri vẽ trong khung hình của game** (`kirikiri-movie`: `-vomstyle=layer`): có khi tắt lúc mở phim, "Không có tiếng…" và
    "Hoạt ảnh, video…". Script của một số game KiriKiri Z đọc tham số này (đã đọc thấy trong một game thật); game khác bỏ qua.
  - Đã có sẵn từ trước nên không thêm: `d3dcompiler_47`, `xactengine`/`xaudio`, bộ DirectMusic, ngôn ngữ, mod qua `winhttp.dll`, đổi
    file chạy. Giới hạn số nhân CPU (Proton đặt cho 18 game) đã có ở "Cấu hình", chưa thành cách sửa. `hidewineexports` chỉ Proton 11 đọc.
- **Tiếng Nhật, tiếng Trung** (`LC_ALL` = `ja_JP.UTF-8`, `zh_CN.UTF-8`).
- **Game Godot** (bản 0.1.28, sau nhật ký Train45 ngày 07/10/2026: game Godot 4.5 chạy qua Wine, khựng 1–10 giây,
  người chơi báo cảnh có hoạt ảnh bị đứng):
  - **Chạy nhẹ** (`godot-light`): game người chơi đã chuyển sang "Chạy bằng Windows" được chạy lại bằng Godot cho
    Android, khi Godot 4.7 đọc được cả gói game (`AgvnGodotLight.fit`). Không qua Wine và giả lập CPU nên mượt hơn
    nhiều. Có cả ở hộp hỏi tự động khi game chậm và khi game Godot không chạy được qua Wine. Từ bản 0.1.28, engine
    của app đọc được cả game Godot 4.3 và 4.4 (bản vá 0003, 0004; xem `engine-rieng.md`).
  - **Cách vẽ khi Chạy nhẹ** (`godot-light-renderer`): đổi sang cách còn lại của Godot cho Android, OpenGL
    (Compatibility) hoặc Vulkan (Mobile). App đọc cách game tự chọn cho điện thoại trong `project.binary`
    (`rendering/renderer/rendering_method.mobile`); game không ghi gì là Vulkan. Cách đã chọn nằm ở
    `agvnGodotRenderer` và được trả về như cũ nếu không giúp được.
  - **Cách vẽ khi chạy qua Wine:** Vulkan (`godot-renderer`, GLES2 với Godot 3) và Direct3D 11 qua ANGLE
    (`godot-angle`, từ Godot 4.4). Lỗi người chơi báo giờ mang theo bản Godot của game (`AgvnGodotGame.params`),
    nên app chọn đúng cách cho Godot 3 hay 4.
- **Chạy không có mod** (`mods-off`, bản 0.1.29): game có bộ nạp mod (thư mục `BepInEx`, `MelonLoader` hay `ue4ss` và
  file DLL của bộ nạp cạnh exe: `winhttp.dll`, `version.dll`...) chạy với bản DLL của chính Wine
  (`WINEDLLOVERRIDES=winhttp=b`, `AgvnMods`). Bộ nạp không chạy nên mọi mod cũng không chạy; file của game giữ nguyên.
  Có ở "Game đứng hình, treo", "Game tự tắt", "Màn hình đen", "Lỗi khác" và ở hộp hỏi tự động khi game crash hay tắt
  ngay. Không giúp được thì cấu hình về như cũ (mod chạy lại). Giúp được thì người chơi biết lỗi do mod: game chạy như
  bản gốc, không có mod. "Về cấu hình gốc" bật lại mod.
- **Gửi cú chạm như chuột thật** (`raw-mouse`, bản 0.1.31): bật hoặc tắt cách gửi cú chạm của mục "Chạm như chuột thật"
  bên dưới cho riêng game (`agvnRawMouse` = `1` hay `0`). Không giúp được thì cấu hình về như cũ.

## Chạm như chuột thật (game Windows)

Từ bản 0.1.31 (`AgvnRawMouse`). Phiếu ngày 08/10/2026: Open At Nine (Unity 2020.3.25f1 Mono) vào màn tiêu đề, hình và
tiếng đúng, nhưng chạm nút menu không có gì xảy ra; chỉ phần đọc chuột kiểu cũ của Unity (`Input.GetMouseButton`) nhận
cú chạm.

- **Vì sao:** game dùng Input System của Unity cho menu (`InputSystemUIInputModule`). Trên Windows, Input System chỉ
  đọc chuột từ raw input (`WM_INPUT`). Wine tạo `WM_INPUT` từ `SendInput`, nhưng không tạo từ sự kiện chuột của X
  server, vì X server của app không có XInput2 (nhật ký Wine: `x11drv_xinput2_init XInput 2.0 not available`). Cú chạm
  trước đây chỉ đi qua X server, nên game kiểu này không nhận được.
- **Cách sửa:** với game đó, cú chạm (dời chuột, nhấn và nhả nút, lăn chuột) đi qua `agvn-winhandler.exe`. Đây là
  `winhandler.exe` của Winlator, dựng lại từ `app/src/main/cpp/winlator/winhandler.c` (script
  `scripts/agvn/winhandler/build-winhandler.sh`), có thêm lệnh `RC_AGVN_POINTER`: một lần `SendInput` dời chuột tới
  đúng điểm ảnh rồi nhấn hoặc nhả nút ở đó. Nhờ vậy vị trí cú bấm luôn đúng, và game nhận cả `WM_LBUTTONDOWN` lẫn
  `WM_INPUT` như với chuột thật. X server vẫn biết con trỏ ở đâu (để vẽ con trỏ), nhưng không gửi sự kiện cho Wine nữa.
  Vì thế Wine không nhận thêm một lần dời chuột thứ hai, đến muộn. Từ bản 0.1.37, chương trình này đọc dòng lệnh bằng
  Unicode (xem "Thư mục game có dấu"). Bản dựng bằng mingw-w64 GCC 13 của Ubuntu 24.04 (gói
  `gcc-mingw-w64-x86-64-win32`) cho đúng một file, SHA-256
  `a513695104c1c4901ee104ebf147098f6eb6fa477c0e6bd92c66445eb301a9d1` (bản 0.1.31–0.1.36:
  `b6a5dd20a0c229973383b720d6c908a34d2051eb8627ba9b05c51afa5be4a4e8`).
- **Game nào:** game Unity có Input System, tức có `Unity.InputSystem.dll` trong `<tên game>_Data/Managed` (Mono), hoặc
  có chữ `Unity.InputSystem` trong `il2cpp_data/Metadata/global-metadata.dat` (IL2CPP) (`AgvnUnityInput`). Game khác
  bật được ở "Tự sửa lỗi" → "Chạm, bấm không ăn". Ở đó, game đang bật cũng tắt được.
- **Không đổi gì cho các game khác:** chỉ game bật cách này mới chạy qua `agvn-winhandler.exe` (app chép file vào
  `C:\windows` của container khi mở game). Các game khác vẫn dùng `winhandler.exe` của Winlator và sự kiện của X server
  như trước. Chế độ chuột tương đối của Winlator vẫn như cũ. (Từ bản 0.1.71 mọi game mở bằng `agvn-winhandler.exe`, xem
  "Kéo ngón tay xoay camera, và bàn phím cho ô nhập chữ".)
- **Nhật ký:** `su-kien.txt` có dòng `Chạm gửi như chuột thật, có raw input (qua agvn-winhandler.exe): …` và lý do.
- **Đã đo với Proton 9:** Wine tạo `WM_INPUT` từ `SendInput` theo cách của Windows. Nhật ký ngày 07/11/2026 (POCO F8 Pro,
  bản 0.1.85, Unity 2021.3.14f1): Input System nhận được cú chạm qua raw input. Proton 10 chưa đo.
- **Kéo ngón tay mà game tưởng đã nhả (Unity từ 6000.0.58f2 chạy Proton 9; sửa sau bản 0.1.148, chưa thử máy):** Unity
  từ bản đó lấy chuột qua tin nhắn con trỏ của Windows (`EnableMouseInPointer`) và đọc nút đang giữ trong từng tin.
  Proton 9 gửi tin dời chuột (`WM_POINTERUPDATE`) không kèm nút nào, nên thanh trượt dừng và lá bài rơi về chỗ cũ ngay
  lần dời đầu tiên, dù cú chạm đi bằng raw input hay sự kiện X. Nhật ký ngày 26/11/2026 (POCO F8 Pro, bản 0.1.102,
  Unity 6000.3.11f1): 155 trong 158 lần dời của chín cú kéo bị báo là đã nhả. Vị trí vẫn theo ngón: 23 lần dời tới trễ
  hơn con trỏ, nhiều nhất 72 điểm ảnh. Unity cũ hơn không dùng tin nhắn này.
  - Wine đã sửa ở commit `b94237cd3486`; Proton 10 và 11 có sẵn. `AgvnWinePointer` làm đúng như vậy với `win32u.so` của
    Proton 9 lúc mở game: thay 25 lệnh trong hàm gửi tin con trỏ, và chỉ khi tệp đúng là bản app mang theo (so
    SHA-256). Chạy bằng trình giả lập ARM64, tin gửi ra giống hệt Proton 10 với mọi kiểu nhấn, dời, nhả và mọi nút.
    Game không xin tin nhắn con trỏ thì không chạy tới các lệnh đó.
  - `su-kien.txt` ghi một lần `Wine Proton 9: đã sửa chỗ báo nút chuột (win32u.so)…`. Muốn một game chạy với Proton 9 như
    cũ thì đặt biến môi trường `AGVN_WINE_POINTER=0` cho game.

## Thư mục game có dấu (game Windows)

Từ bản 0.1.37 (`AgvnStarter`). Ngày 10/10/2026, game "GAMEHUB" (Lifeguard Holic, Unity) trên Xiaomi 23090RA98G hiện hộp
"File not found." ngay khi mở, trong khi GameHub mở được game.

- **Vì sao:** `winhandler.exe` của Winlator, chương trình mở game, đọc dòng lệnh theo bảng mã Windows (`__getmainargs`,
  `ShellExecuteExA`). Với game không đặt ngôn ngữ riêng, bảng mã là 1252, nên các chữ như "ệ", "ư", "đ" trong đường dẫn
  bị mất và Wine không tìm thấy file. Bản `agvn-winhandler.exe` của bản 0.1.31–0.1.36 cũng vậy, vì dựng từ cùng mã.
- **Cách sửa:** `agvn-winhandler.exe` đọc dòng lệnh bằng Unicode (`CommandLineToArgvW`, `ShellExecuteExW`). Game có chữ
  ngoài ASCII trong đường dẫn file chạy hay trong tham số chạy thì mở bằng chương trình này, giống game Unity có Input
  System. Cú chạm vẫn đi qua X server như trước; chỉ game cần raw input mới gửi cú chạm qua `SendInput`. Game có đường
  dẫn không dấu không đổi gì, vẫn mở bằng `winhandler.exe` của Winlator. (Từ bản 0.1.71 mọi game mở bằng
  `agvn-winhandler.exe`.)
- **Phần Wine trên máy:** Proton 9 và Proton 10 của app dựng cho Android, luôn đặt tên file theo UTF-8 như Android:
  `ntdll.so` của hai bản không có bảng tên bảng mã của Linux (`ANSIX341968`, `EUCJP`...) và không gọi `nl_langinfo`.
  Vì vậy đường dẫn Unicode tới được đúng file, dù `LC_ALL` để trống.
- **Đã thử (Wine 9.0 trên máy Linux, đặt tên file UTF-8 như Android):** một file chạy thử ghi lại dòng lệnh của nó, mở
  qua `explorer /desktop=shell,1280x720 <chương trình> /dir <thư mục> "<file chạy>"` như app:

  | Thư mục | `winhandler.exe` của Winlator | `agvn-winhandler.exe` bản 0.1.36 | `agvn-winhandler.exe` bản 0.1.37 |
  |---|---|---|---|
  | `New Folder 1/GAMEHUB` | mở được | mở được | mở được |
  | `Lifeguard Holic Việt Hóa/GAMEHUB` | "File not found." | "File not found." | mở được |
  | `ゲーム フォルダ/GAMEHUB` | | | mở được |

  Bản 0.1.37 còn được thử với `/affinity`, với file chạy tên có dấu và tham số chạy có dấu (`"tên có dấu"` tới game
  nguyên vẹn).
- **Nhật ký:** `su-kien.txt` có dòng `Đường dẫn game có chữ ngoài ASCII (ệ, ó): mở game bằng agvn-winhandler.exe…`, và
  dòng `File chạy: …` có `chữ ngoài ASCII: …`.
- **Game đời cũ tự đọc đường dẫn bằng bảng mã (`AgvnAnsiPath`, 29/12/2026):**
  - **Vì sao:** chương trình viết trước thời Unicode hỏi Windows thư mục của chính nó bằng `GetModuleFileNameA`, và nhận
    về bằng bảng mã của `LC_ALL` (game Nhật: 932; để trống: 1252). Chữ ngoài bảng mã đó bị thay bằng chữ khác hoặc dấu
    `?`, nên game không thấy file nào của mình. KiriKiri 2 tìm `data.xp3` theo cách này. Trên Windows thật (bảng mã
    1252), một file chạy thử loại này nhận `Trò choi` cho thư mục `Trò chơi`, `??` cho `游戏`, và không mở được file cạnh
    nó; đi qua liên kết tên không dấu thì mở được.
  - **Cách sửa:** app mở game qua liên kết `C:\agvn-links\Tr_ ch_i-<mã>` (`AgvnPathLink`, xem mục "Thư mục có dấu cách
    hoặc dấu chấm ở cuối tên"), trỏ về đúng thư mục đó, nên file và save vẫn ở chỗ cũ.
  - **Chỉ khi đủ ba điều:** một thư mục trên đường tới file chạy có chữ ngoài bảng mã của game; file chạy là chương trình
    đời cũ, xét theo các hàm nó gọi (hỏi thư mục bằng hàm cũ, không có cửa sổ Unicode); game chưa lần nào chạy tốt từ
    đường dẫn thật. Đã đi qua liên kết thì các lần sau cũng vậy (`pathLink` trong tệp cấu hình chạy tốt của game).
    Lần chạy tốt với bảng mã ghi được đường dẫn không tính, và lần mở đó app cũng ghi `pathLink`: game Nhật trong thư mục
    `ゲーム` chạy tốt ở Proton 9 (932), rồi sang Proton 10 bản 9 (mọi game đều là 1252) thì đi qua liên kết. Riêng game
    chạy tốt từ bản app trước mà sang Proton 10 khi chưa mở lại lần nào ở Proton 9 thì vẫn mở từ đường dẫn thật.
  - Đọc thử 926 file chạy trên máy dựng: 22 file được nhận là đời cũ (ba game Nhật, còn lại là bộ cài và công cụ), không
    có file nào của Unity, Unreal, Godot, GameMaker, Ren'Py hay NW.js. File chạy bị đóng gói (UPX…) giấu các hàm nó gọi
    nên mở như trước; khi đó đổi tên thư mục sang chữ không dấu.
  - **Nhật ký:** `Thư mục "Trò chơi" có chữ ngoài bảng mã Shift_JIS mà game đời cũ này dùng để đọc đường dẫn: mở game
    qua …`. **Quay lại cách cũ:** đặt `AGVN_PATH_LINK=0` trong biến môi trường của game, app luôn mở từ đường dẫn thật.
  - **Test:** `AgvnAnsiPathTest`, `AgvnPathLinkTest`.
  - **Thử máy:** đặt một game Nhật đời cũ (KiriKiri 2, hoặc game có dòng nhật ký trên) vào thư mục `Trò chơi`, thêm vào
    app và mở: game vào được, `su-kien.txt` có dòng trên. Lưu, thoát, mở lại: save còn. Làm lại với thư mục `游戏`. Hồi
    quy: game đó ở thư mục cũ, và game Unity ở thư mục có dấu, không có dòng này.

## Thoát game: để game tự đóng và lưu (game Windows)

Từ bản 0.1.39 (`AgvnGracefulExit`). Phiếu ngày 08/10/2026: khách cập nhật AGVN Player rồi mở lại game thì mất save.

- **Cập nhật app không xoá save:** mọi bản từ 0.1.4 cùng một khoá ký, cài đè giữ nguyên dữ liệu; imagefs không cài
  lại (giữ `home`), container và prefix Wine không bị tạo lại.
- **Lỗi thật:** nút "Thoát" trong menu tắt Wine ngay (SIGKILL trình chạy, SIGTERM các tiến trình Wine), game không được
  đóng như trên PC. Unity chỉ ghi PlayerPrefs (nhiều game Unity cất tiến độ ở đó) vào registry khi nó thoát; game khác
  cũng hay lưu lúc đóng. Tiến độ chưa ghi bị mất, và lần mở sau (thường là sau khi cập nhật app) khách thấy save cũ.
- **Cách sửa:** "Thoát" gửi cho cửa sổ game `WM_DELETE_WINDOW` (như nút X của trình quản lý cửa sổ; Wine đổi thành
  `WM_CLOSE`). App chờ tối đa 5 giây, rồi tắt Wine như trước. Hết chờ sớm khi cửa sổ và tiến trình của game đều không còn,
  hoặc khi game mở thêm một cửa sổ (hộp "thoát không?" của KiriKiri...): khi đó app tắt game ngay như trước. Game đang
  tạm dừng (⏸) được chạy lại để trả lời. Người chơi rời app trong lúc chờ thì app không dừng game, để game lưu xong.
- **Mọi nút đều đi đường này** (trước đó chỉ có nút trong menu bên trái): "✕ Thoát" trên thanh, "Thoát game an toàn" khi
  sắp hết RAM, và mọi "Mở lại game ngay" (màn hình đen, phim, khung hình, chuyển Wine, "Tự sửa lỗi"). Chỉ game mà Unity
  báo đã crash là tắt ngay (`agvnExitNow`).
- **Hỏi trước khi thoát:** menu bên trái và menu "Chạy nhẹ" cũng hỏi "Thoát game?" như thanh trên game. Game Ren'Py
  "Chạy nhẹ" tự hỏi, nên app không hỏi thêm. Game PC đang tạm dừng (⏸) chạy
  lại trước khi app hỏi: lúc tạm dừng, màn hình không nhận chạm, nên hai nút của câu hỏi cũng không bấm được.
- **Game đứng hình:** quá 1,5 giây game chưa đóng thì app bỏ lớp che, hiện "Game chưa tự đóng" với nút "Tắt ngay". Game
  hỏi xác nhận ngay trong màn chơi (Ren'Py chạy bằng Windows) cũng trả lời được lúc đó; không trả lời thì hết 5 giây app
  tắt.
- **Game văng lúc đóng:** có game chơi tốt mà lần nào đóng cũng crash, và giờ có thời gian để crash trong lúc app chờ.
  "Tự sửa lỗi" chỉ đọc những gì Wine và nhật ký Unity đã ghi tới lúc app bảo game đóng (`AgvnClosing`). Crash đến sau đó
  không tính: thư viện không hỏi, cấu hình vẫn được giữ là chạy tốt, cách sửa đang thử không bị gỡ. Crash đã bắt đầu
  trước đó thì vẫn tính.
- **Thời gian chơi tính tới lúc bấm Thoát** (`AgvnSessionTrack.seconds`, từ 29/12/2026): trước đó 5 giây chờ game đóng
  cũng bị tính, nên ai thoát ở giây 5-9, lúc game chưa kịp hiện, có thể bị hỏi "Game tắt ngay sau khi mở".
- **Nhật ký:** `su-kien.txt` có `Thoát: game tự đóng sau … ms`, `Thoát: game mở hộp hỏi khi đóng, app tắt game`,
  `Thoát: người chơi bấm "Tắt ngay" sau … ms` hoặc `Thoát: game không tự đóng sau 5 giây, app tắt game`. Game văng lúc
  đóng thì có thêm dòng `… lúc app đang đóng game: không tính là lỗi`; `crash.txt`, `unity-crash.txt` vẫn được chép.

## Game đứng, app không đứng theo (game Windows)

Wine đọc sự kiện (chạm, phím, đổi cửa sổ) ở luồng của chính cửa sổ game. Game đang nạp ở luồng đó, hoặc đang tạm dừng
(⏸), thì không đọc gì. Trước đây X server của app gửi từng sự kiện bằng lệnh ghi phải chờ chỗ trống: sau vài trăm sự
kiện (vài giây kéo ngón tay), luồng giao diện đứng chờ game và giữ luôn khoá cửa sổ mà mọi tiến trình khác cần, nên cả
app đứng theo.

- **Cách sửa** (`AgvnClientQueue`): không luồng nào chờ nữa. Phần game chưa nhận được giữ lại theo đúng thứ tự, gửi tiếp
  khi game đọc trở lại. Phím, cú bấm, sự kiện cửa sổ và câu trả lời của X server không bao giờ bị bỏ. Chỉ một lần dời
  chuột bị thay, và chỉ khi sự kiện ngay sau nó là một lần dời mới hơn trong cùng cửa sổ, cùng nút đang giữ: game mất
  đoạn đường ở giữa, không mất vị trí con trỏ hay vị trí lúc bấm.
- **Quay lại cách cũ:** đặt `AGVN_XQUEUE=0` trong biến môi trường của game.
- **Thử:** `scripts/agvn/winhandler/test/sleeper.c`, một game cố tình đứng 20 giây sau mỗi cú chạm. Cho nó đứng ba lần:
  lúc nó đứng thì vừa kéo vừa chạm, và vẫn đang kéo khi nó chạy lại. App không được đứng theo, cũng không được văng.

## Bàn phím, chuột ngoài (game Windows)

Từ bản 0.1.32 (`AgvnInputDevices`). Phiếu ngày 08/10/2026: Av Director Life (Unreal) trên Lenovo TB321FU, bản 0.1.30.
Người chơi nối bàn phím và chuột không dây nhưng game không nhận. Khi mở màn gán phím cho thiết bị ngoài, app văng
(`NullPointerException` ở `ControlsProfile.save`).

- **Vì sao không nhận phím:** Android coi nhiều bàn phím không dây và bộ thu USB (bàn phím kèm chuột) là cả tay cầm, vì
  bảng mô tả HID của chúng có nút tay cầm (nguồn có `SOURCE_GAMEPAD`). Winlator thấy thiết bị là tay cầm thì bỏ mọi phím
  của nó khỏi bàn phím game (`Keyboard.onKeyEvent`), còn phím mũi tên thành D-pad. Game không nhận được phím nào.
- **Cách sửa:** một phím chỉ dành cho tay cầm khi tay cầm bấm được nó: nút tay cầm (`KeyEvent.isGamepadButton`), hoặc
  mọi phím của thiết bị không có phím chữ (tay cầm thật). Phím chữ, mũi tên, Enter, Esc của bàn phím đầy đủ luôn tới
  game. Phím Android (quay lại, âm lượng) của bàn phím đó cũng hoạt động lại. Tay cầm thật không đổi gì.
- **Màn gán phím:** thiết bị ngắt kết nối (ngủ, rút ra) trước khi màn mở hoặc mở lại (xoay máy) thì app báo "Thiết bị
  này vừa ngắt kết nối…" và đóng màn, không văng.
- **Nhật ký:** `thiet-bi.txt` có dòng `Bàn phím, chuột, tay cầm ngoài: …` với tên, loại (bàn phím chữ, chuột, tay cầm)
  và nguồn Android báo. `su-kien.txt` có các thiết bị đang nối lúc mở game. Mỗi thiết bị, mỗi lần chơi có một dòng:
  `Bàn phím "…": phím tới game` hoặc `phím … không tới game (…)`, `Chuột "…": app nhận cú bấm (…)`. Nếu "Tắt chuột"
  đang bật, dòng chuột ghi rõ game không nhận. Không có dòng nào nghĩa là Android không gửi phím, cú bấm cho app.
- **Chuột ngoài không làm gì (09/10/2026, bản 0.1.32):** app giữ chuột (`cursor_lock`, bật sẵn), và Android gửi chuột
  bị giữ tới ô đang được chọn. Bộ phím ảo hiện lên thì được chọn (để nhận cần analog của tay cầm), mà AGVN hiện bộ phím
  cho mọi game, nên mọi cú di, cú bấm của chuột USB hay Bluetooth tới bộ phím ảo, và nó bỏ đi. Giờ bộ phím ảo chuyển
  chuột bị giữ sang cùng chỗ với vùng chạm (`handleCapturedPointer`). Đóng menu bên trái thì game lấy lại ô được chọn,
  vì menu giữ nó sau khi đóng (`XServerDisplayActivity.agvnFocusGame`).
- **Chuột ngoài bấm được mà không thấy con trỏ (10/10/2026, bản 0.1.35):** AGVN thêm game Windows với "Giả lập màn
  hình cảm ứng" bật (hồ sơ game): chạm ở đâu thì bấm ở đó, và màn hình game không bao giờ vẽ con trỏ. Giờ con trỏ hiện
  khi chuột thật hay bàn di chuột (touchpad) di, bấm hay lăn, và ẩn lại khi ngón tay chạm màn hình, nên chơi bằng tay
  vẫn như cũ (`AgvnMouseCursor`). Game không giả lập cảm ứng thì vẫn hiện con trỏ như trước.
- **Chuột ngoài hết ăn khi không có ô nào được chọn, và trên máy không cho giữ chuột ngay (sau bản 0.1.148, chưa thử
  máy):** ẩn phím ảo (👁), game không hiện phím ảo lúc mở, hay đang gõ chữ thì không ô nào của game được chọn, nên chuột
  bị giữ không tới đâu, và Android còn đổi nó thành phím mũi tên. Giờ chính màn game nhận chuột đó (`onTrackballEvent`).
  Vài máy từ chối cho giữ chuột lúc màn game vừa hiện, nên chuột chỉ là con trỏ và góc nhìn đứng ở mép màn hình: app xin
  lại sau 0,1 giây, và mỗi khi chuột còn tới như một con trỏ (`AgvnMouseHold`).
  - Thử máy: cắm chuột thật, mở game góc nhìn thứ nhất có khoá con trỏ: xoay được mãi một chiều. Mở menu của app rồi
    đóng: vẫn xoay được. Bấm 👁 ẩn phím ảo: vẫn xoay và bấm được. Hiện phím ảo lại: phím ảo và cần tay cầm vẫn ăn.

## Chữ vẽ bằng DirectWrite không hiện (game Windows)

Từ bản 0.1.40 (`AgvnDwriteFonts`). Báo cáo ngày 12/10/2026 (bản 0.1.32, Proton 10, POCO F8 Pro): game vẽ chữ bằng
DirectWrite + Direct2D (`dwrite.dll`, `d2d1.dll`) chạy đủ hình, tiếng nhưng menu và hộp thoại không có chữ. Nhật ký Wine
có `create_local_cached_stream Failed to open … C:\windows\fonts\tahoma.ttf` rồi, mỗi khung hình,
`layout_run_get_last_resort_font Failed to create last resort font`. Lỗi chung của app, không riêng game nào.

- **Vì sao:** DirectWrite của Wine chỉ biết các phông ghi trong khoá
  `HKLM\Software\Microsoft\Windows NT\CurrentVersion\Fonts`; mục ghi tên file trần là file trong `C:\windows\Fonts`.
  Mẫu prefix của Proton 9 và Proton 10 ghi Tahoma, Marlett, Symbol, Wingdings, SimSun, Malgun Gothic, Nirmala UI,
  MS Gothic, Microsoft YaHei… nhưng thư mục đó không có các file này. Phông app thêm vào thư mục (Verdana, Georgia,
  Trebuchet MS, Source Han Sans CN…) thì không có mục nào, nên DirectWrite chỉ thấy Arial, Courier New và Times New
  Roman. Game xin một phông máy ảo không có (Segoe UI, MS Gothic, tên tự đặt…) thì DirectWrite thay bằng Tahoma, và
  Tahoma là phông cứu cánh cuối. Tahoma không mở được, nên Direct2D bỏ cả đoạn chữ.
- **Cách sửa:** trước mỗi lần chạy Wine, mọi mục trong khoá phải có file:
  - Phông riêng của Wine (`share/wine/fonts` của gói Wine đang dùng) được chép vào `C:\windows\Fonts` đúng tên mục ghi
    (`wingdings.ttf` lấy từ `wingding.ttf`).
  - File có sẵn dưới đuôi khác thì mục ghi file đó (`msyh.ttf` → `msyh.ttc`).
  - Phông có trong imagefs thì mục trỏ tới đó (`Z:\usr\share\fonts\truetype\ms\simsun.ttc`, `malgun.ttf`,
    `Nirmala.ttf`), không chép (18 MB và 13 MB).
  - Mục không có file ở đâu cả thì bỏ (`msgothic.ttc`, `micross.ttf`, `serife.fon`, các đường dẫn `Z:\system\fonts\…`
    và `Z:\data\data\com.termux\…` của máy dựng prefix).
  - Phông trong `C:\windows\Fonts` chưa có mục thì được thêm mục theo tên đầy đủ của phông.
- **Tiếng Việt:** Tahoma của Wine thiếu 95 trong 134 chữ Việt có dấu, mà DirectWrite dùng Tahoma cho mọi chữ của phông
  thiếu. App làm từ DejaVu Sans của imagefs (đủ 134 chữ) bộ phông `C:\windows\Fonts\agvn\tahoma.ttc` và
  `tahomabd.ttc`, mỗi bộ gồm "Tahoma" và "Segoe UI" (thường, đậm), dùng chung hình chữ. Hai mục Tahoma của khoá trỏ
  tới đó. GDI (chữ của hộp thoại và game cũ) không đọc thư mục con `agvn`, và bỏ qua mục vì nó đã có Tahoma của Wine
  trong `C:\windows\Fonts`, nên chữ GDI vẫn là Tahoma của Wine. Tahoma thật của người chơi chép vào (khác file của
  Wine) thì được giữ cho DirectWrite.
- **Wine tự sửa khoá:** khi Wine mở, nó xoá khỏi khoá các phông ngoài ghi trong `HKCU\Software\Wine\Fonts\External
  Fonts` mà nó không thấy ở chỗ cũ. App bỏ khỏi danh sách đó các tên nay đã nằm trong `C:\windows\Fonts`
  (Tahoma, Marlett…), để Wine không xoá mục của chúng. Lần cập nhật prefix đầu tiên của Proton 10 có thể ghi lại mục
  Tahoma cũ; lần mở sau app sửa lại.
- **Cái giá:** lần đầu mở mỗi container mất khoảng 0,2 giây và thêm khoảng 1,8 MB (hai bộ phông, phông Wine); các lần
  sau dưới 0,02 giây. Chữ DirectWrite xin Tahoma hay Segoe UI có dáng DejaVu Sans (rộng hơn Tahoma một chút).
- **Còn thiếu:** chữ Nhật, chữ Trung của DirectWrite vẫn phụ thuộc phông dự phòng "Noto Sans CJK" (Wine tìm trong
  phông của Android). Game Nhật vẽ kana bằng DirectWrite mà vẫn ra ô vuông thì cần nhật ký của game đó.
- **Nhật ký:** `su-kien.txt` có `Phông DirectWrite: chép …; ghi …; lấy … trong app; bỏ mục không có file: …; Tahoma,
  Segoe UI đủ chữ Việt cho DirectWrite (từ DejaVu Sans); thêm … phông có sẵn vào danh sách`, chỉ ở lần mở có thay đổi.

## App biết gì về từng game (`files/agvn/doctor/`)

- **Cấu hình đã chạy được:** cấu hình của lần chơi gần nhất mà game hiện hình và không crash, kéo dài ít nhất 1
  phút hoặc người chơi tự thoát. Nút "Dùng lại cấu hình đã chạy được" đặt lại đúng cấu hình này. Từ 29/12/2026 có đủ
  mọi mục của màn Cấu hình game: thêm phiên bản FEXCore và Box64, chế độ khởi động, đồng bộ cấu trúc CPU, MIDI
  SoundFont, tay cầm (XInput, DInput), chuột và giả lập màn hình cảm ứng.
  - Cấu hình nhớ từ trước đó chưa có các mục này: app để nguyên trên game, không coi là đã đổi.
  - Mục nào trong số này game không đặt riêng thì app so bằng giá trị của môi trường, tức là thứ game thật sự chạy: bật
    DInput rồi tắt lại không tính là đổi cấu hình, dù màn đó vẫn ghi mục ấy vào game.
  - Phím ảo và HUD: người chơi đổi cả trong lúc chơi, nên app nhớ như lúc lần chơi đó kết thúc và trả lại cùng các mục
    khác, nhưng chỉ đổi phím hay HUD thì không tính là đổi cấu hình. Bộ phím người chơi đã sửa thì ở lại trên game.
    Phím và HUD đổi trong lúc đang thử một cách sửa cũng ở lại khi app trả cấu hình về như trước.
  - Không trả lại: công tắc "Tự động sao lưu" trong "Save của game". Trả về thì mất lựa chọn người chơi vừa đổi.
  - "Về cấu hình gốc của AGVN" cũng đưa các mục này về như lúc thêm game, gồm cả mục "settings" trong
    `agvn-profile.json` của game (trước đó chỉ có tham số, biến và ngôn ngữ của hồ sơ được đặt lại, nên game cần một bản
    DXVK hay bộ âm thanh riêng thì mất). Phím ảo, HUD, ảnh bìa và save giữ nguyên.
  - Thêm mục mới vào màn Cấu hình thì thêm vào cuối `AgvnGoodConfig.KEYS`, vào `AgvnGoodConfig.asRun` (giá trị của môi
    trường) và vào `AgvnReimport.PLAYER`: `AgvnSettingsKeptTest` đọc mã của màn đó và báo hỏng khi thiếu. Mục đó cũng phải
    có trong `AgvnSettingLevels.TABS` (thẻ nào, mức "Đơn giản" hay "Nâng cao") và trong `settingValues` của
    `AgvnSettingChanges.kt` (dấu "Khác khuyến nghị"): `AgvnSettingLevelsTest` báo hỏng khi thiếu.
- **Các phần của lần chạy tốt gần nhất** (`AgvnGoodParts`, khóa `parts.*`, từ 29/12/2026): driver và DXVK lần đó thật sự
  dùng (sau khi app đã đổi cho hợp máy), bản FEXCore, bản Box64, và mã bản app.
  - Từ khi cập nhật app, hai lần mở liền không lên hình, và có phần khác lần đó mà bản cũ còn trong máy: "Tự sửa lỗi" đưa
    nút "Chạy như trước khi cập nhật app" lên đầu, cho lỗi nào cũng vậy. Không nhận ra lỗi nào khác (kể cả khi người chơi
    vuốt tắt app) thì hỏi bằng mục `parts-changed`. Cách này là một lần thử như mọi cách khác, lần mở đó không thử kèm
    việc tắt "Tra tệp nhanh".
  - Phần nằm trong app thì không lùi được: driver, DXVK, FEXCore, Box64 của bản app cũ chỉ còn khi app mới vẫn mang theo,
    khi người chơi tự cài, hay khi driver đã giải nén ra máy. Lỗi OPPO/OnePlus giữa tháng 12 (`libagvnfastdir.so`) thuộc
    loại này: vẫn cần một bản app mới.
  - `su-kien.txt` ghi "Lần mở thứ … từ khi cập nhật app… Lần cuối chạy tốt: …. Lần này: …" từ lần thứ hai, cả khi không có
    gì để lùi. Test: `AgvnGoodPartsTest`.
  - Hai lần mở liền không lên hình thì app xem vài tệp mà game Windows nào cũng cần (`AgvnSystemFiles`: X11, phông,
    Vulkan, Wine). Thiếu hoặc rỗng thì ghi tên tệp vào `su-kien.txt`, và về thư viện app mời cài lại bộ chạy game (như
    "Cài lại Imagefs") thay cho các cách sửa của riêng game đó. Không xem ở lần mở bình thường. Test: `AgvnSystemFilesTest`.
- **Cách sửa đã thử** từ lần chạy tốt gần nhất.
- **Lỗi làm hỏng mấy lần mở liền nhau**, với cài đặt nào, và cách app sẽ tự thử (các khóa `auto.*`, từ 29/12/2026): xem
  "Hỏng giống nhau hai lần: lần sau app tự thử một cách". Game chạy tốt một lần thì quên hết.
- **Cách sửa làm game hỏng** (`AgvnFailedFix`, từ 29/12/2026): lần trước game không tự tắt sớm, đặt cách đó xong thì game
  văng hoặc tự tắt trong chưa tới một phút. Thanh và hộp hỏi (game chậm, đứng hình, màn hình đen, văng…) không mời lại
  cách đó, kể cả khi game đã chạy tốt lại, cho tới khi app lên bản mới. "Tự sửa lỗi" trong menu ⋮ của game vẫn thử được.
  Cách không đổi cài đặt Wine của game (chuyển Wine, "Chạy nhẹ") không tính ở đây. Màn hình mà thanh trên game vừa đổi
  cũng được xét như một cách sửa: game tự tắt sớm ở cỡ đó thì thanh "Màn hình game vẫn đen" không đề nghị lại cỡ đó.
- **Độ phân giải game từ chối:** từ đó hộp Đồ họa ghi "⚠ Lần trước game này không chịu chạy ở độ phân giải này",
  và hộp game chậm không gợi ý hạ xuống mức đó.

Mục của game trong thư viện (tệp `.desktop`) và cài đặt của môi trường (tệp `.container`) nằm trong thư mục của môi
trường. App ghi chúng ra một tệp phụ rồi mới thay tệp cũ, và để thêm một bản sao trong thư mục `.agvn-copy` bên cạnh
(`AgvnLibraryFile`). Tệp vẫn bị rỗng hay cụt thì app đọc bản sao, nên game không biến mất khỏi thư viện. Môi trường hỏng
mà chưa có bản sao thì app bỏ qua, các môi trường khác vẫn đọc bình thường.

"Game đã hiện hình" nghĩa là app thấy game vẽ 20 lần vào cửa sổ của chính nó (từ 1/4 màn hình trở lên), hay đưa ra 20
khung hình Vulkan, OpenGL. Hộp lỗi nhỏ của game không tính; cửa sổ nhỏ vẽ từ 100 lần trở lên thì là game. Game tắt khi
chưa hiện hình nghĩa là game không mở được, kể cả khi người chơi bấm thoát sau 15 giây mà chỉ thấy một hộp lỗi. Không
hỏi như vậy khi:
- game cũ ít vẽ: cửa sổ lớn của nó đã hiện và nó tự thoát với mã 0, hoặc cửa sổ của nó đã mở được một phút;
- người chơi bấm Thoát ngay trong cửa sổ nhỏ mở đầu game (bảng chọn độ phân giải của Unity cũ, launcher): game vừa được
  bấm rồi tự thoát với mã 0, không có hộp thông báo nào;
- người chơi thoát lúc một luồng của game còn làm việc (`AgvnFrozenRest`): game đang tải.

Màn nền của Wine không phải cửa sổ game (`AgvnOwnWindow`, từ 29/12/2026). Nó lớn bằng cả màn hình và vẽ 15–31 lần lúc
Wine mở, nên trước đó game nào cũng bị coi là đã hiện hình sau một giây, và một chương trình tự tắt sau 4 giây mà không
mở cửa sổ nào thì app không hỏi gì. Với DisplayX thì mọi cửa sổ vẫn tính như trước. Game tự tắt trong phút đầu mà app
không nhận ra lỗi nào thì `su-kien.txt` ghi "Game tự tắt sau 4 giây mà app không nhận ra lỗi nào: …": cửa sổ game vẽ
mấy lần, mấy khung hình đưa ra, mã thoát, người chơi bấm mấy lần.

Game chọn DisplayX và bật "Bỏ qua X11" thì khung hình của game không đi qua app (`AgvnSessionTrack.unseen`, từ
29/12/2026). App không biết game có hình hay không, nên không xét game đen màn hình, đứng hình, chậm hay chưa hiện hình;
`su-kien.txt` ghi "Khung hình của game không đi qua app". Trước đó game chạy tốt cũng gặp thanh "Màn hình game vẫn đen",
và chơi lâu rồi thoát thì bị coi là đứng hình. Game báo lỗi, tự tắt với mã lỗi hay hết RAM thì app vẫn hỏi. Cấu hình chỉ
được giữ làm cấu hình tốt khi game đã chạy một phút mà không lỗi.

Game "Chạy nhẹ" chạy trong tiến trình riêng. Lúc game mở, tiến trình đó ghi `files/agvn/light-session.properties`:
game nào, tiến trình nào, game đã hiện màn hình đầu chưa, đã kết thúc bình thường chưa, có lỗi gì. Khi về thư viện,
app đọc file này cùng lý do Android ghi lại cho tiến trình đó. Thời điểm:

- Game ghi "đã kết thúc" ngay lúc màn hình game đóng, trước khi thư viện hiện lại và đọc file.
- Tiến trình chết mà chưa ghi "đã kết thúc": app chờ tối đa 2 giây để Android ghi xong lý do.
- Tiến trình còn sống mà chưa kết thúc (người chơi bấm Home rồi mở thư viện): app không hỏi gì, đợi lần sau.
- "Mở lại game ngay": app đợi tiến trình cũ tắt hẳn (tối đa 12 giây) rồi mới mở lại. Ren'Py và mkxp-z không chạy hai
  lần trong một tiến trình. Yêu cầu mở lại chỉ có hiệu lực 2 phút: người chơi trả lời "không" khi Ren'Py hỏi thoát
  thì lần thoát sau game không tự mở lại.

## Toàn màn hình cho mọi game

Từ bản 0.1.39 (`AgvnFullscreen`). Anh Sơn yêu cầu ngày 11/10/2026: một nút cho mọi game chơi trong app hiện kín màn
hình. Anh chọn kiểu "kéo giãn đầy màn" (hình bè ngang một chút, không mất phần nào của khung game), tắt sẵn.

- **Ở đâu:** Cài đặt → "MÀN HÌNH GAME" → "Toàn màn hình cho mọi game" (`agvn_fullscreen_all`), tắt sẵn. Game đang
  chạy tốt không đổi gì nếu người chơi không bật.
- **Thứ tự:** lựa chọn riêng của game ("Kéo giãn toàn màn hình" trong cài đặt game, `fullscreenStretched` = "1" hay
  "0") thắng; game chưa chọn thì theo môi trường chạy (container), rồi tới công tắc chung. Ô của game hiện đúng trạng
  thái đang áp; người chơi đổi ô đó thì game có lựa chọn riêng từ đó. "Bật/tắt toàn màn hình" trong menu lúc chơi cũng
  là lựa chọn riêng của game sau bản 0.1.148 (`AgvnMenuChoices`); trước đó nó chỉ có tác dụng tới lúc thoát game.
- **Từng cách chạy:**
  - Game Windows: kéo giãn màn hình X như ô "Kéo giãn toàn màn hình" sẵn có (hình và cú chạm).
  - RPG Maker XP/VX/VX Ace (mkxp-z): `fixedAspectRatio` = `false` trong `mkxp.json`.
  - RPG Maker MV/MZ (trang HTML): `html-compat.js` phần 7 kéo canvas, video, hộp lỗi kín trang; cú chạm đổi về toạ độ
    game theo từng chiều (`Graphics.pageToCanvasX/Y`). Thử: `node tools/agvn/tests/html_stretch_sim.js`. Game HTML
    khác (không phải RPG Maker) tự lo khung hình của nó.
  - Ren'Py: `main.py` của app đặt `config.adjust_view_size` thành cả màn hình, trừ khi game tự đặt. Đã đọc
    `renpy/gl2/gl2draw.pyx`: khi có hàm này, Ren'Py không chừa viền, vẽ và đổi toạ độ chạm theo từng chiều.
  - Godot: bản vá engine `0005` (`AGVN_GODOT_STRETCH`), xem `scripts/agvn/godot/README.md`.
- **Cái giá:** hình bị bè ngang theo tỉ lệ màn máy (ví dụ khung 16:9 trên màn 20:9 rộng thêm khoảng 25%). Vì vậy là
  công tắc người chơi tự bật, không bật sẵn.

## Vừa màn hình (game Windows)

Nhiều game mở khung cố định, ví dụ 640×480 hoặc 1280×720. Khi màn hình game (mức "Đồ họa") khác cỡ khung đó, game
hiện thành khung nhỏ ở góc, hoặc bị cắt mất một phần. Mỗi giây, `AgvnScreenFit` tìm khung của game (`AgvnGameWindow`):
cửa sổ ứng dụng lớn nhất, không tính màn nền của Wine (`explorer.exe`). Wine chạy trong màn nền ảo, nên cửa sổ game
nằm bên trong cửa sổ màn nền; app tìm ở mọi tầng. Khi có khung và khung đứng yên 3 giây, app xét
(`AgvnFitMath.verdict`):

| Khung game | App làm gì |
|---|---|
| Nhỏ hơn 85% màn hình cả chiều ngang lẫn chiều dọc, hoặc khung phóng lên lấp màn hình điện thoại thì to ra ít nhất 1/0,85 lần (khoảng 18%), như khung 1288×769 của game KiriKiri 1280×720 trên màn hình 1280×1024 (ngang đã kín, dọc chỉ ba phần tư) | Phóng khung game ra cả màn hình ngay, giữ đúng tỉ lệ (hoặc kéo giãn nếu game đang bật "Kéo giãn"). Chạm vào đâu trên khung là trúng chỗ đó trong game. Thanh báo có "Giữ như vậy" và "Trả lại như cũ". |
| Lớn hơn màn hình | Phần thừa bị cắt, chuột cũng không tới được, nên không phóng nhỏ được. Thanh báo đề nghị "Đổi màn hình game thành <cỡ chứa trọn khung>", rồi "Mở lại game ngay"; khung lớn hơn hẳn màn hình thì app tự đổi từ lần mở sau (xem "Khung game lớn hơn hẳn màn hình" bên dưới). Cửa sổ phóng to thì viền của nó thò ra ngoài mỗi cạnh vài điểm ảnh (Wine: 6), hình game bên trong vẫn đủ: thò ra không quá 16 điểm ảnh mỗi cạnh thì không tính là bị cắt (`AgvnFitMath.cutOff`). Khung game lớn theo màn hình thì đổi màn hình không giúp được: xem "Khung game lớn theo màn hình" bên dưới. |
| Vừa | Không làm gì. Khung đổi cỡ sau đó thì app xét lại. |

- Nút ⛶ trên thanh ⌨ ✎ 👁 bật hoặc tắt "Vừa màn hình" bất cứ lúc nào. Khung lớn hơn màn hình thì ⛶ mở thanh đổi màn
  hình.
- Lựa chọn lưu theo game (`agvnFit` trong lối tắt: 1 bật, 0 tắt và không hỏi lại), nên lần sau game mở là vừa luôn.
  Đang bật mà khung lại lớn hơn màn hình (người chơi hạ "Đồ họa" xuống 854×480) thì app bỏ lựa chọn đó và xét lại từ
  đầu: trước đó chỉ góc trên bên trái của game có hình, còn lại đen (POCO, 29/12/2026).
- "Vào môi trường chạy" (mở container không kèm game): app không tự phóng cửa sổ nào (`AgvnFitMath.settled`). Trước đây
  trình quản lý file của Wine (1024×576) bị coi là khung game nhỏ, phóng lên thì che mất thanh tác vụ và nút Start. Nút ⛶
  vẫn dùng được ở đó.
- Chỉ trình vẽ Vulkan (mặc định của AGVN) phóng được khung. Game chọn EGL hoặc DisplayX thì khung nhỏ cũng được đề nghị
  đổi màn hình.
- Khung game không bao giờ là cửa sổ của chương trình mở game: `explorer.exe`, `winhandler.exe`, `start.exe`. Ngày 05/10,
  hộp "File not found." 144×106 của `winhandler.exe` (file chạy của Monster Black Market không còn ở chỗ cũ) bị phóng ra
  cả màn hình như khung game.

### Khung game lớn hơn hẳn màn hình (Wolf RPG và vài game cửa sổ)

Báo cáo 11/12/2026: game Wolf RPG 2.x 1280×960 trên màn hình 1280×720 mất khung thoại ở đáy. Từ 29/12/2026:

- **Lúc thêm game** (`AgvnWolfSize`, `AgvnGameFrame.screen`): app đọc khổ game Wolf RPG trong `Data/BasicData/Game.dat` như
  đọc khổ game KiriKiri. Màn hình nhỏ hơn khổ game thì lớn lên theo tỉ lệ cho đủ chỗ (1280×720 → 1824×1024 cho game
  1280×960); bằng hoặc lớn hơn thì giữ nguyên. Hộp xem trước ghi "đủ lớn để thấy trọn khung game". Tệp bị khóa hoặc nằm
  trong gói `.wolf` thì không đọc được: xét theo cửa sổ lúc chơi. Vị trí hai con số đã đối chiếu với bảy tệp thật của Wolf
  3.x; với 2.x mới chỉ theo hai dự án mã mở đọc cùng tệp (WolfTL, wolf-web).
- **Game Wolf RPG 3.x không đổi màn hình lúc thêm** (byte thứ mười của `Game.dat` là `U`, chữ UTF-8): game tự thu cửa sổ cho
  vừa, màn hình lớn hơn chỉ làm nó vẽ nhiều điểm ảnh hơn (1728×972 trên 1280×720 thành 1848×1040, gấp 2,1 lần). Màn hình theo
  sức máy và theo nấc "Đồ họa" như mọi game; hình có bị cắt thật thì xét theo cửa sổ lúc chơi.
- **Wine cắt cửa sổ có thanh tiêu đề** còn đúng màn hình + 12 điểm ảnh mỗi chiều (`SM_CXMAXTRACK`, `SM_CYMAXTRACK`). Game
  nói trên báo khung 1288×732, chỉ thò ra 12 điểm ảnh mà mất hơn 250 dòng hình. Trước đây app đề nghị màn hình 1288×732,
  lần sau lại 1288×744, rồi kết luận "khung lớn theo màn hình" và thôi. Nay cửa sổ bị cắt như vậy được đề nghị màn hình chứa
  khổ thật của game, không biết khổ thì chứa một khung 4:3 rộng bằng cửa sổ (`AgvnGameFrame.holding`).
- **Tự đổi, không hỏi** (`AgvnGameFrame.set`), mỗi game một lần, khi khổ game đã biết lớn hơn màn hình và cửa sổ bị cắt, hoặc
  cửa sổ lớn hơn màn hình quá 64 điểm ảnh và có dáng khung game (từ 5:4 tới 21:9, không quá 2560×1600). Màn hình mới dùng từ
  lần mở sau; thanh báo có "Mở lại game ngay" và "Trả lại như cũ" (trả màn hình cũ, không hỏi lại cho cửa sổ đó). Người
  chơi đã từng trả lời thanh "Vừa màn hình" thì app không tự đổi.
- Thò ra vài chục điểm ảnh (thanh tiêu đề) vẫn hỏi như cũ. Game Wolf RPG 3.x tự thu cửa sổ cho vừa màn hình nên không mất
  gì: cũng chỉ hỏi.
- `su-kien.txt`: "Khung game … : overflow, khổ game 1280x960", rồi "Khung game 1280×960 lớn hơn hẳn màn hình: từ lần mở sau
  màn hình 1824x1024".
- **Test:** `AgvnGameFrameTest`, `AgvnReimportTest`, `AgvnBlackScreenTest`, `AgvnFitMathTest`.
- **Thử máy:** (1) thêm một game Wolf RPG 1280×960 có `Game.dat` để rời, không có `agvn-profile.json`: hộp xem trước ghi
  màn hình lớn hơn, mở game thấy đủ khung và chữ ở đáy, không có thanh hỏi nào. (2) Thẻ cũ của game đó đang ở 1280×720: mở
  game, sau vài giây có thanh "Game bị tràn ra ngoài màn hình … Từ lần mở sau…"; bấm "Mở lại game ngay" thì thấy đủ khung.
  (3) Làm lại (2) nhưng bấm "Trả lại như cũ": lần mở sau vẫn 1280×720 và không hỏi nữa. (4) Thêm một game Wolf RPG 3.x
  1728×972 có `Game.dat` để rời: hộp xem trước ghi màn hình theo sức máy như trước, mở game thấy đủ hình.

### Khung game lớn theo màn hình

Có game mà khung luôn lớn hơn màn hình một chút, dù màn hình là bao nhiêu. Party Me trên máy Mali-G615 (05/10, bản
0.1.17): khung thò ra 12 điểm ảnh mỗi chiều, nên mỗi lần người chơi bấm "Đổi màn hình game thành …", màn hình lớn thêm
12 điểm ảnh (1080×664, 1092×676, 1104×688 chỉ trong một buổi). Bản 0.1.14 đoán chỗ đặt khung (-6, -6) để bỏ qua, nhưng
đoán sai, nên vòng lặp vẫn còn.

Nay khi đổi màn hình cho khung game (`AgvnScreenGrowth`), app ghi lại màn hình trước lần đổi đầu tiên (`agvnFitFrom`),
màn hình app đặt (`agvnFitTo`) và khung thò ra bao nhiêu (`agvnFitPast`). Lần mở sau, nếu khung lại thò ra đúng chừng đó
(chênh không quá 2 điểm ảnh) trên màn hình app đặt, thì khung lớn theo màn hình. Khi đó app không đề nghị nữa, trả game
về màn hình cũ từ lần mở sau (`agvnFit`: 0), và báo một lần "Khung game lớn theo màn hình". Cách này đúng với mọi game,
mọi máy, khung đặt ở đâu cũng được. Game có khung cỡ riêng (như Monster Black Market, 1288×746 trên 1280×720) thì vừa
màn hình mới, nên không bị trả về.

## Game đứng hẳn lúc nạp (game Windows, từ 29/12/2026, `AgvnStartHang`)

Một game Unity 6000.3 (Mono) đứng mãi ở logo 1 trên 13 lần mở, các lần khác vào bình thường. Một game Unity 2022.3 (IL2CPP)
đứng 5/5 lần. Cả hai đứng ở bộ dọn bộ nhớ của Unity: nó dừng các luồng khác của game, và có luồng không bao giờ trả lời.

- **Dấu hiệu:** 8 lần đo liền nhau (40 giây) không có khung nào, luồng chính của game dùng dưới 0,5% một nhân, không luồng
  nào khác bận, không nạp thêm gì. Game nạp chậm vẫn chạy trên luồng chính (Kameko đứng 3,5 phút: 10% một nhân) nên không
  bị hỏi. Chỉ tính lúc game mới mở: chưa hiện gì, hoặc game Unity mới có hình chưa được một phút.
- **Không hỏi** khi đã có lý do khác: hộp thông báo, game crash, Wine từ chối độ phân giải, app đang tạm dừng game.
- **Hỏi, không tự làm:** thanh có "Mở lại game", "Chờ thêm" và "Để vậy, không hỏi lại". Mỗi lần chơi hỏi một lần. Bấm thì app
  đóng game (chờ nhiều nhất 5 giây) rồi mở lại; cài đặt của game không đổi.
- **Mở lại mà vẫn đứng** (game chưa chạy tốt lần nào ở giữa): thanh mời cách kế tiếp của `froze-waiting`, thử như mọi cách
  khác của "Tự sửa lỗi" (không đỡ thì trả lại).
- **"Không cho game dọn bộ nhớ lúc chơi" (`unity-gc-off`, `AgvnUnityGc`):** biến `GC_DONT_GC=1`. Tốn thêm khoảng 200 MB RAM
  sau 5 phút và còn tăng, nên chỉ mời khi game Unity đã đứng, và không mời game từng hết RAM. Chỉ có với game IL2CPP và game
  Mono của Unity 2019 đến 2021.1. Mono của Unity 2021.3 trở lên vẫn dọn dù có biến này rồi đứng ở chỗ khác: với game đó
  chỉ có "Mở lại game".
- Game Unity đang đứng hẳn thì thanh "Màn hình đen" nhường cho thanh này: cách sửa của nó đi kèm một lần mở lại, mà chỉ mở
  lại thôi cũng thường đỡ, nên cách đó sẽ bị giữ oan.
- Lần chơi đứng hẳn lúc nạp không tính là chạy tốt, dù người chơi không bấm gì.
- **Test:** `AgvnStartHangTest`, `AgvnUnityGcTest`. **Chưa đo trên máy:** `GC_DONT_GC` với game IL2CPP (đọc từ DLL của game).

## Màn hình đen (game Windows)

Game KiriKiri trên màn hình không lớn hơn khổ game (bằng cũng tính) đứng ở màn hình đen: KAG3 chuyển sang toàn màn
hình, và toàn màn hình DirectDraw treo đen trong Wine (xem phần KiriKiri bên dưới). Game khác xin độ phân giải lớn hơn
màn hình thì Wine trả lỗi -2, và game không vẽ gì nữa. `AgvnBlackScreen` canh chuyện này cho mọi game Windows:

- Mỗi 2 giây, app đọc 5 hàng điểm ảnh của khung game (`AgvnGameWindow`). Game vẽ bằng Vulkan hoặc OpenGL (DXVK, Zink)
  thì app đọc hình cuối cùng game gửi lên. Game vẽ bằng GDI thì app đọc hình trong khung. Hình nào máy không cho đọc thì
  không tính, nên không báo nhầm.
- Hàng nào cũng chỉ có điểm ảnh tối (đỏ, xanh lá, xanh dương đều ≤ 24) thì là màn hình đen.
- Khung toàn một màu sáng (mọi điểm đọc cùng một màu, chênh không quá 12) chưa phải hình của game: đó là nền của cửa
  sổ lúc game chưa vẽ. Ngày 06/10 (bản 0.1.20), cửa sổ xám của một game KiriKiri bị tính là "đã hiện hình", nên khi
  game treo đen lúc vào toàn màn hình, 5 phút liền app không hỏi.
- App hỏi khi màn hình đen 3 lần đọc liền nhau (6 giây), sau 20 giây kể từ lúc mở game. Game thường mở chậm thì thời
  gian chờ là lần mở trước cộng 10 giây (`AgvnStartTimes`). App chỉ canh trong 1 phút sau thời gian chờ.
- Game còn đang nạp dữ liệu thì lần đọc đen không tính, và 1 phút canh tính từ lúc game nạp xong: RAM của app và game
  tăng, hoặc game đọc bộ nhớ máy, từ 20 MB trở lên trong 15 giây gần nhất (`AgvnStillLoading`), hay game mở từ 5 tệp mỗi
  giây (`AgvnFileLoad`). Nạp lúc hình đang hiện (game sang cảnh mới) thì không làm thời gian canh dài thêm.
  Quá 10 phút thì app hỏi, dù game còn nạp. Ví dụ ngày 05/10: Lg Light (Unity) trên máy
  Mali-G925 đen trong lúc RAM tăng 150–300 MB mỗi 10 giây, rồi bị tắt vì hết RAM. Bản 0.1.17 đề nghị nó màn hình
  1920×1080 lúc 22 giây, mà màn hình lớn hơn chỉ tốn RAM hơn.
- Game đã hiện hình rồi mới đen (cảnh mờ dần, cảnh tối) thì app không hỏi. Game đã hiện một hộp thông báo
  (`trace:msgbox`) cũng vậy: game đang chờ người chơi bấm, hoặc đã lỗi ("Assertion failed!", "Tự sửa lỗi" đọc hộp này
  khi game tắt). Trừ khi Wine đã từ chối độ phân giải game xin: nhật ký Wine có dòng `display settings returned -2`. Khi
  đó app hỏi cả khi chưa thấy khung game. Dòng này và dòng hộp thông báo được nhớ suốt lần chơi, dù đã trôi khỏi 300
  dòng cuối của Wine.
- Không dùng `display mode not found` hay `NtUserEnumDisplaySettings Failed to query` làm dấu hiệu: hai dòng này (cùng
  `wined3d_output_get_mode Invalid mode_idx N`) là lúc game đọc hết danh sách độ phân giải, game DirectDraw/Direct3D nào
  cũng có. Số `index 0` trong dòng là phần còn lại sau khi đếm, không phải "chế độ đầu tiên".
- Màn hình đề nghị (`AgvnBlackScreenRules.bigger`): màn hình lớn hơn khổ game KiriKiri nếu biết khổ
  (`AgvnKirikiriScreen.larger`); cỡ chứa trọn khung game nếu khung lớn hơn màn hình; game KiriKiri chưa đọc được khổ (`-`): game đã
  vào toàn màn hình nên không nhỏ hơn màn hình, app đề nghị màn hình lớn hơn chính màn hình đang dùng (1280×720 thành
  1280×1024); nếu không thì cỡ kế tiếp trong 1280×720, 1600×900, 1920×1080. Màn hình đã là 1920×1080 thì app chỉ ghi
  vào nhật ký.
- Cỡ kế tiếp chỉ được đề nghị khi Wine đã từ chối độ phân giải game xin. Game đen mà không có dấu hiệu nào ở trên là
  game đang tải, hoặc khung hình của game không lên được màn hình. Màn hình lớn hơn không chữa được cả hai, nên app
  không hỏi, chỉ ghi vào nhật ký "… khung game <cỡ>: không hỏi".
  - Ví dụ ngày 05/10: Legend Cleaner (Unreal) trên máy Mali-G610 đen màn hình vì đang tải, rồi bị tắt vì hết RAM. Khung
    game là 711×400 trên màn hình 854×480, 1066×600 trên 1280×720 và 1440×720 trên 1600×900. Người chơi bấm đổi màn
    hình hai lần mà game vẫn đen.
  - Cũng ngày 05/10: Support Pregnancy School (Unreal) trên máy Mali-G615 (bản 0.1.17) đen cả màn hình 1280×720 sau 32
    giây, và thanh này đề nghị 1600×900. Game vào được khi người chơi bật "Đồng bộ khung hình" và "Tắt Present Wait",
    không nhờ màn hình lớn hơn.
- Game 32-bit chạy bằng WOWBox64 mà không hiện gì, trong khi một luồng của nó bận hết một nhân 10 giây liền: thanh đề
  nghị "Đổi bộ chạy phần 32-bit của game (sang FEXCore)" trước các cách dưới đây (`AgvnBox64Spin`, từ 29/12/2026).
  Đo trên POCO: chương trình 32-bit gặp lỗi truy cập bộ nhớ mà không tự bắt thì WOWBox64 0.4.2 không tắt được nó. Một
  luồng quay ở 99% một nhân, màn hình đen mãi, với cả mười cách đặt đã thử (bốn preset, WAIT, SAFEFLAGS, STRONGMEM,
  X87DOUBLE, FORWARD). FEXCore tắt chương trình đó với mã 0xC0000005, và "Tự sửa lỗi" đọc được mã này. Game như vậy chưa
  có cửa sổ nào cũng được hỏi. Thanh không mời cách này khi nó đã thử mà không giúp, hay khi WOWBox64 vừa được thử vì
  game lỗi trên FEXCore. Người chơi tự báo "Màn hình đen dù game vẫn chạy" thì cách này đứng sau "bản 64-bit của game".
- Game DirectX (DXVK) đen mà không có màn hình nào để đề nghị, và chưa bật cả hai mục trên: thanh đề nghị "Bật Đồng bộ
  khung hình" (`AgvnPresentSync`). Bấm thì cài đặt đồ họa của game có `syncFrame=1` và `disablePresentWait=1`, rồi "Mở
  lại game ngay". Người chơi tắt lại được trong cài đặt game. Bản 0.1.18 tự bật hai mục này cho mọi game DirectX trên
  máy dưới 9 GB RAM không dùng Turnip, nên cả game vẫn chạy tốt cũng mất khung hình. Bản sau chỉ đề nghị khi game đen.
  - Từ 29/12/2026, bấm là bắt đầu một lần thử của "Tự sửa lỗi" cho lỗi "Màn hình đen dù game vẫn chạy": lần mở sau app
    hỏi còn lỗi không, không giúp thì trả cấu hình về. Cách này đã thử từ lần chạy tốt gần nhất, hoặc đã làm game tự
    tắt, thì thanh không đề nghị lại. Trước đó, bấm "Vẫn còn lỗi" xong thì lần mở sau thanh lại mời đúng cách vừa thử.
- Game chạy Proton 10 vẫn đen khi "Đồng bộ khung hình" đã bật, đã thử (hay không có gì để đề nghị): thanh đề nghị "Chạy
  bằng Wine cũ (Proton 9)" (từ bản 0.1.40, `AgvnFixes.wineOld`). Bấm thì game về container Proton 9 ở lần mở sau, cùng save
  trong thư mục Windows (`AgvnGameMove`), và Proton 10 không được đề nghị lại cho game đó. Game đã đi lên từ một Wine khác
  thì về đúng Wine đó, và thanh nói vậy (sau bản 0.1.148). Phiếu ngày 12/10: Xung Đột Bại
  Đức (HaitokunoShoudou.exe, DirectX 11, khung 854×480 kín màn) trên Galaxy S20 FE (Adreno 650), bản 0.1.38, chạy Proton
  10: chỉ vẽ 2 khung rồi đen; bật đồng bộ khung hình, đổi Đồ họa, đổi DXVK 1.10.3 đều không giúp, và từ lần mở thứ hai
  thanh không hỏi gì nữa. Không đưa vào "Tự sửa lỗi" cho lỗi người chơi báo: vòng thử ở đó trả cấu hình về nếu không giúp,
  mà chuyển Wine thì không trả về được (`AgvnRepairTest`).
- Game có "Chạy nhẹ" mà đang chạy bằng Windows (RPG Maker, game trang web, Godot, Ren'Py 6/7): khi không có màn hình nào
  để đề nghị, thanh mời "Chạy nhẹ" trước hai cách trên (`AgvnFixes.light`, từ 29/12/2026), vì nó không qua Wine. Điều
  kiện như trong "Tự sửa lỗi". Game Ren'Py được hỏi vẽ bằng ANGLE trước, vì cách đó giữ nguyên file lưu. Bấm là bắt đầu
  một lần thử của "Tự sửa lỗi"; không đỡ thì app trả lại và thanh không hỏi cách đó nữa. App đọc thư mục game ở luồng
  riêng, xong mới hiện thanh.
- Khung game lớn theo màn hình (xem trên) thì không được đề nghị màn hình cỡ khung nữa.
- Game vẽ bằng DisplayX với "Bỏ qua X11" thì app không hỏi: cửa sổ của game luôn đen dù game chạy tốt
  (`AgvnBlackScreenRules.held`, xem mục "Game đã hiện hình" ở trên).
- Lúc app dừng game (người chơi rời app hoặc tắt màn hình, hay bấm nút tạm dừng ⏸ ở thanh bên), app không đọc hình,
  và khoảng đó không tính vào thời gian chờ và thời gian canh (`AgvnGamePause`). Trước đây, game đang đen lúc tải mà
  người chơi sang app khác thì quay lại có thể gặp ngay thanh "Màn hình game vẫn đen".

Thanh "Màn hình game vẫn đen" có ba nút: cách sửa, như "Đổi màn hình game thành <cỡ>", "Chạy nhẹ" hoặc "Bật Đồng bộ
khung hình" (rồi "Mở lại game ngay"), "Chờ thêm" (không hỏi lại trong lần chơi này), và "Để vậy, không hỏi lại"
(`agvnBlackScreen`: 0 trong lối tắt).
Game đã chọn "Để vậy, không hỏi lại" vẫn được canh: `su-kien.txt` vẫn ghi "Màn hình đen sau … giây …", chỉ không hiện
thanh. Hết thời gian canh mà khung vẫn đen và app không hỏi (game đã hiện hình trước đó, hoặc đã hiện hộp thông báo),
`su-kien.txt` ghi "Màn hình đen tới giây …, khung game …: không hỏi, <lý do>". `tom-tat.txt` của phiên chơi ghi "Màn hình
đen sau … giây".

## Game KiriKiri: màn hình lớn hơn khổ game

Khổ game KiriKiri nằm trong `system/Config.tjs` (`;scWidth = 1280;`, `;scHeight = 720;`). `AgvnKirikiri` đọc file này ở
đúng chỗ game đọc: gói vá mới nhất (`patch3.xp3`, `patch2.xp3`, `patch.xp3`), `data.xp3`, thư mục `data` chưa đóng gói,
rồi các gói `.xp3` khác (gói nhỏ trước, tối đa 6 gói). `AgvnXp3` đọc gói XP3 theo cách của krkr2: chỉ mục thường hoặc
nén zlib, bản 2 có "cushion", file nén hoặc không. `AgvnTjsText` đọc chữ: UTF-16, UTF-8, Shift-JIS, và dạng riêng của
KiriKiri (`FE FE 0/1/2 FF FE`). Game mã hóa gói thì app không đọc được khổ game, và mọi thứ giữ như cũ.

KAG3 vào toàn màn hình ngay khi mở nếu màn hình **không lớn hơn** khổ game, kể cả khi bằng (`system/MainWindow.tjs`:
`if(System.screenWidth <= scWidth && System.screenHeight <= scHeight)`). Toàn màn hình DirectDraw (chế độ độc quyền)
treo đen trong Wine: ngày 06/10 (bản 0.1.20), game 1280×720 trên màn hình 1280×720 treo ở `ddraw_set_cooperative_level`
(`DDSCL_ALLOWREBOOT`), tiến trình game ngủ, CPU không chạy. Cùng game trên màn hình 1280×1024 chạy trong cửa sổ, vẽ
bình thường. Wine không thiếu độ phân giải: trong màn nền ảo, Proton 9 liệt kê 9 cỡ cho mỗi độ màu, có cả cỡ màn hình
(`desktop_update_display_devices`); game vẫn treo khi vào toàn màn hình. Chỗ treo nằm trong Wine, cần nhật ký
`+ddraw,+d3d,+win,+x11drv` để tìm. Trong lúc chờ, game KiriKiri luôn được màn hình lớn hơn nó (`AgvnKirikiriScreen`):

- Màn hình đang dùng không nhỏ hơn khổ game ở chiều nào và lớn hơn ở ít nhất một chiều: giữ nguyên.
- Nếu không: cỡ đầu tiên trong 640×480, 800×600, 1024×768, 1280×1024, 1600×1200, 1920×1440, 2560×1920 có chiều ngang
  không nhỏ hơn game và chiều dọc hơn game ít nhất 64 điểm ảnh (chỗ cho thanh tiêu đề, thanh menu và viền cửa sổ). Ví
  dụ: game 1280×720 hoặc 1280×960 → 1280×1024; 800×600 → 1024×768; 1024×768 → 1280×1024; 1600×900 → 1600×1200.
- Áp dụng khi thêm game (hộp xem trước, phần "Chi tiết", ghi "Độ phân giải: 1280x1024 (lớn hơn khổ game, để game chạy trong cửa sổ,
  không treo màn đen)"), khi đổi mức "Đồ họa" (và cách sửa "Đổi Đồ họa sang …"), và mỗi lần mở game: lối tắt cũ đang để
  màn hình bằng khổ game được nâng lên và lưu lại (`adb logcat -s AGVN`: `KiriKiri game 1280x720: screen 1280x720 ->
  1280x1024`).
- Game chạy trong cửa sổ nên khung nhỏ hơn màn hình: "Vừa màn hình" phóng khung lên cả màn hình điện thoại (xem trên).
- Khổ game lưu trong lối tắt (`agvnGameSize`; `-` nếu không đọc được). Game KiriKiri đã thêm từ trước thì app đọc khổ ở
  lần mở đầu tiên (màn hình được nâng từ lần mở sau). Thanh "Màn hình đen" dùng khổ này để đề nghị.
- Trong game, bấm F4 hoặc mục "Toàn màn hình" thì game vẫn treo như trên, cho tới khi Wine được sửa.

## Phim trong game không phát được (game Windows)

Ngày 06/10 (bản 0.1.20), một game KiriKiri đứng chờ phim mở đầu (WMV3, tức Windows Media Video 9, 1280×720 trong
ASF) 4 phút 30 giây. Wine của app (`proton-9.0-arm64ec`) đưa phim cho bộ giải mã của GStreamer (`avdec_wmv3`) mà thiếu
phần đầu chuỗi (`codec_data`, nằm sau `VIDEOINFOHEADER` hoặc trong `MF_MT_USER_DATA`). Bộ giải mã từ chối mọi khung:
`Subclass refused caps` và `Failed to push transform input, error -4` lặp hàng trăm lần mỗi giây. Wine không báo lỗi
cho game (không có `EC_ERRORABORT` hay `EC_COMPLETE`), nên game chờ mãi.

Gốc lỗi nằm ở `mfplat` của Proton 9: `MFInitMediaTypeFromVideoInfoHeader` (`dlls/mfplat/mediatype.c`) chuyển kiểu phim
của DirectShow sang Media Foundation mà bỏ phần sau `VIDEOINFOHEADER`, nên `MF_MT_USER_DATA` trống. Proton 10 và 11
chép phần đó sang, nên phát được (GameHub dùng Proton 11). Vì vậy app có Wine thứ hai, Proton 10 (xem "Hai bản Wine"
bên dưới).

App canh lỗi này cho mọi game (`AgvnMovieWatch`, `AgvnMovieRules`):

- Tắt "Bật debug Wine" thì GStreamer không in gì (winegstreamer chỉ đặt `GST_DEBUG` khi kênh gstreamer của Wine bật).
  App đặt `GST_DEBUG=WINE:2,videodecoder:2`: chỉ cảnh báo của bộ giải mã phim và của winegstreamer. Người chơi tự đặt
  `GST_DEBUG` trong biến môi trường thì app giữ của người chơi.
- Từ 100 dòng từ chối trở lên trong 5 giây, kéo dài ít nhất 1 giây: phim không phát được. `su-kien.txt` ghi "Phim
  trong game không phát được: WMV3 1280x720 …" (định dạng đọc từ dòng caps Wine in ra), và dòng trên góc phải đổi
  thành "Phim trong game không phát được (0:12)".
- Game đang chạy Proton 9: thanh có thêm "Chạy lại bằng Wine mới" (đứng đầu). Bấm thì app cài Proton 10 (chỉ lần đầu,
  dòng góc phải ghi "Đang cài Wine mới (Proton 10), chỉ lần đầu: …%"), rồi game tắt và tự mở lại trên Proton 10, save
  trong thư mục Windows đi theo (xem "Hai bản Wine"). Game đã từng hỏng trên Proton 10 và được đưa về thì không có nút
  này nữa.
- Thanh "Phim trong game không phát được" có "Bỏ qua phim" và "Chờ thêm". "Bỏ qua phim" nhấp chuột giữa khung game;
  2,5 giây sau phim vẫn kẹt thì gửi phím Esc. `su-kien.txt` ghi "Bỏ qua phim: được, bằng nhấp chuột" (hoặc "phím Esc"),
  hoặc "Bỏ qua phim: không được". Không được thì lối tắt nhớ (`agvnMovieSkip`: 0), lần sau thanh chỉ báo lỗi, không
  đề nghị bỏ qua nữa.
- Phim ngừng lỗi 10 giây rồi một phim khác lỗi: app báo lại.
- Phim đã hết mà game vẫn chờ (`AgvnMovieOver`, sau bản 0.1.148, chưa thử máy): ngày 26/12/2026 một game Artemis
  (64-bit, Proton 9) phát xong phim logo WMV3 dài 4 giây rồi cứ vẽ lại đúng một hình, người chơi bấm 25 lần không qua.
  - Wine chỉ báo game hết phim khi mọi luồng của phim (hình, tiếng) đã hết; lần đó có luồng không hết. Bộ giải mã không
    từ chối khung nào nên cách nhận ra ở trên không thấy gì, và Wine không in độ dài của phim.
  - App nhận ra khi cả ba điều này kéo dài 10 giây: game còn giữ phim mở mà các luồng phát phim (`multiqueue…`, `av:…`)
    không làm gì nữa; hình đứng yên; người chơi bấm từ 5 lần. Phim đang phát hay lặp, game đang nạp, game đổi hình khi
    bấm: không tính.
  - Thanh "Phim đã hết mà game vẫn chờ" có "Bỏ qua phim" (đứng đầu), "Chạy lại bằng Wine mới" (game ở Proton 9) hoặc
    "Chạy lại bằng Proton 11" (game ở Proton 10), và "Chờ thêm". `su-kien.txt` ghi "Phim trong game đã hết mà game vẫn
    chờ: …", rồi "Bỏ qua phim: …" như trên.
  - Game bật "Bỏ qua X11" (trình vẽ DisplayX) thì không nhận ra được, vì khung hình không đi qua app.
  - **Test:** `AgvnMovieOverTest`.

Nhật ký Wine không còn phình vì dòng lặp (`AgvnLogRepeats`): dòng nào đã ghi trong 5 giây qua (bỏ qua giờ, luồng và
địa chỉ `0x…`) thì không ghi lại, mỗi giây ghi một dòng "[AGVN] ×N nữa: …". Quá 64 MB thì ngừng ghi, kèm một dòng báo.
300 dòng cuối của Wine (`wine-cuoi.txt`, và chỗ "Tự sửa lỗi" đọc) cũng gộp dòng lặp ("[AGVN] ×N dòng lặp lại"), nên
phim lỗi không đẩy các dòng khác ra ngoài. Chỉ gộp khi giữa hai dòng được ghi có hơn 4 dòng lặp; từ 4 dòng trở xuống thì
ghi đủ. Bản 0.1.21 gộp cả một dòng: danh sách extension Vulkan của DXVK (mỗi extension kèm dòng "extension supported :
1") thành ra "VK_EXT_hdr_metadata", "[AGVN] ×1 dòng lặp lại". Dòng lặp ở cuối lần chơi cũng được ghi.

## Hai bản Wine: Proton 9 và Proton 10

App có hai bản Wine. Mỗi bản có môi trường chạy (container) riêng, vì Wine gắn với container:

- **Proton 9** (`proton-9.0-arm64ec`, có sẵn từ trước): container đầu tiên. **Game mới thêm vào đây theo mặc định**
  (`AgvnImportDialog`, `AgvnWine10.forImport`; quyết định của anh Sơn ngày 15/10/2026, từ bản 0.1.45). Game .NET cũng
  cần Proton 9: Proton 10 và 11 cần Wine Mono 10.4.1, app mới chỉ có 9.3.1 (xem "Game .NET (Wine Mono)" bên dưới).
- **Proton 10** (`Proton-10.0-4-arm64ec-9`, `AgvnWine10`): container "AGVN Proton 10". Nó phát được phim WMV3 mà Proton
  9 không phát được, nên app chỉ đề nghị khi phim của game không chạy ("Chạy lại bằng Wine mới", `AgvnMovieWatch`).
  - Từ 0.1.21 đến 0.1.44, game mới vào Proton 10 theo mặc định. Game đã thêm trong thời gian đó vẫn ở Proton 10; app
    không tự chuyển game đang chạy tốt. Game lỗi trên Proton 10 vẫn được "Tự sửa lỗi" và thanh màn hình đen đề nghị
    "Chạy bằng Wine cũ (Proton 9)".
  - Gói `proton-10.0-4-arm64ec.wcp` nằm trong APK (thêm khoảng 114 MB). Lần đầu cần (bấm "Chạy lại bằng Wine mới"), app
    giải nén vào `files/contents/Proton/10.0-4-arm64ec-9` như một gói `.wcp` người chơi tự cài, rồi tạo container "AGVN
    Proton 10". Mất khoảng 1 phút, cần trống khoảng 900 MB. Dòng góc phải báo tiến độ.
  - App bỏ các file không dùng tới: thư viện tĩnh `.a` (không thì mỗi container chép thêm vào `system32`), và các thư
    viện Wayland/Mesa trong `lib/` cùng `share/vulkan` (app vẽ qua X11, `lib/` không nằm trong đường dẫn thư viện). Còn
    khoảng 394 MB thay vì 553 MB.
  - Không cài được (thiếu chỗ) thì game mới vào Proton 9 như trước.
  - **Bản 9 bỏ qua ngôn ngữ của game**: nó chỉ đọc `LC_ALL` khi libc không có locale, mà Android luôn trả "C.UTF-8", nên
    mọi game chạy như trên máy tiếng Anh. Vì vậy (sau bản 0.1.148, `AgvnWine10.ignoresLanguage`) game ở đó bị chữ lạ
    không còn được mời "Chạy game bằng tiếng Nhật" hay "tiếng Trung", hai cách không đổi được gì, mà được mời Proton 11.
- **Nhiều bản dựng của một Wine** (`AgvnWineBuild`, sau bản 0.1.148). Số cuối của tên Wine là số bản dựng
  (`Proton-10.0-4-arm64ec-9`). Trước đây app chỉ biết đúng một tên, nên đổi gói là game ở gói cũ bị coi như ở Proton 9. Giờ
  mỗi bản dựng có container riêng và cùng nằm trên một máy. Game ở bản cũ ở yên đó; khi nó gặp lỗi mà Wine khác có thể
  chữa, "Tự sửa lỗi" mời "Chạy bằng bản Proton 10 mới hơn (phải tải thêm)". Hiện app chưa mời bản mới nào: xem "Bản mới
  hơn, chưa bật" trong [`thanh-phan-tai-khi-can.md`](./thanh-phan-tai-khi-can.md).
- **Chuyển game giữa hai bản** (`AgvnGameMove`): app ghi `agvnMoveTo` vào lối tắt, và lần mở sau, trước khi đọc game,
  app chuyển lối tắt sang container kia: file lối tắt, biểu tượng, save trong thư mục Windows (`AgvnSaveLocations`,
  phần `profile/`) và PlayerPrefs của Unity (`AgvnSavePrefs`). Thư mục game không đổi, save nằm trong đó giữ nguyên. Chuyển
  lúc mở chứ không lúc đang chơi, vì game đang chạy ghi lại cài đặt vào file của nó khi tắt. App chuyển ở luồng nền, có hộp
  "Đang xử lý save…", xong mới mở màn chơi (`AgvnGameMove.prepare`, bước cuối của `PreLaunchCheck`). Mở từ biểu tượng ngoài
  màn hình chính hay Big Picture cũng vậy: màn chơi gọi `AgvnStartCheckActivity` trước khi mở gì khác, nên biểu tượng ghim
  từ trước cũng được kiểm như mở từ thư viện, mỗi lần mở một lượt. `Engine.ini` của game Unreal được ghi sau khi chuyển, ở
  container game sẽ chạy. `agvnMoveTo` chỉ được xóa
  khi chuyển xong, nên app bị tắt giữa chừng thì lần mở sau làm lại. Save không chép được đủ (máy hết chỗ trống) thì không
  chuyển: game chạy tiếp ở chỗ cũ, app báo, và cách sửa đó không tính là đã thử. Bên kia đã có save của game thì save nào
  mới hơn được giữ, và trước khi thay save cũ hơn app cất tất cả vào file `<game>_truoc-khi-chuyen_<giờ>.zip`. Mới hơn
  chưa chắc là đi xa hơn (khách có thể đã chơi lại từ đầu), nên có thay thì app báo và chỉ đường lấy lại: "Save của
  game", rồi "Khôi phục" ở bản "Giữ lại trước khi chuyển sang Wine khác". Hộp hỏi ghi giờ của save mới nhất trong bản giữ
  và nhắc khi save đang có mới hơn.
- **PlayerPrefs của game có tên chữ Nhật, Trung** (`AgvnSavePrefs`, dùng cho chuyển Wine, xuất, nhập và khôi phục save):
  Wine ghi chữ ngoài ASCII trong `user.reg` thành `\x30bb`. App đọc và ghi đúng dạng đó, chỉ đụng các dòng của game, và
  giữ file cũ ở `user.reg.agvn-before`. Khoá của game lấy từ hai tên trong `app.info`; game Unity không có file này thì
  app không mang PlayerPrefs theo được và báo cho người chơi.
- **Bản mới của một game đã có** (`AgvnGameVersions`, từ bản 0.1.33). Phiếu ngày 08/10/2026: khách nhập bản mới AGVN
  phát hành của một game (thư mục mới, như `…-v0.7.6-VIET-…`) thì mất save, và lần mở đầu tải rất lâu.
  - Vì sao: thư viện chỉ nhận ra một game qua thư mục của nó. Bản mới bị coi là game mới nên vào container Proton 10,
    còn bản cũ ở container Proton 9. Save trong thư mục Windows của container cũ (Unity `LocalLow` và PlayerPrefs, Unreal
    `SaveGames`, Ren'Py `AppData`) không có ở container mới. Container đó cũng chưa có cache shader của game.
  - Cách sửa: khi thêm game, nếu thư viện có bản khác của cùng game thì bản mới vào đúng container của bản cũ. Save
    ở đó dùng chung luôn, như cài bản mới trên PC. Save nằm trong thư mục game cũ (RPG Maker, Ren'Py, KiriKiri...,
    `agvn-page-save.json` của game Tyrano, NW.js, Electron) và
    save Ren'Py 6/7 Chạy nhẹ trong thư mục của app được chép sang chỗ của bản mới, nhưng chỉ khi chỗ đó ở bản mới
    chưa có save nào; save của bản mới không bao giờ bị ghi đè. Thêm xong, app nói đúng chuyện đã xảy ra với save: hai
    bản dùng chung, đã chép sang, hay còn nằm ở bản cũ (bản mới có sẵn save riêng) kèm cách chuyển, để người chơi không
    xóa bản cũ rồi mất save. Save được chép bằng `AgvnSaveCopy`: so đủ dung lượng từng file, giữ ngày giờ của nó
    (nhiều game mở "Chơi tiếp" theo file mới nhất), và chép không đủ thì không để lại file nào ở bản mới, app báo để
    người chơi chuyển lại bằng "Xuất save".
  - Cùng game: trùng tên file exe, và với Unity thì trùng hãng và tên game trong `app.info` (Unity lưu save theo hai tên
    này). Game khác thì so tên game đã bỏ số phiên bản (`v0.7.5`, `1.044`). Số của phần tiếp theo ("Game 2") được giữ
    lại, nên không bị nhầm với phần trước.
  - Khách đã nhập bản mới trước khi có bản sửa này: save vẫn còn ở bản cũ. Trong thư viện, menu ⋮ của bản cũ →
    "Xuất save", rồi menu ⋮ của bản mới → "Nhập save" và chọn file .zip vừa xuất (có cả PlayerPrefs của Unity).
- **Đường lui:** game chạy Proton 10 mà "Game bị lỗi và tự tắt" hoặc "Game tắt ngay sau khi mở": "Tự sửa lỗi" có "Chạy
  bằng Wine cũ (Proton 9)". Bấm thì game về Proton 9 ở lần mở sau, và Proton 10 không được đề nghị cho game đó nữa
  (`agvnNotWine10` giữ số bản dựng đã thử: bản mới hơn vẫn được mời). Game về đúng container nó đã đi ra
  (`agvnWine10From`, `agvnWine11From`); container đó không còn thì về Proton 9.
- **Tiếng WMA trên Proton 10 và 11** (của phim WMV, của game XAudio2; sau bản 0.1.148, chưa thử máy): hai bản này hỏi
  "Proton audio converter" của Steam trước bộ giải mã của FFmpeg. Bộ đó chỉ phát thứ Steam đã chuyển mã sẵn nên không
  khởi động được trong app, và bộ giải mã WMA của Wine (`wmadmod`) không thử bộ nào khác. Proton 9 bỏ hẳn nó nhờ
  `PROTON_AUDIO_CONVERT=0`, hai bản mới không đọc biến này. App xếp FFmpeg lên trước (`GST_PLUGIN_FEATURE_RANK`,
  `AgvnWine10.WMA_RANKS`); biến người chơi tự đặt vẫn được giữ.
- **`winedmo`** (cách đọc AVI, WAV, MP3 mới của Media Foundation) không nạp được ở cả hai bản Wine mới: tệp của Proton
  10 dựng thiếu phần FFmpeg, tệp của Proton 11 cần FFmpeg 8 mà imagefs có 7.1.1. Khi đó Wine chỉ báo `Failed to init
  unixlib`, game không sập, phim vẫn qua winegstreamer như Proton 9. Cách thay tệp này: [`proton-11.md`](./proton-11.md).

## Game .NET (Wine Mono)

Game hay trình mở game viết bằng .NET (C#) cần Wine Mono, bộ chạy .NET của Wine. Proton 9 đi kèm app không có sẵn bộ
này, nên trước đây Wine đóng các chương trình đó ngay khi mở (`Wine Mono is not installed`). Ví dụ ngày 05/10:
"Yarisutemesubuta Cheat02" trên máy Adreno 610 mở `YARISUTEMESUBUTA + AGVN.exe`, một chương trình .NET, và tắt ngay
cả ba lần.

- App kèm sẵn Wine Mono 9.3.1 (`AgvnWineMono`), đúng bản `mscoree.dll` của Proton 9 tìm. Đó là file gốc của Wine
  Mono, `wine-mono-9.3.1-x86.tar.xz` (44 MB): bản dựng app tải nó từ GitHub và kiểm SHA-256 theo
  `scripts/agvn/pins.txt`.
- App chỉ giải nén (235 MB) cho game cần nó:
  - lúc mở game, nếu file chạy là chương trình .NET (đầu file `.exe` có phần CLR);
  - hoặc khi người chơi bấm "Cài .NET cho game (Wine Mono…)" trong hộp "Game cần .NET", dành cho trình mở game
    (không phải .NET) mở tiếp một chương trình .NET. Nút này lưu `agvnWineMono` = 1 trong lối tắt, và lần mở sau app
    giải nén.

  Game khác không tốn chỗ hay thời gian. Lúc giải nén, màn hình khởi động ghi tiến độ, ví dụ "Đang cài .NET cho game,
  chỉ lần đầu: 40%".
- Wine Mono nằm trong thư mục của Wine: `imagefs/opt/proton-9.0-arm64ec/share/wine/mono/wine-mono-9.3.1`. Đây đúng là
  chỗ bản dựng Proton của Valve đặt nó, và `mscoree.dll` tìm ở đó qua `WINEDATADIR`. Mọi game dùng Wine đó đều thấy,
  nên chỉ giải nén một lần. Nếu app cài lại phần hệ thống (thư mục `opt` bị xoá), lần mở game .NET sau giải nén lại.
- App chỉ cài đúng bản mà `mscoree.dll` của Wine game đang dùng tìm. Wine cần một bản app không có thì app không cài, và
  `su-kien.txt` ghi bản Wine đó cần.
- **Proton 10 và Proton 11 cần Wine Mono 10.4.1** (đọc trong `mscoree.dll` của gói đang dùng và trong mã nguồn của các bản
  dựng mới hơn). Gói đó đã chuẩn bị, chưa bật: "Bản mới hơn, chưa bật" trong
  [`thanh-phan-tai-khi-can.md`](./thanh-phan-tai-khi-can.md). Trong lúc chưa bật (sau bản 0.1.148):
  - "Tự sửa lỗi" và thanh phim không mời game .NET sang Proton 10 hay 11 (`AgvnWineMono.staysOnNine`). Trước đó game C#,
    Bakin, XNA nhận lời mời này thì tắt ngay khi mở, và hộp "Game cần .NET" không có đường về.
  - Game .NET đang ở Proton 10 hay 11: hộp "Game cần .NET" có "Chạy bằng Wine cũ (Proton 9)".
- App giải nén vào một thư mục tạm rồi mới đổi tên, nên lần giải nén dở (máy hết chỗ) không bị coi là đã cài. Máy còn
  dưới 288 MB trống thì app không giải nén, và báo cần bao nhiêu chỗ.
- `su-kien.txt` của phiên chơi ghi "Đã cài Wine Mono 9.3.1 cho game cần .NET (… s)" hoặc "Game cần .NET: đã có Wine
  Mono 9.3.1".
- Chương trình .NET 32-bit (thường gặp nhất, kể cả "AnyCPU" ưu tiên 32-bit) chạy qua FEX bằng `libmono-2.0-x86.dll`.
  Chương trình .NET 64-bit, hoặc "AnyCPU" không ưu tiên 32-bit, chạy dạng 64-bit và cần `libmono-2.0-x86_64.dll`
  (mã x86-64, chạy giả lập). Cả hai chưa thử trên máy thật. Wine không nạp được thì hộp hỏi là "Wine chưa chạy được
  phần .NET của game".

### Game .NET 5 trở lên

Game MonoGame hay FNA đời mới, Godot 4 viết bằng C#, hay game Unity có BepInEx 6 mang theo .NET của chính nó, không
dùng Wine Mono. "Thêm game" đặt sẵn một biến cho game mới thêm (`AgvnDotNetCore`, sau bản 0.1.148):

- `DOTNET_SYSTEM_GLOBALIZATION_USENLS=true`: .NET 5 trở lên hỏi `icu.dll` của Windows về ngôn ngữ, và tự tắt nếu thiếu
  một hàm. `icu.dll` của Wine chỉ trỏ tới `icuuc68.dll` và `icuin68.dll`, mà không bản Wine nào của app có hai file đó.
  Có biến này, .NET dùng hàm ngôn ngữ của chính Windows, thứ Wine có đủ. Game mang theo bộ ICU
  riêng (`icuuc*.dll`) thì giữ bộ đó.

Đo trên POCO F8 Pro ngày 29/12/2026 (Proton 9, FEX 2601, chương trình mẫu .NET 8): mở và chạy đúng, có hay không có biến
này. `DOTNET_EnableWriteXorExecute=0`, thứ nhiều nơi khuyên cho máy giả lập, thì KHÔNG đặt: .NET dịch mã chậm đi khoảng
2,4 lần (394–436 ms so với 167–177 ms, mỗi bên ba lượt).

App nhận ra game kiểu này theo dấu .NET để trong file `.exe`, hoặc theo `coreclr.dll` ở cạnh file chạy hay ở một thư mục
con. Giá trị trong `agvn-profile.json` của game được ưu tiên. Biến nằm trong biến môi trường của game nên sửa hay xoá
được. Game đã có trong thư viện giữ nguyên biến của nó; "Về cấu hình gốc" đặt biến này vào.

## Nhật ký: game gì, có mod không

Từ bản 0.1.27, dòng đầu của `su-kien.txt` nói game nào đang chạy (`AgvnGameFacts`): file exe, engine app nhận ra, các
file `.dll` cạnh exe và thư mục mod (`BepInEx`, `MelonLoader`, `ue4ss`). Ví dụ: `Game: Rina.exe · engine UNITY · DLL
cạnh exe: GameAssembly.dll, UnityPlayer.dll, winhttp.dll · mod: BepInEx`. App cũng chép nhật ký của các bộ nạp mod:
`BepInEx/LogOutput.log`, `MelonLoader/Latest.log`, `ue4ss/UE4SS.log` (cạnh exe), như nhật ký engine.

Lý do: hai nhật ký gửi về ngày 07/10/2026 (máy HONOR AAK-AN00) không đủ để biết game bị gì. Rina có `Player.log` của
Unity trống cả 5 lần chạy; chỉ biến `WINEDLLOVERRIDES` trong `moi-truong.txt` cho thấy cạnh exe có `winhttp.dll` (bộ
nạp BepInEx), mà nhật ký của BepInEx thì app chưa chép. Isekai NTR Inn không có nhật ký engine nào và không biết là
engine gì. Máy HONOR cũng không cho app đọc logcat (`logcat.txt` chỉ có một dòng mã hoá).

Từ bản 0.1.29, game app chưa biết engine, hay game có mod, có thêm các dòng sau dòng đầu:
- `Thư mục game: …`: mọi file và thư mục ở thư mục game, trừ `.dll` (đã có ở dòng đầu); file từ 1 MB có kèm cỡ;
- `Thư mục BepInEx: …` (hay `MelonLoader`, `ue4ss`): những gì thư mục mod có, kèm cỡ mọi file (`LogOutput.log
  trống`: BepInEx chưa ghi được gì);
- `File exe: …` (chỉ game chưa biết engine, `AgvnPeFacts`): 32 hay 64 bit; các DLL Windows file exe nạp (Direct3D 9
  hay 11, OpenGL, `quartz`/`mfplat` cho phim, `dsound`...); đóng gói (Enigma Virtual Box giữ cả game trong exe,
  game web thì lúc thêm app mời bung ra để "Chạy nhẹ", `AgvnWebPack`;
  SteamStub `.bind` cần Steam); dữ liệu nối sau exe (zip của LÖVE hay NW.js, PyInstaller, bộ cài NSIS...).

Từ bản 0.1.37, dòng thứ hai của `su-kien.txt` là đường dẫn app mở game từ đó: `File chạy:
/storage/emulated/0/…/Lifeguard Holic.exe`. Dòng này có thêm `KHÔNG có file này trên máy` khi app không thấy file ở đó,
hoặc `ổ đĩa không rõ, app không kiểm được file` khi đường dẫn dùng ổ đĩa Windows mà container không có. Đường dẫn có chữ
ngoài ASCII (chữ có dấu, chữ Nhật...) thì dòng ghi các chữ đó: `winhandler.exe` của Winlator làm mất các chữ này, nên
game đó mở bằng `agvn-winhandler.exe` (xem "Thư mục game có dấu"). Lý do: ngày 10/10/2026, game "GAMEHUB" (Lifeguard
Holic, Unity) trên Xiaomi 23090RA98G hiện hộp "File not found." ngay khi mở, trong khi GameHub mở được game. Game chưa
hề chạy: không có nhật ký Unity, không có `AGVN-cheat.log`. Logcat lúc mở game đã mất vì người chơi vuốt tắt app, nên
nhật ký không cho biết app tìm file ở đâu.

`su-kien.txt` cũng ghi từng bước mở game mất bao lâu, tính bằng mili giây (`AgvnLaunchSteps`). Trước đó app chỉ nhớ tổng
thời gian, nên khách báo mở chậm thì nhật ký không nói chậm ở đâu. Mỗi số tính từ lúc bước trước xong (số dưới đây chỉ là
ví dụ):
- khi Wine vừa được chạy, phần của app: `Các bước mở game (ms): cấu hình 210 · màn hình 95 · file chạy, engine 180 · .NET,
  trình mở game 12 · DXVK, thành phần Windows 3 · menu Start, ổ đĩa 9 · registry, phông 140 · driver đồ họa 25 · âm thanh,
  chế độ màn hình 14 · môi trường, nhật ký 160 · X server, âm thanh 40 · giả lập x86 2 · chạy Wine 60 · cộng 950`;
- khi game lên hình, phần của Wine và của game: `Game đã lên, tính từ lúc chạy Wine (ms): cửa sổ đầu tiên 4000 · khung hình
  đầu tiên 9000`. Cả hai là của game; trước 29/12/2026 đó là màn nền của Wine, nên game nào cũng ghi dưới 1 giây.

Cùng lúc đó app bỏ ba việc thừa ở mỗi lần mở: chạy `ldd` rồi chờ nó dù không ai đọc kết quả; chép lại `libfakeinput.so`
(0,9 MB) dù không đổi (`AgvnLibCopy`); ghi lại cả `user.reg` cho từng giá trị đã có sẵn (`WineRegistryEditor`).

Khi game Windows kết thúc, `su-kien.txt` có thêm dòng `Phút cuối của game (mỗi 5 giây): FPS …; luồng bận nhất (% một
nhân) …; GPU (%) …` (`AgvnSlowWatch.lastMinute`). App vốn đo các số này mỗi 5 giây để biết game chậm; giờ app đo suốt
cả phiên (trước đây dừng sau lần hỏi "Game chậm") và ghi phút cuối. Nếu cuối phút đó game không vẽ khung nào, dòng
có thêm "không vẽ khung nào trong N giây cuối". Đọc dòng này:
- FPS vẫn đều: game vẫn vẽ; cảnh không đi tiếp (đợi phím, đợi chạm, kẹt logic);
- FPS 0, một luồng bận gần 100%: game đang làm việc mà không vẽ (đang tải, tạo file lần đầu, hay vòng lặp);
- FPS 0, không luồng nào bận: game đang đợi một thứ không đến (đứng hẳn).

FPS ở dòng này đếm cả khung hình game vẽ vào cửa sổ lẫn khung hình Vulkan, OpenGL game đưa ra qua Present (DXVK,
VKD3D, Godot, NW.js...). Trước bản 0.1.41 chỉ có loại đầu được đếm, nên game DXVK chạy đều vẫn bị ghi "FPS 0 0 0;
không vẽ khung nào". Dòng "Đang khởi động" cũng vậy: nó chỉ tắt khi game vẽ vào cửa sổ, nên game DXVK đã vào menu vẫn
còn dòng này. Ví dụ ngày 14/10/2026: Legend Cleaner (Unreal) trên LG LM-V510N (Adreno 640) lần đầu mở mất hơn 1 phút
ở màn hình đen, rồi menu chạy 25 FPS mà dòng vẫn ghi "Đang khởi động 3:16". Từ bản 0.1.41 cả hai đếm khung hình đưa
ra qua Present (`AgvnInputHold.onGameFrame`). Từ 29/12/2026 dòng "Đang khởi động" không tắt theo màn nền của Wine nữa
(trước đó nó hay tắt sau 4 giây, lúc game chưa vẽ gì); nó cũng tắt khi cửa sổ game đã có hình mà cả Wine nghỉ 6 giây
liền: game đang chờ người chơi.

Lý do (bản 0.1.29): nhật ký thứ hai của Isekai NTR Inn và Rina (bản 0.1.28, cùng máy HONOR AAK-AN00, 07/10/2026) vẫn
không cho biết game bị gì. Cả hai đều thử đủ 3 cách, mỗi cách chạy thật 1–2 phút (sửa lỗi của bản 0.1.27 đã có tác
dụng), rồi người chơi vẫn báo đứng hình.
- **Isekai NTR Inn:** vẫn `engine UNKNOWN`, không có DLL cạnh exe, không có nhật ký engine; Wine không báo lỗi nào.
- **Rina:** `Player.log` của Unity trống cả 4 lần, và BepInEx chưa hề tạo `LogOutput.log`. Nhưng Wine báo
  `find_forwarded_export module not found for forward 'icuuc68.u_charsToUChars_68' used by …\icu.dll` ngay lúc mở game.
  Đó là .NET đang nạp ICU, nên runtime .NET mà BepInEx bản IL2CPP kèm theo đã chạy. Lỗi này không làm game dừng: .NET
  không có ICU thì dùng cách khác. Vậy game kẹt khi BepInEx đang khởi động, trước khi BepInEx và Unity ghi được dòng
  nhật ký nào. Vì thế mới có cách "Chạy không có mod".
- Cả hai: từ giây thứ 10, máy giới hạn nhân CPU mạnh nhất còn 45–66% (headroom 0,80–0,86).

Game HTML RPG Maker MV/MZ có ảnh mã hoá (`.rpgmvp`, `.png_`) bị thiếu, hoặc ngắn hơn 32 byte (16 byte đầu "RPGMV" và
16 byte khoá che): app đưa một ảnh trống, mã hoá bằng khoá của game (`data/System.json`), như ảnh `.png` bị thiếu
(`AgvnHtmlStandIn`, bản 0.1.36). Trước đó, file rỗng làm game dừng với "RangeError: Invalid typed array length: 16" ở
`Decrypter.decryptArrayBuffer` (Yarisutemesubuta trên OPPO CPH2127, 10/10/2026), còn file thiếu làm game dừng ở
"Failed to load". Tên các ảnh đó (5 ảnh đầu) nằm trong `app/chay-nhe.txt` của "Gửi nhật ký", cùng câu lỗi đầu tiên
của game, vì logcat của máy bận có khi chỉ giữ được vài chục giây.

Từ 29/12/2026 ảnh trống đó chỉ dành cho engine. Plugin tự dò tên ảnh (xin `pose-1`, không có thì vẽ `pose`) đã tưởng ảnh
trống là ảnh thật, nên cả nhân vật không hiện (báo cáo 26/12/2026, RPG Maker MZ). `html-pictures.js` xem ai xin:

- Bộ tải của engine: vẫn nhận ảnh trống, nên game thiếu ảnh thật vẫn không dừng.
- Plugin tự xin (`XMLHttpRequest`, `fetch`): trang ghi thêm header `X-Agvn-Tried`, app trả ảnh trống kèm mã 404. Plugin
  có xem mã thì dò tên tiếp theo như trên PC; plugin không xem mã thì vẫn có ảnh trống như trước.
- `bitmap.isError()` là `true` với ảnh trống khi plugin hỏi, còn khi chính engine kiểm thì không. `fs.readFileSync` một
  ảnh thiếu là ENOENT, giờ cả với tên mã hoá.
- **Đường lùi:** plugin làm game dừng vì được trả lời "không có" thì từ lần mở sau ảnh đó được đưa ảnh trống như trước,
  và được nhớ trong trang (localStorage `__agvnPictures`).
  - Lỗi tính là do ảnh khi câu lỗi có tên hoặc địa chỉ của ảnh (tên quá ngắn không tính), hoặc khi game dừng hai lần mở
    liền trong vòng 1 giây sau lần đầu plugin biết thiếu cùng ảnh đó. Một lỗi khác xảy ra một lần thì không tính.
    Plugin giữ `null` rồi đọc nó ở mỗi khung hình thì app bỏ qua 60 lỗi đầu, game dừng sau đó vài giây: 1 giây này tính
    từ lỗi đầu của chuỗi.
  - Có ảnh thứ hai như vậy thì mọi ảnh được đưa như trước (`*`), nên bản chép thiếu nhiều ảnh vẫn chỉ hỏng 1–2 lần mở
    (câu lỗi không có tên ảnh: 2–4 lần).
  - Ảnh nhớ vì hai lần dừng liền mà lần mở sau game vẫn dừng ở đó thì lỗi do chuyện khác, và ảnh được bỏ ra.
  - Dòng `page=` của `chay-nhe.txt` ghi "[AGVN] vẫn đưa ảnh trống như trước cho: …".
- **Không đổi:** plugin tải bằng `new Image()` hay thẻ `<img>`, hoặc xin ảnh ngay lúc tệp plugin đang nạp, vẫn nhận ảnh
  trống.
- **Test:** `tools/agvn/tests/html_pictures_sim.js`, `html_pictures_back_sim.js` (trong `test_toolkit.py`),
  `AgvnHtmlStandInTest`.

Ảnh hay âm thanh mã hoá có đủ trên máy nhưng **sai khoá** (gói ghép từ hai bản phát hành, hoặc công cụ dịch mã hoá lại bằng khoá
khác): engine giải ra rác rồi game dừng ở "Failed to load", trên PC cũng vậy (hai game, 08/10 và 12/10/2026). Từ
29/12/2026 app trả tệp đó cho game với 16 byte đầu theo đúng khoá của game, còn tệp trên máy giữ nguyên
(`AgvnHtmlWrongKey`):

- Khoá chỉ che 16 byte đầu của tệp. App dựng lại 16 byte đó khi phần còn lại nói chắc tệp là gì (`AgvnHtmlTrueHead`):
  - PNG: mã kiểm (CRC) của đoạn ghi cỡ ảnh. 16 byte đầu của ảnh PNG nào cũng giống nhau.
  - Ogg: mã kiểm của trang đầu, tính với số hiệu luồng đọc ở trang thứ hai.
  - WebP: cỡ của đoạn đầu khớp với cỡ tệp, và dấu riêng ở trong đoạn đó.
  - JPEG kiểu JFIF: các đoạn sau phần đầu nối nhau đúng.
  - M4A, JPEG chụp từ máy ảnh (Exif), GIF hay dữ liệu khác thì trả nguyên: không đủ chắc.
- Chỉ sửa khi khoá trong `data/System.json` mở được ít nhất một ảnh của game (với âm thanh: ít nhất một âm thanh): một
  game có thể ghi khoá giả ở đó để chống lấy ảnh, còn khoá thật nằm trong plugin.
- `chay-nhe.txt` ghi thư mục ở dòng `standIn=`: `/img/pictures (wrong key, repaired)`; logcat ghi từng ảnh. Người chơi
  không thấy thông báo nào.
- **Đo (chỉ đọc):** 42.800 ảnh mã hoá của 9 game trên máy tính, không ảnh nào đang đúng khoá bị coi là sai.
- Game RPG Maker đóng trong `app.asar` (Electron) cũng được sửa như vậy, và cũng được đưa ảnh trống hay tệp ở dạng kia
  (thường hoặc mã hoá) cho ảnh thiếu, hỏng (`AgvnHtmlAsarStandIn`). Trước đây game loại này dừng ở "Failed to load".
- **Test:** `AgvnHtmlAsarStandInTest`, `AgvnHtmlWrongKeyTest`, `AgvnHtmlTrueHeadTest`, `tools/agvn/tests/html_browser.js`.

Game RPG Maker dùng plugin **DKTools** (thường kèm `DKTools_Localization`, chữ nằm trong `locales/`) mà không có
`data/Stamp.json`: game chạy trên PC nhưng "Chạy nhẹ" dừng ở "Localization file does not exist: locales/vi.json"
(RPG Maker MV 1.6.1, 11/12/2026). Ngoài NW.js, plugin tra một tệp hay thư mục có tồn tại không bằng `data/Stamp.json`,
bảng kê mà nó chỉ tự tạo khi chạy thử trong trình soạn, nên game phát hành thường không có. Từ 29/12/2026 app trả lời
thay bằng bảng kê các tệp đang có trong thư mục game (`AgvnHtmlStamp`), theo đúng dạng của MV (lz-string, base64) hay
MZ (zlib):

- Không ghi gì vào thư mục game. Game có sẵn `Stamp.json` thì vẫn dùng tệp của nó.
- Bảng kê không có `node_modules/` (plugin cũng bỏ ra) và `save/` (tệp lưu do app đưa cho game).
- Tham số "File System → Mode" của plugin phải là 0 (mặc định). Đang là 1 ("Nwjs") thì plugin không tra bảng kê nào,
  và app chưa giúp được.
- **Test:** `AgvnHtmlStampTest`, `tools/agvn/tests/html_browser.js`.

Game HTML (RPG Maker MV/MZ, Tyrano): một thông báo của trang lặp lại chỉ được ghi vào logcat lần đầu, rồi lần thứ 10,
100, 1000… kèm số lần (`AgvnHtmlConsole.repeat`, bản 0.1.28). Lý do: nhật ký Train45 gửi ngày 07/10/2026 có `logcat.txt`
toàn một dòng của một game RPG Maker khác chạy trước đó ("The provided value 'undefined' is not a valid enum value of
type CanvasTextAlign": plugin vẽ chữ không kèm cách canh), 19.339 lần trong 9 phút, nên logcat không còn gì khác.

## Nhật ký Wine luôn có dòng lỗi

Khi tắt "Bật debug Wine", app vẫn cho Wine in ba nhóm lỗi: `err+module` (thiếu hoặc hỏng file `.dll`), `err+mscoree`
(.NET) và `err+system` (Wine từ chối độ phân giải game xin: `Changing ... display settings returned -2`). Các nhóm này
chỉ in khi có lỗi thật, nên không làm game chậm.

App luôn đặt `EmulateModelist` và `EmulateModeset` = `Y` (khóa `Software\Wine\X11 Driver`), dù bản Wine có XRandR hay
không. Lưu ý: Proton 9 đi kèm app không đọc hai khóa này (trong `winex11.so` không có tên khóa nào). Trong màn nền ảo,
danh sách độ phân giải của nó có các cỡ chuẩn không lớn hơn màn hình game, cộng cỡ màn hình (`win32u`,
`desktop_update_display_devices`). Game xin cỡ lớn hơn thì nhận lỗi -2. Vì vậy màn hình game phải đủ lớn ngay từ đầu
(phần KiriKiri và "Màn hình đen" ở trên). `adb logcat` ghi `Wine mode emulation keys written (a Wine may ignore them)`.

Bật hay tắt debug, Wine cũng ghi chữ trong mọi hộp thông báo game hiện ra (`trace+msgbox`): mỗi hộp một dòng
`trace:msgbox:MSGBOX_OnInit L"..."` trong `wine-cuoi.txt`. Wine cắt dòng này sau khoảng 290 ký tự. Nhiều game chỉ báo lỗi
bằng hộp, ví dụ "Unable to initialize video driver" của Godot, hay "Assertion failed!" khi driver Vulkan bị lỗi.

## Thêm một lỗi mới

1. Lấy câu lỗi thật trong `wine-cuoi.txt` hoặc nhật ký engine của người chơi gửi về.
2. Thêm một mục vào `game-problems.json`: `id`, `lines` (biểu thức chính quy), `when`, `title`, `cause` (viết cho
   người chơi), `fixes` (chọn trong các cách sửa đã có).
3. Thêm một ca vào `AgvnDoctorTest` (game Windows) hoặc `AgvnLightDoctorTest` (game "Chạy nhẹ") với đúng câu lỗi đó.
4. Nâng `AGVN_VERSION_CODE` rồi phát hành.

Cách sửa mới (một nút mới) thì cần thêm code ở `AgvnFixes` và `AgvnFixApply`.

## Thử trên máy

Từ 29/12/2026 kết quả ghi ở [`phieu-thu-may.md`](./phieu-thu-may.md), phiếu gộp các ô dưới đây theo từng lượt cầm máy. Các ô
ở đây giữ lại để tra chi tiết.

- [ ] Đặt Đồ họa Siêu nhẹ cho game báo "The current resolution is too low", mở game, bấm OK. Về thư viện thì có hộp
      "Game không chạy ở độ phân giải 640×360" kèm nút "Đổi Đồ họa sang Thấp (854×480)". Bấm nút, game mở lại và chạy.
      Mở hộp Đồ họa, kéo về Siêu nhẹ: có dòng ⚠.
- [ ] Đổi DXVK của một game đang chạy tốt sang bản game không chạy được. Hộp hỏi có "Dùng lại cấu hình đã chạy được".
- [ ] Một game văng được ở chỗ biết trước, đã có một lần chơi tốt: trong Cấu hình bật DInput rồi tắt lại, mở game cho
      văng. Hộp hỏi "Game bị lỗi và tự tắt", không phải "Game bị lỗi với cấu hình mới". Để DInput bật thì hộp hỏi câu
      sau, có "Dùng lại cấu hình đã chạy được".
- [ ] Game nặng trên máy yếu (GPU 100%): sau khoảng 2,5 phút, thanh "Game đang chạy chậm" hiện với nút hạ Đồ họa và
      nút Gmem. Bấm một nút: thanh "Đã lưu…" hỏi "Mở lại game ngay"; bấm thì game đóng rồi tự mở lại với cấu hình mới.
      Lần khác bấm "Để vậy, không hỏi lại": lần sau không hiện.
- [ ] Game Godot báo "Unable to initialize video driver": hộp hỏi có "Cho game Godot chạy bằng Vulkan"; `wine-cuoi.txt` có
  dòng `trace:msgbox:MSGBOX_OnInit` với chữ trong hộp.
- [ ] Máy Mali, game Godot 4.4 trở lên (như Party Me) đã đổi sang Vulkan mà tự tắt trong một phút đầu: thư viện hỏi
  "Game Godot tự tắt sau khi đổi cách vẽ" với "Cho game Godot chạy bằng Direct3D 11 (ANGLE)". Bấm vào thì game mở lại,
  và `godot.log` của phiên đó nhắc ANGLE.
- [ ] Game hiện hộp "Assertion failed!" nhắc `vkCreateShaderModule`, bấm OK: thư viện hỏi "Driver đồ họa bị lỗi khi game
  vẽ hình" với nút đổi DXVK. Trên GPU Mali, hai nút đầu là “Tắt bước sửa shader "hằng số"…” và “…"cắt hình"…”;
  bấm một nút thì `moi-truong.txt` của lần chạy sau có công tắc đó bằng 1.
- [ ] Game Godot chỉ có một file `.exe`, không có `.pck`: thêm mới thì game được nhận là Godot ngay. Game đã thêm từ
  trước thì lần mở đầu `adb logcat -s AGVN` có dòng `... is a Godot game`. Cả hai trường hợp, `moi-truong.txt` có
  `MESA_GL_VERSION_OVERRIDE=3.3`.
- [ ] Game dùng DXVK-Sarek tự cài: `adb logcat` có dòng `Disabling Wrapper PATCH_OPCONSTCOMP SPIR-V pass`.
- [ ] Máy GPU Mali, game Godot bị tắt sau dòng Zink `vkCreateGraphicsPipelines failed` trong `wine-cuoi.txt`: thư viện
      hỏi "Game Godot bị tắt khi vẽ hình". Nút là "Cho game Godot chạy bằng Vulkan" nếu game là Godot 4, hoặc "…GLES2" nếu
      game là Godot 3. Thư mục phiên chơi có `godot.log`.
- [ ] Bật Tiết kiệm pin rồi mở game (Windows và "Chạy nhẹ"): có hộp hỏi trước khi vào game. "Chơi luôn" vào game,
      không có thêm thông báo. Thoát rồi mở lại game trong 24 giờ: không hỏi nữa.
- [ ] Máy báo nóng ngay khi mở game (như Xiaomi 2306EPN60G của một người chơi: Android báo trạng thái nhiệt "nóng" khi
      pin mới 37 °C): hộp "Máy đang nóng" có nút "Máy bố, bố biết". Bấm nút, thoát rồi mở lại game: 24 giờ tới
      không còn hộp hay thanh báo nóng; `su-kien.txt` có "Người chơi chọn "Máy bố, bố biết"…".
- [ ] Game Ren'Py "Chạy nhẹ" gặp lỗi script (màn hình lỗi của Ren'Py), thoát game: thư viện hỏi "Game báo lỗi khi
      Chạy nhẹ" kèm câu lỗi và nút "Chạy bằng Windows".
- [ ] Game MV "Chạy nhẹ" hiện màn hình lỗi hoặc báo thiếu file, thoát game: thư viện hỏi như trên.
- [ ] Game RPG Maker XP "Chạy nhẹ": HUD hiện FPS (khoảng 40).
- [ ] Game Ren'Py 8 và Ren'Py 6/7 "Chạy nhẹ": HUD hiện FPS (khoảng 60 trên máy khoẻ) lúc cảnh đang chuyển động, và không có
      FPS sau vài giây đứng yên. Cảnh có phim, đồng hồ hay dấu nhấp nháy: không có thanh "Game đang chạy chậm".
- [ ] Game RPG Maker XP hoặc Ren'Py "Chạy nhẹ" chậm: bấm cách sửa trên thanh, rồi "Mở lại game ngay". Game đóng, về
      thư viện vài giây rồi tự mở lại và chơi được (không tắt ngay sau khi mở).
- [ ] Bật Big Picture rồi để một game gặp lỗi: hộp hỏi hiện trong Big Picture.
- [ ] Chơi bình thường rồi thoát (game Windows và "Chạy nhẹ"): không có hộp nào.
- [ ] Game Windows khung 640×480 ở mức "Cao": vài giây sau khi vào game, khung phóng ra cả màn hình, chạm trúng nút
      trong game; "Trả lại như cũ" đưa về khung nhỏ; ⛶ bật lại; mở lại game vẫn vừa.
- [ ] Game Windows khung 1280×720 ở mức "Thấp": thanh "Game bị tràn ra ngoài màn hình", bấm "Đổi màn hình game thành
      1280×720" rồi "Mở lại game ngay": game mở lại thấy đủ khung.
- [ ] Game có khung lớn theo màn hình (như Party Me trên máy Mali-G615): bấm "Đổi màn hình game thành …" một lần rồi
      "Mở lại game ngay". Lần mở sau có thanh "Khung game lớn theo màn hình", không có thanh đổi màn hình nữa, và lần mở
      sau nữa game về lại màn hình cũ. Game đã bị đổi màn hình nhiều lần (như 1116×700): chọn lại mức "Đồ họa" để về cỡ
      của mức đó.
- [ ] Đổi tên thư mục của một game Windows rồi mở game: thư viện hỏi "Không tìm thấy file của game"; không có khung nhỏ
      nào bị phóng ra cả màn hình.
- [ ] Đang chơi một game Windows (game không crash), vuốt AGVN khỏi danh sách app gần đây rồi mở lại app: không có hộp
      hỏi; `tom-tat.txt` của phiên đó ghi "Người chơi vuốt tắt AGVN…".
- [ ] Game vẽ chữ bằng DirectWrite (nạp `dwrite.dll`, `d2d1.dll`) trong container tạo trước bản 0.1.40: mở game,
      menu và hộp thoại có chữ, chữ Việt đủ dấu (ẳ ẵ ặ ữ ự). `su-kien.txt` có dòng `Phông DirectWrite: …`; nhật ký Wine
      không còn `Failed to open … tahoma.ttf` hay `Failed to create last resort font`. Mở lần hai: không còn dòng
      `Phông DirectWrite`.
- [ ] Game cũ vẽ chữ bằng GDI (hộp thoại Wine, game RPG Maker 2003…): chữ vẫn đủ, không đổi sang dáng DejaVu Sans.
- [ ] Game Windows: "✕ Thoát" trên thanh ⌨ ✎ 👁 ⛶ hiện thanh "Thoát game?"; "Chơi tiếp" để game chạy tiếp, "Thoát game"
      đưa về thư viện và không có hộp hỏi.
- [ ] Game Windows đang tạm dừng (⏸ trong menu bên trái): "Thoát" trong menu đó cho game chạy lại và hiện thanh "Thoát
      game?"; cả hai nút bấm được. "Chơi tiếp" thì chơi được ngay, và mục ⏸ trong menu trở về hình tạm dừng.
- [ ] Game Windows lưu lúc thoát (như game Unity lưu bằng PlayerPrefs): bấm "Thoát game" rồi bấm Home ngay. Mở lại app:
      save còn, `su-kien.txt` có `Thoát: game tự đóng sau … ms`, không phải `game không tự đóng sau 5 giây`.
- [ ] "Chạy nhẹ" game RPG Maker XP/VX/VX Ace, RPG Maker 2000/2003 và Godot: "Thoát" trong menu bên trái hiện thanh "Thoát
      game?", hai nút là chữ vàng trên nền nâu của thanh, đọc rõ, không có ô xám.
- [ ] Game mở chậm (hơn 10 giây không vẽ, ví dụ game Unity trên máy yếu): lần mở sau, dòng trên góc phải ghi "Đang khởi
      động 0:25 · lần trước 1:40".
- [ ] Bản 0.1.41, game DXVK mở chậm (như Legend Cleaner lần đầu): dòng "Đang khởi động" mất trong vài giây sau khi
      game vào menu. Thoát game: `su-kien.txt` có `Phút cuối của game … FPS` gần mức FPS của HUD, không có "không vẽ
      khung nào" khi game vẫn chạy.
- [ ] Thêm một game KiriKiri 1280×720 (máy nào cũng vậy): hộp xem trước, phần "Chi tiết", ghi "Độ phân giải: 1280x1024 (lớn hơn khổ game,
      …)"; `adb logcat -s AGVN` có `KiriKiri game size 1280x720 (data.xp3>system/Config.tjs)`. Vào game: không có dòng
      `DDSCL_ALLOWREBOOT` trong nhật ký Wine, plugin nạp ở `first.ks` có trong nhật ký, game vẽ hình trong cửa sổ, và
      vài giây sau khung game được phóng vừa màn hình điện thoại (thanh "Khung game nhỏ hơn màn hình"), không còn viền
      đen lớn trên dưới. Mở hộp Đồ họa: các mức đều ghi 1280×1024.
- [ ] Game KiriKiri đã thêm từ trước, lối tắt đang để màn hình bằng khổ game (1280×720): lần mở sau `adb logcat -s AGVN`
      có `KiriKiri game 1280x720: screen 1280x720 -> 1280x1024`, cài đặt game ghi 1280x1024, game vào được.
- [ ] Game KiriKiri chưa đọc được khổ (gói mã hóa, `agvnGameSize` = `-`) mà treo đen lúc mở: khoảng 20–30 giây sau có
      thanh "Màn hình game vẫn đen" với "Đổi màn hình game thành 1280×1024" (màn hình đang 1280×720); `su-kien.txt` có
      "Màn hình đen sau … giây …: hỏi đổi sang 1280x1024". Bấm rồi "Mở lại game ngay": game hiện hình.
- [ ] Game đã chọn "Để vậy, không hỏi lại" ở thanh màn hình đen mà vẫn đen: không có thanh, nhưng `su-kien.txt` vẫn có
      dòng "Màn hình đen sau … giây".
- [ ] Thêm game mới (không phải .NET) lần đầu: hộp "Đang chuẩn bị Wine mới (Proton 10) cho game, chỉ lần đầu: …%" chạy
      khoảng 1 phút, rồi game nằm trong thư viện; Cấu hình → Môi trường chạy ghi "AGVN Proton 10". Thêm game thứ hai:
      không có hộp đó nữa. `adb logcat -s AGVN` có `Proton 10 installed` và `Proton 10 container …`.
- [ ] Game KiriKiri ở phiếu 06/10 (phim WMV3) thêm mới vào Proton 10: phim mở đầu phát có hình có tiếng, hết phim vào
      màn tiêu đề; nhật ký Wine không có `Subclass refused caps`.
- [ ] Cùng game đó nhưng đã thêm từ trước (Proton 9): thanh phim lỗi có "Chạy lại bằng Wine mới". Bấm: dòng góc phải báo
      tiến độ cài, game tắt rồi tự mở lại; `su-kien.txt` phiên đầu có "Game chuyển sang Wine mới (Proton 10) khi mở
      lại"; lần này phim phát. Save trong thư mục game vẫn còn.
- [ ] Một game Unity có phim MP4, một game Ren'Py và một game DXVK thêm mới vào Proton 10: vào menu, phim phát, FPS như
      trên Proton 9 (so với bản cũ của chính game đó).
- [ ] Thêm một game .NET: vào Proton 9 (container đầu tiên), không có hộp chuẩn bị Wine mới.
- [ ] Game trên Proton 10 tự tắt ngay khi mở: "Tự sửa lỗi" có "Chạy bằng Wine cũ (Proton 9)". Bấm, "Mở lại game ngay":
      game về container đầu tiên; lần sau phim lỗi thì thanh không còn "Chạy lại bằng Wine mới".
- [ ] Máy còn trống dưới 900 MB, thêm game mới: game vào Proton 9 như trước, `adb logcat` có `Proton 10 not installed: …
      MB free`.
- [ ] Game KiriKiri phát phim WMV3 (như game ở phiếu 06/10, màn hình 1280×1024), "Bật debug Wine" tắt: trong 10 giây có
      thanh "Phim trong game không phát được" với "Bỏ qua phim"; dòng góc phải ghi "Phim trong game không phát được
      (…)"; `su-kien.txt` có "Phim trong game không phát được: WMV3 1280x720". Bấm "Bỏ qua phim": `su-kien.txt` có "Bỏ
      qua phim: được, …" và game đi tiếp, hoặc "Bỏ qua phim: không được"; khi đó lần mở sau thanh không còn nút bỏ qua.
- [ ] Game Artemis ở phiếu 26/12 (phim logo WMV3, Proton 9), chọn ngôn ngữ rồi bấm liên tục khoảng 15 giây khi hình đứng
      ở logo: thanh "Phim đã hết mà game vẫn chờ" với "Bỏ qua phim"; `su-kien.txt` có dòng cùng tên và kết quả bỏ qua.
      Game có phim nền lặp ở màn tiêu đề, và game phát hết phim mở đầu bình thường: không có thanh này.
- [ ] Bật "Bật debug Wine", để phim lỗi chạy 5 phút: file nhật ký Wine dưới vài MB, có các dòng "[AGVN] ×… nữa: …"
      thay cho hàng trăm nghìn dòng lặp; `wine-cuoi.txt` có "[AGVN] ×… dòng lặp lại" và vẫn còn các dòng khác.
- [ ] Game Unity phát phim H.264/MP4 qua Media Foundation: phim vẫn phát như trước, không có thanh phim lỗi;
      `moi-truong.txt` có `GST_DEBUG=WINE:2,videodecoder:2` khi tắt debug.
- [ ] Một game Unity/DXVK và một game Ren'Py vẫn vào menu như trước, không có thanh mới.
- [ ] Game có cảnh tối hoặc mờ dần sau khi đã hiện hình: không có thanh "Màn hình game vẫn đen".
- [ ] Máy Mali, game bị hộp "Assertion failed!" ngay khi mở (như Support Pregnancy School): để hộp đó hơn 30 giây,
  không có thanh "Màn hình game vẫn đen". Bấm OK thì thư viện hỏi "Driver đồ họa bị lỗi khi game vẽ hình".
- [ ] Game nặng trên máy RAM ít bị tắt giữa chừng ngay sau thanh "Game đang dùng quá nhiều RAM" (hoặc giả lập: mở
  nhiều app nặng rồi vào game): thư viện hỏi "Game tự tắt lúc máy gần hết RAM" với số MB còn trống; `su-kien.txt` có
  `Tự sửa lỗi: low-ram-end`. Chơi đủ RAM rồi thoát từ menu của game: không có hộp nào.
- [ ] Game mở cửa sổ nhỏ hơn màn hình và đen lâu lúc đang tải (như Legend Cleaner trên máy Mali): không có thanh "Màn
  hình game vẫn đen"; `su-kien.txt` có "Màn hình đen sau … giây, màn hình …, khung game …: không hỏi".
- [ ] Game DirectX đen cả màn hình (như Support Pregnancy School trên máy Mali-G615, cài đặt mặc định): khoảng 20 giây
  sau có thanh "Màn hình game vẫn đen" với "Bật Đồng bộ khung hình". Bấm rồi "Mở lại game ngay": `moi-truong.txt` có
  `MESA_VK_WSI_DEBUG=forcesync` và `WRAPPER_DISABLE_PRESENT_WAIT=1`, và game vào được như khi người chơi tự bật hai mục
  đó. Game DirectX hiện hình bình thường: không có hai biến này, trên mọi máy.
- [ ] Game đen cả màn hình mà Wine không từ chối độ phân giải: không có thanh đề nghị màn hình lớn hơn.
- [ ] Vuốt tắt AGVN khỏi danh sách app gần đây khi game Windows đang chạy, mở lại rồi "Gửi nhật ký": phiên đó có
  `wine-cuoi.txt`.
- [ ] Máy Mali dưới 9 GB RAM, game Unity hoặc Unreal chưa từng hết RAM, ở mức Cao: `su-kien.txt` không có "Tiết kiệm RAM
  như Siêu nhẹ", `moi-truong.txt` không có `dxvk.trackPipelineLifetime=True` (giống POCO).
- [ ] Game đứng hình rồi tự tắt (bấm mãi mà hình không đổi): `su-kien.txt` có "Game đứng hình … giây trước khi tắt";
  game Godot đã đổi cách vẽ thì lần sau không bị đổi qua đổi lại giữa các cách đã thử.
- [ ] Game vừa được hỏi "Game tự tắt lúc máy gần hết RAM": lần mở sau, `su-kien.txt` có "Tiết kiệm RAM như Siêu nhẹ: game
  từng bị tắt vì hết RAM trên máy này".
- [ ] Game hết RAM ngay lúc đang tải (màn hình đen, RAM tăng tới khi game bị tắt, như Lg Light trên máy Mali-G925): thư
  viện hỏi "Game tự tắt lúc máy gần hết RAM", không hỏi "Game tắt ngay sau khi mở" hay "Game không chạy ở độ phân giải
  …", kể cả ở Siêu nhẹ (640×360).
- [ ] Mở lại game đó (giờ đã "Tiết kiệm RAM như Siêu nhẹ") để nó hết RAM lần nữa: hộp hỏi ghi "…dù game đã chạy với mức
  tiết kiệm RAM cao nhất…" và không có nút hạ Đồ họa; `su-kien.txt` có `Tự sửa lỗi: low-ram-saved`.
- [ ] Game đen lâu lúc đang tải mà RAM còn tăng (như Lg Light): không có thanh "Màn hình game vẫn đen" khi RAM còn tăng;
  game tải xong mà vẫn đen thì thanh hiện sau khoảng 6 giây.
- [ ] Game .NET (như Yarisutemesubuta Cheat02): lần mở đầu, màn hình khởi động ghi "Đang cài .NET cho game, chỉ lần
      đầu: …%", rồi game mở. `su-kien.txt` có "Đã cài Wine Mono 9.3.1 cho game cần .NET". Lần mở sau không cài lại và
      ghi "đã có Wine Mono 9.3.1". `imagefs/opt/proton-9.0-arm64ec/share/wine/mono/wine-mono-9.3.1/bin` có hai file
      `libmono-2.0-x86.dll` và `libmono-2.0-x86_64.dll`.
- [ ] Mở một game không phải .NET: không cài gì, `su-kien.txt` không nhắc Wine Mono.
- [ ] Game .NET ở Proton 9 (Bakin, XNA) gặp phim không phát, treo hoặc báo lỗi tiếng: không có nút nào chuyển nó sang Wine
      mới. Game .NET đã nằm ở Proton 10: thư viện hỏi "Game cần .NET", bấm "Chạy bằng Wine cũ (Proton 9)" thì game vào
      được và save còn.
- [ ] Game có hộp "Bad EXE format" của Wine (ví dụ chọn nhầm một file không phải chương trình Windows, đổi đuôi
      thành `.exe`): thư viện hỏi "File chạy của game không đúng định dạng", không còn "Game tắt ngay sau khi mở".
- [ ] `adb logcat`: dòng `Wine mode emulation keys written`; `wine-cuoi.txt` của game bị đen vì Wine từ chối độ phân
      giải có `display settings returned -2`.
- [ ] `adb logcat -s AGVN`: dòng `doctor: <lỗi> for <game>` và `fix <cách sửa> -> <giá trị>`.
- [ ] Đang chơi game Windows, sang app khác (hoặc tắt màn hình) khoảng 1 phút rồi quay lại: `su-kien.txt` có "Rời app
      (…): game dừng tới khi quay lại" rồi "Game chạy tiếp sau 60 giây dừng (không tính là đứng hình)", không có dòng
      "Đứng hình" cỡ 60000 ms. Bấm nút tạm dừng ⏸ ở thanh bên rồi bấm lại: `su-kien.txt` có "Bấm nút tạm dừng (⏸) ở
      thanh bên: game dừng" và "Game chạy tiếp sau … giây dừng".
- [ ] Mở game còn đen lúc tải, sang app khác 1 phút rồi quay lại: không có thanh "Màn hình game vẫn đen" ngay khi quay
      lại.
- [ ] Game DXVK: `wine-cuoi.txt` có đủ danh sách extension Vulkan (dưới mỗi extension có dòng "extension supported"),
      không có "[AGVN] ×1 dòng lặp lại".
- [ ] Máy GPU PowerVR (driver thiếu tính năng DirectX 11), game Unity DirectX 11: hộp hỏi "Driver đồ họa thiếu tính năng
      DirectX 11 mà game cần", không có nút đổi bản DXVK. Bấm "Dùng WineD3D…" mà game vẫn hỏng: lần sau hộp hỏi "Máy
      không chạy được OpenGL với driver đồ họa này" với "Dùng lại DXVK (bỏ WineD3D)". Game DirectX khác trên máy đó không
      còn được đề nghị WineD3D; `adb logcat -s AGVN` có `OpenGL (Zink) does not start with the System driver`.
- [ ] Máy Adreno hoặc Mali: game DirectX và game OpenGL vẫn chạy như trước, `wine-cuoi.txt` không có `failed to load
      driver: zink`.
- [ ] Game Unity crash mà đứng hình (như Become A Vtuber trên Proton 10, máy Adreno 620): vài giây sau crash có thanh
      "Game bị lỗi và đã dừng" ghi chỗ crash (`UnityPlayer.dll+0x8d8b1a`). 10 giây sau game tự đóng; bấm "Đóng game
      ngay" thì đóng luôn. Về thư viện có hộp "Game bị lỗi và đứng hình", nút đầu "Giả lập CPU ổn định". `su-kien.txt`
      có "Unity báo crash trong …"; `tom-tat.txt` ghi "Game bị lỗi (crash) – Unity báo crash trong …"; có
      `unity-crash.txt` nếu Unity kịp ghi báo cáo.
- [ ] Cùng game đó, rời app ngay lúc crash: game không bị đóng khi bạn đang ở ngoài app. Quay lại thì thanh vẫn đó và
      10 giây được đếm từ lúc quay lại.
- [ ] Cùng game đó, vuốt tắt AGVN khi game đang đứng hình rồi mở lại app: có hộp "Game bị lỗi và đứng hình";
      `tom-tat.txt` ghi "Game bị lỗi (crash) – Unity báo crash trong …; sau đó: …".
- [ ] Bấm "Giả lập CPU ổn định" rồi "Mở lại game ngay": game vào được thì báo AGVN cách đó. Vẫn crash thì lần sau hộp
      hỏi có "Chạy bằng Wine cũ (Proton 9)", không hỏi lại giả lập CPU.
- [ ] Game Unity chạy bình thường vài phút rồi thoát: không có thanh "Game bị lỗi và đã dừng", không có hộp hỏi.
- [ ] Menu ⋮ của game ở thư viện có "Tự sửa lỗi" cạnh "Gửi nhật ký"; thanh trong game có "🩺 Tự sửa". Bấm: hộp "Game
      đang bị gì?" có 11 lỗi (từ bản 0.1.28 có "Hoạt ảnh, video hoặc hiệu ứng không chạy").
- [ ] Game Godot đã chuyển sang "Chạy bằng Windows" mà Godot 4.7 đọc được: chọn "Game chậm, giật, lag" hoặc "Hoạt ảnh,
      video hoặc hiệu ứng không chạy": cách đầu là "Chạy nhẹ: chạy game Godot thẳng trên Android". Thử: game mở bằng
      Godot cho Android, save vẫn còn. "Vẫn còn lỗi": game về lại Windows.
- [ ] Game Godot đang Chạy nhẹ, chọn "Hình có đốm đen…": cách đầu là "vẽ bằng OpenGL" (game dùng Vulkan) hoặc "vẽ bằng
      Vulkan" (game dùng Compatibility). `adb logcat -s AGVN` có `--rendering-driver` đúng cách đó.
- [ ] Game DXVK trên máy Turnip, chọn "Hình chập chờn, nhấp nháy": danh sách chỉ có các cách đổi được gì đó (game
      không bật async thì không có "Tắt DXVK async"). Bấm "Thử cách 1": game mở lại; `su-kien.txt` có "Tự sửa lỗi:
      người chơi báo …, thử: …".
- [ ] Chơi khoảng 45 giây: thanh "Còn lỗi … không?". "Vẫn còn lỗi": cấu hình về như trước (xem trong "Cấu hình" của
      game), app đặt cách tiếp và hỏi "Mở lại game ngay". "Hết lỗi rồi": thông báo "Đã giữ cách sửa: …", lần mở sau
      không hỏi nữa.
- [ ] Đang thử một cách sửa cho "Game đứng hình, treo", game đứng yên ở màn tải (như Immoral Bathhouse sau logo): thanh
      hỏi chưa hiện; game tải xong và vẽ lại thì thanh mới hỏi. Game đứng yên 3 phút liền thì thanh hỏi.
- [ ] Sang app khác ngay sau khi game mở rồi quay lại: thanh hỏi chỉ hiện sau 45 giây chơi thật (không tính lúc ở
      ngoài app).
- [ ] Thử đến hết cách: thanh "Đã thử hết cách trong app", cấu hình của game đúng như trước lần thử đầu, có nút "Gửi
      nhật ký".
- [ ] Đang thử một cách, ở thư viện bấm "Tự sửa lỗi": hộp hỏi "App đang thử cách sửa: … Lỗi còn không?" với "Hết lỗi
      rồi", "Vẫn còn lỗi", "Chọn lỗi khác". "Chọn lỗi khác" trả cấu hình về như trước rồi mới hỏi lỗi mới.
- [ ] Trong game, "Vẫn còn lỗi" rồi đừng bấm "Mở lại game ngay"; bấm "🩺 Tự sửa": hộp nói game chưa chạy lại với cách
      mới, chỉ có "Mở lại game ngay" và "Chọn lỗi khác". Bấm "Mở lại game ngay": game mở lại, 45 giây sau mới hỏi.
      Ở thư viện cũng vậy, với nút "Chơi thử với cách này".
- [ ] `su-kien.txt` của mọi phiên chơi game Windows bắt đầu bằng dòng "Game: <exe> · engine … · DLL cạnh exe: …". Game
      có BepInEx: dòng đó có "mod: BepInEx" và thư mục phiên có `LogOutput.log`.
- [ ] Bản 0.1.29, game có BepInEx (Rina): `su-kien.txt` có `Thư mục game: …` và `Thư mục BepInEx: …`. Chọn "Game đứng
      hình, treo": cách thứ hai là "Chạy game không có mod (BepInEx)…". Thử: `moi-truong.txt` của lần chạy đó có
      `winhttp=b`; game chạy không có mod. "Vẫn còn lỗi": lần sau lại `winhttp=n,b` (mod chạy lại).
- [ ] Bản 0.1.29, game chưa biết engine (Isekai NTR Inn): `su-kien.txt` có `Thư mục game: …` và `File exe: …`.
- [ ] Bản 0.1.30, máy Mali, một game nặng (Unreal như Thanh Âm Mùa Hạ): khi driver báo `TILER_HEAP_OOM` nhiều lần,
      thanh "GPU hết bộ nhớ dựng hình" hiện trong game với nút hạ Đồ họa; `su-kien.txt` có `GPU hết bộ nhớ dựng hình
      (Mali, TILER_HEAP_OOM) N lần`. Lần mở sau game dùng mức tiết kiệm RAM cao nhất. Game chạy mượt không bị hỏi.
- [ ] Bản 0.1.30, Cài đặt → cài một bản DXVK, VKD3D hay Box64 đã có sẵn trên máy, hoặc một gói hỏng: app không văng.
- [ ] Bản 0.1.31, Open At Nine: `su-kien.txt` có `Chạm gửi như chuột thật…: game Unity đọc chuột bằng Input System`.
      Chạm CÀI ĐẶT thì mở bảng cài đặt, CHƠI MỚI thì vào truyện, chạm màn hình thì sang câu thoại. Bản cheat ghi
      `AGVN-cheat.log` cạnh exe: có `-> Input moi THAY` từ cú chạm đầu, không có dòng
      `doi giao dien game sang chuot kieu cu`. Kéo thả (thanh trượt âm lượng) và giữ chạm vẫn đúng chỗ ngón tay.
- [ ] Bản 0.1.31, một game Unity khác có Input System (như bản GameHub Unity 6): bấm được nút menu bằng chạm.
- [ ] Sau bản 0.1.148, một game Unity từ 6000.0.58f2 trở lên chạy Proton 9, trên POCO và trên một máy hãng khác: lần mở
      đầu tiên `su-kien.txt` có `Wine Proton 9: đã sửa chỗ báo nút chuột (win32u.so)…`, lần sau không có nữa. Nhấn giữ
      một thanh trượt hay một vật kéo được, dời ngón khoảng 20 lần rồi nhả: nó đi theo ngón tới lúc nhả. Bản có cheat
      AGVN: ở dòng `cau chuot cham N: …` của nhật ký cheat, `sua nut` còn 0–2 (trước đây gần bằng số sự kiện). `sua vi tri`
      ở phần lớn sự kiện với `lech max` lớn là vị trí sai: gửi nhật ký. Đối chứng: đặt cho game `AGVN_WINE_POINTER=0` và
      `AGVN_TAT_SUA_VI_TRI=1` (cheat thôi tự sửa) rồi mở lại: `su-kien.txt` có `trả chỗ báo nút chuột…`, kéo lại bị rơi.
- [ ] Sau bản 0.1.148, một game 3D giữ chuột (Unity góc nhìn thứ nhất hoặc thứ ba) chạy Proton 9, rồi một game như vậy
      chạy Proton 10: lần mở đầu tiên `su-kien.txt` có `Wine Proton …: game giữ chuột ở một điểm thì Wine giữ thật
      (winex11.so)…`. Kéo ngón: camera quay theo quãng ngón đi, không giật về một phía, và `su-kien.txt` có "Game giữ
      chuột (camera xoay theo chuột)…". Chạm một cái: game nhận một cú bấm, camera không nhảy. Mở menu của game: chạm bấm
      đúng chỗ ngón. Một game 2D: chạm, kéo thả như trước. Đối chứng: `AGVN_WINE_CLIP=0` cho game đó rồi mở lại.
- [ ] Bản 0.1.31, game RPG Maker, Ren'Py (qua Windows), KiriKiri và Unity kiểu cũ: `su-kien.txt` không có dòng "Chạm
      gửi như chuột thật"; bấm, kéo thả, giữ chuột như trước, không bị bấm đôi.
- [ ] Bản 0.1.31, "Tự sửa lỗi" → "Chạm, bấm không ăn" ở một game Windows bất kỳ: có "Gửi cú chạm như chuột thật";
      Open At Nine thì có "Gửi cú chạm như trước". Thử rồi chọn "Vẫn còn lỗi": cấu hình về như cũ.
- [ ] Bản 0.1.31, Mii Chan (Godot 4.5.1 có Spine): mở bằng Windows một lần, `su-kien.txt` có `Game Godot dùng Spine
      4.x.y: …`. Nếu là 4.2.x: "Tự sửa lỗi" có "Chạy nhẹ"; chạy nhẹ thì con gà và hiệu ứng tim (cảnh Spine) hiện và
      chuyển động, `godot.log` không có "Cannot get class 'SpineSkeletonDataResource'", vào được màn chơi. Nếu là bản
      khác (4.3...): app không đề nghị "Chạy nhẹ", hộp "Game Godot bị tắt khi vẽ hình" có Vulkan và Direct3D 11 (ANGLE).
- [ ] Bản 0.1.33, một game Unity đã chơi có save, thêm bản mới của nó ở thư mục khác: thông báo "Đây là bản mới
      của …"; bản mới cùng container với bản cũ, vào game thấy save cũ. Game RPG Maker MV: thư mục `www/save` của bản
      mới có các file save của bản cũ. Thêm một game khác hẳn: vẫn vào Proton 10 như trước.
- [ ] Bản 0.1.39, Cài đặt → "Toàn màn hình cho mọi game" bật: game Windows, RPG Maker XP/VX (Chạy nhẹ), RPG Maker
      MV/MZ, Ren'Py và Godot (Chạy nhẹ) đều kín màn hình, không viền đen; chạm vào nút ở mép phải và mép dưới vẫn trúng.
      Một game chọn tắt "Kéo giãn toàn màn hình" trong cài đặt game thì vẫn giữ tỉ lệ. Tắt công tắc: mọi game như cũ.
- [ ] Bản 0.1.40, game DirectX chạy Proton 10 đen màn hình: lần đầu thanh hỏi "Bật Đồng bộ khung hình"; bật mà vẫn đen
      thì lần sau thanh hỏi "Chạy bằng Wine cũ (Proton 9)". Bấm, mở lại: `moi-truong.txt` là Proton 9, save còn.
- [ ] Bản có sửa đổi ngày 29/12/2026, game DirectX đen màn hình: bấm "Bật Đồng bộ khung hình", mở lại, vẫn đen, rồi bấm
      "Vẫn còn lỗi": các lần mở sau thanh "Màn hình game vẫn đen" không hỏi "Bật Đồng bộ khung hình" nữa.
- [ ] Bản 0.1.39, game Unity lưu bằng PlayerPrefs: chơi, lưu, bấm "Thoát" ngay. `su-kien.txt` có `Thoát: game tự
      đóng sau … ms`; mở lại game thì save còn. Game KiriKiri hỏi khi đóng: app tắt game ngay, không treo.
- [ ] Bản 0.1.32, bàn phím Bluetooth hoặc bộ thu USB: `thiet-bi.txt` có dòng `Bàn phím, chuột, tay cầm ngoài: …`.
      Trong game Windows gõ chữ, mũi tên, Enter, Esc được; `su-kien.txt` có `Bàn phím "…": phím tới game`. Bàn phím mà
      dòng đó ghi "Android gọi là tay cầm" (như của Av Director Life) cũng vậy.
- [ ] Bản 0.1.32, tay cầm thật (Xbox, DualSense...): nút, D-pad và cần analog vẫn tới game như trước.
- [ ] Bản 0.1.32, chuột ngoài: `su-kien.txt` có `Chuột "…": app nhận cú bấm (app đang giữ chuột)`.
- [ ] Bản 0.1.33, chuột USB hoặc Bluetooth trong game Windows có bộ phím ảo đang hiện: di chuột thì con trỏ của game
      đi theo, bấm trái, bấm phải, lăn chuột được. Mở menu bên trái, đóng lại: chuột vẫn được. Tay cầm thật: cần analog
      vẫn tới bộ phím ảo như trước.
- [ ] Bản 0.1.33, game hiện hộp "Assertion failed!" nhắc `vkCreateShaderModule`, vuốt tắt AGVN (không bấm OK) rồi mở
      lại app: thư viện hỏi "Driver đồ họa bị lỗi khi game vẽ hình". Game chạy Proton 10 thì có thêm "Chạy bằng Wine
      cũ". Vuốt tắt một game đang chạy bình thường: không có hộp hỏi.
- [ ] Bản 0.1.33, game Unreal hiện hộp "A D3D11-compatible GPU (Feature Level 11.0, Shader Model 5.0) is required
      to run the engine.", bấm OK: thư viện hỏi "Game cần DirectX 11 mức 11.0". Game đang chạy WineD3D thì có nút
      "Dùng lại DXVK (bỏ WineD3D)".
- [ ] Bản 0.1.33, máy có driver Vulkan dưới 1.3 (như Galaxy M34): "Tự sửa lỗi" không có "Đổi DXVK sang bản 2.3.1". Máy
      Zink không chạy: sau một lần WineD3D lỗi (kể cả khi tự thoát game), không game nào được đề nghị WineD3D nữa.
- [ ] Bản 0.1.34, game DXVK: bấm ảnh game để mở trang game, chơi. Trong game "🩺 Tự sửa" → "Màn hình đen dù game vẫn
      chạy", thử tới khi app đặt "Dùng WineD3D", đừng bấm "Mở lại game ngay", thoát game. Ở trang game bấm tim, rồi
      mở "Cấu hình": DX Wrapper vẫn là WineD3D. Bấm "Chơi": `moi-truong.txt` có `WINE_D3D_CONFIG`, không có
      `DXVK_CONFIG`.
- [ ] Bản 0.1.34, đang thử "Dùng WineD3D", vào "Cấu hình" của game đổi DX Wrapper về DXVK rồi chơi: vài giây sau khi
      game mở có thanh "Chưa thử được: Dùng WineD3D …" với nút "Thử: …", không có thanh "Còn lỗi … không?";
      `su-kien.txt` có "Tự sửa lỗi: game chạy không có …". Bấm "Thử: …" rồi "Mở lại game ngay": game chạy WineD3D,
      45 giây sau app mới hỏi.
- [ ] Bản 0.1.34, game Unreal hiện hộp "GameThread timed out waiting for RenderThread after 120.00 secs" (máy chậm,
      lần tải đầu), bấm OK: thư viện hỏi "Game Unreal tự dừng vì chờ vẽ hình quá lâu" với nút "Cho game chờ vẽ hình lâu
      hơn…". Bấm: game mở lại, "Cấu hình" → "Nâng cao" → "Tham số chạy" có `-nothreadtimeout`, và game không còn tự
      dừng sau 120 giây.
- [ ] Bản 0.1.35, game Unreal chạy WineD3D với driver thiếu tính năng (như MK Days trên Mali-G610), hộp DirectX 11
      bằng tiếng Nhật ("D3D11 互換の GPU (機能レベル 11.0、…) が…"), bấm OK: thư viện hỏi "Game cần DirectX 11 mức 11.0"
      với "Dùng lại DXVK (bỏ WineD3D)", không phải "Game tắt ngay sau khi mở". Lần game lỗi sau đó (như hộp
      vkCreateShaderModule), không còn nút "Dùng WineD3D thay DXVK" cho game này.
- [ ] Bản 0.1.36, game Windows nhập bằng AGVN (giả lập cảm ứng bật), chuột USB hoặc Bluetooth: di chuột thì con trỏ
      hiện và đi theo; chạm màn hình bằng ngón tay thì con trỏ ẩn; di chuột lại thì hiện lại. Chơi chỉ bằng tay: không
      thấy con trỏ, như trước.
- [ ] Bản 0.1.36, game RPG Maker MV có một ảnh `.rpgmvp` rỗng (0 byte) hay bị xoá: tới chỗ game dùng ảnh đó, game không
      dừng, chỗ ảnh để trống; `logcat -s AGVN` có `HTML game picture … shown empty`; "Gửi nhật ký" có `app/chay-nhe.txt`
      với dòng `standIn=…` tên ảnh đó.
- [ ] Bản 0.1.37, mở một game Windows bất kỳ: `su-kien.txt` có dòng `File chạy: …` ngay sau dòng `Game: …`. Game nằm
      trong thư mục có chữ có dấu thì dòng đó có `chữ ngoài ASCII: …`; file chạy đã bị xoá thì có `KHÔNG có file này
      trên máy`.
- [ ] Bản 0.1.37, game Windows trong thư mục có dấu (như `Download/Lifeguard Holic Việt Hóa/GAMEHUB`): game mở được,
      không còn hộp "File not found."; `su-kien.txt` có `Đường dẫn game có chữ ngoài ASCII (…): mở game bằng
      agvn-winhandler.exe…`. Game trong thư mục không dấu: không có dòng đó, mở như trước.
- [ ] Bản 0.1.32, Điều khiển → mở màn gán phím của một thiết bị, tắt thiết bị rồi xoay máy: app báo thiết bị vừa
      ngắt kết nối, không văng.
- [ ] Bản 0.1.29, thoát một game Windows bất kỳ (từ menu, hoặc "Mở lại game ngay" của "Tự sửa lỗi"): gần cuối
      `su-kien.txt` có dòng `Phút cuối của game (mỗi 5 giây): FPS …`. Game chạy mượt thì FPS đều, không có "không vẽ
      khung nào". Rời app rồi thoát game từ thông báo: không có dòng này.
- [ ] Game Unity ở Đồ họa Siêu nhẹ, chọn "Game tự tắt, văng ra" (hoặc Unity tự bắt crash): có "Để game Unity tự chọn
      chất lượng hình". Thử: lần mở sau `adb logcat -s AGVN` có `Unity quality back to the game's own`.
- [ ] Game Nhật bị chữ ô vuông, chọn "Chữ lỗi, ô vuông, ký tự lạ": "Chạy game bằng tiếng Nhật" sửa được; game đã chạy
      tiếng Nhật thì không có cách đó.
- [ ] Game Nhật đời cũ ở Proton 10 (`winever=Proton-10.0-4-arm64ec-9`) bị chữ lạ, chọn mục đó: có "Chạy bằng Wine mới nhất
      (Proton 11, phải tải thêm)", không có hai cách đổi ngôn ngữ; sang Proton 11 thì chữ đúng, save còn.
- [ ] Một game khác không bị báo lỗi: cấu hình không đổi gì.
- [ ] Nếu gặp game chơi tốt nhưng lần nào đóng cũng crash: thoát bằng "✕ Thoát" của app thì thư viện không hỏi gì,
      `su-kien.txt` có `… lúc app đang đóng game: không tính là lỗi`. Game Unity như vậy mà thoát từ menu của chính nó
      thì vẫn có hộp "Game bị lỗi và đứng hình": gửi nhật ký phiên đó (`Player.log` cho biết Unity ghi gì ngay trước
      `Crash!!!`), để app nhận ra crash lúc thoát và thôi hỏi.

## DLL ở bộ nhớ chung: "No access to memory location." (bản 0.1.42)

Báo cáo ngày 14/10/2026 (POCO F8 Pro, bản 0.1.32): một game RPG Maker VX Ace bản PC chuẩn ở
`/storage/emulated/0/Download/AGVN/…`, chạy bằng Windows (Proton 10, FEX), hiện hộp "No access to memory location." ở
cả hai lần mở. Log Wine (đã bật nhật ký):

```
warn:module:alloc_module disabling no-exec because of L"RGSS301.dll"
warn:virtual:map_file_into_view noexec filesystem, mapped 0x1440000-0x154a000 without PROT_EXEC
warn:seh:dispatch_exception EXCEPTION_ACCESS_VIOLATION exception (code=c0000005) raised
warn:module:process_attach Initialization of L"RGSS301.dll" failed
trace:msgbox:MSGBOX_OnInit L"No access to memory location.\r\n"
```

- **Hai bản Wine xử lý khác nhau.** Bộ nhớ chung của Android gắn `noexec`: không chạy mã thẳng từ file được. Đọc mã máy
  `ntdll.so` của hai gói trong app:
  - Proton 10 (`proton-10.0-4-arm64ec.wcp`) có đoạn sửa riêng, không có trong Wine gốc: khi ánh xạ chung (`MAP_SHARED`)
    của một file cần quyền chạy bị từ chối, nó ánh xạ lại file mà bỏ quyền chạy (`noexec filesystem, mapped … without
    PROT_EXEC`).
  - Proton 9 (Wine 9.0) chép file vào bộ nhớ thường rồi cấp quyền chạy, cho mọi ánh xạ (`failed to set PROT_EXEC on
    file map, noexec filesystem?`).
  - `RGSS301.dll` không có cờ NX, nên từ lúc nạp nó, Wine xin quyền chạy cho mọi vùng nhớ đọc được. Ở Proton 10, vùng
    ánh xạ từ file ở `Download` không có quyền đó, và Wine không đổi được quyền của vùng này nữa. Chưa thử trên máy
    xem Proton 9 có chạy được game này không.
- **App làm gì (`dll-no-access`):** hộp đó hiện thì "Tự sửa lỗi" đề nghị, theo thứ tự:
  1. "Chạy nhẹ" (fix `rgss-light`), cho game RPG Maker XP/VX/VX Ace đang chạy Windows. mkxp-z chạy game thẳng trên
     Android, không qua Wine. Fix này cũng đứng đầu "Game crash" và "Game tắt ngay, không rõ lỗi" của game RPG Maker
     XP/VX/VX Ace đang chạy Windows (bản 0.1.41 trở về trước, Chạy nhẹ văng ngay ở mọi game loại này, nên có người
     chơi đã chuyển game sang Windows).
  2. "Chạy phần 32-bit của game bằng WOWBox64 thay FEXCore" (`emulator-wowbox64`, thêm sau bản 0.1.148), cho game đang
     chạy FEXCore với Wine arm64ec.
  3. "Chạy bằng Wine cũ (Proton 9)", cho game đang chạy Proton 10.
  4. Gửi nhật ký.
  Như mọi cách sửa, cách nào đã thử mà không hết lỗi thì không đề nghị lại.
- **Proton 9 cũng không nạp được (báo cáo ngày 21/10/2026, POCO F8 Pro):** SELinux cấm chạy mã từ file ở
  `/storage/emulated` (`avc: denied { execute } … RGSS301.dll … fuse`). Wine báo `disabling no-exec because of
  L"RGSS301.dll"`, rồi `DllMain` của `RGSS301.dll` gặp lỗi bên trong `libwow64fex.dll` (giả lập 32-bit FEXCore) và
  `Initialization of L"RGSS301.dll" failed`. Vì vậy với game RPG Maker XP/VX/VX Ace, Chạy nhẹ là đường chính.
- **Lỗi nằm ở FEX, không chỉ ở bộ nhớ chung:** FEX-Emu/FEX #5652 (mở ngày 04/07/2026, tới 29/12/2026 còn mở) là đúng
  hộp này ở game VX Ace, cả trên máy không phải điện thoại. Người làm FEX giải thích: thư viện trộn dữ liệu với mã làm
  hỏng phần dò mã tự sửa của FEX; `FEX_MAXINST=1` tránh được nhưng rất chậm. Người báo đổi sang Box64 thì game chạy.
  Vì vậy app đề nghị WOWBox64 trước Wine cũ. Chưa thử trên máy của mình, nên Chạy nhẹ vẫn đứng đầu.
- **Chưa làm:** sửa trong Wine của Proton 10 (cho ánh xạ đó chép file vào bộ nhớ như Proton 9) cần dựng lại gói Proton.
  Chép `Game.exe` và `System/*.dll` vào bộ nhớ riêng của app rồi chạy từ đó (đề xuất của báo cáo 21/10/2026) cần giữ
  thư mục làm việc và chỗ lưu save ở thư mục game; chưa làm vì chưa thử được trên máy.
- **Test:** `AgvnDoctorTest.aDllThatCannotRunFromSharedStorage`.
- **Thử máy:**
  1. Game VX Ace của báo cáo, đang chạy bằng Windows (Proton 10): hộp "No access to memory location." hiện, tắt game,
     về thư viện. "Tự sửa lỗi" hỏi "Game không mở được thư viện DLL của nó", nút đầu là "Chạy nhẹ: chạy game RPG
     Maker…". Bấm: game mở bằng Chạy nhẹ, vào màn tiêu đề.
  2. Để biết WOWBox64 có chạy được game không: trong Chạy nhẹ, menu ☰ → "Chạy bằng Windows". Hộp hiện lại, tắt game;
     ở "Tự sửa lỗi" bấm "Chạy phần 32-bit của game bằng WOWBox64 thay FEXCore". Vào được màn tiêu đề là được. Còn hộp đó
     thì bấm tiếp "Chạy bằng Wine cũ (Proton 9)". Ghi lại kết quả, gửi nhật ký Wine.
  3. Hồi quy: game Windows 32-bit đã chạy được (KiriKiri, Unity x86, game DirectX) vẫn chạy, không có hộp hỏi.

## Thư mục có dấu cách hoặc dấu chấm ở cuối tên ("Game ")

Nhật ký ngày 14/10/2026 (Lifeguard Holic, Unity 6, Xiaomi 23049RAD8C, bản 0.1.42): game đứng ở màn hình chờ, cả 4 lần
mở. Game vẫn vẽ 29 FPS, luồng bận nhất 2%, GPU 7%. `Player.log` của Unity ghi ngay lúc khởi động:

```
System.Exception: Invalid path in TextDataProvider : 'F:/Game /LifeguardHolic-GAMEHUB-AGVN/Lifeguard Holic_Data/StreamingAssets/aa/settings.json'
```

- **Vì sao:** thư mục chứa game tên là `Game ` (dấu cách ở cuối). Bàn phím điện thoại tự thêm dấu cách sau một từ gợi ý,
  và Android giữ nguyên tên đó. Windows không có tên như vậy: Mono và .NET (phần C# của game Unity) cắt dấu cách ở cuối
  mọi thư mục trong đường dẫn, nên game đi tìm `F:/Game/…` và không thấy. Phần C++ của Unity vẫn mở được game, nên
  game lên tới màn hình chờ rồi đứng ở đó: Addressables không nạp được, Naninovel không khởi động được. Wine cũng tự bỏ
  dấu chấm ở cuối tên thư mục, nên thư mục `Game.` thì game không mở được.
- **Từ bản 0.1.43 (`AgvnPathLink`):** khi một thư mục trên đường tới file chạy có tên kết thúc bằng dấu cách hoặc dấu
  chấm, app mở game qua một liên kết trong ổ C:, `C:\agvn-links\Game-<mã>`. Liên kết mang tên đã bỏ dấu cách và trỏ về
  đúng thư mục đó, nên file, save và cài đặt của game vẫn ở chỗ cũ. Chỉ lệnh mở game của lần đó đổi; lối tắt giữ đường
  dẫn thật. `su-kien.txt` ghi một dòng "Thư mục "Game " có dấu cách hoặc dấu chấm ở cuối tên…". Game ở thư mục bình
  thường mở như trước.
- **Trước khi có bản đó:** đổi tên thư mục bỏ dấu cách ở cuối (`Game ` → `Game`), rồi thêm lại game. Save của game Unity
  nằm trong ổ C: của app nên vẫn còn.
- **Test:** `AgvnPathLinkTest`. Test tạo liên kết thật chỉ chạy trên ổ kiểu Linux; trên Windows, nơi anh Sơn dựng bản phát
  hành, test đó được bỏ qua, vì Windows tự cắt dấu cách và cần quyền mới tạo được liên kết.
- **Thử máy:**
  1. Đổi tên thư mục chứa một game Unity thành `Game ` (có dấu cách ở cuối), mở game: game qua màn hình chờ, vào menu.
     `su-kien.txt` có dòng "Thư mục "Game " có dấu cách…".
  2. Lưu, thoát, mở lại: save còn.
  3. Hồi quy: game ở thư mục bình thường không có dòng đó, mở như trước.

## Texture nén BCn với DXVK 2.x (bản 0.1.45)

Nhật ký ngày 15/10/2026 (Av Director Life, Unreal 5, bản GameHub; vivo V2405A: Dimensity 9400, Mali-G925; bản 0.1.44):
game không vào được, 7 lần mở. Ở các lần cuối, game hiện hộp:

```
LowLevelFatalError [File:D:\build\++UE5\Sync\Engine\Source\Runtime\Windows\D3D11RHI\Private\D3D11Util.cpp] [Line: 236]
Direct3DDevice->CreateShaderResourceView(TextureResource,&SRVDesc,ShaderResourceView.GetInitReference()) failed with error E_INVALIDARG
```

và log Wine có:

```
err:   D3D11: Cannot create shader resource view:
err:     Resource type:   3
err:     Resource usage:  8
err:     Resource format: 70
err:     View format:     72
err:     View plane:      0
```

- **Vì sao:** DXGI 70 → 72 là BC1 → BC1_UNORM_SRGB. Nhật ký còn có 74 → 74 (BC2) và 76 → 78 (BC3 → BC3_UNORM_SRGB). GPU
  Mali không đọc được texture BCn, nên app giải nén chúng: wrapper (`libvulkan_wrapper.so`) và lớp `libbcn_layer.so`
  (`bcnEmulation=auto`, `bcnEmulationType=compute`, mặc định).
  - DXVK 2.3.1 cho mỗi texture BC1–BC3 hai dạng xem (UNORM và sRGB), nên ảnh là "mutable". Khi tạo chỗ đọc (shader
    resource view), DXVK hỏi driver dạng đó có đọc được trong shader không, qua `vkGetPhysicalDeviceFormatProperties2`
    (`VkFormatProperties3`; `D3D11CommonTexture::CheckViewCompatibility`). Với BC2 và BC1/BC3 sRGB, câu trả lời là
    không, nên DXVK trả `E_INVALIDARG` và Unreal dừng.
  - Lớp `libbcn_layer.so` chỉ trả lời hàm cũ `vkGetPhysicalDeviceFormatProperties` (các hàm có trong file `.so` không có
    bản `…2`). DXVK 1.10.3 hỏi bằng hàm cũ đó (`DxvkAdapter::formatProperties`), nên không gặp lỗi này: hai lần chạy
    đầu bằng 1.10.3, game chạy gần một phút và 1 phút 40 giây mà không hiện hộp.
  - Chưa rõ phần nào trả "không" cho DXVK 2.x: app không có mã nguồn của đúng bản wrapper và lớp đó. Wrapper đi kèm là
    bản của Pipetto; tên biến môi trường của nó khác bản trên GitHub của leegao.
- **Vì sao game kẹt ở DXVK 2.3.1:** người chơi báo "Màn hình đen dù game vẫn chạy". "Tự sửa lỗi" thử "Đổi Đồ họa sang
  Trung bình" (không giúp), rồi "Đổi DXVK sang bản 2.3.1". Từ đó:
  1. Game tắt ở giây 30, trước khi thanh kịp hỏi (45 giây), nên cách này ở lại trên game.
  2. Hộp của Unreal không phải hộp thông báo của Windows (MessageBox) nên Wine không ghi lại. Wine thoát với mã 0, app
     coi là "kết thúc bình thường" và không hỏi gì. Từ bản 0.1.46 app đọc tiêu đề hộp đó ("Game Unreal báo lỗi rồi tự
     tắt" ở bảng trên).
  3. Thanh màn hình đen chuyển game sang Proton 9 nhưng giữ DXVK 2.3.1 đang thử.
- **Từ bản 0.1.45:**
  - Lỗi mới `dxvk-view`: dòng `D3D11: Cannot create shader resource view` của DXVK, khi game tự tắt. Cách sửa: "Đổi
    DXVK sang bản 1.10.3" (fix `dxvk-old`: chỉ hiện khi game đang dùng DXVK 2.x, đưa về 1.10.3 cùng loại, arm64ec hay
    không; khác `dxvk-other`, nên vẫn hiện dù "Đổi DXVK" đã thử), đổi driver (máy Adreno: Turnip đọc được BCn), gửi nhật
    ký.
  - Cách đang thử mà game tự tắt trước một phút: trả cấu hình về như trước (xem "Người chơi báo lỗi").
  - Thanh màn hình đen trả cách đang thử về trước khi chuyển game sang Proton 9.
  - Game mới thêm vào Proton 9 (xem "Hai bản Wine").
- **Lần mở thứ 3 (DXVK 1.10.3, Proton 10):** hộp "Assertion failed! … vkCreateShaderModule". Trên Mali, "Tự sửa lỗi" có
  sẵn hai cách: tắt bước sửa shader "hằng số" (`WRAPPER_NO_PATCH_OPCONSTCOMP=1`), rồi bước "cắt hình". Hai cách này chưa
  được thử, vì app đang thử cách cho màn hình đen.
- **Hai bộ giải có sẵn không chạy được với DXVK 2.x:** ngoài câu hỏi ở trên, cả lớp `libbcn_layer.so` lẫn wrapper đều
  không bắt `vkCmdCopyBufferToImage2`, lệnh DXVK 2.x dùng để chép texture (đọc bảng tên hàm của hai file `.so`,
  29/12/2026). Vì vậy app có thêm bộ giải của riêng mình.
- **Bộ giải mới `libagvnbcn.so` (29/12/2026, mặc định tắt):** một lớp Vulkan đặt cạnh lớp cũ
  (`app/src/main/cpp/agvn/bcn`, `AgvnBcnLayer`). Nó trả lời và bắt lệnh của cả DXVK 1.x lẫn 2.x, đủ mọi loại BCn.
  - "Kiểu giả lập BCn" của game có thêm hai giá trị: `compute2` giải ra như `compute`; `astc` giải xong thì nén lại thành
    ASTC, loại GPU Mali tự đọc được. Với `astc`, ảnh BC2, BC3, BC7 giữ nguyên cỡ và BC1 lớn gấp 2; giải ra thì gấp 4 và 8.
  - Trên máy Mali, nút "Đổi DXVK sang bản 2.3.1" đổi luôn sang `compute2`; đổi về 1.10.3 thì về `compute`. Nút "Nén lại
    ảnh của game" (`bcn-astc`) có ở lỗi này và ở các lỗi hết RAM. Vẫn lỗi thì cấu hình về như trước. Không game nào tự
    đổi, vì **chưa đo trên máy Mali nào**.
  - Đo trên PC (Intel UHD 770, NVIDIA RTX 5060 Ti, lavapipe), khối ngẫu nhiên của mọi loại BCn, cả hai lệnh chép: BC6H và
    BC7 đúng như driver tự đọc; BC1–BC5 lệch tối đa một bậc màu (8 bit) so với Intel tự đọc. Bộ kiểm lỗi của Khronos,
    cả phần đồng bộ, không báo gì. Kiểm lại trên PC: `bash scripts/agvn/bcn/run-test.sh`.
  - `astc` làm mất một ít chi tiết: 44 ảnh kiểu game đạt trung bình 53,6 dB so với ảnh BCn, thấp nhất 35,5 dB (chữ nhỏ có
    viền trong suốt). Ảnh 4096×4096 trên UHD 770: BC7 giải ra mất 12,5 ms, nén ASTC 35 ms.
  - Ý tưởng lấy từ `github.com/leegao/bcn_layer` (MIT, commit `68b7292f`), mã viết lại: bản đó cần trình dịch `slangc`,
    và đọc mã thì thấy nó ghi đè push constant của game, đọc BC4, BC5 có dấu như không dấu. Ba lỗi còn mở ở đó: 48 (kẹt
    33 FPS) là do một cài đặt của wrapper mà lớp này không có; 49 (sai màu) và 50 (treo) phải thử trên máy Mali mới biết.
- **Test:** `AgvnDoctorTest.dxvkCannotReadACompressedTexture`, `AgvnBcnLayerTest`,
  `AgvnRepairTest.aFixTheGameClosedWithTooSoonGoesBackTried`.
- **Thử máy (máy Mali):**
  1. Av Director Life đang ở DXVK 2.3.1: mở game, hộp của Unreal hiện, bấm OK. Về thư viện, "Tự sửa lỗi" hỏi "Game tắt
     vì DXVK không đọc được texture nén", nút đầu "Đổi DXVK sang bản 1.10.3". Bấm: game mở lại và không còn hộp đó.
     Lần đầu có thể đen 1–2 phút, vì Unreal dịch shader.
  2. Nếu hiện hộp "Assertion failed … vkCreateShaderModule": "Tự sửa lỗi" đề nghị tắt bước sửa shader "hằng số". Bấm,
     game mở lại.
  3. Vòng thử: báo "Màn hình đen dù game vẫn chạy" cho một game, đến khi app thử một cách làm game tự tắt sớm (ví dụ
     DXVK 2.3.1 ở game trên). Game tắt; về thư viện thấy lại lỗi đã báo, dòng đầu "Với cách đang thử (…), game tự tắt
     sau … giây…", cấu hình đã về như trước, có nút thử cách tiếp theo. `su-kien.txt` có "Tự sửa lỗi: game tự tắt sau …
     giây khi đang thử …".
  4. Thêm một game mới: game vào container Proton 9, không có hộp "Đang chuẩn bị Wine mới". Game có phim WMV không chạy
     thì thanh vẫn mời "Chạy lại bằng Wine mới".
  5. Hồi quy: game đã thêm trên Proton 10 vẫn ở Proton 10 và chạy như trước.
  6. Bộ giải mới, một game DirectX 11 3D đang chạy tốt bằng 1.10.3: ở "Cấu hình" đổi DXVK sang 2.3.1, "Kiểu giả lập BCn"
     sang `compute2`. Hình đủ, đúng màu như 1.10.3; `wine-cuoi.txt` có `AGVN BCn: formats 0x… are unpacked on the GPU,
     colours kept as RGBA8`.
  7. Cùng game, cùng cảnh, DXVK 1.10.3, lần lượt `compute` rồi `astc` (dòng trên ghi `ASTC`): RAM của game, FPS, thời
     gian nạp; nhìn chữ nhỏ và ảnh trong suốt. Chơi 30 phút mỗi kiểu, không treo, FPS không kẹt ở một mức.

## Game chết khi quay lại app (bản 0.1.46)

Nhật ký ngày 16/10/2026 (Rj01608199, game 32-bit dùng Direct2D và Direct3D 11; vivo V2403A: Snapdragon 8 Gen 3, Adreno
750; bản 0.1.44 và 0.1.45): người chơi báo "đen màn hình, đơ máy". Cả 3 lần người chơi rời app rồi quay lại sau 28–59
giây, game tắt ngay khi app cho game chạy tiếp. Lần rời app 3 giây thì game chạy tiếp bình thường.

```
I AGVN    : game resumed after 30 s
I System.out: X connection to :0 broken (explicit kill or server shutdown).    (×5, mọi tiến trình Wine cùng lúc)
```

- **Vì sao:** X server của app chạy một vòng `epoll_wait` cho mọi kết nối (`XConnectorEpoll`, `xconnector_epoll.c`).
  `doEpollIndefinitely` trả `numFds >= 0`, nên khi `epoll_wait` bị ngắt (`EINTR`) vòng đó dừng và `shutdown()` đóng mọi
  kết nối. Wine thấy kết nối X đứt và thoát với mã 1. Trên Linux, `epoll_wait` trả `EINTR` sau khi tiến trình bị dừng
  rồi chạy lại (`man 7 signal`), và khi Android hay hệ điều hành của hãng đóng băng app ở nền rồi rã băng. Vì vậy chỉ lần
  rời app lâu mới làm game chết. Lỗi này có từ bản Winlator gốc. Luồng đọc từng client của ALSA (`waitForSocketRead`,
  `poll`) cũng dừng khi gặp `EINTR`.
- **Từ bản 0.1.46:** cả hai vòng chờ lại khi gặp `EINTR`. Mảng `events` của `epoll_wait` trước đây dùng chung cho ba
  luồng (X server, ALSA, SysV shm) chạy cùng lúc; giờ mỗi lần gọi có mảng riêng.
- **"Tự sửa lỗi" ở bản 0.1.45:** game tắt khi quay lại app bị tính là "tự tắt trước một phút" khi đang thử một cách, nên
  "Đổi DXVK sang bản 1.10.3" và "Đổi driver sang System" bị tính là không giúp. Từ bản 0.1.46, phiên có lúc bị dừng không
  tính như vậy (xem "Người chơi báo lỗi").
- **Chưa rõ:** phần "đen màn hình, đơ" trong lúc chơi. Ở lần 2 (30 phút), trước khi người chơi rời app, game không đổi
  hình 13 giây dù người chơi bấm 20 lần. Nhật ký Wine tắt, nên không biết game kẹt ở đâu. Cần nhật ký có "Bật debug
  Wine" và file `Game_d3d11.log`, `Game_dxgi.log` mà DXVK 1.10.3 ghi trong thư mục game.
- **Log của DXVK 1.x (bản 0.1.46):** DXVK 1.10.3, bản mặc định trên Mali, ghi log qua `std::cerr`, không tới log của
  Wine, nên nhật ký của game chạy bản đó không có dòng DXVK nào. Nó còn ghi mỗi DLL một file cạnh exe (`<exe>_dxgi.log`,
  `_d3d11.log`, `_d3d10.log`, `_d3d9.log`). Từ bản 0.1.46, các file đó được chép vào phiên chơi như log của engine
  (`AgvnEngineLogs`), nên "Gửi nhật ký" có chúng, và "Tự sửa lỗi" đọc phần cuối của chúng như log Wine (các lỗi DXVK
  trong bảng trên giờ nhận ra cả với DXVK 1.10.3). Test: `AgvnSessionLogTest.dxvkOneLogsSitNextToTheExe`.
- **Test:** `AgvnRepairTest.aSessionTheAppStoppedIsKnown`, `AgvnRepairTest.aFixTheGameClosedWithTooSoonGoesBackTried`.
  Phần C không có unit test: thử trên máy.
- **Thử máy:**
  1. Mở một game Windows, chơi một lúc, về màn hình chính, chờ 1–2 phút (tắt màn hình càng tốt), quay lại: game chạy tiếp,
     không tắt. `logcat -s AGVN System.out` không có "X connection to :0 broken".
  2. Làm lại với một game có tiếng: tiếng chạy lại khi quay lại (ALSA).
  3. Đang "Tự sửa lỗi" thử một cách, rời app một lúc rồi quay lại: cách đó không bị tính là "tự tắt" chỉ vì đã rời app.

## Game HTML không có chữ, nhật ký không có gì (bản 0.1.47)

Nhật ký ngày 16/10/2026 (Vệ Tinh Đức Miễn Phí v2.0.1, bản RPG Maker dạng web "JoiPlay universal", chạy bằng "Chạy nhẹ";
HONOR AAK-AN00: Snapdragon 8 Elite, Adreno 830, Android 17; bản 0.1.46): game vào được mà không có chữ. Gói nhật ký chỉ
có `app/chay-nhe.txt` (`runner=html`, `started=1`: trang đã mở, không lỗi, không ảnh nào để trống), `app/thiet-bi.txt`
và `app/logcat.txt`. Logcat là một dòng `--------- beginning of (HKS)…`: máy HONOR mã hoá logcat của app.

- **Vì sao không biết gì:** mọi thứ trang game báo (lỗi script, câu `[AGVN] skipped game error: …` của
  `html-compat.js`, phông hay file data không tải được) chỉ ghi vào logcat (`AgvnHtmlConsole`, tag `AgvnHtml`), và file
  game thiếu cũng vậy (`HTML game file missing`). Trên máy HONOR các dòng đó không đọc được. Gói gửi lúc 14:48 cùng ngày
  (bản 0.1.38) không có cả `chay-nhe.txt`: file này chỉ có khi game đang mở, vì thư viện đọc xong lần chơi đã kết thúc
  thì xoá nó.
- **Từ bản 0.1.47, `chay-nhe.txt` của game HTML có thêm** (`AgvnLightSession.keeper`):
  - `page`: 8 cảnh báo và lỗi đầu tiên của trang, mỗi câu một lần, kèm file và dòng trong thư mục game
    (`AgvnHtmlConsole.brief`: `… (/js/plugins/Tên plugin.js:12)`);
  - `missing`: 8 file đầu tiên trang xin mà thư mục game không có (phông, file data, tiếng, phim). Câu hỏi `HEAD` của
    `fs.existsSync` (`html-compat.js`) chỉ hỏi file có hay không, nên không tính;
  - `standIn`: ảnh `.png` thiếu (app đưa ảnh trong suốt) giờ cũng được ghi, như ảnh mã hoá (`… (missing)`). Tên ảnh mà
    một plugin tự xin để dò (`html-pictures.js`) không tính, trừ ảnh trong `img/system`.
  Mỗi danh sách cũng được nhớ trong bộ nhớ, nên một tiếng game xin lại mỗi lần phát, hay một tràng thông báo, không đọc
  và ghi file mỗi lần.
- **Lần chơi trước:** thư viện đọc xong lần chơi đã kết thúc thì giữ file thành `files/agvn/light-session-last.properties`
  (thay cho lần trước nữa). "Gửi nhật ký" của đúng game đó có thêm `app/chay-nhe-lan-truoc.txt`, nên gửi từ thư viện sau
  khi thoát game vẫn có.
- **Mỗi game Chạy nhẹ có nhật ký riêng (từ 29/12/2026, `AgvnLightLog`):** hai file trên chỉ có một lần chơi, chung cho mọi
  game Chạy nhẹ. Mở game khác, hay mở lại chính game đó, là mất lần bị lỗi. Nay khi thư viện đọc xong một lần chơi đã kết
  thúc, app ghi nó vào `AGVN-Player/logs/<tên game>/<giờ mở>/`, giữ 5 lần gần nhất như game Windows:
  - `tom-tat.txt`: runner, thư mục game, đã lên màn đầu chưa, lỗi, `missing`, `page`, `standIn`, lý do kết thúc (`end=`: của
    app khi game thoát bình thường, của Android khi tiến trình bị tắt);
  - `logcat-lan-choi.txt`: tối đa 128 KB cuối mà tiến trình của game ghi vào logcat từ lúc mở;
  - lần nào mkxp-z hay EasyRPG đã tự ghi một phiên có `loi-game.txt` thì dùng luôn phiên đó.
  Game mở bằng biểu tượng ngoài màn hình chính cũng vậy: trước đây lần chơi đó không có tên game, nên "Gửi nhật ký" của
  game không tìm ra. Test: `AgvnLightLogTest`.
- **`thiet-bi.txt`** có thêm dòng `WebView (game HTML): <phiên bản> · <gói>`: game HTML chạy trong WebView của máy, và máy
  bán ở Trung Quốc (như HONOR AAK-AN00) thường có WebView riêng của hãng, không phải bản của Google.
- **Chưa rõ:** vì sao Vệ Tinh Đức không có chữ. Cần gói nhật ký từ bản 0.1.47 (gửi lúc game đang mở, hay ngay sau khi
  thoát), có `page`, `missing` và dòng WebView.
- **Test:** `AgvnLightNotesTest`.
- **Thử máy:**
  1. Game RPG Maker MV/MZ "Chạy nhẹ": đổi tên một file trong `audio/se/` (tiếng con trỏ, như `Cursor1.ogg`), thêm dòng
     `console.warn('AGVN thu');` vào đầu một file trong `js/plugins/`, mở game, di con trỏ vài lần rồi bấm "Gửi nhật ký"
     trong menu Chạy nhẹ: `app/chay-nhe.txt` có `missing=` tên file tiếng đó một lần (dù tiếng phát nhiều lần) và
     `page=` có `AGVN thu (/js/plugins/<file>.js:1)`. `app/thiet-bi.txt` có dòng `WebView (game HTML): …`.
  2. Thoát game, về thư viện, bấm "Gửi nhật ký" của game đó trong menu ⋮: có `app/chay-nhe-lan-truoc.txt` với các dòng
     trên. "Gửi nhật ký" của một game khác thì không có file này. Mở và thoát thêm một game Chạy nhẹ khác, rồi gửi nhật ký
     của game đầu: vẫn có `<giờ mở>/tom-tat.txt` với các dòng trên và `logcat-lan-choi.txt`.
  3. Game chạy như trước: tiếng thiếu vẫn bị bỏ qua, ảnh thiếu vẫn để trống, không có hộp lỗi mới.

## App tự tắt khi mở game: tên quá dài cho WinHandler (bản 0.1.48)

Nhật ký ngày 16/10/2026 (OPPO PLE110: Snapdragon, Adreno 825, Android 16; bản 0.1.46). Người chơi gửi gói của hộp
"Ứng dụng vừa gặp lỗi. Xuất nhật ký để gửi AGVN?" (`AGVN-nhat-ky-<ngày>-<giờ>.zip`) khi hỏi về Song Tu Vo Lam đen màn
hình. Gói có logcat với 4 lần app tắt hẳn ngày 15/10, 16:23–16:27, mỗi lần một tiến trình mới:

```
E AndroidRuntime: FATAL EXCEPTION: pool-20-thread-1
E AndroidRuntime: java.nio.BufferOverflowException
E AndroidRuntime:   at java.nio.ByteBuffer.put(ByteBuffer.java:1329)
E AndroidRuntime:   at com.winlator.cmod.winhandler.WinHandler.lambda$setProcessAffinity$3(WinHandler.java:209)
```

- **Vì sao:** khi một cửa sổ game hiện ra, app gán nhân CPU cho tiến trình của nó (`assignTaskAffinity`). Cửa sổ không có
  `_NET_WM_PID` thì app gửi tên lớp cửa sổ (`WM_CLASS`, tức tên file exe) cho `agvn-winhandler.exe`. Gói tin chỉ có 64
  byte (`winhandler.c` cũng chỉ đọc 64; từ AGVN 7 có thêm 8 byte mã ở sau, xem "Chỉ nhận lệnh của app"), tên chiếm 14
  byte sau phần đầu, nên tên dài hơn 50 byte làm `ByteBuffer.put`
  ném lỗi trong luồng gửi, và lỗi đó tắt cả app. `WM_CLASS` được đọc như Latin-1 rồi ghi lại bằng UTF-8, nên mỗi byte
  của chữ Trung, Nhật thành 2 byte: tên exe 8 chữ Hán cộng `.exe` đã là 52 byte. `exec` và `killProcess` của Trình quản
  lý tác vụ cũng có lỗi này với lệnh hay tên dài. Lỗi có từ bản Winlator gốc.
- **Từ bản 0.1.48:** yêu cầu nào không vừa gói tin thì không gửi; `logcat -s AGVN` có `WinHandler request not sent`, và
  `su-kien.txt` có `Yêu cầu tới Windows không gửi được (quá dài): …`. Phía Windows chỉ đọc 64 byte và so cả tên, nên với
  tên dài như vậy việc gán nhân CPU vốn không có tác dụng: bỏ yêu cầu không đổi gì cho game.
- **Gói của hộp báo lỗi** (`DiagnosticsExporter`) trước đây chỉ có `thiet-bi.txt`, logcat, `last-crash.txt` và hai file
  log rời, không có lần chơi nào, dù app tắt lúc đang chơi. Từ bản 0.1.48 gói có thêm 3 lần chơi mới nhất của mọi game
  (`phien/<game>/<lần chơi>/`, xếp theo giờ trong tên thư mục), mỗi file tối đa 3 MB như các file khác.
- **Song Tu Vo Lam hiện hai mục ở "Thêm game":** thư mục có hai file exe (`SongTu_GameHub.exe` và `雙修武林.exe`), app
  không nhận ra engine, nên coi là một bộ nhiều game (`GameExeResolver.gameExes`) và hiện mỗi exe một
  mục (`Song Tu Vo Lam - SongTu_GameHub`, `Song Tu Vo Lam - 雙修武林`). App không biết exe nào là game, exe nào là bản
  chép hay trình mở. Cả ba lối tắt của game trên máy (hai container) có `agvn_last_start_ms=0`: chưa lần nào hiện hình.
  Lý do màn hình đen cần nhật ký "Gửi nhật ký" của chính game đó.
- **Test:** `DiagnosticsExporterTest`. Phần WinHandler không có unit test (cần Activity): thử trên máy.
- **Thử máy:**
  1. Mở một game Windows tên ngắn: game chạy như trước; `logcat -s AGVN` không có `WinHandler request not sent`.
  2. Trong game, "Quản lý tiến trình" → "Tác vụ mới", gõ một lệnh dài hơn 60 ký tự: app không tắt; `logcat -s AGVN` có
     `WinHandler request not sent`.
  3. Làm app gặp lỗi (hay chờ lần lỗi thật), mở lại app, bấm "Xuất": gói trong Download có thư mục `phien/` với 3 lần
     chơi mới nhất.

## Chạm làm app tắt: số ngón của touchpad bị lệch (bản 0.1.49)

Báo cáo ngày 16/10/2026 (POCO F8 Pro, Android 16, HyperOS 3; bản 0.1.42; một game Unity bản PC chạy Windows, đang ở màn
nạp lâu). Người chơi chạm liên tiếp khoảng 15 lần trong 2 giây rồi vuốt hai lần. Ở lần vuốt thứ hai app tắt hẳn, game mất
theo, không có hộp báo lỗi. Trước đó game vẫn chạy (153% CPU).

```
E AndroidRuntime: FATAL EXCEPTION: main
E AndroidRuntime: java.lang.NullPointerException: Attempt to read from field 'long com.winlator.cmod.widget.TouchpadView$Finger.touchTime' on a null object reference
E AndroidRuntime:   at com.winlator.cmod.widget.TouchpadView.handleTouchpadEvent(TouchpadView.java:319)
E AndroidRuntime:   at com.winlator.cmod.widget.TouchpadView.onTouchEvent(TouchpadView.java:199)
E AndroidRuntime:   at com.winlator.cmod.widget.InputControlsView.onTouchEvent(InputControlsView.java:744)
```

- **Vì sao:** `TouchpadView` giữ các ngón trong `fingers[]` nhưng đếm riêng bằng `numFingers`: cộng một mỗi lần đặt ngón,
  trừ một khi nhấc một ngón đang có. Chạm tới touchpad qua `InputControlsView` (ngón đặt trên nút điều khiển ảo ở lại nút
  đó) và qua `XServerDisplayActivity.dispatchTouchEvent` (bỏ mọi chạm khi game đang tạm dừng ⏸), nên có lúc ngón nhấc lên
  mà touchpad không biết. Ngón đó nằm lại trong mảng; lần đặt ngón sau ghi đè lên nó mà vẫn cộng thêm, nên số đếm trôi
  dần lên. Ở chế độ chạm giả lập màn cảm ứng, khi ngón số 1 đặt xuống lúc số đếm từ 2 trở lên, mã đọc thời điểm chạm của
  ngón số 0. Ngón 0 không có ở touchpad (đang trên nút ảo, hoặc đã bị ghi đè rồi nhấc), nên lỗi NullPointerException trên
  luồng chính tắt cả app. Số đếm lệch còn làm một lần chạm bị tính là hai ngón: nút trái đã nhấn không được nhả (kẹt nút
  trái). Lỗi có từ bản Winlator gốc.
- **Từ bản 0.1.49 (`TouchpadView`):**
  - lúc đặt ngón, ngón nào còn trong mảng mà không còn trên màn hình (không có trong sự kiện) thì bị bỏ, và nút chuột nó
    đang giữ được nhả (`dropFinger`);
  - số ngón được đếm lại từ mảng sau mỗi thay đổi (`countFingers`), nên không lệch được nữa;
  - ngón số 1 so thời điểm với một ngón khác đang có trên touchpad, không đọc thẳng ngón 0 (nay là `AgvnTouchPress`, xem
    dưới);
  - khi Android lấy lại cử chỉ (`ACTION_CANCEL`, như vuốt từ mép màn hình), nút chuột các ngón đang giữ được nhả;
  - lỗi khác lúc xử lý chạm thì ghi `touch not handled` vào `logcat -s AGVN` và một dòng `Lỗi xử lý chạm, đã bỏ qua: …`
    vào `su-kien.txt`, rồi bỏ các ngón: một lần chạm không bao giờ tắt app nữa.
- **Test:** `TouchpadView` không có unit test (cần View và X server); cú nhấn của chế độ màn cảm ứng có
  `AgvnTouchPressTest`. Còn lại thử trên máy.
- **Thử máy** (chế độ touchpad, có nút điều khiển ảo):
  1. chạm dồn dập 20 lần trong 2 giây rồi vuốt hai ngón;
  2. giữ một ngón trên nút ảo, ngón kia chạm và vuốt vùng game;
  3. đang chạm thì vuốt từ mép màn hình để gọi cử chỉ hệ thống, rồi quay lại game.

  Cả ba: app không tắt, con trỏ trong game ở đúng chỗ, không kẹt nút trái. Chạm một ngón vẫn là nhấn trái, chạm hai ngón
  vẫn là nhấn phải như trước.
- **Sau bản 0.1.148 (`AgvnTouchDrag`):** ngón đang kéo giữ chuột một mình. Đang kéo là: nút trái đang nhấn, ngón đã đi
  xa hơn một cú chạm (1/40 cạnh ngắn màn hình game) và đã đặt quá 200 ms. Ngón chạm thêm lúc đó (cạnh bàn tay, ngón cái
  kia) bị bỏ qua tới khi nó nhấc; trước đây nó biến cú kéo thành cuộn, thành chuột phải, hay thả đồ ở chỗ của nó. Ngón
  giữ yên thì chưa phải kéo: chạm nhanh ngón thứ hai vẫn là nhấn phải, vuốt hai ngón vẫn là cuộn. Ngón thứ hai chỉ chạm
  gần rồi nhấc, chưa cuộn nấc nào, thì ngón đang giữ đồ vẫn kéo tiếp được. Hai ngón xa nhau (chế độ màn cảm ứng) thì
  ngón di chuyển là ngón kéo: lòng bàn tay đặt sẵn không chặn ngón chơi; đổi lại, ngón đang giữ yên món đồ mất món đó
  nếu ngón kia trượt quá 200 ms.
- **Sau bản 0.1.148 (`AgvnTouchPress`, chế độ màn cảm ứng):** mỗi cú nhấn trái có chỗ nhấn và lúc nhả của riêng nó, và
  luôn nhả trước cú nhấn sau. Trước đó mọi ngón dùng chung một cờ và một chỗ:
  - chạm một cái rồi chạm hai ngón trong khoảng 70 ms là kẹt nút trái (1.408 trong 3.200 kiểu đã thử), Android lấy mất
    cú chạm thì nút trái giữ tới lần chạm sau;
  - ngón số 2, 3 không nhấn được gì (hai ngón đầu đang ở phím ảo): giờ ngón nào ở một mình trên hình cũng nhấn;
  - lần kéo đầu bên cạnh bàn tay đặt sẵn bắt đầu ở chỗ bàn tay: giờ nút nhả ở đó, và cú kéo bắt đầu ở chỗ ngón tay đặt
    xuống. Cú vuốt chưa quá 200 ms bên cạnh bàn tay thì vẫn không thành kéo.
- **Sau bản 0.1.148 ("Cách chạm", `AgvnTouchMode`, `AgvnTouchDialog`):** menu bên trái → Điều khiển → "Cách chạm", có tác
  dụng ngay trong game và nhớ theo game. Trước đó chỉ đổi được ở thư viện, và không có cách nào rê chuột bằng tay.
  - "Chạm là bấm" và "Bàn di chuột" là công tắc "Giả lập màn hình cảm ứng" của thư viện bật và tắt (`simTouchScreen`).
  - "Rê chuột" (thêm `agvnTouchPoint=1`): con trỏ hiện ra, đi theo ngón và không nhấn gì, để xem chú thích của game. Nhấc
    trước nửa giây mà chưa trượt thì là nhấn trái. "Kéo để xoay" (Camera 3D) đang bật thì trượt ngón vẫn là xoay.
  - "Nhấn giữ là chuột phải" (`agvnTouchHoldRight=1`), mặc định tắt: ngón nằm yên nửa giây thì nhấn phải tới khi nhấc. Khi
    bật, nút trái đợi xem ngón làm gì, nên chỉ kéo được món đồ khi ngón trượt ngay.
  - Đổi cách chạm giữa lúc ngón đang giữ thì nút chuột được nhả. Ở chế độ bàn di, chạm nhanh hai ngón chỉ còn là nhấn
    phải: trước đó ngón nhấc sau còn nhấn trái thêm một cái.
- **Sau bản 0.1.148 (bàn phím và kính lúp, `AgvnPictureShift`):** bàn phím Android mở thì hình dời lên, kính lúp bật thì
  hình phóng to, và chỗ chạm giờ đọc bằng đúng các số mà bộ vẽ dùng (cả hai bộ vẽ). Trước đó chạm được đọc như hình còn ở
  chỗ thường: gõ tên xong bấm OK thì trúng chỗ cao hơn, tới nửa màn hình, rồi hình còn nhảy theo con trỏ.
  - Hình đứng yên dưới ngón tay và bút. Bàn phím mở thì hình ở nguyên một chỗ tới khi bàn phím đóng. Kính lúp dời tới con
    trỏ khi ngón đã nhấc nửa giây, nên bấm đúp trúng cùng một chỗ.
  - Chuột thật, cần điều khiển và "Bàn di chuột" vẫn kéo hình đi theo con trỏ như trước.
  - Đang toàn màn hình hoặc "Vừa màn hình" cũng vậy (`AgvnPictureShift.fitted`). Trước đó bộ vẽ Vulkan để hình nằm yên: ô chữ
    ở thấp bị bàn phím che, và kính lúp không làm gì khi "Vừa màn hình".
  - Hình dời lên tới đúng chiều cao bàn phím (nửa hình tới ba phần tư): bàn phím máy cầm ngang che tới 64% màn hình, dời
    nửa hình thì ô chữ mới ló ra một phần và nút OK bên dưới vẫn bị che.
- **Sau bản 0.1.148 (phím ảo của game Windows, `AgvnKeyZone`, `AgvnKeyTouch`):** ngón đặt lệch ra ngoài hình của phím tới
  15% thì vẫn là bấm phím đó, bằng bên "Chạy nhẹ". Trước đó vùng nhận chạm đúng bằng hình vẽ, lệch một chút là thành chạm
  vào game.
  - Phần dư chỉ tính ở chỗ không có nút nào khác. Hai phím sát nhau thì phím gần ngón hơn nhận. Dải chữ cái và vùng xoay
    camera không có phần dư.
  - Ngón đang giữ một phím trượt sang phím khác thì phím cũ nhả, phím mới nhấn. Chỉ có giữa bốn phím mũi tên với nhau, hoặc
    giữa các phím tròn hay vuông cùng cỡ nằm cạnh nhau (cụm OK, Hủy, Menu, Chạy). Phím "Giữ", phím xoay camera và cột phím
    dẹt (Esc, Tab, Alt) không trượt. Không muốn hai phím trượt sang nhau thì ✎ cho chúng khác cỡ hoặc kéo ra xa.
  - "Rung khi chạm màn hình" rung 20 ms thay vì 50 ms; công tắc vẫn tắt sẵn như trước.

## Game chỉ vẽ bằng OpenGL, và nhật ký riêng cạnh file chạy (bản 0.1.50)

Nhật ký The Agnietta (cocos2d-x, JavaScript bằng SpiderMonkey `mozjs-33.dll`, 32-bit, Xiaomi 2510DRA23E, Mali-G57 MC2,
17/10/2026): game không vẽ khung nào hơn một phút, một nhân CPU bận 90–99%. Lần duy nhất game vẽ được (19 khung/giây ở
giây 79), game tự thoát với mã 0, không có hộp lỗi. "Tự sửa lỗi" cho thử "Đổi DXVK sang bản 2.3.1", dù game vẽ bằng
OpenGL (`glew32`, `opengl32`, qua Zink) và DXVK không chạy. "Gửi nhật ký" cũng không có `action_log.txt` và `thread.log`,
hai nhật ký của chính game nằm cạnh file chạy.

- **Game chỉ vẽ bằng OpenGL (`AgvnGlGame`):** file chạy, hoặc một DLL cạnh nó, nạp `opengl32`, và không file nào nạp
  Direct3D, DXGI hay DirectDraw (`d3d*`, `dxgi`, `ddraw`; `d3dcompiler_47` của ANGLE cũng tính là Direct3D). Chỉ xét game
  có engine app chưa biết: Unity, Unreal và các engine app đã biết tự nạp Direct3D lúc chạy, nên danh sách nạp không cho
  thấy. Game chưa ghi engine thì app nhận diện engine trước. Kết quả được nhớ theo file chạy trong lúc app mở.
  - Với game như vậy, `AgvnFixes.dxvk` trả về sai, nên các cách sửa chỉ đổi DXVK không được đề nghị: đổi bản DXVK,
    DXVK arm64ec, WineD3D, tắt async, giải nén mọi texture BCn, "Bật Đồng bộ khung hình".
  - Driver, chế độ dựng hình của Turnip, các bước sửa shader cho Mali, giả lập CPU và Wine cũ vẫn được đề nghị, vì
    OpenGL qua Zink cũng đi qua chúng.
- **Nhật ký riêng cạnh file chạy (`AgvnGameDirLogs`):** ngoài các tên nhật ký app đã biết (Unity, Unreal, Ren'Py,
  DxLib, BepInEx, DXVK 1.x, cheat AGVN), app chép thêm các file `*.log` và `*log*.txt` nằm ngay cạnh file chạy (không
  lấy `changelog.txt`), tối đa 8 file mới nhất. Như mọi nhật ký khác, file chỉ được chép khi được ghi trong lần chơi
  đó, và file lớn được cắt bớt phần giữa.
- **Test:** `AgvnGlGameTest`, `AgvnSessionLogTest.aGamesOwnLogsBesideItsExeComeToo`.
- **Thử máy:**
  1. The Agnietta: "Tự sửa lỗi" không còn "Đổi DXVK…"; "Gửi nhật ký" có `action_log.txt` và `thread.log` của lần chơi.
  2. Hồi quy: một game Unity và một game DirectX 9/11 vẫn có "Đổi DXVK…" trong "Tự sửa lỗi".

## Game có bản 32-bit và 64-bit: chạy bản 64-bit (bản 0.1.51)

Nhật ký Being Adik 0.12.1 (Ren'Py 7.4.10, realme RMX3686, Mali-G68 MC4, 17/10/2026): cửa sổ game đen, `log.txt` của
Ren'Py ghi mọi cách vẽ đều hỏng (gl2, angle2, gles2, gl, angle, gles, sw), lỗi cuối là "No matching GL pixel format
available". Game được thêm bằng `BeingADIK-32.exe`, vì tên này đứng trước `BeingADIK.exe` khi xếp theo tên (`-` đứng
trước `.`). Hai lý do cộng lại:

- OpenGL: Zink không khởi động được trên driver Vulkan 1.1 của Mali-G68 (`failed to load driver: zink`, thiếu
  `logicOp`), nên `gl2`/`gl` hỏng. App không có VirGL hay llvmpipe để thay.
- Direct3D: Ren'Py chuyển sang ANGLE (OpenGL ES trên Direct3D 11, qua DXVK). Nhưng chương trình 32-bit chạy qua wow64,
  và driver Mali không đặt được bộ nhớ đồ họa vào vùng 4 GB mà chương trình 32-bit với tới.
  `BeingADIK-32_d3d11.log` ghi 36 dòng `Mapping memory failed with VK_ERROR_MEMORY_MAP_FAILED`, rồi `Memory allocation
  failed`, rồi `Failed to create D3D11 device`. Nên `angle2`/`gles2` cũng hỏng.

Bản 64-bit `BeingADIK.exe` không bị giới hạn bộ nhớ này: ANGLE có DirectX 11 qua DXVK như các game 64-bit khác trên máy.

- **Thêm game (`GameExeResolver`, `AgvnExe64.twin`):** khi cạnh "`<Tên>`-32.exe" có "`<Tên>`.exe" là file 64-bit, app bỏ
  bản -32. Với game Ren'Py, bản 64-bit còn cần thư mục `lib/…windows-x86_64` (`lib/windows-x86_64`,
  `lib/py2-windows-x86_64`, `lib/py3-windows-x86_64`). Nếu `lib` chỉ có `windows-i686`, app giữ bản -32. Bộ công cụ PC
  (`agvn_profile_lib.resolve_exe`) làm giống vậy. Game đã thêm từ trước không đổi gì.
- **Cách sửa "Chạy bản 64-bit của game" (`exe-64`):** chỉ có cho game đang chạy "`<Tên>`-32.exe" mà có bản 64-bit như
  trên. Cách sửa này bật `agvnExe64` của game. Lúc mở game, `AgvnExe64.apply` đổi file chạy trong lệnh mở, giống
  `AgvnExeRedirect`; đường dẫn của game giữ nguyên. Nhật ký phiên ghi một dòng: "Chạy bản 64-bit của game: … thay cho
  …". "Tự sửa lỗi" trả lại `agvnExe64` như các cài đặt khác khi cách sửa không giúp được. Thứ tự trong danh sách cách sửa:
  - đứng đầu: lỗi mới `dxvk-map-32`, "Game báo thiếu DirectX", "Màn hình đen", "Game tự tắt, văng ra";
  - sau "Chạy nhẹ" (RPG Maker): game tắt ngay khi mở, game bị lỗi và tự tắt;
  - sau giả lập ổn định và mod: game đứng hình;
  - sau hạ Đồ họa: game hết RAM. Chương trình 32-bit chỉ có 4 GB bộ nhớ.
  - sau "Trả về cấu hình chạy tốt": lỗi khác.
- **Lỗi `dxvk-map-32`:** `"when": []`, nên app tìm cả khi game không tự tắt (Ren'Py để cửa sổ đen tới khi người chơi
  thoát). Trước bản này, app không thấy lỗi gì ở những lần chạy như vậy, nên chúng có thể được ghi là "chạy tốt". Khi DXVK không đặt được bộ nhớ đồ họa vào
  game, nó không tạo được thiết bị DirectX, nên dòng lỗi này không xuất hiện ở game chạy được.
- **Test:** `AgvnExe64Test`, `AgvnDoctorTest.aThirtyTwoBitGameGetsNoGpuMemory`,
  `test_toolkit.test_renpy_runs_its_64bit_exe`.
- **Thử máy:**
  1. Being Adik trên máy Mali: bấm "Tự sửa lỗi" → "Màn hình đen dù game vẫn chạy". Cách đầu tiên phải là "Chạy bản 64-bit
     của game (BeingADIK.exe)". Sau khi chọn, nhật ký có dòng "Chạy bản 64-bit của game", và `BeingADIK_d3d11.log`
     không có `VK_ERROR_MEMORY_MAP_FAILED`. Game hiện menu, nếu DXVK 64-bit chạy được trên máy đó.
  2. Thêm lại game Ren'Py 7 có cả hai file chạy: game được thêm bằng `<Tên>.exe`.
  3. Hồi quy: một game Ren'Py đang chạy tốt bằng bản -32 vẫn mở như cũ cho tới khi người chơi chọn cách sửa. Một game
     chỉ có một file chạy không có cách sửa này.

## Wine lỗi khi game gọi dịch vụ của Windows (bản 0.1.52)

Nhật ký Three Gals (Unreal Engine 5, bản đóng gói GameHub, Xiaomi 2510DPC44G, Snapdragon 8 Elite / Adreno 830,
app 0.1.42, 18/10/2026): ba lần chơi đều qua logo, rồi đúng một lỗi truy cập bộ nhớ trên luồng game, ngay sau khi
âm thanh của game khởi động. Unreal tự bắt lỗi đó (luồng `CrashReportingThread` gom thông tin máy), nên Wine không in
lỗi nào của nó, và game đứng màn hình đen tới khi tắt. Máy không hết RAM. Bản shipping của Unreal không ghi log
riêng, nên nhật ký Wine là tất cả những gì app có.

- Backtrace của lỗi: `rpcrt4.dll` (phần gọi dịch vụ, RPC) ← `sechost.dll` (`OpenSCManagerW`, mở trình quản lý dịch
  vụ của Windows) ← `ThreeGals-Win64-Shipping.exe`. Lỗi nằm trong Wine chứ không phải trong game.
- Game chạy trên Proton 10 (bản arm64ec): app 0.1.42 thêm game mới vào Proton 10. Từ 0.1.45 game mới vào Proton 9. Ở
  Proton 9, `NdrClientCall2` (phần đóng gói lời gọi RPC) là mã x64 chạy qua bộ giả lập; ở Proton 10 nó là mã ARM64EC,
  nên lời gọi đi theo đường khác.
- **Lỗi mới `wine-rpc-crash`:** dòng backtrace có `L"rpcrt4.dll"`. `"when": []`, nên app tìm cả khi game đứng màn hình
  đen rồi bị vuốt tắt (đọc phần cuối nhật ký Wine đã giữ lại, `AgvnDoctor.afterKill`). Thứ tự cách sửa: Chạy bằng Wine
  cũ (Proton 9, chỉ hiện cho game đang chạy Proton 10), giả lập CPU ổn định, gửi nhật ký. Trong nhật ký Three Gals, mỗi lần chơi có đúng một backtrace,
  chính là lỗi này; nhật ký Being Adik (Ren'Py) không có backtrace nào.
- **Test:** `AgvnDoctorTest.wineFailsInsideItsRpc`.
- **Thử máy:**
  1. Three Gals đang chạy Proton 10: mở game, chờ màn hình đen, thoát hoặc vuốt tắt app. Lần mở app sau, app hỏi
     "Wine bị lỗi khi game gọi dịch vụ của Windows", cách đầu tiên là "Chạy bằng Wine cũ (Proton 9)". Chọn xong, game
     qua được cảnh đầu và nhật ký không còn backtrace `rpcrt4.dll`. Nếu vẫn lỗi trên Proton 9, gửi nhật ký mới.
  2. Hồi quy: một game Unreal và một game Unity đang chạy tốt không bị hỏi gì sau khi chơi.

## Game RPG Maker dừng ở màn tiêu đề: tên file viết khác trên điện thoại (bản 0.1.53)

Báo cáo ngày 18/10/2026 (`BAO-CAO-LOI-AGVN-PLAYER-RGSS.md`: một game RPG Maker VX Ace có kèm RTP, Android 16, Mali-G57,
mức máy YEU, bản 0.1.52). Ở "Chạy nhẹ", logo chạy xong, vào màn tiêu đề thì game dừng:

```
Script '<script âm lượng>' line N: Errno::ENOENT occurred.
No such file or directory - Audio/BGM/bgm<6 chữ Nhật>
  ... in `bgm_play': No such file or directory - Audio/BGM/bgm������������������ (Errno::ENOENT)
  from Scene_Title:133:in `play_title_music'
```

Người báo đã kiểm trên PC và trong file zip chép sang máy: file có thật, tên trong dữ liệu game (`System.rvdata2`) khớp
từng byte với tên file, dạng NFC. Trên Windows game chạy bình thường.

- **mkxp-z tìm file thế nào:** lúc mở game, mkxp-z ghi lại tên mọi file trong thư mục game
  (`FileSystem::createPathCache`): chữ A–Z hạ thành chữ thường, mọi byte khác giữ nguyên. Khi game hỏi một file,
  mkxp-z cũng chỉ hạ A–Z ở tên đó rồi so với danh sách theo từng byte (`openRead`). Vậy tên trên máy phải giống từng byte
  tên game hỏi, chỉ trừ hoa thường của A–Z. Tên đi thẳng từ Ruby tới PhysFS, không qua JNI hay bảng mã nào.
- **Đã thử:** dựng lại đúng đoạn tìm file này của mkxp-z với PhysFS 3.2.0 cho Android arm64 (NDK 29, chạy bằng qemu).
  Tên Nhật dạng NFC được tìm thấy. `ENOENT` chỉ xảy ra khi tên trên máy khác byte với tên game hỏi, ví dụ tên lưu dấu
  tách rời khỏi chữ (NFD: `ガ` = `カ` + `゙`). Vậy nhiều khả năng tên file trên điện thoại khác tên trong dữ liệu game,
  do công cụ chép hoặc giải nén. Nhật ký lần này không có tên file trên máy, nên chưa biết chắc.
- **Dòng thứ hai đầy dấu `�`:** mkxp-z tạo câu lỗi dạng byte không mã (`ASCII-8BIT`). Khi ghép câu đó với dòng có tên
  script tiếng Nhật, Ruby thay mỗi byte ngoài ASCII bằng một `�`. Tên game hỏi vẫn đúng: 18 byte là 6 chữ.
- **Tên game hỏi và tên trên máy có thể khác nhau ở:**
  - dấu và dấu kana viết tách (NFD) thay cho viết liền (NFC);
  - hoa thường của chữ ngoài A–Z: Windows bỏ qua, mkxp-z thì không. Ví dụ chữ Latin có dấu, chữ toàn chiều rộng
    `Ａ`/`ａ`, chữ Hy Lạp, chữ Nga;
  - vài dấu tiếng Nhật mà bộ giải mã Shift_JIS và Windows (CP932) viết khác nhau: `〜`/`～`, `‖`/`∥`, `−`/`－`, `¢`/`￠`,
    `£`/`￡`, `¬`/`￢`, `—`/`―`.
- **Từ bản 0.1.53 (`agvn_files.rb`, script AGVN mà mkxp-z nạp trước game):** khi mkxp-z báo không có file ở
  `Audio.bgm_play`, `bgs_play`, `me_play`, `se_play`, `Bitmap.new`, `Graphics.transition` hay `Graphics.play_movie`, app
  tìm trong thư mục game, từng thư mục một, tên giống tên game hỏi sau khi bỏ ba khác biệt trên. Cách so: chuẩn hoá NFD,
  hạ chữ theo Unicode, đưa các dấu Nhật về một kiểu. Tìm thấy thì app hỏi mkxp-z lại bằng tên trên máy. Kết quả được nhớ
  trong lần chơi đó, nên file dùng nhiều (tiếng bấm nút) không phải tìm lại.
  - Chuẩn hoá Unicode cần hai file của Ruby 3.1.3 (`lib/unicode_normalize/normalize.rb`, `tables.rb`; giấy phép Ruby).
    mkxp-z không mang thư viện Ruby nào, nên app chép hai file này vào `files/rgss/ruby`. Thiếu chúng thì app vẫn tìm
    được tên khác hoa thường hay khác dấu Nhật, và game vẫn mở như trước.
  - Game không chậm thêm: chỉ khi mkxp-z không thấy file thì mới có bước tìm này.
  - File không có thật thì game vẫn dừng với lỗi của chính nó. Hộp lỗi vẫn chỉ đúng dòng script của game, không chỉ
    vào `agvn_files.rb`, và câu lỗi giữ nguyên chữ Nhật (UTF-8) thay vì một `�` cho mỗi byte.
- **Nhật ký `tim-tep.txt`:** mỗi tên tìm ra theo cách trên ("Tìm ra: game hỏi …, trên máy là …") và mỗi file không có
  ("Không có: game hỏi …; gần nhất trong <thư mục>: …", kèm 3 tên gần nhất) được ghi một lần. Chữ ngoài ASCII có kèm mã
  Unicode (`<30AB 3099>`), tối đa 40 dòng mỗi lần chơi. Khi game dừng vì lỗi, file nằm trong thư mục phiên
  (`AGVN-Player/logs/<game>/<giờ>/`). "Gửi nhật ký" cũng gửi kèm (`app/tim-tep.txt`) khi đó là game vừa chơi.
- **Lỗi 2 của báo cáo ("Chạy bằng Windows" → hộp "No access to memory location."):** đây là lỗi `ERROR_NOACCESS` khi
  `DllMain` của `RGSS301.dll` gặp lỗi truy cập bộ nhớ, như ca của bản 0.1.42 (xem "DLL ở bộ nhớ chung" ở trên). Ca đó
  chạy Proton 10. Game thêm từ 0.1.45 vào Proton 9, nơi nguyên nhân đó không có. Nhật ký lần này không ghi bản Wine và
  không bật nhật ký Wine, nên chưa biết nguyên nhân.
  - Từ 0.1.53, `tom-tat.txt` của mỗi phiên Windows có dòng `Wine: …` (`proton-9.0-arm64ec` hoặc
    `Proton-10.0-4-arm64ec-9`).
  - Cần thêm: bật "Bật debug Wine", chạy game bằng Windows một lần, rồi "Gửi nhật ký".
- **Test:**
  - `scripts/agvn/mkxp-z/test-agvn-files.rb` (trên PC, Ruby 3.1 trở lên): tìm file như mkxp-z với tên NFD, chữ toàn chiều
    rộng khác hoa thường, dấu `～`, thư mục tên Nhật, file thiếu thật, và khi không có thư viện chuẩn hoá;
  - `AgvnRgssConfigTest.filesLogGoesWithItsOwnGameOnlyAndOnlyWithALine`.
- **Thử máy:**
  1. Game của báo cáo ở "Chạy nhẹ": vào màn tiêu đề và có nhạc. Nếu game vẫn dừng, gửi nhật ký: `tim-tep.txt` cho biết
     tên file trên máy.
  2. Một game VX Ace thử, có `Audio/BGM/bgmガイド.ogg` làm nhạc tiêu đề và `Graphics/Pictures/ゲーム.png`. Trên PC đổi tên
     hai file sang NFD, rồi chép thư mục sang máy và chạy: có nhạc, có ảnh, `tim-tep.txt` có hai dòng "Tìm ra". Lệnh
     PowerShell đổi tên trong thư mục game (file và thư mục sâu nhất trước):
     `Get-ChildItem -Recurse | Sort-Object { $_.FullName.Length } -Descending | % { $n = $_.Name.Normalize([Text.NormalizationForm]::FormD); if ($n -ne $_.Name) { Rename-Item -LiteralPath $_.FullName -NewName $n } }`
  3. Hồi quy: game RPG Maker tên file ASCII vẫn chạy như cũ, FPS không đổi, và "Gửi nhật ký" không có `tim-tep.txt`.
  4. Một game Windows bất kỳ: `tom-tat.txt` của phiên có dòng `Wine: …` đúng với Wine của game.

## Tên file bị giải nén sai bảng mã (bản 0.1.54)

Nhật ký Rj245859 (RPG Maker VX Ace, gói AGVN có cheat, nubia Z2465N, Unisoc UMS9620, Mali-G57, bản 0.1.53,
18/10/2026). Ở "Chạy nhẹ", game vẫn dừng ở màn tiêu đề với `Errno::ENOENT` cho `Audio/BGM/bgmオープニング`. Lần này
`tim-tep.txt` cho thấy tên file trên điện thoại:

```
Không có: game hỏi "Audio/BGM/bgmオープニング" <30AA 30FC 30D7 30CB 30F3 30B0>; gần nhất trong "Audio/BGM":
  "bgm銉曘偅銉笺儷銉�3.ogg" <9289 66D8 5045 9289 7B3A 5137 9289 FFFD>, "bgm1.ogg", "bgm5.ogg"
```

- **Vì sao:** công cụ giải nén trên máy đọc byte UTF-8 của tên tiếng Nhật như thể chúng là mã Trung Quốc (GB18030),
  rồi lưu tên đã đọc sai đó. `bgm銉曘偅銉笺儷銉�3.ogg` chính là `bgmフィールド3.ogg`. Byte cuối của chữ `ド` không đọc
  được thành chữ Trung nào nên thành `�`, và byte đó mất hẳn. Viết lại tên trên máy bằng GB18030 thì ra đúng byte UTF-8
  của tên trong game, chỉ thiếu byte đã mất. Lỗi không nằm ở game hay ở mkxp-z: trên máy, các file của game đã mang tên
  khác.
- **Từ bản 0.1.54 (`agvn_names.rb`, dùng trong `agvn_files.rb`):** khi không có tên nào khớp theo cách của bản 0.1.53,
  app đọc ngược tên trên máy. Nó viết lại tên đó bằng từng bảng mã mà công cụ giải nén có thể đã dùng nhầm (GB18030,
  Shift_JIS/CP932, Big5, CP949, CP437, Windows-1252, ISO-8859-1), rồi so với tên game hỏi viết bằng các bảng mã tên file
  hay dùng (UTF-8, Shift_JIS/CP932, GB18030, Big5, CP949). Mỗi `�` thay cho 1–2 byte ngoài ASCII đã mất.
  - Tên đọc ngược không mất byte nào thì được dùng ngay.
  - Tên có byte mất chỉ được dùng khi trong thư mục chỉ có đúng một tên như vậy khớp (không tính khác phần đuôi). Nếu
    có hai tên cùng khớp, app không đoán, và game báo lỗi như cũ.
  - Tên không phải UTF-8 (công cụ giữ nguyên byte, ví dụ byte Shift_JIS) được so thẳng theo byte.
  - Ruby trong mkxp-z có sẵn mọi bảng mã này (`--with-static-linked-ext`, `libenc.a`, `libtrans.a`). Việc đọc ngược chỉ
    chạy khi mkxp-z không thấy file, mỗi thư mục làm một lần.
- **Nhật ký:** dòng "Tìm ra" có thêm cách tên bị hỏng, ví dụ `tên bị giải nén sai bảng mã: UTF-8 đọc thành GB18030`
  hoặc `Windows-31J giữ nguyên byte`.
- **Cách sạch nhất vẫn là giải nén lại** bằng công cụ cho chọn bảng mã của tên file, và chọn UTF-8. Khi hai tên gốc
  khác nhau chỉ ở byte đã mất, công cụ giải nén sai đã ghi đè file này bằng file kia, và app không lấy lại được file bị
  đè.
- **"Chạy bằng Windows" vẫn hiện "No access to memory location."**, cả ba lần, với `Wine: proton-9.0-arm64ec` (dòng mới
  của 0.1.53). Vậy Proton 9 cũng gặp, dù `ntdll.so` của Proton 9 (gói `proton-9.0-arm64ec`) đọc DLL ở bộ nhớ chung vào
  bộ nhớ thường (`noexec file system, falling back to read`). Nguyên nhân của bản 0.1.42 (Proton 10 ánh xạ DLL không có
  quyền chạy) không áp dụng ở đây, và chưa biết nguyên nhân. Nhật ký mặc định không có kênh `warn` của Wine. Cần bật
  "Bật debug Wine" (mặc định `warn+all,err+all,fixme+all`), chạy game bằng Windows một lần rồi gửi nhật ký. Trong lúc
  chờ, "Tự sửa lỗi" vẫn đề nghị "Chạy nhẹ" trước.
- **Test:** `scripts/agvn/mkxp-z/test-agvn-files.rb`, với đúng các tên trong nhật ký này (một tên mất byte, một tên có
  chữ vùng riêng U+E15C, một tên không mất byte), tên UTF-8 đọc thành Windows-1252, byte Shift_JIS giữ nguyên, và hai
  tên mất byte cùng khớp (không chọn tên nào). Bài thử nạp sẵn các bảng mã trước khi xoá `$LOAD_PATH`, vì Ruby trên PC
  nạp chúng từ thư viện, còn mkxp-z có sẵn.
- **Thử máy:**
  1. Rj245859 trên nubia Z2465N (chưa giải nén lại): "Chạy nhẹ" vào màn tiêu đề, có nhạc. "Gửi nhật ký" có
     `tim-tep.txt` với các dòng "Tìm ra … UTF-8 đọc thành GB18030".
  2. Chơi tiếp vài cảnh có tiếng và ảnh tên tiếng Nhật: không dừng vì `ENOENT`.
  3. Hồi quy: một game RPG Maker tên file đúng vẫn chạy như cũ, không có dòng nào trong `tim-tep.txt`.

## Game 32-bit màn hình đen trên Mali: nhật ký của wrapper (bản 0.1.55)

Nhật ký The Clumsy Witch Seris (WOLF RPG, `GamePro.exe` 32-bit, DirectX 9; vivo V2160, Dimensity 700, Mali-G57 MC2,
driver System Vulkan 1.1; Proton 9; bản 0.1.54; 19/10/2026): năm lần mở, màn hình đen.

- DXVK 1.10.3 (`GamePro_d3d9.log`) tạo thiết bị DirectX 9 bảy lần. Lần nào cũng gặp `Mapping memory failed with
  VK_ERROR_MEMORY_MAP_FAILED` rồi `Memory allocation failed`: chương trình 32-bit không nhận được bộ nhớ đồ họa. "Tự sửa
  lỗi" nhận ra lỗi `dxvk-map-32` (bản 0.1.52). Game không có bản 64-bit. Driver Turnip không chạy trên Mali. Lần thử
  WineD3D cũng không vẽ được: Zink không khởi động trên driver Vulkan 1.1 này (`failed to load driver: zink`), nên không có
  OpenGL. Nhật ký riêng của game (`Game_ErrorLog.txt`) đầy dòng "次の文字がキャッシュできませんでした" (không tạo được
  ảnh cho chữ). Lần mở sau, game báo "前回の起動失敗を検知しました" (đã thấy lần mở trước bị lỗi).
- **Vì sao bộ nhớ không vào được:** chương trình 32-bit chỉ dùng được địa chỉ dưới 4 GB, mà driver Mali đặt bộ nhớ đồ
  họa ở địa chỉ cao. Wine (winevulkan của Proton 9 có `VK_EXT_map_memory_placed`) xin wrapper đặt bộ nhớ vào một chỗ dưới
  4 GB. Wrapper của app (`libvulkan_wrapper.so`, bản Pipetto, đọc mã máy) giả lập việc này:
  - nó tự xin bộ nhớ theo "Loại tài nguyên" (`WRAPPER_RESOURCE_TYPE`): `auto` thử dma-heap
    (`/dev/dma_heap/system-uncached`, không có thì `/dev/ion`), rồi AHardwareBuffer, rồi bộ nhớ của chính driver
    (`opaque`); `dmabuf`, `ahb` và `opaque` chỉ dùng một cách;
  - rồi `mmap` file của bộ nhớ đó vào đúng địa chỉ Wine đưa (`MAP_FIXED`).

  Một bước trong đó hỏng trên máy này. Đến bản 0.1.54, wrapper không ghi gì ra, nên chưa biết bước nào.
- **Từ bản 0.1.55:** mỗi phiên Windows đặt `WRAPPER_LOG_LEVEL=error` và `WRAPPER_LOG_FILE=stdout`. Lỗi của wrapper
  vào đầu ra của Wine, và phiên giữ lại phần cuối trong `wine-cuoi.txt`. Các dòng có dạng `[error]: mmap failed: error
  <errno>`, `[error]: Failed to import dmaheap memory, res <mã Vulkan>` hay `[error]: Placed address/mapped address
  mismatch`. Khi mọi thứ chạy tốt, wrapper không ghi dòng nào. Nếu người chơi đã tự đặt `WRAPPER_LOG_LEVEL` thì app giữ
  nguyên.
- **"Đổi loại bộ nhớ đồ họa" (từ 29/12/2026, `AgvnMemoryType`):** với `dxvk-map-32`, "Tự sửa lỗi" có thêm hai nút đổi
  "Loại tài nguyên" của riêng game đó: kiểu 1 là `opaque`, kiểu 2 là `ahb`. Mặc định vẫn là `auto`.
  - Thứ tự này theo mã nguồn của wrapper (Pipetto-crypto/mesa, `wrapper_device_memory.c`, commit `6eff1712`; mã máy của
    bản trong app khớp): `auto` chỉ sang cách sau khi **không xin được** bộ nhớ, không sang khi xin được mà không
    `mmap` được. Máy báo "Mapping memory failed" vì vậy chưa bao giờ thử `opaque`. `ahb` chỉ khác `auto` khi `auto` đã
    dừng ở dma-heap. Với AHardwareBuffer, wrapper `mmap` file đầu tiên của nó, có máy file đó không chứa bộ nhớ.
  - Driver không cấp loại vừa đổi (`gpu-refused`) thì nút của kiểu còn lại đứng đầu.
  - Wrapper bản 17/12/2026 thử mọi file của AHardwareBuffer. Script dựng bản đó: `scripts/agvn/wrapper/build-wrapper.sh`
    (chưa dựng lần nào).
- **Nói trước:** thêm game 32-bit dùng DirectX trên máy Mali có Vulkan dưới 1.2 thì app nói có lẽ không chạy được, và
  nhắc dùng bản 64-bit nếu có (`AgvnGameFit`). Khi có cách chạy được thì bỏ câu này.
- **Thử máy:**
  1. The Clumsy Witch Seris trên vivo V2160 (bản 0.1.55, `auto`): "Gửi nhật ký" có `wine-cuoi.txt` với các dòng
     `[error]: …` của wrapper.
  2. Hồi quy: một game chạy tốt không có dòng `[error]:` nào trong `wine-cuoi.txt`, FPS như cũ.
  3. Game ở bước 1: thoát, chọn "Đổi loại bộ nhớ đồ họa (kiểu 1)", game mở lại. Vẫn đen thì thoát và chọn kiểu 2. Ghi lại
     kiểu nào có hình, và gửi nhật ký của cả hai lần.

## Bấm không ăn trong game Unity: nhật ký nói cú bấm đi đường nào (bản 0.1.55)

Nhật ký Female Anchor Next Door (Unity IL2CPP 64-bit, gói GameHub có `agvncheat.dll`; itel S666LN, Helio G99 MT6789,
Mali-G57 MC2; chuột Bluetooth "BT5.2 Mouse"; bản 0.1.54; 19/10/2026): "click không ăn". Ba phiên, game vẽ bình thường
(cửa sổ DXVK 818×395). Lúc mở có 43 giây đứng hình (game nạp).

- **Nhật ký không đủ để biết vì sao:**
  - App bật "Chạm gửi như chuột thật, có raw input" (game dùng Unity Input System): chạm và chuột đi qua
    `agvn-winhandler.exe` (SendInput), vì Input System chỉ đọc chuột từ raw input. Khi `agvn-winhandler.exe` chưa báo sẵn
    sàng, khi chuột tương đối hay "Tắt chuột" đang bật, cú bấm đi bằng sự kiện X, và game không thấy. Nhật ký chỉ có dòng
    "Chuột BT5.2 Mouse: app nhận cú bấm (app đang giữ chuột)", không nói cú bấm đi đường nào.
  - Game được thêm bằng lối tắt riêng, không qua "Thêm game", nên app không lưu engine ("engine chưa rõ"). Vì vậy
    `Player.log` của Unity không được lấy. Đây là nơi Unity ghi lỗi khi một cú bấm tới được game mà nút không chạy.
- **Từ bản 0.1.55:**
  - `su-kien.txt` ghi cú bấm đầu tiên của mỗi phiên (chạm hay chuột): "Cú bấm đầu tiên tới game qua agvn-winhandler.exe
    (raw input)", hoặc "Cú bấm đầu tiên đi bằng sự kiện X, không có raw input: …" kèm lý do (`agvn-winhandler.exe` chưa
    báo sẵn sàng, chuột tương đối, "Tắt chuột"). Chỉ khi chế độ raw input đang bật cho game.
  - Game chưa lưu engine thì app lấy engine theo thư mục của file chạy (`GameExeResolver.detectEngine`) để chép nhật ký
    engine (`Player.log` của Unity...) và để theo dõi crash của Unity. `su-kien.txt` ghi "Engine theo thư mục game: …".
    Các cài đặt khác theo engine (chất lượng Unity, giảm RAM) vẫn chỉ áp dụng cho game thêm qua "Thêm game".
- **Test:** `AgvnEngineLogsCopyTest.aGameWithoutAStoredEngineGetsTheOneItsFolderShows`.
- **Thử máy:**
  1. Female Anchor Next Door (bản 0.1.55): bấm vài lần ở màn đầu bằng chạm và bằng chuột, rồi "Gửi nhật ký". Nhật ký có
     dòng "Cú bấm đầu tiên …" và `Player.log` của game.
  2. Hồi quy: game Unity đã chạy tốt (như Open At Nine) vẫn nhận chạm như trước; nhật ký ghi "qua agvn-winhandler.exe
     (raw input)".

## Game nạp lâu bị dừng khi rời app, và game tự thoát sau khi nạp script (bản 0.1.59)

Nhật ký The Agnietta (Pixel Game Maker MV: cocos2d-x 3.17.1, `mozjs-33.dll`, `libvlc`, 32-bit; bản Việt hoá có
cheat; Galaxy Z Fold4 SM-F936N, Snapdragon 8+ Gen 1, Adreno 730; Proton 9, OpenGL qua freedreno; 0.1.57 và 0.1.58;
19/10/2026): "crash và out". Năm phiên, không phiên nào có cửa sổ game.

- **Game cần khoảng 56 giây chạy liên tục mới mở cửa sổ:** `action_log.txt` của game ghi `projectFilePath` ngay khi
  mở, rồi 56 giây sau mới tới `InputManager Init`. Trong lúc đó FPS là 0 và một luồng bận 41–84% một nhân.
- **Bốn phiên bị dừng trước mốc đó:** người chơi rời app khi game đang nạp. Winlator dừng các tiến trình Wine khi app
  xuống nền (`ProcessHelper.pauseAllWineProcesses`), nên thời gian ở ngoài app không được tính. Thời gian game thật sự
  chạy là khoảng 55, 33, 43 và 35 giây. Ba phiên kết thúc bằng vuốt tắt app. Phiên cuối (0.1.58) còn đang nạp lúc gom
  nhật ký.
- **Phiên còn lại tự thoát:** phiên 22:00:58 chạy được khoảng 58 giây. Game khởi tạo OpenGL (`FD725`, OpenGL 3.3 Mesa
  26.3) và tới `# ScriptingCore Start` (máy JavaScript SpiderMonkey). Một giây sau Wine kết thúc.
  - Không có dòng "Unhandled exception" hay báo cáo của winedbg. Wine in các dòng này dù `WINEDEBUG` đặt thế nào
    (`AgvnWineTail`), nên game không crash theo kiểu thường. Nó tự thoát hoặc tự đóng.
  - "Mã thoát 0" là của `wine explorer` mở game, không phải của game, nên không nói được game kết thúc thế nào.
  - Vì sao game thoát thì nhật ký này chưa đủ để biết.
  - Không nơi nào ghi phần 32-bit chạy bằng gì. `moi-truong.txt` được ghi trước khi bộ khởi chạy đặt `HODLL`, và logcat
    cắt dòng biến môi trường ở khoảng 4000 ký tự, trước `HODLL`. Theo mặc định là FEXCore 2601 (logcat có
    `fexcoreVersion in use: 2601`).
- **Từ bản 0.1.59:**
  - **Game đang khởi động nạp tiếp khi người chơi rời app (`AgvnLoadAway`).** "Đang khởi động" là lúc game chưa vẽ
    khung nào (`AgvnStartupProgress`).
    - Rời app lúc đó thì Wine không bị dừng. `su-kien.txt` ghi "Rời app khi game còn đang khởi động: game nạp tiếp…".
    - Khi game lên hình mà người chơi vẫn ở ngoài, game dừng ngay như trước: "Game đã lên hình khi người chơi ở ngoài
      app". Nếu sau 15 phút game vẫn chưa lên hình thì cũng dừng.
    - Game đã lên hình thì rời app vẫn dừng ngay như trước. Ảnh thu nhỏ (picture-in-picture) không đổi.
    - Chỉ tốn pin lúc game đang nạp ở nền, là lúc người chơi đang chờ nó.
  - **`su-kien.txt` ghi bộ giả lập (`AgvnEmulatorNote`):** "Giả lập 32-bit: FEXCore 2601 (libwow64fex.dll)" hoặc
    "WOWBox64 0.4.2 (wowbox64.dll)" với Wine arm64ec, và "Giả lập x86: Box64 …" với Wine x86-64.
- **Test:** `AgvnLoadAwayTest`.
- **Việc tiếp cho The Agnietta (thử tay):**
  1. Bật "Bật debug Wine" rồi mở game. **Giữ app trên màn hình** ít nhất 2 phút, tới khi game lên hình hoặc tự thoát.
     Rồi "Gửi nhật ký": Wine sẽ ghi cảnh báo và lỗi của mọi kênh lúc game thoát.
  2. Nếu game vẫn thoát sau `ScriptingCore Start`: cài đặt game → "Giả lập 32-bit" đổi FEXCore sang WOWBox64, rồi thử
     lại. Máy JavaScript của game tự sinh mã x86 lúc chạy, và hai bộ giả lập dịch phần mã đó khác nhau.
- **Thử máy (0.1.59):**
  1. Mở một game Windows nạp lâu (The Agnietta), rời app ngay khi màn còn đen, chờ 1–2 phút rồi quay lại: game đã
     qua bước nạp. `su-kien.txt` có "Rời app khi game còn đang khởi động" và, nếu game lên hình lúc anh ở ngoài, "Game
     đã lên hình khi người chơi ở ngoài app". Dòng "Giả lập 32-bit: …" có ở đầu phiên.
  2. Hồi quy: rời app khi game đã chạy, game dừng ngay. Quay lại, game chạy tiếp như trước.

## DLL cheat cạnh file chạy thiếu hàm Wine cần; công cụ tên tiếng Nhật thành game riêng (bản 0.1.60)

Báo cáo ngày 20/10/2026 (コトネイロ, bản có bảng cheat): game không mở được trên điện thoại.

- **Vì sao:**
  - Wine báo `unimplemented function version.dll.GetFileVersionInfoSizeW` rồi game dừng ngay khi mở.
  - `version.dll` cạnh EXE là của bảng cheat. Nó chỉ chuyển tiếp 3 hàm game gọi tới `version.dll` của hệ thống.
  - App nạp DLL cạnh EXE trước bản của Wine (`GameDllOverrides`: native trước). `mmdevapi`, phần âm thanh của Wine,
    cũng dùng `version.dll`, nên nó lấy bản của cheat và thiếu `GetFileVersionInfoSizeW`. Trên Windows, `mmdevapi` không
    gọi hàm này nên cheat vẫn chạy được trên PC.
  - Phía game đã sửa: `version.dll` của cheat chuyển tiếp đủ 17 hàm của `version.dll` hệ thống.
- **Từ bản 0.1.60, "Tự sửa lỗi" nhận ra lỗi này (`dll-function`):**
  - Dấu hiệu là dòng "Unimplemented function X.dll.Y called" của Wine, hoặc của winedbg.
  - Nếu `X.dll` nằm cạnh file chạy của game, app có nút "Dùng X.dll của Wine thay bản đi kèm game" (`dll-wine`,
    `AgvnDllProxy`): game chạy lại với bản DLL của Wine. Cheat hoặc mod trong file đó không chạy, file của game giữ
    nguyên.
  - Nếu chính DLL của Wine thiếu hàm thì app không có nút này, chỉ có "Gửi nhật ký".
  - Mỗi game chỉ được đề nghị một lần. Cách sửa này dùng chung cách của "mods-off" (`AgvnMods.withBuiltin`).
- **Hai game trong một thư mục:**
  - Thư mục có `コトネイロ.exe` (game) và `エンジン設定.exe` ("cài đặt engine", công cụ của hãng), nên app nhận ra 2
    game.
  - Tên của công cụ đi kèm (`GameExeResolver.HELPERS`) trước đây chỉ có chữ tiếng Anh: launcher, setup, config,
    setting… Giờ có thêm 設定, 设置, 設置, コンフィグ, ランチャー, セットアップ, アンインストール, 启动器, 卸载, 설정.
  - Công cụ PC (`tools/agvn/agvn_profile_lib.py`, `HELPER_PARTS`) cũng vậy. Bản cũ còn chọn nhầm `エンジン設定.exe` làm
    file chạy, vì エ đứng trước コ khi xếp tên.
- **Test:** `AgvnDoctorTest.aDllThatLacksAFunctionWineCalls`, `GameExeResolverTest.aToolNamedInAsianLanguagesIsNotASecondGame`
  (phần dùng thư mục thật cần JVM lưu được tên Unicode: Windows, hoặc Linux với `LANG=C.UTF-8`) và
  `tools/agvn/tests/test_toolkit.py`.
- **Thử máy:**
  1. Game có `version.dll` cheat cũ (3 hàm): mở game, game dừng. Về thư viện, "Tự sửa lỗi" hỏi "File version.dll thiếu
     hàm", có nút "Dùng version.dll của Wine…". Bấm nút: game mở được, cheat không có.
  2. Thêm thư mục コトネイロ: app chỉ nhận một game, file chạy là `コトネイロ.exe`.

## App tự đóng sau vài phút chơi: "Drawable data initialized as null!" (bản 0.1.62)

Nhật ký ngày 20/10/2026 (The Blood of Yidhra, Unity 2020.1, Xiaomi 23117RK66C, Adreno 750, bản 0.1.61): app tự đóng
sau 7 phút ở phiên đầu, 5 phút ở phiên sau.

- **Hiện tượng:**
  - Cả hai phiên đều kết thúc bằng "App bị lỗi Java (CRASH)". App văng chứ không phải game, và logcat có cùng một lỗi:
    `IllegalStateException: Drawable data initialized as null!` lúc X server của app tạo con trỏ chuột cho game
    (`CursorRequests.createCursor` → `CursorManager.createCursor` → `new Drawable`).
  - `Player.log` của Unity không có lỗi nào lúc đó. Game vẫn đang chạy.
  - Ở cả hai phiên, DMA-BUF cao nhất gần như bằng nhau: 697 MB và 694 MB. Đó là dấu hiệu chạm một giới hạn cố định,
    không phải thiếu RAM: RAM trống thấp nhất vẫn còn 1,7–1,9 GB.
- **Vì sao:**
  - Mỗi ảnh (pixmap) và mỗi con trỏ của game có một bộ đệm đồ hoạ Android (`AHardwareBuffer`, `Drawable.allocate`).
  - X server của Winlator gốc không bao giờ trả bộ đệm này. Game xoá pixmap (FreePixmap) hay con trỏ (FreeCursor) thì
    app chỉ bỏ đối tượng Java, còn bộ đệm vẫn bị giữ tới khi app đóng.
  - Wine tạo con trỏ mới cho mỗi HCURSOR mới: 2 pixmap (ảnh và mặt nạ) cộng ảnh của con trỏ, tức 3 bộ đệm. Game này
    đổi con trỏ liên tục, nên bộ đệm cứ tăng. Tới lúc Android từ chối cấp bộ đệm mới, `allocate` trả 0, `Drawable` ném
    lỗi, và lỗi này không được bắt nên cả app đóng.
- **Sửa (bản 0.1.62):**
  - `Drawable.release()` trả bộ đệm `allocate` đã lấy (`AHardwareBuffer_release`, `drawable.c`). Nó chạy trong
    `renderLock` và đặt `backingAHB` về 0, nên bộ vẽ nào chép ảnh sau đó sẽ thấy 0 và bỏ qua.
  - **Pixmap:** trả bộ đệm khi game xoá pixmap (`PixmapManager.freePixmap`).
    - Ảnh của DRI3 (khung hình của DXVK) là của `GPUImage`. Chỉ bộ đệm drawable tự lấy được trả, `GPUImage` giữ nguyên.
    - Bộ vẽ Vulkan đã tự giữ tham chiếu riêng cho ảnh nó dùng, nên không bị ảnh hưởng.
    - Biểu tượng cửa sổ (`Pixmap.toBitmap`, trình quản lý tác vụ đọc ở luồng riêng) giờ đọc trong `renderLock`.
  - **Con trỏ:** X giữ con trỏ đã bị xoá khi còn cửa sổ đang hiện nó. Wine xoá con trỏ trên một kết nối khác với kết
    nối đổi con trỏ cho cửa sổ, nên FreeCursor có thể tới trước.
    - `AgvnUseCount` đếm số cửa sổ đang hiện con trỏ (`WindowAttributes`, cửa sổ bị huỷ). Ảnh của con trỏ được trả khi
      con trỏ đã bị xoá và không cửa sổ nào hiện nó nữa.
    - Bộ vẽ EGL và DisplayX giữ tham chiếu riêng (`AHardwareBuffer_acquire` trong `nativeCreateCursor`) tới khi tự gỡ
      con trỏ (`CursorManager::removeCursor`).
    - Bộ vẽ Vulkan chép điểm ảnh của con trỏ trong `renderLock`, và bỏ qua con trỏ đã trả ảnh.
    - `FreeCursor` cho một con trỏ không có giờ không làm gì. Trước đây nó gây lỗi `NullPointerException` ở bộ vẽ EGL.
  - **Không đóng app nữa:** Android không cấp bộ đệm cho yêu cầu nào (tạo pixmap, cửa sổ, con trỏ) thì game nhận lỗi
    X `BadAlloc` cho yêu cầu đó (`Drawable.NoBuffer`, `XClientRequestHandler`), thay vì cả app đóng.
    - `su-kien.txt` ghi "Android không cấp bộ đệm đồ hoạ cho yêu cầu X N (cỡ, số bộ đệm đang giữ)…", tối đa một dòng
      mỗi phút (`AgvnBufferNote`).
    - Wine thường thoát game khi nhận lỗi X không lường trước. Khi đó game đóng nhưng app vẫn mở.
  - **Cửa sổ đóng hoặc đổi cỡ (sau bản 0.1.148, chưa thử máy):** trước đây ảnh của cửa sổ, và các khung hình DXVK làm lại
    theo cỡ mới, được giữ tới khi đóng app. Giờ chúng vào `AgvnClosedPictures`: 32 MB mới nhất được giữ lại, cũ hơn thì
    trả Android. Game ít mở, đóng cửa sổ thì không chạm tới mức đó và chạy như trước.
    - Bộ vẽ nào cũng giữ tham chiếu riêng tới ảnh cửa sổ nó đang vẽ. EGL và DisplayX trả trên luồng vẽ của mình
      (`dropPictures`, `retireBuffer`); Vulkan trả khi không cửa sổ nào còn hiện ảnh đó (`forgetAHB`). Cửa sổ con đóng
      theo cửa sổ cha thì ảnh của nó cũng được trả.
    - Khung hình của DXVK không còn kèm một ảnh trống cùng cỡ mà không ai dùng (`Drawable.setGPUImage`).
    - `su-kien.txt` lúc kết thúc có dòng "Hình của cửa sổ đã đóng hoặc đổi cỡ: … cái, … MB; đã trả Android … cái, … MB".
  - **Còn lại:** với bộ vẽ EGL và DisplayX, khung hình của DXVK vẫn chưa được trả khi game đổi cỡ màn hình, vì hai bộ vẽ
    đó dùng con trỏ thô tới chúng. Bộ vẽ mặc định là Vulkan.
- **Test:** `AgvnBufferReleaseTest`: cách đếm của `AgvnUseCount`, và các chỗ móc trả bộ đệm trong mã nguồn (Java và
  native); `AgvnClosedPicturesTest`. Bộ đệm là của Android nên cloud không chạy thử được.
- **Thử máy:**
  1. The Blood of Yidhra: chơi quá 10 phút, rê và bấm nhiều để game đổi con trỏ. App không đóng.
     `adb shell dumpsys meminfo com.agvn.player` phần DMA-BUF (hoặc dòng RAM của `tom-tat.txt`) không tăng mãi.
  2. Game Unity, RPG Maker, Ren'Py (Wine) khác: con trỏ, biểu tượng trong trình quản lý tác vụ, menu chuột phải vẫn
     như cũ.
  3. Chọn Renderer là EGL, rồi DisplayX (cài đặt game hoặc container): đổi con trỏ nhiều lần, thoát game, mở lại. App
     không văng.
  4. Mở và đóng một cửa sổ 100 lần, đổi cỡ màn hình của game DXVK 10 lần: bước 4 của lượt 9 trong
     [`phieu-thu-may.md`](./phieu-thu-may.md).

## Game khoá chết khi nạp cảnh (bản 0.1.63)

Phiếu ngày 21/10/2026 (`PHIEU-LOI-AGVN-PLAYER-UNITY-IL2CPP-KHOA-CHET-KHI-NAP-CANH.md`): game Unity 2022.3 IL2CPP (DX11),
có gói Addressables mã hoá nạp qua `AssetBundle.LoadFromStreamAsync` với Stream giải mã viết bằng C#. App 0.1.62,
Proton 9 arm64ec, FEXCore 2601, POCO F8 Pro. Màn tiêu đề và đoạn mở đầu chạy được; tới lúc nạp cảnh chơi chính thì màn
hình đen mãi (FPS 0, luồng bận nhất 3% một nhân), 2/2 lần, cùng một chỗ. Cùng thư mục game chạy qua trên GameHub
(Proton 11 arm64x, FEX `HalfBarrierTSO=0`) và trên PC.

- **Nhật ký Wine:** luồng chính chờ một khoá (critical section không tên, khoá của IL2CPP) do một luồng
  "IL2CPP Threadpool worker" vừa tạo giữ. Khoá không bao giờ được nhả; mỗi phút Wine báo
  `RtlpWaitForCriticalSection … wait timed out in thread 00e0, blocked by 0224, retrying (60 sec)`. Ba luồng khác
  chờ khoá thứ hai. Game không bị giết, máy còn 2,9 GB RAM trống.
- **Cách Wine báo:** luồng chờ khoá quá 5 giây thì Wine in dòng trên, rồi in lại mỗi 60 giây khi vẫn chờ
  (`ntdll/sync.c`). Lần đầu có thể chỉ là nạp lâu; lần thứ hai cho cùng luồng và cùng khoá nghĩa là luồng đã chờ hơn
  65 giây.
- **App nhận ra (`AgvnLockWatch`):**
  - Kênh `err+sync` có trong WINEDEBUG khi nhật ký Wine tắt (`AgvnWineDebug.QUIET_SPEC`). Kênh này chỉ in khi có luồng
    chờ khoá quá lâu hoặc khoá hỏng.
  - Lần báo thứ hai cho cùng luồng và khoá, app ghi `[AGVN] Khoá chết: luồng … chờ khoá … hơn 1 phút, khoá do luồng …
    giữ` vào dòng cuối của Wine (không bị gộp vào dòng lặp lại) và vào `su-kien.txt`, mỗi khoá một lần trong một phiên.
  - "Tự sửa lỗi" có lỗi mới `deadlock` (`"when": []`): hỏi sau khi người chơi thoát game đang đứng, cả khi vuốt tắt app
    (đọc dòng cuối Wine đã giữ lại). Một lần chờ 5 giây (nạp lâu) không bị hỏi.
- **Cách sửa (theo thứ tự, mỗi lần một cách, cách không giúp thì trả lại; `AgvnLockFixes`):**
  1. **Giả lập CPU giữ đúng thứ tự bộ nhớ** (`emulator-order`): `FEX_HALFBARRIERTSOENABLED=0` trong biến môi trường của
     game. FEX mặc định đổi mã gặp truy cập bộ nhớ không thẳng hàng sang kiểu "half-barrier", và chính FEX ghi rằng
     cách này "có thể nguy hiểm vì truy cập thẳng hàng qua cùng đoạn mã đó không còn nguyên tử". Khoá của IL2CPP đọc qua
     đoạn mã như vậy có thể thấy giá trị cũ. GameHub chạy FEX với giá trị 0. Chỉ hiện khi FEX chạy mã của game (Wine
     arm64ec, hoặc giả lập 32-bit là FEXCore) với TSO bật. Cái giá: mã hay đụng dữ liệu không thẳng hàng chạy chậm hơn.
  2. **Tắt Esync** (`esync-off`): `WINEESYNC=0`. Wine chờ và khoá qua wineserver thay vì esync. Nhật ký của phiếu có hơn
     4.000 dòng `esync:get_object Failed to retrieve fd`. Cái giá: game nhiều luồng chờ lâu hơn một chút.
  3. Giả lập CPU ổn định hơn, chạy bằng Wine cũ (Proton 9, cho game đang chạy Proton 10), chạy không có mod, gửi
     nhật ký.
  - Hai cách mới cũng có trong "Game đứng hình, treo", sau giả lập CPU ổn định hơn và chạy không có mod.
  - Từ 29/12/2026 game có "Chạy nhẹ" (RPG Maker, Ren'Py 6/7, game trang web) được mời cách đó trước tiên: nó không qua
    giả lập CPU hay Wine.
  - Không bật cho mọi game: cả hai chậm hơn, nên chỉ đề nghị khi game đã khoá chết hoặc người chơi báo đứng hình.
- **Chưa làm:** chuyển game Proton 9 sang Proton 10 từ "Tự sửa lỗi" (cách 3 của phiếu). Đường đó cần cài Proton 10 lần
  đầu (khoảng 1 phút, 900 MB) như thanh phim (`AgvnMovieWatch`). Proton 11 chưa có trong app.
- **Test:** `AgvnLockWatchTest` (dòng thật của phiếu, ghi chú trong dòng cuối Wine, lỗi `deadlock` và thứ tự cách sửa,
  biến môi trường của hai cách); `AgvnWineDebugTest`.
- **Thử máy:**
  1. Game của phiếu (Proton 9): vào tới lúc nạp cảnh, chờ màn hình đen hơn 1 phút. `su-kien.txt` có
     `Khoá chết: luồng … chờ khoá …`. Thoát game: thư viện hỏi "Game bị khoá chết, đứng hình", nút đầu là "Giả lập CPU
     giữ đúng thứ tự bộ nhớ". Bấm, mở lại: game qua được cảnh đó thì giữ; vẫn đứng thì app trả lại và mời "Tắt Esync".
  2. `moi-truong.txt` của lần chạy sau có `FEX_HALFBARRIERTSOENABLED=0` (hoặc `WINEESYNC=0`).
  3. Hồi quy: game Unity, Unreal, Ren'Py đang chạy tốt, thoát bình thường: không bị hỏi gì. `wine-cuoi.txt` có thể có
     một dòng `err:sync` khi game nạp lâu, nhưng không có `[AGVN] Khoá chết`.

## RPG Maker VX Ace: viewport đã huỷ, lỗi script và đường Windows (bản 0.1.63)

Báo cáo ngày 21/10/2026 (`BAO-CAO-LOI-CHUNG-AGVN-PLAYER-RGSS-VXACE.md`, POCO F8 Pro). Một game VX Ace có script hiệu ứng
ánh sáng bên thứ ba, chạy bằng Chạy nhẹ (mkxp-z), văng ở lần chuyển cảnh đầu với hộp lỗi
`Script '…' line N: RGSSError occurred. disposed viewport`. Trên Windows (RGSS3 gốc) game chạy bình thường.

- **Vì sao (đọc mã mkxp-z, commit ghim `095b9cc3`):**
  - Script giữ khoảng 20 sprite hiệu ứng trong một danh sách của `$game_temp`. Khi game tạo lại `$game_temp` (ván mới,
    tải save), không ai huỷ các sprite đó, còn viewport của `Spriteset_Map` thì đã huỷ.
  - Mỗi khung hình, `Graphics.update` và `Graphics.transition` gọi `prepare()` của mọi sprite còn sống (tín hiệu
    `prepareDraw`).
  - `Sprite::prepare` hỏi `viewport->getVisible()`. Viewport đã huỷ trả lời bằng `RGSSError: disposed viewport`
    (`aboutToAccess` → `guardDisposed`), và lỗi đó đi ra tới script của game.
  - RGSS3 thì thôi vẽ sprite đó và không báo gì.
  - Plane, Window, WindowVX, Tilemap không hỏi viewport khi chuẩn bị vẽ, nên chỉ Sprite có lỗi này.
- **Sửa trong mkxp-z (`patches/0006-sprite-disposed-viewport.patch`):** sprite có viewport đã huỷ được coi là không
  hiện. Lệnh Ruby gọi thẳng vào viewport đã huỷ (`vp.rect`, `vp.ox = …`) vẫn báo lỗi như RGSS. Viewport C++ chưa bị
  giải phóng khi sprite còn sống, vì đối tượng Ruby của sprite giữ tham chiếu tới viewport (biến `@viewport`).
  `libmkxp-z.so` dựng lại, SHA-256 mới ghi trong `scripts/agvn/pins.txt`.
- **Hộp lỗi của Chạy nhẹ (`AgvnRgssFailure.ask`):**
  - Trước đây nút chính là "Game bị lỗi? Chạy bằng Windows". Người chơi bấm như bấm OK, game chuyển hẳn sang Wine,
    rồi kẹt ở màn đen (lỗi `RGSS301.dll` ở mục "DLL ở bộ nhớ chung" bên trên). App không tự chuyển: người chơi đã chọn
    nút đó.
  - Giờ lỗi script có chỗ dừng (`Script '…' line N`, hoặc dòng backtrace `:N:in`) mà không nhắc DLL (Win32API,
    `.dll`) hay RTP còn thiếu thì:
    - lời nhắn nói script của game dừng, và chạy bằng Windows thường cũng dừng ở cùng chỗ;
    - nút chính là "Gửi nhật ký cho AGVN";
    - "Thử chạy bằng Windows" là nút phụ.
    Gửi nhật ký xong, hộp lỗi hiện lại để chọn tiếp.
  - Lỗi khác (DLL qua Win32API, thiếu RTP, mkxp-z không mở được game) giữ "Chạy bằng Windows" làm nút chính, thêm nút
    "Gửi nhật ký".
- **`tim-tep.txt` (`agvn_files.rb`):** game thử ảnh có hậu tố ngôn ngữ trước (`Title_en`, `Title_`) rồi mới dùng ảnh
  thường. Khi ảnh thường có trong thư mục, lần thử đó không còn được ghi là "Không có".
- **Test:** `AgvnRgssFailureTest`; `ruby scripts/agvn/mkxp-z/test-agvn-files.rb` (ca `Title_en`, `Title_`,
  `Other_en`). Bản vá mkxp-z cần thử trên máy.
- **Thử máy:**
  1. Game VX Ace của báo cáo, Chạy nhẹ: qua lần chuyển cảnh đầu, vào màn chơi, tải save; không có hộp
     "disposed viewport".
  2. Đoạn tái hiện của báo cáo (dán trước Main: `Viewport.new`, `Sprite.new(vp)`, `vp.dispose`, `Graphics.freeze`,
     `Graphics.transition(10)`, `Graphics.update`), thêm một `Plane.new(vp)` và một `Window_Base` có `viewport = vp`:
     không có hộp lỗi.
  3. Một game có lỗi script thật (thêm dòng `nil.width` vào một script): hộp lỗi có nút chính "Gửi nhật ký cho AGVN",
     nút phụ "Thử chạy bằng Windows". Gửi nhật ký xong, hộp lỗi hiện lại.
  4. Hồi quy: game RPG Maker XP, VX, VX Ace đang chạy tốt bằng Chạy nhẹ vẫn chạy như trước.

## Giả lập 32-bit không chạy mã của DLL đi kèm game (The Agnietta, bản 0.1.63)

Nhật ký ngày 21/10/2026 (Redmi Note 9 Pro, Snapdragon 720G, Proton 9 arm64ec, FEXCore 2601, Wine debug bật). The Agnietta
(Pixel Game Maker MV, 32-bit) nạp khoảng 80 giây, một nhân chạy 80%, lên được OpenGL (`ScriptingCore Start`) rồi văng:

```
Unhandled exception: page fault on execute access to 0x79811e80 in wow64 32-bit code (0x79811e80).
=>0 0x79811e80 in msvcr100 (+0x1e80)
  1 0x7994d8ea in sqlite3 (+0x6d8ea)
0x79811e80 msvcr100+0x1e80: push %ebp
```

- **Vì sao:**
  - Game gọi SQLite; `sqlite3.dll` gọi một hàm của `msvcr100.dll` đi kèm game.
  - Địa chỉ đó là mã thật của `msvcr100.dll` (winedbg đọc được `push %ebp`). CPU thật chạy được mã ấy.
  - Ngay trước đó Wine ghi `EXCEPTION_ACCESS_VIOLATION`, backtrace ở `libwow64fex.dll + 0xE9024`, cùng chỗ với lỗi
    `RGSS301.dll` của báo cáo VX Ace. Tức là chính FEX báo lỗi: FEX chỉ dịch mã ở những trang nó được báo là chạy được
    (`Decoder::CheckRangeExecutable` của FEXCore). Trang này nó coi là không chạy được.
  - Vì sao trang ấy mất quyền chạy thì chưa rõ. Mọi DLL của game được Wine đọc chép vì thư mục game ở bộ nhớ chung
    (`map_pe_header noexec file system, falling back to read`). Các DLL khác vẫn chạy.
- **Sửa (Tự sửa lỗi, `AgvnEmulatorNoExec`):** nhận ra lỗi qua điều kiện `module-code`: game văng vì "page fault on
  execute access" trong mã 32-bit wow64, và khung đầu của backtrace ở đúng địa chỉ đó, bên trong một module.
  - Nếu module là thư viện C của Microsoft (msvcr*, msvcp*, vcruntime*, ucrtbase, concrt*), lỗi là
    `emulator-noexec-crt`. Các cách sửa, theo thứ tự:
    1. "Dùng msvcr100.dll của Wine thay bản đi kèm game" (`dll-wine`);
    2. "Chạy phần 32-bit của game bằng WOWBox64 thay FEXCore" (`emulator-wowbox64`, đặt "Giả lập 32-bit" của game là
       `Box64`, tức `wowbox64.dll`);
    3. giả lập ổn định;
    4. dùng lại cấu hình đã chạy được (từ 29/12/2026), khi cài đặt đã đổi từ lần chạy tốt gần nhất: có thể chính phiên
       bản bộ giả lập là thứ đã đổi;
    5. gửi nhật ký.
  - Module khác (`emulator-noexec`): WOWBox64, giả lập ổn định, dùng lại cấu hình đã chạy được, gửi nhật ký.
  - Từ 29/12/2026 (`AgvnSmcFix`, chưa thử máy), cả hai lỗi có thêm hai cách cuối, ngay trước gửi nhật ký, chỉ cho game có
    phần 32-bit chạy FEXCore: `emulator-smc-off` (`FEX_SMCCHECKS=none`: không theo dõi mã tự đổi, không chậm hơn, nhưng game
    có tự đổi mã thì có thể chạy sai) rồi `emulator-smc-full` (`full`: kiểm mã mỗi lần chạy, rất chậm). Theo FEX issue 6197,
    kiểu mặc định `mtrack` có thể làm một luồng thấy trang mã là "không được chạy" khi nhiều luồng cùng dùng trang đó; cả
    hai kiểu kia đều qua. App không tự thử hai cách này.
  - Khi FEX 2611 được bật (`fex-new`): cả hai lỗi có thêm cách đó, ngay sau giả lập ổn định.
  - Chỉ đề nghị khi lỗi này hiện, cho game đang chạy FEXCore với Wine arm64ec. Game khác không đổi gì.
  - Giới hạn: các lần chạy tắt debug Wine (12:06 cùng ngày, và 19/10 trên Snapdragon 8+ Gen 1) cũng dừng 1–2 giây sau
    `ScriptingCore Start`, nhưng không in báo cáo crash nào. Có thể `Game.exe` (nạp `dbghelp`) tự bắt lỗi. Khi đó app
    không thấy dấu hiệu nào, nên chỉ nhận ra lỗi này khi Wine in báo cáo, như lần bật debug.
- **Lần chạy chỉ hiện màn nạp không còn là "chạy tốt" (`AgvnEvidence.loadingOnly`):**
  - Trước đây, lần 12:06 (màn nạp 5 giây rồi không vẽ gì, 110 giây sau game tự tắt) và các lần người chơi thoát sau
    30 giây đều được lưu là cấu hình chạy tốt. Vì vậy lần văng sau bị báo nhầm "Game bị lỗi với cấu hình mới".
  - Giờ game chỉ vẽ trong chưa tới 10 giây (từ khung đầu tới khung cuối) rồi không vẽ gì ít nhất 10 giây tới lúc tắt
    thì lần chạy đó không được lưu là tốt.
- **Test:** `AgvnEmulatorNoExecTest`.
- **Thử máy:**
  1. The Agnietta trên máy yếu (Redmi Note 9 Pro), chờ hết màn nạp (khoảng 1 phút rưỡi): game văng như cũ, Tự sửa lỗi
     hiện "Giả lập 32-bit không chạy được mã của game" với nút dùng `msvcr100.dll` của Wine.
  2. Bấm thử: game qua được chỗ văng, hoặc app đề nghị tiếp WOWBox64. `su-kien.txt` ghi
     "Giả lập 32-bit: WOWBox64 …".
  3. Hồi quy: game 32-bit đang chạy tốt bằng FEXCore không bị hỏi gì. Game văng vì lỗi khác vẫn ra "Game bị lỗi và tự
     tắt" như trước.

## Danh sách cửa sổ khi người chơi báo lỗi (To Be or Not to Be, bản 0.1.63)

Nhật ký ngày 21/10/2026 (Xiaomi 25053PC47G, Adreno 825). "To Be or Not to Be" (Unity IL2CPP, cửa sổ do UniWindowController
lo; bản Việt hoá có mod `tbntbvn.dll`, chặn nền trong suốt bằng file `KHONG-TRONG-SUOT.txt`) màn hình đen dù game vẫn
gửi 30 khung/giây:

- Game vẽ bằng DXVK vào cửa sổ 1272×694 (cửa sổ có viền, phóng to trong màn hình Wine 1288×746).
- Từ giây thứ 20 có một cửa sổ 1×1, rồi cứ 5 giây lại có nội dung mới cho một cửa sổ to bằng cả màn hình (1288×746).
- Lần chơi "hết chập chờn" trước đó (20:14:55) thì khác: cửa sổ game 1288×728, và cứ 5 giây game tạo lại swapchain một
  lần (1280×720, 1296×754, rồi 1288×728). Vậy chập chờn là do cửa sổ đổi cỡ, không hẳn do LRZ.
- App vẽ mọi cửa sổ như không trong suốt (`window.frag`, `useTexAlpha = 0`). Một cửa sổ sâu 32 bit vốn trong suốt sẽ
  hiện thành màu đen, che game. Nhật ký chưa cho biết cửa sổ nào nằm trên cùng.
- **Thêm (`AgvnWindowList`):** khi người chơi chọn một lỗi trong ⋮ → Tự sửa lỗi lúc game đang chạy, `su-kien.txt` ghi
  các cửa sổ đang hiện, từ dưới lên trên: id, tên chương trình, tiêu đề, vị trí, cỡ, độ sâu màu (24 hay 32).
- **Thử máy:** khi màn hình đen, mở ⋮ → Tự sửa lỗi → "Màn hình đen dù game vẫn chạy", rồi gửi nhật ký. Trong
  `su-kien.txt` có dòng "Cửa sổ trên màn hình, dưới lên trên".

## Game tự tắt ngay khi vừa lên hình, Wine không báo gì (The Agnietta, bản 0.1.65)

Nhật ký ngày 22/10/2026 (Galaxy Z Fold4 SM-F936N, Snapdragon 8+ Gen 1, 0.1.64, debug Wine tắt). The Agnietta hiện cửa sổ
nạp (6 khung trong 5 giây đầu), nạp khoảng 50 giây (một luồng bận 74–99%), rồi vẽ được 19 khung. Khoảng 1 giây sau Wine
kết thúc với mã 0. Không có báo cáo crash nào; các lần 08:12 và 08:18 ngày 20/10 cũng y như vậy.

- **Vì sao 0.1.64 không nhận ra:**
  - Với debug Wine bật (Redmi Note 9 Pro, mục "Giả lập 32-bit không chạy mã của DLL đi kèm game" bên trên), đúng lúc
    này Wine in báo cáo: FEX không chạy mã của `msvcr100.dll`. Tắt debug thì không có dòng nào, có thể do game tự bắt
    lỗi. Cách nhận diện `module-code` cần báo cáo đó, nên không chạy.
  - Lần chạy dài 61 giây, game có lên hình và tự tắt, nên còn bị lưu là "chạy tốt".
- **Sửa (`AgvnEvidence.closedOnStart`, `AgvnSessionTrack.lastStretchSecondsAtEnd`):**
  - App ghi lúc bắt đầu "đợt khung hình" cuối: khung đầu tiên sau ít nhất 10 giây không vẽ gì (game vừa nạp xong và
    lên hình; khung đầu tiên của game thì tính từ lúc Wine chạy). App đếm số lần người chơi bấm trong đợt đó.
  - Game tự tắt (Wine kết thúc trước khi người chơi thoát) chưa tới 10 giây sau khi đợt đó bắt đầu, người chơi chưa bấm
    gì, và không có crash: game hỏng ngay lúc bắt đầu chạy.
    - Lần chạy đó không còn là "chạy tốt".
    - Tự sửa lỗi hiện "Game tự tắt ngay khi vừa lên hình", cách sửa theo thứ tự: trả cấu hình chạy tốt (nếu có đổi),
      chạy phần 32-bit bằng WOWBox64 (chỉ game đang chạy FEXCore với Wine arm64ec), giả lập ổn định, chạy không có
      mod, Wine cũ, gửi nhật ký.
  - Người chơi bấm "Thoát" trong menu vừa hiện thì có bấm, nên không bị tính. Game vẽ liên tục, không có quãng 10 giây
    không vẽ, thì không xét.
  - Người chơi tự báo "Game tự tắt" (Tự sửa lỗi trong ⋮) giờ cũng được đề nghị WOWBox64, sau "giả lập ổn định".
- **"Giả lập ổn định" gần như không đổi gì ở game đã chạy bằng WOWBox64 (sửa sau bản 0.1.148):**
  - **Vì sao:** WOWBox64 0.4.2 đọc mọi biến vào cùng một chỗ và không ghi ký tự kết thúc (ptitSeb/box64 #4585, sửa ngày
    22/10/2026, chưa có trong bản phát hành nào; mã máy của `wowbox64.dll` trong app cũng vậy). Đọc
    `BOX64_DYNAREC_FORWARD=128` xong thì `SAFEFLAGS=2` thành 228, ngoài khoảng cho phép, nên SAFEFLAGS, STRONGMEM,
    X87DOUBLE và AVX đều về mặc định của Box64.
  - **Sửa:** preset "Ổn định" không gửi FORWARD nữa (128 vốn là mặc định của Box64), nên các giá trị chặt của nó có tác
    dụng. Ba preset kia giữ nguyên: game đang chạy nhanh bằng chính các mặc định đó. Khi đổi sang WOWBox64 đọc đúng,
    `AgvnBox64PresetTest` nhắc xem lại ba preset này.
  - Preset người chơi tự tạo vẫn có FORWARD, nên trên WOWBox64 0.4.2 bốn giá trị đó của họ vẫn chưa có tác dụng.
- **"Giả lập ổn định" làm game 32-bit chạy WOWBox64 văng hoặc đen màn (sửa sau bản 0.1.148):** đo trên POCO ngày
  29/12/2026 với một chương trình DirectDraw 32-bit. Preset "Ổn định" gửi `BOX64_DYNAREC_WAIT=0` (có từ Winlator): luồng nào
  gặp đoạn mã đang được dịch thì chạy tạm bằng bộ thông dịch của Box64. 10/10 lượt hỏng, văng 0xC0000005 sau 4 giây hoặc
  không bao giờ vẽ, kể cả khi còn gửi FORWARD như bản 0.1.148. `WAIT=1` (mặc định của Box64, ba preset kia vẫn dùng) thì
  5/5 lượt chạy, 30 FPS như preset "Tương thích". Preset "Ổn định" giờ gửi 1.
- **Test:** `AgvnEmulatorNoExecTest.aGameThatClosedAsItCameUpFailedThoughWineSaidNothing`.
- **Thử máy:**
  1. The Agnietta, debug Wine tắt: sau lần game tự tắt, Tự sửa lỗi hiện "Game tự tắt ngay khi vừa lên hình" với nút
     WOWBox64. Bấm thử, mở lại game, `su-kien.txt` ghi "Giả lập 32-bit: WOWBox64 …".
  2. Hồi quy: game chơi một lúc rồi thoát bằng menu của game không bị hỏi gì.
  3. Game 32-bit chạy WOWBox64, Box64 Preset "Ổn định", bật nhật ký Wine: ngay sau "BOX64ENV: Variables overridden:" có
     `BOX64_DYNAREC_SAFEFLAGS=2`, `BOX64_DYNAREC_STRONGMEM=2`, `BOX64_DYNAREC_X87DOUBLE=1`. Với preset "Tương thích"
     thì không có ba dòng đó, và game nhanh như trước. Game lên hình ở cả hai preset, mở năm lần đều được.

## Launcher .NET cạnh game GameMaker, và giới hạn FPS làm game chậm (bản 0.1.66)

Báo cáo ngày 24/10/2026 (POCO, Proton 9 arm64ec, FEX 2601, Wine Mono 9.3.1). Thư mục game có hai exe: exe GameMaker
của game, và một chương trình mở game nhỏ viết bằng .NET (`Choi Game.exe`, PE32 AnyCPU, 8 KB, không có icon). Game được
thêm bằng chương trình .NET, vì tên nó đứng trước khi xếp. Bấm chơi thì màn hình đen khoảng 4 giây rồi về app. Nhật ký
Wine: `Failed to load module …\libmono-2.0-x86_64.dll; status=c000007b`, rồi `Could not load Mono into this process`.
Wine Mono không nạp được vào chương trình .NET 64-bit trên điện thoại, nên chương trình tắt ngay, mã thoát 0. Khi chọn
thẳng exe GameMaker, game chạy, nhưng chậm một nửa: game chạy mỗi khung hình một bước (`game_get_speed` 60), mà app
khoá 30 FPS lúc mở.

- **Thêm game (`GameExeResolver`):** với engine app đã biết (GameMaker, Unity, Ren'Py...), các exe .NET (có CLR header,
  `AgvnWineMono.isDotNet`) bị bỏ khỏi danh sách chọn nếu còn exe khác. Engine chưa biết thì giữ nguyên: game XNA, FNA,
  MonoGame có exe chính là chương trình .NET. Bộ công cụ PC (`agvn_profile_lib.resolve_exe`) làm giống vậy.
- **Cách sửa "Chạy file game chính" (`exe-main`, `AgvnExeMain`):** dành cho game đã thêm bằng chương trình .NET, khi
  cạnh nó có exe mà thư mục sẽ được thêm bằng nếu thêm lúc này. Cách sửa này lưu tên exe đó vào `agvnExeMain`; lúc mở
  game, app đổi file chạy trong lệnh mở, như `AgvnExe64`. "Tự sửa lỗi" trả lại `agvnExeMain` khi cách sửa không giúp.
  Cách sửa này đứng đầu hai lỗi "Game cần .NET" (`dotnet`) và "Wine chưa chạy được phần .NET của game" (`dotnet-load`).
- **Tóm tắt phiên:** game tự đóng mà chưa vẽ khung nào thì ghi "Game tự đóng trước khi hiện hình (chưa vẽ khung nào)",
  không còn ghi "Game kết thúc bình thường" (`AgvnSessionLog.closedText`).
- **Giới hạn FPS (`AgvnFrameLock`):**
  - GameMaker, Wolf RPG và RPG Maker 2000 tới VX Ace chạy trên Wine mỗi khung hình một bước. Giới hạn dưới 60 FPS không
    làm game nhẹ đi mà làm cả game chậm lại, nên các game này mở với giới hạn ít nhất 60 FPS, dù máy và mức Đồ họa là gì.
    Game đã thêm từ trước có giới hạn dưới 60 thì được nâng lên 60 một lần, lúc mở game (`agvnFrameLockFps`), và nhật ký
    phiên ghi lại việc đó.
  - Người chơi vẫn đặt được giới hạn thấp hơn trong game ("Giới hạn FPS"). Thanh cảnh báo nóng không đề nghị hạ xuống
    20 FPS cho các game này.
- **Dòng "Đứng hình":** khi game chưa vẽ đủ 120 khung, dòng này ghi thêm "lúc game mới mở, thường là đang nạp"
  (`AgvnFrameStalls.STARTING_FRAMES`).
- **Chưa sửa được:** chương trình .NET 64-bit vẫn chưa chạy được, vì lỗi nằm ở chỗ Wine nạp Wine Mono x86_64
  (`c000007b`), không nằm trong app. App chỉ tránh chọn chương trình đó và đề nghị exe khác khi có.
- **Test:** `AgvnDotNetLauncherTest`, `AgvnFrameStallsTest.aPauseAsTheGameStartsIsItsLoading`,
  `AgvnDoctorTest.aFileWineCannotRun`, `test_toolkit.test_gamemaker_skips_its_dotnet_launcher`.
- **Thử máy:**
  1. Game đã thêm bằng `Choi Game.exe`: bấm chơi, game tắt; ở thư viện, app hỏi "Wine chưa chạy được phần .NET của
     game", cách đầu là "Chạy file game chính (…)". Chọn xong, game vào màn tiêu đề, và nhật ký có dòng "Chạy file game
     chính".
  2. Thêm lại thư mục đó: game được thêm bằng exe GameMaker.
  3. Game GameMaker chạy đúng tốc độ: đồng hồ trong game và nhân vật đi như trên PC. Nhật ký phiên có dòng "Giới hạn FPS
     lúc mở game: 30 → 60 FPS" ở lần mở đầu tiên sau khi cập nhật.
  4. Hồi quy: một game Unity hay Unreal vẫn mở với giới hạn của máy (30 FPS).

## Game HTML dùng `Buffer` và `require("crypto")` của Node (bản 0.1.67)

Báo cáo ngày 26/10/2026 (POCO, RPG Maker MZ, "Chạy nhẹ"). Ngay lúc mở, game dừng ở màn đen với `ReferenceError: Buffer
is not defined`. Một plugin của hãng đọc tệp cấu hình mã hoá cạnh `Game.exe` (chữ hex) và giải mã bằng
`crypto.createDecipheriv("aes-256-cbc", Buffer.from(key), iv)`. Trên PC, NW.js có sẵn `Buffer` và `crypto`; trang game
trên điện thoại thì không.

- **`Buffer` toàn cục (`html-node-buffer.js`):** một `Uint8Array` như Buffer của Node.
  - Mã hoá chữ: utf8, hex, base64, base64url, latin1 (binary), ascii, utf16le (ucs2).
  - Hàm tĩnh: `from`, `alloc`, `allocUnsafe`, `concat`, `isBuffer`, `isEncoding`, `byteLength`, `compare`.
  - Hàm của buffer: `toString`, `toJSON`, `equals`, `slice` (một view, như Node), `copy`, `write`, `fill`, `indexOf`,
    `includes`, `readUInt32LE`/`writeInt16BE`... (kể cả cách viết `readUint32LE`), và `new Buffer(chuỗi, mã)` kiểu cũ.
- **`require("crypto")` chạy đồng bộ (`html-node-hash.js`, `html-node-aes.js`, `html-node-crypto.js`):**
  - `createCipheriv` / `createDecipheriv` cho aes-128/192/256 ở chế độ cbc, ecb, ctr, đệm PKCS#7, `setAutoPadding`.
    Sai khoá thì báo "bad decrypt" như Node.
  - `createCipher` / `createDecipher` (mật khẩu, qua EVP_BytesToKey MD5).
  - `createHash` và `createHmac` cho md5, sha1, sha256.
  - `pbkdf2Sync`, `scryptSync` và `scrypt` (thêm 02/12/2026), `randomBytes`, `randomUUID`, `timingSafeEqual`,
    `getHashes`, `getCiphers`.
  - Tên app chưa có (aes-gcm, sha512...) thì báo "AGVN Player chưa hỗ trợ … của Node crypto".
  - WebCrypto (`crypto.subtle`) không dùng được, vì nó chỉ trả kết quả bất đồng bộ.
- **`html-compat.js` (mục 13):**
  - `require("crypto")`, `require("buffer")` và `node:` ở trước tên mô-đun.
  - `require("child_process")` ném lỗi mà plugin bắt được.
  - Mô-đun app chưa có (như `zlib`) vẫn là đối tượng rỗng như trước, nhưng console ghi "app chưa hỗ trợ mô-đun Node:
    zlib", và lỗi làm dừng game (`__agvnFatal`, "Tự sửa lỗi" đọc) ghi kèm tên mô-đun đó.
  - Từ 29/12/2026, `require` một tệp của chính game thì được nạp và chạy như Node (`html-node-files.js`): tệp `.js`,
    `.cjs`, `.json` theo đường dẫn (`./js/libs/x`, `/data/x.json`), hay gói trong `node_modules`. Trước đó plugin nhận
    đối tượng rỗng, nên mất chức năng hoặc làm dừng game. Tệp gặp lỗi khi nạp vẫn cho đối tượng rỗng như trước, và
    console ghi tên tệp, câu lỗi, số dòng. Tệp `.node` (mã máy của Windows) vẫn rỗng.
  - Lỗi khi nạp script được ghi ra console kèm ngăn xếp, nên có trong logcat và nhật ký phiên. Trước đây main.js của MZ
    chỉ hiện lỗi đó trên màn hình game.
- `AgvnHtmlNode.before` đặt các tệp này trước `html-compat.js`, chỉ cho game RPG Maker MV/MZ và game trang NW.js.
- **Chưa có:** `sha512`, aes-gcm. (`zlib` có từ 0.1.137, xem mục cuối tệp.)
- **Test:** `tools/agvn/tests/html_node_sim.js`. Test so từng kết quả với Buffer và crypto thật của Node: mọi mã hoá
  chữ, mọi hash, HMAC, PBKDF2, mọi chế độ AES theo cả hai chiều và theo từng mẩu, đoạn mã của plugin trong báo cáo, và
  mô-đun còn thiếu. `test_toolkit.HtmlCompatTest.test_node_buffer_and_crypto_match_node` chạy test này.
- **Thử máy:**
  1. Game của báo cáo, giữ tệp cấu hình mã hoá: game qua màn tiêu đề, không còn "Buffer is not defined".
  2. Hồi quy: một game RPG Maker MV và một game MZ thường vẫn chạy như trước.

## Game Electron: nhận nhầm KiriKiri, và nhật ký ghi lệnh chạy (bản 0.1.68)

Báo cáo ngày 26/10/2026 (Xiaomi 2510DPC44G, app 0.1.64, Proton 9 arm64ec, FEX 2601): một game Electron 18.3
(Chromium 100, Cocos Creator 2.4) hiện trang đầu với thanh tải 0%, rồi đứng mãi.

- **Nhận nhầm KiriKiri (`GameExeResolver.detectEngine`):** thư mục game có một tệp `.xp3` lạc, nên app ghi engine
  KIRIKIRI và chạy game bằng tiếng Nhật (`LC_ALL=ja_JP.UTF-8`, Chromium nhận `--lang=ja`). Giờ, khi thư mục có vỏ
  Chromium, tệp `.xp3` hay `.nsa` không còn đủ để nhận KiriKiri hay NScripter. Vỏ Chromium là một trong các tệp:
  `chrome_100_percent.pak`, `v8_context_snapshot.bin`, `package.nw`, `resources/app.asar`, `resources/app/package.json`.
  Game RPG Maker MV/MZ, Unity, Unreal và Siglus được nhận trước bước này, nên không đổi gì. Bộ công cụ PC làm giống vậy.
  Game đã thêm từ trước vẫn giữ engine cũ ở bản này; bản 0.1.69 tự sửa (xem mục dưới).
- **Nhật ký ghi lệnh chạy (`AgvnLaunchNote`):** `moi-truong.txt` có thêm ba mục, nằm sau các biến đồ hoạ:
  - các biến môi trường mà container và Cài đặt game đặt, với giá trị Wine nhận được;
  - tham số chạy của game;
  - lệnh chạy Wine đầy đủ.

  Người chơi đã thêm `--disable-gpu` và `ELECTRON_ENABLE_LOGGING=1` mà không biết chúng có tới được Wine không: logcat
  cắt dòng env ở khoảng 4.000 ký tự, và chưa nhật ký nào ghi lệnh chạy. Theo code, tham số và biến của Cài đặt game có
  được đưa vào lệnh chạy; nhật ký mới giúp thấy ngay chỗ hỏng nếu có.
- **Chưa sửa: trang Electron đứng ở thanh tải.** Tiến trình vẽ trang (`--type=renderer`) chỉ chạy vài giây rồi đứng
  chờ, nhiều khả năng là chờ tiến trình chính qua IPC của Chromium dưới Wine và FEX. Chưa có thử nghiệm nào cho thấy cờ
  nào giúp được, nên app chưa đổi gì cho game Electron. Các cờ nên thử, qua tham số chạy của game (giờ đã kiểm được
  trong `moi-truong.txt`): `--no-sandbox`, `--disable-gpu-sandbox`, `--single-process` (trang chạy trong tiến trình
  chính, không cần IPC giữa hai tiến trình).
- **Test:** `GameExeResolverTest.aStrayXp3InAnElectronGameIsNoKiriKiri`, `AgvnSessionLogTest.theLaunchIsWrittenAsWineGotIt`,
  `test_toolkit.test_visual_novel_engines`.

## Game Electron đã thêm từ trước vẫn chạy như KiriKiri (bản 0.1.69)

Thử lại trên 0.1.68 (cùng máy và game của mục trên, 26/10/2026 17:22): nhật ký vẫn ghi engine KIRIKIRI và
`LC_ALL=ja_JP.UTF-8`. Lý do: game được thêm từ trước, nên engine KiriKiri đã nằm trong lối tắt. Bản 0.1.68 chỉ sửa
cách nhận engine lúc thêm game.

- **Sửa (`AgvnEngineRecheck`, lúc mở game, trước khi app đọc cài đặt của game):** nếu engine đã lưu là KiriKiri hay
  NScripter mà thư mục game có vỏ Chromium (`GameExeResolver.chromiumShell`, cùng các tệp như mục trên), app lưu lại
  engine theo thư mục (thường là UNKNOWN).
  - `LC_ALL=ja_JP.UTF-8` bị bỏ, trừ khi hồ sơ game hoặc tên game có chữ kana cũng chọn tiếng Nhật. Vùng ngôn ngữ khác
    mà người chơi tự chọn thì giữ nguyên.
  - Kích thước màn hình KiriKiri đã đọc cũng bị bỏ.
  - Nhật ký phiên có dòng "Engine đã lưu KIRIKIRI sai: thư mục game là Electron/NW.js…".
  - Game KiriKiri thật (không có vỏ Chromium) và game của engine khác không đổi gì.
  - Bố cục phím đã đặt cho game giữ nguyên.
- **Dòng SELinux trong log:** `avc: denied { execute } comm="Chrome_InProcGp" … D3DCompiler_47.dll dev="fuse"` là lần
  đầu Wine thử ánh xạ DLL có quyền chạy ở bộ nhớ chung, và bị từ chối. `ntdll.so` của Proton 9 khi đó chép file vào bộ
  nhớ thường (mục "DLL ở bộ nhớ chung" ở trên). Mọi DLL của game ở bộ nhớ chung đều qua đường này, nên nhiều khả năng
  đây không phải nguyên nhân làm trang đứng. App chưa đổi gì cho `d3dcompiler_47`. Cách loại trừ rẻ nhất: đổi tên
  `D3DCompiler_47.dll` cạnh exe. Khi đó app không đặt `n,b` cho nó nữa, và ANGLE dùng bản có sẵn của Wine.
- **Trang vẫn đứng: manh mối mới.** Bỏ `--in-process-gpu` và thêm `--js-flags=--jitless` (V8 không dịch JavaScript ra
  mã máy) thì trang qua được trang đầu, tới thanh tải. Nghi vấn: mã V8 dịch ra và các luồng của Chromium trao dữ liệu
  với nhau theo thứ tự bộ nhớ của x86. Container AGVN mặc định dùng FEX "Intermediate", tắt TSO cho lệnh vector và
  memcpy. Chưa thử trên máy. Nên thử, mỗi lần một cách:
  1. "Tự sửa lỗi" → "Game đứng hình, treo": app lần lượt thử giả lập CPU ổn định hơn (TSO đủ), giữ đúng thứ tự bộ nhớ,
     tắt Esync.
  2. Tham số chạy `--js-flags=--single-threaded`: V8 vẫn dịch mã, nhưng không dùng luồng nền.
  3. `--no-sandbox`.
- **Chạy nhẹ cho trang của game Electron (cách sửa `page-light`):** xem mục dưới.
- **Test:** `AgvnEngineRecheckTest`.
- **Thử máy:**
  1. Game Electron của báo cáo, không thêm lại: mở một lần. `su-kien.txt` có dòng "Engine đã lưu KIRIKIRI sai…", không
     còn engine KIRIKIRI. `moi-truong.txt` không còn `LC_ALL=ja_JP.UTF-8`.
  2. Hồi quy: một game KiriKiri thật vẫn ghi engine KIRIKIRI, vẫn chạy tiếng Nhật, vẫn vừa khung hình.

## Game truyện Nhật của tám engine nữa: nhận ra và đặt sẵn tiếng Nhật (29/12/2026)

- **Trước đó:** BGI (Ethornell), CatSystem2, YU-RIS, Majiro, Artemis, RealLive, AliceSoft và LiveMaker đều là "không rõ
  loại". Chữ ra rác tới khi người chơi tự đặt tiếng Nhật, phím là của game PC, thư mục không có `.dll` thì "Thêm game"
  không liệt kê.
- **Nay (`AgvnNovelEngine`):** nhận bằng mấy byte đầu của tệp dữ liệu, không bằng tên tệp, vì `.arc`, `.int`, `.dat` thì
  game nào cũng có thể có. Riêng RealLive cần đủ `Gameexe.ini` và `Seen.txt`; AliceSoft có thể chỉ cần `System40.ini`
  hay `AliceStart.ini`. Game nhận ra thì có bộ phím đọc truyện, tiếng Nhật, và "Save của game" lấy thư mục `savedata`,
  `save` hay `UserData` trong thư mục game khi có.
- **Ngôn ngữ của exe (`AgvnExeLanguage`):** đọc trong menu, hộp thoại, bảng chữ và phần phiên bản của exe. Exe tiếng Trung
  hay tiếng Hàn thì tám engine trên không bị đặt tiếng Nhật. Game "không rõ loại" mà exe chỉ có tiếng Nhật (và tiếng
  Anh) thì được đặt tiếng Nhật. Engine đã biết khác (RPG Maker, Unity...) không theo mục này.
- **Chỉ cho game mới thêm:** `GameExeResolver.detectEngine`, thứ được hỏi lại lúc mở game, vẫn trả "không rõ". Game đã có
  trong thư viện giữ nguyên ngôn ngữ và bộ phím, cả khi bấm "Cập nhật" hay "Đổi file chạy"; chữ ra rác thì đặt "Ngôn ngữ"
  trong cài đặt của game, hoặc xóa mục rồi thêm lại. Đặt nhầm thì đường về là "Ngôn ngữ" trong cài đặt của game,
  hoặc `"locale": ""` trong hồ sơ.
- **Bộ công cụ PC** nhận giống app (`agvn_profile_lib.py`, `_novel_engine`), trừ ngôn ngữ của exe.
- **Test:** `AgvnNovelEngineTest`, `test_toolkit.py`. Chưa có game thật nào của tám engine được thử.
- **Thử máy:** mỗi engine một game thật: "Thêm game" → "Chi tiết" ghi tiếng Nhật và phím đọc truyện → chữ trong game
  đúng, lưu rồi mở lại còn save, "Save của game" thấy save.

## Game Electron đứng hình: chạy trang của game bằng "Chạy nhẹ" (bản 0.1.69)

Cùng báo cáo ngày 26/10/2026. Qua Windows, Chromium của Electron đứng ở trang đầu trên máy mạnh nhất đã thử, và chưa
rõ nguyên nhân nằm ở Wine hay ở FEX. Nhưng game là một trang web (Cocos Creator 2.4), nên trang đó chạy được thẳng trong
WebView của Android, như đã làm với game NW.js (`AgvnNwjsGame`, Love My Back, 14/10/2026).

- **Tìm trang (`AgvnElectronGame`, `AgvnElectronMain`):** app của game nằm ở `resources/app/` hoặc trong
  `resources/app.asar`.
  - `package.json` cho biết script chính ("main", mặc định `index.js`).
  - Trang là trang mà script đó mở bằng `loadFile(…)` hoặc `loadURL(…)`. App đọc các chuỗi trong lời gọi:
    `path.join(__dirname, 'www', 'index.html')`, `` `file://${__dirname}/index.html` ``, `url.format({pathname: …})`.
    Địa chỉ web (máy chủ khi làm game, `https://…`) bị bỏ qua.
  - Không tìm được thì dùng `index.html`.
- **Đọc `app.asar` tại chỗ (`AgvnAsar`):** không giải nén ra đĩa, vì như vậy game chiếm gấp đôi chỗ. App đọc phần đầu
  của file (JSON liệt kê các file và vị trí của chúng), rồi đọc từng file từ đúng vị trí. Tên file được tìm không phân
  biệt chữ hoa, chữ thường, như trên Windows. File "unpacked" được đọc từ `app.asar.unpacked/`. `AgvnHtmlAsar` phục vụ
  trang cho WebView như `AgvnHtmlFiles` phục vụ một thư mục game. Game có nhiều trang: xem "Game nhiều trang" ở
  `engine-rieng.md`, mục "Game NW.js dạng trang chạy nhẹ". Trang mở đầu lớn hơn 16 MB (game để cả hình trong một trang)
  được đưa đủ, có lớp vá, không nạp cả trang vào bộ nhớ; trước đây trang bị cắt ở 16 MB.
- **Phần Electron mà trang hay gọi (`html-electron.js`, nạp trước `html-compat.js`):** script chính của game không chạy
  trên điện thoại, trừ khi người chơi bật (mục ngay dưới), nên:
  - `require('electron')` và `@electron/remote`: `ipcRenderer` không gửi đi đâu (`invoke()` trả về `undefined`).
    Cửa sổ, `app`, `dialog`, `screen`, `shell` (không mở gì ra ngoài), `webFrame` và `clipboard` trả lời như một cửa
    sổ toàn màn hình. Hàm nào không có thì không làm gì.
  - greenworks và steamworks.js (Steam): Steam "đang chạy", chưa mở thành tựu nào, mở thành tựu chỉ trả lời "được".
    File lưu lên Steam Cloud nằm trong trang (localStorage).
  - `require('./lib/greenworks')` cũng nhận ra, theo phần cuối của đường dẫn.
  - Lần đầu trang cần tiến trình chính, console ghi lại (`[AGVN] Electron: ipcRenderer.invoke("…") không chạy…`).
    Dòng đó có trong "Gửi nhật ký".
- **Script chính và preload chạy trong trang (sau bản 0.1.148, `AgvnHtmlMainPart`, `html-electron-main.js`), đang tắt
  sẵn cho mọi game:** nhiều game để dữ liệu và phần lưu trong script chính (`ipcMain.handle`), đưa cho trang qua preload
  (`contextBridge`). Không có hai phần đó thì game chết ngay lúc mở, hoặc chơi được mà không lưu.
  - Chỉ game có script chính trả lời trang (`AgvnElectronMain.serves`) mới thấy phần này. Nơi bật:
    - thanh báo khi game dừng: "Bật và nạp lại" đứng đầu, "Chạy bằng Windows" đứng cuối;
    - thanh "Game có thể chưa lưu được", hiện một lần cho mỗi game, khi trang gọi script chính bằng một tên thuộc về lưu
      (so cả từ: `save-game`, `loadSlot`; không phải `game-loaded`). Trang không chờ trả lời, hoặc tự lưu được gì đó trong
      localStorage, thì chỉ tính tên có chữ "save";
    - menu ☰ → "Trang game". Bỏ chọn ở đó là đường lùi.
  - Bật rồi mà game vẫn dừng thì thanh báo nói game cần một phần app chưa chạy được, kèm nút gửi nhật ký.
  - Script chạy thật, với Electron giả: `ipcMain` và `ipcRenderer` nối thẳng với nhau, một cửa sổ là chính trang đó, menu,
    khay, giao thức riêng thì gọi được mà không làm gì. Viết bằng `import`/`export` cũng chạy (`html-node-esm.js`).
  - Thư mục game (có `app.asar` như một thư mục) nằm ở `/__agvn/pc` của trang, chỉ đọc (`AgvnElectronFiles`).
    `app.getPath('userData')` là `/AppData/Roaming/<tên app>`.
  - Chưa được: module biên dịch sẵn (`.node`, như better-sqlite3), trang do giao thức riêng dựng ra, và game chuyển sang
    trang khác thì script chính chạy lại từ đầu.
  - Test: `AgvnElectronFilesTest`, `AgvnHtmlStopTest`, `tools/agvn/tests/html_electron_sim.js`,
    `tools/agvn/tests/browser/electron_cases.js`. Thử máy: mở một game loại này ở "Chạy nhẹ", bấm "Bật và nạp lại", lưu,
    thoát hẳn, mở lại, nạp save.
- **Mỗi game một chỗ lưu:** host của trang (`AgvnHtmlGame.hostFor`) và thư mục game (`AgvnLightGame.folderOf`) tính từ
  thư mục trên `resources/`, không phải `app` hay `app.asar`, vì game Electron nào cũng có thư mục đó. Từ 29/12/2026
  game thêm mới khi đã có thư mục khác cùng tên (`game`, `win-unpacked`) nhận tên riêng, ghi trong `agvn-id.txt` của thư
  mục game và `AGVN-Player/game-ids.txt` (`AgvnGameIds`), nên không đè save của game kia. Gỡ khỏi thư viện rồi thêm lại
  vẫn đúng tên cũ; game có trong thư viện từ trước không đổi gì.
- **Khi nào đề nghị (Tự sửa lỗi):** app không tự chuyển game Electron sang Chạy nhẹ, vì trang có thể cần tiến trình
  chính của game.
  - `chromium-frozen`: game Windows có Chromium (Electron hoặc NW.js, điều kiện `chromium`) mà đứng hình ở cuối lượt
    chơi, hoặc chỉ hiện vài khung đầu rồi thôi (điều kiện `froze`). Các cách sửa:
    1. "Chạy nhẹ" (`page-light`);
    2. giả lập CPU ổn định hơn;
    3. giữ đúng thứ tự bộ nhớ;
    4. tắt Esync;
    5. gửi nhật ký.
  - "Game đứng hình, treo" (người chơi báo) có `page-light` đầu tiên. "Màn hình đen" và "Game tắt ngay sau khi mở"
    cũng có `page-light`; từ 29/12/2026 cả các lỗi game chậm (`slow*`, `report-slow`) và các lỗi đứng hình khác
    (`deadlock`, `froze-loading`, `froze-waiting`, `swapchain-frozen`).
  - `page-light` chỉ hiện với game có trang tìm được: Electron, hoặc NW.js, RPG Maker MV/MZ, Tyrano đã chọn chạy bằng
    Windows (MV/MZ và Tyrano từ 29/12/2026, `AgvnElectronGame.pageOf`). Game khác không thấy gì mới. Game MV/MZ dùng
    chung file lưu với bản Windows; các game kia có file lưu riêng, và nút nói rõ điều đó.
  - Chạy nhẹ mà game lỗi: như mọi game Chạy nhẹ, Tự sửa lỗi đề nghị "Chạy bằng Windows". Cách đã thử mà không giúp
    thì không đề nghị lại.
- **Giới hạn:**
  - Trang nhờ tiến trình chính lưu game (`ipcRenderer.invoke("save")`) thì không lưu được.
  - Trang dùng module gốc của Node (file `.node`) không chạy.
  - Trang mở bằng `contextBridge` từ script preload không có các hàm preload đó.
  - Những trường hợp này thường hiện thành lỗi script trong nhật ký Chạy nhẹ.
- **Test:**
  - `AgvnElectronGameTest`: asar viết đúng định dạng của công cụ asar, có file unpacked, tên khác chữ hoa; trang của
    app đóng gói và app để rời; game chỉ có địa chỉ web.
  - `AgvnDoctorTest.anElectronGameStuckOnItsFirstPageGetsItsPageInChayNhe`.
  - `tools/agvn/tests/html_electron_sim.js`.
- **Thử máy:**
  1. Game Electron của báo cáo, chạy bằng Windows tới khi đứng ở thanh tải, rồi thoát. Thư viện hỏi "Game đứng ở trang
     đầu hay màn hình tải", nút đầu là "Chạy nhẹ: chạy trang của game…". Bấm: game mở trong Chạy nhẹ. Ghi lại game có
     qua được thanh tải không, có tiếng không, lưu và mở lại save được không.
  2. Gửi nhật ký Chạy nhẹ, để xem các dòng `[AGVN] Electron:` (trang cần gì từ tiến trình chính) và lỗi script nếu
     có.
  3. Hồi quy: một game RPG Maker MV/MZ và một game NW.js vẫn chạy nhẹ như cũ, vẫn giữ save. Một game Windows khác bị
     đứng hình không thấy nút "Chạy nhẹ: chạy trang của game".

## Game được thêm bằng UnityCrashHandler64.exe (bản 0.1.70)

Báo cáo ngày 26/10/2026 (Xiaomi 2306EPN60G, Dimensity 8200 / Mali-G610, app 0.1.68): game Unity "Succubus Kiss Nutaku
Player - UnityCrashHandler64" mở 5 lần, lần nào cũng tự đóng sau khoảng 4 giây, chưa vẽ khung nào. Wine thoát mã 0.

- **Nguyên nhân:** lệnh chạy là `"UnityCrashHandler64.exe"`, chương trình báo lỗi của Unity, không phải game. Đuôi
  "- UnityCrashHandler64" trong tên game cho thấy người chơi tự bấm file đó trong "Chọn thư mục khác"
  (`AgvnImportEntry.forFile`). "Tự sửa lỗi" hiện "Game tắt ngay sau khi mở". "Đặt lại cấu hình" không giúp, vì cấu
  hình không sai. Người chơi còn mở trình quản lý file của Windows (`wfm.exe`), có lẽ để tìm file game.
- **Sửa:**
  - **File không bao giờ là game (`GameExeResolver.neverAGame`):** `UnityCrashHandler64/32.exe`,
    `CrashReportClient.exe`, `dxsetup.exe`, bộ cài VC++/.NET/UE prerequisites, `notification_helper.exe`,
    `unins*.exe`. Đây cũng là danh sách mà việc chọn exe khi thêm game vốn đã bỏ qua.
  - **Khi thêm game:** bấm một file như vậy trong "Chọn thư mục khác" thì app thêm game của thư mục đó, bằng exe chính
    (nếu có).
  - **Game đã thêm từ trước (`AgvnExeMain`):** lúc mở, app chạy exe chính cạnh file đó (game Unity: `<Tên>.exe` cạnh
    `<Tên>_Data`), không cần hỏi, vì file đó không bao giờ là game. Lối tắt giữ nguyên đường dẫn. Nhật ký phiên ghi
    "Chạy file game chính: … thay cho UnityCrashHandler64.exe (chương trình phụ của game, không phải game)". Nhật ký
    engine (`Player.log`) cũng được tìm theo exe chính.
  - **Không có exe chính cạnh nó:** "Tự sửa lỗi" hiện "Game đang mở bằng UnityCrashHandler64.exe, không phải file chạy
    của game" (`not-a-game`, điều kiện `helper-exe`), thay cho "Game tắt ngay". Lời giải thích: thư mục thiếu file chạy
    của game, có thể do phần mềm diệt virus xoá hoặc chép chưa đủ; cần chép lại rồi thêm lại game.
- **Chưa rõ:** thư mục của báo cáo có `Succubus Kiss.exe` (hay tên khác) không. Nhật ký không liệt kê thư mục, vì
  engine đã biết (Unity). Lần mở đầu tiên trên 0.1.70 sẽ cho biết: hoặc game chạy, hoặc hiện lời báo thiếu file.
- **Test:** `AgvnHelperExeTest`.
- **Thử máy:**
  1. Game của báo cáo, không thêm lại: mở. Có exe chính thì game Unity lên hình, và `su-kien.txt` có dòng "Chạy file
     game chính". Không có thì về thư viện, "Tự sửa lỗi" hiện "Game đang mở bằng UnityCrashHandler64.exe…".
  2. "Chọn thư mục khác" → bấm `UnityCrashHandler64.exe` của một game Unity đầy đủ: app thêm game đó bằng exe của nó,
     tên không có đuôi "- UnityCrashHandler64".
  3. Hồi quy: game thêm bằng launcher .NET vẫn được đề nghị "Chạy file game chính" như 0.1.66.

## Phim trong game không mở được: đen màn hình lúc chuyển cảnh (bản 0.1.70)

Báo cáo ngày 26/10/2026 (TECNO LE6h, Mali-G57, app 0.1.69): Tenants of the Dead (Unity 2019.4, Proton 9) đen màn hình
lúc chuyển cảnh, ở cả 3 lần chơi. Thanh "Màn hình đen" không hỏi, vì game đã hiện hình từ trước ("Màn hình đen tới giây
173 … không hỏi").

- **Nhật ký:**
  - `Player.log`: `WindowsVideoMedia error 0xc00d36bb while reading …/resources.resource`, `Context:
    CreateObjectFromByteStream`, `Error details: Unexpected error.` (`MF_E_UNEXPECTED`).
  - Hai dòng `0x80004001 … Creating DXGI DeviceManager: Not implemented` trước đó là do app chủ ý tắt DXGI device manager
    (mục `AgvnMediaFoundation` ở trên). Với chúng, Unity vẫn phát được phim bằng bộ nhớ thường.
  - Wine: `wg_source.c:449:sink_event_caps: Cannot decode caps audio/mpeg, mpegversion=(int)1, rate=(int)44100,
    channels=(int)2`, rồi `winegstreamer: failed to create protondemuxer, are 64-bit GStreamer "proton" plugins
    installed?`, rồi `wg_source.c:777:initialize_transcoding: Failed to re-initialize source`.
  - Các phim H.264 trước đó phát được (`Copying 0x151800 bytes from sample`, khung 1280×720).
- **Vì sao (mã nguồn Proton 9, nhánh `experimental_9.0` của ValveSoftware/wine; số dòng 449 và 777 khớp nhật ký):**
  - Cách đọc phim mới của Proton (`wg_source.c`, `check_decoding_support`) chỉ tìm bộ **giải mã** nhận đúng caps mà bộ
    tách file đưa ra, không chèn bộ **phân tích** trước nó. MP3 trong MP4 tới dưới dạng chưa phân tích (thiếu `parsed`
    và `layer`). `mpg123audiodec` và `avdec_mp3` của imagefs chỉ nhận MP3 đã qua `mpegaudioparse`, nên không có bộ nào
    nhận.
  - Proton khi đó chuyển sang bộ chuyển mã của Steam (`protondemuxer`), mà ngoài Steam không có kho phim đã chuyển mã,
    và nó cũng không tạo được. Phim không mở, VideoPlayer của Unity chờ mãi, màn hình đen.
  - Cách đọc phim cũ (`WINE_OLD_MEDIA_SOURCE=1`, `media_source.c` với `decodebin`) tự chèn `mpegaudioparse` trước
    `mpg123audiodec`, nên phát được.
  - Công tắc này có trong `winegstreamer.dll` của Proton 9 trong app. Proton 10 (`proton-10.0-4-arm64ec.wcp`) không có
    công tắc, cũng không có cách hỏng này.
- **Sửa (`AgvnMediaFoundation`, `AgvnMovieWatch`):**
  - **Lúc đang chơi:** Wine in `failed to create protondemuxer` (dòng này luôn in, có bật nhật ký hay không) thì
    `su-kien.txt` ghi "Phim trong game không mở được (âm thanh MP3): …". Thanh "Phim trong game không mở được" hiện
    một lần mỗi phiên, kèm nút "Chạy lại, đọc phim cách cũ" (game đang chạy Proton 9 và chưa bật cách cũ). Bấm thì
    app đặt `WINE_OLD_MEDIA_SOURCE=1` vào biến môi trường của riêng game đó, rồi game tắt và tự mở lại. Phần chơi chưa
    lưu sẽ mất, và thanh có nói điều đó.
  - **Sau khi thoát game:** "Tự sửa lỗi" hiện "Wine không mở được phim trong game" (`movie-transcode`, dòng
    `failed to create protondemuxer`, điều kiện `media-new`), với cách sửa "Đọc phim bằng cách cũ của Wine"
    (`media-old`).
  - Game đã đọc phim cách cũ, hoặc chạy Proton 10, thì không được đề nghị.
  - Game khác không đổi gì, vì cách cũ chỉ bật cho game có phim hỏng như vậy.
- **Test:** `AgvnDoctorTest.aMovieThatNeedsSteamsConverterIsReadTheOldWay`, với đúng các dòng trong nhật ký này.
- **Thử máy:**
  1. Tenants of the Dead trên 0.1.70: chơi tới cảnh chuyển. Thanh "Phim trong game không mở được (âm thanh MP3)…" hiện
     → bấm "Chạy lại, đọc phim cách cũ". Game mở lại; chơi tới đúng cảnh đó: phim phải phát (có tiếng), không đen.
     `moi-truong.txt` có `WINE_OLD_MEDIA_SOURCE=1`.
  2. Hồi quy: một game Unity khác có phim MP4 (chỉ H.264) vẫn phát phim, không có thanh, không có biến mới.

## Bản đồ 3D (mv3d, babylon.js) đen màn hình trong Chạy nhẹ (bản 0.1.70)

Báo cáo ngày 27/10/2026 (POCO F8 Pro, Adreno 830, Android 16, WebView): một game RPG Maker MV có plugin mv3d (dựng bản
đồ 3D bằng babylon.js) chạy tới màn tiêu đề và menu, nhưng vào bản đồ là đen toàn màn hình, không có lỗi trên màn
hình. Bản PC (NW.js) cùng thư mục chạy bình thường.

- **Nhật ký:** `BJS - … FRAGMENT SHADER ERROR: 0:438: 'sampler2DShadow' : No precision specified` (nhiều dòng), rồi
  `AdrenoVK-0: Shader compilation failed`, `Pipeline create failed`.
- **Vì sao:** WebGL 2 dùng GLSL ES 3.00. Ở cả hai bước (vertex và fragment), các kiểu `sampler2DShadow`,
  `samplerCubeShadow`, `sampler2DArrayShadow`, `sampler3D`, `sampler2DArray` và các `isampler*`, `usampler*` không có
  độ chính xác mặc định. Shader dùng chúng phải tự khai `precision … <kiểu>;`. Bản babylon.js cũ đi kèm mv3d không khai
  cho shader đổ bóng.
  - ANGLE trên D3D11 hay OpenGL của máy tính bỏ qua lỗi này.
  - ANGLE trên Vulkan (WebView của Android) bắt đúng chuẩn, nên shader không biên dịch được và cảnh 3D không vẽ.
- **Sửa (`html-shader-precision.js`, nạp trước `html-compat.js` như các script Node, `AgvnHtmlNode`):**
  - `shaderSource` của `WebGL2RenderingContext` và `WebGLRenderingContext` được bọc lại.
  - Shader `#version 300 es` dùng một kiểu trên (không tính trong chú thích) mà chưa khai ở đâu thì được thêm
    `precision highp <kiểu>;`. Dòng thêm nằm sau dòng `#extension` cuối, ở phạm vi chung, không nằm trong
    `#if`/`#ifdef` (GLSL bắt `#extension` đứng trước mọi khai báo).
  - Shader khác giữ nguyên: đã khai, GLSL ES 1.00 (WebGL 1), không dùng kiểu nào trong số đó.
  - Console ghi một lần: "[AGVN] Shader WebGL 2 thiếu precision cho sampler2DShadow: app đã thêm…". Số shader đã vá
    nằm ở `window.__agvnShaderPrecision.count`.
  - Plugin vá tạm mà người báo lỗi gắn vào game vẫn vô hại: shader đã có khai báo thì app bỏ qua.
  - Áp dụng cho game Chạy nhẹ có `html-compat.js`: RPG Maker MV/MZ, trang NW.js, trang Electron. Game Tyrano chạy
    không có lớp tương thích, nên chưa có.
- **Test:** `tools/agvn/tests/html_shader_sim.js`.
  - Shader giống babylon.js 4.x có `sampler2DShadow` ở tham số hàm; shader có `#extension` (một dòng trong `#ifdef`);
    vertex shader không có dòng precision nào; và các shader phải để nguyên.
  - Có `glslangValidator` thì mỗi shader được biên dịch thật ở GLSL ES 3.00. Bản gốc bị từ chối ("type requires
    declaration of default precision qualifier"), bản đã vá biên dịch được.
- **Thử máy:**
  1. Game mv3d của báo cáo, gỡ plugin vá tạm: vào bản đồ thấy cảnh 3D, có bóng. `logcat` không còn
     `No precision specified` hay `Pipeline create failed`.
  2. Hồi quy: một game RPG Maker MZ thường (WebGL 2, không 3D) vẫn chạy như cũ.

## Game Python không vẽ gì: nhật ký thiếu logs/ của game (bản 0.1.71)

Báo cáo ngày 27/10/2026 (Xiaomi 26077PC53G, Snapdragon SM8850 / Adreno 840, app 0.1.70): Isekai NTR Inn ("VIET-HOA-CHEAT-
GAMEHUB", game Python đóng gói bằng PyInstaller: `IsekaiNTRInn.exe` 13 MB và `_internal/`) không vào được game.

- **Nhật ký có gì:**
  - Hai lần mở, không vẽ khung nào (FPS 0 suốt phút cuối; lần hai có 3 FPS trong 5 giây đầu).
  - Luồng bận nhất chỉ 1–2 % một nhân, tức game đứng chờ, không chạy và không sập.
  - Wine không báo lỗi, không có hộp thoại lỗi (`trace+msgbox` bật). Wine thoát mã 137 khi người chơi thoát.
  - OpenGL qua `freedreno`/`kgsl`: đường OpenGL mặc định cho máy dùng Turnip, `MESA_GL_VERSION_OVERRIDE=3.3`.
  - logcat của gói chỉ có từ 14:10, còn hai lần chơi ở 09:57–10:00.
- **Thiếu:**
  - Lần hai, thư mục game có thêm `logs/`, nhật ký riêng của game. App chỉ chép các file log nằm ngay cạnh exe
    (`AgvnGameDirLogs`), không vào thư mục con.
  - "Game Python" chưa cho biết game vẽ bằng gì. pygame (SDL2), pyglet, Qt và tkinter vẽ mỗi thứ một kiểu (GDI,
    Direct3D, OpenGL), mà lỗi thường nằm đúng ở đó.
- **Sửa:**
  - **`AgvnGameDirLogs`:** mọi file `.log` và `.txt` trong thư mục `logs/` hoặc `log/` cạnh exe được chép như nhật ký
    của engine: chỉ file ghi trong phiên đó, file lớn thì cắt giữ phần đầu và phần cuối, tối đa 8 file mới nhất.
  - **`AgvnPythonFacts`:** game PyInstaller có thêm một dòng trong `su-kien.txt`, ví dụ "Game Python: Python 3.12 ·
    thư viện: pygame, numpy · DLL: SDL2.dll". Thông tin đọc từ tên file trong `_internal/` (PyInstaller 6) hoặc cạnh
    exe (PyInstaller 5).
- **Chưa biết nguyên nhân.** Cần nhật ký trong `logs/` của game (hoặc gói nhật ký từ 0.1.71), và
  `HUONG-DAN-CAI-GAMEHUB.txt` để biết GameHub cài game này thế nào.
- **Test:** `AgvnPythonGameTest`.

## Kéo ngón tay xoay camera, và bàn phím cho ô nhập chữ (bản 0.1.71)

Góp ý ngày 27/10/2026 của người chơi: bấm vào chỗ cần nhập chữ thì bàn phím không hiện. Ở game đi lại tự do và xoay
góc nhìn, đè ngón tay lên màn hình rồi kéo thì camera không xoay. Game ví dụ: Romantic Escape (Unity 2022.3 IL2CPP, có
Input System nên cú chạm đã đi qua `agvn-winhandler.exe`, Adreno 830). Sửa cho cả game Windows lẫn game "Chạy nhẹ".

- **Nhật ký Wine của Romantic Escape:** `grab_clipping_window XInput2 not supported, refusing to clip to
  (640,360)-(640,360)`. Game giấu con trỏ và giữ nó ở giữa màn hình (`CursorLockMode.Locked` của Unity), rồi đọc
  quãng chuột đi được (raw input), không đọc chỗ con trỏ đứng.
- **Vì sao camera không xoay:**
  - Cú chạm gửi chỗ ngón tay đứng: chuột được dời tới đúng điểm ảnh đó. X11 của Wine từ chối kẹp con trỏ (không có
    XInput2) và bỏ luôn vùng kẹp của game; mỗi lần game đặt lại vùng kẹp thì con trỏ lại về (640,360).
  - Mỗi lần dời, game nhận quãng đi bằng chỗ ngón tay trừ điểm giữa màn hình, không phải quãng ngón vừa kéo. Camera
    quay mãi về một phía hoặc không theo ngón.
  - Game nhận chuột qua X server thì bị y như vậy: game liên tục đưa con trỏ X về một điểm (warp).
- **Sửa: `agvn-winhandler.exe` 2** (`app/src/main/cpp/winlator/winhandler.c`):
  - **`RC_AGVN_STATE` (mã 15):** gửi về app mỗi khi trạng thái đổi và giữ yên qua hai lần đọc (đọc 50 ms một lần), và
    gửi lại mỗi giây.
    - Bit 0: game giữ chuột. Con trỏ bị ẩn (`GetCursorInfo`) và bị kẹp trong một vùng nhỏ, mỗi chiều không quá 1/4 màn
      hình (`GetClipCursor`). Unity Locked kẹp vào một điểm, chế độ chuột tương đối của SDL kẹp vào vài điểm ảnh.
    - Không tính là giữ chuột: game giấu con trỏ để tự vẽ con trỏ riêng, kể cả khi kẹp nó trong cửa sổ (`Confined` của
      Unity). Cú chạm ở game đó vẫn bấm đúng chỗ ngón.
    - Bit 1: có con trỏ nhập chữ (caret) của Windows trong cửa sổ đang ở trước (`GetGUIThreadInfo`), tức đang ở trong
      một ô chữ.
  - **Vùng kẹp mất ngay sau khi game đặt (sửa sau bản 0.1.148, chưa thử máy; `AgvnWineClip`):** game chỉ kẹp con trỏ vào
    một điểm rồi ẩn nó thì bit 0 không lên. Không có XInput2 thì `X11DRV_ClipCursor` của Wine gọi
    `NtUserClipCursor(NULL)`: vùng kẹp mất sau vài phần nghìn giây, còn exe đọc 50 ms một lần. Cú chạm vẫn đi như chuột
    thường, camera không theo ngón.
    - Lúc mở game, app thay 13 lệnh trong `winex11.so` của Proton 9 và Proton 10, chỉ khi đúng là tệp app mang theo (so
      SHA-256). Vùng kẹp nhỏ hơn 16 điểm ảnh mỗi chiều thì wineserver giữ thật, và Wine dời cửa sổ kẹp của nó tới đó:
      X server của app nhận được yêu cầu này thì biết ngay game giữ chuột ở đâu (`AgvnMouseLook.clipped`). Game thả ra
      thì Wine gỡ cửa sổ đó (`unclipped`). Vùng lớn hơn (cửa sổ, cả màn hình) vẫn bị bỏ như trước.
    - Proton 11 và Wine khác vẫn như trước.
    - `su-kien.txt` ghi một lần `Wine Proton 9: game giữ chuột ở một điểm thì Wine giữ thật (winex11.so)…`. Muốn một game
      chạy như cũ thì đặt biến môi trường `AGVN_WINE_CLIP=0` cho game.
    - Test: `AgvnWineClipTest`, `AgvnMouseLookTest`. Trên PC, cả hàm `X11DRV_ClipCursor` lấy từ hai tệp thật đã chạy
      bằng trình giả lập ARM64: vùng kẹp nhỏ thì cửa sổ kẹp được dời, mọi trường hợp khác giống hệt trước khi sửa.
  - **Dời tương đối:** `RC_AGVN_POINTER` có cờ `0x40000000` thì (x, y) là quãng dời, gửi bằng một `SendInput` tương
    đối. Game nhận raw input, DirectInput và `WM_MOUSEMOVE`, còn con trỏ vẫn ở chỗ game giữ.
  - **Tắt gia tốc chuột** (`SPI_SETMOUSE {0, 0, 0}`): Wine cũng như Windows nhân đôi một bước dời lớn hơn 6.
  - Bản dựng bằng mingw-w64 GCC 13 (`scripts/agvn/winhandler/build-winhandler.sh`) cho đúng một file, SHA-256
    `3352a873f4880cb6634c80782eddd180bf94da25920d4aa7c04e4bb419aba623`.
  - **Mọi game có lối tắt mở bằng `agvn-winhandler.exe`** (`AgvnStarter`), để app biết được hai điều trên ở mọi game.
    Cú chạm của game không cần raw input vẫn đi qua X server như trước. `winhandler.exe` của Winlator chỉ dùng khi app
    không chép được file vào `C:\windows` của container.
  - **Chỉ nhận lệnh của app (AGVN 7):** exe nhận lệnh ở cổng UDP 7946 của máy, app nào trong máy cũng gửi tới được, và
    lệnh `RC_EXEC` chạy một chương trình với quyền của AGVN Player. Mỗi lần mở, app tạo một mã ngẫu nhiên 8 byte, đưa
    cho exe bằng tham số `/key` và gắn vào cuối mỗi gói (`AgvnHelperKey`). Gói không có mã thì exe bỏ
    (`app/src/main/cpp/agvn/app-key.h`). `moi-truong.txt` ghi lệnh chạy Wine không kèm mã.
    - Màn desktop của container (mở không kèm game) từ đó cũng mở bằng `agvn-winhandler.exe`; bàn phím ở đó vẫn chỉ mở
      bằng nút [⌨].
    - Bản AGVN 7 dựng bằng zig 0.13.0 (`scripts/agvn/winhandler/build-winhandler-zig.py`), cùng kiến trúc và cùng danh
      sách hàm nhập với bản dựng bằng mingw-w64, SHA-256
      `e1a71f551cfb24b9669f3c487887d325e860b6c6a2a0977522035f91d0a64790`.
    - Bản này (29/12/2026) có thêm `break` sau `RC_EXEC`. Trước đó gói bảo mở file chạy tiếp vào `RC_KILL_PROCESS`: tên
      nào đọc được từ chính gói đó thì chương trình trùng tên bị tắt. Gói của app chỉ cho ra tên một ký tự, nên chưa game
      nào bị tắt vì lỗi này.
    - Test: `AgvnHelperKeyTest`; `scripts/agvn/winhandler/test/app-key-test.c` và `key-test.py` (chạy exe thật).
- **Sửa: app (`AgvnMouseLook`):**
  - App coi là game giữ chuột khi `agvn-winhandler.exe` báo bit 0, hoặc khi Wine dời cửa sổ kẹp tới một điểm (sau bản
    0.1.148, `AgvnWineClip`). App cũng coi vậy khi game đưa con trỏ X về cùng một điểm từ 3 lần trở lên, mỗi lần cách
    lần trước không quá 0,5 giây; trạng thái này còn 1 giây sau lần cuối.
  - Khi game giữ chuột, cú kéo ngón gửi quãng ngón vừa đi, ở cả chế độ màn hình cảm ứng lẫn touchpad (cần analog đặt
    làm chuột cũng vậy).
    - Game mở bằng `agvn-winhandler.exe` 2: gửi bằng `SendInput` tương đối.
    - Game khác: dời con trỏ X từ chỗ game đang giữ nó.
  - Lần chạm đầu của mỗi cú kéo không gửi gì, sau 0,25 giây ngón không động cũng vậy: đặt ngón ở chỗ khác thì camera
    không giật.
  - Nhấn và nhả nút chuột vẫn như trước. Ở chế độ màn hình cảm ứng, cú kéo vẫn giữ nút trái như mọi cú kéo.
  - Game thả chuột ra (mở menu, hiện con trỏ) thì cú chạm lại bấm đúng chỗ ngón như trước.
  - `su-kien.txt` ghi một lần: "Game giữ chuột (camera xoay theo chuột): kéo ngón tay gửi độ dịch chuyển của ngón qua
    agvn-winhandler.exe (SendInput)".
- **Sửa: bàn phím cho game Windows (`AgvnCaretKeyboard`):**
  - Game có caret của Windows (ô nhập tên, ô của launcher) thì bàn phím Android hiện lên. Caret mất thì bàn phím app đã
    mở cũng đóng lại.
  - Người chơi tự đóng bàn phím thì nó đóng tới ô chữ sau.
  - Ô chữ game tự vẽ (InputField của Unity, ô của Unreal) không có caret của Windows: vẫn dùng nút [⌨] như trước.
  - `su-kien.txt`: "Game có ô nhập chữ (con trỏ nhập chữ của Windows): mở bàn phím Android".
- **Sửa: bàn phím cho game "Chạy nhẹ" (`html-keyboard.js`, `AgvnPageKeyboard`):**
  - WebView chỉ mở bàn phím khi người chơi tự chạm vào ô chữ. Ô do script đặt focus (ô nhập tên của plugin RPG Maker,
    ô mà phần xử lý chạm của game chuyển focus tới) thì không có bàn phím.
  - Script chạy ở mọi trang sau khi trang nạp xong. Một ô chữ nhận focus thì bàn phím lên. Không còn ô chữ nào có focus
    thì bàn phím xuống, trừ bàn phím của [⌨] (ô của nó giữ focus lúc đó).
    - Ô chữ: `input` kiểu text, password, search, email, number, tel, url hoặc không ghi kiểu; `textarea`;
      `contenteditable`. Ô bị khoá hay chỉ đọc không tính.
  - Ô người chơi không thấy thì không mở bàn phím: engine giữ focus ở một ô ẩn để đọc phím (nhỏ hơn 4×4 điểm ảnh, nằm
    ngoài màn hình, trong suốt hay `visibility: hidden`).
- **Chưa làm:** kéo ngón xoay camera cho game "Chạy nhẹ". Mỗi engine 3D trên web tự đọc chuột (Pointer Lock), nên chưa
  có cách chung; cần một game cụ thể để làm.
- **Test:**
  - `scripts/agvn/winhandler/test/run-test.sh` chạy bằng Wine 9 trên Linux (Xvfb). Test này dùng `looker.exe`:
    - Lần lượt: giữ chuột như Unity Locked, thả ra, hiện một ô EDIT, giấu con trỏ mà không kẹp, kẹp mà không giấu,
      rồi giấu và kẹp trong cửa sổ.
    - Kết quả: `STATE 1` lúc giữ chuột, `STATE 2` lúc có ô EDIT, 0 ở các lúc khác. Có đủ 20 lần `raw 7 -3`, tức không
      bị gia tốc.
  - `AgvnMouseLookTest`; `tools/agvn/tests/html_keyboard_sim.js`.
- **Thử máy:**
  1. Romantic Escape: đè ngón và kéo thì camera xoay theo ngón; nhấc ngón đặt chỗ khác thì camera không giật. Mở menu
     của game: chạm vẫn bấm đúng nút. Để ý xem cú kéo có làm game tưởng là bấm chuột không (tự nói chuyện, tự nhặt
     đồ), vì ở chế độ màn hình cảm ứng cú kéo vẫn giữ nút trái.
  2. Một game Windows có ô chữ của Windows (launcher có ô nhập tên hay mã, hộp thoại hỏi tên): bàn phím tự hiện, gõ
     được, xong thì ẩn.
  3. Một game RPG Maker MV/MZ có plugin nhập tên: bàn phím hiện khi ô nhập tên mở.
  4. Hồi quy: một game 2D thường (Ren'Py chạy bằng Windows, RPG Maker VX Ace, Unity 2D) mở, chạm và kéo như cũ;
     game Unity có Input System (Open At Nine) bấm menu được; game có đường dẫn có dấu vẫn mở được.

## Game Electron đứng ở Proton 9: đề nghị Wine mới (Proton 10) (bản 0.1.72)

Báo cáo ngày 27/10/2026 (Xiaomi 2510DPC44G và POCO F8 Pro, Snapdragon 8 Elite, Adreno 830). Game Electron 18.3
(Chromium 100) dùng Cocos Creator 2.4, có Steam qua greenworks. Từ bản 0.1.64 tới 0.1.70, chạy bằng Proton 9 thì game
đứng ở trang đầu (FPS 0, "không phản hồi" 34 phút).

- **Cùng game ở chỗ khác:**
  - GameHub (Proton 11 arm64x, FEX 20260913, DXVK 2.6): chạy, vào ván khoảng 31 FPS.
  - Proton 10.0-4 của app: chạy, màn tiêu đề 30 FPS (bảng đo cấu hình Chromium của người báo lỗi).
  - Cấu hình FEX hai bên gần như giống nhau. Vậy nghi phạm chính là bản Wine.
- **Sửa (`AgvnWine10Fix`):** "Tự sửa lỗi" có thêm nút "Chạy bằng Wine mới (Proton 10)" (`wine-new`), đứng đầu ở "Game
  đứng ở trang đầu hay màn hình tải" (`chromium-frozen`) và ở "Game đứng hình, treo" (`report-freeze`).
  - Chỉ có cho game Electron hoặc NW.js (`GameExeResolver.chromiumShell`) đang chạy Proton 9. Game đã từ Proton 10 quay
    về (`wine-old`, `agvnNotWine10`) thì không có nút này nữa.
  - Đứng trước "Chạy nhẹ": Proton 10 chạy cả tiến trình chính của Electron (Steam, lưu game), còn "Chạy nhẹ" chỉ chạy
    trang.
  - Proton 10 đã cài thì game chuyển sang container của nó ở lần mở sau (`AgvnGameMove`).
  - Proton 10 chưa cài (khoảng một phút, cần trống khoảng 900 MB) thì lần mở sau cài trước
    (`PreLaunchCheck`), có hộp ghi phần trăm, rồi mới chuyển.
  - Cài không được thì báo "Không cài được Wine mới…" và game mở bằng Proton 9 như trước.
- **Mở game theo container đang giữ file của game (`AgvnStartContainer`):**
  - Lối tắt ngoài màn hình chính ghi container và file của lúc tạo. Game đã chuyển sang Proton 10 thì file cũ bị xoá,
    nên lối tắt mở sai Wine hoặc không mở được.
  - Mở bằng adb với `container_id 1` cho game đang ở Proton 10 cũng chạy nhầm Proton 9.
  - Giờ, lúc mở, container nào có file của game trên màn hình Windows (Desktop) thì game chạy ở container đó. File đã
    mất thì app tìm file cùng tên ở Desktop của container khác. File không nằm trên Desktop nào (lệnh chạy của trình
    quản lý file) thì giữ container đã ghi.
  - File không còn ở Desktop nào (game đã xoá mà biểu tượng ngoài màn hình chính còn đó) thì app báo một câu rồi về thư
    viện (`AgvnStartCard`). Trước đó Wine chạy với lệnh rỗng và cả app văng (`StringIndexOutOfBoundsException` ở
    `FileUtils.getDirname`, máy thử, 29/12/2026).
  - Đổi tên game (menu của game, hoặc ô Tên trong cài đặt) thì biểu tượng đó đổi tên theo và mở file mới. Giờ chơi, ảnh tự
    chọn, hồ sơ, trạng thái "Tự sửa lỗi", bản lưu và nhật ký giữ theo tên game nên cũng được chuyển sang tên mới, một chỗ
    làm cho cả hai cách đổi (`AgvnRename`). Tên đã có game khác dùng thì app báo và giữ tên cũ.
  - File còn nhưng mất dòng chạy (`Exec`) thì thư viện mời "Chọn lại tệp chạy" bằng màn chọn thư mục của "Thêm game", rồi
    ghi lại đúng mục đó, trong đúng container đó (`AgvnPickProgram`).
  - Bấm "Chơi" mà game không còn ở chỗ ghi trong mục của nó thì app nói rõ: thẻ nhớ chưa cắm, thư mục đã dời hay đổi tên,
    hoặc mất tệp chạy (`AgvnGamePlace`). Trước đó Wine vẫn chạy: màn đen rồi tắt. Chỉ xét game trên bộ nhớ chung
    (`/storage`), game cài trong ổ C: thì chạy như cũ.
  - "Trỏ lại thư mục" (hộp trên, hoặc trang game → "Nâng cao", `AgvnMovedGame`): người chơi mở chỗ mới, app tìm game ở đó
    và trong các thư mục con, rồi chỉ đổi đường dẫn trong mục cũ (`AgvnMovedCard`), nên phím (cả phím "Chạy nhẹ", nhớ theo thư mục), đồ họa, driver còn đủ. App
    ghi cỡ của tệp chạy và của tệp dữ liệu lớn nhất lúc thêm game và mỗi lần chơi (`AgvnGameMark`): cả hai còn khớp thì
    trỏ ngay, khớp một nửa hoặc chưa từng ghi thì hỏi, không khớp gì thì coi là game khác. Riêng tệp chạy không đủ: mọi
    game RPG Maker VX Ace có chung một `Game.exe`.
  - Save của Ren'Py 6/7 trên "Chạy nhẹ" (`AGVN-Player/renpy/<tên thư mục>`) được chép theo tên mới. Game chạy bằng trang
    web (trừ RPG Maker MV/MZ) giữ save theo tên thư mục nên app nhắc khi tên đã đổi.
- **Tham số chạy và biến môi trường (lỗi 3 của báo cáo):**
  - Đường đi đã kiểm: "Tham số chạy" trong cài đặt game (`execArgs`) → lệnh Wine (`getWineStartCommand`) →
    `agvn-winhandler.exe` chuyển từng tham số cho game, mỗi tham số trong ngoặc kép.
  - `moi-truong.txt` ghi đủ biến môi trường, tham số và lệnh chạy (từ bản 0.1.68).
  - Cần một lần chạy có đặt tham số để chốt.
- **App khác mở game (`AgvnOutsideStart`, 29/12/2026):**
  - Màn chạy game phải mở cho app khác gọi (phần mềm dàn game), nhưng trước đó nó chạy bất kỳ file `.desktop` nào được
    đưa: app lạ ghi một file vào Download là chạy được chương trình của nó bằng quyền đọc mọi file của app.
  - Giờ app khác chỉ mở được game có trong thư viện, bằng chính file của thư viện. Bản "Xuất" cho phần mềm dàn game được
    đổi về file đó: tìm theo tên, rồi theo chương trình nó chạy. Mỗi app hỏi người chơi một lần; bấm "Không" thì lần
    sau hỏi lại.
  - Không hỏi: chính app, lối tắt ngoài màn hình chính (Android mở nó bằng tên app) và adb (`com.android.shell`).
    Android 9 và 10 không kiểm tên app gọi, nên ở đó adb cũng chỉ mở được file nằm trong thư mục riêng của app.
  - Test: `AgvnOutsideStartTest`, `AgvnManifestTest` (danh sách quyền, và những màn app khác mở được).
- **Chưa sửa:**
  - **Hình lệch khi Chromium ghép hình bằng GPU** (cấu hình C/D: bỏ `--disable-gpu-compositing`). Hình lệch lên trên,
    sang trái khoảng 100×63 điểm ảnh máy, còn chỗ chạm vẫn đúng. Bộ vẽ Vulkan đặt mỗi cửa sổ theo vị trí trong cửa sổ
    cha (`collectWindowNodes`), và `ReparentWindow` giữ vị trí Wine gửi, nên chưa thấy chỗ sai trong mã. Cần nhật ký
    lúc hình lệch, để có danh sách cửa sổ với vị trí và cỡ.
  - **SELinux chặn chạy `D3DCompiler_47.dll` nằm trên bộ nhớ chung** (`avc: denied { execute } … dev="fuse"`). Chưa
    đổi, vì với Proton 10 game đã chạy được.
- **Test:** `AgvnStartContainerTest`; `AgvnStartCardTest`; `AgvnGamePlaceTest`; `AgvnGameMarkTest`; `AgvnMovedGameTest`;
  `AgvnRenameTest`; `AgvnDoctorTest` và `AgvnRepairTest` (thứ tự nút).
- **Thử máy:**
  1. Game Electron của báo cáo trên Proton 9, đứng ở trang đầu rồi thoát: "Tự sửa lỗi" có "Chạy bằng Wine mới (Proton
     10)" đứng đầu. Bấm vào thì hộp cài Wine mới hiện ra (lần đầu), rồi game mở bằng Proton 10.
  2. Lối tắt của game đó trên màn hình chính, tạo trước khi chuyển: game mở bằng Proton 10.
  3. Hình lệch: dùng cấu hình C, khi hình lệch thì mở ⋮ → Tự sửa lỗi → "Chạm, bấm không ăn" (để `su-kien.txt` ghi danh
     sách cửa sổ), rồi gửi nhật ký kèm ảnh chụp màn hình. Ghi rõ nút ⛶ ("Vừa màn hình") đang bật hay tắt.
  4. Hồi quy: một game Proton 9 khác và một game Chạy nhẹ mở từ thư viện như cũ.

## Cách đọc phim cũ không còn mất khi "Trả cấu hình chạy tốt" (bản 0.1.73)

Báo cáo ngày 27/10/2026 (TECNO LE6h, Mali-G57, app 0.1.70): Tenants of the Dead chơi tới ngày 3 thì đen màn hình lúc
chuyển cảnh.

- **Nhật ký:**
  - 15:07:53: người chơi bấm "Chạy lại, đọc phim cách cũ" (`WINE_OLD_MEDIA_SOURCE=1`). Phiên 15:07:57 chơi được 26 phút,
    phim phát được.
  - Lúc nạp cảnh ngày 3 (`Setting up 4 worker threads for Enlighten.` là dòng cuối của `Player.log`), máy chỉ còn
    khoảng 200 MB RAM trống (app và game RSS 3,5 GB). Game tắt, Tự sửa lỗi báo `low-ram-end` và đề nghị
    "Trả cấu hình chạy tốt".
  - Từ phiên 15:34:54, `moi-truong.txt` không còn `WINE_OLD_MEDIA_SOURCE=1`. Phiên 15:39:38: `WindowsVideoMedia error
    0xc00d36bb … CreateObjectFromByteStream` và `failed to create protondemuxer` như trước khi sửa. Phim không mở, màn
    hình đen.
- **Vì sao:** "cấu hình chạy tốt" được lưu lúc 15:06:20 (hết lỗi nhờ đổi Đồ họa), trước lúc người chơi chọn cách đọc phim
  cũ. "Trả cấu hình chạy tốt" (`restore-good`) đặt lại toàn bộ biến môi trường của game theo bản lưu đó, nên bỏ mất
  `WINE_OLD_MEDIA_SOURCE=1`. "Đặt lại như lúc thêm game" (`reset`) cũng vậy.
- **Sửa (`AgvnMediaFoundation.keepOldSource`, `AgvnGoodConfig.restored`):**
  - Hai cách sửa đặt lại toàn bộ cấu hình đó giờ giữ `WINE_OLD_MEDIA_SOURCE`, nếu game đang bật nó. Cách này chỉ được
    bật cho game có phim không mở được, nên bỏ đi là phim lại đen.
  - "Trả cấu hình chạy tốt" không còn được đề nghị khi chỗ khác nhau duy nhất là cách đọc phim.
  - Thử một cách sửa rồi trả lại (`AgvnRepair.restore`) vẫn trả lại đúng như trước, kể cả khi cách sửa đang thử là
    "Đọc phim bằng cách cũ".
- **Hết RAM ở cảnh ngày 3:** việc này app đã xử lý từ trước. Sau lần tắt vì hết RAM, game chạy với mức tiết kiệm RAM
  như Siêu nhẹ (`AgvnMemorySaver`, `su-kien.txt`: "Tiết kiệm RAM như Siêu nhẹ").
- **Test:** `AgvnMediaFoundationTest.theOldMovieReaderOutlivesAWholeFixThatPredatesIt`.
- **Thử máy:**
  1. Tenants of the Dead: khi thanh "Phim trong game không mở được" hiện, bấm "Chạy lại, đọc phim cách cũ".
  2. Sau một lần game tắt vì hết RAM, chọn "Trả cấu hình chạy tốt". `moi-truong.txt` của lần mở sau vẫn có
     `WINE_OLD_MEDIA_SOURCE=1`, và phim ở cảnh chuyển ngày 3 phát được.

## Game Unity dùng AVPro Video không mở được phim nào (bản 0.1.73)

Báo cáo ngày 30/10/2026 (POCO F8 Pro, Android 16, app 0.1.70, Proton 9 + FEXCore, DXVK): NZGY (Unity 2022 IL2CPP) phát
phim bằng plugin AVPro Video (RenderHeads). Phim đứng ở "đang tải đệm video", rồi game báo "Mạng gặp sự cố hoặc không
có video". Cùng thư mục trên Windows phát bình thường.

- **Đo (bản thăm dò tự mở từng mẫu bằng AVPro, và nhật ký Wine kênh `mfplat`):**
  - Game đưa AVPro URL `file:///F:/AGVN/.../A-0.mp4`. Mọi định dạng (H.264, VP8, VP9, MPEG-4, WMV, Theora) hỏng như
    nhau: `MFCreateFile` lỗi `0x80070003`, rồi Media Engine "Failed to create source object, hr 0x80004003".
  - Đưa đường dẫn Windows thường (`F:\...\A-0.mp4`), cấu hình mặc định: Media Foundation có giải mã phần cứng vẫn
    không mở; không giải mã phần cứng thì H.264 chạy (VP8 không); DirectShow thì H.264 và VP8 chạy.
  - Đường WinRT của AVPro: game sập trong `kernelbase.dll`, gọi từ `AVProVideoWinRT.dll`.
- **Vì sao:**
  - **URL:** bộ xử lý `file:` của Wine (`mfplat`, Proton 9 và Wine 9.0) chỉ bỏ `file://`, nên `file:///F:/x.mp4` thành
    `/F:/x.mp4`, không phải tệp nào. Dựng lại được trên PC bằng Wine 9.0 (`scripts/agvn/mfurl/run-test.sh`):
    `file:///C:/a-0.mp4` → `0x80070003`, còn `file://C:/a-0.mp4` và `C:\a-0.mp4` mở được.
  - **Giải mã phần cứng:** AVPro tạo DXGI device manager bằng `MFCreateDXGIDeviceManager` để đưa cho Media Engine. App
    đặt `WINE_DO_NOT_CREATE_DXGI_DEVICE_MANAGER=1` cho mọi game (mục `AgvnMediaFoundation` ở trên, vì VideoPlayer của
    Unity), và khi đó `mfplat.dll` của Proton 9 chỉ in "stubbing out" rồi trả lỗi (chuỗi này có trong `mfplat.dll`
    của `proton-9.0-arm64ec`).
  - **WinRT:** Wine không có `Windows.Media.Playback`.
- **Sửa:**
  - **URL, mọi game (`AgvnMfFileUrl`, `agvn-mfurl.dll` từ `app/src/main/cpp/agvn/mf-file-url.c`):** một bộ xử lý `file:`
    của AGVN đứng trước bộ của Wine. URL dạng `file:///X:...` được đổi thành đường dẫn Windows (`PathCreateFromUrlW`, nên
    `%20` cũng đúng) rồi giao cho bộ của Wine. Mọi URL khác đi qua nguyên vẹn. DLL nằm trong `system32` (64-bit) và
    `syswow64` (32-bit) của container. Class của nó được ghi vào `system.reg` (cả hai nhánh), và nó được khai là bộ xử
    lý `file:` trong `user.reg`: Wine đọc HKCU trước HKLM, nên mục của Wine giữ nguyên. Registry ghi một lần cho mỗi
    container (`agvnMfFileUrl`); DLL được kiểm mỗi lần mở game.
  - **Game có AVPro (`AgvnAvPro`):** có `AVProVideo.dll` trong `<Tên>_Data/Plugins/` (hoặc thư mục con như `x86_64/`):
    - app không đặt `WINE_DO_NOT_CREATE_DXGI_DEVICE_MANAGER`, để giải mã phần cứng có DXGI device manager;
    - có `AVProVideoWinRT.dll` thì thêm `avprovideowinrt=d` vào `WINEDLLOVERRIDES`: Wine không nạp nó, AVPro báo không
      nạp được DLL thay vì làm sập game.
    - Người chơi tự đặt hai biến đó (của container hoặc của game) thì vẫn giữ.
  - Game khác: chỉ có bộ xử lý `file:` mới, và với nó mọi URL khác vẫn tới Wine như cũ.
- **Phía game NZGY:** bản Việt hoá đã tự mở phim bằng đường dẫn Windows và dùng DirectShow khi chạy dưới Wine; bản sửa
  này dành cho các game AVPro khác (và các game đưa Media Foundation URL `file:///`).
- **Chưa rõ:** Media Foundation có giải mã phần cứng, khi đã có DXGI device manager, chưa đo trên máy. Media Engine của
  Wine có thể gặp đúng lỗi chép khung hình qua texture D3D11 mà VideoPlayer từng bị; khi đó cần nhật ký với
  `+mfplat,+mfmediaengine,+winegstreamer`. Chưa biết AVPro có tự lùi về Media Foundation khi không nạp được WinRT không.
- **Test:** `AgvnMfFileUrlTest`, `AgvnAvProTest`; trong Wine trên PC: `scripts/agvn/mfurl/run-test.sh` (dòng nào của
  lần chạy thứ hai cũng `0x00000000`, trừ tệp không có: `0x80070002`).
- **Thử máy:**
  1. Bản thăm dò (`agvn-thudo.flag`) với một bản NZGY còn mở phim bằng `file:///` (bản trước khi vá `HotUpdate.dll`):
     Media Foundation không giải mã phần cứng phải mở được H.264; có giải mã phần cứng thì ghi lại kết quả. Đường WinRT:
     game không sập.
  2. `moi-truong.txt` của game NZGY: không có `WINE_DO_NOT_CREATE_DXGI_DEVICE_MANAGER`, có `avprovideowinrt=d` trong
     `WINEDLLOVERRIDES` (nếu game có `AVProVideoWinRT.dll`).
  3. NZGY bản Việt hoá hiện tại: phim, tiếng, phụ đề Việt vẫn chạy (DirectShow).
  4. Hồi quy: một game Unity có VideoPlayer (không có AVPro) vẫn có `WINE_DO_NOT_CREATE_DXGI_DEVICE_MANAGER=1`, phim vẫn
     phát, RAM không tăng mỗi phim. Một game Unreal hoặc visual novel có phim MP4 vẫn phát.

## Driver đồ họa không cấp bộ nhớ dù máy còn: game Unreal Engine 5 đứng hoặc tắt lúc mở (bản 0.1.73)

Báo cáo ngày 30/10/2026 (Xiaomi 2510DPC44G, Adreno 830, Android 16, RAM 11 GB, app 0.1.70, Proton 9 + FEXCore, DXVK,
driver qua Wrapper): một game Unreal Engine 5 (Shipping, DX11) khoảng 20 giây sau khi mở thì đen màn hình. Có lần đứng
hẳn (FPS 0, người chơi phải thoát), có lần hiện `LowLevelFatalError [D3D11Util.cpp:294] … CreateTexture2D(...) failed
with error E_INVALIDARG` (1000×1000, `B8G8R8A8_UNORM`, `RENDER_TARGET | SHADER_RESOURCE`). Exe gốc của hãng, không
thêm DLL, cũng vậy.

- **Nhật ký:** `DxvkMemoryAllocator: Memory allocation failed`, `Size: 4145152`, `Mem types: 0,1,2`, rồi bảng heap
  `0: 8341 448 193 207 3355`: mới cấp 448 MB trong budget 3.355 MB. RAM trống thấp nhất 3,3 GB, không bị Android diệt,
  máy không nóng. "Tự sửa lỗi" đọc thành "Game hết bộ nhớ đồ họa" (`gpu-memory`), nên đề nghị hạ Đồ họa và bật mức
  tiết kiệm RAM cao nhất, vô ích. Gói nhật ký ghi "Nhật ký engine đã chép: 0 file".
- **Vì sao (người báo đã tìm ra 31/10):** render target đó game đánh dấu chia sẻ (`D3D11_RESOURCE_MISC_SHARED`), nên
  DXVK xin bộ nhớ xuất được (export). Driver báo có hỗ trợ nhưng từ chối mọi lần cấp loại này; texture thường thì cấp
  bình thường.
  - winevulkan của Proton 9 (`vulkan.c`, nhánh `proton_9.0`) chỉ báo `VK_KHR_external_memory_win32` cho game khi driver
    có `VK_KHR_external_memory_fd`.
  - Không có nó, DXVK 2.3.1 và 1.10.3 (`DxvkImage::canShareImage`) tạo texture chia sẻ thành texture thường, chỉ in
    "Failed to create shared resource: VK_KHR_EXTERNAL_MEMORY_WIN32 not supported". Game không đưa texture cho chương
    trình khác thì không thấy khác gì.
- **Sửa:**
  - **Nhận dạng (`AgvnGpuAlloc.roomLeft`, điều kiện `gpu-room`):** DXVK báo cấp phát hỏng trong khi mọi heap DXVK in ra
    sau đó còn ít nhất 256 MB (và gấp 4 lần lượng xin) dưới budget. Đọc được cả bảng của DXVK 2.x lẫn dòng `Heap 0: …
    MB budget (driver)` của DXVK 1.x. Một heap đã chạm budget thì vẫn là "hết bộ nhớ đồ họa" như cũ.
  - **Tự sửa lỗi (`gpu-refused`):** "Driver đồ họa không cấp bộ nhớ cho game, dù máy còn", với điều kiện chỉ là
    `gpu-room`, nên game đứng hình rồi người chơi thoát cũng được hỏi. Không tính là hết RAM, nên không bật tiết kiệm
    RAM. Cách sửa, theo thứ tự: "Tắt bộ nhớ đồ họa chia sẻ của driver" (`vk-no-shared`: thêm `VK_KHR_external_memory_fd`
    vào danh sách tiện ích Vulkan tắt của riêng game, tức `WRAPPER_EXTENSION_BLACKLIST`), đổi driver, đổi DXVK, gửi
    nhật ký.
    - Từ 29/12/2026, cách đó đặt luôn "Loại tài nguyên" của game là `ahb`. Bộ nhớ của game 32-bit do wrapper xin, và
      wrapper vẫn gọi hàm của `VK_KHR_external_memory_fd` với hai loại kia dù tiện ích đã tắt, nên game văng ngay khi
      mở. Game 64-bit không đổi gì.
    - Game 32-bit vừa đổi loại bộ nhớ mà bị từ chối thì nút của loại còn lại đứng trước: xem "Game 32-bit màn hình đen
      trên Mali".
  - **Lúc đang chơi (`AgvnGpuAllocWatch`):** thấy lỗi đó trong lúc chơi thì `su-kien.txt` ghi lại, và một thanh báo hiện
    một lần mỗi phiên, kèm nút "Chạy lại, tắt bộ nhớ chia sẻ" (game tắt và tự mở lại; phần chưa lưu mất).
  - **Nhật ký Unreal (`AgvnUnrealLogs`):** project được tìm từ thư mục trên `Binaries/Win64` của exe, từ các thư mục
    của game có `Binaries`, rồi mới tới tên thư mục game. Trước đây chỉ dùng tên thư mục game, nên bản chép đổi tên thư
    mục thì không tìm thấy log. Mỗi thư mục `Saved` (trong game và trong `%LOCALAPPDATA%\<Project>`) cho 2 log mới
    nhất trong `Logs`, và log cùng `CrashContext.runtime-xml` của thư mục mới nhất trong `Crashes` (không lấy
    minidump).
- **Chưa rõ:**
  - Driver nào bên dưới Wrapper từ chối ("Wrapper driver 26.1.99" có thể là Turnip qua Wrapper). Với driver khác, bộ nhớ
    export có thể cấp được; vì vậy việc tắt chỉ áp cho game gặp lỗi, không áp cho mọi game.
  - Một game gửi texture chia sẻ sang chương trình khác (hiếm: lớp phủ, trình duyệt nhúng) sẽ không thấy texture đó khi
    đã tắt. Muốn bật lại: xoá `VK_KHR_external_memory_fd` khỏi "Tiện ích Vulkan đã tắt" của game.
  - Game UE 5.8 khác chết khoảng 60 giây sau khi mở (báo cáo cũ) có thể cùng nguyên nhân: xem `su-kien.txt` có dòng
    "Driver đồ họa không cấp bộ nhớ…" không.
- **Test:** `AgvnDoctorTest.theDriverRefusesGpuMemoryThatIsThere` (đúng các dòng của báo cáo), `AgvnUnrealLogsTest`.
- **Thử máy:**
  1. Game UE5 của báo cáo, cấu hình cũ: khi game đứng, thanh "Driver đồ họa không cấp bộ nhớ cho game" hiện → bấm
     "Chạy lại, tắt bộ nhớ chia sẻ". Game mở lại; `moi-truong.txt` có `WRAPPER_EXTENSION_BLACKLIST` chứa
     `VK_KHR_external_memory_fd`; game qua được chỗ 20 giây và vẽ hình.
  2. Không bấm thanh, thoát game: "Tự sửa lỗi" hiện "Driver đồ họa không cấp bộ nhớ cho game, dù máy còn" (không phải
     "hết bộ nhớ đồ họa"), nút đầu là "Tắt bộ nhớ đồ họa chia sẻ…".
  3. Gói nhật ký của game đó có `<Project>.log` và (nếu game văng) `CrashContext.runtime-xml`; dòng "Nhật ký engine đã
     chép" không còn là 0.
  4. Hồi quy: một game DX11 khác (Unity, UE4) chạy như cũ, `moi-truong.txt` của nó không có
     `VK_KHR_external_memory_fd` trong danh sách tắt.

## Phím ảo phản hồi chậm: tay cầm ảo chiếm trọn một nhân CPU (bản 0.1.73)

Báo cáo ngày 31/10/2026 (ảnh chụp một game hành động, phím ảo kiểu tay cầm FIRE/AIM/DODGE/A/B/X/Y): bấm phím ảo phản
hồi chậm; cây viết ✎ ở góc trên bên trái hay bị chạm nhầm khi chơi.

- **Đường đi của một lần bấm:** phím ảo kiểu tay cầm → `FakeInputWriter` ghi sự kiện evdev vào cuối file
  `event<N>` → winebus của Wine đọc file đó như `/dev/input/eventN`, qua `libfakeinput.so` (nạp sẵn vào Wine,
  `app/src/main/cpp/winlator/fakeinput.cpp`).
- **Vì sao (mã nguồn winebus, nhánh `proton_9.0`, `bus_udev.c`):**
  - winebus mở thiết bị ở chế độ chặn (`open(devnode, O_RDWR)`). Vòng chính gọi `poll(..., -1)`, rồi `read()` từng sự
    kiện, trong lúc giữ khoá `udev_cs`.
  - File thường thì `poll()` luôn báo "đọc được", kể cả khi đã đọc hết. Khi chưa có sự kiện mới, `read()` của
    `libfakeinput.so` cứ đọc lại (0 byte), gọi `poll()` (trả về ngay), đọc lại… không lúc nào ngủ.
  - Thử trên PC (cùng thư viện, chương trình đọc như winebus, 15 lần bấm cách nhau 200 ms): **99% một nhân CPU** khi
    không bấm gì. Bản thân độ trễ của đường này nhỏ (0,03 ms), nhưng game, FEX và DXVK mất một nhân suốt lúc chơi, máy
    nóng nhanh hơn. Trên máy yếu, việc đó đủ làm game chậm và phím phản hồi trễ.
- **Sửa (`fakeinput.cpp`):** khi đã đọc hết file, `read()` ngủ chờ trên inotify của chính file đó (`IN_MODIFY`, và
  `IN_ATTRIB`/`IN_DELETE_SELF` để biết tay cầm bị gỡ), tối đa 1 giây mỗi lần như trước. Không có inotify thì nghỉ 1 ms.
  Thử lại trên PC: **0% CPU**, độ trễ trung bình 0,17 ms (lâu nhất 0,28 ms); xoá file thì `read()` trả `ENODEV` ngay.
  Bản build NDK (aarch64, API 28) biên dịch sạch, không có cảnh báo mới.
- **Cây viết ✎:** bỏ hẳn (`AgvnEditPen`). Sửa phím ngay trên game bằng "✎ Sửa" của thanh trên cùng. HUD về lại góc
  trên bên trái.
- **Chưa rõ:** độ trễ còn lại do game: game giới hạn 24–30 FPS thì mỗi lần bấm có thể chờ tới một khung (33–42 ms) trước
  khi hiện ra. Chưa đo trên máy thật.
- **Thử máy:**
  1. Game có phím ảo kiểu tay cầm, đứng yên 1 phút không bấm: `top -H -p <pid wine>` (adb) không còn luồng nào của
     winebus ở ~100%. Nhiệt độ và FPS so với 0.1.72 trên cùng màn chơi.
  2. Bấm nhanh FIRE/DODGE liên tục, giữ AIM: game nhận đủ, không kẹt phím; rung tay cầm (nếu game có) vẫn chạy.
  3. Tay cầm thật cắm vào rồi rút ra giữa chừng: game thấy tay cầm mất, không đứng hình.
  4. Không còn ✎ ở góc; "✎ Sửa" trên thanh trên cùng vẫn sửa phím; HUD nằm ở góc trên bên trái, không bị che.

## Game tự tắt mà màn hình đen chờ mãi; game Electron chạy kiểu Wine (bản 0.1.74)

Báo cáo ngày 31/10/2026 (POCO F8 Pro, Adreno 830, Proton 9 arm64ec + FEXCore): một game Electron 44 (có
`resources/app.asar`, `version` ghi 44.x) mở bằng Windows thì đen màn hình. Trang của game nạp được khoảng 6 giây (đã ghi
localStorage), rồi mọi tiến trình của game biến mất, không hộp lỗi, không dòng lỗi nào của Wine. Chỉ còn
`agvn-winhandler.exe`, `explorer.exe /desktop=shell`, `services.exe`, `winedevice.exe`. App giữ màn hình đen, người chơi
tưởng game đang tải. RAM trống thấp nhất 5,5 GB.

- **Vì sao màn hình đen chờ mãi:** `agvn-winhandler.exe` mở game (`ShellExecuteExW`), đóng handle của nó, rồi chạy mãi
  để nhận lệnh của app. Desktop của Wine (`explorer /desktop`) chỉ tắt khi không còn chương trình nào, mà winhandler vẫn
  còn, nên Wine không kết thúc và app không biết game đã tắt. Dựng lại trên PC bằng Wine 9.0: chương trình thử tắt ở
  giây thứ 2, `wine explorer /desktop=shell,800x600 agvn-winhandler.exe quick.exe` vẫn chạy ở giây thứ 40. Từ 0.1.71 mọi
  game đều mở qua `agvn-winhandler.exe`, nên game nào tự tắt cũng vậy.
- **Sửa (`winhandler.c`, AGVN 3; `AgvnGameEnd`):**
  - winhandler giữ handle của game. Khi game tắt, và 3 giây liền không còn tiến trình nào ngoài các tiến trình của Wine
    (`explorer.exe`, `services.exe`, `winedevice.exe`, `plugplay.exe`, `svchost.exe`, `rpcss.exe`, `conhost.exe`, …),
    nó gửi mã thoát của game cho app (`RC_AGVN_GAME_ENDED`) rồi tự tắt. Wine tắt theo; app đóng màn chơi như khi game tự
    tắt, và "Tự sửa lỗi" hỏi.
  - Tiến trình con của game (launcher mở game, renderer của Chromium) vẫn được chờ.
  - Mở bằng lối tắt `.lnk` (không có handle) thì chờ 15 giây rồi mới bắt đầu đếm.
  - Màn desktop của container (`wfm.exe`) không đổi.
  - `su-kien.txt` ghi "Game và mọi tiến trình của game đã tắt, mã thoát …"; mã văng của Windows có kèm lời giải thích,
    ví dụ `0xC0000005 (lỗi truy cập bộ nhớ)`.
  - Từ 29/12/2026 mã văng đó là đủ để "Tự sửa lỗi" hiện "Game bị lỗi và tự tắt" kèm mã, cả khi nhật ký Wine tắt nên không
    có báo cáo crash (`AgvnEvidence.crashCode`). Nhiều game chơi tốt mà lần nào đóng cũng văng, nên chỉ tính khi game tự
    tắt trong phút đầu và 15 giây cuối người chơi không chạm, không bấm gì (app biết game tắt chậm khoảng 5 giây). Game
    chưa hiện gì thì chạm vào màn hình đen không tính. Không tính khi app có lúc dừng game. Game .NET, Electron, máy sắp
    hết RAM, game tắt ngay khi vừa lên hình vẫn được hỏi bằng mục riêng như trước.
  - Thử trên PC (Wine 9.0): game tắt ở giây 2 thì Wine tắt ở giây 7. Launcher mở game con chạy 10 giây rồi tự thoát
    thì Wine tắt ở giây 14. App nhận đúng mã thoát (7, 0).
- **Game Electron hay NW.js (`chromium-closed`):** tự tắt trong phút đầu thì "Tự sửa lỗi" hiện "Game tự tắt khi vừa
  mở, không hiện gì", nút đầu là "Chạy nhẹ" (`page-light`), rồi Wine mới (Proton 10). Game như vậy chạy hơn một phút
  rồi tự tắt (thoát từ menu của game) thì không bị hỏi.
- **Nhật ký Electron:** game có tệp của Chromium được đặt `ELECTRON_ENABLE_LOGGING=1` (trừ khi người chơi tự đặt), để
  Electron in log của Chromium ra đầu ra của Wine mà phiên chơi giữ lại. Chưa rõ Wine có chuyển đầu ra của một chương
  trình Windows dạng cửa sổ vào đó không; nếu không có dòng nào, cần thử `--enable-logging=file`.
- **"Chạy nhẹ" cho game Electron (`AgvnElectronMain`, `AgvnHtmlAsar`):** app đã đọc thẳng `app.asar` từ 0.1.70 (dữ
  liệu bắt đầu ở `8 + uint32@4`, đúng như báo cáo). Thêm:
  - trang mở bằng giao thức riêng của game (`win.loadURL('app://game/main.html')`, cả dạng `${…}://game/main.html`)
    được nhận là `main.html` trong gói;
  - tệp có trong `resources/patch/` (cùng đường dẫn) thắng tệp trong `app.asar`, kể cả khi trang hỏi bằng
    `fs.statSync` (cỡ và ngày của tệp đã vá) hay `fs.readdirSync` (thấy cả tệp chỉ có trong `resources/patch/`).
- **Chưa làm:**
  - Trang nạp tài nguyên bằng URL tuyệt đối `app://…` trong mã JS sẽ không tải được, vì WebView chỉ phục vụ địa chỉ
    riêng của game. Cần nhật ký "Chạy nhẹ" của game đó để biết có cần không.
  - Tự chọn "Chạy nhẹ" ngay khi thêm game Electron: theo luật của dự án, cách sửa chỉ đề nghị khi lỗi hiện ra.
  - `dang-chay.txt` liệt kê mọi chỗ engine có thể ghi log (BepInEx, MelonLoader, log DXVK…) dù tệp chưa có: đó là danh
    sách chỗ app sẽ tìm khi phiên kết thúc, vì nhiều log chỉ xuất hiện giữa phiên. Chỉ tệp có thật mới được chép.
- **Test:** `AgvnDoctorTest.anElectronGameThatClosesAsItStartsGetsItsPageInChayNhe`,
  `AgvnElectronGameTest.aPageOnTheAppsOwnProtocolWithItsPatchFolder`.
- **Thử máy:**
  1. Game Electron 44 của báo cáo, chạy Windows: khoảng 10 giây sau khi mở, màn chơi tự đóng. `su-kien.txt` có "Game và
     mọi tiến trình của game đã tắt, mã thoát …". "Tự sửa lỗi" hiện "Game tự tắt khi vừa mở…", bấm "Chạy nhẹ": trang
     của game mở, video và lưu chạy như bản dựng tay.
  2. Gói nhật ký của lần chạy Windows: có dòng log Chromium nào không (`wine-cuoi.txt`).
  3. Hồi quy: thoát một game từ menu của chính game: màn chơi đóng, về thư viện, không bị hỏi lỗi. Một game có launcher
     (launcher mở game rồi tự thoát) vẫn chơi bình thường, không bị đóng giữa chừng. Game .NET và game Unity chạy như cũ.

## Game DirectX đứng màn đen ngay sau khi dựng lại swapchain (bản 0.1.75)

Báo cáo ngày 03/11/2026 (Snapdragon 8 Elite, Adreno 830, Android 16, driver Wrapper 26.1.99, Proton 9 arm64ec, app
0.1.74). Game Unity 2022.3 (IL2CPP, x64, D3D11 qua DXVK) hiện logo Unity, rồi đen màn hình mãi, 4/4 lần. Exe và dữ liệu
gốc của bản phát hành cũng y như vậy. Game không văng, chạm không có tác dụng, tiến trình game dùng 0% CPU.

- **Nhật ký:**
  - `Player.log` ghi đủ các bước khởi động, rồi im hẳn ngay lúc game chuyển sang cảnh menu.
  - `wine-cuoi.txt`: DXVK dựng swapchain `IMMEDIATE`, rồi dựng lại với `VK_PRESENT_MODE_FIFO_KHR` (game bật vsync, đặt
    độ phân giải cho menu). Sau khối "Presenter: Actual swap chain properties" thứ hai, DXVK không ghi thêm dòng nào.
  - Một DLL chẩn đoán của người báo lỗi cho thấy luồng chính dừng hẳn sau lúc đó: không còn lượt Update nào, không có
    khung hình mới.
- **Vì sao:** bộ dọn bộ nhớ của Unity đứng (tắt nó thì game vào được menu; xem "Game đứng hẳn lúc nạp"). Giả thuyết đầu
  tiên, đã bị loại khi thử trên máy: DXVK 2.x chờ từng lần trình chiếu bằng `VK_KHR_present_wait`. Một luồng
  của nó gọi `vkWaitForPresentKHR`, và luồng chính chờ luồng đó trước khi trình chiếu khung tiếp theo. Nếu Wrapper
  không bao giờ báo xong cho swapchain vừa dựng lại, luồng chính chờ mãi với 0% CPU. `WRAPPER_DISABLE_PRESENT_WAIT=1`
  giấu tiện ích này khỏi DXVK, nên DXVK không chờ kiểu đó nữa. DXVK 1.10.3 không dùng tiện ích này.
- **Vì sao app chưa đề nghị gì:**
  - Thanh báo màn hình đen (`AgvnBlackScreen`) coi một game đã hiện hình rồi mới đen là đang chuyển cảnh, nên im lặng.
  - Điều kiện `froze` của "Tự sửa lỗi" chỉ có cách sửa cho game Electron/NW.js và game Chạy nhẹ.
- **Sửa:**
  - **`AgvnSwapchainStuck` (điều kiện `swapchain-last`):** DXVK dựng swapchain từ hai lần trở lên, và sau khối thuộc
    tính của lần cuối không ghi gì nữa. Chỉ dòng của chính DXVK được tính ("info:  ", "warn:  ", "err:   "). Dòng của
    Wine và ghi chú của app thì không.
  - **"Game đứng hình ngay sau khi đổi chế độ hình" (`swapchain-frozen`):** khi game đứng hình (`froze`) và có dấu hiệu
    trên. Mục này đứng sau "Game bị khoá chết" (`deadlock`), vì một khoá app đã thấy là nguyên nhân rõ hơn.
    - Thứ tự cách sửa: từ 29/12/2026 "Mở lại game" và "Không cho game dọn bộ nhớ lúc chơi" trước tiên, rồi "Tắt Present
      Wait", "Đồng bộ khung hình" (bật cả hai), "Chạy nhẹ" nếu game có, giả lập ổn định, DXVK khác, driver khác, gửi nhật ký.
  - **"Tắt Present Wait" (`present-wait-off`, `AgvnPresentSync.noWaitOfferable`):**
    - Chỉ bật `disablePresentWait` cho riêng game đó. Khác "Đồng bộ khung hình", nó không bắt mỗi lần trình chiếu phải
      chờ.
    - Chỉ có cho game dùng DXVK 2.x mà chưa tắt Present Wait.
    - Người chơi cũng có nó khi tự báo "Game đứng hình, treo" (sau các cách đã có) và "Màn hình đen dù game vẫn chạy"
      (trước "Đồng bộ khung hình").
- **Chưa làm:** ép `dxgi.syncInterval = 0` qua `dxvk.conf`. Tham số chạy của game (`-screen-fullscreen 0
  -screen-width 1280 -screen-height 720`) đã đặt được trong cài đặt game, mục "Tham số chạy".
- **Test:** `AgvnSwapchainStuckTest` (đoạn cuối `wine-cuoi.txt` của báo cáo) và `AgvnDoctorTest`.
- **Thử máy:**
  1. Game của báo cáo: đen sau logo, thoát game. "Tự sửa lỗi" hiện "Game đứng hình ngay sau khi đổi chế độ hình", nút
     đầu là "Mở lại game", kế đó "Không cho game dọn bộ nhớ lúc chơi".
  2. Bấm nút thứ hai: game qua logo vào được menu, chạm ăn. `wine-cuoi.txt` vẫn có khối swapchain `FIFO`, và `Player.log`
     ghi tiếp sau đó.
  3. Nếu vẫn đen: thử "Đồng bộ khung hình", rồi gửi nhật ký.
  4. Hồi quy: vài game Unity D3D11 đã chạy được vẫn như cũ. Không game nào khác bị đổi cài đặt.

## Game Ren'Py kẹt ở Windows vì thêm lúc thư mục còn thiếu file (bản 0.1.75)

Báo cáo ngày 03/11/2026 (POCO F8 Pro, Snapdragon 8 Elite, Adreno 830, app 0.1.74, Proton 9 arm64ec). Game Ren'Py 8.5
bản PC.

- **Cách chạy chỉ chọn một lần, lúc thêm game.**
  - Thư mục chép thiếu `lib/` (chỉ có `.exe`, `.py`, `game/`) nên lúc thêm không đủ điều kiện Chạy nhẹ: game nhận
    cách chạy Wine (`agvnRunner` trống).
  - Sau khi chép đủ `lib/` và `renpy/`, game vẫn chạy bằng Wine: nạp kịch bản 92 giây thay vì 1,5 giây, khoảng 2 phút
    màn đen thay vì 4,3 giây, RSS 1,5 GB.
  - Người báo lỗi chỉ biết cách xoá rồi thêm lại. Nút "Cập nhật" ở màn Thêm game có chọn lại, nhưng khó biết tới.
- **Sửa (`AgvnLightRecheck`):** mỗi lần mở (`AgvnHtmlGame.redirect`, mọi đường mở đều qua đây, kể cả lối tắt ngoài
  màn hình chính), game không có cách chạy riêng (`agvnRunner` trống) nhận cách chạy mà lúc thêm game nay sẽ cho.
  - Ren'Py 8 đủ điều kiện (`useRenpy`) → Chạy nhẹ; RPG Maker XP/VX/VX Ace đủ điều kiện (`useRgss`) → mkxp-z. Lối tắt
    được lưu lại.
  - RPG Maker 2000/2003 thêm trước bản 0.1.118 thì cố ý không chuyển: game đang chạy tốt không bị đổi gì. Khi nó chậm,
    đen màn, treo, văng hay không mở được thì "Tự sửa lỗi" mời Chạy nhẹ (`easyrpg-light`).
  - Godot vốn đã tự quyết lúc mở (`AgvnGodotLight`), NW.js cũng vậy (`AgvnNwjsLight`).
  - Giữ nguyên: game người chơi đã chọn "Chạy bằng Windows" (`agvnRunner=wine`), và game có hồ sơ ghi `runner: wine`.
    Bấm dòng Windows trong "Cách chạy" của game chưa có cách chạy riêng cũng là chọn (từ 29/12/2026). Trước đó app coi
    như không đổi gì, không lưu, và lần mở sau vẫn chuyển game đi.
  - **Thay đổi so với bản 0.1.6:** game Ren'Py 8 thêm trước bản 0.1.6 (lúc chưa có Chạy nhẹ) cũng tự chuyển ở lần mở
    sau. Trước đây chúng giữ Windows cho tới khi người chơi bấm "Cập nhật". Muốn quay lại thì dùng "Chạy bằng Windows"
    trong menu của game.
- **Ren'Py 8 chép thiếu `lib/` và `renpy/` (`AgvnRenpyGame.pythonOf`):**
  - Không có hai thư mục đó thì app đọc `game/script_version.txt`, file bản build của Ren'Py ghi phiên bản đã dựng
    game, ví dụ `(8, 3, 7)`. Số 8 trở lên là Python 3; 6, 7 là Python 2.
  - Chạy nhẹ mang Ren'Py 8.5.3 riêng, nên game Ren'Py 8 chỉ có `game/` vẫn chạy được.
- **Báo trước khi mở bằng Wine (`AgvnGameFilesCheck`, `AgvnRenpyGame.hasWindowsPython`):**
  - Game Ren'Py sắp chạy bằng Wine mà `lib/` không có thư mục Python cho Windows (`lib/py3-windows-*`,
    `lib/py2-windows-*`, `lib/windows-*`).
  - Khi đó `<Game>.exe` không có Python để chạy: tiến trình bận khoảng 40% một nhân, không vẽ khung nào, và màn hình
    đen tới khi người chơi tự thoát.
  - App hiện hộp "Game Ren'Py thiếu thư mục lib/" với hai nút "Đóng" và "Vẫn mở".
- **Nhật ký phiên (`AgvnSessionTrack.endText`, `wineEndText`):**
  - `tom-tat.txt` ghi ai kết thúc game và sau bao lâu: "Người chơi thoát sau 153 giây; game chưa hiện hình (chưa vẽ
    khung nào)…", "Người chơi thoát sau N giây; game không vẽ khung nào trong M giây cuối", "Game tự đóng sau N giây…".
  - Trước đây mọi lần thoát của một game đã có khung đều ghi "Game kết thúc bình thường (thoát từ menu hoặc game tự
    đóng)".
  - `su-kien.txt`: "Wine kết thúc, mã thoát 137 (app tắt game vì người chơi thoát)", hoặc "(bị tắt từ bên ngoài: Android
    hoặc app)" khi người chơi không thoát.
- **log.txt của Ren'Py Chạy nhẹ ghi mỗi dòng hai lần (`main.py`, `log_once`):**
  - Từ "Early init took" tới "Interface start took", mỗi dòng có hai lần, ở mọi game Ren'Py.
  - Ren'Py 8.5.3 trên Android (`renpy/main.py`, `log_clock`) ghi dòng vào log.txt, rồi `print` nó cho logcat. Stdout
    của Ren'Py cũng được chép vào log.txt (`StdoutRedirector`), nên dòng đó vào log.txt lần thứ hai.
  - Sửa: khi `renpy.main` được nạp, app thay `log_clock` bằng bản giống hệt, chỉ khác là ghi cho logcat thẳng vào stdout
    gốc (`renpy.log.real_stdout`) thay vì `print`.
  - Tên `renpy.main.log_clock` được thêm vào danh sách Ren'Py không sao lưu (`name_blacklist`), như móc Live2D.
  - Không đặt `RENPY_NO_REDIRECT_STDIO`, vì như vậy log.txt mất cả lỗi và dòng in của game.
- **Chưa làm:** mục "Cách chạy" trong cài đặt game và nút "Nhận diện lại game". Việc chọn lại tự động lúc mở và nút
  "Cập nhật" có sẵn đã thay cho hai mục này.
- **Test:**
  - `AgvnRenpyGameTest` (`script_version.txt`, Python cho Windows, chọn lại cách chạy) và `AgvnSessionEndTest`.
  - `tools/agvn/tests/test_renpy_main.py`: gói `renpy` giả có `log_clock` của 8.5.3 và stdout chép vào log. Không có
    móc thì dòng có hai lần; có móc thì một lần, và vẫn ra logcat.
- **Thử máy:**
  1. Game Ren'Py 8 đã thêm lúc thiếu `lib/`, nay đã chép đủ: mở từ thư viện → vào Chạy nhẹ ngay. Nhật ký có dòng
     "its folder now suits Chạy nhẹ".
  2. Game Ren'Py 8 chỉ có `game/` (có `script_version.txt`) và `.exe`: thêm vào → Chạy nhẹ, game chạy được.
  3. Game Ren'Py 7 thiếu `lib/`: mở → hộp báo thiếu `lib/`.
  4. Game Ren'Py đã chọn "Chạy bằng Windows": vẫn chạy bằng Windows.
  5. Một game Ren'Py Chạy nhẹ: log.txt mỗi dòng "… took … ms" chỉ có một lần. Game vẫn vào được menu, lưu và tải được
     (bản sao lưu module của Ren'Py không hỏng như bản 0.1.56).

## Game web không có .exe không thêm được, và tên game có dấu hai chấm (bản 0.1.76)

Báo cáo ngày 03/11/2026 (POCO F8 Pro, app 0.1.74).

- **Game web không kèm `.exe`:**
  - Game web (Cocos Creator 3, PixiJS, Phaser, VN tự viết) đã bỏ bộ chạy Electron/NW.js để chơi trên điện thoại.
    Thư mục có `index.html` và `package.json` (`"main": "index.html"`, có khối `"window"`), không có `.exe`, không có
    dấu hiệu của RPG Maker, Tyrano hay Ren'Py.
  - "Thêm game" báo "Không tìm thấy file .exe để chạy", dù hồ sơ ghi `"runner": "html"`.
  - **Vì sao:** engine là `UNKNOWN`. `AgvnLightGame.canRun`, chỗ cho game Chạy nhẹ không cần `.exe`, chỉ có RPG Maker
    MV/MZ, Tyrano, Ren'Py và RGSS. Trong khi đó `AgvnHtmlGame.indexFor` đã tìm được trang của game NW.js
    (`AgvnNwjsGame.index`), và game có `.exe` của NW.js vẫn chạy được bằng Chạy nhẹ.
  - **Sửa:** `canRun` nhận cả `UNKNOWN` khi `AgvnNwjsGame.index` tìm ra trang: `package.json` có `"window"` (hoặc file
    của NW.js), `"main"` là một trang cạnh nó, và game không cần Node (`node-main`, `bg-script`, `node_modules`,
    `.node`).
    - Game được thêm với exe giữ chỗ `Game.exe`, không bao giờ chạy, và không có "Chạy bằng Windows".
    - "Thêm game" tìm thấy thư mục này dù không có hồ sơ (`AgvnGameScanner.isGameDir`).
    - Danh sách ghi loại "HTML" (`AgvnImportEntry.engineLabel`).
  - Thư mục chỉ có `index.html` (không có `package.json`): quét tự động vẫn không coi là game, vì có thể chỉ là một trang
    hướng dẫn. Từ 29/12/2026, người chơi tự chạm vào tệp trong "Chọn thư mục khác" thì thêm được: trang `.html` (truyện
    Twine tên gì cũng được), gói Godot `.pck`, `.xp3` của KiriKiri không kèm `.exe` (`AgvnFileGame`). Mục trong thư viện
    mở đúng tệp đó và chỉ có "Chạy nhẹ"; tệp bị khoá hay loại app chưa đọc được thì app nói rõ và không thêm. Thư mục có
    game thì chạm vào `index.html`, `.pck`, `.xp3` vẫn là game của thư mục đó, trừ thư mục chung như Download.
  - Người báo lỗi đang vá tạm phía game bằng một file `Game.exe` giữ chỗ cộng `"exe": "Game.exe"`. Cách đó vẫn chạy,
    nhưng từ bản này không cần nữa.
- **Tên game có ký tự không đặt được trong tên file:**
  - `"name": "Tên game: Phụ đề"` làm hồ sơ bị từ chối với câu "trống, quá dài hoặc có ký tự không hợp lệ".
  - Tên dùng làm tên file lối tắt, nên `\ / : * ? " < > |` không được có.
  - **Sửa:** app tự làm sạch tên (`AgvnProfile.cleanName`). Dấu `:` thành " - ", ký tự khác thành dấu cách:
    "Tên game: Phụ đề" thành "Tên game - Phụ đề", "Re:Zero" thành "Re - Zero".
  - Tên không có ký tự nào như vậy thì giữ nguyên (chỉ bỏ dấu cách đầu cuối), nên lối tắt của game đã thêm vẫn giữ tên
    file khi bấm "Cập nhật".
  - Lỗi còn lại nói rõ: "Tên game (name) trống." và "Tên game (name) dài N ký tự, tối đa 80: …".
- **Bộ công cụ PC (`tools/agvn/agvn_profile_lib.py`):** `validate` làm giống app.
  - Có quy tắc game Chạy nhẹ không cần `.exe` (`light_can_run`, `nwjs_page`, `rgss_version`, `placeholder_exe`). Trước
    đây bản Python báo thiếu `.exe` cho mọi game như vậy, kể cả RPG Maker MV và RGSS.
  - Cũng làm sạch tên như app (`clean_name`).
- **Test:**
  - `AgvnLightGameTest` (game web không `.exe`; game cần Node vẫn không thêm được) và `AgvnProfileTest` (làm sạch tên).
  - `test_toolkit.py`: game web, MV, VX Ace, Ren'Py 8 không `.exe` đều nhận `Game.exe`; game cần Node, trang lẻ và
    Ren'Py 7 không `.exe` bị từ chối.
- **Thử máy:**
  1. Thư mục game web như báo cáo, bỏ `Game.exe` giữ chỗ và khoá `"exe"` trong hồ sơ: "Thêm game" ghi "HTML", thêm
     được, mở bằng Chạy nhẹ.
  2. Hồ sơ có `"name": "Tên game: Phụ đề"`: thêm được, thư viện hiện "Tên game - Phụ đề".
  3. Hồi quy: một game RPG Maker MV có `.exe`, và một game Windows thường, thêm và "Cập nhật" như cũ.

## Game HTML lấy ảnh ở máy chủ của hãng, và trang co giãn bị lệch (bản 0.1.76)

Báo cáo ngày 03/11/2026 (POCO F8 Pro, 2510×1156). Game HTML thuần: `index.html`, `package.json` kiểu NW.js, các file
`.js` và khoảng 60.000 ảnh, không có `.exe`. Việc thêm game không có `.exe` là mục ngay trên.

- **Ảnh không hiện dù có đủ trong thư mục game:**
  - Game báo "đã tìm thấy danh mục ảnh nhưng không thấy hình". logcat không có dòng `HTML game file missing` nào cho ảnh.
  - **Vì sao:** nhiều game web phân nhánh theo `location.protocol`. Là `file:` thì đọc ảnh cạnh trang; là `http(s):`
    thì coi là bản web và ghép ảnh vào địa chỉ máy chủ của hãng. App phục vụ trang ở `https://<mã>.agvn.game/`, nên game
    đi nhánh web. Mọi yêu cầu ra host khác bị app chặn (không gì ra mạng), nên ảnh lỗi mà không có dòng log nào.
  - **Sửa (`AgvnHtmlOutside`):** yêu cầu tới host khác mà đường dẫn trỏ tới một file có trong thư mục game thì nhận file
    đó.
    - Thử nguyên đường dẫn trước, rồi bỏ dần các thư mục đầu (`/cdn/v2/images/a.png` → `images/a.png`), nhưng luôn giữ
      ít nhất thư mục và tên file.
    - Không có file như vậy thì vẫn chặn như trước.
  - **Nhật ký:** mỗi host ghi logcat một lần: `HTML game request to <host> served from the game folder: …`, hoặc
    `HTML game external request blocked: <url>`. Yêu cầu bị chặn còn được ghi vào danh sách file game thiếu của phiên.
  - Không thêm khoá hồ sơ hay công tắc ("localHosts", "Ưu tiên tệp trong máy"): app vốn không cho ra mạng, nên file
    trong máy luôn được ưu tiên.
  - Lỗi `Failed to register a ServiceWorker` vẫn còn trong console. Nó vô hại: trang chạy không cần service worker.
- **Trang co giãn bị lệch sang phải và tràn mép:**
  - Trang có `<meta name="viewport" content="width=device-width, initial-scale=0.8, …">`. Tiêu đề nằm ở x≈1570 thay
    vì 1255, dòng dài bị cắt ở mép phải.
  - **Vì sao:** WebView của Android, khi tắt `useWideViewPort` (mặc định), xử lý trang có `initial-scale` nhỏ hơn 1
    theo một quirk của Chromium (`PageScaleConstraintsSet::AdjustForAndroidWebViewQuirks`):
    - bề rộng bố cục bằng bề rộng màn hình chia cho tỉ lệ đó, ở đây 1,25 lần;
    - nhưng tỉ lệ hiện lại đặt về 1.
    - Trang rộng 1,25 lần màn hình mà không thu nhỏ, nên tâm nằm ở 0,625 × 2510 ≈ 1569. Đúng như số đo.
  - App không ép cỡ cửa sổ theo `package.json` như người báo nghi.
  - **Sửa (`AgvnHtmlViewport`):** trang đầu có `initial-scale` nhỏ hơn 1 thì WebView bật `useWideViewPort`, cách Chrome
    hiển thị trang: bố cục rộng 1,25 lần và thu nhỏ còn 0,8, vừa màn hình.
  - Trang không đặt tỉ lệ, hoặc đặt bằng 1 (Tyrano), không đổi gì.
  - **Trang RPG Maker MV/MZ (29/12/2026):**
    - Trang gốc của engine chỉ ghi `content="user-scalable=no"`, không nói bề rộng. WebView giữ khung trang rộng 980
      trong khi màn POCO F8 Pro chỉ hiện 837 (đo 11/12/2026). Hình game vẫn đúng chỗ, nhưng thứ plugin neo vào mép
      phải (nút CHEAT, thanh Tua) nằm ngoài màn. Trên PC trang rộng đúng bằng cửa sổ.
    - App thêm `width=device-width` vào trang lúc gửi cho WebView (`AgvnHtmlViewport.screenWide`), đúng dòng vẫn vá
      vào từng game. Tệp game trên máy không đổi.
    - Trang tự ghi `width` hoặc `initial-scale` thì giữ nguyên.
  - Cột nút của bộ phím `vn` vẫn nằm đè lên trang như mọi game. Chọn bộ phím khác hoặc ẩn phím bằng 👁.
- **Soi trang trên máy:** WebView của Chạy nhẹ đã cho gỡ lỗi qua USB (chrome://inspect) khi bật "Bật debug Wine" hoặc
  nhật ký Winlator trong Cài đặt. Không cần công tắc mới.
- **Test:** `AgvnHtmlOutsideTest`: đường dẫn ngoài thành file trong game; đọc `initial-scale` của trang React,
  RPG Maker MV và Tyrano; bề rộng thêm vào trang RPG Maker.
- **Thử máy:**
  1. Game của báo cáo, tắt mạng: ảnh hiện. logcat có `served from the game folder`.
  2. Cùng game: tiêu đề nằm giữa màn hình, chữ không tràn mép phải.
  3. Hồi quy: một game RPG Maker MZ và một game Tyrano "Chạy nhẹ" vẫn hiện đúng khung như cũ.
  4. Một game MV và một game MZ có nút CHEAT mà `index.html` còn nguyên dòng gốc của engine, tắt rồi bật "Toàn màn
     hình cho mọi game": nút CHEAT hiện đủ ở mép phải và bấm được, hình game đúng chỗ như cũ.

## Game RPG Maker VX Ace văng lúc nạp script vì Win32API (bản 0.1.77)

Báo cáo ngày 04/11/2026 (bản 0.1.76, "Chạy nhẹ" RGSS). Game VX Ace nạp script rời trong `Data/Scripts/**` bằng `eval`
(màn "INIT SCRIPT LIST"). Bản PC chạy bình thường. Game dừng trước màn tiêu đề, với ba hộp lỗi nối nhau.

- **`NaN` ở `to_i` / `ratio=` / `windowed_mode` / `load_fullscreen_settings`:**
  - Script toàn màn hình kiểu Fullscreen++ đo màn hình và cửa sổ qua Win32API rồi chia để ra tỉ lệ phóng.
  - **Vì sao:** `win32_wrap.rb` của mkxp-z không có `GetSystemMetrics`, `GetWindowRect`, `GetMonitorInfo`. Gọi các
    hàm đó thì nhận 0. `GetClientRect` chỉ trả lời cửa sổ số 42, mà `FindWindow` (không có `A`) lại trả 0. `0.0 / 0` ra
    `NaN`, và `NaN.to_i` ném `FloatDomainError`.
  - **Sửa (`agvn_win32_screen.rb`):** trả lời như một PC có màn hình là màn điện thoại:
    - `GetSystemMetrics` 0/1, 16/17 (và cỡ cửa sổ phóng to, cả vùng màn hình) cho cỡ màn điện thoại
      (`Graphics.display_width/height`), xoay theo chiều của game. Viền và thanh tiêu đề (4, 5, 6, 7, 8, 32, 33, 92)
      cho 0. `GetDeviceCaps`, `SystemParametersInfo` (vùng làm việc) và `GetMonitorInfo` cũng cho màn điện thoại.
      `GetMonitorInfo` giữ `cbSize` game đặt.
    - `GetClientRect` và `GetWindowRect` của mọi cửa sổ ghi `0, 0, <rộng>, <cao>` của game. Riêng cửa sổ desktop
      (`GetDesktopWindow`) ghi cỡ màn hình.
    - `FindWindow`, `FindWindowA`, `FindWindowEx` tìm theo lớp `RGSS Player`, hoặc theo đúng tên cửa sổ của game, thì ra
      cửa sổ game. Tên chương trình khác (ví dụ game dò Cheat Engine) vẫn ra 0, như trên PC không mở chương trình đó.
    - `MoveWindow`, `SetWindowPos`, `ShowWindow`, `UpdateWindow`, `SetWindowLong`, `SetWindowText`,
      `AdjustWindowRect`… trả 1 và không làm gì: mkxp-z tự phủ kín màn điện thoại.
    - Không dùng cỡ của game làm cỡ màn hình: game 640×480 thì Fullscreen++ coi là chế độ toàn màn hình cũ của VX và gửi
      Alt+Enter, làm mkxp-z thoát toàn màn hình.
  - **Cùng lúc (`agvn_win32_ini.rb`):** `GetPrivateProfileString` và `GetPrivateProfileInt` đọc `.ini` như Windows: giá
    trị của khoá, hoặc giá trị mặc định script đưa khi thiếu file, mục hay khoá. Trước đây chúng trả 0 và để trống bộ
    đệm, nên script nhận chuỗi rỗng chỗ PC nhận giá trị mặc định (Fullscreen++ đọc tỉ lệ cửa sổ thành 0 thay vì 1).
    - Tên file không có thư mục (`Game.ini` thay vì `./Game.ini`) thì như Windows: tìm trong thư mục Windows, nên ra giá
      trị mặc định.
    - Ghi khoá (`WritePrivateProfileString`) vẫn không làm: file của game giữ nguyên.
- **`wrong constant name System/KGL2.klib` ở `win32_wrap.rb:365`:**
  - Script ánh sáng (kiểu KHAS) gọi `Win32API.new("System/KGL2.klib", …)`, một DLL riêng đi kèm game, tên có thư mục
    và đuôi lạ.
  - **Vì sao:** `win32_wrap.rb` dùng tên DLL làm tên hằng Ruby (`const_defined?`). Nó chỉ bỏ đuôi `.dll` viết thường,
    nên `USER32.DLL` cũng hỏng.
  - **Sửa (`agvn_win32.rb`, nạp ngay sau `win32_wrap.rb`, không sửa file của mkxp-z):**
    - Tên DLL được chuẩn hoá: bỏ thư mục, bỏ mọi đuôi, ký tự lạ thành `_`, viết hoa chữ đầu, thêm `Dll_` nếu không bắt
      đầu bằng chữ. Tra không phân biệt hoa thường, nên `user32`, `User32`, `user32.dll`, `USER32.DLL` là một.
    - Tên hàm cũng thế, và như Windows: `FindWindow` tìm cả `FindWindowA`, `GetMonitorInfoA`/`W` ra `GetMonitorInfo`.
    - Tra không bao giờ ném lỗi. Hàm không có bản giả trả 0 như trước. Lần đầu mỗi hàm được gọi, `tim-tep.txt` (có
      trong "Gửi nhật ký") thêm một dòng `Win32API giả: <dll>!<hàm>`, tối đa 40 dòng. Script ánh sáng khi đó không vẽ
      được bóng sáng, game vẫn chơi được.
    - Từ 29/12/2026, hàm mà script khai là trả về chuỗi (kiểu `P`) thì trả chuỗi rỗng thay cho 0. Script âm thanh ghép
      số 0 của `RGSSGetPathWithRTP` với tên tệp thì game dừng (`String can't be coerced`).
    - Bản giả nào lỗi (ví dụ bộ đệm game đưa quá ngắn) cũng trả 0, và ghi lỗi trên cùng dòng đó.
    - `Call` (tên khác của `call`) cũng đi qua bản giả. Trước đây nó gọi thẳng hàm gốc của mkxp-z, vốn không có hàm nào
      trên điện thoại.
    - Hàm mkxp-z không nạp được thì nhớ lại, không thử nạp lại mỗi lần game tạo `Win32API` (script phím tạo mỗi khung).
- **`Script '(eval)' line 159: SystemStackError occurred. stack level too deep`:**
  - Hiện sau khi bấm OK ở hai lỗi trên.
  - **Vì sao:** báo cáo đoán app chạy lại danh sách script trong cùng máy Ruby. Mã mkxp-z (commit `095b9cc3`) cho thấy
    không phải vậy:
    - lỗi không ai bắt thì mkxp-z hiện hộp lỗi, dừng Ruby, rồi app hỏi người chơi và đóng hẳn tiến trình `:rgss`;
    - mkxp-z chỉ chạy lại script khi bấm F12, như RGSS trên PC.
    - Hai hộp đầu không theo mẫu `Script '…' line …` của mkxp-z. Chúng là của trình nạp script của game: nó bắt lỗi,
      hiện hộp rồi nạp tiếp.
  - **Không phải `alias` chạy hai lần (nhật ký Lona RPG B.0.10.8.12, Xiaomi 25062RN2DA, 04/11/2026, chạy bằng bản
    0.1.65):** `loi-game.txt` có đủ backtrace. Bộ đọc JSON của game (nạp bằng `eval`, nên tên là `(eval)`) gọi
    `parse` → `parse_array` → `parse`… 4.216 tầng (8.432 khung), rồi hết 1 MB stack của Ruby ở `next_token`:
    ```
    (eval):159:in `next_token': stack level too deep (SystemStackError)
    	from (eval):210:in `parse'
    	from (eval):399:in `parse_array'
    	from (eval):221:in `parse'
    	… (4.216 lần cặp parse_array / parse)
    	from (eval):73:in `decode'
    	from Data/Scripts/Frames/RVscript/5000_LonaBitmapChanger.rb:364:in `block in load_setting_file'
    	from Data/Scripts/Frames/RVscript/5000_LonaBitmapChanger.rb:313:in `read_file'
    	from Data/Scripts/Frames/RVscript/5000_LonaBitmapChanger.rb:287:in `load_settings'
    	from Data/Scripts/Frames/RVscript/5000_LonaBitmapChanger.rb:845:in `run'
    	from Data/Scripts/Frames/Starter/Main.rb:8:in `rgss_main'
    ```
    - Ba lần mở (16:08, 16:13, 17:25) dừng y hệt nhau. Một file cài đặt khó mà lồng 4.216 tầng mảng. Theo mặc định,
      stack của Ruby 3.1 (mkxp-z) và Ruby 1.9.2 (RGSS3 trên PC) chứa cùng số từ máy (128 nghìn), khung của 1.9.2
      không nhỏ hơn. Vậy nhiều khả năng trên PC bộ đọc không đệ quy sâu như vậy, và có thứ chạy khác trên mkxp-z
      (cách đọc file, mã hoá chuỗi, một hàm Ruby đổi nghĩa từ 1.9 lên 3.1, hay một hàm Win32API trả 0). Có lẽ bộ đọc
      cứ thấy lại `[` mà không đi tiếp.
    - JoiPlay (cũng dựa trên mkxp-z) gặp đúng lỗi này với LonaRPG. JoiPlay sửa bằng bản vá riêng cho game, tải về lúc
      mở game (`3_LonaBitmapChanger_hugememmonkeyfix.rb`, "đường vẽ ảnh riêng cho JoiPlay").
    - Đã sửa ở bản 0.1.78: xem mục ngay dưới, "Lona RPG trên Chạy nhẹ".
  - **Hộp lỗi của app:** backtrace dài hơn 20 khung chỉ hiện 10 khung đầu, dòng `… bỏ bớt N dòng ở giữa …` và 10 khung
    cuối. Khung cuối cho biết script nào bắt đầu vòng lặp. Hộp hiện tới 2.400 ký tự (trước 600). `loi-game.txt` trong
    nhật ký vẫn giữ nguyên lỗi.
- **Test:** `ruby scripts/agvn/mkxp-z/test-agvn-win32.rb` (PC, Ruby 3.1 trở lên). Chỉ nạp `win32_wrap.rb` thì ra đúng
  `NaN` và `wrong constant name System/KGL2.klib` như báo cáo. Nạp thêm ba script của AGVN thì không văng, tỉ lệ ra 2.
  `AgvnRgssFailureTest`: cắt backtrace 9.000 khung còn đầu và cuối.
- **Thử máy:**
  1. Game của báo cáo (có Fullscreen++ và `System/KGL2.klib`) vào được màn tiêu đề, không `NaN`, không
     `stack level too deep`. "Gửi nhật ký": `tim-tep.txt` có dòng `Win32API giả: System/KGL2.klib!…`.
  2. Một game cố tình ném lỗi lúc chạy: bấm OK thì app hỏi và đóng game, không có hộp lỗi thứ hai.
  3. Hồi quy: một game VX Ace và một game XP không dùng Win32API chạy như cũ. Một game có script chuột
     (`GetCursorPos`, `GetAsyncKeyState`) vẫn nhận chuột và phím.

## Lona RPG trên Chạy nhẹ: file văn bản, DLL dự phòng và bàn phím của script (bản 0.1.78)

Nhật ký và `Data/Scripts` của Lona RPG B.0.10.8.12 (Xiaomi 25062RN2DA, Adreno 610, 04/11/2026). Mục trên kể lỗi
`stack level too deep`. Có mã của game thì thấy ba chỗ mkxp-z chạy khác RGSS3 trên Windows. App sửa cả ba, không sửa
script nào của game.

- **Đọc file văn bản (`agvn_text_files.rb`):**
  - **Vì sao:** `LonaBitmapChanger.read_file` mở file cài đặt bằng `File.open(tên, 'r')`. Ruby trên Windows đọc chế độ
    văn bản thì đổi `\r\n` thành `\n`, trên điện thoại thì không. 326/338 script của game xuống dòng kiểu Windows, và
    file JSON cũng vậy.
  - Bộ đọc JSON của game (`Data/Scripts/101_jsonEnDecoder.rb`, của game_guy) chỉ bỏ qua dấu cách, `\n` và `\t`. Gặp
    `\r` thì `next_token` trả `TOKEN_NONE` mà không đi tiếp, `parse_array` lùi một ký tự rồi gọi `parse`, nên đọc lại
    đúng dấu `[`. Thế là đệ quy mãi.
  - Ruby 3.1 trên PC tái hiện y hệt: 8.455 khung, nhật ký có 8.461 dòng.
  - **Sửa:** đọc chỉ để đọc, chế độ văn bản (`'r'`, mặc định, không có `b`), thì thành `'rt'`: chế độ văn bản của chính
    Ruby, đổi `\r\n` thành `\n`. Áp cho `File.open`, `File.new`, `open`, `File.read`, `File.readlines`, `File.foreach`.
    - Giữ nguyên: ghi file, đọc và ghi (`'r+'`), file nhị phân (`'rb'`, `File.binread`), chế độ ghi bằng số, và lời
      gọi tự đặt `binmode`, `textmode` hay cách xuống dòng.
    - `\r` lẻ (không đi với `\n`) cũng thành `\n`. Windows giữ nó, nhưng file văn bản hầu như không có.
  - Script nạp bằng `'rb'` (như trình nạp của Lona) và `load_data` không đổi gì.
- **DLL của game có đường dự phòng (`agvn_win32_rescue.rb`):**
  - **Vì sao:** `BitmapChangerOptimization.load_library` thử `Data/PaletteChanger/BitmapChanger_Optimization.dll`
    trong `begin … rescue`. Không nạp được thì nó đổi màu bằng Ruby. Lớp giả của bản 0.1.77 không bao giờ báo lỗi, nên
    game sẽ tưởng DLL chạy được, và không đổi màu nào.
  - Ngược lại, KHAS (`450_KHAS_LightGraphicLib.rb`) xin `System/KGL2.klib` ngoài mọi `rescue`: với nó, báo lỗi thì văng.
  - **Sửa:** DLL của game (file có trong thư mục game, không phải DLL của RGSS) mà máy không nạp được sẽ báo lỗi
    `RuntimeError "LoadLibrary: <dll>"`, như Windows khi DLL không nạp được. Chỉ báo khi dòng gọi `Win32API.new` nằm
    trong một `rescue` bắt được lỗi đó (`rescue`, `rescue => e`, `rescue StandardError`, `RuntimeError`, `Exception`,
    hay `… rescue …` cuối dòng).
    - Chỗ khác vẫn nhận lớp giả trả 0. DLL của Windows (`user32`, `XINPUT1_3`…) luôn nhận lớp giả.
    - App biết có `rescue` hay không bằng cách biên dịch (không chạy) mã của chính script đó, mỗi script một lần, rồi
      đọc bảng `rescue` của nó. Mã lấy từ file trong thư mục game, hoặc từ `$RGSS_SCRIPTS` với script trong
      `Scripts.rvdata2` (`012:Tên`).
  - `tim-tep.txt` ghi `Win32API giả: <dll>!<hàm> (không nạp được, script dùng cách dự phòng của nó)`.
  - Trong Lona, `4000_Mouse_Support.rb` cũng thử `System/LonaMouseWheel.dll` trong `rescue`. Giờ nó nhận `nil` như
    trên PC thiếu DLL đó, không còn nhận DLL giả.
- **Bàn phím của script (`agvn_dl.rb`, `agvn_win32_input.rb`):**
  - **Vì sao:** `1000_Hime_AllKey.rb` (bàn phím đầy đủ của Cidiomar R. Dias Junior) đọc mọi phím bằng
    `GetKeyboardState(DL::CPtr.new(DL.malloc(256), 256).to_i)`. `DL` là thư viện của Ruby 1.9 mà RGSS3 có, Ruby 3.1
    của mkxp-z thì không (bỏ từ Ruby 2.2).
    - Script dừng ở dòng 269 (`uninitialized constant Input::DL`, trình nạp của game hiện hộp lỗi rồi nạp tiếp), trước
      khi kịp đặt `Input.update` và `press?` của nó.
    - Các phím riêng của Lona (`:MZ_LINK`, `:MX_LINK`, `:S1`…`:S9`, `:MRB`, `:MLB`) vì thế không chạy. `Input::C`,
      `Input::B`… đã thành mảng mã phím, mà `Input` của mkxp-z không nhận mảng.
  - **Sửa `DL`:** `DL.malloc`, `DL.free`, `DL::CPtr` (`to_i`, `[]`, `[]=`, `to_s`, `to_str`, `size`, `null?`), đủ để
    script đưa Win32API một bộ đệm theo địa chỉ.
    - Bộ nhớ là một chuỗi Ruby. Địa chỉ là một con số chỉ các hàm giả của Win32API biết: `agvn_win32.rb` đổi nó lại
      thành chuỗi trước khi gọi hàm giả.
    - Một byte đọc ra kiểu `char` của C (-128 tới 127), như `DL` cũ.
    - `DL.dlopen` báo `DL::DLError`, vì không thư viện C nào mở được trên điện thoại.
  - **Sửa đọc phím:** các hàm giả đọc phím và chuột (`GetKeyboardState`, `GetAsyncKeyState`, `GetKeyState`,
    `GetCursorPos`) lấy trạng thái từ `Input.update` của mkxp-z. Script thay `Input.update` thì hàm đó không còn chạy,
    nên phím đứng yên.
    - Giờ, nếu hai khung liền không có gì chạy `Input.update` của mkxp-z, hàm giả đầu tiên của khung tự chạy nó, một
      lần. Game tự cập nhật `Input` thì không bao giờ bị cập nhật hai lần trong một khung.
    - Nút chuột đọc bằng `press?` của mkxp-z, không bằng `press?` script đã thay.
  - Còn thiếu: `ToUnicodeEx` và `MapVirtualKeyEx` (gõ chữ qua bàn phím của script) vẫn trả 0. Tay cầm của Lona đọc
    qua XInput nên không thấy tay cầm của điện thoại. Phím ảo và bàn phím thật vẫn chạy.
- **Chạy bằng Windows** vẫn hỏng như mục "DLL ở bộ nhớ chung": Android chặn chạy `RGSS301.dll` từ `/storage`
  (`avc: denied { execute }`), Proton 9 cũng vậy. Với game này, Chạy nhẹ là đường chính.
- **Test (PC, Ruby 3.1 trở lên):**
  - `ruby scripts/agvn/mkxp-z/test-agvn-text-files.rb`: một bộ đọc tự viết có cùng điểm yếu với bộ đọc của Lona thì
    `stack level too deep` khi không có script mới, và đọc đúng khi có.
  - `ruby scripts/agvn/mkxp-z/test-agvn-dl-input.rb`: DLL dự phòng trong `rescue`, `rescue` cuối dòng, `rescue
    LoadError`, DLL của Windows, script trong `$RGSS_SCRIPTS`; bộ nhớ `DL`; phím qua `GetKeyboardState`;
    `Input.update` của mkxp-z không chạy hai lần.
  - Các script này cũng đã được thử với chính `101_jsonEnDecoder.rb`, `1000_Hime_AllKey.rb`,
    `5000_LonaBitmapChanger.rb`, `450_KHAS_LightGraphicLib.rb` của game (chỉ trên máy làm việc, không đưa vào repo).
- **Thử máy:**
  1. Lona RPG, Chạy nhẹ: qua màn "Init script list", không hộp `uninitialized constant Input::DL`, không
     `stack level too deep`. Vào màn tiêu đề, chọn được bằng phím ảo.
  2. Trong game: quần áo, da của Lona đổi màu như trên PC (đổi màu bằng Ruby). Chữ trong thư và hội thoại không có ô
     vuông ở cuối dòng.
  3. "Gửi nhật ký": `tim-tep.txt` có dòng `BitmapChanger_Optimization.dll!… (không nạp được, script dùng cách dự
     phòng của nó)`.
  4. Hồi quy: một game VX Ace không dùng Win32API và một game có script chuột chạy như cũ, phím không bị nhảy hay
     mất.

## Ô nhập tên của game Windows: bàn phím Android giữ được, gõ được chữ có dấu (bản 0.1.79)

Nhật ký Body Pay OMG (Unity 2022.3, ô tên `TMP_InputField`, POCO F8 Pro, bản 0.1.77, 05/11/2026) và báo cáo cùng
ngày: ở màn đặt tên, không gõ được chữ nào. Ô trống thì game khoá "Tiếp tục", nên người chơi kẹt.

- **Nhật ký:**
  - `su-kien.txt` không có dòng "Game có ô nhập chữ". Ô của Unity do game tự vẽ, không có con trỏ nhập chữ của
    Windows, nên app không tự mở bàn phím (mục "bàn phím cho ô nhập chữ", bản 0.1.71).
  - logcat: [⌨] có mở bàn phím, 4 lần (`onRequestShow … SHOW_TOGGLE_SOFT_INPUT`, `onShown`). Mỗi lần bàn phím chỉ ở
    lại 2 tới 6 giây rồi tự ẩn (`hide(ime(), fromIme=false)`, yêu cầu đứng tên `com.google.android.inputmethod.latin`).
    Không chữ nào tới game.
- **Vì sao:**
  - [⌨], mục "Bàn phím" của thanh bên và bàn phím theo con trỏ đều mở bằng `toggleSoftInput`, không có ô soạn chữ nào
    giữ focus. Gboard ẩn bàn phím đó ở lần đổi focus kế tiếp.
  - Thanh ⌨ ✎ 👁 tự thu gọn 3 giây sau lần chạm cuối: lần mở thứ nhất và thứ tư tắt đúng lúc đó. Hai lần kia tắt khi
    người chơi chạm vào game (để chọn ô tên).
  - Chữ bàn phím gửi cả chuỗi (chữ có dấu) tới mà không có ô soạn chữ thì Android chuyển thành `ACTION_MULTIPLE`, và
    X server của app bỏ loại đó.
- **Sửa (`AgvnWinTyping`, `AgvnWinKeys`):**
  - Một ô nhận chữ ẩn 1×1 giữ bàn phím, như `AgvnHtmlTyping` của game HTML. [⌨], "Bàn phím" của thanh bên và bàn
    phím theo con trỏ (`AgvnCaretKeyboard`) đều dùng ô này.
  - Bàn phím đang lên mà một cú chạm vào game lấy mất focus thì ô lấy lại, nên người chơi chạm vào ô tên của game rồi
    gõ được. Thanh bên hay một menu có focus thì ô không giành.
  - Back, phím ẩn của bàn phím, hoặc [⌨] lần nữa thì bàn phím xuống. Focus về lại phím ảo (hoặc touchpad), để tay cầm
    vẫn tới game.
  - Chữ ô nhận được tới game qua X server:
    - a–z, 0–9 và dấu cách bằng chính phím của chúng.
    - Mọi chữ khác (chữ hoa, dấu câu, ă â đ ê ô ơ ư và các dấu thanh) bằng một phím mà không bàn phím nào có (keycode
      130). Phím được gán keysym của chữ đó (`0x01000000` cộng mã Unicode, chữ Latin-1 thì chính mã của nó), nên Wine
      gửi game đúng chữ trong `WM_CHAR`. Chữ hoa không cần Shift, nên không có Shift nào còn giữ sang chữ sau.
    - Bàn phím ghép chữ (Telex "aw" thành "ă") thì game nhận Backspace rồi chữ mới, theo đúng những gì ô đổi.
    - Hết chữ đang ghép thì ô xoá trắng, để Backspace của bàn phím tới game như một phím (`VK_BACK`). "Xong" và Enter
      ra `VK_RETURN`.
  - `su-kien.txt` ghi một lần "Bàn phím Android cho game: ô nhận chữ của app giữ bàn phím…", và một lần "Bàn phím
    Android gửi chữ vào game" khi chữ đầu tiên đi.
  - Chưa làm ở bản này: tự mở bàn phím ở ô chữ Unity tự vẽ. Unity không tạo con trỏ nhập chữ của Windows. Bản 0.1.88
    làm được (mục "Bàn phím cho ô nhập chữ game tự vẽ").
- **Cùng lúc: `Player.log` của game có tên hãng kết thúc bằng dấu chấm:**
  - App tìm `AppData/LocalLow/CheeseBugerSt./Body Pay OMG/Player.log`. Windows và Wine tạo thư mục mà bỏ dấu chấm và dấu
    cách ở cuối tên, nên thư mục thật là `CheeseBugerSt`. "Gửi nhật ký" không có `Player.log` ("Nhật ký engine đã chép:
    0 file"); người báo phải nhờ cheat chép ra.
  - **Sửa (`AgvnSaveLocations.unityFolder`):** đường dẫn thư mục bỏ dấu chấm và dấu cách ở cuối tên hãng và tên game.
    Dùng cho `Player.log` và cho thư mục save của Unity (sao lưu save). Khoá registry PlayerPrefs giữ tên gốc.
- **Video Unity trong báo cáo (`WindowsVideoMedia error 0x80004001 … Creating DXGI DeviceManager: Not implemented`):**
  đó là app chủ ý tắt DXGI device manager (`WINE_DO_NOT_CREATE_DXGI_DEVICE_MANAGER=1`, mục `AgvnMediaFoundation`).
  Với nó Unity phát phim bằng bộ nhớ thường; bật lại thì phim kẹt và mỗi lần thử ngốn thêm khoảng 288 MB bộ nhớ đồ hoạ
  (bản 0.1.70). `Color primaries 0 is unknown` là cảnh báo vô hại. Không đổi gì. Nếu phim thật sự đen, cần
  `Player.log` của lần đó.
- **Test:** `AgvnWinKeysTest` (chữ thường, chữ hoa, chữ Việt, chữ ngoài mặt phẳng đầu, Telex "a" → "ă"),
  `AgvnUnityFolderTest`.
- **Thử máy:**
  1. Body Pay OMG: tới màn đặt tên, bấm [⌨] (vạch mờ ở mép trên → ⌨). Bàn phím ở lại khi thanh tự thu gọn và khi chạm
     vào ô tên. Gõ "Lona", rồi "Lực" (Telex): ô tên ra đúng chữ, có dấu. Backspace xoá được, "Xong" bấm được "Tiếp tục".
  2. Back: bàn phím xuống, phím ảo và tay cầm vẫn điều khiển game.
  3. "Gửi nhật ký": có `Player.log` của game; `su-kien.txt` có hai dòng "Bàn phím Android…".
  4. Hồi quy: game có ô chữ của Windows (launcher hỏi tên) vẫn tự mở bàn phím, gõ được, xong thì ẩn; game HTML
     "Chạy nhẹ" và [⌨] của nó không đổi.

## Game SRPG Studio không có trong "Thêm game", và thư mục có .exe mà app chưa nhận ra (bản 0.1.80)

Báo cáo ngày 05/11/2026 (POCO, app 0.1.77): game làm bằng SRPG Studio, chép vào `/sdcard/AGVN/<thư mục>/`, không có
trong "Chưa thêm", và app không báo gì. Chỉ còn cách "Tự chọn file .exe (nâng cao)", mà không ai biết phải dùng nó.

- **Thư mục SRPG Studio:** `game.exe` (32-bit), `game.ini`, `data.dts`, `runtime.rts`, `environment.evs`, `system.dat`,
  `Fonts/`, `Graphics/`, `Plugin/`, `Script/`, `Save/`. Thư mục gốc không có DLL nào.
- **Vì sao:** `AgvnGameScanner.isGameDir` nhận một thư mục engine lạ (`UNKNOWN`) chỉ khi cạnh exe có DLL. Luật này
  để một trình cài đặt nằm trong `Download` không bị coi là game. SRPG Studio không có trong `detectEngine`, lại không
  có DLL, nên bị bỏ qua mà không báo.
- **Sửa:**
  - **Engine `SRPG_STUDIO`** (`GameExeResolver.detectEngine`, và `tools/agvn/agvn_profile_lib.py`): có `data.dts`, kèm
    `runtime.rts` hoặc `environment.evs`. Exe là `game.exe`, chạy qua Wine như game Windows.
    - Nhãn "SRPG Studio"; bộ phím RPG (D-pad, OK, Hủy, Menu; chạm vẫn là chuột); save ở `Save/` cạnh exe (sao lưu save).
    - Giới hạn FPS lúc mở không dưới 60 (`AgvnFrameLock`): thời gian của game đi theo khung hình như RPG Maker và Wolf
      RPG, nên dưới 60 FPS cả game chậm theo.
    - Game SRPG Studio đã thêm trước đây (bằng file .exe hay `agvn-profile.json`, nên lưu là game Windows không rõ
      engine) nhận engine SRPG Studio lúc mở trên bản này (`AgvnEngineRecheck`), và chỗ save theo nó. Giới hạn FPS
      không dưới 60 có từ lần mở kế tiếp. Bộ phím đã chọn lúc thêm game thì giữ nguyên.
  - **Thư mục có .exe mà không luật nào nhận ra (`AgvnGameScanner.Found.unsure`):** "Thêm game" liệt kê chúng ở mục
    riêng cuối danh sách, "Có file .exe, app chưa nhận ra là game (N)", kèm một dòng giải thích. Mỗi thư mục ghi "Game
    Windows (chưa rõ engine)". Bấm vào thì thêm như game Windows thường.
    - Chỉ tính thư mục có exe không phải trình cài, launcher hay công cụ (cùng danh sách tên của `GameExeResolver`), và
      có thứ của game cạnh exe: một thư mục hay một file không phải exe, file nén, `.txt`, `.ini`, `.url`, `.lnk`,
      `.pdf`, `.html`.
    - Không tính chính các thư mục app tìm trong (`Download`, `AGVN`, `Games`), và thư mục có game ở bên trong (game
      được liệt kê, không phải nó).
    - Không nới luật nhận game: thư mục chưa nhận ra không lẫn vào "Chưa thêm".
- **Test:** `AgvnGameScannerTest` (SRPG Studio; thư mục chưa nhận ra, trình cài, exe kèm file nén, thư mục `Download`,
  thư mục có game bên trong), `test_toolkit.py`.
- **Thử máy:**
  1. Game SRPG Studio của báo cáo, không có `agvn-profile.json`: có trong "Chưa thêm", ghi "SRPG Studio · AGVN". Thêm,
     mở: bộ phím RPG, chơi được bằng phím ảo và chạm.
  2. Một game C++ tự viết không có DLL: có trong "Có file .exe, app chưa nhận ra là game". Bấm vào: thêm và mở được.
  3. Hồi quy: một trình cài đặt `setup.exe` trong `Download` không có ở mục nào; các game đã có vẫn ở chỗ cũ.

## Game Direct3D 10 văng vì d3d10.dll của DXVK cũ, và env của agvn-profile.json sửa sau khi thêm game (bản 0.1.81)

Báo cáo thứ hai của game SRPG Studio, ngày 05–06/11/2026 (POCO, app 0.1.77, Proton 9 arm64ec, DXVK 2.3.1).

- **Lỗi 1 của báo cáo** (game không có trong "Thêm game") đã sửa ở bản 0.1.80, mục trên.
- **"ゲームの起動に失敗しました。 B-Phese 2":** Wine ghi `Call from 7BF7EC26 to unimplemented function
  D3D10CORE.DLL.D3D10CoreCreateDevice@20, aborting`.
  - **Vì sao (xem trong các bộ DXVK của app):**
    - DXVK 1.10.3 có `d3d10.dll` và `d3d10_1.dll` riêng. Hai file này gọi d3d10core bằng tên `D3D10CoreCreateDevice@20`,
      và chỉ `d3d10core.dll` của 1.10.3 có tên đó.
    - DXVK 2.3.1 không có `d3d10.dll` hay `d3d10_1.dll`: nó chạy dưới hai file của Wine, vốn gọi tên
      `D3D10CoreCreateDevice`. `d3d10core.dll` của 2.3.1 chỉ có tên này.
    - Khi app giải nén 2.3.1 đè lên 1.10.3, hai file của 1.10.3 ở lại trong `system32` và `syswow64`. DXVK 1.10.3 đến từ
      "Đổi DXVK sang bản 1.10.3" của Tự sửa lỗi, hoặc từ máy có driver chưa có Vulkan 1.3. Mọi game trong cùng container
      đều dùng chung các file này.
    - Game Direct3D 10 nào chạy sau đó cũng văng như vậy. Đổi `game.ini` sang vẽ phần mềm không giúp được, vì lỗi nằm
      lúc nạp DLL.
  - **Sửa (`AgvnDxvkSet`):**
    - Trước khi giải nén một bộ DXVK, app chép lại `d3d10.dll` và `d3d10_1.dll` của Wine vào `system32` và `syswow64`.
      Bộ nào có hai file này (1.10.3) sẽ đặt file của nó đè lên.
    - `ddraw.dll` cũng vậy (sau bản 0.1.148): mục "DDraw Wrapper" (cnc-ddraw, dd7to9, D7VK) là một phần của bộ. Cài đặt
      ghi "none" hay "wined3d", còn lúc mở game app tìm chữ "None", nên game DirectDraw không dùng wrapper mở sau một
      game có wrapper vẫn chạy `ddraw.dll` của game kia.
    - Game 32-bit chỉ vẽ bằng DirectDraw (nạp `ddraw`, không nạp Direct3D 8 trở lên hay OpenGL, không có `ddraw.dll`
      riêng) mà người chơi báo đen màn, sai hình hay nhấp nháy: "Tự sửa lỗi" cho thử cnc-ddraw rồi D7VK
      (`AgvnDirectDraw`, sau bản 0.1.148).
    - cnc-ddraw đọc `ddraw.ini` cạnh DLL của nó (bản của app: `C:\windows\syswow64\ddraw.ini`; game có cnc-ddraw riêng:
      tệp của game). App không đặt `CNC_DDRAW_CONFIG_FILE` nữa: trước đây biến này chỉ có ở lần mở phải giải nén bộ.
    - Container đã có bộ DXVK từ bản cũ được giải nén lại một lần ở lần mở game đầu tiên trên bản này.
    - Khi có file cũ bị thay, `su-kien.txt` ghi "Bộ DXVK: syswow64/d3d10.dll … của bộ trước còn lại, đã thay bằng bản
      của Wine".
- **`env` và `dllOverrides` của `agvn-profile.json` sửa sau khi thêm game không có tác dụng:** "Thêm game" chỉ chép
  chúng vào biến môi trường của game một lần. Sửa profile sau đó, ở thư mục game hay ở `profiles/<thư mục>`, thì
  `moi-truong.txt` không đổi.
  - **Sửa (`AgvnProfileEnv`):** mỗi lần mở game, app đọc lại profile nào được sửa sau cùng: bản trong thư mục game hoặc
    bản `profiles/<thư mục>`.
    - Thứ profile cho hôm nay thay thứ nó cho lần trước. `dllOverrides` vào `WINEDLLOVERRIDES`, theo từng tên DLL.
    - Biến mà người chơi hay Tự sửa lỗi đặt thì giữ nguyên. Biến profile đã bỏ thì bỏ theo, trừ khi người chơi đã đổi
      nó.
    - Game thêm trước bản này chưa có bản ghi thứ profile đã cho, nên lần đầu app chỉ đặt thêm, không bỏ biến nào.
    - Profile sai luật (biến hay giá trị không an toàn, `dllOverrides` không phải n, b, n,b, b,n) thì không áp. Lỗi ghi
      vào `su-kien.txt`.
    - Có thay đổi thì `su-kien.txt` ghi "agvn-profile.json (…) đổi env/dllOverrides từ khi thêm game, nay áp: …".
  - `args`, `locale` và các mục khác của profile vẫn chỉ áp lúc thêm game. Nay có thể đặt ngôn ngữ để thử bằng `env`:
    `"LC_ALL": "ja_JP.UTF-8"`.
- **"スクリプトエラー … Line N: Syntax error" ở dòng sau dòng cuối tệp .js:** gốc lỗi và cách sửa ở mục dưới, cùng bản
  này.
  - Lỗi bản 2018 (Wine bug 45493, game SRPG Studio cần jscript gốc) đã sửa từ Wine 7.7. Proton 9 có bản sửa đó.
  - **Vì sao (đọc `game.exe` của báo cáo, 06/11/2026):**
    - Game tạo JScript bằng ProgID `jScript`; chỉ khi không được mới thử CLSID của JScript9. Trên Wine, `jScript` là
      `jscript.dll` builtin.
    - Tệp .js không được ánh xạ vào bộ nhớ (ánh xạ chỉ dùng cho `data.dts`, `runtime.rts`). Hàm đọc ở 0x4749b0:
      - `GetFileSize`, rồi `HeapAlloc(GetProcessHeap(), HEAP_ZERO_MEMORY, size + 1)`, rồi `ReadFile`, rồi
        `buf[size] = 0`.
      - Nếu `IsTextUnicode` nhận là UTF-16, bộ đệm đưa thẳng vào `ParseScriptText` (0x456480).
    - Chuỗi UTF-16 cần hai byte 0 để kết thúc, game chỉ cấp một. Byte thứ hai là byte đầu tiên sau vùng game xin, nằm
      trong phần thừa của khối nhớ, và giữ chữ cũ của khối trước đó.
    - Byte này khác 0 thì JScript đọc tiếp chữ cũ, gồm tệp nạp trước hay bản chép script của jscript (cùng heap trên
      Wine). Kết quả là lỗi ở dòng sau dòng cuối.
    - Trên Windows byte đó có lẽ thường là 0 (heap dùng lại vùng nhớ khác Wine), nên game chạy được nhờ may.
    - Tệp ASCII hay UTF-8 đi nhánh `MultiByteToWideChar(…, -1, …)`, có ký tự kết thúc đủ. Vì vậy đổi sang `\uXXXX`
      rồi lưu ASCII thì hết lỗi.
  - **Dựng lại trên Wine 9.0 (máy cloud):** một chương trình đọc tệp y như hàm trên, với 40 tệp UTF-16 có chữ Nhật,
    chữ Việt.
    - 5/40 tệp lỗi đúng ở dòng sau dòng cuối.
    - Cấp thêm một byte 0: 0/40 tệp lỗi. Không dùng lại vùng nhớ đã giải phóng: 0/40 tệp lỗi.
  - Không đổi tệp .js của game sang `\uXXXX`: đó là sửa game cho vừa app. `jscript.dll` gốc là của Microsoft, app
    không kèm được.
- **Test:** `AgvnDxvkSetTest` (thay file cũ, file thiếu, Wine x86_64, không có file của Wine, hai game DirectDraw mở
  xen kẽ), `AgvnProfileEnvTest`
  (thứ profile cho, thay biến, giữ biến người chơi đổi, `WINEDLLOVERRIDES` theo tên DLL, profile sửa sau cùng).
- **Thử máy:**
  1. Game SRPG Studio của báo cáo, ở container từng chạy DXVK 1.10.3: hết "B-Phese 2". `su-kien.txt` có dòng "Bộ DXVK".
  2. Đặt `"env": {"WINEDEBUG": "+msgbox"}` trong `agvn-profile.json` của thư mục game sau khi thêm, rồi mở: dòng
     `WINEDEBUG` trong `moi-truong.txt` là `+msgbox`. Bỏ dòng đó rồi mở lại: `WINEDEBUG` về như cài đặt.
  3. Hồi quy: một game Direct3D 11 và một game Direct3D 9 vẫn chạy. Đổi DXVK sang 1.10.3 bằng Tự sửa lỗi rồi đổi lại:
     cả hai lần đều chạy.
  4. Hai game DirectDraw cũ, một game đặt DDraw Wrapper "cnc-ddraw", một game để "none", mở xen kẽ: cả hai vẽ như lúc
     mở một mình. Lần mở game "none", `su-kien.txt` có "Bộ DXVK: syswow64/ddraw.dll của bộ trước còn lại".

## Game SRPG Studio dừng ở "スクリプトエラー … Syntax error" lúc mở (bản 0.1.81)

Gốc lỗi ở mục trên: `game.exe` cấp cho script UTF-16 thiếu một byte 0 ở cuối, nên trên heap của Wine JScript
đọc lố sang chữ cũ.

- **Hướng đã chọn (người bảo trì chọn ngày 06/11/2026):** bộ chạy cho vùng nhớ xin đầy số 0 của game thêm 2 byte 0. Đây
  là cách shim HeapPadAllocation của Windows sửa chương trình lỗi kiểu này.
  - Không đổi tệp nào của game, không sửa lệnh nào của game.
  - Không đổi gì cho game khác.
- **Sửa:**
  - `agvn-winhandler.exe /heappad` (AGVN 4, `app/src/main/cpp/agvn/heap-pad.c`), cho game 32-bit:
    - Mở game bằng `CreateProcessW` ở trạng thái tạm dừng.
    - Viết vào game một trang nhớ mới (`heap-pad-stub.s`): một thunk cho `HeapAlloc`, và một TLS callback.
    - Cho TLS directory của game trỏ danh sách callback sang danh sách có callback này đứng đầu, rồi chạy game.
  - Trình nạp gọi callback sau khi đã điền bảng import, trước mã của game.
    - Callback đổi ô `HeapAlloc` của game sang thunk, bằng `VirtualProtect` lấy qua `GetModuleHandleW` và
      `GetProcAddress` của chính game.
    - Thunk thêm 2 byte cho lệnh xin có `HEAP_ZERO_MEMORY`, các lệnh xin khác đi thẳng.
  - Không sửa lệnh nào có sẵn. Trình giả lập x86 của điện thoại có thể giữ bản dịch cũ của một lệnh bị sửa từ tiến trình
    khác, còn trang nhớ mới thì chưa được dịch lần nào.
    - Cách thử đầu (đặt lệnh nhảy tại chỗ ở điểm vào, rồi chờ luồng tới đó) chạy được trên Wine của máy cloud, nhưng
      bị bỏ vì lý do này.
  - Có bước nào hỏng (game 64-bit, thiếu import, không có TLS directory, không ghi được) thì game chạy như cũ. Nhật ký
    Wine ghi "agvn-winhandler: heap pad off: …".
  - App thêm `/heappad` cho game có engine `SRPG_STUDIO` mở bằng `agvn-winhandler.exe` (`AgvnHeapPad`, `AgvnStarter`).
    `su-kien.txt` ghi "Game SRPG Studio: mở bằng agvn-winhandler.exe /heappad …".
- **`game.exe` của báo cáo:**
  - Có TLS directory, với danh sách callback rỗng.
  - Có import `HeapAlloc`, `GetModuleHandleW`, `GetProcAddress` của KERNEL32.
  - Tệp chỉ được đọc, không chạy.
- **Test:**
  - `scripts/agvn/winhandler/test/run-heappad-test.sh` (Wine 9.0, chương trình đọc 40 script UTF-16 như `game.exe`):
    - Qua bộ chạy có `/heappad`: 0 lỗi, nhật ký "heap pad on".
    - Không có `/heappad`: 2 đến 5 lỗi, ở dòng sau dòng cuối.
  - `scripts/agvn/winhandler/test/run-test.sh` của bộ chạy vẫn đạt.
  - `AgvnHeapPadTest`.
  - Dựng lại `agvn-winhandler.exe` hai lần ra cùng một tệp.
- **Thử máy:**
  1. Game SRPG Studio của báo cáo, bản gốc tiếng Anh và bản Việt hoá: qua bước nạp script, không còn "スクリプトエラー".
     `su-kien.txt` có dòng "Game SRPG Studio: mở bằng agvn-winhandler.exe /heappad". Nhật ký Wine (bật debug) có "heap
     pad on".
  2. Chơi 10 phút, lưu và tải lại.
  3. Hồi quy: một game Unity và một game RPG Maker vẫn mở như cũ. Nút chuột ảo, bàn phím, thoát game vẫn đúng.

## "Chạy nhẹ": game NW.js dùng Node thật (bộ nạp mod, thư viện nhật ký) đen màn không báo lỗi (bản 0.1.82)

Báo cáo ngày 06/11/2026 (POCO F8 Pro, app 0.1.77): game RPG Maker MV hay game web NW.js có dùng Node thật mở bằng
"Chạy nhẹ" thì đen màn, không có thông báo lỗi. Người báo vá lớp giả trong game thì chạy được, và đã chỉ ra từng chỗ
trong mã app.

- **Vì sao (`html-compat.js`, `AgvnHtmlFiles`, `AgvnHtmlActivity`):**
  1. `fs.existsSync` hỏi bằng `HEAD`, mà app trả `.png` thiếu bằng ảnh trong suốt (200) cho cả `HEAD`. Mod dùng ảnh
     riêng khi `mods/X/img/a.png` có thì lấy mọi ảnh từ thư mục mod, toàn ảnh 1×1, màn hình gần như đen.
  2. `fs.readdirSync` (và `readdir`) luôn trả `[]`: bộ nạp mod không thấy mod nào.
  3. `require('process')` là `{}`: `require('process').mainModule.filename` hỏng, thư viện lùi sang
     `new Function('…import.meta…')` và báo `SyntaxError: Cannot use 'import.meta' outside a module`.
  4. Thư viện nhật ký pino gói webpack cần `assert`, `events`, `module`, `stream`, `string_decoder`, `tty`, `url`,
     `util`, `worker_threads` ngay khi nạp; app chỉ có `fs`, `path`, `os`, `buffer`, `crypto`, `child_process`.
  5. MV chạy tiếp sau lỗi nạp script, nên khi lỗi làm cảnh đầu không tới, trang đen im lặng.
  6. `fs.statSync` luôn báo là tệp, kể cả thư mục.
- **Sửa:**
  - **`HEAD` (`AgvnHtmlFiles.head`, `AgvnHtmlAsar.head`):** tệp có (kể cả bản định dạng kia của cặp `.m4a`/`.ogg`, hay
    bản mã hoá) thì 200, thiếu thì 404. Ảnh trong suốt chỉ dành cho `GET`.
  - **`/__agvn/fs/list/<đường dẫn>` và `/__agvn/fs/stat/<đường dẫn>` (`AgvnHtmlFs`):** app trả JSON danh sách thư mục
    (tên, là thư mục hay không) và thông tin tệp (thư mục hay tệp, cỡ, giờ sửa), tìm không phân biệt hoa thường như
    Windows, không bao giờ ra ngoài thư mục game. Game đóng gói `app.asar` cũng có (`AgvnAsar.children`). Không có thì
    404.
  - **`fs` trong `html-compat.js`:** `readdirSync` (kể cả `withFileTypes`) và `statSync` (kể cả
    `throwIfNoEntry: false`) dùng hai đường dẫn đó, cộng thêm tệp game đã ghi (localStorage). Thiếu thì ném `ENOENT`
    như Node. `existsSync` đúng cả với thư mục. Thêm `openSync`, `writeSync` (1 và 2 ra console), `closeSync`,
    `fsyncSync`.
  - **`require('process')`** (cả `node:process`) là chính `process`.
  - **Mô-đun Node mới (`html-node-modules.js`, nạp trước `html-compat.js`):** `events` (EventEmitter thật), `stream`
    (Readable, Writable, Transform, PassThrough; Writable mặc định ghi ra console), `util` (`inherits`, `format`,
    `promisify`, …), `assert`, `url`, `string_decoder`, `tty` (không có terminal), `worker_threads` (tạo luồng thì báo
    lỗi bắt được), `module` (`createRequire`).
  - **MV đen màn:** 15 giây sau sự kiện `load`, nếu `SceneManager._scene` vẫn chưa có mà đã có lỗi nạp script hay mô-đun
    thiếu, app hiện lỗi đó trên màn hình lỗi của game (`Graphics.printError`) và giữ cho "Tự sửa lỗi". Không có lỗi nào
    thì không hiện gì, nên game nạp chậm không bị báo nhầm. MZ đã có màn lỗi của `main.js` thì app để nguyên màn đó: in
    thêm là hai lớp chữ đè nhau, không đọc được lớp nào.
- **Mục 7 của báo cáo (phím ảo che danh sách lệnh):** "Chạy nhẹ" đã có nút 👁 trên thanh trên cùng để ẩn hay hiện toàn
  bộ phím ảo, nhớ theo từng game; ✎ dời hay xoá từng phím.
- **Chưa thử:** thư viện pino thật với các mô-đun mới (người báo cũng chưa thử: bản vá của họ thay hẳn thư viện). Nếu nó
  vẫn dừng, "Gửi nhật ký" sẽ có dòng "[AGVN] app chưa hỗ trợ mô-đun Node: …", hay lỗi đầu tiên hiện trên màn hình.
- **Test:** `AgvnHtmlFsTest`. Lớp giả JS chạy thử bằng Node với một thư mục game thật: `existsSync` của ảnh thiếu là
  `false`, `readdirSync` đủ danh sách kể cả tệp game đã ghi, `statSync` phân biệt thư mục, các mô-đun mới chạy đúng.
- **Thử máy:**
  1. Game của báo cáo, gỡ lớp vá (trả `index.html` về bản gốc, xoá các tệp `agvn_poco*`), mở bằng "Chạy nhẹ": vào màn
     tiêu đề đủ ảnh, có nhạc sau lần chạm đầu, mod được nạp.
  2. Cố ý làm hỏng một script nạp đầu của một game MV: sau khoảng 15 giây màn hình hiện lỗi, không đen im lặng.
  3. Hồi quy: một game MV và một game MZ thường (không mod) vẫn chạy, lưu và tải được; game Electron "Chạy nhẹ" vẫn mở.

## "Chạy nhẹ": tệp âm thanh mã hoá quá ngắn làm game RPG Maker văng (bản 0.1.83)

Báo cáo ngày 07/11/2026 (POCO F8 Pro, app 0.1.82, mục 8 của báo cáo "Chạy nhẹ với game web đóng gói NW.js"): tệp
`.rpgmvo` ngắn hơn 16 byte được trả nguyên, engine giải mã 16 byte sau phần đầu tệp và dừng game với
`Invalid typed array length: 16`.

- **Vì sao:** lưới đỡ tệp hỏng (`AgvnHtmlStandIn`, từ 0.1.20) chỉ có cho ảnh mã hoá (`.rpgmvp`, `.png_`): ảnh thiếu hay
  ngắn thì app đưa ảnh rỗng đã mã hoá bằng khoá của game. Âm thanh mã hoá ngắn thì app gửi nguyên tệp.
- **Sửa (`AgvnHtmlStandIn.shortSound`, `AgvnHtmlFiles.serve` và `head`):** âm thanh mã hoá (`.rpgmvo`, `.rpgmvm`,
  `.ogg_`, `.m4a_`) ngắn hơn 32 byte (16 byte đầu tệp và 16 byte khoá che) được trả 404 như tệp thiếu. Nhật ký ghi
  "HTML game sound short: N bytes, served as missing", và "Gửi nhật ký" có tên tệp. `html-compat.js` đã bỏ qua âm thanh
  thiếu thay vì dừng game (mục 3 của tệp đó). Nếu game có bản thường (`.ogg`) bên cạnh, app vẫn mã hoá bản đó để dùng như
  trước. `fs.existsSync` của tệp như vậy là `false`.
- **Test:** `AgvnHtmlStandInTest.anEncryptedSoundTooShortToDecryptIsMissing`.
- **Thử máy:** một game MV có một `.rpgmvo` bị cắt còn vài byte: chơi tới chỗ phát tiếng đó, game không văng, chỉ thiếu
  tiếng đó; "Gửi nhật ký" có tên tệp.

## Chạy nhẹ: chuột phải cho game hành động RPG Maker MV, và lớp giả os (bản 0.1.84)

Báo cáo ngày 07/11/2026 (Xiaomi, Android 16, Mali-G720, WebView 156, app 0.1.82). Lỗi chung của game HTML / RPG Maker
MV chạy bằng "Chạy nhẹ".

- **Không có chuột phải:**
  - Game MV hành động (QABS và các plugin cùng họ) gán đòn chính cho chuột phải (`mouse2`): bắn khi giữ, hướng theo
    `TouchInput.x/y`. Ngón tay chỉ cho trang `touchstart/touchend` và chuột trái, nên đòn đó không bao giờ ra.
  - Bộ phím của Chạy nhẹ đã có kiểu gán `MOUSE_RIGHT_BUTTON` (nút "Menu" của bộ phím VN, và người chơi tự thêm được).
    Nhưng nó chỉ bấm-nhả một lần, ở giữa màn hình (`AgvnHtmlKeys.mouse`).
  - **Sửa:**
    - Phím chuột phải giữ được: nhấn là `mousedown` (button 2, buttons 2), nhả là `mouseup` kèm `contextmenu`
      (`AgvnHtmlKeys.rightButton`, `AgvnHtmlHost.binding`).
    - Trên trang RPG Maker (có `TouchInput`), cú bấm rơi vào chỗ người chơi chạm lần cuối trên trang
      (`AgvnHtmlKeys.TRACK`, chạy khi trang nạp xong). Nếu chỗ đó không thuộc game (nền trang), cú bấm rơi vào giữa màn
      hình.
    - Trang khác vẫn bấm ở giữa như trước, nên nút "Menu" của game VN không đổi chỗ bấm. (Từ 29/12/2026 chỉ còn nút
      "Menu" đó bấm ở giữa, xem dưới.)
  - **Tự thêm phím (`AgvnHtmlRightButton`):** game có `"mouse2"` trong `js/plugins.js` nhận phím "Chuột phải" trong bộ
    phím mặc định, ở cột phím bên phải, dưới Space.
    - Chỉ khi game chưa có bộ phím riêng, và bộ phím chưa có phím chuột phải.
    - Vừa giữ phím bắn vừa bấm phím di chuyển được, vì cùng một lớp phím. Nhưng trong lúc giữ, ngón chạm lên trang
      không tới game: lớp phím đã nhận lượt chạm đó (`AgvnLightKeys`). Hướng bắn là chỗ chạm cuối trước khi giữ; muốn
      đổi hướng thì nhả phím, chạm chỗ mới rồi giữ lại.
  - Chưa làm cử chỉ "chạm hai ngón = chuột phải": MV vốn coi chạm hai ngón là "huỷ" (`_onCancel`).
- **Mọi phím chuột bấm đúng chỗ vừa chạm (29/12/2026):** phím chuột trái, chuột giữa và lăn trước đó luôn bấm ở giữa màn
  hình. Giờ cả ba, và chuột phải ở mọi trang, rơi vào chỗ người chơi chạm lần cuối (`AgvnHtmlKeys.at`). Chưa chạm lần nào,
  hay chỗ đó là nền trang, thì vẫn ở giữa.
  - Riêng nút "Menu" của bộ phím đọc truyện vẫn bấm ở giữa, trừ trên trang RPG Maker (`AgvnHtmlRightButton.menu`): nút đó
    mở menu của game, không chỉ vào chỗ nào.
  - Cú bấm của chính các phím không tính là chỗ vừa chạm.
- **Ngón tay thành chuột cho plugin RPG Maker đọc vị trí chuột (29/12/2026, `html-pointer.js`):**
  - Engine RPG Maker huỷ mọi cú chạm trên khung game, nên trình duyệt không gửi sự kiện chuột kèm cú chạm như ở trang
    khác. Plugin chỉ biết vị trí chuột qua `mousemove` thì không bao giờ biết ngón tay ở đâu: nút hình bấm không ăn, và một
    game đếm chuột đứng yên bao lâu thì sau 83 giây chạm hết ăn (RPG Maker MV, 07/10/2026).
  - Giờ mỗi cú chạm và mỗi lần kéo bằng một ngón gửi thêm một `mousemove` ở đúng chỗ đó, ngay trước khi engine nhận cú
    chạm. Game không có plugin như vậy chơi như trước, vì những gì engine tự suy ra từ lần rê đó được trả lại như cũ:
    - MZ: trạng thái "rê qua" (`isHovered`). Trong khung chọn, chạm một lần vẫn chỉ chọn, chạm lần nữa mới xác nhận.
    - MV: chỗ chuột đứng của plugin trận đánh Yanfly. Plugin chọn kẻ địch nằm dưới chuột ở mọi khung hình, nên nếu để lại
      thì phím mũi tên không đổi được mục tiêu.
  - Sự kiện gửi thêm có dấu "từ ngón tay" như sự kiện trình duyệt tự gửi, và khi kéo thì ghi là đang giữ nút trái. Có plugin
    thấy chuột thật rê là cất các nút dành cho màn hình cảm ứng.
  - MZ: nút hình (`Sprite_Clickable`) nhận "chuột vào" ngay lúc được chạm. Game đánh bài chọn lá ở bước đó, nên trước đây
    chạm lá nào cũng đánh lá đã chọn từ trước.
  - MV: plugin nút hình gán cả sự kiện "bấm" và "rê qua" cho một hình chỉ chạy cái cuối cùng của khung hình. Cú chạm là
    "bấm".
  - Trang không phải RPG Maker không cần: trình duyệt tự gửi `mousemove`, `mousedown`, `mouseup`, `click` kèm cú chạm.
  - Plugin MZ tự hỏi `TouchInput.isHovered()` vẫn không thấy ngón tay rê: nếu thấy thì một chạm vừa chọn vừa xác nhận.
- **"Chạy bằng Windows" tự thử rồi game tắt:**
  - Đó là lượt thử của "Tự sửa lỗi" sau khi người chơi báo lỗi (hoặc sau "Game báo lỗi khi Chạy nhẹ"). Lượt thử
    chạy bằng Wine, game NW.js văng ở 22 giây (0x80000003), rồi app trả cấu hình cũ như thiết kế.
  - Nhật ký trước đây chỉ ghi lượt thử lúc hỏi người chơi hoặc lúc game tắt. Giờ `su-kien.txt` ghi ngay khi mở
    (`AgvnRepairAsk`): "Tự sửa lỗi: lần mở này là lần thử "…" cho lỗi người chơi báo (…); không hết lỗi thì app trả
    cấu hình cũ".
  - Chưa đổi tham số Chromium cho NW.js chạy bằng Wine (`--disable-gpu-sandbox`, `--in-process-gpu`…): chưa có nhật ký
    Wine của lần văng đó.
- **Lớp giả `os` thiếu hàm (`html-compat.js`):** plugin đo máy gọi `os.cpus()` mỗi nhịp và báo lỗi lặp lại. Giờ có
  `cpus` (theo số nhân trình duyệt cho biết), `type`, `release`, `arch`, `hostname`, `totalmem`, `freemem` (theo
  `navigator.deviceMemory`), `uptime`, `loadavg`, `homedir`, `tmpdir`, `endianness`, `userInfo`, `networkInterfaces`.
  `platform` vẫn là `android`, như `process.platform`.
- **`Utils.isNwjs()` vẫn là `false`, có chủ ý:** `process` là một hàm để RPG Maker giữ cách lưu save của trình duyệt,
  mà app đưa thành file thật (mục 6 của `html-compat.js`). Plugin chỉ dùng khi chơi thử trên PC (QUpdate) báo lỗi lúc
  nạp, nhưng vô hại.
- **Test:**
  - `AgvnHtmlRightButtonTest`: nhận `mouse2`, thêm phím một lần, không thêm vào bộ VN; phím giữ được.
  - `tools/agvn/tests/html_compat_sim.js`: lớp giả `os`.
  - JS của phím chuột phải đã chạy với DOM giả: bấm theo chỗ chạm trên trang RPG Maker, ở giữa khi chạm ngoài game
    hoặc với trang khác.
  - `tools/agvn/tests/html_pointer_sim.js` (`html-pointer.js` với cách nhận chạm của MV và MZ), và
    `tools/agvn/tests/html_browser.js`: JS của mọi phím chuột trong trình duyệt thật.
  - 29/12/2026, engine thật của sáu game trong Chrome, có và không có `html-pointer.js`: nút hình bấm được, đứng yên 90
    giây rồi chạm vẫn ăn (plugin viết lại, vì game của báo cáo không có trên máy tính), chạm lá bài nào đánh lá đó;
    khung chọn của MZ và trận đánh Yanfly như trước.
- **Thử máy:**
  1. Game MV có QABS, bộ phím mặc định: có phím "Chuột phải". Giữ phím thì nhân vật bắn liên tục về phía chỗ vừa chạm;
     vừa giữ vừa đi bằng phím mũi tên được.
  2. Game của báo cáo: nhật ký trang không còn `os.cpus is not a function`.
  3. Hồi quy: game VN HTML (Tyrano), nút "Menu" vẫn mở menu.
  4. Game RPG Maker MV đếm chuột đứng yên (bản chưa vá): đứng chờ 90 giây rồi chạm vẫn ăn.
  5. Game đánh bài RPG Maker MZ: chạm lá nào đánh lá đó. Khung menu của game MV, MZ bất kỳ: chạm một lần chỉ chọn.
  6. Thêm phím "Chuột trái" vào bộ phím: phím bấm đúng chỗ vừa chạm, không phải giữa màn hình.

## Lona RPG: nhật ký lỗi của game không ghi được trong mkxp-z (bản 0.1.84)

Ảnh chụp và gói nhật ký ngày 07/11/2026 (vivo V2507A, Mali-G925, app 0.1.82). Lona RPG B.0.10.8.12 chạy bằng "Chạy nhẹ"
(mkxp-z), có mod LonaBigBooba+Belly.

- **Màn lỗi:** `"\xE2" from ASCII-8BIT to UTF-8` ở `208_Han_Nama_ErrorLog.rb:320` (`write`, `print`, `block in save`).
  Gọi từ `rescue in run`, dòng 405.
  - Script ghi nhật ký lỗi của game đang ghi lại một lỗi khác của game, rồi tự hỏng khi ghi. Lỗi gốc vì thế không hiện
    ra.
  - logcat và gói nhật ký cũng không có lỗi gốc.
- **Vì sao:** mkxp-z đặt UTF-8 làm bộ mã nội bộ và bên ngoài của Ruby (`binding-mri.cpp`). Ruby khi đó đổi mọi chuỗi
  ghi ra file sang UTF-8. Một chuỗi byte (`ASCII-8BIT`) có ký tự UTF-8 như "’" (E2 80 99) không đổi được, nên `write`
  báo lỗi. RGSS3 trên Windows (Ruby 1.9) không có bộ mã nội bộ, ghi thẳng các byte, nên cùng câu lệnh chạy được trên
  PC.
  - Đã tái hiện bằng Ruby 3.3 với cùng cài đặt bộ mã: đúng câu lỗi đó.
- **Sửa (`agvn_text_files.rb`, `AgvnTextFiles::Write`):** chuỗi nào Ruby không đổi mã được khi ghi thì ghi đúng các byte
  của nó, như Windows. `print`, `puts` và `<<` đi qua `write`, nên đều được.
  - Chuỗi khác, file nhị phân (`"wb"`) và `Marshal.dump` vẫn như cũ.
  - File game tự mở với bộ mã riêng (như `"w:Shift_JIS"`) vẫn báo lỗi của chính nó nếu có.
  - Không đổi bộ mã nội bộ của cả game: việc đọc file của game có thể dựa vào nó.
- **Lỗi gốc chưa biết.** Bản sửa này cho script ghi nhật ký lỗi chạy hết, nên game sẽ tự hiện lỗi gốc, hoặc ghi nó vào
  file.
  - `tim-tep.txt` có nhiều ảnh của mod (`ModScripts/_Mods/LonaBigBooba+Belly/Graphics/...`) game hỏi mà không có. Có
    thể là cách mod kiểm file, cũng có thể là nguyên nhân.
- **"Gửi nhật ký" của game "Chạy nhẹ" (`AgvnLiveLogs`):** thêm thư mục `game/`, gồm các file nhật ký mà game ghi cạnh
  file của nó hoặc trong `logs/` (`AgvnGameDirLogs`), chỉ lấy file ghi từ khi lần chạy gần nhất bắt đầu. Trước đây gói chỉ
  có file của app.
- **Test:** `scripts/agvn/mkxp-z/test-agvn-text-files.rb` (Ruby 3.1 trở lên).
  - Lối ghi của `Han_Nama_ErrorLog`, `puts` nhiều đối số, `<<`, file nhị phân, `Marshal.dump`, file có bộ mã riêng.
  - Lần chạy không có script hỏng đúng như trên điện thoại.
- **Thử máy:**
  1. Lona RPG, làm lại việc lúc nãy: không còn bảng lỗi `\xE2`, mà là lỗi của chính game (hoặc game chạy tiếp). Chụp lại
     bảng đó và "Gửi nhật ký".
  2. Hồi quy: lưu và tải game RPG Maker VX Ace "Chạy nhẹ" như cũ.

## Wine dừng ngay khi vừa mở: "Wine không khởi động được" (bản 0.1.85)

Gói nhật ký ngày 06/11/2026 (MEIZU 20 Pro, Snapdragon 8 Gen 2, Adreno 740, Android 16, app 0.1.82). Kinjo No Hitozuma
(Unity, thư mục "KINJO NO HITOZUMA GAMEHUB") được mở ba lần liền, lúc 22:29:57, 22:30:00 và 22:30:02.

- **Nhật ký:**
  - Lần nào Wine cũng kết thúc với mã 1 trong khoảng một giây, chưa vẽ khung nào.
  - `wine-cuoi.txt` chỉ có ba dòng: `esync: up and running.`, `Failed to open /etc/machine-id…` và
    `wine client error:0: recvmsg: Connection reset by peer`.
  - Tiến trình Wine đầu tiên mất kết nối với wineserver trước khi game kịp chạy. Không có lỗi của game, không có
    seccomp hay SELinux trong logcat, wineserver không in gì.
  - Thư mục tạm của Wine được xoá mỗi lần mở (`usr/tmp`), nên ít khả năng còn socket cũ.
- **"Tự sửa lỗi" đọc sai:**
  - Lần đầu đọc thành "Game không chạy ở độ phân giải 854×480" (`low-resolution`), hai lần sau thành "Game tắt ngay
    sau khi mở".
  - Người chơi bấm "quality-up" rồi "reset", đều vô ích, vì lỗi không nằm ở game.
- **Sửa:**
  - **Mục "Wine không khởi động được" (`wine-gone`):** game không lên (`no-start`) và log Wine có
    `wine client error:…`. Mục này đứng trước "low-resolution" và "no-start".
    - Thứ tự cách sửa: tắt esync (`esync-off`, esync dùng bộ nhớ chung của wineserver), "Chạy bằng Wine mới
      (Proton 10)" (`wine-new`), "Chạy bằng Wine cũ (Proton 9)" cho game đang ở Proton 10 (`wine-old`), gửi nhật ký.
    - Container Proton 10 có prefix và wineserver riêng. `AgvnWine10Fix` nay đề nghị Proton 10 ở mục này cho mọi
      game, không chỉ game Electron/NW.js.
    - Lời giải thích nói rõ lỗi không ở game; nếu mọi game đều bị thì buộc dừng app hoặc khởi động lại máy.
  - **`su-kien.txt`:** ghi tiến trình Wine nào còn chạy từ trước lúc mở game, ví dụ "wineserver (1234)"
    (`AgvnSessionLog.staleWine`), để biết có wineserver cũ hay không.
- **Chưa biết nguyên nhân:** vì sao wineserver ngắt kết nối. Cần biết các game khác trên máy đó có mở được không.
- **Test:** `AgvnDoctorTest.wineThatLostItsServerAsItStartedIsNoGameProblem` (ba dòng log của báo cáo).
- **Thử máy:**
  1. Trên MEIZU 20 Pro, mở game: nếu Wine vẫn dừng thì "Tự sửa lỗi" hiện "Wine không khởi động được". Thử "Tắt esync",
     rồi "Chạy bằng Wine mới (Proton 10)".
  2. Gửi nhật ký: `su-kien.txt` cho biết có tiến trình Wine cũ không.

## Phím hệ thống của Xiaomi bị đưa vào game thành tay cầm (bản 0.1.85)

Báo cáo ngày 07/11/2026 (POCO, Adreno 830, Android 16, app 0.1.77). Không cắm tay cầm nào.

- **Hiện tượng:** game có chế độ điều khiển "Auto" (Unity Input System, XInput, SDL, Rewired) mở lên báo
  `Detected Controller Type: Xbox`, khoá con trỏ (`Cursor.lockState = Locked`). Chạm vào nút của game không ăn; chỉ
  nút IMGUI (đọc Input cũ) bấm được.
  - `su-kien.txt` có: `Bàn phím, chuột, tay cầm đang nối: uinput-xiaomi (tay cầm; nguồn 0x501)`.
- **Vì sao:**
  - `uinput-xiaomi` là thiết bị ảo của hệ điều hành, chỉ có `KEY_HOME`, `KEY_POWER`, `KEY_MENU`, `KEY_BACK` và `BTN_C`.
    Vì có `BTN_C`, Android gắn nguồn GAMEPAD (0x501).
  - `ExternalController.isGameController` của Winlator coi mọi thiết bị có nguồn GAMEPAD là tay cầm, chỉ loại riêng
    `uinput-fpc` theo tên. Wine vì thế thấy một tay cầm luôn cắm.
- **Sửa (`AgvnGamepadCheck`):** một thiết bị chỉ là tay cầm khi có cần hoặc phím hướng (trục X/Y hay HAT của joystick)
  hoặc có nút chính (A, B, X, hay nút 1 của tay cầm DirectInput đời cũ).
  - Đây là quy tắc theo khả năng của thiết bị, không theo tên hay hãng máy. Các thiết bị khác chỉ có phím hệ thống
    cũng bị loại như vậy.
  - Tay cầm Bluetooth/USB và tay cầm gắn sẵn của máy chơi game Android (không phải thiết bị ngoài) có cần và nút, nên
    vẫn dùng như cũ. Vì vậy không dùng tiêu chí `isExternal()`.
  - `su-kien.txt` ghi thiết bị Android gọi là tay cầm mà không được đưa vào game, ví dụ `uinput-xiaomi (0x501)`.
- **Chưa làm:**
  - Tuỳ chọn "Tay cầm cho game thấy" trong cài đặt game.
  - Bỏ qua lệnh khoá con trỏ khi đang chạm: game 3D xoay camera bằng chuột (`AgvnMouseLook`) cần lệnh đó.
- **Test:** `AgvnInputDevicesTest.aDeviceWithNoStickNorFaceButtonsIsNoGamepad`.
- **Thử máy:**
  1. POCO/Xiaomi không cắm tay cầm: `su-kien.txt` không còn "uinput-xiaomi (tay cầm…)", mà có dòng "không đưa vào game".
     Game Unity có chế độ Auto không khoá chuột, chạm bấm được nút.
  2. Cắm tay cầm Bluetooth: game vẫn nhận tay cầm.

## Lona RPG: "Argument 0: Expected bool" ở thư viện ánh sáng (bản 0.1.85)

Gói nhật ký ngày 07/11/2026 (vivo V2507A, Mali-G925, app 0.1.84). Sau bản sửa 0.1.84, game ghi được nhật ký lỗi của nó.
Gói có thêm thư mục `game/` với `error_log20261107_1757_14.txt`, và người chơi thấy logo của game.

- **Lỗi gốc:** `TypeError: Argument 0: Expected bool` ở `460_KHAS_LightLib.rb:1334:in 'visible='`, khi dựng bản đồ
  đầu tiên (`Spriteset_Map` → `update_ultra_graphics` → `KHAS_LightGroup#refresh`). Mod đang bật: cheatframework,
  visuals, bellybooba.
- **Vì sao:**
  - Script ánh sáng KHAS gán cho `visible=` một giá trị không phải `true`/`false`.
  - RGSS trên Windows nhận mọi giá trị theo kiểu đúng/sai của Ruby: `false` và `nil` là ẩn, còn lại là hiện.
  - mkxp-z (`rb_get_args` kiểu "b", `rb_bool_arg`) chỉ nhận `true`, `false`, `nil`, còn lại báo `Argument 0:
    Expected bool`. Lỗi chung cho mọi thuộc tính có/không của RGSS, không riêng Lona.
- **Sửa (`agvn_bools.rb`, nạp trước script của game):** các setter có/không chuyển giá trị thành `true`/`false` trước
  khi tới mkxp-z.
  - Danh sách: `Sprite#visible=`, `#mirror=`; `Plane`, `Viewport`, `Tilemap#visible=`; `Window#visible=`,
    `#active=`, `#pause=`, `#arrows_visible=`; `Font#bold=`, `#italic=`, `#outline=`, `#shadow=` và
    `Font.default_*`; `Graphics.fullscreen=`. Setter nào mkxp-z không có thì bỏ qua.
  - Lớp bọc là một chuỗi `alias` như script RGSS vẫn viết, không dùng `prepend`. Game `alias` lại `visible=` rồi định
    nghĩa lại nó thì vẫn chạy bình thường. Với `prepend`, cách viết đó lặp vô hạn (test đã bắt được).
- **Test:** `scripts/agvn/mkxp-z/test-agvn-bools.rb`.
  - Lối gọi của KHAS (`visible =` một số), `nil`, `0`, chuỗi, `Window`, `Font` và `Font.default_bold=`.
  - Game tự `alias` và định nghĩa lại `visible=`; script nạp hai lần.
  - Lần chạy không có script hỏng đúng như trên điện thoại.
- **Thử máy:** Lona RPG qua logo vào được bản đồ đầu tiên, ánh sáng hiện đúng. Nếu còn lỗi khác, nhật ký lỗi của game
  sẽ có trong `game/` của gói "Gửi nhật ký".

## Game .NET "Chạy bằng Windows": chữ Việt làm GDI+ văng, profile, bảng thông số (bản 0.1.86)

Báo cáo ngày 07/11/2026: POCO (Adreno 830), app 0.1.77, Proton 9 arm64ec, Wine Mono 9.3.1. Chín mục, cho mọi game .NET
vẽ chữ bằng GDI+ (`System.Drawing`).

### Lỗi 1: game .NET văng 0xC0000005 ở một chữ Việt đứng riêng

- **Gốc (đối chiếu mã Wine 9.20: gdiplus `generate_font_link_info`, mlang `GetStrCodePages`):**
  - Chữ Việt dựng sẵn (U+1EA0–U+1EF9: "ắ", "ệ") không nằm trong bảng mã nào. Cả 1258 cũng không, vì 1258 dùng dấu rời.
  - Chuỗi chỉ có một chữ như vậy, hoặc kết thúc bằng nó, được tính ra 0 bảng mã. Có chữ khác theo sau thì Wine tính lại
    từ chữ đó, nên chữ Việt giữa câu không sao. Khớp đúng hiện tượng trong báo cáo.
  - `MapFont` với 0 bảng mã trả lỗi. gdiplus không kiểm lỗi đó, rồi đọc phải font rác → 0xC0000005.
  - Wine 10 đã sửa: chỉ nối font khi font thiếu chữ. Nhưng Proton 10 của app cần Wine Mono bản khác 9.3.1, nên chưa
    chuyển game .NET sang được.
- **Sửa: `mlang.dll` của AGVN, đặt cạnh file chạy của game.**
  - Nguồn `app/src/main/cpp/agvn/mlang-fontlink.c`, build bằng `scripts/agvn/mlang/build-mlang.sh` ra
    `agvn-mlang32.dll`, `agvn-mlang64.dll`.
  - Những gì nó sửa:
    - Đoạn chữ không bảng mã nào có thì giữ font của game.
    - Bảng mã của một chữ chỉ gồm những bảng mã thật sự có chữ đó.
    - `MapFont` không tìm được font thì trả lại font của game.
    - Font không khai bảng mã nào được coi như có đủ mọi bảng mã.
  - Chữ thuộc bảng mã mà font không có (chữ Nhật trong font Latin) vẫn được nối font như Wine làm.
  - Mọi hàm khác chuyển cho `mlang.dll` của Wine trong thư mục hệ thống.
- **Lúc nào áp:** nút "Sửa lỗi vẽ chữ Việt của .NET" trong "Tự sửa lỗi", ở mục mới "Game .NET bị lỗi và tự tắt"
  (`dotnet-crash`).
  - Mục này hiện khi exe là chương trình .NET và game văng. "Văng" là có báo cáo crash của Wine, hoặc mã thoát 0xC…
    do `agvn-winhandler.exe` báo. Trước đây mã thoát chỉ được ghi vào `su-kien.txt`, "Tự sửa lỗi" chưa đọc tới, nên game
    văng mà Wine im lặng bị xem như tự tắt.
  - Nút là một cài đặt của game (`agvnMlang`). Mỗi lần mở game: đang bật thì app đặt file, đã tắt thì app gỡ file của
    AGVN. "Vẫn còn lỗi" trả cài đặt cũ như mọi nút khác.
  - Game có `mlang.dll` riêng thì app không đụng tới, và cũng không hiện nút.
  - File 32-bit hay 64-bit chọn theo cách Wine chạy exe (`AgvnClrHeader`). Exe PE32 "AnyCPU" chạy 64-bit.
- **Chưa làm:** bật sẵn cho mọi game .NET.
  - Bản sửa không làm game đang chạy tốt chạy kém đi. Nhưng đây là một DLL mới, nên chỉ đưa ra khi lỗi đã hiện.
  - Thử máy đạt thì có thể bật mặc định.
- **Test:**
  - `scripts/agvn/mlang/run-test.sh`: 17 bước, so với `mlang.dll` của Wine. Bản 64-bit đạt hết trong Wine 9.0. Bản 32-bit
    build được nhưng chưa chạy thử, vì máy build không có Wine 32-bit.
  - `AgvnClrHeaderTest`, `AgvnGameEndTest`, `AgvnDoctorTest.aDotNetGameThatEndedWithACrashCode`.
- **Thử máy:**
  1. Game .NET của báo cáo, bỏ `mlang.dll` riêng của game. Lần mở đầu văng, "Tự sửa lỗi" hiện "Game .NET bị lỗi và tự tắt".
  2. Bấm nút rồi mở lại: menu và thoại Việt hiện đủ. `su-kien.txt` có "đã đặt mlang.dll của AGVN".
  3. Chọn "Vẫn còn lỗi": lần mở sau file đã được gỡ.

### Lỗi 2: `dllOverrides` và `env` của `agvn-profile.json`

- Từ bản 0.1.81, mỗi lần mở game app đọc lại `env` và `dllOverrides` (báo cáo viết trên 0.1.77).
- Còn một chỗ sai: `"mlang": "d"` bị coi là sai luật, nên cả `env` cũng không được áp. Nay app nhận `"d"`,
  `"disabled"` và `""` để tắt DLL. Wine đọc giá trị không có n hay b là tắt. Bản Python (`agvn_profile_lib.py`) theo cùng
  luật.
- `moi-truong.txt`:
  - Biến nào lấy từ profile thì có thêm `<- agvn-profile.json: …`.
  - Có dòng `# agvn-profile.json (env, dllOverrides) cho game: …`.
- Profile thắng mặc định của app: `WINEDEBUG` của app đặt trước, `env` của game đặt sau.
  - Vì vậy bật `+seh` theo từng game bằng profile được (Lỗi 5).

### Lỗi 8: lớp phủ nuốt chạm

- **Bảng thông số:**
  - Chạm nhanh lên bảng FPS/CPU giờ đi xuống game ở dưới, thành một cú bấm 60 ms (`AgvnTapThrough`).
  - Kéo để dời bảng, như cũ.
  - Muốn đổi dọc/ngang thì giữ ngón 0,5 s.
- **Cụm mũi tên:** profile đặt `"controls": "vn"` hoặc `"mouse"` (không có mũi tên), hoặc người chơi tắt phím ảo.

### Chưa sửa, cần thêm nhật ký

- **Lỗi 6 (lệch chạm):**
  - "Hình phủ kín màn" nghĩa là "Vừa màn hình" đã vẽ cửa sổ game to ra. Chỉ một khung nhỏ so với màn hình mới được vẽ
    như vậy, nên màn hình ảo lúc đó lớn hơn 1520×861, nhiều khả năng là 1920×1080. Khớp với việc Wine báo 1920×1080.
  - Chạm kẹp ở góc trên-trái vùng trong của cửa sổ, ở cả hai chế độ chạm. Rất có thể game giữ con trỏ trong cửa sổ của nó,
    rồi đọc vị trí con trỏ theo màn hình mà dùng như vị trí trong cửa sổ. Khi đó chỉ cửa sổ nằm ở (0,0) mới đúng, khớp
    với điều người làm game đã thử.
  - `su-kien.txt` nay ghi cả vị trí: "Khung game … tại (x,y) trên màn hình …". Cần gói nhật ký của bản game chưa dời cửa
    sổ để chắc. Nếu đúng vậy, app có thể dời cửa sổ về (0,0) khi bật "Vừa màn hình".
- **Lỗi 3 và 7 (mất tiêu điểm, phím ảo không tới):**
  - App mở bàn phím Android không đổi cửa sổ được chọn trong Wine.
  - Dòng "Game có ô nhập chữ" hiện vì trong game có một ô nhập chữ của Windows đang được chọn. Ô đó giữ phím, còn chuột
    vẫn tới cửa sổ dưới ngón tay. Một cú chạm chọn lại cửa sổ game.
  - Cần nhật ký để biết ô đó thuộc cửa sổ nào trước khi app tự chọn lại cửa sổ game. Chọn sai sẽ cướp phím của ô nhập
    tên.
- **Lỗi 4 (exe AnyCPU):** Wine chạy exe PE32 "AnyCPU" ở 64-bit, như Windows. Trên Wine arm64ec, .NET 64-bit chưa nạp
  được. `AgvnClrHeader` đã nhận ra loại exe này. Chạy nó ở 32-bit cần sửa header của exe hoặc chạy một bản sao, nên để
  bản sau.
- **Lỗi 9 (cụt dấu chữ hoa):** Wine cắt glyph ở mức `usWinAscent` khi GDI+ vẽ. Bản game nâng ascent của font như đã làm.

## Game Ren'Py 7 chạy bằng Windows: thử Chạy nhẹ, ANGLE khi màn đen, nhật ký đúng engine (bản 0.1.87)

Báo cáo ngày 07/11/2026 (POCO, Adreno 830, app 0.1.85), game Ren'Py 7.3.5. Chi tiết về Chạy nhẹ thử: `engine-rieng.md`,
mục "Ren'Py 7 chạy thử trên Ren'Py 8".

- **`renpy-light`, "Thử Chạy nhẹ (Ren'Py 8) cho game Ren'Py 7":**
  - Có ở các lỗi game chậm (`slow*`, `report-slow`), màn đen (`report-black`), văng (`crash`) và tắt ngay khi mở
    (`no-start`); từ 29/12/2026 cả ở `report-crash` và các lỗi đứng hình (`report-freeze`, `deadlock`, `froze-loading`,
    `froze-waiting`, `swapchain-frozen`).
  - Game RPG Maker có `rgss-light` (XP/VX/VX Ace) và `easyrpg-light` (2000/2003) ở cùng những lỗi đó từ 29/12/2026,
    trước nhóm đổi DXVK và driver (`AgvnLightFixesTest`). Trước đây chỉ có khi game văng hoặc không mở được. Hồ sơ ghi
    `"runner": "wine"` thì không nút nào loại này hiện (`AgvnFixes.TO_LIGHT`).
  - Game đã hỏng ở Chạy nhẹ thì bản app đó không mời Chạy nhẹ lại. Dấu là `agvnLightFailed`, ghi mã phiên bản app
    (`AgvnRunMode.markLightFailed`), đặt ở hai chỗ: bấm "Chạy bằng Windows" trong hộp báo lỗi của Chạy nhẹ, và cách
    sửa `run-windows`. Bản app mới mời lại một lần. Đổi sang Windows trong menu của game lúc game không báo lỗi thì
    không có dấu. "Cách chạy" vẫn đổi được. Không có dấu này, thanh "Game đang chạy chậm" đưa game về đúng lỗi cũ sau
    mỗi lần chơi tốt, vì lần chơi tốt xoá danh sách cách đã thử.
  - Chỉ dành cho game Ren'Py 6/7 có thư mục `game/` (`AgvnRenpyPy2.canTry`).
  - Nút đặt cách chạy là `renpy`. "Vẫn còn lỗi" trả lại như cũ.
- **`renpy-angle`, "Ren'Py vẽ bằng ANGLE (Direct3D) thay cho OpenGL":**
  - Game Ren'Py 7.3.5 của báo cáo đen màn với `gl`, hiện với `angle`.
  - Nút đặt `RENPY_RENDERER`: `angle` cho Ren'Py tới 7.3, `angle2` từ 7.4 (đọc `game/script_version.txt`, không có thì
    xem `lib/`).
  - Có ở `report-black`, và thanh "Màn hình đen" hỏi nó trước "Chạy nhẹ" và "Đồng bộ khung hình" cho game Ren'Py. Bấm là
    bắt đầu một lần thử của "Tự sửa lỗi"; không đỡ thì app trả lại và không hỏi nữa.
  - Không bật sẵn: game Ren'Py khác vẫn hiện tốt với OpenGL.
- **Lý do không có Chạy nhẹ:**
  - "Thêm game" ghi "Ren'Py 7 (chạy bằng Windows; Chạy nhẹ chỉ chạy thử)".
  - `su-kien.txt` của mỗi lần chạy bằng Windows có một dòng nói vì sao, và chỗ thử Chạy nhẹ.
- **Nhật ký đúng engine:**
  - `dang-chay.txt` chỉ còn liệt kê log BepInEx và MelonLoader cho game Unity, UE4SS cho game Unreal, cả ba khi chưa rõ
    engine.
  - `Log.txt` của DxLib không còn liệt kê cho Ren'Py (đã có `log.txt` của Ren'Py).
  - Log DXVK vẫn liệt kê: Ren'Py vẽ bằng ANGLE thì qua DXVK.
- **Nhận diện lại (mục 5 của báo cáo):** có từ bản 0.1.75 (`AgvnLightRecheck`).
  - Game chưa có cách chạy riêng được xét lại mỗi lần mở.
  - Game Ren'Py 7 không tự sang Chạy nhẹ, trừ khi profile đặt `"runner": "renpy"`.
- **Test:** `AgvnRenpyPy2Test`, `AgvnDoctorTest` (danh sách nút).
- **Thử máy:**
  1. Game Ren'Py 7.3.5 của báo cáo, đang chạy bằng Windows: "Tự sửa lỗi" → "Game chạy chậm" → "Thử Chạy nhẹ".
  2. Mở lại: game chạy trên Ren'Py 8. `AGVN-Player/renpy/<game>/log.txt` có dòng "AGVN: Ren'Py 6/7 game (Python 2)…".
     File lưu cũ có trong menu Tải.
  3. Chơi qua vài cảnh có menu, màn hình riêng của game, lưu và tải. Đo thời gian tới menu.
  4. "Chạy bằng Windows": bản Windows mở bình thường, file lưu cũ còn nguyên.
  5. Một game Ren'Py 7 khác để màn đen với `gl`: thanh "Màn hình đen" hỏi ANGLE.

## RPG Maker VX Ace "Chạy nhẹ": script gọi hàm Windows qua DL (Rei and the Floating City, bản 0.1.88)

Báo cáo ngày 08/11/2026 (POCO, app 0.1.85). Game có các script "解像度上限突破", "ユニバーサル・マウス",
"エセフルスクリーン", "拡張選択1".

| # | Lỗi | Sửa |
|---|---|---|
| 1 | `DL.dlopen("user32")` luôn báo `can't load` | Trả handle giả. `handle['Hàm']` là một địa chỉ giả, gắn với hàm đó (`agvn_dl_cfunc.rb`). DLL của game được mở trong `rescue` (kể cả `rescue DL::DLError`) vẫn báo lỗi như `Win32API.new`. |
| 2 | Thiếu `DL::CFunc`, `DL::TYPE_LONG` | `CFunc.new(địa chỉ, kiểu).call([...])` gọi đúng bản giả mà `Win32API.new` cho. Hàm không có bản giả trả 0 và được ghi vào `tim-tep.txt`. |
| 3 | Thiếu `DL::CPtr[...]` | Tạo vùng nhớ chứa chuỗi + `\0`. Bản giả đọc nó như chuỗi. |
| 4 | `File.basename("System\RGSS301.dll")` không tách `\`, nên script không định nghĩa `Graphics::PlaneSpeedUp` | `basename`, `dirname`, `extname`, `split` hiểu `\` như Ruby trên Windows (`agvn_ruby19.rb`). `GetPrivateProfileString` qua `CFunc` cũng trả đúng giá trị trong `Game.ini`. |
| 5 | `InputMouse::WindowHandle` chưa định nghĩa | `CAMouse` giả: `GetWindowHandle` trả 42 (cửa sổ game, như `FindWindow`), `GetWheelDelta`, `DisposeHook`, `RegenerationHook` trả 0 (`agvn_win32_mouse.rb`). |
| 6 | `ShowCursor` trả 1/0 nên vòng `while ShowCursor(0) >= 0` không dừng | Trả đúng bộ đếm như Windows. |
| 7 | `nil.to_s.clone.gsub!` báo `FrozenError` | `nil`, `true`, `false` `.to_s` trả chuỗi mới, như Ruby 1.9. |
| 8 | `Win32API.new(...).freeze` rồi `call` báo `can't modify frozen MiniFFI` | Không còn ghi gì lên đối tượng khi gọi. |
| 10 | `GetWindowLong`, `MultiByteToWideChar` trả 0 | Bản giả: kiểu cửa sổ có thanh tiêu đề; đổi chữ giữa bảng mã (0 và 932 là Shift_JIS, 65001 là UTF-8) và UTF-16 (`agvn_win32_text.rb`). |

- **Chưa làm:**
  - `tktk_bitmap` (`ClipMask`, `blur`, `mosaic`): làm ngày 29/12/2026 (`agvn_images.rb`, xem `engine-rieng.md`, đợt 3).
  - Lỗi 9: app chuyển sang Wine sau khi mkxp-z văng, rồi kẹt vì `No access to memory location` (`RGSS301.dll` trong bộ
    nhớ chung, mục `dll-no-access`). Sửa được các lỗi 1–8 thì game không văng tới bước đó.
  - Lỗi 11: chạm bằng `adb input tap`. Lệnh này nhấn và nhả gần như cùng lúc, nên cần thử bằng tay.
- **Quy tắc "có `rescue` thì báo lỗi"** vẫn giữ: Lona RPG cần nó cho bộ đổi màu. Với `CAMouse`, bản giả có trước nên
  quy tắc không áp. DLL nào khác cũng cần hằng sau `rescue` thì thêm bản giả cho DLL đó.
- **Test:**
  - `ruby scripts/agvn/mkxp-z/test-agvn-dl-cfunc.rb`: script dựng theo dạng của Rei.
  - Các test cũ (`test-agvn-dl-input.rb` của Lona RPG, `test-agvn-win32.rb` của Khas) vẫn qua.
- **Thử máy:** bản gốc chưa vá của Rei (script 142, 145 nguyên bản):
  1. Mở game, vào được màn tiêu đề, không có hộp lỗi.
  2. Ván mới, menu, chuyển bản đồ, trận đánh, màn Trạng thái và Lưu/Tải không văng.
  3. Không treo khi script ẩn con trỏ.
  4. Lona RPG và game có Khas vẫn chạy như trước.

## Ngôn ngữ của app (bản 0.1.88)

Anh Sơn yêu cầu ngày 08/11/2026: thêm tiếng Anh, Thái, Indonesia, Filipino, Trung Quốc.

- **Lần mở app đầu tiên:** màn chọn ngôn ngữ (`AgvnLanguageActivity`, sau `SplashActivity`). Mỗi nút có cờ và tên
  ngôn ngữ viết bằng chính ngôn ngữ đó, nút cuối là "📱" và ngôn ngữ của máy. Chọn xong mới vào màn chính. Người đã
  dùng bản cũ cũng gặp màn này một lần.
- **Cờ ở góc trên bên trái màn chính** (`AgvnLanguageFlag`): cờ của ngôn ngữ đang dùng (🇻🇳 🇬🇧 🇹🇭 🇮🇩 🇵🇭 🇨🇳, theo máy
  thì 🌐). Chạm vào cờ là mở bảng chọn ngôn ngữ. Màn ngang (`LandscapeMainNavigation`) cũng có cờ, trước tên app.
- **Chọn:** Cài đặt → "Ngôn ngữ · Language" (`AgvnLanguage`).
  - Các lựa chọn: Tiếng Việt, English, ไทย, Bahasa Indonesia, Filipino, 简体中文, và "Theo ngôn ngữ của máy".
  - Mặc định là tiếng Việt, dù máy để tiếng gì: nhiều người chơi Việt để máy tiếng Anh. Muốn mặc định theo máy thì đổi
    `AgvnLanguage.picked`.
- **Cách áp:** mọi activity, và cả app, nhận ngôn ngữ trong `attachBaseContext`. Nhờ vậy xoay màn hình không đổi ngôn
  ngữ, và các màn "Chạy nhẹ" (tiến trình riêng) cũng theo.
  - Mã thư mục: `values-en`, `values-th`, `values-in` (mã cũ Android dùng cho Indonesia), `values-tl` (Filipino; máy để
    `fil` được đổi sang `tl`), `values-zh-rCN`.
- **"Tự sửa lỗi":** tiêu đề và nguyên nhân đọc từ `assets/agvn/game-problems-<en|th|in|tl|zh>.json`, đè lên bản tiếng
  Việt. Mục nào thiếu thì giữ tiếng Việt.
- **Đã dịch:** `strings.xml`, `agvn_strings.xml`, `agvn_repair_strings.xml`, `agvn_guide_strings.xml`,
  `agvn_update_strings.xml`, các mảng có chữ của `arrays.xml`, `agvn_ui_strings.xml`, và 78 mục "Tự sửa lỗi".
  Các mảng chỉ có giá trị kỹ thuật (độ phân giải, tên driver) để nguyên.
- **Thuật ngữ:**

  | Tiếng Việt | English | ไทย | Indonesia | Filipino | 中文 |
  |---|---|---|---|---|---|
  | Chạy nhẹ | Lite Run | โหมดเบา | Mode Ringan | Magaang Takbo | 轻量运行 |
  | Chạy bằng Windows | Run with Windows | รันด้วย Windows | Jalankan dengan Windows | Patakbuhin sa Windows | 用 Windows 运行 |
  | Tự sửa lỗi | Auto Fix | แก้ปัญหาอัตโนมัติ | Perbaikan Otomatis | Kusang Ayos | 自动修复 |
  | Gửi nhật ký | Send logs | ส่งล็อก | Kirim log | Ipadala ang logs | 发送日志 |
  | Đồ họa | Graphics | กราฟิก | Grafis | Graphics | 画质 |
  | Môi trường chạy | Environment | สภาพแวดล้อม | Lingkungan | Environment | 运行环境 |

- **Kiểm:**
  - `python3 tools/agvn/check_translations.py`: tên chuỗi, `%1$s`, dấu `\'`, số mục của mảng, `{placeholder}`.
  - `AgvnLanguageTest`: mỗi ngôn ngữ dịch đủ 78 mục "Tự sửa lỗi" và giữ đúng chỗ điền.
  - Bản dịch do máy làm, chưa có người bản ngữ đọc lại. 100 câu cần đọc trước: [`cau-quan-trong`](./cau-quan-trong/README.md).
- **Chữ trong mã, đã tách ra file chuỗi và dịch:** `values*/agvn_ui_<vùng>_strings.xml`.
  - `library`: thư viện, chi tiết game, sửa lối tắt, sao lưu save.
  - `container`: môi trường chạy.
  - `app`: Cài đặt, màn chào lần đầu, quản lý file, thanh bên trong game, các bảng chọn.
  - `agvn1`, `agvn2`: các màn của AGVN, như hộp lỗi game HTML, thanh "Chạy nhẹ", thanh phim, cập nhật, giấy phép
    (`licenses-<lang>.html`).
  - `layout`: chữ viết thẳng trong layout XML.
  - Chữ mà mã còn so sánh (giá trị lưu, tên mục để tra) vẫn là khoá tiếng Việt; chỉ chữ hiện ra là dịch. Ví dụ: "Driver
    đồ họa", "Phiên bản driver", nhóm của "Cài đặt game".
- **Nút "?" giải thích cài đặt** (`AgvnSettingHelp`): `setting-help-<en|th|in|tl|zh>.txt`, đủ 113 mục, cùng khoá
  tiếng Việt với `setting-help.txt`. Tên mục đang hiện (đã dịch) được đổi ngược về khoá tiếng Việt
  (`AgvnStringKeys.toVietnamese`, đọc mọi `R.string`), nên tra đúng mục ở mọi ngôn ngữ.
- **Còn tiếng Việt:**
  - Nhật ký cho nhà phát triển (`su-kien.txt`, `tom-tat.txt`…).
  - Vài câu do lớp Java thuần (không có Context, có test JVM) dựng: lỗi kiểm `agvn-profile.json` (`AgvnProfileValidator`),
    mô tả mã lỗi trong nguyên nhân "Tự sửa lỗi" (`{crash}`: `AgvnCrashScan`, `AgvnExitReason`, `AgvnGameEnd`), lỗi sao
    lưu save (`GameSaveManager`), chữ " (siêu nhẹ)" thêm vào tên game.
- **Thử máy:**
  1. Cài đặt → "Ngôn ngữ · Language" → English: màn chính, Cài đặt, thêm game, "Tự sửa lỗi" hiện tiếng Anh.
  2. Xoay máy: vẫn tiếng Anh.
  3. Mở một game "Chạy nhẹ": thanh và menu trong game hiện tiếng Anh.
  4. Đổi lại "Tiếng Việt" và thử "Theo ngôn ngữ của máy" với máy để tiếng Thái.
  5. Xoá dữ liệu app (hoặc cài mới), mở app: màn chọn ngôn ngữ hiện trước. Chọn "ไทย": màn chính tiếng Thái, góc trái
     trên có cờ 🇹🇭. Chạm cờ, chọn "English": màn chính đổi sang tiếng Anh, cờ 🇬🇧.
  6. Tiếng Anh: Cài đặt → nút "?" cạnh một mục: lời giải thích tiếng Anh. Mở sửa game, môi trường chạy, quản lý file,
     thanh bên trong game: không còn chữ tiếng Việt.

## Bàn phím cho ô nhập chữ game tự vẽ (bản 0.1.88)

Anh Sơn báo ngày 08/11/2026: app vẫn không tự mở bàn phím ở chỗ game cần nhập chữ.

- **Vì sao:** từ bản 0.1.71, app chỉ tự mở bàn phím khi game có con trỏ nhập chữ (caret) của Windows, như ô nhập của
  Windows. Ô do game tự vẽ thì không có con trỏ đó, nên app không biết. Ví dụ: ô tên của Ren'Py chạy bằng Windows, ô
  của game SDL, `InputField` của Unity, ô của Unreal và Godot.
- **Dấu hiệu dùng được:** khi một ô tự vẽ nhận focus, các engine này bật bộ gõ (IME) cho cửa sổ game. Khi ô mất focus,
  chúng tắt nó: cửa sổ có input context (`ImmAssociateContext`) hoặc không. SDL làm vậy ở `SDL_StartTextInput` và
  `SDL_StopTextInput`, nên Ren'Py làm vậy mỗi khi màn có ô `renpy.input`.
  - Wine (9 và 10) ghi input context của cửa sổ đang có focus vào 4 byte đầu của cửa sổ "Wine IME" của luồng đó
    (`set_ime_ui_window_himc` trong imm32). Tiến trình khác đọc được bằng `GetWindowLongW`.
- **Sửa (`agvn-winhandler.exe` 5, `winhandler.c`):**
  - Bit 2 của `RC_AGVN_STATE` (`AGVN_STATE_TEXT_INPUT`): cửa sổ có focus của game vừa có input context, sau khi đã không
    có suốt ít nhất 1 giây.
  - Game không bao giờ tắt bộ gõ thì không bao giờ được báo. Phần lớn game như vậy: SDL bật sẵn từ đầu. Cũng không báo
    khi focus sang cửa sổ khác (một hộp thoại có sẵn input context), hoặc khi bộ gõ chỉ bật chớp nhoáng (0,1 giây).
  - App (`AgvnMouseLook.TYPING`, `AgvnCaretKeyboard`) mở bàn phím khi có bit này, như với con trỏ nhập chữ, và đóng khi
    ô mất focus, nếu chính app đã mở.
  - Bàn phím mở 2 lần liền cho ô game tự vẽ mà người chơi không gõ gì (cả Enter): game bật bộ gõ vì việc khác. App thôi
    tự mở cho các ô ấy, và sau bản 0.1.148 nhớ theo game (`agvnKeyboardUnused`), các lần chơi sau cũng không mở. [⌨] vẫn
    mở được; gõ vào ô đó thì app lại tự mở. Con trỏ nhập chữ của Windows thì vẫn mở như cũ.
  - Game bật bộ gõ khi chưa có hình (cửa sổ còn một màu, từ lúc mở chưa hiện hình nào): bàn phím chờ có hình mới lên, nếu
    ô vẫn còn (sau bản 0.1.148, `AgvnBlackScreen.blank`). Khung hình mà app không đọc được thì coi là đã có hình.
  - `su-kien.txt`: "Game bật nhập chữ cho ô nó tự vẽ (Ren'Py, SDL, Unity, Godot): mở bàn phím". Khi chờ hình: "Game bật
    nhập chữ khi chưa có hình…". Khi thôi tự mở: "Game bật nhập chữ cho ô nó tự vẽ: không tự mở bàn phím…".
- **Kiểm trên PC:**
  - `scripts/agvn/winhandler/test/run-typing-test.sh` (Wine 9.0): `typer.c` tắt rồi bật bộ gõ như SDL, nháy 0,1 giây,
    rồi đưa focus sang cửa sổ khác. Kết quả: `STATE 4` từ 4,6 tới 7,2 giây, đúng lúc bộ gõ bật, và không lúc nào khác.
  - Chạy thử với SDL2 2.28.1 thật qua `agvn-winhandler.exe`: `STATE 4` từ 6,3 tới 9,2 giây, đúng khoảng
    `SDL_StartTextInput` … `SDL_StopTextInput`.
  - `run-test.sh` (khoá chuột, ô nhập của Windows) vẫn ra như cũ.
  - Chưa thử game 32-bit: Wine trên PC không chạy được 32-bit. Đọc qua wineserver nên hai bên khác bit vẫn đọc được.
- **Game không qua Wine:**
  - Ren'Py "Chạy nhẹ" mở bàn phím bằng SDL của Android khi có ô `renpy.input` (Ren'Py gọi `start_text_input`).
  - Godot "Chạy nhẹ" dùng bàn phím ảo của chính Godot.
  - Game HTML dùng `AgvnPageKeyboard`.
  - Không đổi gì ở đây.
- **Thử máy:**
  1. Game Ren'Py chạy bằng Windows có màn đặt tên: tới màn đó, bàn phím tự lên. Gõ tên, Enter: bàn phím xuống.
  2. Game Unity hoặc Godot có ô nhập chữ: chạm vào ô, bàn phím lên. Ra khỏi ô, bàn phím xuống.
  3. Game không có ô nhập chữ: chơi 5 phút, bàn phím không tự lên lần nào.
  4. Gửi nhật ký, `su-kien.txt` có dòng "Game bật nhập chữ cho ô nó tự vẽ".

## Kéo ngón tay xoay camera: không click, không quay ngoắt về phía ngón tay (bản 0.1.89)

Anh Sơn báo ngày 08/11/2026: ở game 3D, lần bấm đầu app tính là một cú click, rồi nhân vật quay mặt về hướng ngón
tay. Anh cần nhấn và kéo để đổi hướng.

- **Vì sao quay ngoắt:**
  - App biết game giữ chuột (camera xoay theo chuột) theo một trong hai cách (sau bản 0.1.148 có thêm cách thứ ba: Wine
    dời cửa sổ kẹp của nó tới điểm giữ chuột, `AgvnWineClip`):
    - `agvn-winhandler.exe` báo con trỏ bị ẩn và bị kẹp lại (Unity `CursorLockMode.Locked`).
    - Game đặt con trỏ về một điểm nhiều lần liền (`AgvnMouseLook.warped`).
  - Với cách thứ hai, game chỉ đặt lại con trỏ sau một lần chuột di chuyển. Ngón tay dừng quá 1 giây là app thôi coi
    game đang giữ chuột.
  - Lần chạm sau, con trỏ nhảy thẳng tới chỗ ngón tay. Game đọc cú nhảy đó như chuột vừa lia mạnh, nên camera quay về
    phía ngón tay.
- **Vì sao bị click:** ở chế độ chạm như màn hình cảm ứng (`simTouchScreen`, và `touchscreen_toggle`), ngón tay chạm
  xuống là chuột trái được bấm sau 80 ms. Nhấn rồi kéo thành ra kéo trong lúc giữ chuột trái (bắn, đánh, chọn).
- **Sửa (`AgvnMouseLook`, `TouchpadView`):**
  - Game đã đặt con trỏ về một điểm (3 lần liền) thì vẫn được coi là giữ chuột tới khi nó hiện lại con trỏ (mở menu).
    App đọc con trỏ của cửa sổ đang dưới chuột trong X server: con trỏ rỗng mà Wine đặt khi game ẩn con trỏ là
    `Cursor.isVisible() == false`.
  - Trong lúc game giữ chuột, cú bấm của ngón tay chờ (`pressLater`):
    - Ngón tay đi xa hơn 1/40 cạnh ngắn của màn X (khoảng 18 điểm ảnh ở 720p) là kéo: camera xoay, không bấm gì.
    - Nhấc tay khi chưa đi xa như vậy là chạm: chuột trái bấm rồi nhả (`takePress`), giữ đủ 2 khung hình như các cú
      click khác.
  - Game không giữ chuột (menu, game 2D) thì cú bấm đi ngay như trước. Nút phím ảo "Chuột trái" không đổi.
- **Thử máy:**
  1. Game 3D xoay camera bằng chuột: nhấn và kéo, camera xoay theo, nhân vật không bắn hay đánh.
  2. Dừng tay vài giây rồi nhấn kéo tiếp: camera không quay ngoắt về phía ngón tay.
  3. Chạm nhanh rồi nhấc tay: game nhận một cú click (bắn, tương tác).
  4. Mở menu của game (con trỏ hiện): chạm vào nút menu, nút được bấm đúng chỗ.
  5. Game 2D, visual novel: chạm, kéo vẫn như cũ.

## Ngôn ngữ không đổi được trên POCO F8 Pro (bản 0.1.90)

Anh Sơn báo ngày 09/11/2026 (ảnh, bản 0.1.89): app hiện tiếng Trung, cờ góc trên là 🇨🇳, nhưng dòng "Ngôn ngữ ·
Language" ghi "Tiếng Việt"; đổi sang ngôn ngữ khác không có tác dụng.

- **Nhận định từ ảnh:** lựa chọn đã lưu là tiếng Việt (`AgvnLanguage.picked`). Nhưng cấu hình của màn hình lại là
  tiếng Trung, vì cờ đọc ngôn ngữ từ `getResources().getConfiguration()`. Vậy `wrap()` (`createConfigurationContext`
  trong `attachBaseContext`) không giữ được ngôn ngữ trên máy này. Chưa có logcat nên chưa biết chính xác chỗ nào ghi
  đè.
- **Hai chỗ có thể gây ra:**
  - `wrap()` chép cả cấu hình lúc mở màn (kích thước, hướng màn hình…) làm cấu hình ghi đè, không chỉ ngôn ngữ.
  - `choose()` gọi `updateConfiguration` trên tài nguyên của app. Các màn có cùng khoá tài nguyên có thể dùng chung
    `ResourcesImpl`, nên lệnh đó có thể đổi ngôn ngữ của cả những màn ấy.
- **Sửa (`AgvnLanguage`):**
  - Android 13 trở lên: lựa chọn cũng thành ngôn ngữ Android dùng cho app (`LocaleManager.setApplicationLocales`;
    "Theo ngôn ngữ của máy" là danh sách rỗng). Android tự áp ngôn ngữ đó cho mọi màn và cho chữ của app, và tự dựng
    lại các màn đang mở.
    - `AgvnApp.onCreate` đồng bộ lại lựa chọn mỗi lần app mở (`sync`). Máy cập nhật từ 0.1.88 hoặc 0.1.89 cũng nhận
      đúng ngôn ngữ đã chọn.
  - `wrap()` chỉ ghi đè ngôn ngữ (`new Configuration()` với `setLocales`). Phần cấu hình còn lại theo máy.
  - Android 13 trở lên không gọi `updateConfiguration` nữa; dưới 13 vẫn gọi như cũ.
  - App không khai `localeConfig`, nên phần cài đặt ngôn ngữ riêng cho app trong máy không liệt kê app. Lựa chọn trong
    app luôn thắng.
- **Thử máy:**
  1. Cài đè 0.1.90, mở app: màn hiện đúng ngôn ngữ dòng "Ngôn ngữ · Language" đang ghi (Tiếng Việt).
  2. Đổi sang English, ไทย, 简体中文, rồi Tiếng Việt: mỗi lần màn chính đổi theo, cờ đổi theo.
  3. Tắt hẳn app rồi mở lại: vẫn ngôn ngữ vừa chọn.
  4. Chọn "Theo ngôn ngữ của máy": app theo ngôn ngữ của máy.
  5. Mở một game: thanh bên trong game theo ngôn ngữ đã chọn.

## Máy nội địa Trung: app mở ra tiếng Trung, không đổi lại được (sau bản 0.1.116)

Anh Sơn báo ngày 02/12/2026: trên các máy bán ở Trung Quốc, app mở lên mặc định tiếng Trung và chọn ngôn ngữ khác
không có tác dụng. Chưa có nhật ký từ máy nào như vậy; phần dưới là suy từ mã và từ lỗi của bản 0.1.89.

- **Vì sao:**
  - Android dưới 13 không có "ngôn ngữ riêng cho app" (`LocaleManager`). Trên các máy đó app chỉ còn `wrap()`, mà
    bản 0.1.89 đã cho thấy ROM kiểu Xiaomi không giữ theo `wrap()`. Rất nhiều máy nội địa Trung chạy Android 10 đến 12.
  - Android 13 trở lên mà ROM không nhận `setApplicationLocales` thì cũng rơi về `wrap()`.
  - Lần mở đầu tiên, trước khi người chơi chọn, app không đặt ngôn ngữ nào với Android, nên các màn theo tiếng của máy.
- **Sửa:**
  - `AgvnLanguage.enforce`: đặt thẳng ngôn ngữ đã chọn lên tài nguyên chữ của một màn, chỉ khi màn đó đang hiện
    ngôn ngữ khác. Máy nào đã theo đúng lựa chọn thì không bị đụng tới.
  - `AgvnLanguageGuard` (đăng ký trong `AgvnApp`): gọi `enforce` cho mọi màn lúc nó được tạo, trước khi nó đọc dòng chữ
    đầu tiên, và mỗi lần nó trở lại trước màn hình. Chữ của chính app cũng được đặt lại mỗi khi cấu hình máy đổi.
  - `sync` chạy cả khi người chơi chưa chọn: app là tiếng Việt ngay từ lần mở đầu, kể cả màn chọn ngôn ngữ.
  - Chọn ngôn ngữ xong, màn đang mở luôn được dựng lại, không chờ Android làm.
- **Thử máy (cần một máy nội địa Trung, máy để tiếng Trung):**
  1. Cài mới, mở app: màn chọn ngôn ngữ hiện, chọn "Tiếng Việt": màn chính, Cài đặt, thêm game đều tiếng Việt.
  2. Bấm cờ góc trên, đổi sang English rồi về Tiếng Việt: mỗi lần màn đổi theo ngay.
  3. Xoay máy, đổi giao diện sáng/tối của máy, rồi quay lại app: vẫn ngôn ngữ đã chọn.
  4. Mở một game Windows và một game "Chạy nhẹ": thanh bên và các hộp thoại theo ngôn ngữ đã chọn.
  5. Máy của anh Sơn (POCO F8 Pro): mọi thứ như trước, không có màn nào nháy lại lúc mở app.

## Game RPG Maker MZ "Chạy nhẹ": `fs.constants`, và JSON không tải được (bản 0.1.90)

Báo cáo ngày 09/11/2026 (bản 0.1.88, máy POCO, RPG Maker MZ chạy không có NW.js).

- **Lỗi 1, `fs` giả lập thiếu `fs.constants`:**
  - Plugin kiểm tra tệp theo cách quen của Node: `fs.accessSync(p, fs.constants.R_OK)` trong `try`.
  - `fs.constants` là `undefined`, nên `fs.constants.R_OK` ném `TypeError` trước khi `accessSync` kịp chạy. `catch` của
    game nuốt lỗi đó, coi như tệp không có. Game báo thiếu ảnh, dữ liệu, thư mục ngôn ngữ dù tệp có đủ.
  - App không ghi `HTML game file missing`, vì game chưa từng gửi yêu cầu tải.
  - **Sửa (`html-compat.js`, mục 15):** thêm `fs.constants` với giá trị của Node: `F_OK 0`, `R_OK 4`, `W_OK 2`,
    `X_OK 1`, `COPYFILE_*`. Thêm cả `fs.F_OK`, `fs.R_OK`, `fs.W_OK`, `fs.X_OK` như Node cũ.
  - `accessSync` vẫn bỏ qua tham số `mode` và gọi `statSync`, nên hiểu cả tệp lẫn thư mục. Tệp không có thì ném lỗi
    `ENOENT`.
- **Lỗi 2, tải JSON trong thư mục con của `data/` thất bại:**
  - Chưa rõ do app hay do game. Chỗ trả tệp (`AgvnHtmlFiles.serve`) trả JSON với mã 200 và `UTF-8`, và tìm lại tên tệp
    không phân biệt hoa thường.
  - **Thêm nhật ký (`html-compat.js`, mục 16):** mỗi trường hợp ghi một dòng vào danh sách cảnh báo của trang trong
    nhật ký, nhiều nhất 20 dòng.
    - Yêu cầu `.json` không có trả lời hoặc nhận mã từ 400 trở lên: `AGVN: data file not loaded (<mã>): <đường dẫn>`.
    - `JSON.parse` thất bại: `AGVN: JSON.parse: <lỗi> in "<60 ký tự đầu>"`. Lỗi vẫn được ném lại như cũ.
  - Các lần đọc thử của chính `fs` giả lập không ghi, vì chúng có thể không tìm thấy tệp mà vẫn đúng.
  - "Tự sửa lỗi" không đọc các dòng này (lỗi kịch bản lấy từ `ERROR`), nên không đưa ra cách sửa sai.
- **Kiểm:** `tools/agvn/tests/html_compat_sim.js`:
  - `fs.constants.R_OK` bằng 4.
  - `accessSync` với một tệp có thật không ném lỗi; với tệp không có thì ném lỗi `ENOENT`.
  - `JSON.parse` hỏng ghi một dòng (hai lần hỏng giống nhau vẫn một dòng) và vẫn ném `SyntaxError`.
- **Thử máy:**
  1. Mở lại game đó bằng "Chạy nhẹ": ảnh, dữ liệu và chữ nạp đúng.
  2. Nếu còn lỗi tải JSON: "Gửi nhật ký", tìm dòng `AGVN: data file not loaded` hoặc `AGVN: JSON.parse`.

## Game tự tắt khi vừa mở phim: Tự sửa lỗi nhận ra và đề nghị Wine mới (bản 0.1.91)

Nhật ký ngày 10/11/2026: Demonion II (bản Việt hoá). Máy Xiaomi 2510DPC44G (Snapdragon 8 Elite), app 0.1.63, Proton 9
arm64ec, FEXCore 2601. Người chơi báo "game chơi đến đây là văng".

- **Đọc nhật ký:**
  - Game 32-bit, phát phim WMV bằng `wmvcore` (`movies.gxp`). Phim chạy qua winegstreamer của Wine.
  - Cả 5 lần mở đều kết thúc ngay sau khi Wine bắt đầu một phim. Dòng cuối của Wine luôn là các dòng GStreamer:
    `wg_parser.c … Ignoring "stream-start" event`. Sau đó không có dòng nào.
  - Ở lần dài nhất: 17:10:29.852 game nạp `winegstreamer.dll`, 17:10:30.024 là dòng phim cuối. 17:10:30.076 app mất kết
    nối với game. 17:10:31.8 phiên kết thúc.
  - Không có dòng nào báo văng, vì bản 0.1.63 tắt gần hết nhật ký lỗi của Wine. App chưa biết mã thoát của game
    (`agvn-winhandler.exe` báo mã thoát từ bản 0.1.74).
  - Lần chơi 2 phút 40 giây bị tính là "lần chạy tốt" (`AgvnEvidence.good`: trên 60 giây và không thấy văng). Vì vậy
    Tự sửa lỗi không hỏi gì, và còn giữ cấu hình đó làm cấu hình tốt.
- **Sửa (`AgvnMovieEnd`, `movie-end`, vấn đề `movie-crash`):**
  - App ghi lúc Wine in dòng phim cuối cùng: dòng của winegstreamer (`WINE wg_parser.c:…`, `wg_source.c`, …), đọc
    từ đầu ra của Wine như `AgvnMovieWatch`, dù bật hay tắt nhật ký.
  - Game tự tắt (không phải người chơi thoát, không phải Android tắt) trong vòng 5 giây sau dòng đó thì là tắt vì phim.
    Phải có thêm một trong ba điều: Wine báo văng, `agvn-winhandler.exe` báo mã văng, hoặc không có mã thoát. Game tự
    thoát với mã 0 hay mã riêng của nó sau phim cuối thì không tính.
  - Lần đó không tính là lần chạy tốt. `su-kien.txt` ghi "Game tắt … giây sau khi Wine bắt đầu mở phim".
  - Tự sửa lỗi hiện "Game tự tắt khi vừa mở phim", với các nút:
    - "Chạy bằng Wine mới (Proton 10)": Proton 10 đọc được nhiều loại phim WMV hơn Proton 9 (`AgvnWine10`). Nút này
      trước chỉ có cho game Chromium và khi Wine không khởi động.
    - Giả lập ổn định.
    - Wine cũ, cho game đang ở Proton 10.
    - Gửi nhật ký.
  - Vấn đề này đứng trước "Game bị lỗi với cấu hình mới" và "Game bị lỗi": phim là dấu hiệu rõ hơn. Các vấn đề nhận ra
    bằng dòng lỗi cụ thể vẫn đứng trước nó.
- **Chưa biết:** Proton 10 có phát được phim của Demonion II không. Không có tệp phim nên chưa thử được.
- **Test:** `AgvnMovieEndTest` (dòng phim của Proton 9 và 10, dòng không phải phim, phiên mới). `AgvnDoctorTest`:
  - Nhật ký Demonion II ra `movie-crash`, kể cả khi có mã văng.
  - Mã thoát 0, phim từ 8 giây trước, hoặc người chơi tự thoát: không ra.
- **Thử máy:**
  1. Cập nhật app lên bản mới nhất. Mở Demonion II tới chỗ phim.
  2. Nếu game tắt: Tự sửa lỗi hiện "Game tự tắt khi vừa mở phim". Bấm "Chạy bằng Wine mới (Proton 10)" (lần đầu app cài
     Wine mới, khoảng một phút). Mở lại tới chỗ phim.
  3. Hồi quy: game có phim chạy bình thường (một game Unity có video, một game KiriKiri) không bị hỏi gì khi thoát.

## App văng khi gõ chữ hoa hay chữ có dấu vào game Windows (bản 0.1.91)

Báo cáo ngày 11/11/2026: Sexpatch (Unity 6000.3, ô tên hồ sơ `TMP_InputField`). POCO 2510DPC44G, app 0.1.88. Bàn phím
Android hiện lên, gõ ký tự đầu tiên thì cả app văng:
`ArrayIndexOutOfBoundsException: length=248; index=-268 at Keyboard.hasKeysym`, từ `AgvnWinTyping` →
`XServer.agvnTypeKey`.

- **Vì sao:**
  - Từ bản 0.1.79, mọi ký tự không có phím riêng (chữ hoa, chữ có dấu, dấu câu) đi trên phím dự phòng
    `AgvnWinKeys.SPARE` = 130, với keysym của ký tự.
  - Trong Java, `(byte) 130` là −126. `Keyboard.hasKeysym` và `setKeysyms` tính chỉ số `(keycode − 8) × 2` theo số có
    dấu, ra −268, nên văng ngay trên luồng chính.
  - Chữ thường a–z, số và dấu cách có phím riêng nên không văng. Vì vậy lỗi lọt qua lần thử bản 0.1.79.
  - `KeyboardRequests.getKeyboardMapping` có cùng lỗi dấu, khi một chương trình X hỏi bảng phím từ một mã phím trên 127.
- **Sửa:**
  - `Keyboard.keysymIndex`: chỉ số tính từ mã phím không dấu (`keycode & 0xFF`). Mã phím ngoài 8…131 (bảng keysym
    của X server chỉ có tới đó) thì không có chỗ: `hasKeysym` trả false, `setKeysyms` bỏ qua.
  - `getKeyboardMapping` đọc mã phím không dấu và không đọc ngoài bảng.
  - `XServer.agvnTypeKey` bắt lỗi khi nhấn phím. Ký tự hỏng bị bỏ, app và game chạy tiếp, `su-kien.txt` ghi
    "Bàn phím Android: ký tự U+… không gửi được vào game".
- **Kiểm chứng trên Wine 9.0 (máy cloud, Xvfb):**
  - Cùng cách gửi (đổi keysym của một phím trống thành keysym Unicode của ký tự, báo MappingNotify, rồi nhấn phím),
    bằng `xdotool type`, vào ô EDIT của một chương trình Windows.
  - Wine nhận đúng "aĐạo ăn ư", kể cả khi `LC_ALL` rỗng như trong app.
  - "Ê" thành "ê" là do `xdotool` chỉ đặt một cột keysym. App đặt cả hai cột như nhau, nên Xlib giữ chữ hoa.
- **Test:** `AgvnWinKeysTest.theSpareKeyHasItsPlaceInTheXServersKeysyms` (130 → 244, 8 → 0, 131 → 246, 132, 255 và 7
  → không có chỗ).
- **Thử máy:**
  1. Sexpatch, ô tên hồ sơ: gõ "a", "A", "1", "đ", "ê", "ư", "ơ", "ấ", "ệ", dán một chuỗi tiếng Việt. App không văng,
     chữ hiện đúng trong ô.
  2. Một ô nhập tên của game RPG Maker và của Ren'Py chạy bằng Windows: như trên.
  3. Emoji: không văng. Game có thể không hiện được emoji.

## Game RPG Maker MV có plugin đổi tên ô save: Tiếp tục tắt, màn Tải không chọn được ô nào (bản 0.1.92)

Báo cáo ngày 11/11/2026: game MV bản PC, chạy bằng "Chạy nhẹ". POCO 2510DPC44G, app 0.1.88. Lưu được, tệp
`www/save/fileN.rpgsave` và `global.rpgsave` ghi đúng. Mở lại thì "Tiếp tục" mờ, màn Tải hiện các ô nhưng ô nào cũng
mờ, kể cả save vừa tạo trên máy. Trên PC (NW.js) thì tải được. Không có lỗi JS nào.

- **Vì sao (`rpg_managers.js` của MV):**
  - `DataManager.isThisGameFile` trên PC (`StorageManager.isLocalMode()` đúng) chỉ cần ô có trong `global.rpgsave`.
  - Trong trình duyệt (`isLocalMode()` sai, như trong app, vì `process` của app không phải NW.js) nó còn đòi
    `title === $dataSystem.gameTitle`.
  - Game có plugin đặt tên ô theo bản đồ, ngày hay chương (`DataManager.makeSavefileInfo` gán `info.title`,
    AutoSaveTitle và nhiều plugin màn Lưu). Vì vậy ô nào cũng bị coi là của game khác:
    - `isAnySavefileExists()` sai, nên "Tiếp tục" tắt.
    - `Window_SavefileList.isEnabled` sai, nên mọi ô mờ.
  - Mục 6 của `html-compat.js` (bản 0.1.24) đã đưa save ra tệp như bản PC. Nhưng nhận ô thì vẫn theo luật của trình
    duyệt.
- **Sửa (`pcSlots` trong `html-compat.js`):**
  - Khi save của MV là tệp (`mvSaves` chạy, thư mục ghi được), `isThisGameFile` hỏi hàm của engine trước. Hàm đó
    trả sai thì ô vẫn là của game nếu `global.rpgsave` có ô đó với đúng `globalId` của game. Đây là luật của NW.js,
    không so tên ô.
  - Plugin nào tự đè `isThisGameFile` thì vẫn giữ luật của nó. Hàm được bọc lại lúc game bắt đầu
    (`SceneManager.run`), phòng plugin thay hàm sau đó.
  - Save ở bộ nhớ trình duyệt (thư mục không ghi được) giữ luật của trình duyệt như cũ.
  - MZ không cần sửa: MZ không so tên ô.
  - Save của game khác (`globalId` khác) vẫn bị loại.
- **Test:** `tools/agvn/tests/html_saves_sim.js`, với `DataManager` của MV 1.6 theo luật trình duyệt:
  - Ô tên "Rừng Đen 5/31" có `globalId` đúng: "Tiếp tục" sáng, ô tải được.
  - Ô có `globalId` khác: bị loại. Ô không có: sai.
  - Plugin thay hàm sau đó: luật của nó vẫn còn, ô của game vẫn nhận.
  - Save trong trình duyệt: luật cũ.
  - Với `html-compat.js` của bản 0.1.91, ca này hỏng đúng ở "Continue is lit".
- **Thử máy:**
  1. Game của báo cáo (bỏ phần vá tạm phía game): ván mới, lưu, thoát app, mở lại. "Tiếp tục" sáng, màn Tải chọn
     được ô, tải vào đúng chỗ.
  2. Game MV không đổi tên ô: "Tiếp tục" và màn Tải như trước.
  3. Save chép từ bản Windows của cùng game vào `www/save`: "Tiếp tục" được.

## "Chạy nhẹ": greenworks.js riêng của app cho game dùng Steam, như JoiPlay (bản 0.1.93)

Yêu cầu của anh Sơn ngày 13/11/2026: JoiPlay mang greenworks.js riêng (mã app JoiPlay nhắc thẳng tới tệp này); AGVN
làm như vậy.

- **Trước đây:** trên PC, `require('greenworks')` nạp thư viện Steam (`greenworks-win64.node`), điện thoại không chạy
  được. App có bản giả greenworks và steamworks.js từ 0.1.70, nhưng chỉ cho game Electron (`html-electron.js`). Game
  RPG Maker MV/MZ hay NW.js khác nhận `{}`, và plugin Steam dừng game với `greenworks.init is not a function`, hoặc
  log "[AGVN] app chưa hỗ trợ mô-đun Node: greenworks". Bản giả cũ cũng luôn trả "chưa mở" cho thành tựu.
- **Sửa (`html-steam.js`, nạp cho mọi game trang của "Chạy nhẹ" qua `AgvnHtmlNode`):**
  - `require` trả greenworks giả theo tên hay phần cuối đường dẫn: `greenworks`, `./greenworks.js`,
    `./lib/greenworks-win64.node` (cả `-win32`, `-linux64`, `-osx64`); `steamworks.js` cũng vậy.
  - Steam luôn "đang chạy", người chơi tên "Player", ngôn ngữ `english`.
  - Thành tựu game mở (`activateAchievement`, steamworks `achievement.activate`) được nhớ trong trang (localStorage, theo
    từng game) và ghi "[AGVN] Steam: mở thành tựu …" vào console; hỏi lại thì là "đã mở". Chỉ số (`setStat`) cũng nhớ.
  - Tệp lưu lên Steam Cloud (`saveTextToFile`) nằm trong trang, đọc lại được.
  - Hàm Steam app chưa có thì không làm gì, console ghi tên một lần.
  - Game Electron dùng chung bản này; phần Steam trong `html-electron.js` bỏ đi.
- **Chưa có:** thông báo thành tựu trên màn hình (Steam vẽ lớp phủ của nó, điện thoại không có).
- **Test:** chạy thử bằng Node `html-node-modules.js` + `html-steam.js` + `html-compat.js` (và `html-electron.js`): đủ
  các cách gọi tên, thành tựu nhớ được, Steam Cloud, steamworks.js, game Electron vẫn có `electron` và greenworks.
- **Thử máy:** một game RPG Maker MV có plugin Steam (thường có `greenworks.js` và `lib/greenworks-win64.node` ở thư
  mục game) mở bằng "Chạy nhẹ": game vào được màn tiêu đề; mở một thành tựu rồi thoát và vào lại, game không mở lại
  thành tựu đó lần nữa. Hồi quy: game Electron "Chạy nhẹ" vẫn mở.

## "Chạy nhẹ": SRD_PreloaderCore dừng game lúc khởi động (bản 0.1.94)

Báo cáo ngày 14/11/2026 (ảnh chụp, app 0.1.93): một game RPG Maker MV (gói AGVN, có `AGVN_Splash.js`) dừng ở màn lỗi
`TypeError: Cannot read properties of undefined (reading 'length')` tại `_.preloadImageFolder (SRD_PreloaderCore.js:609)`
← `_.setupImagePreloads` ← `Scene_Boot.start`.

- **Vì sao (anh Sơn chỉ ra):** game đặt "nạp trước toàn bộ ảnh pictures", và plugin chỉ lấy danh sách ảnh trong thư mục
  khi chạy trên NW.js (bản PC). "Chạy nhẹ" cố ý báo không phải NW.js (`Utils.isNwjs()` sai, mục 1 của `html-compat.js`,
  để engine dùng cách lưu của trình duyệt mà app chuyển thành tệp thật), nên danh sách không được tạo và plugin đọc
  `.length` của `undefined`. Lớp "bỏ qua lỗi nhỏ" (mục 2) không cứu được, vì `Scene_Boot.start` chạy lại mỗi khung và
  lỗi lặp quá 60 lần trong 5 giây.
- **Sửa (`html-compat.js` mục 17):** khi script của plugin nạp xong, các hàm `preload…Folder` của `SRD.PreloaderCore`
  được bọc lại: hàm lỗi thì thư mục đó bị bỏ qua, console ghi "[AGVN] SRD_PreloaderCore: bỏ nạp trước thư mục … (chỉ
  chạy trên NW.js)", và phần khởi động còn lại chạy tiếp. Nạp trước chỉ để đỡ chờ: ảnh vẫn được nạp lúc game hiện nó.
- **Thêm, cho trường hợp plugin có gọi `fs`:**
  - `fs.readdirSync` (và `fs.readdir`) của một thư mục app không tìm thấy trả `[]` như trước 0.1.82, kèm cảnh báo trong
    console, không ném `ENOENT` nữa: plugin đọc bằng `fs.readdir(p, cb)` mà không kiểm lỗi sẽ văng đúng như trên.
  - Đường dẫn `/www/…` trong game mà thư mục gốc đã là `www` (plugin tự tính thư mục game từ địa chỉ trang:
    `location.pathname.replace(/(\/www|)\/[^\/]*$/, '/www/')`) được tìm lại không có `/www` (`AgvnHtmlFiles.withoutRootName`,
    cho cả `fs` lẫn tệp tải thường).
- **Test:** `AgvnHtmlFsTest.aWwwPathInAGameWhoseRootIsItsWwwFolder`; chạy thử bằng Node với plugin mô phỏng đúng stack
  trên (thư mục lỗi bị bỏ qua, phần sau vẫn chạy) và các phép kiểm `fs` cũ.
- **Cũng ngày 14/11 (ảnh chụp thứ hai):** màn "Lỗi khi nạp game · Game chưa vào được cảnh đầu · app chưa hỗ trợ mô-đun
  Node: path/posix".
  - `require('path/posix')` (và `path/win32`) nay là `path`.
  - Màn lỗi đó (0.1.82) hiện khi 15 giây sau `load` chưa có cảnh đầu và có lỗi nạp script **hoặc** mô-đun thiếu. Không có
    lỗi script nào thì mô-đun thiếu chỉ là `{}` mà plugin có thể không dùng, và màn lỗi của MV che một game có thể chỉ đang
    nạp chậm. Nay màn lỗi (và lỗi giữ cho "Tự sửa lỗi") chỉ có khi có lỗi script thật; mô-đun thiếu chỉ ghi vào console.
- **Thử máy:** game của ảnh chụp, mở bằng "Chạy nhẹ": qua màn khởi động, vào màn tiêu đề; ảnh trong `img/pictures` vẫn
  hiện khi game dùng tới. Game của ảnh thứ hai: không còn màn "Lỗi khi nạp game"; nếu game vẫn đứng ở màn đen, "Gửi nhật
  ký" sẽ có dòng "[AGVN] game chưa vào cảnh đầu sau 15 giây".

## "Chạy nhẹ": game nạp mã đã biên dịch cho NW.js (evalNWBin) đen màn, màn lỗi nói nhầm "path/posix" (bản 0.1.94)

Báo cáo ngày 14/11/2026 (POCO, Lovey-Dovey Lockdown, RPG Maker MV 1.6, hãng Chimaki, bản PC Việt hoá + cheat; kết luận
từ đọc mã game và mã app, chưa có logcat): màn "Lỗi khi nạp game · Game chưa vào được cảnh đầu · app chưa hỗ trợ mô-đun
Node: path/posix".

- **Vì sao:**
  - `js/main.js` của hãng không gọi thẳng `SceneManager.run(Scene_Boot)`. Nó chờ `loadSpine()`, một Promise gọi
    `nw.Window.get().evalNWBin(null, path.resolve('.', 'js/plugins/ChimakiSpine.bin'))`. `nwWindow` của app không có
    `evalNWBin` → TypeError trong Promise, không có `.catch` → `Scene_Boot` không bao giờ chạy.
  - `path/posix` là đánh lạc hướng: `NekoGakuen_MulitLanguage.js` có `require('path/posix')` nhưng không dùng biến đó.
  - `ChimakiSpine.bin` (1,27 MB, đầu tệp `a4 05 de c0`) là mã V8 do `nwjc` biên dịch cho đúng bản V8 của NW.js đi kèm, chứa
    toàn bộ hệ Spine của game (`$spineManager`, lệnh `C_SPINE …`). WebView không chạy được loại mã này, kể cả khi app có
    `evalNWBin`.
  - Từ bản sửa "màn lỗi chỉ khi có lỗi script" (cũng 0.1.94), lỗi trong Promise không phát sự kiện `error`, nên nếu không
    sửa thêm, game này sẽ đen màn im lặng.
- **Sửa (`html-compat.js` mục 18; chuỗi `agvn_ui_agvn1_html_nw_bin`, 6 ngôn ngữ):**
  - `nw.Window.get().evalNWBin` (và `evalNWBinModule`) ném lỗi có tên tệp. Đó là lỗi màn hình hiện sau 15 giây và lỗi
    giữ cho "Tự sửa lỗi". Sau bản 0.1.148 câu đó chỉ lối đi tiếp: "Game có phần chỉ chạy được trên Windows, Chạy nhẹ
    không mở được. Hãy thử "Chạy bằng Windows". (evalNWBin: js/plugins/ChimakiSpine.bin)". App không tự chuyển sang
    Windows, và chưa ai chạy game này bằng Windows trên điện thoại.
  - Promise bị từ chối mà không ai bắt lúc game nạp (`unhandledrejection`) cũng được tính là lỗi nạp cho màn đó, cho mọi
    game có trình nạp kiểu này.
  - `require('path/posix')` là `path` (đã sửa trước trong 0.1.94).
- **Không làm:** dò trước ở danh sách game (chuỗi `evalNWBin` hay tệp `.bin` đầu `a4 05 de c0`). Màn lỗi đã nói đúng lý
  do ở lần mở đầu, và "Tự sửa lỗi" hỏi lại khi người chơi thoát.
- **Phần của game, không phải của app:** chạy game này trên điện thoại cần một plugin JS thay cho `ChimakiSpine.bin` (viết
  lại `$spineManager` và lệnh `C_SPINE` trên `js/plugins/pixi-spine.js` có sẵn, dữ liệu ở `img/spine/`); chỉ làm khi anh
  Sơn yêu cầu.
- **Test:** chạy thử bằng Node đúng trình nạp của `main.js` (Promise, `evalNWBin`, `require('path/posix')`): màn lỗi ghi
  đúng tên tệp `.bin`, không còn "path/posix", lỗi được giữ cho "Tự sửa lỗi".
- **Thử máy:** Lovey-Dovey Lockdown bằng "Chạy nhẹ": sau khoảng 15 giây màn hình ghi "Game có phần chỉ chạy được trên
  Windows… (evalNWBin: js/plugins/ChimakiSpine.bin)". Rồi "Chạy bằng Windows": xem game có vào được không. Hồi quy: một
  game MV không dùng `evalNWBin` vẫn vào màn tiêu đề như cũ.

## Game RPG Maker VX Ace văng lúc nạp script: biến `@@` trong `class << X` (bản 0.1.95)

Báo cáo ngày 14/11/2026: 7 Girls War v1.02 (Kagura Games, VX Ace), máy POCO.
- **Triệu chứng:** game văng trước màn tiêu đề với
  `Script 'プチスロット' line 112: RuntimeError occurred. class variable access from toplevel`. Cùng thư mục game chạy
  trên PC bình thường.

- **Vì sao:**
  - Script máy xèng của CACAO viết `class << Sound` rồi `@@reel_stop = RPG::SE.new(...)` ngay trong khối đó.
  - Ruby tìm biến lớp `@@` theo lớp bao quanh trong mã, nhưng bỏ qua các khối `class << X`. Khối này lại không nằm
    trong lớp hay module nào, nên Ruby lần ra tới cấp ngoài cùng (toplevel).
  - Ruby 1.9 của RGSS coi đó là biến lớp của `Object`. Từ Ruby 3.0 (mkxp-z dùng Ruby 3.1.3), đọc hay gán biến lớp ở
    cấp ngoài cùng là `RuntimeError`.
- **Sửa (`agvn_ruby19_cvars.rb`, script nạp trước của mkxp-z):**
  - Chỗ chen vào: mkxp-z giải nén mọi script vào `$RGSS_SCRIPTS[i][3]`, chạy các script nạp trước, rồi mới chạy từng
    script của game từ đúng chỗ đó. Vì vậy script nạp trước sửa được mã của game trước khi nó chạy, không cần dựng lại
    mkxp-z.
  - Khối nào được sửa: khối `class << X` bắt đầu ở cột 0, nằm ngoài mọi `class`/`module` (đoán theo thụt lề), và có
    `@@` bên trong.
  - Cách sửa: dòng mở thành `class Object; class << X`, dòng `end` của khối thành `end; end`. Số dòng giữ nguyên, nên
    lỗi về sau vẫn báo đúng dòng.
    - Biến `@@` khi đó là của `Object`, như Ruby 1.9.
    - `class << self` thành `class << TOPLEVEL_BINDING.receiver`, vẫn là `main` như trước.
  - Game đang chạy tốt không bị đổi gì:
    - Chỉ sửa những khối Ruby 3 không chạy được.
    - `class << self` nằm trong một module vẫn giữ nguyên, biến vẫn là của module đó.
    - Không chắc dòng `end` nào đóng khối (thân không thụt lề, heredoc ở cột 0): để nguyên.
    - Mã sau khi sửa không biên dịch được (`RubyVM::InstructionSequence.compile`): để nguyên.
  - `tim-tep.txt`: `Ruby 1.9: @@ trong "class << ..." (script <số> '<tên>', dòng <n>) đọc như trên PC`.
- **Kiểm trên PC (Ruby 3.3):** `ruby scripts/agvn/mkxp-z/test-agvn-ruby19-cvars.rb`.
  - Chưa sửa thì script máy xèng dừng đúng lỗi trên điện thoại.
  - Sửa rồi thì script nạp được, tiếng dừng guồng phát được, và mọi dòng giữ số.
  - Các trường hợp phải để nguyên vẫn nguyên.
- **Chưa làm:** `@@` ở cấp ngoài cùng nằm ngoài khối `class << X` (ngay ở đầu script, trong `def self.x` hay khối `do`
  ở cấp ngoài cùng). Chưa thấy game nào dùng.
- **Thử máy:**
  1. Mở 7 Girls War bản gốc, không vá: vào được màn tiêu đề.
  2. Chơi tới minigame máy xèng: guồng dừng có tiếng.
  3. Gửi nhật ký: `tim-tep.txt` có dòng `Ruby 1.9: @@ trong "class << ..." (script ... 'プチスロット'`.

## Game 32-bit không mở được phim nào: lỗi thunk của Proton 9 (bản 0.1.96)

Báo cáo và nhật ký ngày 16/11/2026: I will purify you (Unity 2022.3.62f2 IL2CPP x86), POCO F8 Pro, app 0.1.93,
proton-9.0-arm64ec, FEXCore.
- **Triệu chứng:** sau splash, game đứng ở màn hình đen. `su-kien.txt`: "Màn hình đen tới giây 80 … không hỏi, game
  đã hiện hình trước đó".

- **Dấu vết:**
  - `Player.log`: `WindowsVideoMedia error 0x80004001 … Creating DXGI DeviceManager` (app chủ ý tắt, xem
    `AgvnMediaFoundation`), rồi `WindowsVideoMedia error 0xc00d36bb … CreateObjectFromByteStream`.
  - Wine: `GStreamer-Base-CRITICAL: gst_type_find_helper_for_data_with_extension: assertion 'data != NULL' failed`, rồi
    `wg_source.c:99:detect_caps_from_data: Failed to detect caps for url …Cheeseburger-CI_Ani.mp4, data 0x0, size
    658352`. Số 658352 là dung lượng cả tệp phim.
  - Bản game đã đổi phim sang WebM/VP8 cũng ra đúng hai dòng đó (`…Cheeseburger-CI_Ani.webm, data 0x0, size 568511`,
    lúc 18:25 và 18:31). Unity vẫn đưa WebM qua Media Foundation trước, nên đổi định dạng không né được lỗi.
- **Nguyên nhân: lỗi trong Proton 9, không phải trong game.**
  - Trên Proton arm64ec, chương trình 32-bit gọi phần 64-bit của Wine qua các "thunk" (`wow64_…` trong
    `dlls/winegstreamer/wg_parser.c`).
  - Hai thunk của trình đọc phim mới (`wg_source.c`) khai thiếu trường:
    - `wow64_wg_source_create` thiếu `file_size`;
    - `wow64_wg_source_push_data` thiếu `offset`.
  - Vì thiếu trường, phần 64-bit đọc lệch: con trỏ dữ liệu lấy từ chỗ đệm (bằng 0), kích thước lấy từ nửa thấp của
    `file_size` (dung lượng tệp). Mã máy của `winegstreamer.so` trong gói app xác nhận: đọc dữ liệu ở vị trí 4 và kích
    thước ở vị trí 8, trong khi chương trình 32-bit đặt chúng ở 16 và 20. Kết quả cũng bị ghi trả về sai chỗ.
  - Vậy trình đọc mới không mở được **phim nào** cho **mọi** chương trình 32-bit. Proton trên Steam không gặp, vì ở đó
    game 32-bit chạy bằng Wine 32-bit, không qua các thunk này.
  - Mọi thunk của trình đọc cũ (`wg_parser`) đều khớp cấu trúc thật (đã so tự động từng cái với `unixlib.h` của nhánh
    `experimental_9.0`). Wine gốc cũng dùng trình đọc này.
- **Sửa (`AgvnMedia32`):**
  - Game có exe 32-bit (PE32, không phải .NET "AnyCPU") chạy trên Proton 9 được đặt `WINE_OLD_MEDIA_SOURCE=1` lúc mở,
    trừ khi biến đó đã được đặt (người chơi đặt `0` thì vẫn giữ cách mới).
  - Không game đang chạy tốt nào bị ảnh hưởng: với game 32-bit, cách mới vốn không mở được phim nào. Game 64-bit giữ
    cách mới. Proton 10 không có trình đọc mới, không đổi gì.
  - `su-kien.txt`: "Game 32-bit trên Proton 9: đọc phim bằng cách cũ của Wine (WINE_OLD_MEDIA_SOURCE=1)…".
  - Trường hợp còn sót (exe mở game là 64-bit nhưng game là 32-bit, hoặc biến đặt `0`): dòng `assertion 'data !=
    NULL' failed` làm thanh "Phim trong game không mở được" hiện ra (`AgvnMovieWatch`), với nút "Chạy lại, đọc phim
    cách cũ". "Tự sửa lỗi" có mục `movie-no-data` cho cùng dòng đó.
- **Về màn hình đen của game này:** nhật ký không có lỗi nào của DXVK hay shader, và khung hình vẫn được đưa lên đều.
  Ở cả bốn lượt thử A/B, phim đều hỏng theo đúng lỗi trên, nên các lượt đó chưa loại được lỗi phim. `Exclusive FS: 1`
  trong log DXVK là dòng có ở mọi game (chế độ "được phép"), không phải dấu hiệu lỗi. Cần thử lại bằng 0.1.96 rồi mới
  kết luận về đường vẽ URP.
- **Thử máy:**
  1. Mở I will purify you (bản gốc, phim H.264): logo hãng phát, game vào màn tiêu đề.
  2. `moi-truong.txt` có `WINE_OLD_MEDIA_SOURCE=1`; `Player.log` không còn `CreateObjectFromByteStream`.
  3. Một game Unity 64-bit có phim: vẫn phát như trước, `moi-truong.txt` không có biến đó.
  4. Game 32-bit không có phim: chạy như trước.

## `args` của agvn-profile.json sửa sau khi thêm game (bản 0.1.96)

Cùng báo cáo: thêm `args` vào `agvn-profile.json` sau khi đã thêm game thì `moi-truong.txt` vẫn ghi "Tham số chạy:
(không có)", trong khi `env` thêm cùng lúc được áp.

- **Vì sao:** `AgvnProfileEnv` chỉ đọc lại `env` và `dllOverrides` mỗi lần mở game. `args` chỉ được chép vào game một
  lần, lúc "Thêm game".
- **Sửa (`AgvnProfileArgs`, gọi từ `AgvnProfileEnv.atLaunch`):** mỗi lần mở game, `args` của profile sửa sau cùng
  cũng được đọc lại.
  - Shortcut ghi `agvnProfileArgs`: những tham số profile đã cho lần trước (`()` nếu không cho tham số nào).
  - Tham số profile cho bây giờ thay đúng phần nó đã cho trước đó; tham số người chơi hay "Tự sửa lỗi" thêm thì giữ.
    Profile không đổi thì không đụng gì, kể cả khi người chơi đã xoá tham số của profile.
  - Game thêm từ trước bản này chưa có ghi nhận đó. App không đoán:
    - Có cả hai bản profile (trong thư mục game và bản sao của app): bản không được sửa sau cùng vẫn giữ tham số lúc
      thêm game, nên app biết profile đổi gì và thay đúng phần đó.
    - Chỉ có một bản: app chỉ thêm tham số của profile khi game chưa có tham số nào. Game đã có tham số thì giữ
      nguyên; muốn áp profile mới thì dùng "Đặt lại" trong "Tự sửa lỗi" hoặc thêm lại game.
  - Tham số có ký tự không an toàn bị từ chối như lúc thêm game (`AgvnProfileValidator.checkArgs`).
  - `su-kien.txt`: "agvn-profile.json (…) đổi args từ khi thêm game, nay áp: …".
- **Thử máy:** thêm `"args": ["-popupwindow"]` vào profile của một game đã thêm, mở game: `moi-truong.txt` ghi
  "Tham số chạy của game: -popupwindow", và lệnh chạy Wine có tham số đó.

## Xoay camera game 3D: độ nhạy, vuốt nhanh, ngón thứ hai, vùng xoay, cần xoay, con quay (bản 0.1.97)

Anh Sơn hỏi ngày 17/11/2026 vì sao xoay góc nhìn ở game 3D khó cực kỳ so với GameHub. App có bảy chỗ cộng lại:

- **Vuốt nhanh không quay:** 80 ms đầu của mỗi cú vuốt bị bỏ (độ trễ chờ cú bấm của `TouchpadView`), lần dời đầu
  cũng không tính. Cú vuốt nhanh chỉ dài 100–150 ms.
- **Không có độ nhạy:** ngón đi 1 điểm ảnh của màn X thì game nhận 1 đơn vị chuột. Vuốt hết bề ngang chỉ được 854 đơn
  vị trên máy yếu (màn X 854×480), 1280 trên máy mạnh: máy càng yếu camera càng chậm. "Tốc độ con trỏ" không áp vào đây.
- **Ngón thứ hai làm camera đứng:** hai ngón gần nhau thành cuộn chuột, xa nhau mà một ngón đứng yên thành bấm chuột
  trái, ba ngón thì không quay.
- **Ngón chạm trúng nút không xoay được:** đè Bắn hay Ngắm rồi kéo chỉ là bắn.
- **App đoán sai thì camera giật:** game xoay camera bằng chuột mà không ẩn, không giữ con trỏ thì mỗi lần chạm con trỏ
  nhảy tới chỗ ngón.
- **Cần xoay thô:** nhanh nhất 600 đơn vị một giây, tốc độ bị làm tròn còn khoảng 10 nấc, nghiêng chéo nhẹ bị kéo về
  hàng ngang hay dọc.
- **Không có con quay, không chỉnh gì được theo game.**

Sửa (`AgvnLook`, `AgvnCamera`, `AgvnCameraSettings`, `AgvnLookControl`, `AgvnGyroLook`, `AgvnCameraDialog`):

- **Vuốt màn hình, khi game giữ chuột** (`AgvnMouseLook.locked`, như trước):
  - Mỗi ngón ngoài phím ảo xoay camera ngay từ lần dời đầu, không chờ 80 ms.
  - Quãng xoay tính theo phần màn hình ngón đã đi: vuốt hết cạnh dài là 2000 đơn vị chuột ở độ nhạy ×1, máy nào cũng
    vậy. Phần lẻ của một đơn vị được giữ cho lần sau, nên vuốt chậm không mất.
  - Hai, ba ngón cùng vuốt đều xoay; không thành cuộn chuột hay bấm chuột.
  - Chạm nhanh vẫn là một cú click (bắn, tương tác). Ngón đã đi quá 1/40 cạnh ngắn màn hình thì không click, kể cả cú
    vuốt xong trước 80 ms.
  - Game không giữ chuột (menu, game 2D, visual novel) thì chạm và kéo như cũ.
- **Cần xoay** (cần gán Mouse Move):
  - Vùng chết tròn, đi chéo đúng hướng ngón.
  - Khi game giữ chuột: nghiêng nhẹ quay chậm và mịn để ngắm, nghiêng hết quay nhanh (1500 đơn vị một giây ở ×1).
  - Khi game hiện con trỏ: tốc độ như cũ, chỉ không mất phần lẻ.
- **Nút kéo để xoay** (ô "Xoay camera khi kéo" trong trình sửa phím, khoá `agvnLook` trong tệp `.icp`): nút vẫn bấm
  phím của nó, và kéo ngón đang đè thì camera xoay theo, như nút bắn của game bắn súng trên điện thoại.
- **Vùng xoay camera** (trackpad có `agvnLook`): kéo trong vùng là xoay camera bằng chuột tương đối, kể cả khi app
  không nhận ra game giữ chuột. Chạm nhanh trong vùng là click đúng chỗ đó, như chạm ra ngoài phím ảo.
- **Bố cục "AGVN · Hành động 3D"** (`agvnLayoutVersion` 2, bản cài sẵn chưa sửa được thay):
  - Thêm vùng xoay camera ở giữa bên phải, phía trên. Vùng mờ hơn phím (độ mờ 0,3).
  - Bắn và Ngắm kéo để xoay được.
  - Test kiểm vùng không đè lên phím nào trên màn 16:9 tới 22:9 và máy tính bảng 4:3.
  - Bố cục người chơi đã sửa thì giữ nguyên; muốn có vùng xoay thì thêm trackpad và đánh dấu ô mới.
- **"Camera 3D" trong thanh bên của game** (dưới "Rung"), lưu riêng từng game trong shortcut (`agvnCamera`):
  - Độ nhạy xoay: ×0,25 tới ×4, dùng cho vuốt, cần xoay, vùng xoay, nút kéo để xoay.
  - Xoay lên xuống so với ngang: ×0,5 tới ×1,5.
  - Nghiêng máy để xoay (con quay), tắt sẵn, và độ nhạy của nó. Xoay máy sang phải thì nhìn sang phải, nghiêng mép trên
    về phía mình thì nhìn lên. Con quay chỉ được đọc khi người chơi bật và màn game đang mở, và chỉ xoay camera khi game
    giữ chuột. Máy không có con quay thì ô này mờ.
  - Chỉnh là có tác dụng ngay trong game. Người chơi đã chỉnh thì `su-kien.txt` ghi "Camera 3D do người chơi chỉnh: …".
- **Không đổi:** chất lượng hình, số khung hình, game không giữ chuột. Không có hộp hỏi mới.
- **Không làm:** chế độ `touchscreen_toggle` của Winlator (ngón số 0 điều khiển chuột) không có chỗ bật nào trong app,
  nên không sửa.
- **Thử máy:**
  1. Game 3D giữ chuột (Romantic Escape): vuốt nhanh một cái, camera quay; vuốt chậm, camera quay mịn.
  2. Đè cần đi bằng ngón trái, vuốt camera bằng ngón phải: vừa đi vừa xoay. Đặt thêm một ngón lên màn hình: camera
     vẫn xoay.
  3. Chạm nhanh: game nhận một cú click. Vuốt nhanh: không click.
  4. Bố cục "Hành động 3D": đè Bắn rồi kéo, vừa bắn vừa xoay; kéo trong vùng xoay, camera xoay; chạm vào vùng lúc ở menu
     game, nút dưới vùng được bấm.
  5. "Camera 3D": kéo độ nhạy lên ×2, vuốt cùng một quãng thì camera quay gấp đôi; tắt game mở lại, độ nhạy còn.
  6. Bật con quay: xoay máy sang phải nhìn sang phải, nghiêng mép trên về phía mình nhìn lên. Hướng nào ngược thì báo
     lại để đảo. Mở menu game (con trỏ hiện): nghiêng máy không làm gì.
  7. Cần xoay: nghiêng nhẹ quay chậm, nghiêng hết quay nhanh, đi chéo không giật.
  8. Game 2D, visual novel, menu có con trỏ: chạm, kéo như cũ.

## Ren'Py 7 (Python 2) dừng ở "leading zeros in decimal integer literals"; sửa lỗi theo từng mục game (bản 0.1.98)

Báo cáo ngày 20/11/2026 (vivo V2352A, Adreno 735, Android 16, app 0.1.97), hai trường hợp.

### 1. Hero Harem Guild: "Parsing the script failed"

`File "game/script/013fishingChristmas.rpy", line 532: leading zeros in decimal integer literals are not permitted` ở
dòng `numfloat = (str(self.clock.counter)+"00").split(".")[1][:02]`. JoiPlay (Ren'Py 8.5.0) lỗi y hệt.

- **Vì sao (mã Ren'Py 8.5.3, `renpy/python.py` và `renpy/compat/fixes.py`):**
  - Khi một khối Python không dịch được, Ren'Py 8 tự sửa cú pháp Python 2 (`fix_tokens`) rồi dịch lại; không được thì báo
    lỗi **của bản gốc**.
  - `fix_octal_numbers` đổi **mọi** số bắt đầu bằng `0` thành `0o…`: `02` → `0o2` (đúng), nhưng `0.5` → `0o.5`,
    `0x1F` → `0ox1F`, `0e0` → `0oe0` (hỏng). Khối nào vừa có số bát phân kiểu Python 2 vừa có số thực hay số hex thì bản
    "đã sửa" lại hỏng, và Ren'Py báo dòng `02`. Dựng lại được trên PC bằng Ren'Py 8.5.3
    (`scripts/agvn/renpy/run-syntax-test.sh`): đúng thông báo trên.
- **Sửa (`app/src/main/renpy/agvn_syntax.py`, gắn vào `renpy.compat.fixes` cho mọi game qua `main.py`):**
  - chỉ số nguyên viết kiểu Python 2 (`0` rồi các chữ số 0–7) mới thành `0o…`;
  - thêm `except X, e:` → `except X as e:` và `ur"…"` → `r"…"`, hai cú pháp Ren'Py chưa sửa.
  - Chỉ dùng hàm cấp mô-đun: Ren'Py sao lưu mô-đun của nó bằng pickle, và một `lambda` ở đó làm **mọi** game Ren'Py dừng
    lúc mở (đã gặp khi thử bản vá đầu, như lỗi của 0.1.56). Bài thử đếm cả traceback.
  - Không sửa tệp nào của game; khối nào dịch được sẵn thì không đi qua đây.
- **Thử trên PC:** `run-syntax-test.sh`: Ren'Py gốc 1 lỗi cú pháp, có `agvn_syntax.py` thì 0 lỗi, 0 traceback, lint chạy
  hết; kết quả các hàm đúng như Python 2 (`'34'`, `(0.5, 31, 493)`). `run-py2-test.sh` (game Ren'Py 7.3.5) vẫn 10/10.
- **Chưa làm:** thông báo tiếng Việt riêng cho lỗi này; kèm Ren'Py 7 thật. Lỗi phụ `'NoneType' object has no attribute
  'stores'` khi đưa app ra nền lúc đang ở màn lỗi sẽ hết cùng lỗi chính.

### 2. Toeha: sửa lỗi ở mục này, chơi ở mục kia

Hai mục của cùng một game Unity (`Toeha`: `D:\TOEHA-VIET-HOA-CHEAT-AGVN\toeha.exe`; `Toeha Player`:
`D:\TOEHA-AGVN-PLAYER\toeha.exe`). Năm cách sửa (present wait, đồng bộ khung hình, Đồ họa, DXVK 1.10.3, driver System)
lưu cho `Toeha`; người chơi mở `Toeha Player`, vẫn Turnip + DXVK 2.3.1, vẫn đứng hình. App không nói gì.

- **Vì sao:** cấu hình và các cách sửa thuộc về từng mục (lối tắt). Đó là chủ ý: mục kia có thể là bản đang chạy tốt.
- **Sửa (`AgvnGameTwin`, `AgvnGameVersions.twin`):**
  - Cùng game = cùng tên exe, và với Unity cùng công ty + sản phẩm (`app.info`), không thì cùng tên bỏ số phiên bản (quy
    tắc sẵn có của "bản mới của game").
  - Khi "Tự sửa lỗi" hỏi về một mục mà thư viện có mục khác của cùng game với cấu hình khác, có thêm nút **"Dùng cấu hình
    của mục «…» (cùng game này)"**: đứng đầu nếu mục kia đã chạy tốt với cấu hình đó, không thì đứng trước "Gửi nhật ký".
    Bấm thì mục này nhận toàn bộ cấu hình chạy của mục kia (các khoá của `AgvnGoodConfig`), trừ phím ảo và HUD.
  - `su-kien.txt` của mỗi phiên ghi "Thư viện có mục khác của cùng game: «…», cấu hình khác mục này…".
  - Không tự chép cấu hình khi không có lỗi, theo luật "không đánh đổi game đang chạy tốt".
- **Chưa làm:** gắn sửa theo "vân tay" game cho mọi mục; cảnh báo trùng game lúc thêm mục; kiểm lại driver/DXVK thật sự
  đã nạp sau mỗi cách sửa.
- **Còn mở (cần thử lại):** Toeha đứng hình trên Turnip 26.2.0 + DXVK 2.3.1 chưa rõ nguyên nhân; driver System / DXVK
  1.10.3 chưa được thử trên mục `Toeha Player`. Khung game 1288×746 tràn màn hình ảo 1280×720.
- **Test:** `AgvnGameVersionsTest.twoEntriesOfOneGameKeepTheirOwnSettingsUntilAsked`.
- **Thử máy:**
  1. Hero Harem Guild bằng "Chạy nhẹ": qua màn "Parsing the script failed", vào game. Một game Ren'Py 8 khác vẫn mở.
  2. Mục `Toeha Player` đứng hình rồi thoát: "Tự sửa lỗi" có nút "Dùng cấu hình của mục «Toeha»…". Bấm, mở lại:
     `moi-truong.txt` có driver System và DXVK 1.10.3 như mục `Toeha`. `su-kien.txt` có dòng về mục cùng game.

## Đợt rà soát toàn bộ app và các sửa của bản 0.1.99

Ngày 20/11/2026 toàn bộ mã AGVN được rà theo 5 mảng; danh sách lỗi, vị trí trong mã, cách kiểm và kết quả sửa nằm ở
[`ra-soat-2026-11-20.md`](./ra-soat-2026-11-20.md) (mục I là những gì 0.1.99 đã sửa, sửa một phần và cố ý không sửa).

## Hình nét hơn cho máy Flagship: SGSR mặc định và mức Full HD (bản 0.1.100)

- **Người chơi thấy gì:** cùng một game, hình trên AGVN Player kém nét hơn GameHub (maintainer, 20/11/2026, POCO F8 Pro).
- **Nguyên nhân:** mức gợi ý của hạng Flagship là 1280×720, và trình vẽ Vulkan của app phóng hình đó lên màn hình
  (khoảng 1220p) bằng lọc thường, không làm nét. Các bộ nâng hình (SGSR, FSR, Lanczos 2) đã có sẵn trong app nhưng chỉ
  bật khi người chơi tự mở thanh bên. Mức cao nhất của "Chỉnh đồ họa" là 1600×900.
- **Sửa:**
  - `AgvnSharpScreen`: máy hạng Flagship bắt đầu với SGSR (mode 2) khi **chưa ai chọn**: game và container không đặt
    `rendererFilterMode`, và container chưa có `graphicsFilterMode` (thanh bên chưa từng "Lưu cấu hình", kể cả lưu ở
    trạng thái tắt). Công tắc trong thanh bên hiện đúng trạng thái bật. Trình vẽ tự về lọc thường nếu không dựng được
    SGSR (`VulkanRendererFilters`).
  - `AgvnQuality.Level.FULL_HD` (1920×1080, không giới hạn FPS, texture pool như Rất cao): thanh trượt có bước thứ sáu
    chỉ trên máy Flagship (`AgvnQuality.lastStep`). "Tự sửa lỗi" không bao giờ nâng game lên mức này
    (`AgvnFixes.quality` vẫn dừng ở Rất cao); mức gợi ý vẫn là Cao.
- **Vì sao chỉ hạng Flagship:** SGSR là thêm một lượt vẽ mỗi khung hình, Full HD gấp 2,25 lần số điểm ảnh của 720p. Máy
  hạng Trung bình và Yếu không dư GPU, nên với chúng không có gì thay đổi (luật "không đánh đổi game đang chạy tốt").
  Đây là mặc định theo hạng máy như độ phân giải gợi ý, không phải một cách sửa lỗi.
- **Chưa làm:** độ nét (`graphicsSharpness`) vẫn 50; chưa có lựa chọn này trong "Chỉnh đồ họa" ngoài thư viện; trình vẽ
  OpenGL không có bộ nâng hình.
- **Test:** `AgvnSharpScreenTest`, `AgvnQualityCoversTest.sliderStepsGoFromCoolToSharp`.
- **Thử máy (chưa thử trên điện thoại):**
  1. POCO F8 Pro, một game đang ở mức Cao, chưa từng "Lưu cấu hình" trong thanh bên: mở game, chữ và viền nét hơn bản
     0.1.99; thanh bên có công tắc nâng hình đang bật, chọn SGSR. So FPS và nhiệt với 0.1.99.
  2. Tắt công tắc: hình về như cũ ngay. Bấm "Lưu cấu hình", mở lại game: vẫn tắt.
  3. "Chỉnh đồ họa" có 6 bước, bước cuối "Full HD" 1920×1080. Đặt hạng máy Trung bình trong Cài đặt: còn 5 bước và
     game mở không có SGSR.
  4. Game pixel (RPG Maker qua Wine): xem viền điểm ảnh có bị quầng không; nếu có thì báo lại để loại game đó.

## "Cách chạy" trong thư viện, hỏi lại trước khi sang Windows, "Lưu hồ sơ game", thêm Python 2 (bản 0.1.101)

- **Bấm nhầm "Chạy bằng Windows" (maintainer hỏi, 20/11/2026):** `AgvnHtmlGame.toWindows` ghi `agvnRunner=wine` vào mục
  game và không hỏi; đường về chỉ có trong "Tự sửa lỗi" khi bản Windows lỗi (`rgss-light`, `page-light`, `renpy-light`,
  `godot-light`), nên game chạy được bằng Windows thì phải xoá rồi thêm lại.
  - `AgvnRunMode.lightFor`: tìm "Chạy nhẹ" của một mục theo đúng thứ tự của `AgvnGameImporter` (trang web, Ren'Py 8,
    RGSS, Godot), rồi hai đường "Tự sửa lỗi" đã biết (Ren'Py 6/7 chạy thử, trang của game Electron). Hồ sơ ghi
    `"runner": "wine"` thì không có "Chạy nhẹ".
  - `AgvnRunModeDialog`: thư viện → giữ vào game → **"Cách chạy"**, hai lựa chọn, cách đang dùng được đánh dấu. Game chỉ
    có một cách thì hộp thoại nói rõ. Không đụng tới gì khác của mục game.
  - Menu trong game Chạy nhẹ: "Game bị lỗi? Chạy bằng Windows" hỏi lại một lần và chỉ đường quay về. Các hộp báo lỗi
    ("Game chưa mở được…") giữ nguyên: ở đó người chơi đã đọc và chọn.
- **"Lưu hồ sơ game":** hồ sơ có thêm mục `settings` (`AgvnProfileSettings.KEYS`: `dxwrapper`, `dxwrapperConfig`,
  `wincomponents`, `audioDriver`, `emulator`, `box64Preset`, `fexcorePreset`, `fullscreenStretched`), áp sau các lựa
  chọn của app lúc thêm game. Chỉ gồm thứ thuộc về game: không có driver, cỡ màn hình, FPS (hạng máy và "Tự sửa lỗi"
  quyết). Nút trong thư viện ghi `agvn-profile.json` vào thư mục game từ cấu hình đang chạy: tên, exe, cách chạy,
  ngôn ngữ, biến môi trường (trừ `WINEDLLOVERRIDES`, vốn được dò lại), tham số, `settings`. Cách dùng cho kho game:
  chạy tốt trên máy thử → "Lưu hồ sơ game" → đóng tệp này vào ZIP của game. `tools/agvn/agvn_profile_lib.py` kiểm
  `settings` theo cùng luật.
  - **Rủi ro cần biết:** `dxwrapperConfig` (bản DXVK) hợp với máy thử chưa chắc hợp mọi GPU; xem lại tệp trước khi
    đóng gói, bỏ `settings` nếu không chắc. "Tự sửa lỗi" vẫn chạy bình thường sau đó.
- **Python 2 (mục G của đợt rà soát):** `agvn_py2_ways.py`, chỉ chạy cho game Ren'Py 6/7 chạy thử: `keys()/values()/
  items()`, `map/filter/zip/range` cho ra list; `iteritems/iterkeys/itervalues/has_key` trên mọi dict và `it.next()`;
  `sorted(cmp=)`, `.sort(cmp=)`; lớp có `__nonzero__`, `__div__`, `__unicode__`, `next()`, `__cmp__`; mô-đun `cPickle`,
  `StringIO`, `cStringIO`, `itertools.izip…`, `string.letters/join…`. `RULES = 3` (bytecode biên dịch lại).
  Chưa làm: `print` giữa dòng, `exec "code"`, `0L`, trộn `str`/`bytes`, `__metaclass__`, tệp `.py` riêng của game.
- **Test:** `AgvnRunModeTest`, `AgvnProfileSettingsTest`; `scripts/agvn/renpy/run-py2-test.sh` (dòng `AGVN-PY2 WAYS`, 12
  mục đều True, tutorial và the_question của Ren'Py 7.3.5 không traceback); `run-syntax-test.sh` không đổi.
  `tools/agvn/tests/html_electron_sim.js` nạp thêm `html-steam.js` (bài test hỏng từ khi Steam tách tệp ở 0.1.8x).
- **Thử máy (chưa thử trên điện thoại):**
  1. Game RPG Maker MV đang Chạy nhẹ: menu trong game → "Chạy bằng Windows" → có hộp hỏi; Huỷ thì game chơi tiếp.
  2. Đồng ý, game mở bằng Windows. Thoát, thư viện → giữ vào game → "Cách chạy" → chọn Chạy nhẹ → mở lại: Chạy nhẹ.
  3. Game Unity: "Cách chạy" báo chỉ chạy bằng Windows.
  4. "Lưu hồ sơ game" trên một game đã qua "Tự sửa lỗi": thư mục game có `agvn-profile.json`; xoá game khỏi thư viện,
     thêm lại: cấu hình DXVK và biến môi trường như trước.
  5. Một game Ren'Py 7 từng dừng ở lỗi `'dict_keys' object is not subscriptable` hay `has no attribute 'iteritems'`.

## Giải nén game ngay trong app: "Thêm từ tệp nén (ZIP, 7z)" (bản 0.1.101)

- **Vì sao:** trang Hướng dẫn của agvn.io dành phần lớn cho giải nén, mật khẩu, tệp nhiều phần; khách mới rớt ở đó
  trước khi mở được app. Lỗi hay gặp: mật khẩu dán thừa dấu cách, thiếu phần, hết chỗ, tệp không có thư mục gốc nên ảnh
  và video rơi thẳng ra Download và hiện trong thư viện ảnh, tên tệp tiếng Nhật thành ký tự lạ.
- **Làm gì:** `AgvnUnpack*` và `AgvnArchive*` (zip4j 2.11.5 cho ZIP kể cả ZipCrypto/AES và tệp chia phần;
  commons-compress cho 7z kể cả AES). Không dùng mạng.
  - Luôn giải vào thư mục riêng `AGVN/<tên>`; tệp nén có đúng một thư mục gốc thì dùng thư mục đó (trừ khi nó là một
    phần của game: `www`, `game`, `data`, `lib`…). Ghi `.nomedia` trước tiên. Mục nào thoát ra ngoài thư mục đích
    (zip-slip) bị bỏ.
  - Giải vào thư mục tạm ẩn `.<tên>.agvn-dang-giai-nen`, xong mới đổi tên; hỏng, huỷ hay hết chỗ thì xoá. Không bao
    giờ ghi đè thư mục game đang có ("Tên (2)").
  - Mật khẩu: cắt khoảng trắng và xuống dòng; "sai mật khẩu" tách khỏi "tệp hỏng / tải chưa xong". Thiếu phần thì nêu
    tên phần thiếu. Kiểm chỗ trống trước khi ghi. Tên tệp cũ: UTF-8 → CP932 → GBK → CP437; tiếng Hàn và
    chữ Phồn thể nhận bằng chữ thường gặp (`AgvnNameLanguage`, 29/12/2026).
  - RAR: nhận ra bằng chữ ký tệp (kể cả đổi đuôi thành .zip) và báo dùng ZArchiver. Chưa hỗ trợ vì giấy phép unrar
    không hợp GPL của app: cần maintainer quyết.
  - Xong thì vào thẳng màn xem trước của "Thêm game" (một game), hoặc quét lại danh sách (nhiều game).
- **Chưa làm / chưa kiểm:** chưa thử trên điện thoại; tệp 7z có mật khẩu trong test là tệp dựng tay theo đặc tả, cần
  thử tệp 7-Zip thật; ZIP Deflate64/LZMA/zstd và 7z PPMd/BCJ2 không đọc được (báo dùng ZArchiver); `name.part1.zip`
  không được ghép bộ; không có foreground service nên rời app lâu thì Android có thể dừng việc giải nén; không xoá
  tệp nén sau khi xong.
- **Test:** `AgvnArchiveKindTest`, `AgvnArchiveNamesTest`, `AgvnUnpackZipTest`, `AgvnUnpackPartsTest`,
  `AgvnUnpack7zTest` (733 bài, 2 bỏ qua: một bài tên tệp Unicode cần locale UTF-8, chạy được trên Windows).
- **Thử máy:**
  1. ZIP không mật khẩu, không thư mục gốc, toàn ảnh/video: ra `AGVN/<tên zip>/` có `.nomedia`; Download và thư viện
     ảnh không có gì mới; màn xem trước mở ra.
  2. ZIP thật của agvn.io có mật khẩu: dán thừa dấu cách (phải được), rồi sai mật khẩu (báo "Sai mật khẩu", hỏi lại).
  3. Tệp `.7z` có mật khẩu do 7-Zip tạo, có và không "Encrypt file names".
  4. Bộ chia phần `.zip + .z01`, `.zip.001`, `.7z.001`: bấm vào phần giữa; xoá một phần thì thông báo nêu tên phần đó.
  5. Giải cùng tệp hai lần: lần hai ra "… (2)", lần đầu còn nguyên. Bấm "Hủy" giữa chừng: không còn thư mục nào sót.
  6. Tệp `.rar` và RAR đổi đuôi `.zip`: báo chưa hỗ trợ RAR. Tệp tải dở: báo hỏng hoặc tải chưa xong.
  7. Tệp 3 GB trở lên: thanh tiến độ chạy, màn hình không tắt, máy không hết RAM; thử khoá màn hình giữa chừng.
  8. "Thêm game" thường, "Chọn thư mục khác", chọn .exe vẫn chạy; ba nút dưới cùng vừa màn hình dọc và ngang.

## Giải nén mọi loại tệp: lõi 7-Zip, RAR, tar, chạy nền, xoá tệp nén (bản 0.1.101)

- **Quyết định của maintainer (20/11/2026):** app phải đọc mọi loại tệp nén; đồng ý đóng kèm 7-Zip 25.01 (LGPL-2.1+,
  mã `Rar*` kèm điều khoản unRAR: không dùng để viết lại thuật toán nén RAR). Chi tiết ở `LICENSES.md` và màn Giấy phép.
- **Cách làm:** chương trình `7zz` nguyên bản, dựng bằng `scripts/agvn/7zip/build-7zz.sh` (nguồn ghim trong `pins.txt`),
  nằm ở `jniLibs/arm64-v8a/libagvn7zz.so` và được chạy như một tiến trình riêng (`AgvnUnpack7zz*`). ZIP vẫn qua zip4j,
  7z qua commons-compress; gặp kiểu nén không đọc được (Deflate64, LZMA, PPMd, BCJ2…) thì chuyển sang 7zz. RAR/RAR5 (có
  mật khẩu, mã hoá tên, `.partN.rar`, `.rar + .r00`) và `.tar`, `.tar.gz`, `.tar.xz`, `.tar.bz2`, `.tar.zst` đi thẳng
  qua 7zz; ảnh đĩa `.iso` (ISO 9660, UDF) cũng vậy từ 29/12/2026, còn `.mdf`/`.mds` thì 7-Zip không đọc được. An toàn như cũ: thư mục tạm ẩn, bỏ mục thoát ra ngoài, xoá symlink/hard link sau khi giải, `.nomedia`,
  không ghi đè game đang có. Dòng lệnh và mật khẩu không ghi vào log.
- **Chạy nền:** `AgvnUnpackService` (foreground service kiểu `dataSync`, thông báo tiến độ có nút Hủy, giữ máy thức tối
  đa 3 giờ); không có quyền thông báo vẫn chạy. Xong thì hỏi một lần "Xóa tệp nén cho đỡ tốn chỗ?", mặc định giữ lại.
- **Chưa kiểm ở đây:** tệp `libagvn7zz.so` chưa chạy được trên máy dựng (không có qemu); giải nén RAR có nén thật, RAR4
  và RAR mã hoá tên chưa được chạy (máy không có `rar`: test dùng RAR5 dạng "stored" tự dựng và lời báo đã chụp lại);
  zstd trong ZIP. `name.part1.zip` / `name.part01.7z` không được ghép bộ (7-Zip cũng không ghép). ZIP tên Shift-JIS/GBK
  mà phải chuyển sang 7zz: từ 29/12/2026 app đọc tên ở mục lục của ZIP và tự ghi tệp, 7zz chỉ đưa ra nội dung
  (`AgvnZipNames`, `AgvnUnpack7zzPipe`). Tên tệp có `: ? * < > |` (tệp nén từ Linux/macOS) báo không ghi được.
- **Test:** 753 bài, 2 bỏ qua. `AgvnUnpack7zzTest`, `AgvnUnpack7zzRarTest` cần `build-7zz.sh --host` (không có thì tự bỏ
  qua); `AgvnUnpack7zzParseTest`, `AgvnUnpack7zzSweepTest` luôn chạy.
- **Thử máy (quan trọng nhất: 7zz có chạy được từ thư mục thư viện của app trên Android 16 / HyperOS 3 không):**
  1. RAR5 thường của một game: tiến độ chạy, game vào AGVN, màn xem trước mở.
  2. RAR có mật khẩu: sai thì hỏi lại, đúng thì giải. RAR mã hoá cả tên tệp.
  3. Bộ `.part1.rar`: chọn phần 2 vẫn giải; xoá phần cuối thì thông báo nêu tên phần thiếu. Bộ `.rar + .r00`.
  4. ZIP trên 2 GB tạo bằng Windows (Deflate64), một `.tar.gz`.
  5. Đang giải tệp lớn: về màn hình chính, khoá máy một phút, phần trăm trên thông báo vẫn tăng; bấm Hủy trên thông
     báo thì dừng và không sót thư mục. Từ chối quyền thông báo: vẫn giải được.
  6. Câu hỏi xoá tệp nén: "Giữ lại" giữ nguyên; "Xóa tệp nén" xoá mọi phần của bộ.
  7. `adb logcat | grep AGVN` khi giải tệp có mật khẩu: không thấy dòng lệnh hay mật khẩu.
  8. ZIP và 7z thường vẫn giải như trước; màn Giấy phép có mục 7-Zip.

## "Làm nét hình" cho từng game, hồ sơ có sẵn cho Sexy Beach Premium Resort, thêm cú pháp Python 2 (bản 0.1.102)

- **"Làm nét hình" trong "Chỉnh đồ họa":** ô chọn cho từng game (`AgvnSharpScreen.EXTRA_CHOICE` = `agvnSharp`: "1" bật,
  "0" tắt, trống = chưa chọn). Lựa chọn của người chơi cho game đứng trước mặc định theo hạng máy và trước cấu hình lưu
  từ thanh bên; chỉ ghi khi người chơi thật sự đổi ô. Máy hạng Trung bình và Yếu cũng bật được (tự chọn, tốn thêm GPU).
  Game "Chạy nhẹ" không có ô này (không qua trình vẽ của app).
- **Sau bản 0.1.148 ("Đồ họa" ngay trong game, `AgvnQualityRow`):** menu bên trái → Hình ảnh → "Đồ họa: Cao" mở đúng hộp
  "Chỉnh đồ họa" của thư viện. Mức mới có từ lần mở game sau, nên lưu xong app nhắc lưu game rồi hỏi "Mở lại game ngay".
  Chọn lại đúng mức game đang chạy thì không hỏi gì. Hộp này cuộn được: máy nằm ngang không đủ cao cho cả hộp. Game "Chạy
  nhẹ" không có mục này, vì mức đồ họa đặt cỡ màn hình của game Windows.
- **Sexy Beach Premium Resort (hướng dẫn của maintainer, 20/11/2026):** người chơi phải tự gõ
  `-screen-width 1280 -screen-height 720 -screen-fullscreen 0` trước lần mở đầu. Thêm mục `sexy-beach-premium-resort`
  vào `assets/agvn/game-profiles.json` (khớp `SexyBeachPR_64.exe`): app chọn đúng tệp chạy, đặt tham số và màn hình
  1280×720 khi thêm game. Bước 3 trong tệp hướng dẫn của game không còn cần với bản app này. Không thêm `-popupwindow`
  (có tiếng mà đen màn, theo hướng dẫn).
- **Cú pháp Python 2 (`agvn_syntax.py`, chỉ chạy trên khối mã không biên dịch được):** `10L` → `10`; `print x` sau dấu
  `:` hoặc `;` (như Ren'Py tự làm ở đầu dòng: không in gì); `exec "code" in g` → `exec("code", g)`.
- **Test:** `AgvnSharpScreenTest.thePlayersChoiceForAGameComesFirst`, `AgvnProfileCatalogTest`
  (`bundledCatalogParsesAndEveryEntryIsValid`), `run-syntax-test.sh` (hàm `older`), `run-py2-test.sh`;
  `tools/agvn/tests/test_renpy_py2.py` sửa theo hook `renpy.script` có từ 0.1.99.
- **Thử máy:**
  1. Máy Flagship, "Chỉnh đồ họa": ô "Làm nét hình" đang bật; bỏ chọn, Lưu, mở game: hình mềm như 0.1.99 và công tắc
     trong thanh bên tắt. Bật lại: nét.
     Sau bản 0.1.148: làm lại từ trong game, menu bên trái → Hình ảnh → "Đồ họa": kéo xuống Thấp, Lưu, lưu game, "Mở lại
     game ngay": game tự mở lại ở mức Thấp, ván đã lưu còn. Mở hộp rồi Lưu mà không đổi gì: không bị hỏi.
  2. Sexy Beach Premium Resort: xoá khỏi thư viện, thêm lại, không gõ tham số: game hiện hình ở cửa sổ 1280×720.

## "Mở bằng AGVN Player", bộ part1/part2 rời, kiểm tra sau giải nén, cảnh báo trùng game (bản 0.1.102)

- **Mở tệp nén từ app khác:** `AgvnOpenArchiveActivity` nhận VIEW/SEND cho ZIP, RAR, 7z, tar (theo kiểu MIME; tệp
  kiểu `application/octet-stream` chỉ khi tên có đuôi tệp nén). `AgvnOpenArchivePath`/`AgvnUriPath` đổi địa chỉ
  `content:` thành đường dẫn thật, chỉ nhận tệp nằm trong bộ nhớ dùng chung; không tìm được thì báo người chơi vào
  "Thêm game → Thêm từ tệp nén", không tự chép tệp nhiều GB. App chưa cài xong môi trường, thiếu quyền tệp, hoặc đang
  mở game thì báo lý do và không làm gì. Không dùng mạng, không thêm quyền.
- **Bộ `tên.partN.zip/.7z/.rar` là các tệp nén riêng** (`AgvnArchiveSeries`, `AgvnUnpackSeries`): giải lần lượt vào
  một thư mục, một lần hỏi mật khẩu, thiếu số nào báo số đó, huỷ/lỗi thì xoá hết. RAR chỉ coi là bộ rời khi header nói
  nó không phải volume; bộ volume thật của WinRAR vẫn là một tệp nén như trước. Đổi hành vi: chọn riêng
  `X.part2.zip` khi không có part1 giờ báo thiếu part1.
- **Kiểm tra sau giải nén** (`AgvnUnpackedKind`, `AgvnUnpackCheck`), chỉ khi `AgvnGameScanner` không thấy game: bản
  Android (APK/OBB; có đúng một APK thì có nút "Cài APK" mở trình cài của Android), tệp nén lồng bên trong (đề nghị
  giải tiếp, thử mật khẩu ngoài trước, xoá thư mục ngoài khi xong), bản macOS/Linux, còn lại là hộp "Không thấy game".
- **Trùng game** (`AgvnImportTwin`): bấm "Thêm" mà cùng game đã có ở thư mục khác (`AgvnGameVersions`) thì hỏi một
  lần: Đây là bản mới / Thêm cả hai / Hủy. Thêm lại đúng thư mục cũ không hỏi. Có thể nhận nhầm hai game khác nhau
  cùng tên thư mục và tên exe, nên lời hỏi là "Có vẻ…" và nêu cả hai đường dẫn. Game của mục cũ không còn ở chỗ đã ghi thì
  nút đầu là "Dùng lại mục cũ": mục đó trỏ sang thư mục đang thêm (`AgvnMovedGame`), không thêm mục mới.
- **"Đây là bản mới"** (`AgvnNewVersion`): chỉ khi người chơi bấm. Ngoài save như trước, mục mới nhận của mục cũ: cài đặt
  người chơi đã chỉnh (theo luật của `AgvnReimport`, thứ hồ sơ cũ cho thì theo hồ sơ mới), bộ phím, phím "Chạy nhẹ" (nhớ theo
  thư mục), ảnh bìa và biểu tượng người chơi tự đặt, dấu yêu thích, giờ chơi, và "Chạy bằng Windows" nếu bản cũ đang để vậy.
  Hồ sơ, biểu tượng lấy từ exe và ảnh app tự làm là của bản mới. Mục cũ giữ nguyên.
  - Khi bản mới đã chạy tốt (Windows: có cấu hình tốt trong `AgvnGoodConfig`; "Chạy nhẹ": phiên cuối thoát bình thường, không
    lỗi, đã chơi từ 2 phút), về thư viện app hỏi **một lần** có xóa bản cũ không (`AgvnOldVersion`, chờ trong
    `files/agvn/new-versions.properties`).
  - Chỉ đề nghị xóa thư mục khi trong đó chỉ có game này (`AgvnOldFolder.alone`): không phải Download, Games hay gốc bộ nhớ,
    không có ảnh riêng của người chơi, không chứa hoặc nằm trong thư mục của mục khác. Còn lại chỉ đề nghị bỏ mục khỏi thư viện.
    Save nằm trong thư mục được nén ra `AGVN-Player/Saves` trước; nén không được thì không xóa gì. Engine nào cũng tìm
    thêm theo tên (`save`, `savedata`, `UserData`, `*.sav`..., sâu 3 cấp), vì mục cũ có thể thuộc engine app không biết. Không
    thấy save nào ở đâu cả thì cũng chỉ đề nghị bỏ mục: save duy nhất có thể nằm trong thư mục dưới tên lạ.
  - Không thấy save cũ để chép thì hộp "Đã thêm" nói rõ và nhắc đừng xóa bản cũ khi chưa chắc.
  - Game lưu trong trình duyệt của app: save theo sang khi nhánh "web" (save trang thành tệp) đã gộp.
  - **Test:** `AgvnNewVersionTest`. **Thử máy:** hai bản của một game mẫu, bản cũ đã đổi độ phân giải, phím, ảnh bìa và có save;
    thêm bản mới → "Đây là bản mới" → đủ các thứ trên và save; chơi rồi thoát → hộp "Xóa bản cũ?" hiện một lần.
- **Test:** `AgvnUriPathTest`, `AgvnUnpackSeriesTest`, `AgvnUnpackSeriesRarTest`, `AgvnUnpackedKindTest` (771 bài, 2
  bỏ qua). Chưa kiểm: các intent filter và việc đổi địa chỉ trên máy thật, hộp thoại, nút "Cài APK".
- **Thử máy:**
  1. Bấm vào `.zip`, `.rar`, `.7z` trong mục tải xuống của Chrome, Files by Google, trình quản lý tệp HyperOS: có
     "AGVN Player", chọn thì giải nén rồi vào màn xem trước. Bấm `.pdf` hay `.apk`: app không được đề nghị.
  2. Làm lại khi đang chơi game (báo bận, game không sao), khi app đã bị vuốt tắt, và từ tệp đính kèm Zalo/Telegram
     (báo vào "Thêm từ tệp nén").
  3. `Game.part1.zip` + part2 + part3 có mật khẩu: một thư mục, hỏi mật khẩu một lần. Xoá part2: báo thiếu part2.
  4. Tệp nén chỉ có APK; ZIP chứa một RAR; bản macOS: mỗi loại đúng lời báo.
  5. Thêm game, chép thư mục sang chỗ khác, thêm bản chép: hộp hỏi nêu hai đường dẫn. Thêm lại thư mục cũ: không hỏi.

## Oppai Spy Gakuen: chạy nhầm BootStrap.exe, ô "exe" của hồ sơ bị bỏ qua, cửa sổ game nằm góc (bản 0.1.103)

- **Báo cáo (POCO, 21/11/2026):** mở game ra menu khởi động tiếng Nhật của hãng (`BootStrap.exe`, NSIS) thay vì game
  (`hspy.exe`, KiriKiri); ghi `"exe": "hspy.exe"` vào `agvn-profile.json` vẫn chạy BootStrap; cửa sổ game 1280×720
  nằm góc trên trái.
- **Nguyên nhân:**
  1. `GameExeResolver.resolveExe` lấy exe đầu tiên không phải "chương trình phụ"; `BootStrap.exe` và
     `ファイル破損チェックツール.exe` không nằm trong danh sách đó, và `BootStrap` đứng trước `hspy` theo thứ tự tên.
  2. Lệnh chạy của mục game chỉ được ghi một lần lúc thêm game; lúc mở game app chỉ đọc lại `env`, `dllOverrides`,
     `args` của hồ sơ (`AgvnProfileEnv.atLaunch`), không đọc `exe`.
  3. (Suy từ mã, chưa có nhật ký xác nhận) "Vừa màn hình" ghi nhớ lựa chọn cho cả game: bấm "Hoàn tác" khi nó phóng
     cửa sổ menu khởi động thì cửa sổ game sau đó không bao giờ được xét lại (`agvnFit=0`).
- **Sửa:**
  - Game KiriKiri: ưu tiên exe có tệp `.cf`/`.cfu` cùng tên. Thêm `bootstrap`, `ツール`, `チェック` vào danh sách
    chương trình phụ.
  - `AgvnProfileExe`: mỗi lần mở game, exe trong hồ sơ (tệp nằm cùng thư mục với exe của mục game) được chạy thay,
    qua cùng cơ chế với `AgvnExeMain`; `su-kien.txt` ghi "theo exe trong agvn-profile.json". Exe ở thư mục khác thì
    phải thêm lại game. Game Unreal giữ nguyên luật Shipping.exe.
  - `AgvnScreenFit` nhớ cỡ cửa sổ của lựa chọn (`agvnFitWindow`); cửa sổ lệch quá 10% so với cửa sổ đã từ chối là cửa
    sổ khác và được xét lại (`AgvnFitMath.otherWindow`). Lựa chọn cũ không có cỡ cửa sổ thì giữ nguyên.
- **Không làm:** mục game đã thêm bằng `BootStrap.exe` mà không có hồ sơ ghi `exe` vẫn chạy BootStrap (không tự đổi
  tệp chạy của game đang mở được); dùng "Đổi file chạy", hoặc ghi `exe` vào hồ sơ. Không đặt `SkipBootStrap` trong
  registry.
- **"Đổi file chạy" (29/12/2026, `AgvnExePick`):** thư mục có nhiều `.exe` thì phần "Chi tiết" của màn xem trước có
  nút này, và trang "Chung" trong cài đặt của game có dòng "File chạy" với nút "Đổi". Danh sách ghi rõ tệp app tự
  chọn, chọn lại tệp đó là về như cũ (kể cả "Chạy nhẹ"). Mục game nhớ tệp đã đổi (`agvnExeChosen`): "Cập nhật" giữ
  nguyên, hồ sơ ghi `exe` khác cũng không đổi lại; game chạy bằng Windows, vì "Chạy nhẹ" đi theo thư mục chứ không
  theo tệp. Tệp đã đổi mà mất thì app tự chọn lại. Game Unreal và thư mục nhiều game (mỗi game một mục) không có nút
  này.
- **Test:** `AgvnProfileExeTest` (774 bài, 2 bỏ qua); `AgvnExeChoiceTest`.
- **Thử máy:**
  1. Mục Oppai Spy Gakuen đang chạy BootStrap, hồ sơ có `"exe": "hspy.exe"`: mở game vào thẳng game; `su-kien.txt` có
     dòng "Chạy file game chính: hspy.exe thay cho BootStrap.exe (theo exe trong agvn-profile.json)".
  2. Xoá mục, bỏ `exe` khỏi hồ sơ, thêm lại: màn xem trước, phần "Chi tiết", ghi tệp chạy `hspy.exe`.
  3. "Chi tiết" ở màn xem trước đó có nút "Đổi file chạy": chọn `BootStrap.exe`, thêm, mở: ra menu của hãng. Vào cài đặt của game →
     "File chạy" → "Đổi" → tệp có ghi "app tự chọn" → "Cập nhật": game mở thẳng như trước. Thử cả khi cầm ngang máy.
  4. Bản game không có đoạn `default.tjs` tự phóng: cửa sổ game được "Vừa màn hình" phóng kín sau khoảng 3 giây.

## "Thêm từ tệp nén" ngay ở thư viện (bản 0.1.103)

- **Maintainer (21/11/2026):** không tìm thấy mục giải nén trong app: nút chỉ nằm cuối màn "Thêm game".
- **Sửa:** dấu "+" trên thanh thư viện mở menu hai dòng có chữ: "Thêm game có sẵn trong máy" (màn "Thêm game" như cũ)
  và "Thêm từ tệp nén (ZIP, RAR, 7z)" (`AgvnImportDialog.showArchive` → `AgvnAddGameHost.show(activity, true)`: mở
  thẳng trình chọn tệp nén ở Download). Thư viện trống có thêm ô "Thêm từ tệp nén". Nút cuối màn "Thêm game" giữ nguyên.
- **Đánh đổi:** thêm game từ thư mục giờ là hai lần bấm ("+" rồi chọn) thay vì một.
- **Thêm xong (29/12/2026, `AgvnAdded`):** game mới có hộp "Đã thêm…" với "Chơi ngay" (mở luôn, như bấm "Chơi" ở thư
  viện), "Thêm game khác" (màn "Thêm game" ở lại, danh sách vừa quét giữ nguyên, game vừa thêm sang "Đã có trong thư
  viện") và "Đóng" (về thư viện như trước). "Cập nhật" game đã có thì vẫn chỉ báo một dòng rồi về thư viện.
- **"Thêm tất cả" (29/12/2026, `AgvnAddAll`):** ở dòng "Chưa thêm" khi có từ hai game app đã nhận chắc: biết engine, có hồ
  sơ, hoặc là game web "Chạy nhẹ" được. Hỏi một lần, kể tên từng game, rồi thêm lần lượt theo mức máy đang chọn. Để lại
  trong danh sách, chạm từng game mới thêm: hai bản hay hai phiên bản của một game (cùng tên bỏ số phiên bản, hoặc Unity
  cùng hãng và tên), game đã có trong thư viện hay vừa dời chỗ, thiếu tệp, hồ sơ có mục sai, thư mục nhiều game, engine lạ. Game nào
  thêm hỏng thì bỏ qua, cuối cùng kể tên.
- **Màn xem trước (29/12/2026, `AgvnImportDetails`):** hình của game, tên, chỗ để, điều cần biết (máy đang ít RAM trống, máy
  có chơi được không, tệp cấu hình ghi sai) và nút "Thêm" (trước là "Nhập"). Mức máy, tệp chạy, FPS, độ phân giải, bộ phím,
  cách chạy cùng nút "Đổi mức" và "Đổi file chạy" nằm trong "Chi tiết"; đóng "Chi tiết" thì màn xem trước vẫn còn đó.
- **Thiếu tệp, nói ngay lúc thêm (29/12/2026, `AgvnGameMissing`):** màn xem trước kể tệp thiếu, rỗng hay toàn byte 0 mà
  engine không mở game được nếu không có: `level0` và `globalgamemanagers` của Unity, `Content` và cặp `.utoc`/`.ucas` của
  Unreal, tệp `Scripts=` ghi trong `Game.ini`, `RPG_RT.lmt`, `first.ks` của Tyrano, các gói `.rpa .xp3 .wolf .pck .nsa`…, kèm
  những gì app vẫn soát lúc mở game (exe và dll bị cụt, `lib/` của Ren'Py, tệp chính của RPG Maker MV/MZ). Chỉ nhắc, vẫn thêm
  được; "Thêm tất cả" để game đó lại trong danh sách. Tệp nào engine không chắc chắn cần thì không kể.
- **Bộ cài (29/12/2026, `AgvnInstaller`):** thư mục hay tệp nén chỉ có `setup.exe`, `.msi` hoặc bộ cài Inno Setup, NSIS, WiX
  mang tên khác (nhận bằng dấu bộ cài để lại trong exe): app nói đó là bộ cài và hai cách (cài trên PC rồi chép thư mục sang,
  hoặc tải bản đã cài sẵn). Trong danh sách, thư mục như vậy ở nhóm "app chưa nhận ra là game", ghi "Bộ cài, chưa phải
  game". Còn một tệp chạy khác trong đó hay trong thư mục con thì không coi là bộ cài. Tự chọn `setup.exe` vẫn thêm được
  như trước, màn xem trước nhắc thêm đoạn này. NSIS cũng dùng để gói cả game vào một `.exe` chạy thẳng, nên tệp NSIS không
  mang tên setup/install thì hộp đó có thêm nút "Vẫn thêm" (`AgvnInstaller.mayRun`).
- **Không thêm được (29/12/2026, `AgvnProfileException.say`):** hộp "Chưa thêm được game" nói một trong bốn việc, đủ 6 thứ
  tiếng: không có tệp chạy, tệp chạy đã mất, tên thư mục có chữ "wine" rồi dấu cách, tệp `agvn-profile.json` ghi sai. Lý do
  đúng từng chữ (khoá nào, giá trị nào) chỉ vào nhật ký. Trước đó lỗi gì cũng mang tên "Profile game không hợp lệ".
- **Test:** `AgvnAddAllTest` (10 thư mục giả; các loại để lại); `AgvnImportWordsTest`; `AgvnGameMissingTest`; `AgvnInstallerTest`.
- **Thử máy:** màn xem trước của một game Unity, một game RPG Maker MV: có hình, chữ không bị cắt ở 6 thứ tiếng, cả
  khi cầm ngang. "Chi tiết" → "Đổi mức": màn xem trước mở lại theo mức mới. Xoá `level0` của game Unity rồi thêm: có
  dòng "Game có vẻ bị thiếu hoặc hỏng tệp"; vài game đang chơi tốt thì không có dòng đó. Tệp nén chỉ có `setup.exe` và
  `data1.cab`: giải nén xong hộp nói là bộ cài; "Thêm game" có dòng "Bộ cài, chưa phải game", chạm vào thấy đúng hộp
  đó. "+" → hai dòng; dòng hai mở trình chọn ở Download, chọn tệp thì giải nén; Back ở trình chọn về danh sách "Thêm
  game". Thư viện trống: ba ô, ô giữa là tệp nén. Chưa cấp quyền tệp: hỏi quyền trước.
  1. Thêm một game mới: "Chơi ngay" mở game; thoát game thấy nó trong thư viện. Thêm game nữa, "Thêm game khác": danh
     sách ở nguyên chỗ, không quét lại; Back về thư viện có đủ hai game.
  2. Ba thư mục game khác nhau và hai bản của một game: "Thêm tất cả" kể ba game, nói để lại hai. Bấm "Thêm", tắt màn hình
     lúc đang thêm rồi mở lại: hộp kết quả còn đó, app không văng, thư viện có ba game chơi được.

## "Chạy nhẹ": video MP4 đọc lỗi, game RPG Maker MV đứng ở "Now Loading" (bản 0.1.104)

- **Báo cáo (POCO, 22/11/2026, app 0.1.102):** Thiếu Nữ Tu Tiên Truyện (RPG Maker MV 1.6.1) đứng mãi ở "Now
  Loading"; logcat có `ffmpeg_demuxer.cc … PIPELINE_ERROR_READ`. Màn tiêu đề chờ `movies/shipin.mp4` nạp xong.
- **Nguyên nhân:** lỗi do bản 0.1.99 (đợt rà soát, mục trả lời Range/206, khi đó đã ghi "chưa thử trên máy"). Từ 0.1.99
  `AgvnHtmlResponse.file` tự trả lời Range: mã 206, luồng đã nhảy sẵn tới byte đầu của khúc, kèm `Content-Length` và
  `Content-Range`. WebView vốn tự xử lý Range trên luồng app đưa (tự bỏ qua tới byte được hỏi), nên hai bên cùng làm
  một việc. Báo cáo nghi `Content-Length` bị lặp; em nghi thêm việc nhảy byte hai lần. **Cả hai đều chưa đo được** (không
  có DevTools); cách sửa dưới đây gỡ cả hai.
- **Sửa:** trả về đúng như trước 0.1.99: luôn cả tệp, mã 200, không `Content-Length`, không `Content-Range`, không
  `Accept-Ranges`; WebView tự lo Range. Bỏ mã phân tích Range và hai bài test của nó. Tiêu đề CSP và CORS giữ nguyên.
  Không làm theo đề xuất "206 + byte[]" của báo cáo: nếu WebView tự nhảy byte thì 206 của app vẫn sai.
- **Test:** 772 bài, 2 bỏ qua (bớt 2 bài của mã Range đã bỏ). Không có test nào chạy WebView thật.
- **Thử máy:**
  1. Thiếu Nữ Tu Tiên Truyện bằng Chạy nhẹ: qua "Now Loading", tới màn tiêu đề có video nền.
  2. Một game MV/MZ khác có phim (`movies/*.mp4` hoặc `.webm`): phim phát, tua được nếu game cho tua.
  3. Nhạc nền `.ogg`/`.m4a` dài vẫn phát và lặp như trước.
- **Đã dựng lại trên PC (29/12/2026, `tools/agvn/thu-phim`):** trang gọi giữa tệp mà cả app lẫn WebView cùng bỏ các byte
  đầu thì ra đúng `PIPELINE_ERROR_READ` như trên. App báo 206 nhưng đưa luồng từ byte đầu của tệp để WebView tự cắt thì phim
  phát và nhảy được. Cách đang dùng (200, cả tệp) không nhảy tới chỗ chưa nạp được. WebView 154 tự cắt (đo trên POCO ở một app
  khác, 26/09/2026); WebView cũ thì chưa đo trong AGVN Player. Chưa game nào được trả từng khúc: chỉ địa chỉ có
  `?agvn-part=` của trang thử mới có (`AgvnHtmlFilm`). Bước thử máy: `phieu-thu-may.md`, lượt 7.

## Game chỉ chạy bằng DirectX 12, và engine Magine (bản 0.1.105)

Báo cáo ngày 22/11/2026: Idol Ikusei Simulator (`HuntingWoman3Gamma.exe`, 64-bit, SDL3 GPU, chỉ có shader DXIL/DXBC),
POCO F8 Pro, app 0.1.102, Proton 9, DXVK 2.3.1.

### Lỗi 1: game DirectX 12 thuần báo `gpu_unsupported`

- **Vì sao:** container mặc định không có VKD3D (`DefaultVersion.VKD3D = "None"`). Khi đó
  `XServerDisplayActivity.extractDXWrapperFiles` trả lại `d3d12.dll` của chính Wine
  (`restoreOriginalDllFiles`), và bản đó không chạy được game này.
  - Log `+loaddll`: `d3d12.dll : builtin`, không có dòng `vkd3d-proton` nào.
  - `VKD3D_FEATURE_LEVEL=12_1` vẫn được đặt dù VKD3D không bật, nên dễ tưởng VKD3D đang chạy.
- **Sửa (`AgvnVkd3d`, gọi trong `XServerDisplayActivity` ngay sau khi đọc cài đặt DXVK của game):**
  - Game cần DirectX 12 được đặt `vkd3dVersion=2.14.1` cho lần chạy đó, khi cài đặt của nó chưa có VKD3D. Bản này có
    sẵn trong app (`assets/dxwrapper/vkd3d-2.14.1.tzst`), và đúng là bản đã chạy được game này.
  - "Cần DirectX 12" nghĩa là một trong hai:
    - Game làm bằng Magine.
    - Exe, hoặc một DLL cạnh nó, nạp `d3d12.dll`, và không tệp nào nạp `d3d11`, `d3d10`, `d3d9`, `d3d8`, `ddraw` hay
      `opengl32`.
  - Game vẽ được cả DirectX 11 thì để nguyên. Unreal Engine 5 tự chọn DirectX 12 khi có, và từng làm game UE 5.8 chết
    lúc mở. Nếu game đó tắt sớm, "Tự sửa lỗi" có nút bật VKD3D (xem "Giới hạn").
  - Người chơi đã chọn một bản VKD3D cho game thì app giữ nguyên lựa chọn đó.
  - Chỉ áp khi game dùng DXVK. VKD3D nằm trong bộ DXVK của app; WineD3D không dùng được VKD3D.
  - `su-kien.txt`: "Game chỉ vẽ bằng DirectX 12 (engine Magine): dùng VKD3D 2.14.1 cho lần chạy này…".
- **Giới hạn:** game nạp `d3d12.dll` lúc chạy (như SDL3 tự nạp) và không phải Magine thì app chưa nhận ra. Bảng nạp
  (import) của exe không có DLL đó. Từ sau bản 0.1.148, app nhìn các DLL trong tiến trình của game lúc đang mở
  (`AgvnDx12`): game đã nạp `d3d12.dll` của Wine rồi tắt trong phút đầu thì "Tự sửa lỗi" có thêm "Bật phần chạy
  DirectX 12 của app (VKD3D)". Chỉ có nút khi driver có Vulkan 1.3 và lần mở dùng DXVK 2.x. App không bao giờ tự bật.
  Game có hiện cửa sổ chờ, nạp `d3d12.dll` rồi thoát với mã lỗi mà chưa đưa ra khung hình nào thì bảng "Game tắt khi mở
  DirectX 12" (`dx12-ended`) tự hiện.

### Lỗi 3: engine Magine

- **Nhận diện (`GameExeResolver.isMagine`, bản Python trong `agvn_profile_lib.py`):** có `content/catalog.json`, và tệp
  `.pak` trong `content/` bắt đầu bằng 8 byte `GEPK0001`.
- **Game đã thêm từ trước, đang lưu là UNKNOWN:** nhận engine Magine ở lần mở kế tiếp (`AgvnEngineRecheck`, như SRPG
  Studio), rồi được bật VKD3D ngay lần đó.
- Chưa đặt sẵn `args`/`env` riêng cho Magine (như `MAGINE_DEVICE_CLASS=mobile`): các giá trị đó đổi chất lượng hình,
  nên vẫn để cho `agvn-profile.json` của từng game.

### Lỗi 5: `d3d12.dll` gói kèm cạnh exe

- `WineUtils.applySystemTweaks` đặt `d3d12` và `d3d12core` là `native,builtin` trong registry của mọi container. Vì
  vậy một `d3d12.dll` nằm cạnh exe đã được nạp trước bản của Wine, không cần `dllOverrides`.
- `GameDllOverrides` bỏ qua các DLL đồ hoạ là đúng: thêm chúng vào `WINEDLLOVERRIDES` sẽ đè lựa chọn của DXVK/VKD3D.
- Trong báo cáo, lúc thử, DLL và `dllOverrides` được thêm cùng một lần. Nên chưa có bằng chứng là chỉ DLL thôi thì
  không đủ.

### Chưa sửa

- **Lỗi 2, phim qua Media Foundation chỉ 7–15 FPS:**
  - Cần đo trên máy:
    - Bỏ `WINE_DO_NOT_CREATE_DXGI_DEVICE_MANAGER` cho riêng game này (biến của game đặt `0`), xem DirectX 12 có đi
      được đường texture không.
    - Bật `GST_DEBUG=4` để biết bộ giải mã (avdec_h264) dùng bao nhiêu luồng.
  - Máy lúc đó dùng 4 GB swap, RAM trống chỉ 128–200 MB, `kswapd0` ăn 11% CPU. Thiếu RAM có thể là một phần nguyên
    nhân.
- **Lỗi 4, chữ game in ra stdout không vào nhật ký:**
  - Cần thử trong Wine xem stdout của game mở qua `agvn-winhandler.exe` có tới được Wine không. Máy cloud lần này
    không chạy được Wine (wineserver văng `free(): invalid pointer` ngay lúc mở), nên chưa thử được.
  - Một khả năng: thư viện C của game đệm stdout khi nó không phải màn hình console. Chữ chỉ ra theo từng khối 4 KB,
    hoặc lúc game thoát, nên mất khi game bị tắt ngang.
- **Thử máy:**
  1. Bản gốc của game (không DLL VKD3D cạnh exe, không `dllOverrides`): vào được game. `su-kien.txt` có dòng
     "Game chỉ vẽ bằng DirectX 12 (engine Magine)", và log có `vkd3d-proton`.
  2. `su-kien.txt` dòng đầu: "engine MAGINE".
  3. Một game Unity hoặc Unreal: không có dòng VKD3D đó, chạy như trước.

## "Chạy nhẹ": giữ phím ảo thì ngón chạm game bị nuốt, không vừa đi vừa xoay được (bản 0.1.106)

Báo cáo ngày 23/11/2026: Dâm Từ Phủ (Godot 4.7.2, 3D góc nhìn thứ nhất), POCO F8 Pro, bản 0.1.102. Bộ phím "2D", xoay góc
nhìn bằng cách kéo ngón trên màn.

- **Hiện tượng:**
  - Chỉ kéo, hoặc chỉ giữ ▲: được.
  - Kéo trước rồi giữ ▲: vừa đi vừa xoay được.
  - Giữ ▲ trước rồi kéo ngón khác: không xoay.
  - Đang đi và xoay, nhấc ngón xoay rồi đặt lại: hết xoay, tới khi nhả hết các ngón.
- **Vì sao:**
  - View phím ảo (`AgvnLightKeys`) phủ kín màn, nằm trên view của game.
  - Khi view phím đang giữ một ngón, Android gắn thẳng ngón mới vào nó, không hỏi nó có nhận không
    (`ViewGroup.dispatchTouchEvent`). View phím bỏ qua ngón không trúng phím, nên game không bao giờ thấy ngón đó.
  - Không có dòng nhật ký nào.
  - Mọi game "Chạy nhẹ" đều bị, không riêng Godot: HTML, Ren'Py, RPG Maker XP/VX/VX Ace cũng dùng chung view phím này.
- **Sửa (`AgvnTouchSplit`, `AgvnTouchGroups`, gọi từ `dispatchTouchEvent` của cả bốn màn chơi):**
  - Mỗi ngón lúc chạm xuống được giao hẳn cho một bên, tới khi nhấc lên:
    - Trúng phím thì cho phím.
    - Còn lại cho game, và cho thanh công cụ, menu nằm trên phím. Chỗ phím nằm dưới thanh công cụ hay menu thì vẫn
      thuộc thanh công cụ, menu.
  - Mỗi bên chỉ nhận ngón của mình:
    - Ngón đầu tiên của một bên là `DOWN`, ngón sau là `POINTER_DOWN`.
    - Nhấc ngón cuối của một bên là `UP`. `CANCEL` thì cả hai bên nhận.
    - Sự kiện có ngón của cả hai bên được tách làm hai, mất các điểm đọc giữa hai sự kiện. Sự kiện chỉ có ngón của
      game thì đi nguyên như cũ.
  - Phím ảo đang ẩn hay đang sửa phím: chạm đi như trước.
  - Godot: nút chuột của phím ảo bấm ở chỗ ngón chạm game sau cùng. Trước đây có lúc nó bấm ngay ở chỗ phím.
- **Phía game:** Godot chỉ giả chuột từ ngón đầu tiên của nó. Game Godot muốn xoay bằng ngón thứ hai phải tự đọc
  `InputEventScreenDrag` (index > 0). Bản Player của Dâm Từ Phủ đã có autoload `AgvnCham` làm việc này.
- **Thử máy (Dâm Từ Phủ, bản `INSHI-YASHIKI-AGVN-PLAYER`):**
  1. Giữ ▲ trước, rồi kéo ngón phải: vừa đi vừa xoay.
  2. Đang giữ ▲, nhấc ngón phải rồi kéo lại nhiều lần: vẫn xoay.
  3. Kéo trước, rồi giữ ▲: như cũ.
  4. Giữ ▲ và bấm Shift cùng lúc: vẫn chạy nhanh, nhả ra không kẹt phím.
  5. Đang giữ ▲, chạm ⌨, Sửa, Ẩn, ☰ trên thanh công cụ: nút vẫn ăn. Mở menu ☰ rồi chạm chỗ có phím dưới menu: menu
     nhận.
  6. Game 2D, Ren'Py, HTML "Chạy nhẹ": chạm menu như cũ. Chế độ sửa phím kéo phím như cũ.

## Game HTML nóng máy khi đứng yên: màn vẫn 120 Hz (bản 0.1.107)

Báo cáo ngày 24/11/2026: BLACKBOOK80 (RPG Maker MZ 1.10.0), POCO 2510DPC44G (HyperOS), bản 0.1.102. Để game đứng yên ở
màn tiêu đề, vỏ máy lên 51°C, CPU 84°C.

- **Số đo:**
  - WebView và app dùng khoảng 1,4 nhân liên tục.
  - Chính game chỉ khoảng 4–5% một nhân: 120 lần gọi `requestAnimationFrame` một giây, 60 khung vẽ.
  - `dumpsys display`: `mActiveRenderFrameRate=120`, `render: (0.0 120.0)`, dù app đã xin chế độ 60 Hz.
- **Vì sao:**
  - `AgvnRefreshCap` chỉ xin chế độ 60 Hz (`preferredDisplayModeId`). HyperOS vẫn để tốc độ vẽ tới 120, nên trang game và
    WebView làm việc 120 lần một giây.
  - Bộ đếm FPS của app (HUD, kiểm tra game chậm) tự chạy một vòng `requestAnimationFrame` không bao giờ dừng. WebView vì
    thế làm việc ở mọi lần quét của màn, kể cả trang đứng yên.
  - Phím ảo mờ (độ mờ là alpha của cả view phủ kín màn) bị Android vẽ qua một lớp đệm to bằng màn hình ở mỗi khung game
    vẽ. Phím không tự vẽ lại; nhưng mỗi khung của WebView, cả cửa sổ được ghép lại và lớp đệm đó được dựng lại.
- **Sửa:**
  - `html-frame.js` (tài sản mới) bọc `requestAnimationFrame` của trang:
    - Trang được gọi tối đa 60 lần một giây, đúng vào các lần quét của màn, không dồn bù sau một khung chậm.
    - Màn 60 Hz thì mọi lần quét vẫn đi như cũ. Người chơi bật "Tần số quét cao" thì không giới hạn.
    - Game RPG Maker MV/MZ, NW.js, Electron: chạy trước script của engine, cùng `html-compat.js`. Trang HTML khác:
      chạy khi trang tải xong.
    - Nó đếm khung trang được gọi (`window.__agvnFrame.frames`).
  - `AgvnHtmlKeys.FPS` đọc số đếm đó, không tự chạy vòng nào nữa. Trang đứng yên thì 0 FPS, mà kiểm tra game chậm coi
    là màn đứng yên.
  - `AgvnRefreshCap` xin thêm `preferredRefreshRate = 60`. Từ Android 15: tắt việc chạm làm màn nhảy lên tần số cao
    (`setFrameRateBoostOnTouchEnabled(false)`), và view WebView xin 60 khung (`setRequestedFrameRate`). Vẫn như cũ khi bật
    "Tần số quét cao".
  - `AgvnLightKeys.hasOverlappingRendering()` trả `false`: độ mờ được tính vào từng hình của phím, không vẽ qua lớp đệm
    to bằng màn. Áp cho mọi game "Chạy nhẹ".
  - `tools/agvn/tests/html_frame_sim.js` chạy thử ở màn 60, 90, 120 và 144 Hz.
- **Không đổi:** game vẫn chạy 60 khung như nó được làm ra; tốc độ game không đổi. Màn 60 Hz không khác gì.
- **Tuỳ chọn 30 khung:** có từ 29/12/2026 cho RPG Maker MV/MZ, mặc định tắt: "30 FPS, mát máy" (`hieu-nang-moi-may.md`).
- **Thử máy (BLACKBOOK80, để yên ở màn tiêu đề 10 giây):**
  1. HUD hiện khoảng 60 FPS, không phải 120.
  2. `dumpsys display | grep mActiveRenderFrameRate`: 60 nếu HyperOS nghe theo. Nếu vẫn 120, số đo luồng vẫn phải giảm:
     `CrRendererMain`, `RenderThread`, `Chrome_InProcGpu` thấp hơn hẳn so với bản 0.1.102.
  3. Chơi thử: nhân vật đi, nhạc, hiệu ứng đúng tốc độ.
  4. Bật "Tần số quét cao": HUD lại theo tần số của màn.
  5. Game Ren'Py, Godot "Chạy nhẹ": phím ảo vẫn mờ như cũ, độ mờ chỉnh được.

## Bàn phím Android tự bật ở màn tiêu đề; phim WMV3 của game 32-bit đen màn mà app không báo (bản 0.1.108)

Báo cáo ngày 24/11/2026: Sickly Days and Summer Traces (KiriKiri Z 32-bit, Proton 9.0 arm64ec, FEXCore 2601), POCO F8
Pro.

### Lỗi 1: bàn phím Android tự bật dù game không có ô nhập chữ

- **Hiện tượng:** khoảng 3 giây sau khi cửa sổ game hiện, bàn phím Android bật lên che hơn nửa màn hình.
  - `su-kien.txt`: "Game có ô nhập chữ (con trỏ nhập chữ của Windows): mở bàn phím".
  - Các game khác cũng có dòng "mở bàn phím": Afternoon Affairs, Oppai Spy Gakuen, Scream, Taimanin Yukikaze
    (KiriKiri); Aura 2, Cyber100, Interns, Love Mansion, Sexpatch... (Unity); Apartment Story (GameMaker).
- **Vì sao:** `agvn-winhandler.exe` báo "có ô nhập chữ" (`AGVN_STATE_TEXT_CARET`) mỗi khi luồng của game có caret của
  Windows. KiriKiri, Unity, GameMaker đặt một caret ngay trong cửa sổ game để đặt chỗ khung gõ (IME), dù không có ô nào
  để gõ.
- **Sửa (`agvn-winhandler.exe` 6, `app/src/main/cpp/agvn/field-caret.h`):**
  - Caret chỉ tính là ô nhập chữ khi nằm trong một ô nhập thật của Windows: lớp có chữ "edit" (Edit, RichEdit20W,
    RICHEDIT50W, ô nhập .NET `WindowsForms10.EDIT...`, `TEdit` của Delphi), "memo" (`TMemo`) hoặc "textbox"
    (`ThunderRT6TextBox` của Visual Basic).
  - Caret trong cửa sổ của chính game (`TVPMainWindow`, `UnityWndClass`, `YYGameMakerYY`...) không mở bàn phím nữa.
  - Ô game tự vẽ vẫn được nhận như trước, qua input context (`AGVN_STATE_TEXT_INPUT`): Ren'Py, SDL, Unity, Godot.
  - Nút [⌨] vẫn mở bàn phím lúc nào cũng được.
- **Kiểm:**
  - `scripts/agvn/winhandler/test/field-caret-test.c`: quy tắc tên lớp, chỉ cần gcc; chạy qua ở máy cloud.
  - `run-caret-test.sh`: thử trong Wine trên PC (caret trong cửa sổ game, rồi ô EDIT, rồi caret trong cửa sổ game lại).
    Wine 9.0 của máy cloud lần này hỏng ngay khi tạo prefix ("free(): invalid pointer", cả với `cmd /c echo`), nên chưa
    chạy được ở đây.
- **Chưa làm:** tuỳ chọn theo game "Tự mở bàn phím" (báo cáo đề nghị). Khi caret không còn làm bàn phím tự bật, tuỳ
  chọn này không còn cần. Ô game tự vẽ mà không ai gõ thì app tự nhớ theo game (sau bản 0.1.148).

### Lỗi 2: phim WMV3 chỉ có tiếng, màn đen hay trắng suốt độ dài phim, app không báo gì

- **Hiện tượng:**
  - Phim mở đầu (WMV3 1920×1080, WMA Pro): màn đen tới giây 94 mà vẫn có tiếng.
  - Phim chuyển cảnh: màn trắng.
  - Không có thanh báo, không bỏ qua phim.
- **Vì sao Wine không giải mã:**
  - Game 32-bit đọc phim bằng cách cũ của Wine (`AgvnMedia32`, bản 0.1.96).
  - Proton 9 đưa phim WMV3 cho `avdec_wmv3` mà không có sequence header (`codec_data`), nên bộ giải mã từ chối, như
    `AgvnWine10` ghi từ trước.
  - Proton 10 phát được, và `AgvnMovieWatch` có sẵn thanh "Chạy lại bằng Wine mới" và "Bỏ qua phim" cho đúng chuyện này.
- **Vì sao thanh không hiện (nhiều khả năng, chưa có nhật ký để chắc):**
  - `AgvnMovieRules` chỉ nhận một phim không phát được khi 100 dòng lỗi trải dài ít nhất 1 giây trong 5 giây.
  - Với cách đọc cũ, bộ giải mã có thể nhận cả phim một lúc và bỏ hết khung trong một đợt ngắn hơn 1 giây: 6905 dòng
    "Failed to push transform input", rồi im. Đợt đó bị coi là bộ giải mã đang thử định dạng, như test cũ đặt ra.
- **Sửa (`AgvnMovieRules`):**
  - Thêm một cách nhận: 200 khung bị bỏ ("Failed to push transform input", mỗi dòng một khung) trong 10 giây, dù dồn sát
    nhau, là phim không phát được.
  - Cách cũ vẫn giữ.
  - Vài khung bị bỏ thưa thớt (10 một giây) vẫn không tính.
  - Dòng "Failed to find any element factory ... type 64x" không dùng làm dấu hiệu: đó chỉ là lúc Wine tìm bộ phân tích
    (parser) cho WMV, không có là bình thường.
- **Không làm:**
  - Sửa `codec_data` trong Wine: phải dựng lại Proton 9. Proton 10 đã phát được loại phim này, nên app đề nghị chuyển.
  - Quét `.wmv` lúc thêm game để chuyển sẵn sang Proton 10: chuyển Wine tốn gần 900 MB và đổi cách chạy của game, nên
    chỉ đề nghị khi phim thật sự không phát được (luật "Fixes Apply to Every Phone").
- **Thử máy (Sickly Days bản gốc, có phim):**
  1. Ở phim mở đầu: thanh "Phim trong game không phát được" hiện trong vài giây. `su-kien.txt` có dòng "Phim trong game
     không phát được: WMV3 1920x1080…".
  2. "Chạy lại bằng Wine mới": game mở lại trên Proton 10, phim có hình.
  3. "Bỏ qua phim": phim dừng (nhấp chuột hoặc Esc), hoặc app báo không bỏ qua được.
  4. Màn tiêu đề: bàn phím Android không tự bật. Ô nhập tên trong Cài đặt của game: bàn phím tự bật nếu đó là ô nhập
     của Windows hay ô game bật nhập chữ cho nó; nếu không, bấm [⌨] để gõ.

## Game RPG Maker XP/VX/VX Ace chạy bằng Wine bị đảo màu đỏ và xanh dương (bản 0.1.109)

Báo cáo ngày 25/11/2026: Kim Dung Quần Hiệp Truyện 5 (RPG Maker, nhiều Win32API nên phải "Chạy bằng Windows"),
Xiaomi 2510DPC44G, Android 16, Proton 9 arm64ec, bản 0.1.102.

- **Hiện tượng:**
  - Đỏ và xanh dương đổi chỗ: chữ AGVN vàng hiện thành xanh dương, da người xanh, áo xanh thành vàng.
  - Chỉ đúng màu khi người chơi tự vào Cấu hình → Hình ảnh → Định dạng bề mặt = RGBA.
- **Vì sao chưa chắc:**
  - Mặc định của container là `bgra8`: X server cấp bộ đệm HAL BGRA (định dạng 5). Thứ tự màu X server báo cho Wine
    (visual R=0xff0000, B=0x0000ff) khớp với BGRA, và `copyArea1` chép điểm ảnh không đổi gì.
  - Trình vẽ Vulkan nhập bộ đệm theo định dạng trình điều khiển GPU báo (`importAHBToWinTex`). Vậy đảo màu có thể do
    trình điều khiển của máy đó, hoặc do đường vẽ mà RGSS dùng (Direct3D 8/9 qua wined3d và OpenGL, rồi qua lớp
    Vulkan), chưa phân định được khi chưa có nhật ký.
  - Đã biết chắc một điều: trên máy báo lỗi, `rgba8` cho màu đúng.
- **Sửa:**
  - `AgvnSurfaceFormat.defaultFor`, gọi từ `Shortcut.getSurfaceFormat`: game có engine `RPGMAKER` (XP/VX/VX Ace) mà
    Wine chạy (không phải mkxp-z "Chạy nhẹ") dùng `rgba8` khi chưa ai đặt định dạng.
    - Áp lúc mở game, nên game đã thêm từ trước cũng được, không cần thêm lại.
    - Hồ sơ game hay người chơi đặt định dạng thì giữ.
    - Game khác dùng định dạng của container như cũ.
  - `agvn-profile.json` nhận `"settings": {"surfaceFormat": "rgba8"}` (hoặc `"bgra8"`), giá trị khác bị từ chối
    (`AgvnProfileSettings`, `tools/agvn/agvn_profile_lib.py`).
    - App từ 0.1.108 trở về trước từ chối cả hồ sơ có khoá này. Chỉ thêm vào hồ sơ game sau khi bản 0.1.109 phát hành.
    - Game RPG Maker chạy Wine không cần khoá này: đã có mặc định.
- **Bộ phím riêng của game (cùng báo cáo):** `"controls"` của `agvn-profile.json` nhận thêm tên một tệp `.icp` trong thư
  mục game, ví dụ `"controls": "phim-ao.icp"` (`AgvnProfileControls`).
  - Game hành động cần phím chữ (A S D F G, Q W E R T, Z X C) trước phải tự "Nhập bộ phím".
  - Lúc "Thêm game", tệp thành một bộ phím ảo mang tên game, với số hiệu ngoài vùng 9000–9099 của các bộ AGVN. Game
    dùng nó như người chơi đã chọn, nên app không tự chọn bộ khác đè lên. Áp cho cả game Windows lẫn "Chạy nhẹ".
  - Bộ phím ghi nhớ tệp gốc (`agvnSource`): thêm game lại thì cập nhật đúng bộ đó, không tạo thêm. Phím người chơi sửa
    trong game nằm ở một bản sao riêng, thêm game lại không đụng tới.
  - Tệp phải nằm trong thư mục game và là bộ phím ảo (JSON có `elements`). Nếu không, hồ sơ bị từ chối với lý do rõ ràng
    (`AgvnProfileValidator`, `tools/agvn/agvn_profile_lib.py`). `tao-agvn-profile.py --controls phim-ao.icp` ghi được.
  - App bản 0.1.108 trở về trước từ chối hồ sơ có `controls` là tên tệp.
- **Thử máy:**
  1. Kim Dung Quần Hiệp Truyện 5 (`runner: wine`): thêm game, bấm Chơi, không chỉnh gì. Chữ AGVN màu vàng, màn tiêu
     đề tông đỏ vàng.
  2. Một game RPG Maker XP/VX/VX Ace "Chạy nhẹ" (mkxp-z): như cũ.
  3. Một game Unity hay KiriKiri: màu như cũ.
  4. Nếu có máy khác (nhất là máy không phải Snapdragon), thử lại bước 1. Nếu máy đó lại đảo màu với `rgba8`, thì lỗi
     nằm ở trình điều khiển, phải sửa ở trình vẽ chứ không theo engine.
  5. Bộ phím riêng: trong app làm bộ phím có phím chữ, "Xuất" ra `.icp`, chép vào thư mục game, ghi
     `"controls": "<tên tệp>.icp"` vào `agvn-profile.json`, rồi thêm game. Phím ảo của game là bộ đó. Thêm game lần nữa:
     không thêm bộ phím trùng tên.

## "Chạy nhẹ" Ren'Py: game dừng trước màn hình đầu thì văng về thư viện, không báo gì (sau bản 0.1.109)

Báo cáo ngày 26/11/2026: Summer Time Saga (bản Việt hoá), Xiaomi 23078PND5G (Dimensity 9200+, Mali-G715), Android 13,
bản 0.1.109. Bấm Chơi ba lần, lần nào cũng văng ngay.

- **Nhật ký:** Ren'Py nạp script thì lỗi ở `game/src/+config.rpy` dòng 2:
  `ModuleNotFoundError: No module named 'saga'`.
  - Ren'Py 8.5.3 của "Chạy nhẹ" chỉ nhập được module Python dạng mã nguồn `.py` trong `game/`,
    `game/python-packages/` và gói `.rpa`, hoặc từ thư mục game. Gói `saga` của game không ở dạng đó: có thể là thư
    viện biên dịch cho Windows, `.pyc` của Python khác, hay nằm trong `lib/` của bản Windows. Chưa biết chắc khi chưa
    xem thư mục game.
  - Bản Windows có Python riêng của game nên chạy được.
- **Lỗi của app:**
  - `AgvnRenpyActivity.finish()` đã có hộp thoại "Game chưa mở được" kèm nút "Chạy bằng Windows".
  - Nhưng Ren'Py trên Android kết thúc bằng `finishAndRemoveTask()` rồi `System.exit(0)` ngay sau đó
    (`renpy/bootstrap.py`). Tiến trình tắt khi hộp thoại vừa bắt đầu dựng (4 ms sau trong logcat), nên người chơi không
    thấy gì.
  - Phiên lại ghi là "đã báo" (`AgvnLightSession.shown`), nên "Tự sửa lỗi" ở thư viện cũng im.
- **Sửa:**
  - `AgvnRenpyActivity.finishAndRemoveTask`: trước màn hình đầu, luồng của Ren'Py đứng chờ ở đây. Hai nút của hộp thoại
    ("Đóng", "Chạy bằng Windows") kết thúc tiến trình như trước.
  - Hộp thoại ghi thêm dòng lỗi của `traceback.txt` lần chạy này (`AgvnRenpyGame.errorSince`). Phiên cũng ghi dòng lỗi
    đó thay cho câu chung.
  - Sau bản 0.1.148, hộp này dùng chung cho Ren'Py và Godot (`AgvnLightFailure`). Dòng lỗi tiếng Anh được đổi thành một
    câu nói lý do: thiếu phần chỉ bản Windows có, làm bằng bản mới hơn, tệp thiếu hay hỏng, hết RAM, đầy bộ nhớ,
    không bật được cách vẽ hình, lỗi khác. Dưới đó là cách làm tiếp, rồi dòng gốc chữ nhỏ. Có thêm nút "Gửi nhật ký
    cho AGVN"; gửi xong hộp hiện lại.
  - "Xuất nhật ký lỗi" (gói chung ở Cài đặt) nay có lần chạy "Chạy nhẹ" gần nhất (`chay-nhe.txt`) và nhật ký
    Ren'Py của nó (`renpy/log.txt`, `traceback.txt`...). Trước đây dòng lỗi chỉ nằm trong logcat.
- **Thử máy:**
  1. Một game Ren'Py 8 có lỗi khi nạp script (ví dụ thêm `init python early: import khong_co_module_nay` vào một
     `.rpy` của game thử): bấm Chơi. Hộp thoại "Game chưa mở được" hiện, có dòng
     `ModuleNotFoundError: No module named 'khong_co_module_nay'` chữ nhỏ dưới câu "Game cần một phần chỉ có trong bản
     Windows của nó". Bấm "Gửi nhật ký cho AGVN": gom xong, đóng lại thì hộp hiện lại. Bấm "Chạy bằng Windows": game
     mở bằng Wine. Lần sau bấm Chơi thì game vẫn chạy bằng Windows.
  2. Bấm "Đóng": về thư viện, "Tự sửa lỗi" không hỏi lại.
  3. Một game Ren'Py 8 bình thường: mở, chơi, thoát game như cũ. Không có hộp thoại, không bị treo khi thoát.
  4. "Xuất nhật ký lỗi" ở Cài đặt sau bước 1: gói có `chay-nhe.txt` và `renpy/traceback.txt`.
  5. Một game Godot 4 hỏng (dự án trống có `run/main_scene` trỏ tới một cảnh không có, xuất bản Windows): cùng hộp,
     câu gốc là lỗi trong `godot.log`, đủ ba nút như bước 1.

## KiriKiri: chọn độ phân giải bằng khổ game thì bị đổi sang 4:3, game không phủ màn (sau bản 0.1.110)

Báo cáo ngày 27/11/2026: một game KiriKiri khổ 1920x1080, máy POCO màn 2510x1156, Proton 9 arm64ec.

- **Hiện tượng:** chọn "1920x1080 (16:9)" hay gõ 1920x1080 thì lệnh chạy vẫn là `/desktop=shell,1920x1440`. Cấu hình mở lại
  cũng thấy 1920x1440. Màn ảo 4:3 trên máy màn dài nên game 16:9 chỉ chiếm khoảng 60 % bề ngang.
- **Vì sao app đổi:** KAG3 tự vào toàn màn hình khi màn không lớn hơn game, kể cả bằng game, và toàn màn hình của nó
  treo đen trong Wine (bản 0.1.20). `AgvnKirikiriScreen.larger` nên cấp màn lớn hơn game, nhưng lấy từ danh sách khổ 4:3
  (`TALLER`).
- **Sửa:** màn được nới theo đúng tỉ lệ của màn đã chọn, đến khi chứa được game và thanh tiêu đề, thanh menu
  (`FRAME_ROOM` 64 px). Mỗi cạnh làm tròn lên bội số 8. Ví dụ: 1920x1080 cho game 1920x1080 thành 2040x1144; 1280x720 cho
  game 1280x720 thành 1400x784; 800x600 (4:3) vẫn giữ 4:3, thành 1280x960 cho game 1280x720. Danh sách 4:3 chỉ còn dùng
  khi không đọc được màn đang chọn.
  - Game đã thêm từ trước, có màn lớn hơn game rồi (ví dụ 1280x1024), giữ nguyên màn đó.
- **Thử máy:**
  1. Game KiriKiri khổ 1920x1080: Cấu hình → Hình ảnh → 1920x1080, mở game. `moi-truong.txt` ghi
     `/desktop=shell,2040x1144`. Game chạy trong cửa sổ, cao gần hết màn, không đen màn.
  2. Game KiriKiri 1280x720 thêm mới ở mức máy mặc định: màn 1400x784, game chạy trong cửa sổ.
  3. Một game KiriKiri đã thêm từ trước: màn như cũ.

## Adreno 8xx: driver OpenGL freedreno không mở được GPU, game OpenGL tắt sau vài giây (sau bản 0.1.110)

Báo cáo ngày 27/11/2026: Kim Dung Quần Hiệp Truyện 5 (RPG Maker chạy bằng Wine), Xiaomi 25053RT47C (Adreno 825), Android
17, Turnip 26.2.0, bản 0.1.110. Bấm Chơi bốn lần, lần nào game cũng tắt sau 9 giây, mã thoát 0.

- **Nhật ký:** với Turnip, OpenGL dùng driver freedreno (`GALLIUM_DRIVER=freedreno`, `MESA_LOADER_DRIVER_OVERRIDE=kgsl`).
  Mesa của driver này không nhận ra Adreno 825: `MESA-LOADER: failed to retrieve device information`,
  `failed to load driver: kgsl`, rồi GLX lỗi `BadImplementation`. Vulkan (Turnip) thì vẫn chạy.
- **Sửa:**
  - Khi dòng `failed to load driver: kgsl` có trong nhật ký Wine, app ghi nhớ cho máy đó (theo bản app) rằng freedreno
    không mở được GPU (`AgvnOpenGlCheck.freedrenoFailed`). Từ đó mọi game trên máy chạy OpenGL qua Vulkan bằng Zink
    (`GALLIUM_DRIVER=zink`, `MESA_LOADER_DRIVER_OVERRIDE=zink`), như trên các driver khác.
  - Lần game tắt vì lỗi này (tắt trong vòng một phút), app tự mở lại game ngay, lần này với Zink, không hỏi. Từ
    29/12/2026 theo luật chung ở mục "Khi nào app tự làm" (nhiều nhất một lần cho mỗi lần bấm "Chơi", tắt được cho từng
    game); không được tự mở lại thì lần bấm "Chơi" sau vẫn chạy bằng Zink.
  - Không bật theo tên GPU: Adreno nào mà freedreno mở được thì vẫn dùng freedreno như cũ. Bản app mới có thể mang Mesa
    nhận ra GPU, nên mỗi bản app thử lại freedreno một lần.
  - `su-kien.txt` ghi lý do: "OpenGL chạy qua Vulkan (Zink): driver OpenGL freedreno không mở được GPU của máy này".
- **Thử máy:**
  1. Máy Adreno 825: mở Kim Dung Quần Hiệp Truyện 5. Lần đầu game tắt rồi tự mở lại; lần này `moi-truong.txt` ghi
     `GALLIUM_DRIVER=zink`, game vào màn tiêu đề. Các lần sau mở thẳng bằng Zink.
  2. POCO F8 Pro (Adreno 830): một game RPG Maker XP và một game OpenGL vẫn dùng freedreno nếu trước đây chạy được.
- **Sửa thêm ngày 01/12/2026 (C7, theo luật mới "bật trước khi lỗi"), chưa thử máy:**
  - **Adreno 825 khỏi văng lần đầu.** Em mở tệp driver đang gói (`opengl_freedreno.tzst`, Mesa 26.3.0-devel): danh sách
    GPU của nó có Adreno 810, 829, 830, 840, không có 825. Máy có GPU tên đúng "Adreno (TM) 825" giờ chạy OpenGL qua
    Zink ngay từ game đầu tiên (`AgvnOpenGlCheck.NOT_KNOWN`, mã có ghi báo cáo ngày 27/11/2026). GPU khác không đổi gì.
  - **Hết cảnh văng lại sau mỗi lần cập nhật.** Trước đây app nhớ "freedreno không mở được" theo bản app, nên mỗi lần
    cập nhật, game OpenGL đầu tiên lại tắt một lần rồi mới tự mở lại. Giờ app nhớ theo bản driver đang gói
    (`FREEDRENO_BUILD`). Chỉ khi đổi tệp driver mới thử lại freedreno. Máy đã bị ghi nhớ từ bản trước được giữ nguyên.
  - Test `theBundledFreedrenoIsTheOneItsGpuListWasMadeFor` so mã SHA-256 của tệp driver: ai đổi tệp thì test nhắc tăng
    `FREEDRENO_BUILD` và soát lại danh sách.
  - `su-kien.txt` ghi "driver OpenGL freedreno của bản này chưa biết GPU Adreno (TM) 825" khi bật theo tên GPU.
  - **Thử máy:** máy Adreno 825 mới cài app (hoặc xóa dữ liệu app): mở một game OpenGL (RPG Maker chạy bằng Wine). Game
    vào ngay, không tắt lần nào. Cập nhật app lên bản sau: game vẫn vào ngay.
- **Nhớ nhầm máy hỏng driver khi hai container dùng hai driver OpenGL (sau bản 0.1.148), chưa thử máy:**
  - **Vì sao:** tệp driver OpenGL nằm ở `usr/lib`, mọi container dùng chung, còn dấu "đang cài driver nào" lại ghi riêng
    trong từng container (`installedOpenGLDriver`). Game ở container kia đổi tệp sang Zink thì game ở container này vẫn
    tưởng là freedreno. Bộ Zink không có `kgsl` nên cũng ra `failed to load driver: kgsl`, và app nhớ luôn là GPU của máy
    không chạy được freedreno.
  - **Sửa:** dấu nằm cạnh tệp (`usr/lib/.agvn-opengl-driver`, `AgvnGlDriver`). App chỉ nhớ "freedreno không mở được" khi
    tệp đang cài đúng là của freedreno. Lần mở game Windows đầu tiên sau khi cập nhật, app cài lại driver một lần.
  - Máy có từ hai container đã ghi dấu trở lên có thể đã nhớ nhầm, nên app quên điều đã nhớ đúng một lần để thử lại
    freedreno (`AgvnOpenGlCheck.forgetMixedUp`). Máy chỉ có một container giữ nguyên điều đã nhớ.
  - **Test:** `AgvnGlDriverTest` (game của hai container mở xen kẽ, giải nén lỗi, máy nào có thể đã nhớ nhầm).
  - **Thử máy:** máy Adreno dùng Turnip, một game OpenGL ở Proton 9 (driver Turnip) và một game ở Proton 10 (driver
    "System"), mở xen kẽ vài lần: cả hai đều lên hình, `moi-truong.txt` của game đầu luôn có `GALLIUM_DRIVER=freedreno`.

## `"locale"` sửa trong agvn-profile.json sau khi thêm game không có tác dụng (sau bản 0.1.110)

Báo cáo ngày 27/11/2026 (phiếu KiriKiri 2.30 bản Trung): thêm `"locale": "zh_CN"` vào hồ sơ của game đã thêm,
`moi-truong.txt` vẫn ghi `LC_ALL=ja_JP.UTF-8`. Phải dùng `"env": {"LC_ALL": "zh_CN.UTF-8"}` mới đổi được.

- **Vì sao:** `LC_ALL` của game chỉ được ghi một lần lúc "Thêm game" (`AgvnGameImporter`). Lúc mở game app đã đọc lại
  `env`, `dllOverrides`, `args` và `exe` của hồ sơ sửa sau cùng (`AgvnProfileEnv.atLaunch`), nhưng chưa đọc lại `locale`.
- **Sửa:** `AgvnProfileLocale.atLaunch`, gọi cùng chỗ đó.
  - Locale hồ sơ cho bây giờ thay locale nó cho lần trước (ghi nhớ ở `agvnProfileLocale`). Locale người chơi hay "Tự sửa
    lỗi" đã chọn từ đó thì giữ.
  - Game thêm từ trước chưa có ghi nhớ: lấy tệp hồ sơ còn lại (trong thư mục game và bản sao của app) làm mốc lúc thêm.
    Không có tệp đó thì chỉ đổi khi `LC_ALL` của game vẫn là cái app tự cho (ví dụ `ja_JP.UTF-8` của game KiriKiri).
  - `su-kien.txt` ghi "đổi locale từ khi thêm game, nay LC_ALL=...".
- **Thử máy:**
  1. Game KiriKiri đã thêm: ghi `"locale": "zh_CN"` vào `agvn-profile.json` trong thư mục game, mở game.
     `moi-truong.txt` ghi `LC_ALL=zh_CN.UTF-8`. Bỏ khoá đó, mở lại: về `ja_JP.UTF-8`.
  2. Game đã được "Tự sửa lỗi" đổi sang tiếng Trung, hồ sơ không có `locale`: mở lại vẫn `zh_CN.UTF-8`.

### KiriKiri 2.30.2.420 bản Trung báo hộp lỗi trống chữ: chưa sửa, đã loại trừ hai nguyên nhân

- Người báo đã thử cùng dữ liệu với năm tổ hợp: exe gốc nén UPX và exe đã `upx -d`, mỗi cái với `ja_JP.UTF-8` và
  `zh_CN.UTF-8`, đều ra hộp lỗi rỗng; exe 2.32.2.426 kèm krmovie.dll 1.4.0.3 thì chạy. Vậy không phải UPX, không phải
  bảng mã.
- Đã kiểm thêm: Wine của app (Proton 9, liên kết bionic) tự đọc biến `LC_ALL`, không cần gói locale của hệ thống, nên
  `zh_CN.UTF-8` có tới Wine thật (bảng mã 936).
- Hộp lỗi là `Application->ShowException` của VCL (tiêu đề là tên exe) với một ngoại lệ không có lời. Chưa biết ngoại lệ
  nào. Cần nhật ký Wine có kênh `seh`, `loaddll`, `file`: bật "Bật debug Wine" trong Cài đặt, đặt
  `"env": {"WINEDEBUG": "+seh,+loaddll,+file,+msgbox"}` trong hồ sơ, mở game một lần rồi "Gửi nhật ký".
- Xem lại ngày 29/12/2026: exe đó không còn trên PC và chưa có nhật ký mới, nên vẫn chưa sửa.

### KiriKiri Z văng trong plugin Delphi/VCL (phiếu 06/10/2026): chưa tìm ra, thiếu dữ liệu

- Engine ghi `C0000005`, đọc địa chỉ 0, ở `<plugin nhập chữ>.dll+0x2FF1`. Plugin tạo cửa sổ `TFormMain` của Delphi. Tệp `.dmp`
  của phiếu không còn trên PC (tìm ngày 29/12/2026), nên không biết hàm Windows nào trả rỗng cho plugin.
- **Cần:** đúng game đó, `"env": {"WINEDEBUG": "+seh,+module"}` trong hồ sơ, chơi mới tới bước nhập tên cho tới khi văng, "Gửi nhật ký",
  kèm tệp `savedata\Kirikiri1.4.0.8-….dmp` và chính plugin. Trong lúc chờ có thể thử "Cho game dùng bộ nhớ theo cách dễ tính hơn".

### Godot "Chạy nhẹ" văng SIGSEGV khi đổi cảnh (phiếu 01/12/2026): đã rõ vì sao, chờ dựng lại engine

- Tombstone: địa chỉ `0x438`, `#00 pc 024ed6bc`, `#01 pc 015e96f4`. BuildId trùng thư viện đang nằm trong app, nên giải được bằng chính
  nó: `#00` là `Viewport::set_input_as_handled` với đối tượng rỗng, `#01` là máy chạy GDScript, dưới đó là Godot đang phát một phím bấm
  cho game (`_unhandled_key_input`, `_push_unhandled_input_internal`, `push_input`).
- Vậy script của game hoặc của bảng cheat gọi `get_viewport().set_input_as_handled()` **sau khi** phím đó đã đổi cảnh:
  `change_scene_to_…` gỡ cảnh cũ khỏi cây ngay, nên `get_viewport()` trả rỗng. Bản Godot để phát hành không kiểm điều đó, trên PC cũng vậy.
  Không phải lỗi khởi tạo OpenGL như phiếu nghi.
- **Tránh ở phía game:** trong `_input`, `_unhandled_input`, `_unhandled_key_input`, gọi `set_input_as_handled()` trước khi đổi cảnh, hoặc
  `if is_inside_tree():` rồi mới gọi.
- **Sửa ở engine:** một chỗ kiểm trong máy chạy GDScript, xem "Còn nợ" trong
  [`scripts/agvn/godot/README.md`](../../scripts/agvn/godot/README.md). Phải dựng lại trên Linux.

## Game tải về bị thiếu hoặc hỏng file: nói thẳng với người chơi (bản 0.1.112)

Anh Sơn yêu cầu ngày 30/11/2026: một game Ren'Py chạy bằng Windows dừng "Before loading the script" với
`error: Error -5 while decompressing data: incomplete or truncated stream` (`renpy/loader.py`, `read_index`).

- **Lỗi đó nghĩa là gì:** một tệp `.rpa` bị cụt đuôi. Mục lục nén zlib nằm ở cuối tệp nên đọc dở thì đứt, và tệp trên
  máy ngắn hơn tệp gốc. Thường do tải hoặc chép chưa xong.
- **Vấn đề:** app không nói đó là lỗi tải, nên người chơi cứ gửi báo lỗi.
  - Mục cũ `corrupt-files` chỉ nhận đúng một câu của Unity.
  - Mục đó chỉ được hỏi khi game "failed". Game đã hiện cửa sổ rồi mới lỗi (Ren'Py mở Notepad với `traceback.txt`)
    thì không bao giờ được hỏi.
- **Sửa (`game-problems.json`):** hai mục đứng đầu danh sách, nên thắng mọi mục khác.
  - `corrupt-files`, hỏi bất kể game đã hiện hình hay chưa (`"when": []`). Nhận các câu sau:
    - zlib `Error -5 while decompressing data` (Ren'Py `.rpa` hay `.rpyc` cụt đuôi);
    - Unity `is corrupted! Remove it and launch`, `The file '…' is corrupted`;
    - Unreal `Corrupt data found, please verify your installation`;
    - Godot `Is the .pck file missing`;
    - RPG Maker trên Windows `Unable to find file …`, mkxp-z `No such file or directory - Graphics/…` (cả `Audio`,
      `Data`, `Fonts`, `Movies`);
    - KiriKiri `Cannot find storage`;
    - RPG Maker MV/MZ `Failed to load: data/…` (cả `img`, `audio`, `movies`, `fonts`, `effects`).
  - `corrupt-files-wine` (điều kiện mới `windows`): Ren'Py `Couldn't find file '…'`, chỉ khi game chạy bằng Wine.
    - Wine tìm file không phân biệt hoa thường như Windows, nên không thấy là thiếu thật.
    - "Chạy nhẹ" chạy trên ổ của Android, có phân biệt hoa thường, nên câu đó có thể chỉ do tên viết khác. Ở đó app
      không nói là lỗi tải.
  - Tiêu đề: "Game tải về bị lỗi: thiếu hoặc hỏng file".
  - Lời giải thích nói rõ đây là lỗi của file game đã tải về, không phải của app hay của máy, rồi cách sửa:
    - xóa thư mục game và tệp nén cũ;
    - tải lại bằng Cốc Cốc hoặc ADM (Advanced Download Manager);
    - trong lúc tải, đừng chuyển qua lại giữa các tab hay ứng dụng khác, và giữ màn hình luôn sáng;
    - tải xong thì giải nén và thêm lại game.
  - Có đủ 6 ngôn ngữ.
- **"Chạy nhẹ":** lỗi của game (traceback Ren'Py, hộp lỗi của trang HTML, lỗi mkxp-z) giờ được đưa vào các dòng
  "Tự sửa lỗi" đọc (`AgvnLightDoctor`), nên các câu trên được nhận ra ở đó.
- **Giải nén trong app (`AgvnUnpackPassword.message`):** tệp nén hỏng hoặc thiếu phần được nói kèm cùng lời khuyên
  tải lại (`agvn_redownload`).
- **Kiểm:** `AgvnDoctorTest.aBrokenDownloadIsToldAsSuch`.
- **Thử máy:** chép một game Ren'Py, cắt bớt cuối một tệp `.rpa`, rồi mở game bằng Windows. Sau khi đóng Notepad,
  "Tự sửa lỗi" hiện "Game tải về bị lỗi: thiếu hoặc hỏng file" cùng lời khuyên tải bằng Cốc Cốc hoặc ADM.

## Game đứng hình mà CPU gần như nghỉ: các luồng chờ nhau, không phải swapchain (bản 0.1.113)

> **Sửa lại ngày 01/12/2026:** báo cáo Kameko (mục bản 0.1.114 bên dưới) cho thấy chỗ đứng này của game Unity 6 +
> Naninovel nhiều khả năng là Mono dò một DLL không có hàng trăm nghìn lần trên bộ nhớ máy, không phải các luồng chờ
> nhau. Mục `froze-waiting` vẫn giữ cho game đứng mà không có dấu hiệu dò tệp.

Báo cáo ngày 30/11/2026: Fuck Everything (Unity 6000.3.11f1, Mono, Naninovel, D3D11 qua DXVK 2.3.1). Máy vivo V2453A,
Snapdragon 8 Elite (SM8735), Adreno 825, Android 16, Proton 9 arm64ec, FEX 2601, app 0.1.112. Gói game của AGVN có
`AGVN.dll` (Việt hóa và bảng cheat) và `Plugins\x86_64\steam_api64.dll`.

- **Game làm gì (10 lần chạy, giống nhau):**
  - Hiện logo Unity, DXVK dựng swapchain hai lần như mọi game Unity.
  - 5 giây sau, game nạp `steam_api64.dll` và khởi động Steam.
  - 1–2 giây sau đó, luồng chính và `UnityGfxDeviceWorker` không chạy thêm mã nào. FPS 0 suốt nhiều phút, luồng bận
    nhất chỉ 1–17% một nhân. `Player.log` dừng sau dòng nạp cheat. Wine không ghi lỗi nào.
  - Không có báo khoá `RtlpWaitForCriticalSection` (`AgvnLockWatch`): Mono và Unity chờ bằng SRW lock, condition
    variable và WaitOnAddress, những thứ Wine không báo.
- **App đã nói sai:** "Tự sửa lỗi" báo `swapchain-frozen` ("đứng hình ngay sau khi đổi chế độ hình"). `AgvnSwapchainStuck`
  chỉ đọc dòng của DXVK, mà sau khi chạy bình thường DXVK không ghi gì nữa.
  - Người chơi bật "Tắt Present Wait" (lần 23:14): vẫn đứng.
  - Bật cả "Đồng bộ khung hình" (lần 23:32): vẫn đứng.
  - Hạ Đồ họa xuống 640×360, tắt mạng của Steam (lần cuối không còn `sendmsg`): vẫn đứng.
- **Nghi nhất:** FEX chạy game với `FEX_HALFBARRIERTSOENABLED=1`. Vé ngày 21/10/2026 (một game Unity đứng mãi lúc nạp
  cảnh, luồng chính chờ khoá) chạy được khi tắt thiết lập này (`AgvnLockFixes`, `emulator-order`). Chưa đo trên máy.
- **Sửa:**
  - **`AgvnSwapchainStuck`:** game nạp hay tìm DLL sau swapchain cuối (dòng `module` của Wine, có số luồng) thì mã của
    game đã chạy qua swapchain đó. Khi đó không còn là `swapchain-last`.
  - **`AgvnFrozenRest`:** lúc game kết thúc, `AgvnSlowWatch.finish` ghi mức bận của luồng bận nhất trong các lần đo
    không có khung nào ở cuối. Lần đo mà game đứng giữa chừng bị bỏ, vì nó còn tính lúc đang nạp.
  - **Điều kiện mới `at-rest`:** mức đó đã đo được và dưới 30% một nhân. Game đang nạp hay chạy vòng lặp thì gần trọn
    một nhân (lần 23:31 còn nạp Mono: 67%).
    - Từ 29/12/2026 (`AgvnEvidence.leftAlone`): không tính khi từ khung hình cuối người chơi không bấm gì rồi thoát bằng
      app, hoặc game tự thoát với mã 0. Game chỉ vẽ khi có gì mới (chương trình Win32 cũ, game bài) lúc đó cũng đứng yên
      và CPU cũng nghỉ: một game mẫu trên POCO mở 14 giây không bấm gì rồi "Thoát game" bị báo là các luồng chờ nhau mãi.
      Lần chơi đó cũng chưa được tính là chạy tốt. Dấu hiệu khác (trang Electron, swapchain vừa dựng lại, dò tệp) vẫn
      báo như cũ.
  - **Mục mới `froze-waiting`** ("Game đứng hình: các luồng của game chờ nhau mãi"): khi `froze`, `windows` và
    `at-rest`. Đứng sau `deadlock` và `swapchain-frozen`.
    - Thứ tự cách sửa: "Mở lại game" rồi "Không cho game dọn bộ nhớ lúc chơi" (game Unity; cả hai từ 29/12/2026), "Chạy
      nhẹ" nếu game có (từ 29/12/2026: nó không qua giả lập CPU hay Wine), giả lập CPU giữ đúng thứ tự bộ nhớ (`emulator-order`), tắt Esync (`esync-off`), giả lập ổn định, "Tắt Present Wait", Wine cũ, tắt mod,
      gửi nhật ký.
    - Mỗi cách chỉ hiện khi đổi được gì cho game, và không hiện lại khi đã thử từ lần chạy tốt gần nhất.
  - Có đủ 6 ngôn ngữ.
- **Không đổi:** game đứng ngay sau khi dựng lại swapchain, không nạp gì thêm (báo cáo 03/11), vẫn là `swapchain-frozen`,
  kể cả khi CPU nghỉ.
- **Kiểm:** `AgvnFrozenRestTest` (số đo trong `su-kien.txt` của các lần chạy), `AgvnSwapchainStuckTest` (đoạn cuối
  `wine-cuoi.txt` của game), `AgvnDoctorTest`.
- **Thử máy:**
  1. Mở game, chờ nó đứng hình, bấm vài lần rồi thoát. "Tự sửa lỗi" hiện "Game đứng hình: các luồng của game chờ nhau
     mãi", nút đầu là "Mở lại game", kế đó "Giả lập CPU giữ đúng thứ tự bộ nhớ (chậm hơn một chút)".
  2. Bấm nút thứ hai: `moi-truong.txt` của lần sau có `FEX_HALFBARRIERTSOENABLED=0`. Ghi lại game có qua chỗ đứng không.
  3. Nếu vẫn đứng: thoát, thử nút kế tiếp ("Tắt Esync: Wine đồng bộ các luồng theo cách cũ"), rồi gửi nhật ký.
  4. Hồi quy: một game Unity D3D11 chạy được vẫn như cũ; game đứng ngay sau khi đổi độ phân giải vẫn được đề nghị
     "Tắt Present Wait" (sau hai cách mới).

## Game Unity đứng vài phút vì Mono dò một DLL không có: tra tệp nhanh trên bộ nhớ máy (bản 0.1.114)

Báo cáo ngày 01/12/2026: KAMEKO: Cosplay Love Story (Unity 6000.0.69 Mono, Naninovel, gbe_fork). Máy POCO F8 Pro, app
0.1.102, Proton 9 arm64ec. Bản gốc và bản Việt hóa đều đen màn hình khoảng 3,5 phút sau dòng Odin của `Player.log`.

- **Đã đo (`WINEDEBUG=+file`):**
  - Luồng chính của Mono tìm `UnityEditor.CoreModule` (DLL chỉ có trong Unity Editor) khoảng 1.200 lần mỗi giây,
    mỗi lần 8 đường trong `Kameko_Data\Managed` (`.dll`, `.exe`, thư mục cùng tên, `Facades`). Tổng khoảng 250.000 lần.
  - Xong thì game chạy tiếp bình thường.
  - Mono không nhớ lần tìm thất bại. Trên Windows mỗi lần chỉ vài micro giây nên không ai thấy.
  - Đã loại trừ Goldberg: tắt mạng và overlay của gbe_fork vẫn đen.
- **Vì sao chậm (đọc mã Wine 9 và dịch ngược `ntdll.so` của Proton 9 và 10 trong app):** tên không có chính xác thì Wine
  tìm không phân biệt hoa thường (`find_file_in_dir`). Mỗi lần nó làm:
  - `stat` tên đó;
  - `open` thư mục, `ioctl` hỏi cờ casefold, `fstatfs`, `fstatat(".ciopfs")` để biết luật hoa thường;
  - với tên dạng 8.3 (`Facades`): thêm `ioctl VFAT_IOCTL_READDIR_BOTH`, bị SELinux chặn (dòng `avc: denied ioctl
    0x7201` trong logcat);
  - `opendir` và đọc hết ~150 mục.

  Trên `/storage` (FUSE), mỗi bước là một lượt hỏi dịch vụ bộ nhớ của Android.
- **Fuck Everything (30/11, mục 0.1.113) nhiều khả năng cũng vậy:** cùng Unity 6 + Naninovel + Odin + gbe_fork, cùng đứng
  ngay sau bước Steam, luồng chính tốn 10–17% một nhân.
- **Sửa: `libagvnfastdir.so`** (`app/src/main/cpp/agvn/fast-dir*.c`), nạp trước vào mọi tiến trình Wine (LD_PRELOAD,
  cạnh `libfakeinput.so`), chỉ cho các ổ trên bộ nhớ dùng chung (`AgvnFastDir.java`: mặc định F: và D:, cả hai tên
  `…/dosdevices/f:/` và `/storage/emulated/0/`), chỉ trên FUSE hoặc sdcardfs. Từ 29/12/2026 có cả `C:\agvn-links`, nơi
  Wine thấy file của game mở qua liên kết (`AgvnPathLink`); phần còn lại của ổ C: vẫn đi thẳng.
  - Mỗi thư mục được đọc danh sách một lần, giữ tối đa 1 giây.
  - `stat` một tên không có trong danh sách (bất kể hoa thường) trả "không có" ngay. Tên có trong danh sách vẫn hỏi đĩa
    như cũ.
  - Hai lệnh `open` thư mục của Wine (đúng cờ `O_DIRECTORY` và `O_NONBLOCK`) nhận một bản sao fd của thư mục đang giữ.
    `ioctl`, `fstatfs`, `fstatat(".ciopfs")` trên bản sao được trả từ danh sách; VFAT ioctl thất bại ngay (ENOTTY) như
    trên mọi ổ không phải VFAT.
  - `opendir` thư mục đó đọc từ danh sách.
  - Mọi tạo, đổi tên, xoá trong ổ (kể cả của wineserver, nơi Wine đổi tên và xoá tệp cho game) tăng một bộ đếm dùng
    chung giữa các tiến trình (`AGVN_FASTDIR_GEN`, tệp 8 byte trong `usr/tmp`). Danh sách cũ hơn bị đọc lại. Mở tệp đã có
    với cờ tạo (ghi log nối đuôi) không tính.
  - Thư mục phải đọc lại quá 20 lần trong một giây (tệp thay đổi liên tục) thì tạm đi thẳng xuống đĩa 1 giây.
  - Tên có chữ ngoài ASCII, và thư mục có chữ có thể gấp thành ASCII (ß, ſ, K, chữ ghép ﬀ–ﬆ), vẫn hỏi đĩa.
  - Thiếu biến môi trường hay không dựng được gì thì mọi lệnh đi thẳng như cũ. Người chơi đặt `AGVN_FASTDIR=0` trong biến
    môi trường của container hay game để tắt.
- **"Tự sửa lỗi":** từ lần trả lời thứ 10.000, thư viện ghi `[AGVN] Tra tệp: N lần …` vào nhật ký Wine. Game vẫn đứng mà
  có dòng này thì báo `froze-probing` ("Game dò tìm tệp không có hàng chục nghìn lần"): chờ thêm hoặc gửi nhật ký. App
  không đề nghị các cách sửa giả lập CPU của `froze-waiting` nữa. Có đủ 6 ngôn ngữ.
- **Kiểm (trên PC, `bash scripts/agvn/fastdir/run-test.sh`):** `wine-lookup.c` chép lại đúng cách Wine 9 tra tệp.
  - Mọi tình huống in ra giống hệt khi có và không có thư viện: tệp có thật, sai hoa thường, tệp không có, thư mục không
    có, tên 8.3, tệp vừa tạo trong cùng tiến trình, tệp đổi tên ở tiến trình khác, tệp app Java thêm (thấy sau 1 giây).
  - Mono dò 8 đường × 2.000 lần: số lệnh chạm thư mục giảm từ 168.004 xuống 4.123.
  - Thử tải 8 luồng tra tệp cùng một luồng tạo, đổi tên, xoá liên tục: không lỗi, không khoá chết, không chậm hơn khi
    không có thư viện.
  - Java: `AgvnFastDirTest`, `AgvnDoctorTest.aGameFrozenWhileItSearchesForAMissingFileIsToldSo`.
- **Thử máy (POCO F8 Pro):**
  1. Mở `KAMEKO-VIET-HOA-CHEAT-AGVN-PLAYER` không sửa tệp game. `moi-truong.txt` có `AGVN_FASTDIR=` và `su-kien.txt` có
     "Tra tệp nhanh trên bộ nhớ máy".
  2. Ghi thời gian từ dòng Odin tới `[Achievements] Steam ready` trong `Player.log`: mục tiêu dưới khoảng 10 giây.
     Game vào được màn chọn ngôn ngữ.
  3. Nhật ký Wine có dòng `[AGVN] Tra tệp: 10000 lần …` (và 100000): thư viện đã trả lời các lần dò.
  4. Fuck Everything trên máy vivo của người báo lỗi: qua được logo.
  5. Hồi quy: lưu game trong thư mục game (RPG Maker VX Ace, Ren'Py) rồi tải lại ngay; game Unity cài ở bộ nhớ trong
     của app vẫn như cũ; `adb logcat | grep 7201` không còn dòng SELinux chặn khi game đang dò.

## Cấu hình người chơi đã chỉnh được giữ khi thêm lại game và sau "Lưu hồ sơ game" (bản 0.1.115)

Anh Sơn yêu cầu ngày 01/12/2026: bấm lưu cấu hình cho một game nào cũng vậy, lần sau vào game đó phải giữ nguyên cấu
hình đã chỉnh.

- **Đã kiểm, không mất cấu hình:**
  - Hộp "Cài đặt game" (`ShortcutEditorV2`) ghi ngay mỗi lần đổi. Lúc chạy, app đọc lại đủ các khoá đã lưu.
  - Thư viện và trang game đọc lại tệp game trước khi chạy (`AgvnShortcutReload`).
- **Chỗ làm mất cấu hình:**
  - **Thêm lại game** ("Thêm game" trên thư mục đã có trong thư viện, "Cập nhật"): `AgvnGameImporter` viết lại tệp game
    từ hồ sơ và hạng máy, chỉ giữ `uuid`, yêu thích, lần chạy cuối, ảnh bìa, cách chạy. Driver, tuỳ chọn driver ("Tắt
    Present Wait"…), độ phân giải, Đồ họa, DXVK, phím, FPS, renderer người chơi đã chọn đều về mặc định.
  - **"Lưu hồ sơ game"** chỉ ghi phần dùng được cho mọi máy (`AgvnProfileSettings.KEYS`, ngôn ngữ, biến môi trường, tham
    số). Xoá game rồi thêm lại thì mất phần còn lại.
  - Sau "Lưu hồ sơ game", tham số người chơi thêm bị nhân đôi ở lần chạy sau. `AgvnProfileArgs` thấy hồ sơ mới và thay
    phần hồ sơ cũ cho bằng toàn bộ tham số mới: `-screen-fullscreen 0 -popupwindow` thành `… -popupwindow -popupwindow`.
- **Sửa:**
  - **`AgvnReimport`:** thêm lại game thì mọi cài đặt người chơi của mục cũ được giữ (`PLAYER`: các khoá của hộp Cài đặt
    game, menu trong game, Đồ họa, phím, camera, FPS).
    - Một mục `settings` của hồ sơ mà người chơi chưa đổi (còn đúng giá trị bản sao hồ sơ cũ đã cho) thì theo hồ sơ mới.
    - Biến môi trường, tham số, ngôn ngữ giữ cùng bản ghi của chúng, nên lần chạy sau vẫn theo hồ sơ sửa sau đó mà không
      mất phần người chơi thêm (`AgvnProfileEnv`).
    - Thông tin của thư mục (exe, engine, index, đường dẫn hồ sơ) vẫn tìm lại. DLL mod vẫn dò lại mỗi lần chạy.
  - **`AgvnSavedConfig`:** "Lưu hồ sơ game" còn ghi toàn bộ cài đặt người chơi của game trên máy này vào
    `AGVN-Player/game-configs/<mã thư mục>.txt` (bộ nhớ máy, cài lại app vẫn còn). Thêm lại game từ thư mục đó (đã xoá
    khỏi thư viện) thì lấy lại đủ, nếu exe vẫn là exe cũ.
  - **`AgvnProfileSettings.save`:** ghi hồ sơ xong thì đặt bản ghi env, tham số, ngôn ngữ của game theo hồ sơ vừa ghi.
    Lần chạy sau không đổi gì nữa.
  - Thông báo "Đã lưu cấu hình…" nói rõ: thêm lại trên máy này thì giữ toàn bộ; máy khác nhận phần dùng được cho mọi máy.
    Có đủ 6 ngôn ngữ.
- **Không đổi:**
  - Hồ sơ trong thư mục game vẫn chỉ chứa phần dùng được cho mọi máy, nên máy khác không nhận driver hay độ phân giải
    của máy này.
  - Muốn về cấu hình gốc: "Tự sửa lỗi" → "Về cấu hình gốc của AGVN".
- **Kiểm:** `AgvnReimportTest` (giữ cài đặt khi thêm lại, `settings` theo hồ sơ mới khi chưa đổi, tệp game-configs, tham
  số không còn nhân đôi), `AgvnProfileSettingsTest`, `AgvnProfileArgsTest`.
- **Thử máy:**
  1. Một game bất kỳ: đổi độ phân giải, Đồ họa, bật "Tắt Present Wait", đổi bố cục phím, thêm một tham số.
  2. "Thêm game" → cùng thư mục → "Cập nhật": mọi thứ trên còn nguyên; chạy game, `moi-truong.txt` có
     `WRAPPER_DISABLE_PRESENT_WAIT=1` và tham số không lặp.
  3. "Lưu hồ sơ game", xoá game khỏi thư viện, thêm lại từ thư mục đó: cấu hình như bước 1.
  4. Chép thư mục game sang máy khác rồi thêm: chỉ DXVK, thư viện Windows, âm thanh, giả lập, biến môi trường, tham số
     theo hồ sơ; driver và độ phân giải theo máy đó.

## Game tự thoát bị xếp là "hết RAM"; số RAM thiếu bộ nhớ GPU; `env` có dấu `\` bị từ chối (sau bản 0.1.115)

Báo cáo ngày 01/12/2026: Wizard School Exchange Student 0.9.3 (Unity 2021.3, 3D), POCO 2510DPC44G (11 GB RAM), Android
16, Proton 9 arm64ec, bản 0.1.102. Đã đối chiếu với code 0.1.115: cả ba lỗi vẫn còn.

### Lỗi 1: game tự thoát mã 0 lúc RAM thấp bị kết luận "tự tắt vì gần hết RAM"

- **Hiện tượng:** bộ kiểm của bản thử gọi `Application.Quit()`, mã thoát 0, lúc RAM trống 796 và 738 MB. "Tự sửa lỗi"
  ghi `low-ram-saved` hai lần, và game mang cờ "Tiết kiệm RAM như Siêu nhẹ" mãi mãi (game Unity bị ép mức chất lượng
  thấp nhất).
- **Vì sao:** `low-ram` chỉ cần "game tự đóng" cộng "RAM trống dưới mức cảnh báo (một phần mười RAM máy) trong 30 giây
  cuối". Game nặng luôn ở dưới mức đó, nên mỗi lần người chơi bấm "Thoát" trong menu của game đều thành hết RAM. Cờ
  `agvnRamShort` chỉ có chỗ bật, không có chỗ gỡ.
- **Sửa:**
  - `AgvnEvidence.lowRam`: game kết thúc với mã thoát 0, không văng, khi RAM trống còn trên **mức sàn** thì là tự
    thoát, không phải hết RAM. Mức sàn (`AgvnMemoryRules.floorMb`) là mức Android bắt đầu tắt app trên máy đó, ít nhất một phần
    tư mức cảnh báo.
  - Vẫn tính là hết RAM khi: game văng, mã thoát khác 0, không biết mã thoát, RAM trống dưới mức sàn, hoặc Android báo
    đã tắt app vì hết RAM. Wine trả mã 0 cả cho tiến trình bị nhân hệ điều hành giết, nên mã 0 một mình không đủ để loại.
  - Căn cứ được ghi ra: `su-kien.txt` có dòng "Căn cứ kết luận hết RAM: ..."; game lưu căn cứ kèm ngày
    (`agvnRamShortWhy`) và mỗi phiên sau nhắc lại trong dòng "Tiết kiệm RAM như Siêu nhẹ".
  - Gỡ cờ: hộp "Đồ họa" của game hiện ô "Tiết kiệm RAM tối đa (game từng hết RAM trên máy này)" khi cờ đang bật, bỏ
    chọn rồi Lưu là gỡ. "Đặt lại cấu hình" cũng gỡ. Cờ không tự hết hạn: chạy ổn khi đang tiết kiệm không chứng minh
    được là không cần tiết kiệm.
  - Cờ đã bật từ bản cũ không có căn cứ lưu lại nên app không tự gỡ; người chơi gỡ bằng ô trên.

### Lỗi 2: số RAM app hiện thấp hơn nhiều so với RAM máy mất

- **Số đo của người báo:** RAM trống của máy giảm 5,2 GB trong khi RSS 1,7 GB, DMA-BUF 0,2 GB. Texture của game 2,3 GB.
- **Vì sao:** `AgvnMemoryProbe` chỉ cộng RSS và DMA-BUF. Bộ nhớ của trình điều khiển GPU (texture, buffer) là RAM của
  máy nhưng không nằm trong RSS. Bộ nhớ Android đã nén sang swap (zram) cũng không còn trong RSS.
- **Sửa:**
  - Đọc thêm vùng bộ nhớ GPU mà tiến trình game đã ánh xạ (`/dev/kgsl-3d0` của Adreno, `/dev/mali0` của Mali trong
    `/proc/<pid>/maps`), 30 giây một lần, và `VmSwap`.
  - Đây là **ước lượng**: buffer chưa ánh xạ thì không thấy, vùng ánh xạ chưa chắc đã dùng hết. Số GPU không bao giờ
    vượt phần RAM máy đang thiếu sau khi trừ RSS và DMA-BUF (`AgvnMemoryRules.gpuMb`).
  - Thanh cảnh báo RAM cộng số GPU vào "App và game đang dùng" và "bộ nhớ đồ họa". `ram.txt`, `tom-tat.txt` và dòng
    "Cảnh báo RAM" ghi riêng: RSS, DMA-BUF, GPU (ước lượng), đã nén sang swap.
  - Điều kiện cảnh báo không đổi (vẫn theo RAM trống và mức tăng RSS + DMA-BUF), để game đang chạy tốt không bị nhắc
    thêm.

### Lỗi 3: `env` trong agvn-profile.json "không được truyền"

- **Thật ra:** app có đọc tệp hồ sơ, nhưng từ chối giá trị `F:\AGVN\...\_kiem` vì có dấu `\`. Lý do chỉ ghi ở
  `su-kien.txt`; `moi-truong.txt` ghi "(không có)" nên người làm game tưởng app không đọc tệp.
- **Sửa:**
  - Giá trị `env` được có dấu `\` (đường dẫn Windows). Biến của game tới Wine dưới dạng danh sách, không qua shell,
    nên dấu `\` không gây hại. `args` vẫn không nhận `\` vì dòng lệnh đọc nó là ký tự thoát.
    `tools/agvn/agvn_profile_lib.py` theo cùng luật.
  - `moi-truong.txt` ghi tệp hồ sơ đã đọc lúc mở game kèm số biến, và khi bị từ chối thì ghi "KHÔNG ÁP ĐƯỢC: lý do".
    Lời từ chối nói rõ ký tự nào được dùng.

### Hai góp ý nhỏ trong báo cáo

- "Màn xám/đen 60–100 giây không có chỉ báo": app đã có dòng "Đang khởi động m:ss" (`AgvnStartupProgress`) từ trước bản
  0.1.102, nhưng dòng đó tắt khi game vẽ khung đầu. Trường hợp Unity vẽ một khung rồi nạp cảnh 46 giây chưa có chỉ báo.
  Chưa sửa.
- "Giữ phiên đã bật cờ": căn cứ nay lưu trên game, nên không cần giữ cả phiên.

### Thử máy

1. Game Unity nặng, RAM trống dưới một phần mười RAM máy: thoát bằng menu của game. Không có hộp "Game tự tắt lúc máy
   gần hết RAM", lần mở sau không có dòng "Tiết kiệm RAM như Siêu nhẹ".
2. Wizard School Exchange Student (đang mang cờ từ bản cũ): "Đồ họa" có ô "Tiết kiệm RAM tối đa". Bỏ chọn, Lưu, mở
   game: `su-kien.txt` không còn dòng "Tiết kiệm RAM như Siêu nhẹ", chất lượng hình trở lại như game tự chọn.
3. Cùng game, lúc thanh cảnh báo RAM hiện: số "App và game đang dùng" gần với phần RAM máy đã mất. So `ram.txt`
   (GPU ước lượng) với `dumpsys meminfo` của tiến trình game nếu có máy tính.
4. Hồ sơ có `"env": {"AGVN_WSES_KIEM": "F:\\AGVN\\...\\_kiem"}`: `moi-truong.txt` ghi tệp đã đọc và biến đó, game đọc
   được biến. Đổi giá trị thành có dấu cách: `moi-truong.txt` ghi "KHÔNG ÁP ĐƯỢC" kèm lý do.

## Game 32-bit: Wine của app cho sẵn 4 GB địa chỉ (đợt 1 học từ MTool, nhánh `agvn/p88-kirikiri-wolf`; sửa lại 29/12/2026)

Mục A4 của `hoc-tu-app-khac.md`. Chưa thử máy.

- **Vì sao:** Windows chỉ cho chương trình 32-bit 2 GB địa chỉ, trừ khi exe có dấu "large address aware". Game giữ nhiều
  hình trong bộ nhớ (KiriKiri, Wolf RPG, RPG Maker bản đồ lớn) dùng hết 2 GB đó dù máy còn RAM. MTool tự bật dấu đó
  trong exe của game ("anti-crash patch").
- **Bản đầu làm sai:** nút "Cho game này dùng nhiều bộ nhớ hơn (tới 4 GB)" đứng đầu hộp "Game hết RAM" và đặt
  `WINE_LARGE_ADDRESS_AWARE=1`. Nhưng Proton coi "không đặt biến" là đã bật: mã máy của `ntdll.so` trong cả ba gói Proton
  9, 10, 11 của app đều vậy (đọc ngày 29/12/2026). Mọi game 32-bit đã có 4 GB từ đầu, bấm nút không khác gì và mất một
  lượt thử.
- **Giờ (`AgvnLargeAddress`):** chỉ mời khi có tác dụng thật, cho exe 32-bit không có dấu đó (`AgvnPeFacts.smallAddressSpace`).
  AGVN không sửa exe của game.
  - "Game hết RAM" (`memory`): cách đứng đầu là hạ Đồ họa. Lần mở sau app còn tự dùng mức tiết kiệm RAM cao nhất, có cả
    bảng nhỏ của FEX (`giam-ram.md`). Nút 4 GB (`large-address`) chỉ hiện khi biến đang bị tắt (`=0`) trong game hay trong
    container.
  - "Game bị lỗi và tự tắt" (`crash`) và "Game tự tắt, văng ra" (`report-crash`): có thêm nút ngược lại, "Giới hạn bộ nhớ của
    game ở 2 GB như trên Windows" (`address-2gb`, đặt `WINE_LARGE_ADDRESS_AWARE=0`). Chương trình chưa từng chạy trên 2 GB có
    thể tính sai khi gặp địa chỉ cao. Đổi lại game nhiều hình có thể hết bộ nhớ sớm hơn, nên app không tự làm cách này.
- **Thử máy:**
  1. Một game 32-bit báo "Game hết RAM": hộp không có nút 4 GB, nút đầu là hạ Đồ họa (khi mức còn hạ được).
  2. Đặt `WINE_LARGE_ADDRESS_AWARE=0` trong biến môi trường của game đó: hộp có nút 4 GB ở trên cùng.
  3. Game 32-bit văng: hộp có nút "Giới hạn bộ nhớ…". Bấm, game mở lại, `moi-truong.txt` có
     `WINE_LARGE_ADDRESS_AWARE=0`. Game 64-bit không có nút này.
  4. Một chương trình 32-bit nhỏ in `ullTotalVirtual` của `GlobalMemoryStatusEx`: không đặt biến và đặt `=1` ra cùng một
     số (gần 4 GB), đặt `=0` ra gần 2 GB.

## Game RPG Maker dừng với "mCrypto.scryptSync is not a function" (sau bản 0.1.116-thu122)

Báo cáo của anh Sơn ngày 02/12/2026 (ảnh chụp màn hình): một game RPG Maker chạy bằng "Chạy nhẹ" dừng ngay lúc nạp
với `TypeError: mCrypto.scryptSync is not a function`.

- **Nguyên nhân:** plugin gốc của game, `NRP_DynamicReadTxt.js`, gọi `crypto.scryptSync` để tạo khóa ngay khi được nạp,
  dù game không mã hóa văn bản. Bản `crypto` của app (`html-node-crypto.js`) chưa có hàm đó. Lỗi của app, không phải
  của game.
- **Sửa:** thêm `scryptSync` và `scrypt` như của Node (`html-node-scrypt.js`, thuật toán scrypt theo RFC 7914, viết
  bằng JavaScript thuần vì plugin gọi đồng bộ).
  - Tham số như Node: `N`/`cost`, `r`/`blockSize`, `p`/`parallelization`, `maxmem`; không ghi hoặc ghi 0 thì lấy mặc
    định của Node (16384, 8, 1, 32 MB). Tham số sai thì ném lỗi "Invalid scrypt params" như Node.
  - Với mặc định, một lần gọi dùng 16 MB trong chốc lát.
- **Đã kiểm:** `tools/agvn/tests/html_node_sim.js` so với hai đáp án mẫu trong RFC 7914 và với `scryptSync` của Node
  thật cho nhiều bộ tham số và độ dài khóa; khóa tạo ra mở được văn bản mã hóa `aes-256-cbc` của Node.
- **Thử máy:** mở lại game đó: qua màn nạp, vào màn tiêu đề. Ghi lại thời gian nạp có lâu hơn rõ rệt không.

## Camera 3D: không xoay đủ 360°, lần chạm sau camera về chỗ cũ → "Kéo để xoay" (bản 0.1.120)

- **Maintainer (04/12/2026):** chạm vào vùng xoay hay giữ ngón tay không bao giờ xoay đủ một vòng quanh nhân vật, và
  các lần chạm tiếp theo camera luôn về vị trí cũ; các app khác làm được.
- **Nguyên nhân (đọc từ mã, chưa có nhật ký của game cụ thể):** với game **không giữ chuột** (con trỏ vẫn hiện, camera
  quay khi giữ một nút chuột rồi kéo), app gửi cú chạm theo kiểu màn hình cảm ứng (`TouchpadView`, `simTouchScreen`):
  con trỏ được đặt đúng chỗ ngón tay rồi đi theo ngón tay.
  1. Con trỏ không ra khỏi màn hình, nên một lần kéo chỉ xoay được bằng bề rộng màn hình.
  2. Mỗi lần chạm mới, con trỏ nhảy từ chỗ cũ về chỗ ngón tay **cùng lúc** nút chuột được nhấn (`clickDelay`: di chuyển
     rồi nhấn ngay). Game thấy chuột vừa nhấn vừa dịch ngược đúng quãng đã kéo, nên quay camera về chỗ cũ.
  Chuột thật không gặp việc này: nhấc chuột lên đặt lại thì con trỏ đứng yên. Các app khác mặc định dùng kiểu bàn rê
  (ngón tay là độ dịch chuyển, không phải vị trí) nên không bị. Game **có giữ chuột** (Unity `CursorLockMode.Locked`…)
  đã chạy theo độ dịch chuyển từ 0.1.7x (`AgvnMouseLook`) và không thuộc lỗi này.
- **Sửa:** `AgvnOrbitDrag` + lựa chọn "Kéo ngón tay để xoay" trong "Camera 3D" (`AgvnCameraSettings.drag`: 0 tắt, 1
  trái, 2 phải, 3 giữa; lưu theo game). Khi bật và game không giữ chuột:
  - ngón tay chạm: con trỏ về chỗ ngón tay, **chưa nhấn nút nào**;
  - ngón tay đi quá tầm một cú chạm: nút đã chọn được nhấn tại chỗ con trỏ, rồi chuyển động của ngón tay được gửi như
    chuyển động của chuột (SendInput tương đối qua agvn-winhandler, theo "Độ nhạy xoay"), không phải vị trí;
  - nhấc ngón tay: nhả nút. Ngón tay không đi là một cú chạm, bấm chuột trái như cũ.
  - Vùng xoay camera (trackpad đặt "Xoay camera khi kéo") cũng giữ nút đó khi kéo, con trỏ đứng yên. Nút Bắn/Ngắm
    không đổi (chúng nhấn phím của riêng chúng).
- **Vì sao là lựa chọn, không tự bật:** app không phân biệt được kéo để xoay camera với kéo thanh trượt hay kéo vật
  phẩm; bật cho mọi game sẽ làm hỏng game đang chạy tốt. Mặc định tắt.
- **Giới hạn:** game tính góc xoay từ **vị trí** con trỏ (không dùng raw input/DirectInput) dừng khi con trỏ chạm
  mép màn hình trong một lần kéo; nhấc lên kéo tiếp thì xoay tiếp. Sau bản 0.1.148 có thêm công tắc "Kéo tới mép màn hình
  vẫn xoay tiếp" (`edge=1`, `AgvnDragEdge`, mặc định tắt): tới mép thì nhả nút, đưa con trỏ về giữa, giữ lại rồi xoay nốt
  phần ngón tay đã kéo. Mỗi bước chờ game vẽ hai khung, vì con trỏ nhảy lúc game còn thấy nút giữ thì góc nhìn giật ngược;
  mỗi lần về giữa khựng chừng 0,2 giây. Vuốt cực nhanh (dưới 80 ms) vẫn tính là chạm. Game
  quay camera theo chuột mà không cần giữ nút và không giữ chuột: dùng vùng xoay camera, cú chạm ngoài vùng vẫn làm
  con trỏ nhảy.
- **Test:** `AgvnOrbitDragTest`, `AgvnDragEdgeTest`.
- **Thử máy (chưa thử trên điện thoại):**
  1. Game 3D quay camera bằng giữ chuột trái/phải rồi kéo (ví dụ Sexy Beach Premium Resort): thanh bên → Camera 3D →
     chọn đúng nút. Kéo ngang nhiều lần liên tiếp: camera quay tiếp mỗi lần, đủ một vòng, không giật về.
  2. Chạm nhẹ vào nút trong menu game: vẫn bấm được. Kéo thanh trượt trong menu: nếu game cần chuột trái thì vẫn kéo
     được khi chọn "chuột trái"; chọn chuột phải thì thanh trượt không kéo được (tắt lựa chọn khi cần).
  3. Vùng xoay camera: kéo xoay được, nhấc ra đặt lại xoay tiếp.
  4. Game có giữ chuột (FPS Unity): bật lựa chọn không làm đổi cách xoay.
  5. `su-kien.txt` có dòng "Kéo để xoay: giữ BUTTON_… và gửi độ dịch chuyển của ngón tay".

## "Chạy nhẹ": video trong WebGL bị coi là khác nguồn (màn đen, SecurityError); ảnh mã hoá bị xin bằng tên thường (bản 0.1.120)

- **Báo cáo (POCO, WebView 158, 05/12/2026, app 0.1.102; RPG Maker MV 1.6.1 với PKD_VPlayer):** bấm Chơi mới có tiếng,
  màn đen; ~30 giây sau app hiện `SecurityError: Failed to execute 'texImage2D' … The video element contains
  cross-origin data`. Người báo đã đo: gắn `crossorigin` không đỡ; đọc tệp bằng XHR rồi phát từ `blob:` thì hết.
  Lỗi phụ: hộp "Game thiếu ảnh giao diện — img/system/IconSet.png" dù game có `IconSet.rpgmvp`.
- **Video:** `html-compat.js` mục 23. Lớp bọc `texImage2D`/`texSubImage2D` (đã có từ mục 12) bắt `SecurityError` khi
  nguồn là thẻ video **của chính game** (cùng origin với trang): đọc lại tệp bằng XHR (`responseType = blob`), gán
  `blob:` URL cho thẻ đó, giữ `currentTime` và trạng thái đang phát, thu hồi URL khi thẻ nhận tệp khác (`emptied`).
  Trong lúc chờ, texture mới nhận một điểm ảnh trong suốt và không lỗi nào tới game. Đọc lại hỏng, hoặc video của
  trang khác: lỗi của WebGL đi tiếp như cũ. Chỉ chạy **sau khi** WebGL đã từ chối, nên game đang phát video bình
  thường không đổi gì.
  - **Chưa rõ:** báo cáo đo trên 0.1.102, bản còn tự trả lời Range bằng 206 (lỗi đã gỡ ở 0.1.104). Có thể chính các
    câu trả lời 206 đó làm WebView coi video là khác nguồn, và từ 0.1.104 lỗi này không còn; chưa ai đo. Cách sửa này
    đúng trong cả hai trường hợp. Cả video được giữ trong bộ nhớ của trang khi đi đường blob.
- **Ảnh mã hoá:** plugin gọi `ImageManager.loadSystem('IconSet')` ngay khi tệp plugin chạy, lúc `System.json` chưa
  nạp, nên MV xin `IconSet.png`. Trên PC lần tải đó hỏng và MV xin lại (lúc này đã biết game mã hoá). App trả ảnh
  rỗng với mã 200 nên MV không xin lại, và app báo thiếu ảnh. Sửa: `AgvnHtmlStandIn.decryptedFor`: xin `X.png`
  (`.ogg`, `.m4a`) không có mà game có `X.rpgmvp` / `X.png_` (và các đuôi âm thanh tương ứng) cùng khoá trong
  `System.json` thì app giải mã và trả tệp đó; không báo thiếu.
- **Test:** `tools/agvn/tests/html_video_blob_sim.js` (trong `test_toolkit.py`),
  `AgvnHtmlStandInTest.aPlainNameAskedForFindsTheEncryptedFile`. Không có test nào chạy WebView thật.
- **Thử máy:** gỡ `AGVN_DienThoaiVideo.js` và `img/system/IconSet.png` khỏi bản điện thoại của game trong báo cáo →
  Chơi mới → có hình, không bảng Error, không hộp thiếu ảnh; chơi tới đoạn `boso_2.webm` phủ màn vẫn có hình. Nhật ký
  có dòng "AGVN: video … refused by WebGL …" nếu WebView còn từ chối (không có dòng này nghĩa là 0.1.104 đã hết lỗi).

## Unreal 5 với Electra Player: phim đen (mặc định), đứng (có DXGI manager), xanh lá (tắt bộ nhớ chia sẻ) (bản 0.1.121)

- **Báo cáo (POCO 2510DPC44G, Adreno 830, Wrapper 26.1.99, DXVK, app 0.1.102; PUKEY GODDESS SHOT TRICK, UE 5.8,
  09/12/2026):** mọi phim .mp4 đen, chỉ còn nút "Bỏ qua"; vài chữ cuối dòng vỡ nét. Người báo đã thử:
  - bật DXGI manager (`WINE_DO_NOT_CREATE_DXGI_DEVICE_MANAGER=0`) → hộp "Driver đồ hoạ không cấp bộ nhớ…", game đứng;
  - thêm "tắt bộ nhớ chia sẻ" → game chạy, chữ hết vỡ, phim thành khung **xanh lá đặc** (NV12 toàn 0);
  - cvar `Electra.Win.H264UseOldOutputPath=1` trong pak, khi DXGI manager vẫn tắt → vẫn đen.
- **Nguyên nhân đã rõ:** (1) app tắt DXGI manager cho mọi game (`AgvnMediaFoundation`), mà Electra không có đường nào
  không cần nó → không ra khung nào; (2) texture của Electra có cờ shared, driver từ chối mọi bộ nhớ xuất được
  (`AgvnGpuAlloc`) → đứng, và chữ vỡ cùng gốc.
- **Nguyên nhân chưa rõ:** khung xanh lá. Em đoán Electra giải mã trên một D3D11 device riêng rồi chuyển khung sang
  device vẽ bằng texture shared; khi tắt bộ nhớ chia sẻ, DXVK làm texture thường nên hai device không còn nhìn chung
  một texture và device vẽ chỉ thấy texture rỗng. Chưa đo được.
- **Sửa (`AgvnElectra`), cho game Unreal mà exe có chữ `ElectraPlayer` (ASCII hoặc UTF-16; đọc một lần, nhớ theo cỡ và
  ngày của exe):**
  1. có DXGI manager như game AVPro (`AgvnAvPro.apply(..., electra)`); người chơi tự đặt biến thì giữ lựa chọn đó;
  2. ẩn `VK_KHR_external_memory_fd` ngay từ lần mở đầu, chỉ cho phiên đó (không ghi vào cài đặt của game);
  3. ghi `Electra.Win.H264UseOldOutputPath=1` và `H265UseOldOutputPath=1` vào `Engine.ini` (`[SystemSettings]`) của
     người dùng trong Wine. Đây là tổ hợp **chưa ai thử**: lần thử cvar trước là khi chưa có DXGI manager.
  `su-kien.txt` ghi "Game Unreal phát phim bằng Electra Player: …".
- **Nếu phim vẫn xanh lá:** việc tiếp theo nằm trong Wine/DXVK (chép khung NV12 sang texture, hoặc chia sẻ texture giữa
  hai device không cần bộ nhớ xuất), cần máy để đo. Thử thêm driver Turnip thay Wrapper: Turnip có thể cấp bộ nhớ xuất
  được, khi đó không cần ẩn phần mở rộng (cần tự bỏ `VK_KHR_external_memory_fd` khỏi danh sách ẩn).
- **Test:** `AgvnElectraTest`.
- **Thử máy:**
  1. Xoá game khỏi thư viện, thêm lại, không chỉnh gì. Mở: không có hộp "Driver đồ hoạ không cấp bộ nhớ", chữ màn cảnh
     báo không vỡ.
  2. Phim OP: có hình đỏ và phụ đề "Hì hì. Đây là quán bar…" ở giây ~3 (`adb exec-out screencap`). Ghi lại: đen, xanh
     lá hay có hình.
  3. `su-kien.txt` có dòng Electra; `Engine.ini` trong
     `drive_c/users/xuser/AppData/Local/PUKEY_GODDESS_SHOT_TRICK/Saved/Config/Windows/` có hai cvar.
  4. Một game Unreal khác không dùng Electra (phim WMF hoặc không phim): không có dòng Electra, không đổi gì.

## Ren'Py "Chạy nhẹ": mất hết tiếng sau khi kéo thanh âm lượng, "Tự sửa lỗi" không có cách nào (bản 0.1.122)

- **Báo cáo (khách, nubia NX769J / Adreno 750, Android 16, app 0.1.121; Champion Of Realms, Ren'Py 8.5.3 "Chạy nhẹ",
  09/12/2026):** tiếng bình thường; thấy nhạc nhỏ, kéo thanh âm lượng nhạc trong game thì mất hết tiếng, ở mọi lần mở
  sau. "Tự sửa lỗi" → "Không có tiếng…" chỉ có cách của Wine; nó thử "Chạy bằng Windows", mà bản Windows của game đứng
  hình (froze-waiting), rồi báo "đã thử hết cách".
- **Nhật ký không đủ để biết chắc nguyên nhân:** `log.txt` của Ren'Py không có dòng nào về âm thanh, Wine không liên
  quan (game chạy Chạy nhẹ). Ren'Py giữ mức âm lượng của từng kênh (`_preferences.volumes`, `.mute`) trong dữ liệu
  persistent của game, nên một kênh về 0 hay bị tắt tiếng thì mọi lần mở sau đều im; nếu kênh "main" (tổng) bị chạm
  tới thì mất cả nhạc lẫn tiếng. Đây là giả thuyết hợp với triệu chứng nhất, **chưa xác nhận** vì chưa có game.
- **Sửa:**
  - `app/src/main/renpy/agvn_volume.py` (gắn vào `renpy.persistent` lúc Ren'Py nạp, qua `main.py`; Ren'Py 7 qua
    `agvn7.py`): mỗi lần mở ghi
    "AGVN: sound levels kept by the game: main=… music=… (muted: …)" vào `log.txt`, để lần sau nhật ký nói rõ.
  - Với `AGVN_RENPY_RESET_VOLUME=1`: mọi kênh về 1.0, bỏ mọi tắt tiếng; Ren'Py lưu lại như thường.
  - `AgvnRenpyVolume`: cách sửa "Đặt lại âm lượng của game" (`renpy-volume`), đứng đầu "Không có tiếng…", chỉ cho game
    Ren'Py đặt "Chạy nhẹ". Chạy một lần ở lần mở sau rồi tự tắt (`agvnRenpyVolumeReset` trên mục game → intent →
    biến môi trường). Save, gallery và các dữ liệu persistent khác giữ nguyên.
  - Game Ren'Py 6/7 trên runner Ren'Py 7.8.7 (Python 2.7 riêng): có từ 29/12/2026.
- **Test:** `tools/agvn/tests/test_renpy_volume.py`; thử với Ren'Py 8.5.3 SDK trên PC: game có `main=0` và `sfx` tắt
  tiếng → lần mở có biến → mọi kênh 1.0, không tắt tiếng; lần mở sau vẫn giữ. `AgvnDoctorTest`, `AgvnWine11Test`.
- **Thử máy:**
  1. Game Ren'Py Chạy nhẹ, kéo thanh nhạc về 0, thoát. "Tự sửa lỗi" → "Không có tiếng…": dòng đầu là "Đặt lại âm
     lượng của game". Chọn, mở lại: có nhạc; thanh trong game ở mức cao nhất.
  2. `log.txt` của game (AGVN-Player/renpy/…) có dòng "AGVN: sound levels kept by the game".
  3. Game của khách: nếu đặt lại mà vẫn im, gửi `log.txt`: dòng mức âm lượng cho biết có phải do mức đã lưu không.

## Electra: phim vẫn không có hình ở 0.1.122; nguyên nhân là texture chia sẻ có khoá (bản 0.1.123)

- **Nhật ký (Xiaomi 25053RT47C, Adreno 825, Android 17, app 0.1.122, 09/12/2026):** dòng Electra của 0.1.121 có
  (DXGI manager, ẩn `VK_KHR_external_memory_fd`, hai cvar). Phim vẫn lỗi. Trong `wine-cuoi.txt`:
  - `wg_transform.c … read_transform_output_video: Copied 5529600 bytes` lặp lại: Wine **giải mã được** mọi khung
    (2560×1440 NV12);
  - `D3D11_RESOURCE_MISC_SHARED_KEYEDMUTEX: not supported` / `Failed to create shared resource:
    VK_KHR_EXTERNAL_MEMORY_WIN32 not supported` / `D3D11DXGIKeyedMutex::AcquireSync: Not supported`.
- **Nguyên nhân (đã thấy trong log):** Electra chuyển khung đã giải mã sang device vẽ bằng texture chia sẻ có keyed
  mutex. DXVK chỉ làm được texture chia sẻ khi có `VK_KHR_external_memory_win32`, mà winevulkan chỉ đưa ra khi driver
  có `VK_KHR_external_memory_fd`. 0.1.121 ẩn phần mở rộng đó (vì driver hệ thống từ chối cấp bộ nhớ xuất được, game
  đứng), nên texture chia sẻ không tạo được và khung không bao giờ tới màn hình. Hai cvar "old output path" không đổi
  được việc này.
- **Sửa:** `AgvnElectra` chỉ ẩn phần mở rộng khi driver **không phải Turnip**. Trên Turnip, bộ nhớ chia sẻ được để lại;
  nếu Turnip cũng từ chối, `AgvnGpuAllocWatch` báo và đề nghị "Tắt bộ nhớ đồ họa chia sẻ" như mọi game.
  `su-kien.txt` ghi ", Turnip: để bộ nhớ chia sẻ cho phim".
- **Chưa biết:** Turnip trên KGSL có cấp được bộ nhớ xuất (dma-buf) cho DXVK không, và keyed mutex (DXVK báo không hỗ
  trợ, có thể chỉ bỏ qua) có cản gì không. Nếu Turnip cũng không được, phim Electra cần sửa DXVK (chia sẻ texture giữa
  hai device trong cùng tiến trình không qua bộ nhớ xuất), việc lớn.
- **Thử máy:**
  1. Cài đặt của game → Driver đồ họa: Turnip (bản trong app). Mở game.
  2. Có hộp "Driver đồ hoạ không cấp bộ nhớ…": Turnip cũng từ chối → gửi nhật ký.
  3. Không có hộp: xem phim OP có hình không; `wine-cuoi.txt` còn dòng "Failed to create shared resource" không.

- **Kết quả trên máy (Xiaomi 25053RT47C, Adreno 825, Android 17, app 0.1.123, Turnip 26.2.0, 10/12/2026): Turnip
  cũng từ chối.** `su-kien.txt` có dòng ", Turnip: để bộ nhớ chia sẻ cho phim", và phim vẫn không có hình:
  - Wine vẫn giải mã được từng khung (`Copied 5529600 bytes`).
  - DXVK xin bộ nhớ xuất được cho texture chia sẻ của Electra đúng cỡ một khung (`Size: 5529600`, `Mem types:
    0,1,2`) và bị từ chối 32 lần trong hai phút: `DxvkMemoryAllocator: Memory allocation failed`, trong khi bộ nhớ
    đồ hoạ còn trống gần 4 GB. App ghi "Driver đồ họa không cấp bộ nhớ cho game dù bộ nhớ đồ họa còn trống".
  - Vậy cả hai đường đều tắc trên máy này: ẩn phần xuất thì DXVK không tạo được texture chia sẻ (0.1.122); để lại thì
    driver không cấp bộ nhớ cho nó (0.1.123). Đổi cài đặt của app không sửa được nữa.
  - **Còn hai hướng, đều chưa làm và đều là việc lớn:** (1) tìm vì sao lớp Wrapper cùng Turnip trên KGSL từ chối bộ
    nhớ xuất được: cần một nhật ký với `WRAPPER_LOG_LEVEL=debug` trong `env` của `agvn-profile.json`; (2) vá DXVK để
    hai device D3D11 trong cùng một tiến trình chia nhau texture mà không cần bộ nhớ xuất, rồi dựng lại DXVK.
- **Hướng (1), làm ở 0.1.124 (anh Sơn chọn, 10/12/2026):** app tự lấy nhật ký đó, người chơi không phải sửa tệp.
  - Game Electra bị driver từ chối bộ nhớ (`AgvnGpuAllocWatch`) thì được đánh dấu (`AgvnElectra.EXTRA_DRIVER_LOG`).
    **Lần mở kế tiếp, một lần duy nhất,** lớp Wrapper chạy với `WRAPPER_LOG_LEVEL=debug`; `su-kien.txt` ghi "lần mở
    này driver ghi nhật ký đầy đủ".
  - Khi lại bị từ chối, app chép 40 dòng Wrapper ghi ngay trước đó vào `su-kien.txt` ("Driver ghi ngay trước khi từ
    chối: …"), vì `wine-cuoi.txt` chỉ giữ phần đuôi.
  - Lớp Wrapper trong app có bốn cách cấp bộ nhớ (`WRAPPER_RESOURCE_TYPE`: auto, opaque, ahb, dmabuf; đọc từ chuỗi
    trong `libvulkan_wrapper.so`) và các câu báo lỗi riêng ("Failed to get opaque fd", "Failed to import dmaheap
    memory", "Failed to allocate ahb memory"). Nhật ký sẽ cho biết nó dùng cách nào và hỏng ở đâu; khi đó có thể thử
    cách khác cho game Electra.
  - **Cần từ máy:** mở game tới phim hai lần (lần đầu để bị từ chối, lần hai để ghi), rồi "Gửi nhật ký".
- **Nhật ký 0.1.124 đầu tiên (POCO F8 Pro 2510DPC44G, Adreno 830, 10/12/2026) không có nhật ký driver:** cài đặt riêng
  của game ở máy này đã ẩn `VK_KHR_external_memory_fd` (người chơi chọn "Tắt bộ nhớ đồ họa chia sẻ" sau lần bị từ
  chối ở 0.1.102), nên driver không bị xin nữa, DXVK chỉ báo `Failed to create shared resource`, và không có lần từ
  chối nào để kích hoạt việc ghi. Tức là Turnip từ chối trên cả Adreno 830 lẫn 825.
- **Nguyên nhân thật, đọc từ nhật ký driver đầy đủ của 0.1.124 (POCO F8 Pro, 10/12/2026): không phải Turnip.**
  - `load_dll Failed to load module L"C:\\windows\\system32\\drivers\\sharedgpures.sys"; status=c0000135`, rồi
    `ZwLoadDriver failed to create driver ...\\Services\\SharedGpuResources`, rồi mỗi khung phim:
    `err:vulkan:create_gpu_resource Failed to load open a shared resource handle, status 0xc0000034` và
    `DxvkMemoryAllocator: Memory allocation failed`.
  - `sharedgpures.sys` là driver của Wine (Proton) lo bộ nhớ đồ hoạ chia sẻ giữa hai device. Gói Proton 9 arm64ec
    có tệp này (`lib/wine/aarch64-windows/`), registry của container có dịch vụ `SharedGpuResources`, nhưng **mẫu
    container arm64ec thiếu tệp trong `system32/drivers`** (mẫu x86_64 thì có). Dịch vụ không chạy, mọi texture
    chia sẻ đều hỏng. Những lần "driver từ chối cấp bộ nhớ" trước đây ở game này là do vậy.
  - **Sửa ở 0.1.125 (`AgvnSharedGpu`):** game Electra, trước khi Wine chạy, được chép tệp đó từ chính bản Wine của nó
    vào container nếu thiếu. `su-kien.txt` ghi ", có sharedgpures.sys". Game đang ẩn phần xuất (đã chọn "Tắt bộ nhớ
    đồ họa chia sẻ") thì trên Turnip được bỏ ẩn cho từng lượt chơi, tới khi bị từ chối lần nữa khi đã có driver
    (`AgvnElectra.EXTRA_REFUSED`); cài đặt của game không bị ghi đè.
  - **Chưa biết:** có driver rồi thì Turnip có cấp bộ nhớ xuất được không, và DXVK 2.3.1 báo keyed mutex "not
    supported" có còn cản không. Chỉ áp cho game Electra; game khác chưa đổi gì, dù cùng thiếu tệp.
  - **Thử máy:** mở game tới phim. Có hình: xong. Chưa có: mở lần nữa (lần hai ghi nhật ký driver) rồi "Gửi nhật ký";
    xem còn dòng `sharedgpures.sys ... c0000135` không.
- **Nhật ký 0.1.125 (POCO F8 Pro, Adreno 830, Turnip 26.2.0, 10/12/2026): driver đã nạp, bộ nhớ chia sẻ đã cấp
  được.** `su-kien.txt` có ", có sharedgpures.sys"; không còn dòng `c0000135`, không còn `create_gpu_resource
  Failed`, không còn `Memory allocation failed` (0 lần, trước là 32).
  - Còn lại một lỗi, ở phần khoá của texture chia sẻ: `err:vulkan:create_keyed_mutex Failed to create semaphore, vr
    -1000072003` (VK_ERROR_INVALID_EXTERNAL_HANDLE, 7 lần, mỗi lần mở một phim) rồi ở mỗi khung
    `err:vulkan:import_keyed_mutex No smeaphore handle` (3658 lần). Wine tạo khoá bằng một semaphore xuất được;
    Turnip trên KGSL không tạo được loại đó.
  - **Chưa biết:** phim lúc này có hình không (người gửi chưa nói), và thiếu khoá thì Electra có bỏ khung không.
  - **Hướng thử tiếp nếu vẫn chưa có hình:** ẩn `VK_KHR_external_semaphore_fd` của driver cho game Electra, để Wine
    không quảng cáo keyed mutex và DXVK bỏ qua việc khoá (`AcquireSync` trả S_OK) trong khi texture vẫn chia sẻ
    được. Đây là suy đoán từ cách winevulkan của Proton ghép phần mở rộng, chưa kiểm được ở đây.
  - **Người gửi xác nhận (10/12/2026): phim có tiếng, hình vẫn xanh lá.** Hướng trên làm ở 0.1.126
    (`AgvnElectra.SEMAPHORE`): chỉ game Electra, chỉ trên Turnip, chỉ khi đã có `sharedgpures.sys` và phần xuất bộ nhớ
    không bị ẩn. `su-kien.txt` ghi ", ẩn VK_KHR_external_semaphore_fd (bỏ khoá của texture chia sẻ)".
  - **Đọc nhật ký 0.1.126 thế nào:** hết `create_keyed_mutex`/`import_keyed_mutex` và có `AcquireSync: Not
    supported` một lần: suy đoán đúng, khoá đã bỏ; nếu vẫn xanh thì lỗi nằm chỗ khác (định dạng NV12 của texture chia
    sẻ, hoặc Electra cần khoá thật). Vẫn còn hai dòng lỗi đó: Wine không dựa vào phần mở rộng này, phải vá DXVK.
- **0.1.126 làm game văng lúc mở (POCO F8 Pro, 10/12/2026); gỡ ở 0.1.127.** Suy đoán về Wine thì đúng
  (`VK_KHR_external_semaphore_win32` và `VK_KHR_win32_keyed_mutex` thành "supported: 0"), nhưng ẩn
  `VK_KHR_external_semaphore_fd` của driver làm hỏng việc lấy ảnh màn hình: `_wassert (!status &&
  "vkAcquireNextImageKHR", ../dlls/winevulkan/loader_thunks.c, 39)`, không vẽ khung nào trong 45 giây, mã thoát
  777003, app xếp vào `vulkan-crash`. **Không bao giờ ẩn phần mở rộng này nữa** (`theDriversSemaphoresAreNeverHidden`).
  - Trạng thái sau 0.1.127 như 0.1.125: bộ nhớ chia sẻ được cấp, khoá không tạo được, phim có tiếng, hình xanh lá.
  - **Còn một hướng:** để DXVK tự coi keyed mutex là không có (nó không tìm thấy `VK_KHR_win32_keyed_mutex`) mà
    không đụng tới driver: vá DXVK (dựng lại, hoặc sửa bản `d3d11.dll` đã giải nén cho game Electra). Chưa làm; chưa
    ai thấy trạng thái "chia sẻ được, không khoá" chạy tới đoạn phim, nên chưa biết nó có ra hình không.
- **0.1.128 (bản thử; anh Sơn: "sửa đi"): `AgvnDxvkKeyedMutex`.** `d3d11.dll` của DXVK 2.3.1 nêu tên
  `VK_KHR_win32_keyed_mutex` đúng một chỗ (đã kiểm trên tệp trong app). Với game Electra trên Turnip, đã có
  `sharedgpures.sys` và không ẩn phần xuất, app đổi chữ cuối của tên đó trong bản `d3d11.dll` của container (một
  byte), nên DXVK không tìm thấy phần mở rộng và tự đi đường không khoá (`AcquireSync: Not supported`, trả S_OK).
  - Container dùng chung: tệp đánh dấu `d3d11.dll.agvn-no-keyed-mutex` nằm cạnh; lần mở kế tiếp của bất kỳ game
    nào khác trả byte đó về như cũ. `d3d11.dll` không phải của DXVK này (WineD3D, bản cũ) thì không đụng.
  - `su-kien.txt` ghi ", DXVK không dùng khoá của texture chia sẻ".
  - **Đọc nhật ký 0.1.128:** phải hết `create_keyed_mutex`/`import_keyed_mutex`, có một dòng `AcquireSync: Not
    supported`, không có `vkAcquireNextImageKHR`. Phim có hình: xong. Vẫn xanh: lỗi không nằm ở khoá (nghi định dạng
    NV12 của texture chia sẻ, hoặc việc chép giữa hai device); khi đó chỉ còn dựng lại DXVK có sửa.
- **Kết quả 0.1.128 trên máy (anh Sơn, POCO F8 Pro, 10/12/2026): phim đã có hình.** Ảnh chụp màn tiêu đề
  ("DRUNKEN GODDESS REFLUX") có phim nền chạy. Còn hai điều anh báo: hình **giật**, và có **sọc ngang** mảnh, đều
  khắp phim nền.
  - Lúc chụp, app đang "ghi log Wine chi tiết" (dòng báo ở góc phải): riêng việc đó đã làm game chậm. Chưa biết giật
    còn không khi tắt ghi log.
  - Sọc ngang: chưa biết là hiệu ứng của chính game (kiểu màn hình CRT) hay lỗi (hai device dùng chung texture không
    khoá, hoặc bước chép khung NV12). Cần ảnh cùng màn đó trên PC, và một nhật ký khi không ghi log chi tiết.
  - Anh Sơn xác nhận cùng ngày: sọc trắng **là lỗi**, có trong mọi phim, và **chạy nhấp nháy**.
- **0.1.129 (bản thử): `TU_DEBUG=noubwc` cho lượt chơi chia sẻ texture không khoá** (`AgvnElectra.withNoUbwc`).
  Suy đoán: Turnip nén ảnh theo UBWC, và ảnh hai device dùng chung bị đọc bằng thông tin nén cũ của device kia; ô nén
  của UBWC thấp 8 dòng, khớp với các vệt ngang mảnh, đều. Bản Turnip 26.2.0 trong app có tuỳ chọn này (đọc từ chuỗi
  trong `vulkan.ad07xx.so`). Chỉ game Electra trên Turnip; tuỳ chọn `TU_DEBUG` người chơi tự đặt vẫn giữ.
  - **Nếu còn sọc:** không phải do UBWC; còn lại là đọc khung khi đang ghi dở (thiếu khoá), cần cách đồng bộ khác.
- **Kết quả 0.1.129 (nhật ký 22:02, bốn ảnh chụp):** `TU_DEBUG=noubwc` có trong `moi-truong.txt`, sọc **vẫn còn**;
  cảnh tĩnh không sọc, cảnh đổi nhiều thì đầy màn. Không phải UBWC. Bỏ `noubwc` (không giúp thì không bật lại).
  - **Đo trên ảnh chụp:** mặt nạ các điểm sọc của dòng y+1 trùng với dòng y khi dịch ngang đúng **0,150 bề ngang**
    (192/1280 điểm ảnh), ở cả ba ảnh (tương quan 0,70-0,74; dịch 2, 3, 5 dòng ra 0,300; 0,450; 0,750). Mỗi vệt dài cỡ
    64 hoặc 192 điểm. Phim 1280x720 (Wine chép 1382400 byte mỗi khung, bộ đệm thường: `memory_buffer_QueryInterface
    Unsupported {33ae5ea6…}` = IMF2DBuffer2). Vậy sọc theo vị trí trong bộ nhớ, lệch 192 byte mỗi dòng (bước dòng
    1472 hoặc 1088 thay cho 1280): một bước chép khung dùng sai bước dòng và để lại các đoạn của khung cũ. Chưa biết
    bước đó ở Unreal (đường "old output path" app tự bật từ 0.1.121, chưa từng được chứng minh là cần), DXVK hay Turnip.
- **0.1.130 (bản thử):** lượt chơi chia sẻ texture không khoá ghi `Electra.Win.H264/H265UseOldOutputPath=0`
  (`AgvnElectra.cvars(false)`), tức đường xuất khung của chính UE 5.4+.
  - **Hết sọc:** lỗi ở đường cũ của Unreal trên Wine; giữ 0.
  - **Còn sọc y như cũ:** lỗi dưới Unreal (DXVK chép bộ đệm sang ảnh NV12, hoặc Turnip trên Adreno 830); việc tiếp là
    thử `TU_DEBUG` khác hoặc vá DXVK.
  - **Mất hình / xanh lá:** đường mới cần thứ Wine chưa có; quay về 1 và tìm ở DXVK/Turnip.
- **Kết quả 0.1.130 (nhật ký 11/12 15:58):** `UseOldOutputPath=0` đã ghi, phim có hình, sọc **vẫn còn**. Lỗi ở dưới
  Unreal. Wine vẫn chép 1382400 byte (bộ đệm thường), DXVK vẫn báo keyed mutex không có. Để 0 (mặc định của UE).
  - Đọc lại ảnh 0.1.129: vệt ở dòng 303 tại x≈110 sang dòng 304 ở x≈1200, tức vệt **lùi trái 192 và quay vòng theo
    bề ngang 1280**: điểm hỏng ⇔ (x/64 + 3·y) mod 20 thuộc một tập cố định (khối 0 và 4-6). Nghĩa là một vùng nhớ bước
    dòng 1472 (23 khối 64 byte) bị xử lý theo từng đoạn 1280 byte. 1472 chưa thấy ở đâu trong nhật ký; nghi là bước
    dòng có đệm của bộ giải mã (libav) hoặc của bước chép khung trong winegstreamer. Chưa chứng minh.
  - Không tải được mã nguồn Wine từ phiên cloud (mạng chặn gitlab.winehq.org), nên chưa đọc được `wg_transform.c`.
- **0.1.131 (bản thử, chỉ để đo):** lượt chơi chia sẻ texture không khoá, khi bật "Ghi log Wine chi tiết", đặt
  `GST_DEBUG=2,WINE:7,libav:6,videodecoder:6,videopool:6,video-info:6` (`AgvnElectra.DECODER_LOG`). Tìm trong nhật
  ký: stride/padding của pool (`videopool`, `video-info`), winegstreamer chép hay dùng thẳng bộ nhớ (`wg_transform`,
  `wg_allocator`), và linesize của libav. Nếu thấy 1472 thì đã rõ khâu; nếu không, lỗi ở DXVK/Turnip.
- **Kết quả đo của 0.1.131/0.1.133 (nhật ký POCO 2510DPC44G, 13/12/2026 10:09, có "Ghi log Wine chi tiết"; sọc vẫn
  còn):** khâu giải mã **sạch**, không có 1472 ở đâu:
  - libav: `get_buffer2 linesize 1280` (Y), `640` (U), `640`/0; khung I420 1280x740 (1420800 byte, đệm chiều cao);
  - pool của winegstreamer: `padded dimension 1280-720`, `plane 0/1 stride 1280`, NV12, 1382400 byte;
  - Wine trả cho game **bộ đệm thường** 1382400 byte (`Read 1382400 bytes`; `memory_buffer_QueryInterface Unsupported
    {33ae5ea6…}` 111 lần, mỗi khung một lần): game không nhận texture từ Wine mà tự chép bộ đệm này lên texture của nó;
  - game đưa một bộ đệm 3110400 byte (cỡ 1920x1080 NV12) ở **mỗi khung**, suốt cả phim, và nhận về 1382400 byte: dòng
    `Cannot read 3110400 bytes` xen kẽ từng khung với `Read 1382400 bytes` (113 và 109 lần), không phải chỉ lúc mở phim.
  Vậy sọc sinh ra **sau** Wine: ở bước Unreal chép bộ đệm lên texture chia sẻ, ở DXVK, hoặc ở Turnip. Giả thuyết còn
  lại: (a) đọc khi đang ghi dở vì texture chia sẻ không có khoá (hợp với "cảnh tĩnh không sọc"); (b) bước dòng 1472 là
  của ảnh trên Turnip (ảnh map trực tiếp). Phép thử không cần dựng lại gì: đặt `TU_DEBUG=sysmem`, rồi `TU_DEBUG=flushall`
  trong biến môi trường của game; và thử driver hệ thống (từ 0.1.125 đã có `sharedgpures.sys`, lần từ chối bộ nhớ trước
  đó là do thiếu tệp này). Chưa thử.
- **Thử trên POCO 13/12/2026 (app 0.1.133, phiên `claude-pukey`):** `TU_DEBUG=sysmem` và `TU_DEBUG=flushall` đều
  **không đổi gì**; driver System không chọn được trên Adreno 8xx (`driver-denylist.json` và `DriverSafety.resolveUsable`).
  Vậy không phải cách Turnip vẽ (GMEM, cache trong một device).
- **Đọc mã nguồn (phiên cloud 13/12/2026), các khâu đã loại:**
  - DXVK 2.3.1 (`DxvkContext::copyImageHostData`, `copyImageBufferData`): chép khung NV12 đúng từng plane, bước dòng
    lấy từ game, qua staging buffer căn 64 byte. Texture chia sẻ giữ layout GENERAL ở cả hai device.
  - Wrapper của app (nguồn: Pipetto-crypto/mesa, `src/vulkan/wrapper`): cấp phát có
    `VkExportMemoryAllocateInfo` (texture chia sẻ) đi thẳng xuống driver, wrapper không đụng. Wrapper chỉ tự cấp bộ nhớ
    (dma-heap `system-uncached`, rồi AHardwareBuffer, rồi opaque fd; chọn bằng `WRAPPER_RESOURCE_TYPE`) khi Wine bật
    `VK_EXT_map_memory_placed`, mà winevulkan chỉ bật cho game 32-bit (wow64). Game này 64-bit.
  - GStreamer trong imagefs không có ORC: đổi I420 sang NV12 bằng mã C. Wine ghi thẳng khung vào bộ đệm của game
    ("Read 1382400 bytes", không chép).
  - **Chưa ai kiểm nội dung** khung Wine trả về (mới kiểm bước dòng), và chưa đọc được mã Unreal ở bước chép.
- **Dạng sọc (dài 64 điểm, cao 1 dòng) hợp với "dòng cache của CPU chưa xuống RAM khi GPU đọc"**; chữ cuối dòng vỡ nét ở
  báo cáo 09/12 (hết khi ẩn bộ nhớ chia sẻ) cũng hợp. Chưa chứng minh; theo mã nguồn thì đường này không chạy cho game
  64-bit. Phép thử không cần dựng lại (biến môi trường trong `agvn-profile.json`, mỗi lượt một thứ):
  1. `WRAPPER_RESOURCE_TYPE=opaque` cùng `WRAPPER_DISABLE_PLACED=1`;
  2. `FEX_TSOENABLED=1` cùng `FEX_MEMCPYSETTSOENABLED=1` (bước game tự chép khung chạy dưới FEX);
  3. đổi DXVK của game sang bản mới hơn trong Cài đặt game (đường tải texture đã viết lại từ 2.5).
  Hết sọc ở lượt nào thì app tự đặt thứ đó cho game Electra trên Turnip. Cả ba không đổi: còn lại là hai device dùng
  chung texture không khoá, phải dựng lại DXVK.
- **Đợt B trên POCO (13/12/2026, 0.1.133):** `WRAPPER_RESOURCE_TYPE=opaque` cùng `WRAPPER_DISABLE_PLACED=1`: không
  đổi; `FEX_TSOENABLED=1` cùng `FEX_MEMCPYSETTSOENABLED=1`: không đổi; "Dùng giả lập CPU ổn định hơn": không đổi; DXVK
  3.2.1-arm64ec: game văng lúc phim mở khung đầu (`unimplemented function GDI32.dll.D3DKMTOpenResource2`, Proton 9
  thiếu hàm này). Anh Sơn: **Ludashi trên cùng máy phát phim này đúng** (chưa biết cấu hình của nó).
- **0.1.136 (bản thử):** game có Electra được mời "Chạy bằng Wine mới (Proton 10)". Đã gỡ 29/12/2026: sọc là do driver,
  không do Wine.
- **Nguyên nhân sọc: Turnip chép sai phần độ sáng của ảnh NV12 (đo trên POCO F8 Pro, Adreno 830, Turnip 26.2.0,
  29/12/2026).** Unreal đưa mỗi khung phim lên một texture NV12, tức hai mặt: độ sáng, rồi màu. Lệnh
  `vkCmdCopyBufferToImage` vào mặt độ sáng (`PLANE_0`) lấy bước hàng của bộ đệm bằng **một phần tám** bề ngang, làm tròn
  lên 64 byte: 2560 thành 320, 1920 thành 256, 1280 thành 192. Hàng thứ hai vì thế được đọc từ giữa hàng thứ nhất: hình
  thành sọc mảnh, cảnh một màu thì không thấy. Mặt màu và mọi loại ảnh một mặt (R8, R8G8, RGBA8) đều đúng, nên hình của
  game không sao, chỉ phim bị.
  - **Đo:** một `d3d11.dll` ghi lại khung ở từng bước chép của game: bộ đệm game viết đúng 100 %, sai ngay từ lần chép
    đầu tiên lên GPU. Rồi một chương trình Vulkan nhỏ, không có Unreal hay DXVK, ra đúng lỗi đó; đặt `bufferRowLength`,
    đổi sang ảnh LINEAR hay MUTABLE vẫn sai. Trên PC (RTX 5060 Ti) mọi ca đều đúng.
  - **Sửa: lớp Vulkan `libagvnmovie.so`** (`app/src/main/cpp/agvn/movie`, `AgvnMovieRows`): lệnh chép vào mặt độ sáng của
    ảnh NV12 được chia thành từng hàng một, mỗi hàng một vùng, nên bước hàng không còn được dùng tới. Đúng 100 % ở mọi cỡ
    đã thử; 2,7 ms cho khung 1920x1080, 3,5 ms cho 2560x1440. Chỉ game Electra trên Turnip nạp lớp này.
  - **Kiểm trên máy:** game đã báo (Unreal, phim 1920x1080) trên POCO, bản thử 29/12/2026 17:42: phim mở đầu và phim nền
    màn tiêu đề hết sọc, đúng màu. Chỉ có "chờ GPU ghi xong" (mục dưới) mà không có lớp này thì vẫn còn sọc.
  - `su-kien.txt` ghi ", hình của phim chép từng hàng (libagvnmovie.so)". Để so sánh: `AGVN_MOVIE_ROWS=0` trong biến môi
    trường của game thì sọc trở lại.
  - Turnip mới hơn có thể đã sửa: chạy lại `plane-copy.exe` (`scripts/agvn/movie/run-test.sh` dựng ra) như một game trên
    máy, không có dòng `BAD` thì bỏ được lớp này.
- **Việc bỏ khoá của 0.1.128 bỏ luôn việc chờ GPU (đọc mã DXVK và đo trên PC 29/12/2026).** Từng tưởng đây là nguyên nhân
  của sọc; không phải, nhưng là một lỗi thật nên vẫn sửa. Ở DXVK
  2.3.1, hàm nhả khoá (`ReleaseSync`, `src/d3d11/d3d11_resource.cpp`) làm hai việc: chờ GPU ghi xong texture, rồi nhả
  khoá. Không có phần mở rộng thì hàm trả về ngay ở dòng đầu, **bỏ luôn việc chờ**, nên device vẽ đọc khung còn đang
  ghi dở. DXVK 2.7.1 viết y như vậy.
  - **Đo trên PC** (RTX 5060 Ti, đúng `d3d11.dll` x64 trong app, hai device trong một tiến trình, mỗi khung một texture
    chia sẻ mới, 500 khung mỗi lượt): bỏ khoá như 0.1.128 thì sai 0 đến 9 khung khi GPU rảnh và **cả 500 khung khi GPU
    bận**. Có chờ thì không sai khung nào ở mọi lượt; `ReleaseSync` mất 0,8-1 ms, GPU bận thì 7-8 ms. Đo lại:
    `python scripts/agvn/dxvk/shared-texture-test.py "zig c++ -target x86_64-windows-gnu"`.
  - **Sửa:** vẫn bỏ khoá như cũ, và đổi thêm hai chỗ trong mã máy của `ReleaseSync` để nó vẫn chờ GPU
    (`AgvnDxvkKeyedMutex.WAIT`, cho hai bản 64-bit của DXVK 2.3.1 trong app; bản DXVK khác thì chỉ đổi tên phần mở rộng
    như cũ). Vẫn chỉ game Electra trên Turnip; lần mở của game khác trả `d3d11.dll` về đúng như gốc. Bản arm64ec mới
    kiểm bằng cách đọc mã máy, PC không chạy được nó. Thay gói DXVK 2.3.1 trong app thì `test_dxvk_wait.py` báo hỏng.
  - `su-kien.txt` ghi thêm ", chờ GPU ghi xong từng khung phim". Ghi "không chờ GPU ghi xong khung phim" là chỉ đổi được
    tên, "DXVK giữ nguyên" là không đổi gì. Nhật ký của DXVK vẫn có `AcquireSync: Not supported`, đó là đúng.
  - **Quay về cách cũ, để so sánh:** đặt `AGVN_MOVIE_WAIT=0` trong biến môi trường của game.
- **Nhật ký nêu thẳng bộ giải mã và kiểu ảnh (29/12/2026, `AgvnMovieFacts`):** với "Bật debug Wine", mỗi loại phim có
  một dòng trong `su-kien.txt`, vào lúc khung đầu tới game: "Phim trong game: avdec_h264 giải mã ra I420 1280x720, game
  nhận NV12 1280x720, 1382400 byte mỗi khung (dòng 1280 byte, không đệm)". Mức ghi của lượt chơi Electra giảm còn
  `GST_DEBUG=2,WINE:4,libav:4,videodecoder:5`: mức của 0.1.131 ghi 90 dòng mỗi khung (2 MB trong 5 giây), và phần giữa
  bị cắt bỏ là đúng đoạn mở phim. `avdec_…` là giải mã bằng CPU.
- **Test:** `AgvnMovieRowsTest`, `AgvnDxvkKeyedMutexTest`, `AgvnMovieFactsTest`, `AgvnElectraTest`,
  `tools/agvn/tests/test_dxvk_wait.py`, `scripts/agvn/movie/run-test.sh` (PC).

## Wolf RPG nạp 1,5-3 phút màn đen; app gọi là "Màn hình game vẫn đen" và "đứng hình" (bản 0.1.124)

- **Báo cáo (POCO 2510DPC44G, Adreno 830, app 0.1.102; Huyết Long, Wolf RPG 3.585, 32-bit, 72.874 tệp rời,
  09/12/2026):** mở game màn đen, FPS 0; ở giây 20 hiện hộp "Màn hình game vẫn đen"; chờ đủ lâu thì lên hình (bản gốc
  120-180 s, bản đã bỏ dòng lặp ~95 s). Trên PC game đọc 1.145 tệp lúc khởi động, 1.118 là icon; danh sách icon có
  2.073 dòng. Trên máy ước 60-80 ms mỗi lần mở tệp trong thư mục 1.133 tệp, ~35 ms trong thư mục 48 tệp; đọc thô bằng
  adb 0,5-2 ms. Luồng `media.module` (dịch vụ lưu trữ của Android) bận; `GamePro.exe` 11-25% một nhân.
  "Tự sửa lỗi" báo `froze-waiting` / `swapchain-frozen`.
- **Phần chậm:** thời gian tăng theo số tệp trong thư mục nghĩa là mỗi lần mở có một lần đọc cả thư mục: Wine tìm tên
  không phân biệt hoa thường, tên đúng không khớp thì đọc hết thư mục qua FUSE. **Báo cáo đo trên 0.1.102**, trước khi
  có "Tra tệp nhanh" (`libagvnfastdir.so`, 0.1.114), thư viện trả lời đúng các lần tra tên này từ danh sách thư mục
  giữ 1 giây. Có thể game đã nhanh hơn nhiều từ 0.1.114; chưa đo lại.
- **Sửa (chẩn đoán nhầm):**
  - `libagvnfastdir.so` đếm mỗi tệp game mở trong thư mục game (ô thứ hai của tệp đếm dùng chung; app tạo tệp 16
    byte, bản thư viện mới gặp tệp 8 byte của app cũ thì không đếm). `scripts/agvn/fastdir/run-test.sh` kiểm việc đếm.
  - `AgvnFileLoad` lấy mẫu số đó (vòng kiểm màn đen 2 s, vòng kiểm game chậm 5 s).
  - Hộp "Màn hình game vẫn đen": game mở từ 5 tệp/giây trở lên trong 7 giây gần nhất là đang nạp, như khi RAM tăng
    nhanh; hộp chờ tới khi game thôi nạp.
  - Khi game kết thúc: không vẽ khung nào mà 15 giây cuối vẫn mở từ 5 tệp/giây → vấn đề mới `froze-loading` ("Game chưa
    đứng hình: đang nạp dữ liệu rất chậm", chỉ có "Gửi nhật ký"; từ 29/12/2026 thêm "Chạy nhẹ" cho game RPG Maker,
    Ren'Py 6/7 và game trang web), đứng trước `swapchain-frozen` và `froze-waiting`;
    `su-kien.txt` ghi "… vẫn đang mở tệp (n tệp trong 15 giây cuối): đang nạp, chưa phải đứng hình". Lần chạy đó vẫn
    không tính là lần chạy tốt.
  - Từ 29/12/2026, game nạp mà không mở nhiều tệp cũng được nhận ra (`AgvnStillLoading`). Một game Wolf RPG Pro khác
    (POCO, 13/12/2026) đọc 1,4 GB gói dữ liệu vào RAM rồi giải mã ngay ở đó: màn đen 4 phút, một luồng kín một nhân, RAM
    tăng khoảng 35 MB mỗi 5 giây, dưới mức 64 MB của luật cũ. Hộp "Màn hình game vẫn đen" hiện ở giây 20, và người chơi
    thoát ở giây 45, 95, 183 thì "Tự sửa lỗi" báo `swapchain-frozen`.
    - Đang nạp là: 15 giây cuối (tính từ khung hình cuối) RAM tăng hoặc game đọc từ 20 MB, hoặc mở từ 5 tệp mỗi giây, và
      chưa quá 10 phút không có khung hình nào. Số đọc lấy từ `/proc/<pid>/io` của các tiến trình Wine, trừ phần trả lời
      của wineserver; máy không cho đọc thì chỉ dựa vào RAM và số tệp.
    - Người chơi thoát lúc đó: `froze-loading`. Game tự tắt lúc đó (Lg Light hết RAM khi đang nạp): không còn bị gọi là
      đứng hình, nên các vấn đề sau như `low-ram-end` được xét.
    - `su-kien.txt` ghi "… vẫn đang nạp (mở n tệp, RAM tăng x MB, đọc y MB trong 15 giây cuối): chưa phải đứng hình".
- **Chưa làm:** làm chính việc mở tệp nhanh hơn (bộ đệm cho cả tên có thật, hoặc chép dữ liệu game ra bộ nhớ riêng của
  app không qua FUSE). Cần số đo trên bản mới trước.
- **Test:** `AgvnFileLoadTest`, `AgvnStillLoadingTest`, `AgvnFastDirTest`, `AgvnDoctorTest`, `AgvnLanguageTest`,
  `run-test.sh`.
- **Thử máy:**
  1. Huyết Long (bản gốc, không bỏ dòng lặp) trên 0.1.124: bấm giờ tới khi lên hình. So với 120-180 s của 0.1.102.
  2. Trong lúc đen: không có hộp "Màn hình game vẫn đen" khi game còn nạp.
  3. Thoát khi còn đen: "Tự sửa lỗi" báo "Game chưa đứng hình: đang nạp dữ liệu rất chậm"; `su-kien.txt` có dòng số tệp.
  4. Một game Unity đứng thật (không mở tệp): vẫn báo như cũ.

## Game 3D: "Trái đi, phải xoay" như các bản port APK (bản 0.1.132)

- **Yêu cầu (anh Sơn, 11/12/2026, tệp giao việc `2026-12-11-game-3d-trai-di-phai-xoay.md` từ phiên port APK):** game 3D
  trong app điều khiển như bản port: nửa trái đặt ngón đâu cũng thành cần đi, nửa phải kéo để xoay, chạm nhanh vẫn bấm.
- **App đã có:** khi game giữ chuột (`AgvnMouseLook.locked()`), mọi ngón ngoài nút đều xoay camera (`AgvnLook.finger`).
  Thiếu đúng một thứ: cần đi nổi ở nửa trái (cần của bố cục "Hành động 3D" nằm cố định một chỗ).
- **Làm (`AgvnWalkPad` thuần Java, `AgvnWalkTouch` nối vào `InputControlsView.onTouchEvent`):**
  - ngón chạm xuống ngoài mọi nút, ở `x < nửa bề ngang`, khi game giữ chuột và chưa ngón nào giữ cần → ngón đó là cần
    đi tới lúc nhấc, kéo sang đâu cũng vậy. `InputControlsView` nhận nó trước `TouchpadView`, nên ngón đi không bao giờ
    xoay camera. Ngón khác vẫn sang `TouchpadView` và xoay như cũ;
  - tâm cần = điểm chạm đầu; bán kính 120/1080 chiều cao màn × cỡ cần (0,5-2); vùng chết 0,12; 8 hướng (phím xuống khi
    phần của trục vượt tan 22,5°);
  - phím: 4 phím của cần đầu tiên trong bố cục không phải chuột (người chơi đổi phím thì theo), cần tay cầm thì gửi cần
    trái analog; bố cục không có cần thì W A S D. Vậy bố cục "pc" của game Unity/Unreal cũng dùng được;
  - chạm nhanh (dưới 200 ms, không quá 1/40 cạnh ngắn) = bấm chuột trái tại chỗ (`TouchpadView.agvnTapAt`);
  - game hiện con trỏ (menu, thoại) → không có cần, chạm như cũ;
  - thả phím khi nhấc, khi Android lấy chạm (CANCEL), khi mở thanh bên / sửa nút / ẩn nút (`releaseElements`).
- **Cài đặt, theo game ("Camera 3D"):** công tắc "Trái đi, phải xoay" (mặc định **bật**, `walk=0` khi tắt) và cỡ cần
  (`walkSize`).
- **Đổi so với trước, cần biết:** khi game giữ chuột, ngón giữ yên hoặc kéo ở nửa trái trước đây xoay camera (giữ yên
  thì giữ chuột trái); nay là cần đi. Người quen xoay bằng nửa trái tắt được trong "Camera 3D". Game không giữ chuột
  (2D, visual novel, RPG Maker) không đi qua đường này.
- **Chưa làm:** đường "Chạy nhẹ" (Godot, HTML: `AgvnTouchSplit`, `AgvnGodotInput`); chụm hai ngón đổi khoảng cách
  camera; game 3D **không** giữ chuột (xoay bằng "Kéo để xoay" hoặc vùng xoay) chưa có cần nổi.
- **Test:** `AgvnWalkPadTest`. Chưa máy nào chạy.
- **Thử máy:**
  1. Game Unity/Unreal góc nhìn thứ nhất hoặc thứ ba giữ chuột: đặt ngón trái bất kỳ đâu ở nửa trái → vòng cần hiện
     dưới ngón, nhân vật đi theo hướng kéo, đi chéo được; ngón phải xoay; vừa đi vừa xoay; nhấc ngón là đứng lại.
  2. Chạm nhanh ở nửa trái: game nhận một cú bấm chuột. Các nút Nhảy, E, Bắn ở bố cục vẫn bấm được.
  3. Mở menu của game (con trỏ hiện): bấm được nút nằm nửa trái, không có cần.
  4. Đang giữ cần thì mở thanh bên: nhân vật không tự đi tiếp.
  5. "Camera 3D" → tắt "Trái đi, phải xoay": nửa trái xoay camera như trước 0.1.132. Chỉnh cỡ cần thấy vòng đổi cỡ.
  6. Game không phải 3D: cách chạm không đổi.
  `su-kien.txt` có dòng "Trái đi, phải xoay: ngón ở nửa trái thành cần đi (…)" ở lần đầu cần mọc.
- **Người chơi biết bằng cách nào (sau bản 0.1.148):** bảng "Bấm gì ở game này" (`AgvnKeyCard`) nói chạm vào đâu thì đi,
  xoay, bắn và từng phím ảo làm gì, đọc từ bộ phím đang dùng (phím có chữ riêng, như "Nhảy", thì kèm phím PC nó gửi).
  - Tự hiện một lần ở lần chơi đầu của game thêm từ bản này (extra `agvnKeyCard`), và thêm một lần khi game bắt đầu giữ
    chuột; game đã có trong thư viện thì chỉ xem trong menu: game Windows ở "Điều khiển", "Chạy nhẹ" ở menu bên trái.
  - Game Unity, Unreal hoặc đang giữ chuột mà bộ phím không có W A S D: bảng có nút dùng bộ "Hành động 3D"; bộ cũ vẫn ở 🗂.
  - Game có cheat của nhóm: nút và dòng menu "Mở cheat (F1)". Phím lấy từ chỗ nói về cheat trong tờ hướng dẫn cạnh
    game (`AgvnCheatKey`): `HUONG DAN CHEAT - AGVN.txt` hoặc tệp `.txt` khác có chữ `HUONG` trong tên. Không tờ nào nêu
    phím mà có tệp cheat thì là F1; riêng game Unity lấy phím ghi trên bảng cheat ("F2 bật/tắt") trong
    `Managed/AGVN.dll`.

## Vuốt tắt app thì nhật ký mất phần của Wine (bản 0.1.134)

- **Báo cáo (khách, Xiaomi 22041216G, Mali-G610 MC6, Android 14, app 0.1.127; Ma Pháp Chiến Binh Pure Stella,
  `ピュアステラ無料体験版.exe`, .NET 32-bit, engine chưa nhận ra, 12/12/2026):** "game treo xoay vòng không vào được".
  Năm phiên, phiên dài nhất 6 phút; phiên nào cũng "Rời app khi game còn đang khởi động" rồi người chơi vuốt tắt AGVN.
  App chưa thấy game vẽ khung nào (`AgvnSessionTrack.started()` sai), nên vòng xoay là màn chờ của app.
- **Không đủ dữ liệu để biết vì sao game không lên:** không phiên nào có `wine-cuoi.txt`. `removedByPlayer` chép đuôi
  log Wine khi người chơi vuốt app đi, nhưng Android kết thúc tiến trình trước khi tệp được ghi.
- **Sửa:** `AgvnSessionLog.keepWineTail`: trong lúc game chạy, đuôi log Wine được ghi vào thư mục phiên mỗi 15 giây
  (vòng kiểm game chậm, `AgvnSlowWatch`), và ngay khi người chơi rời app (`AgvnSlowWatch.stop`).
- **Về game này (chưa sửa):** game .NET 32-bit trên Mali có nhiều chỗ có thể vướng (bộ nhớ đồ họa 32-bit trên Mali,
  Zink trên driver Vulkan 1.1, Wine Mono qua FEX). Cần nhật ký có phần Wine, và biết game làm bằng engine gì.
- **Thử máy:** mở một game, chờ 30 giây, vuốt tắt AGVN; mở lại app, gửi nhật ký: phiên đó có `wine-cuoi.txt`.

## "Tự sửa lỗi" nói rõ game HTML thiếu tệp (bản 0.1.134)

- **Báo cáo (khách, Meizu Lucky 08, Adreno 710, app 0.1.133; Mô Phỏng Xuất Trong Tha Ga, NW.js chạy "Chạy nhẹ",
  13/12/2026):** "Màn hình đen dù game vẫn chạy". "Tự sửa lỗi" chỉ có "Chạy bằng Windows"; lần thử đó game (Chromium
  trong Wine) tắt sau 22 giây với mã `0x80000003`.
- **Nhật ký phiên Chạy nhẹ (`chay-nhe-lan-truoc.txt`):** game chạy (`started=1`), nhưng không tìm thấy trong thư mục
  game: `assets/title/key.webp`, ảnh nền `assets/p1/bg/seal_base_day.*`, ảnh mặt `assets/p1/faces/*`, ảnh đứng
  `assets/p1/stand/*`, ảnh `assets/ev/welcome/*.jpg` (`not-found in …`: thư mục có, tệp không có, kể cả không phân
  biệt hoa thường). Bản game trên máy bị chép thiếu; app không làm ra được tệp đó.
- **Sửa:** `AgvnLightMissing`: hộp "Tự sửa lỗi" của game HTML ("Chạy nhẹ") thêm một dòng nếu phiên Chạy nhẹ gần nhất
  của game đó có tệp `not-found`: số tệp, ba tên đầu, và nhắc chép lại đủ thư mục game. Tệp "ngắn" (`short:`) và thư
  mục không có quyền đọc (`no-access`) không tính.
- **Test:** `AgvnLightMissingTest`.
- **Thử máy:** xoá một ảnh nền của một game HTML, chơi tới chỗ dùng ảnh đó, thoát, "Tự sửa lỗi" → "Màn hình đen…":
  có dòng "Lần chơi trước, game không tìm thấy 1 tệp…".

## Game Unity từng chạy nay xoay vòng mãi trên vài máy; app tự thử mở không có "Tra tệp nhanh" (bản 0.1.135)

- **Báo cáo (11-13/12/2026):** khách báo game đang chơi được, cập nhật app xong không vào được; Winlator trên cùng
  máy vẫn vào. Hai nhật ký: OnePlus PKG110 (SM8650, Android 17, app 0.1.127; Mad Island, Tenants of the Dead) và OPPO
  PLE110 (SM8735, Android 16, 0.1.133; Quỷ Cốc Bát Hoang, cùng bản đó lần đầu chạy được). Game không vẽ khung nào;
  các phiên kết thúc bằng "o-stop(40)" của máy. **Không nhật ký nào có dòng của Wine** (sửa ở mục trên), nên nguyên
  nhân **chưa biết**. Maintainer: "đa số máy Elite", và "đừng bắt khách làm gì, mở app là chạy được".
- **Đã soát:** 0.1.126 → 0.1.127 chỉ khác một đoạn của `AgvnElectra` (game Unreal có Electra). Thứ AGVN có mà
  Winlator không có, chạy trong mọi tiến trình Wine và đổi gần đây (0.1.124: đếm tệp mở), là `libagvnfastdir.so`.
  Đọc lại mã và chạy `run-test.sh` không thấy lỗi; đây là nghi vấn, không phải kết luận.
- **Sửa (`AgvnSafeStart`), không hỏi người chơi:** mỗi lần mở game Windows app đánh dấu `agvnStartPending`, xoá khi
  game lên hình (`AgvnStartupProgress`). Hai lần mở liên tiếp không lên hình → lần kế tiếp tự mở với
  `AGVN_FASTDIR=0`. Lên hình: giữ cho game đó (`agvnSafeStart=keep`) và `su-kien.txt` ghi rõ, tức là đã tìm ra thủ
  phạm. Không lên: bật lại, không thử nữa (`no`). Game lên hình bình thường không bao giờ bị đụng; biến
  `AGVN_FASTDIR` người chơi tự đặt được giữ. Từ 29/12/2026, lần mở mà Wine không ghi dòng nào không phải chờ đủ hai lần
  (`AgvnSilentStart`, mục "Không vào được game nào, Wine không ghi một dòng" bên dưới).
- **Cái giá:** game Unity dò tệp nhiều (Kameko) mà người chơi thoát sớm hai lần sẽ có một lần mở chậm hơn.
- **Test:** `AgvnSafeStartTest`.
- **Đọc nhật ký sau bản này:** tìm "Tra tệp nhanh" trong `su-kien.txt`: "lần này app tự mở không có…", rồi "Game lên
  hình khi mở không có…" (thủ phạm là thư viện) hoặc "…cũng không lên hình" (không phải nó; đọc `wine-cuoi.txt`).

## Game web: "require(...).inflateSync is not a function" lúc mở (bản 0.1.137)

- **Báo cáo (anh Sơn, ảnh chụp 14/12/2026, đường "Chạy nhẹ"):** màn đen với "启动失败 / 起動エラー — TypeError:
  require(...).inflateSync is not a function at …/js/main.js:47:45". Chưa có nhật ký, chưa biết tên game.
- **Nguyên nhân:** `main.js` của game gọi `require('zlib').inflateSync` để giải nén dữ liệu lúc khởi động. `require` của
  app (`html-compat.js`) không có `zlib`, trả về đối tượng rỗng (và ghi "[AGVN] app chưa hỗ trợ mô-đun Node: zlib").
- **Sửa:** `assets/agvn/html-node-zlib.js` (nạp sau `html-node-modules.js`, `AgvnHtmlNode.SCRIPTS`): `inflate`,
  `inflateRaw`, `gunzip`, `unzip` (bản Sync và bản callback), tự viết bằng JS, trả về Buffer; kiểm adler32/crc32 như
  Node. `deflate`, `deflateRaw`, `gzip` ghi khối không nén (zlib nào cũng đọc được). Chưa có stream
  (`createInflate`…) và brotli: ném lỗi có tên hàm.
- **Test:** `tools/agvn/tests/html_zlib_sim.js` so với zlib của Node: 6 mẫu × 4 mức nén × 3 chiến lược × 5 cách giải
  nén, dữ liệu hỏng bị từ chối đúng thông báo, và lời gọi như trong báo cáo qua `require`. Chưa chạy trên game thật.
- **"incorrect header check" sau đó (3 khách báo; sửa sau bản 0.1.148):** không phải khách tải hỏng. Game đọc tệp nén
  bằng `fs.readFileSync(tệp)` không ghi bảng mã, là Buffer trên PC, còn `html-compat.js` trả chữ UTF-8: byte nào không
  thành chữ thì mất.
  - Tệp không phải chữ UTF-8 giờ trả đúng Buffer (`readFileSync`, `readFile`, `fs.promises`, cả tệp nhị phân game tự ghi).
    Tệp chữ vẫn trả chữ như trước, vì có plugin gọi thẳng `.split`, `.length` trên đó.
  - Đọc byte còn sai ở một chỗ khác: tệp mở đầu bằng dấu BOM (`FF FE`, `FE FF`, `EF BB BF`) thì trình duyệt luôn đọc thành
    chữ Unicode, dù app xin từng byte (đã đo bằng Chrome). App xin lại tệp đó từ byte thứ hai (`Range`, WebView tự cắt).
    Tệp như vậy mà chỉ có chữ ASCII thì app nhận ra nhờ kích thước tệp lớn hơn số chữ nhận về.
    Trước đó `fs.copyFileSync` một tệp JSON có BOM ra tệp hỏng.
  - Game của ba khách sau bước này dừng ở `evalNWBin` (mã biên dịch của NW.js, xem mục "evalNWBin" bên trên): câu báo mời
    "Chạy bằng Windows".
  - Test: `tools/agvn/tests/html_fs_bytes_sim.js`.

## Không vào được game nào, Wine không ghi một dòng (OPPO CPH2699; bản 0.1.138 chỉ thêm phần đo)

- **Báo cáo (qua anh Sơn, nhật ký 14/12/2026 22:12; OPPO CPH2699, SM6450, Adreno 710, Android 16, RAM 11 GB, app
  0.1.133 rồi 0.1.135; MAID IN CAVE, Unity, Proton 9 arm64ec, FEXCore 2601, driver System):** "không vào được bất kỳ game
  nào". Ba phiên, không phiên nào lên hình; hai phiên 0.1.135 dài 1,5 và 3,5 phút rồi bị vuốt tắt.
- **Điều nhật ký cho thấy:**
  - `enable_wine_debug=true`, `WINEDEBUG=warn+all,…`, mà tệp log Wine **0 byte** và không có `wine-cuoi.txt` dù 0.1.135
    lưu đuôi log mỗi 15 giây. Phiên chạy được trên máy khác ghi dòng đầu "esync: up and running." (của wineserver)
    ngay giây đầu. Vậy ở đây Wine kẹt **trước khi wineserver chạy xong bước đầu**, hoặc không chạy tới wineserver.
  - `moi-truong.txt` có đủ lệnh chạy Wine và sự kiện "Giả lập 32-bit: FEXCore" (ghi ngay trước `ProcessHelper.exec`),
    nên phần Java đã đi hết tới lúc gọi Wine.
  - Không có sự kiện "Tiến trình Wine còn chạy từ trước khi mở game" (`AgvnSessionLog.staleWine`): không phải do Wine
    cũ còn sót. Em đã nghi chỗ này và nhật ký bác bỏ.
  - RSS của app và game cao nhất 317-390 MB: game chưa nạp gì. RAM trống hơn 4 GB, máy không nóng.
- **Chưa biết nguyên nhân.** Cùng dạng với ba nhật ký 11-13/12 (OnePlus PKG110, OPPO PLE110): cả bốn máy đều là
  OPPO/OnePlus chạy Android 16-17. Nghi vấn còn lại như mục 0.1.135: thư viện nạp trước Wine (`libagvnfastdir.so` và
  các thư viện `LD_PRELOAD` khác), hoặc bước Wine khởi động wineserver trên ColorOS/OxygenOS 16. Máy này mới mở hỏng
  hai lần trên 0.1.135, nên lần mở thứ ba (`AgvnSafeStart`, không "Tra tệp nhanh") chưa chạy.
- **Thêm ở 0.1.138 (`AgvnSilentStart`, chỉ đọc):** Wine chưa ghi dòng nào sau ~30 giây và ~75 giây thì `su-kien.txt`
  ghi "Wine chưa ghi dòng nào… Tiến trình Wine: tên (pid) trạng thái, số luồng, chờ ở <wchan>, syscall <số>" cho tối
  đa 8 tiến trình (`/proc/<pid>/stat`, `wchan`, `syscall`, `task`). Không có tiến trình nào cũng ghi.
- **Đọc nhật ký sau bản này:** không có tiến trình → Wine thoát ngay (xem mã thoát); chỉ có `wine`, không có
  `wineserver` → kẹt ở bộ nạp / thư viện nạp trước; có `wineserver` trạng thái T → bị hệ thống dừng; `chờ ở` cho biết
  hàm của kernel (futex, đọc ống, FUSE…).
- **Tự mở lại (từ 29/12/2026, `AgvnSilentStart.startsAgain`):** Wine chạy đủ 30 giây mà chưa ghi dòng nào thì app tự tắt
  lần mở đó, báo "Game bị treo lúc mở. App đang tự mở lại theo cách khác…" và mở lại game không có "Tra tệp nhanh", ngay
  ở lần đầu. Trước đó người chơi phải tự tắt hai lần, lần thứ ba mới vào được.
  - Chỉ khi chắc là treo: lần mở đó có `libagvnfastdir.so`, esync đang bật (`WINEESYNC=1`), wineserver của bản Wine đó có
    dòng "esync: up and running" để ghi (Proton 9 và Proton 10 của app đều có), và Wine chưa mở cửa sổ nào. Lúc game bị
    tạm dừng hoặc người chơi đang ở app khác không tính vào 30 giây.
  - Theo luật chung ở mục "Khi nào app tự làm": nhiều nhất một lần cho mỗi lần bấm "Chơi", và người chơi tắt được cho
    từng game. Không được tự mở lại thì app chỉ ghi lại: lần bấm "Chơi" sau mở không có thư viện.
  - Lần mở lại lên hình: cả máy mở game không có thư viện từ đó (`agvn_fastdir_off_phone`, mục 0.1.139 bên dưới). Chưa
    lên hình thì chưa nhớ gì cho máy; lần mở kế vẫn không có thư viện, phòng khi người chơi thoát sớm
    (`agvnSafeStart=silent`).
  - Hai lần không có thư viện đều không lên: thư viện không phải thủ phạm. Bật lại, và app không tự mở lại game đó nữa
    (`agvnSafeStart=no:2`).
  - Game mang dấu `no` (một lần thử không lên, có khi chỉ vì người chơi thoát sớm) cũng được mở lại như vậy khi Wine
    treo. Bản 0.1.147 trở về trước coi `no` là xong, nên game đó treo mãi, kể cả trên máy đã biết là kẹt vì thư viện.
  - Phiên bị tắt như vậy không tính cho game hay cho cách sửa đang thử: "Tự sửa lỗi" bỏ qua, `tom-tat.txt` ghi "Wine bị
    treo lúc mở: app tự tắt để mở lại game".
  - `su-kien.txt`: "Wine bị treo lúc mở: 30 giây không ghi dòng nào…" kèm các tiến trình Wine; phiên sau có "Ở lần mở trước
    Wine bị treo khi có "Tra tệp nhanh"…", rồi "Game lên hình khi mở không có…" nếu đúng là do thư viện.
- **Test:** `AgvnSilentStartTest`, `AgvnSafeStartTest` (giả lập máy treo khi có thư viện, và máy treo cả khi không có).

## "Tra tệp nhanh" là thứ chặn Wine trên máy OPPO/OnePlus Android 16+; tắt cho cả máy (bản 0.1.139)

- **Tin từ anh Sơn (14/12/2026):** trên các máy đã báo, lần mở thứ ba (không `libagvnfastdir.so`, `AgvnSafeStart`) vào
  được. Vậy thủ phạm là thư viện đó trên các máy này. Em chưa xem nhật ký của các lần mở đó (dòng "Game lên hình khi mở
  không có "Tra tệp nhanh"…"); kết luận dựa trên lời báo.
- **Chưa biết:** thư viện làm Wine kẹt ở chỗ nào. Nhật ký CPH2699 cho thấy kẹt trước dòng đầu của wineserver. Nghi
  vấn chưa kiểm: `pthread_atfork(fd_lock, fd_unlock, forked_child)` trong `fast-dir-cache.c` (Wine fork ra wineserver
  ngay lúc đầu). `AgvnSilentStart` (0.1.138) sẽ ghi tiến trình nào chờ ở đâu.
- **Sửa:** `AgvnSafeStart.PREF_PHONE` (`agvn_fastdir_off_phone`): lần thử của một game lên hình → cả máy mở mọi game
  không có thư viện ngay từ lần đầu. Game mà lần thử riêng của nó không giúp (`no`) vẫn dùng thư viện. Biến
  `AGVN_FASTDIR` người chơi tự đặt được giữ. Màn hình Wine mở không qua game nào cũng vậy (từ 29/12/2026).
- **Cái giá:** trên máy đó game Unity dò tệp nhiều (Kameko) mở chậm hơn, như trước khi có thư viện. Máy khác không đổi.
- **Test:** `AgvnSafeStartTest.aPhoneWhereATrialCameUpStartsEveryGameWithoutTheLibrary`.

## `libagvnfastdir.so` không còn chỗ nào đứng chờ (bản 0.1.140)

- **Yêu cầu (anh Sơn, 15/12/2026):** "sửa tận gốc đi đừng chừa nghi vấn".
- **Điều đã biết:** trên các máy OPPO/OnePlus Android 16-17, có thư viện thì không game nào lên, không có thì lên
  (`AgvnSafeStart`, lời anh Sơn 14/12). Lỗi bắt đầu sau 0.1.124. Nhật ký CPH2699: Wine không ghi dòng nào.
- **0.1.124 đổi gì trong thư viện (`git show 757645a`):** đếm tệp mở. Từ đó **mọi** lệnh mở tệp thành công đều gọi
  `fd_active()`, tức `pthread_once(init)` chạy ngay ở lệnh mở tệp đầu tiên của mỗi tiến trình Wine (trước đó chỉ chạy
  khi Wine dò thư mục trên bộ nhớ máy).
- **Lỗi tìm ra và chứng minh được trên PC:** nếu trong lúc `init` đang chạy mà có một lệnh mở tệp quay lại thư viện
  (từ bất cứ hàm nào `init` gọi: `getenv`, `malloc`, `mmap`, `pthread_atfork`…), nó gọi lại `pthread_once` trên chính
  luồng đó và **chờ mãi**, không ghi được dòng nào. `scripts/agvn/fastdir/reenter.c` dựng đúng tình huống này: thư
  viện 0.1.139 đứng tới hết giờ (20 giây), bản mới chạy qua.
- **Điều CHƯA chứng minh được:** rằng trên máy OPPO/OnePlus chính tình huống này xảy ra (thư viện C của hãng có mở tệp
  trong các hàm đó hay không). Không có máy và chưa có nhật ký `AgvnSilentStart` từ máy bị. Vì vậy bản mới không chỉ
  sửa một chỗ mà bỏ **mọi** chỗ thư viện có thể chờ:
  - không còn `pthread_once`: hàm thật của thư viện C và cài đặt được đọc trong constructor lúc nạp thư viện (một
    luồng); lệnh gọi tới trước đó tìm hàm không cần khoá và coi thư viện là tắt;
  - khoá chỉ `trylock` (`fd_trylock`): không lấy được thì đi thẳng xuống đĩa như khi không có thư viện (luồng khác,
    signal handler). Không còn `pthread_mutex_lock`, không còn `fd_locked_here`;
  - `fork` không chờ khoá: `fork_before` chỉ thử khoá; tiến trình con được tách lúc luồng khác đang giữ khoá thì tắt
    thư viện trong tiến trình đó (tới khi nó chạy chương trình khác).
- **Thử trên PC (`scripts/agvn/fastdir/run-test.sh`):** Wine tìm tệp y như không có thư viện; Mono dò 2.000 lần: 168.004
  lượt xuống đĩa không có thư viện, 4.124 có; đếm tệp mở đúng; gọi ngược lúc khởi tạo không chờ; 6 luồng + signal mỗi
  0,3 ms + 400 lần fork: không chờ, không con nào trả lời sai. Biên dịch cho arm64 bằng NDK không cảnh báo.
  `AgvnSafeStartTest.theLibraryHasNoPlaceToWait` cấm `pthread_once`, `pthread_mutex_lock`, `pthread_cond` quay lại.
- **Thử lại trên máy từng bị, tự động (`AgvnSafeStart.retest`, `agvn_fastdir_retest`):** máy (hoặc game) từng bị tắt
  thư viện được mở **một lần** với thư viện mới. Lên hình → `ok:2`, bật lại cho mọi game, sự kiện "Game lên hình với
  "Tra tệp nhanh" bản mới…". Không lên → lần mở sau `bad:2`, tắt như cũ, không thử nữa; phiên hỏng đó có dòng của
  `AgvnSilentStart` cho biết tiến trình nào chờ ở đâu. Máy chưa từng bị không qua bước này.
- **Cái giá:** nếu bản mới vẫn kẹt trên một máy, người chơi máy đó gặp đúng một lần mở hỏng; từ 29/12/2026 app tự mở lại
  lần đó sau 30 giây.
- **Tắt oan (đo trên POCO F8 Pro, 29/12/2026):** một game Unity có hình sau 0,9 giây rồi đứng yên chờ chạm. Người chơi
  thoát hai lần mà không chạm, app đếm là hai lần không lên hình (khi đó "lên hình" là vẽ đều hoặc trả lời cú chạm); lần
  thử không có thư viện có chạm, nên cả máy bị tắt "Tra tệp nhanh" mãi mãi (`bad:2`). Nay khung hình đầu tiên của game đã
  là lên hình (`AgvnStartupProgress.showed`). `LIB` = 3: máy từng bị tắt, đúng hay oan, được mở thử một lần với thư viện;
  các số `ok:2`, `bad:2` ở trên nay là `ok:3`, `bad:3`.
- **Đọc nhật ký sau bản này:** `agvn_fastdir_retest=ok:2` trong `thiet-bi.txt` (Cài đặt rút gọn) = đã sửa đúng trên máy
  đó; `bad:2` = chưa, xem `su-kien.txt` của phiên thử.

## Quay video trong app (bản 0.1.141)

- **Yêu cầu (anh Sơn, 15/12/2026):** "thêm tính năng quay video trong app".
- **Cách làm:** dùng chức năng quay màn hình của Android (MediaProjection), vì nó chạy được cho mọi cách chạy game
  (Wine, Ren'Py, RPG Maker, Godot, KiriKiri, HTML) mà không phải đụng vào từng engine.
  - `AgvnRecordActivity` (màn trong suốt, tiến trình `:rec`): đang quay thì dừng; chưa quay thì xin quyền ghi âm (một
    lần, Android 10+), rồi mở câu hỏi quay màn hình của Android (lần nào cũng hỏi), có trả lời mới khởi động dịch vụ.
  - `AgvnRecordService` (foreground, loại `mediaProjection`): thông báo "Đang quay video" có nút "Dừng quay"; người
    chơi dừng từ nút của Android hay tắt màn hình thì tệp được đóng đúng.
  - `AgvnRecorder`: màn hình → H.264 (cạnh ngắn tối đa 720, 30 khung/giây, khoảng 4,4 Mbit ở 1280×720,
    `AgvnRecordSize`); tiếng của **chính app** (`addMatchingUid(myUid)`, không micro, không app khác) → AAC; ghép MP4
    (`AgvnRecordMux`, giữ các gói tới trước khi đủ track để video không mất khung đầu).
  - Lưu `Movies/AGVN-Player/AGVN-<ngày>-<giờ>.mp4`, báo cho Thư viện ảnh quét. Không có mạng trong các lớp này.
- **Chỗ bấm:** thanh bên của game Windows (`AgvnRecordRow`, cạnh "Camera 3D") và menu "Chạy nhẹ" (`AgvnLightMenu`).
  `AgvnLightMenu` là menu chung của HTML, Ren'Py, RPG Maker (RGSS, EasyRPG), Godot và KiriKiri (từ 29/12/2026), nên đều có mục này.
- **Quyền mới trong APK:** `RECORD_AUDIO` (chỉ để thu tiếng game; người chơi từ chối thì video không tiếng) và
  `FOREGROUND_SERVICE_MEDIA_PROJECTION`.
- **Cái giá:** khi đang quay, bộ mã hoá video chạy cùng game, máy yếu sẽ tụt khung. Không quay thì không tốn gì.
- **Chọn chất lượng** (29/12/2026): hộp "Quay video" có "Hình vừa (720p)", như cũ và là mặc định, và "Hình nét hơn (1080p)",
  mỗi dòng ghi số MB cho một phút (khoảng 42 và 94 MB ở màn 20:9). App nhớ lựa chọn (`agvn_record/sharp`). Màn hình 720p trở
  xuống, hoặc máy có bộ mã hoá không nhận cỡ đó ở 30 khung/giây (`AgvnRecorder.takes`): không có phần chọn, quay 720p.
- **Chưa làm:** quay kèm micro; lưu 30 giây vừa chơi; xoay màn hình giữa lúc quay (video giữ hướng lúc bắt đầu). Chờ phần
  đang có chạy tốt trên máy thật đã.
- **Test:** `AgvnRecordSizeTest` (cỡ hình, bitrate, chỉ tiếng của app, không mạng, có câu hỏi của Android). **Chưa
  máy nào chạy**: phần quay thật (MediaProjection, bộ mã hoá, ghép tệp) không thử được trên JVM.
- **Thử máy:**
  1. Game Windows → thanh bên → "Quay video": Android hỏi quyền ghi âm (lần đầu) rồi hỏi quay màn hình; đồng ý →
     thông báo "Đang quay video". Chơi 30 giây, chọn lại mục đó → "Đã lưu video: Movies/AGVN-Player/…".
  2. Mở tệp bằng Thư viện ảnh: có hình, có tiếng game, hình và tiếng khớp nhau, không méo tỉ lệ.
  3. Từ chối quyền ghi âm → vẫn quay được, video không tiếng, app báo rõ.
  4. Dừng bằng nút "Dừng quay" trên thông báo, và bằng nút dừng của Android: tệp vẫn mở được.
  5. Game "Chạy nhẹ" (HTML): menu có mục "Quay video", quay và dừng được.
  6. Đang quay thì vuốt tắt app: tệp có thể hỏng; ghi lại kết quả.
- **0.1.142 (anh Sơn, 15/12/2026: "thêm cho kiri với mục ghi âm bật tắt"):**
  - **Bật tắt tiếng:** `AgvnRecordActivity` hiện hộp "Quay video" với ô "Thu tiếng của game" (nhớ trong
    `agvn_record/sound`, mặc định bật) và nút "Bắt đầu quay". Tắt thì không xin quyền ghi âm, video không tiếng, app báo
    "không thu tiếng". Android 9 trở xuống: ô bị khoá, có chữ giải thích.
  - **KiriKiri:** từ 29/12/2026 có menu "Chạy nhẹ" như các game khác. Trước đó máy `:krkr2` chỉ có menu của engine, nên mục
    "Quay video" còn nằm ở **thông báo** "đang chạy game" của máy đó (`AgvnKeepAlive.Krkr2.agvnActions`,
    `NotificationService.agvnActions`). Dừng bằng chính nút đó hoặc thông báo "Đang quay video".
  - **Thử máy:** (1) bỏ dấu ô tiếng → không hỏi quyền ghi âm, video không tiếng; mở lại thấy ô vẫn bỏ dấu; (2) game
    KiriKiri: kéo thông báo, bấm "Quay video", hộp hiện đè lên game, quay và dừng được, game chạy tiếp.

## Ren'Py 7: "Tự sửa lỗi" mời Chạy nhẹ dù hồ sơ ghi `runner: wine`; không có đường về; save 7.8.7 làm bản Windows văng (bản 0.1.146)

- **Báo cáo (tệp `2026-12-18-renpy7-chay-nhe-bo-qua-runner-wine-va-ket-khong-ve-windows.md`, phiên port; làm lại trên
  POCO 2510DPC44G, app 0.1.133; game Bí mật trong căn nhà, Ren'Py 7.4.11):** khách gặp "AttributeError: 'module'
  object has no attribute 'Formatter'" (Ren'Py 7.8.7, Android). Máy và bản app của khách chưa rõ; đường làm lại được:
  "Tự sửa lỗi" → "Game chậm" → cách 1 "Thử Chạy nhẹ", dù `agvn-profile.json` ghi `"runner": "wine"`.
- **A. Hai nơi trả lời ngược nhau.** `AgvnRunMode.lightFor` tôn trọng hồ sơ, `AgvnRenpyWine.fix` thì không. **Sửa:** một
  luật chung `AgvnRunMode.saysWindows(profile)`; `AgvnRenpyWine.offersLight` dùng nó. Game không ghi `runner` vẫn được mời.
  Từ 29/12/2026 mọi nút "Chạy nhẹ" của "Tự sửa lỗi" theo luật này (`AgvnFixes.TO_LIGHT`), không riêng Ren'Py.
- **B. Đang Chạy nhẹ mà "Cách chạy" chỉ nói "chỉ chạy được bằng Windows".** **Sửa:** `AgvnRunMode.ways`: thẻ đang
  Chạy nhẹ và có exe thì luôn hiện lựa chọn, kể cả khi không còn gì mời Chạy nhẹ. Áp dụng cho máy đã lỡ bật từ trước.
- **C. Save.** Ren'Py 7 "Chạy nhẹ" ghi thẳng vào `game/saves`; save 7.8.7 → bản Windows 7.4.11 văng khi nạp (đo trên
  PC, phiên port). Em đọc mã 7.8.7: `renpy.py` chọn `ANDROID_OLD_PUBLIC/game/saves` nếu là thư mục ghi được, và trên
  điện thoại `savelocation.py` không thêm `game/saves` của game. **Sửa:** `ANDROID_OLD_PUBLIC` =
  `AGVN-Player/renpy/<game>/renpy7` (`AgvnRenpy7.home`), lần đầu chép mọi tệp của `game/saves` sang
  (`AgvnRenpyPy2.prepareSaves`), nên người đang chơi không mất save. Không dùng chung thư mục với lần thử Ren'Py 8, vì
  có tệp ở đó thì game bị giữ ở Ren'Py 8. Chuyển về Windows (ở "Cách chạy" và ở menu trong game) có lời nhắc
  `agvn_runner_renpy7_saves`.
  - **Không cứu được:** save 7.8.7 đã lỡ ghi vào `game/saves` trước bản này vẫn nằm đó; bản Windows nạp đúng tệp đó sẽ
    văng. App không xoá tệp của người chơi.
- **D. Chữ.** Nút sửa lỗi và dòng `su-kien.txt` nói "Ren'Py 8": sai. Nay ghi Ren'Py 7 của app (và trường hợp vẫn là
  Ren'Py 8), "file lưu riêng" nay đúng. Hồ sơ ghi `wine` thì `su-kien.txt` nói rõ vì sao không mời.
- **E. `Formatter`.** Ren'Py 7.8.7 chỉ còn đối tượng `formatter`, không còn lớp `renpy.substitutions.Formatter`.
  `agvn7.old_formatter` thêm lại tên đó (lớp con của `string.Formatter`, ghi vào `name_blacklist` để Ren'Py không sao
  lưu). **Chỉ hết văng lúc mở:** không gì của 7.8.7 gọi lớp này, nên thứ bản vá của game đổi trong cách điền chữ sẽ
  không có tác dụng. Chưa chạy trên game thật.
- **F. Vạch kéo:** vùng chạm 80×18 dp → 56×14 dp (`AgvnBarAutoHide`). Chạm vào vạch vẫn mở thanh như cũ; em không đổi
  sang "chỉ vuốt" vì người chơi đã quen chạm.
- **Còn hở sau bản này, đã sửa 29/12/2026 (`AgvnRenpySaves`):** "Nhập save" / "Xuất save" ở thư viện và việc thêm bản
  mới của game chỉ biết `game/saves` của game Ren'Py, tức save của bản Windows. Nay có cả save của Ren'Py 7 "Chạy nhẹ"
  và của lần thử Ren'Py 8.
- **Test:** `AgvnRunModeTest` (hai bài mới), `AgvnRenpyPy2Test` (hai bài mới), `test_renpy7_start.py` (Formatter).
- **Thử máy:** (1) game Ren'Py 7 ghi `runner: wine`: "Tự sửa lỗi" không còn dòng "Thử Chạy nhẹ"; game không ghi thì
  còn. (2) Thẻ đang Chạy nhẹ: "Cách chạy" có hai lựa chọn, chọn Windows thấy lời nhắc về file lưu, game mở bằng Wine.
  (3) Lưu ở Windows → Chạy nhẹ thấy save; lưu ở Chạy nhẹ → về Windows: không văng, save Windows cũ còn, save mới của
  Chạy nhẹ không có ở Windows. (4) Bản game cũ (chưa sửa Formatter) mở được bằng Chạy nhẹ.

## Chia sẻ màn hình lên Discord: game "Chạy nhẹ" (HTML) đen, Android báo "vì lý do bảo mật" (bản 0.1.147)

- **Báo lỗi (19/12/2026):** người xem stream Discord của người chơi chỉ thấy màn đen; điện thoại báo nội dung bị ẩn vì
  lý do bảo mật. App khác chia sẻ bình thường.
- **Nguyên nhân (đọc mã Android 15, `android15-release`):** `TextView.getAutofillHints()` tự thêm gợi ý
  `passwordAuto` cho **mọi** kiểu mật khẩu, kể cả `TYPE_TEXT_VARIATION_VISIBLE_PASSWORD`. Với
  `CONTENT_SENSITIVITY_AUTO`, `View.isContentSensitive()` coi gợi ý đó là nhạy cảm. Khi đang chia sẻ màn hình,
  Android 15+ che cả cửa sổ app nếu có một view như vậy đang hiện, dù view trong suốt.
  - Ô ẩn 1×1 của `AgvnHtmlTyping` (bàn phím ⌨ của game HTML) dùng `VISIBLE_PASSWORD` để bàn phím không tự sửa chữ.
    Ô này gắn vào cửa sổ suốt lúc game chạy, nên game "Chạy nhẹ" (RPG Maker MV/MZ, Tyrano) luôn đen khi chia sẻ.
  - App không đặt `FLAG_SECURE` ở đâu, và `allowAudioPlaybackCapture="true"`.
- **Sửa:** từ Android 15, ô đó đặt `setContentSensitivity(CONTENT_SENSITIVITY_NOT_SENSITIVE)`. Kiểu nhập giữ nguyên,
  nên bàn phím vẫn không tự sửa chữ. Ô này không bao giờ giữ mật khẩu.
- **Giữ nguyên, vì đó là mật khẩu thật:**
  - ô mật khẩu khi giải nén (`AgvnUnpackPassword`);
  - ô của KiriKiri (`Cocos2dxEditBox`) và Godot (`GodotEditText`), chỉ khi game hỏi mật khẩu.
- **Không có ở đây:** ô gõ phím của game Windows (`AgvnWinTyping`) không phải kiểu mật khẩu. Ô ẩn của SDL (Ren'Py,
  mkxp-z, EasyRPG) là `View`, không phải `TextView`. Game Windows mà vẫn đen khi chia sẻ thì do nguyên nhân khác, cần
  nhật ký.
- **Thử máy (Android 15+):** mở một game RPG Maker MV/MZ bằng "Chạy nhẹ" và chia sẻ màn hình lên Discord: người xem
  thấy game, không còn báo "bảo mật". Bấm ⌨: bàn phím vẫn hiện, gõ chữ vào game được, không có gợi ý sửa chữ.

## Snapdragon 8 Elite Gen 6 (Adreno 845, 850): không driver nào chạy, game DirectX không vào (bản 0.1.148)

- **Yêu cầu (22/12/2026):** app chưa hỗ trợ driver và DirectX trên chip này. Chưa có nhật ký từ máy thật.
- **Nguyên nhân (đọc tệp driver và mã):** `turnip26.2.0` chỉ có Adreno 810, 825, 829, 830, 840. Mesa bản chính
  (`f5b314d7`, 21/12/2026) cũng chưa có 845 và 850. `driver-denylist.json` lại ẩn System trên mọi Adreno 8xx, nên
  `DriverSafety.resolveUsable` quay về Turnip, thứ không mở được GPU. DXVK không có Vulkan thì game DirectX không chạy.
- **Sửa:** System chỉ còn bị ẩn khi Turnip của app mở được GPU (`DriverSafety.hides`, hỏi phép thử hai lần vì một lần có
  thể trượt). Luật dựa vào phép thử trên máy, không theo tên chip. Adreno 830, 825, 840 không đổi gì. DXVK là 2.3.1
  khi driver của máy có Vulkan 1.3 trở lên, như mọi máy dùng System.
- **OpenGL:** freedreno đang gói không có 845 và 850 trong danh sách, nên hai GPU này đi qua Zink khi người chơi tự cài
  Turnip (`AgvnOpenGlCheck.NOT_KNOWN`).
- **Chưa chắc:** trên Adreno 830, System không vẽ được 3D. Trên 845 và 850 chưa ai đo.
- **Cách tốt hơn, chưa làm:** Turnip riêng cho hai GPU này. Bản vá có ở The412Banner/Banners-Turnip (GPL-3.0, công thức
  "Banners-AIO", từ Mesa MR 45384 và Droid-Deck/Drivers); 850 đã được họ thử trên Red Magic 12 Pro.
- **Thử máy:** (1) máy Gen 6: mở một game DX11; `thiet-bi.txt` ghi "System ok · turnip26.2.0 lỗi". (2) Vẫn máy đó: cài
  zip Banners-AIO ở màn "Driver GPU Adrenotools", chọn cho game, mở lại. (3) POCO F8 Pro: danh sách driver vẫn không có
  System, game vẫn chạy bằng Turnip.

## Android 17 QPR3: app tắt ngay khi mở (sau bản 0.1.148)

- **Yêu cầu (28/12/2026):** trên Android 17 QPR3 bản thử, các app cùng gốc văng ngay lúc mở (liblinkernsbypass issue 5,
  GameNative PR 2520). App này mang đúng đoạn mã đó. Chưa có báo cáo nào từ người chơi AGVN Player.
- **Nguyên nhân:** `linkernsbypass`, phần của libadrenotools để nạp Turnip, đi tìm hàm mở thư viện nội bộ của Android ngay
  lúc thư viện được nạp, tức là ở mọi lần mở app, dùng Turnip hay không. CPU đời mới chặn cú nhảy lạ vào các trang mã
  của Android (BTI), và đoạn mã gỡ chặn nhầm trang: trang của một biến, không phải trang của hàm. Trước giờ hàm đó nằm
  cùng trang với `dlopen`, vốn đã được gỡ, nên không sao; Android 17 QPR3 để nó ở trang khác, và app nhận SIGILL.
- **Sửa (`app/src/main/cpp/agvn/adrenotools.cmake`):** bản vá công khai: chỉ tìm hàm ở lần dùng đầu tiên, gỡ chặn đúng
  trang. Máy không cho gỡ thì coi như không nạp được driver riêng, không văng. Thư mục `adrenotools` (git submodule) giữ
  nguyên: CMake vá bản chép trong thư mục dựng, và dừng lại nếu mã gốc đã khác.
- **Năm tệp có đoạn mã này:** `libwinlator.so`, `libvulkan_renderer.so`, `libhook_impl.so` trong APK, dựng cùng app; và
  `libadrenotools.so`, `libhook_impl.so` trong `graphics_driver/wrapper.tzst`, thứ mọi game Windows nạp. Dựng lại hai tệp
  sau: `scripts/agvn/adrenotools/build-wrapper-libs.py`.
- **Máy đang dùng:** lần mở game Windows đầu tiên sau khi cập nhật, app bung lại ba gói đồ họa (khoảng 73 MB), vì tên dấu
  trong `XServerDisplayActivity` đã đổi. Dấu giờ chỉ được ghi khi bung đủ: máy hết chỗ giữa chừng thì lần sau bung lại,
  trước đây thì thiếu tệp mãi. Đổi một trong ba gói mà quên đổi tên dấu thì `AgvnWrapperPackageTest` báo.
- **Đã thử trên PC:** `scripts/agvn/adrenotools/test-android17.py` chạy chính mã máy ARM64 của cả năm tệp với một
  `libdl.so` giả. Tệp cũ nhận SIGILL ở `libdl.so+0x1058`, đúng chỗ trong báo cáo công khai; tệp mới nạp được, tìm được
  hàm với cả hai cách xếp trang, và khi máy không cho gỡ chặn thì báo không nạp được.
- **Thử máy:** (1) Pixel dùng Android 17 QPR3: app mở được, vào được một game. (2) POCO F8 Pro cập nhật đè lên bản cũ: ba
  game DirectX và một game OpenGL vẫn chạy, `thiet-bi.txt` vẫn ghi Turnip nạp được. (3) Một máy Mali: game vẫn chạy bằng
  driver của máy.
