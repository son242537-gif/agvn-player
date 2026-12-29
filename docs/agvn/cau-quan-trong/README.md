# 100 câu quan trọng, nhờ người bản xứ đọc

Lập ngày 29/12/2026. Năm thứ tiếng ngoài tiếng Việt trong app đều do máy dịch, chưa người bản xứ nào đọc lại. Đây là 100 câu
mà dịch sai thì khách mất game hoặc mất save: xóa, khôi phục, nhập và xuất save, chuyển chỗ chạy, chơi chưa lưu, cập nhật.

| Tệp | Tiếng | Người đọc | Ngày gửi | Đã sửa trong app |
|---|---|---|---|---|
| `en.csv` | Anh | | | |
| `th.csv` | Thái | | | |
| `in.csv` | Indonesia | | | |
| `tl.csv` | Philippines | | | |
| `zh-rCN.csv` | Trung giản thể | | | |

**Việc của anh, mỗi nước một người, khoảng một giờ:**

1. Chạy `python .\tools\agvn\cau-quan-trong.py` để năm tệp có đúng câu của app lúc này. Đừng chạy lại khi người đọc đã viết
   vào tệp trong thư mục này: script ghi đè lên nó.
2. Gửi tệp của nước đó (mở bằng Excel hoặc Google Sheets) kèm lời nhắn dưới đây.
3. Nhận lại thì đưa tệp cho Claude: sửa câu vào `app/src/main/res/values-<tiếng>`, chạy `check_translations.py`, ghi vào bảng
   trên những câu đã sửa.

> Hi! These are 100 sentences of AGVN Player, an app that plays PC games on Android. They tell a player that something will be
> deleted or replaced, so they must not be misunderstood. Please read column 4 as a player who is not good with computers.
> If it is clear and says the same as column 3, leave column 5 empty. If not, write a better sentence in column 5. Marks like
> %1$s are replaced by a name or a number: please keep them. "Save" means a saved game. Thank you!
