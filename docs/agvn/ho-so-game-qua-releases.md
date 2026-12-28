# Danh sách cấu hình game cập nhật qua GitHub Releases (C2)

Mục C2 của [`hoc-tu-app-khac.md`](./hoc-tu-app-khac.md), anh Sơn đồng ý ngày 01/12/2026 (`CLAUDE.md`, luật cứng 3:
"the game profile list, only from this repository's GitHub Releases"). Mã xong 03/12/2026, **chưa thử máy**.

## Vì sao

App có sẵn một danh sách "Cấu hình AGVN" (`app/src/main/assets/agvn/game-profiles.json`): game nào khớp thì khi thêm
vào thư viện được đặt sẵn độ phân giải, FPS, bộ nhớ… đã thử trên máy thật. Trước đây muốn thêm một game vào danh sách
phải ra bản app mới (718 MB). Giờ anh đưa riêng tệp danh sách (vài KB) lên Releases, máy nào bấm "Kiểm tra cập nhật"
là nhận.

Danh sách hiện có 2 game, nên lợi ích hôm nay còn nhỏ. Nó lớn dần theo số game anh thêm.

## App làm gì

- **Chỉ khi người chơi bấm "Kiểm tra cập nhật"** (Cài đặt → Cập nhật ứng dụng). Lần kiểm tra tự động mỗi ngày và
  lần kiểm tra chạy nền **không** đọc danh sách: chúng chỉ đọc `agvn-update.txt` như trước. Luật của mình: "không
  gì tự tải về"; danh sách thuộc nhóm "người chơi bấm mới tải". Nếu anh muốn lần kiểm tra mỗi ngày cũng lấy danh
  sách thì nói em, đổi một dòng, và em ghi thêm vào luật.
- App đọc đúng một tệp:
  `https://github.com/son242537-gif/agvn-player/releases/download/ho-so-game/game-profiles.json`.
  Không gửi đi thông tin gì của máy (cùng cách hỏi của phần cập nhật app).
- App chỉ giữ tệp đó khi:
  1. nó là một danh sách đúng định dạng của app (cùng bộ kiểm với danh sách trong APK), có ít nhất một game dùng được;
  2. số `catalogVersion` của nó **lớn hơn** số của danh sách máy đang có.

  Tệp hỏng, tải dở, cũ hơn hoặc bằng: bỏ, máy dùng tiếp danh sách đang có. Không có hộp báo lỗi nào.
- Mục nào sai thì chỉ bỏ mục đó: một game ghi sai (thiếu `profile`, `match` chỉ có `Game.exe`) bị bỏ qua, các game khác
  vẫn dùng được; một giá trị sai trong cấu hình (FPS 300, tên bộ phím viết sai) bị bỏ, phần còn lại vẫn áp. Tệp
  `agvn-profile.json` trong thư mục game cũng vậy, và hộp xem trước lúc thêm game ghi mục nào bị bỏ.
- Nhận được danh sách mới thì hộp kết quả có thêm một dòng: "Đã nhận danh sách Cấu hình AGVN mới (N game). Game thêm
  từ bây giờ sẽ dùng danh sách này."
- **Game đã có trong thư viện:** khi máy có danh sách mới (vừa bấm kiểm tra, hoặc app vừa lên bản có danh sách mới) mà cấu
  hình của game trong đó khác cấu hình game đang dùng, app hỏi **một câu cho tất cả**: "Cập nhật" hay "Giữ như cũ".
  - "Cập nhật" chỉ đổi những gì cấu hình cũ đã đặt mà người chơi chưa đụng tới (phím, độ phân giải, FPS, bộ nhớ, cài đặt,
    cách chạy); biến, tham số và ngôn ngữ theo cấu hình mới ở lần mở game kế tiếp. Người chơi đã chọn một nấc "Đồ họa"
    thì độ phân giải, FPS và bộ nhớ đứng yên. File chạy (`exe`) của game không đổi.
  - Trả về được: ngay trong hộp báo xong, hoặc sau này trong "Tự sửa lỗi" ("Dùng lại cấu hình trước lần cập nhật"). Nút
    này đứng đầu cho tới khi game đã chạy tốt với cấu hình mới, rồi đứng sau các cách sửa khác.
  - "Giữ như cũ" được nhớ cho đúng cấu hình đó, không hỏi lại. Game có `agvn-profile.json` riêng thì không hỏi.
- App cập nhật lên bản có danh sách mới bằng hoặc hơn: tệp đã tải bị xoá, app dùng danh sách trong APK.
- Một cấu hình trong danh sách chỉ làm được những gì tệp `agvn-profile.json` nằm trong thư mục game làm được.

Không kiểm SHA-256 ở đây: app không biết trước mã của một danh sách chưa viết ra. Tệp đi qua HTTPS từ đúng kho
GitHub của mình, và bị kiểm định dạng trước khi dùng.

## Việc anh Sơn làm khi muốn đưa danh sách mới tới người chơi

