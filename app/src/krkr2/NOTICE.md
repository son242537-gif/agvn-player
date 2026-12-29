# Mã Java của engine KiriKiri (không phải mã của AGVN)

Thư viện `libkrkr2yuri.so` gọi các lớp Java theo tên, nên chúng phải giữ nguyên tên gói. Chúng nằm riêng ở đây, tách
khỏi mã AGVN (`app/src/main/java/com/winlator/cmod/agvn`). Cách chạy và trạng thái: `docs/agvn/kirikiri.md`.

| Thư mục | Nguồn | Giấy phép |
|---|---|---|
| `java/org/cocos2dx/lib` | cocos2d-x 3.17.2, commit `1528ea01`, `cocos/platform/android/java/src` | MIT |
| `java/org/tvp/kirikiri2` | YuriSizuku/Kirikiroid2Yuri, commit `6e61ce3b`, `project/android/app/java` | giấy phép Kirikiri Z (kiểu BSD); `MediaStoreHack` có ghi chú riêng ở đầu tệp |

## Không lấy

`Cocos2dxDownloader`, `Cocos2dxHttpURLConnection`, `Cocos2dxWebView`, `Cocos2dxWebViewHelper`, `Cocos2dxVideoHelper`,
`Cocos2dxVideoView`, `Cocos2dxEditBoxHelper`, `Cocos2dxLocalStorage`, `Cocos2dxLuaJavaBridge`,
`Cocos2dxJavascriptJavaBridge`, và mọi tệp `.jar` của mô-đun gốc (thư viện HTTP, SDK của OPPO, tệp mở rộng của Google
Play). Thiếu các lớp này thì phần tải tệp còn sót trong thư viện không thể chạy: app không tự tải hay gửi gì (luật
cứng 3). Bài thử `AgvnKrkr2WiringTest` kiểm điều đó.

## AGVN đã sửa (mỗi chỗ có ghi chú `AGVN:` ngay trong tệp)

- `Cocos2dxHelper`: bỏ kết nối tới dịch vụ game của Samsung (`com.enhance.gameservice`), bỏ tệp mở rộng OBB,
  `openURL` không mở gì.
- `Cocos2dxDataManager`: không báo gì cho dịch vụ của hãng máy (bản gốc gọi SDK của OPPO).
- `Cocos2dxActivity`: bỏ các bộ phụ video, web và ô nhập riêng; bỏ đoạn "không phải activity gốc thì tự đóng", vì game
  luôn được mở từ thư viện của AGVN Player.
- `Cocos2dxGLSurfaceView`, `Cocos2dxEditBox`, `Cocos2dxMusic`, `Cocos2dxSound`: các dòng dùng những thứ đã bỏ ở trên.
- `KR2Activity`: thêm `getStartupPath()` (engine hỏi tệp khởi động của game) và `onEngineExit()` (app biết game tự
  thoát); bỏ `getDeviceId()`, phần xin quyền `READ_PHONE_STATE`, hướng dẫn thẻ SD và phần xin quyền lưu trữ lúc mở
  (AGVN Player đã xin quyền từ trước), và thư mục ghi crash. `getLocaleName()` trả `sLocaleName` khi app đã đặt:
  menu của engine theo ngôn ngữ người chơi chọn trong AGVN Player (03/12/2026). `onEngineMessage()` và
  `answerMessage()`: app thay hộp báo lỗi làm game dừng; `scrollWheel()`: con lăn cho thanh công cụ (29/12/2026).
- `Cocos2dxRenderer`: `sFrameDrawn` báo mỗi khung hình đã vẽ, để app đếm FPS (29/12/2026).

Cập nhật từ nguồn: lấy lại tệp gốc ở đúng commit, rồi áp lại các chỗ có ghi chú `AGVN:`.
