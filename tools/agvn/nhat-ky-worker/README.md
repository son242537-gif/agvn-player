# Trạm nhận nhật ký `nhat-ky.agvn.io`

Người chơi bấm "Gửi cho AGVN" trong app. App gửi tệp nhật ký (.zip) tới trạm này, trạm chuyển vào một kênh Discord của
anh Sơn. Quyết định ngày 01/12/2026.

- **Vì sao không gửi thẳng tới Discord:** địa chỉ webhook mà nằm trong APK thì ai cũng lấy ra được, rồi spam kênh hoặc
  xoá luôn webhook. Ở đây webhook là một bí mật của trạm, không nằm trong app và không nằm trong repo.
- **Trạm không lưu gì.** Nó chỉ kiểm rồi chuyển tiếp: tệp phải là .zip, tối đa 9 MB, mỗi giờ 30 lần từ một địa chỉ mạng
  và 200 lần từ mọi nơi cộng lại. Hai số này là `PER_HOUR` và `ALL_PER_HOUR` ở đầu `worker.mjs`. Trạm đếm trong bộ đệm
  của Cloudflare, mà mỗi trung tâm dữ liệu có bộ đệm riêng, nên trần chung là con số gần đúng.
- **Máy người chơi chỉ nói chuyện với `agvn.io`.** Discord có bị nhà mạng chặn thì người chơi vẫn gửi được.

## Dựng trạm (làm một lần, khoảng 10 phút)

Tên các mục trong trang Cloudflare và Discord có thể hơi khác theo thời gian.

1. **Discord:** tạo một kênh riêng cho nhật ký, chỉ người hỗ trợ xem được (trong tin có tên máy, tên game và cách liên lạc
   khách tự ghi). Vào Cài đặt kênh → Tích hợp (Integrations) → Webhook → Tạo webhook → "Sao chép URL webhook". Giữ kín
   URL này.
2. **Cloudflare:** Workers & Pages → Create → Worker. Đặt tên `agvn-nhat-ky`, bấm Deploy.
3. Bấm "Edit code", xoá hết mã mẫu, dán toàn bộ nội dung tệp `worker.mjs` cạnh tệp này, bấm Deploy.
4. Trong Worker đó: Settings → Variables and Secrets → Add. Chọn kiểu **Secret**, tên `DISCORD_WEBHOOK`, giá trị là URL
   webhook ở bước 1. Bấm Deploy.
5. Settings → Domains & Routes → Add → Custom domain: `nhat-ky.agvn.io`.

## Thử trạm

1. Mở `https://nhat-ky.agvn.io/` bằng trình duyệt. Phải hiện dòng "AGVN Player: trạm nhận nhật ký...".
2. Gửi thử một tệp nhật ký từ PC (PowerShell), thay đường dẫn tệp:

```powershell
curl.exe -X POST --data-binary "@C:\Users\<tên>\Downloads\AGVN-nhat-ky-thu.zip" -H "Content-Type: application/zip" -H "X-AGVN-Game: Thu%20tram" https://nhat-ky.agvn.io/
```

   Phải trả về `ok` và mã nhật ký (ví dụ `ok K7M2QX`), và kênh Discord có một tin kèm tệp, trong tin có đúng mã đó. Trả
   về lỗi thì dòng chữ nói lý do.
3. Thử thêm một tệp .zip lớn (5 đến 9 MB), vì gói miễn phí của Cloudflare giới hạn thời gian xử lý mỗi lần gửi. Tệp lớn
   mà không tới kênh thì báo lại để sửa mã trạm.
4. Thử trong app theo mục "Thử máy" của [`docs/agvn/gui-nhat-ky.md`](../../../docs/agvn/gui-nhat-ky.md).

**Dựng trạm trước, ra bản app có nút "Gửi cho AGVN" sau.**

## Khi cần

- **Đổi kênh nhận, hoặc webhook bị lộ:** tạo webhook mới trong Discord, xoá webhook cũ, rồi sửa giá trị
  `DISCORD_WEBHOOK` ở bước 4. Không phải ra bản app mới.
- **Khách xin xóa nhật ký đã gửi** (hộp gửi của app chỉ khách nhắn mã nhật ký cho AGVN): tìm mã đó trong kênh rồi xóa tin.
  Tệp và bản tóm tắt nằm trong tin; trạm không giữ bản nào. Người hỗ trợ đã tải tệp về máy thì xóa cả bản đó.
- **Tạm ngừng nhận:** xoá tên miền ở bước 5. App báo "chưa gửi được" và người chơi vẫn còn tệp để bấm "Chia sẻ".
- **Sửa mã trạm:** sửa `worker.mjs` trong repo, chạy `node tools/agvn/tests/nhat_ky_worker_sim.mjs`, rồi dán lại như
  bước 3.

## App gửi gì

`POST /`, thân là tệp .zip. Năm đầu mục, mã hoá kiểu phần trăm (UTF-8): `X-AGVN-Game` (tên game), `X-AGVN-App` (phiên
bản app), `X-AGVN-Device` (tên máy, Android), `X-AGVN-Note` (game bị gì theo người chơi chọn, rồi ghi chú họ tự gõ, có
thể trống), `X-AGVN-Summary` (vài dòng tóm tắt lấy từ gói, xuống dòng là `%0A`; app cũ, từ trước khi có mã, không gửi). Tin
trong Discord tối đa 2000 ký tự: bản tóm tắt dài quá thì bớt dòng cuối.

Trả 200 `ok <mã nhật ký>`, hoặc mã lỗi kèm một dòng lý do. Mã gồm 6 chữ và số, bỏ những chữ dễ đọc nhầm (0 O, 1 I L) và
nguyên âm. Trạm ghi mã vào tin rồi quên, không lưu ở đâu: tra mã bằng ô tìm kiếm của kênh Discord.