Danh sách nằm trong mã nguồn. Thêm game vào danh sách vẫn như cũ (nhờ phiên cloud, hoặc
`tools/agvn/them-vao-kho-cau-hinh.py`, công cụ này tự tăng `catalogVersion`). Sau khi phần sửa đã về máy anh:

```powershell
cd C:\AGVN\ap
git pull
```

**Lần đầu** (tạo nơi chứa, một lần duy nhất):

```powershell
gh release create ho-so-game `
  app\src\main\assets\agvn\game-profiles.json `
  --repo son242537-gif/agvn-player --prerelease `
  --title "AGVN Player: danh sách cấu hình game" `
  --notes "App đọc tệp này khi người chơi bấm Kiểm tra cập nhật. Không cài bằng tay."
```

**Những lần sau** (thay tệp cũ):

```powershell
gh release upload ho-so-game app\src\main\assets\agvn\game-profiles.json `
  --repo son242537-gif/agvn-player --clobber
```

- `--prerelease` để đường dẫn "bản mới nhất" của app không bao giờ trỏ vào đây (giống `ban-thu` và `thanh-phan-1`).
- Đừng đổi tên tệp `game-profiles.json` và đừng đổi tên tag `ho-so-game`.
- Chỉ đưa lên danh sách mà mọi cấu hình trong đó anh đã thử trên máy thật: nó tới mọi máy bấm kiểm tra, không qua
  "bản thử".
- Sửa tay tệp danh sách thì phải tự tăng `catalogVersion` thêm một, nếu không máy coi như chưa có gì mới.
- Lỡ đưa lên một danh sách sai: sửa lại, tăng `catalogVersion`, đưa lên lần nữa. Xoá tệp khỏi Releases không thu hồi
  được danh sách đã về máy (máy giữ tới khi có danh sách số lớn hơn, trong Releases hoặc trong bản app mới).

### Cấu hình cần tính năng của bản app mới

Một cấu hình dùng thứ chỉ bản app mới có (ví dụ một bản Wine mới) thì ghi thêm `"minApp": <mã bản>` vào mục đó. Bản
app cũ hơn bỏ qua mục ấy và xét tiếp các mục sau, nên có thể để một mục cho app mới đứng trước, một mục cho app cũ
đứng sau:

```json
{"id": "game-x-moi", "minApp": 140, "match": ["GameX.exe", "data/x.pak"], "profile": {"...": "..."}},
{"id": "game-x", "match": ["GameX.exe", "data/x.pak"], "profile": {"...": "..."}}
```

## Thử máy

Cần bản app có C2 (từ 0.1.119) và một game khớp với mục mới trong danh sách.

1. Chưa đưa gì lên Releases: bấm "Kiểm tra cập nhật" → kết quả như trước, không có dòng nào về danh sách.
2. Đưa lên danh sách có `catalogVersion` cao hơn và thêm một game. Bấm "Kiểm tra cập nhật" → có dòng "Đã nhận danh sách
   Cấu hình AGVN mới (N game)".
3. Thêm game đó vào thư viện → có nhãn "Cấu hình AGVN", cài đặt đúng như trong danh sách.
4. Bấm "Kiểm tra cập nhật" lần nữa → không còn dòng về danh sách (máy đã có bản đó).
5. Game đã thêm từ trước mà danh sách mới đổi cấu hình: app hỏi một câu. Trước đó chỉnh tay FPS của game. "Cập nhật" →
   độ phân giải, phím theo danh sách, FPS vẫn là số đã chỉnh. "Trả về như cũ" → như trước. "Giữ như cũ" → mở lại app
   không hỏi nữa. Game không có trong danh sách: không hỏi, không đổi.
6. Tắt mạng, bấm "Kiểm tra cập nhật" → báo không có mạng như trước; thêm game vẫn dùng danh sách đã nhận.
7. Đóng hẳn app, mở lại, thêm game ở bước 3 lần nữa (xoá khỏi thư viện trước) → vẫn nhận cấu hình mới.
8. Khi vừa có bản app mới vừa có danh sách mới: hộp mời cập nhật hiện như thường, dòng về danh sách hiện thoáng ở
   cuối màn hình.

## Mã

- `AgvnProfileList`: địa chỉ, `accept` (danh sách nào được giữ), `stored`, `refresh`, `store`.
- `AgvnProfileCatalog`: `catalogVersion`, `minApp`, `get` chọn danh sách mới hơn, `newer`, `forApp`; `AgvnProfileMend`: bỏ
  riêng mục sai.
- `AgvnProfileUpdate`: hỏi về game đã có trong thư viện; `AgvnProfileSwitch`: đổi cấu hình và trả về;
  `AgvnReimport.given`: cấu hình cũ đã đặt những gì.
- `AgvnUpdateDialogs.check`: chỉ nhánh người chơi bấm (`manual`) mới gọi `AgvnProfileList.refresh`.
- `AgvnUpdater.getBytes`: đọc một tệp nhỏ, quá cỡ thì từ chối.
- Bài thử: `AgvnProfileListTest`, `AgvnProfileMendTest`, `AgvnProfileUpdateTest`, `AgvnReimportTest`;
  `tools/agvn/tests/test_toolkit.py` (`CatalogTest`).
