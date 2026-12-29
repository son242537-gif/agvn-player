# Bàn giao cho phiên cloud kế tiếp (03/12/2026, sửa lại nhánh và số bản ngày 29/12/2026)

Anh Sơn đổi tài khoản Claude. Phiên mới không có ký ức của phiên này: mọi thứ cần biết nằm ở đây và trong các tài
liệu được dẫn. `CLAUDE.md` vẫn là luật. Tệp `handoff-pc.md` là bàn giao cũ (30/09/2026) cho phiên chạy trên PC, không
phải tệp này.

## Cách làm việc với anh Sơn

- **Từ 10/12/2026 (lời anh Sơn: "up bản mới bên nhánh Thử, đừng up nhánh chính"):** bản mới chuẩn bị xong thì đưa anh
  lệnh có `-BanThu`. Chỉ đưa lệnh cho mọi máy khi anh bảo. Tên nhánh phát hành và số bản đang đăng chỉ ghi ở một chỗ:
  bảng trong mục "Nhánh và phiên bản".

- Anh Sơn là người bảo trì, không phải lập trình viên. Xưng "em", gọi "anh", viết tiếng Việt thường, ngắn, không
  thuật ngữ khi không cần.
- Anh phát hành trên PC Windows (`C:\AGVN\ap`) bằng `tools\agvn\dang-ban-cap-nhat.ps1`. Phiên cloud không ký và không
  phát hành được.
- Anh nói **"up"** nghĩa là chuẩn bị phát hành:
  1. tăng `AGVN_VERSION_CODE` và `AGVN_VERSION_NAME` trong `gradle.properties`;
  2. viết `docs/agvn/release/ghi-chu-phat-hanh-v<bản>.txt` cho người chơi (UTF-8, LF, dòng cuối là
     "Góp ý và báo lỗi: gửi nhật ký qua agvn.io."), và sửa số bản trong bảng ở mục "Nhánh và phiên bản";
  3. chạy đủ kiểm thử Java, Python, Ruby;
  4. commit "chore(release): prepare AGVN Player X (code N)", đẩy lên, rồi đưa anh khối lệnh PowerShell.
- Script phát hành từ chối khi PC còn thiếu commit so với GitHub, khi mã phiên bản không lớn hơn bản đã đăng (tính cả
  bản thử), khi tag đã có, khi còn tệp chưa commit, và khi APK sai khoá, phình quá 15 MB hoặc bị Windows Defender báo.
  Nó chạy mọi bài thử (Java, game web, Python) **trên Windows**: một bài hỏng là dừng. Đăng xong nó tải lại bản đó để
  kiểm. Bản lỗi thì rút bằng `tools\agvn\rut-ban.ps1 -Ban <bản>`: chỉ cứu máy chưa cập nhật (xem
  `cap-nhat-ung-dung.md`).
- Anh đã dặn: "làm chậm mà chắc", và "đừng đợi anh nữa lâu quá". Việc nào không cần anh quyết thì cứ làm tiếp.
- Luật anh nhắc nhiều lần: lỗi của app thì sửa app, không sửa game cho vừa app.

## Nhánh và phiên bản

| Thứ | Ở đâu |
|---|---|
| Nhánh phát hành, chỉ một (PC của anh đang theo nhánh này) | `claude/determined-heisenberg-b3f8co` |
| Bản đã phát hành cho mọi máy | 0.1.147 (mã 161), tag `v0.1.147`, anh đăng ngày 19/12/2026 |
| Bản thử đang trên GitHub | 0.1.148 (mã 162), tag `ban-thu`, anh đăng ngày 22/12/2026 |
| Bản đã chuẩn bị mà anh chưa đăng | không có; bản kế tiếp mang mã từ 163 trở lên, và nhẹ hơn khoảng 50 MB: đăng nó làm bản chính thì cùng lúc phải đổi dung lượng ghi ở hướng dẫn cài và trang tải, xem `cap-nhat-ung-dung.md`, mục "Link tải cho người chơi" |
| Bản phát hành `thanh-phan-1` | có ba tệp: Proton 11.0-3, Proton 10.0-4, Wine Mono 9.3.1. Bản kế tiếp cần thêm hai tệp nhỏ, lệnh ở `thanh-phan-tai-khi-can.md` |
| Bản phát hành `goi-nen-1` (hai gói nền để dựng app) | chưa có; cách làm ở `cap-nhat-ung-dung.md`, mục "Gói nền" |
| Bản phát hành `ho-so-game` (danh sách cấu hình game, C2) | chưa có; anh tạo khi muốn đưa danh sách mới tới người chơi |
| Bản dự phòng để quay về | `agvn/backup-0.1.147` |
| `agvn/main` | nhánh mặc định trên GitHub, dừng ở 11/12/2026 (`1c44db07`); chỉ anh đưa lên, phiên cloud không đẩy thẳng |

- Bản nào đang đăng thì xem thẳng trên GitHub, đừng tin số chép tay:
  `https://github.com/son242537-gif/agvn-player/releases/latest/download/agvn-update.txt` là bản cho mọi máy, thay
  `latest/download` bằng `download/ban-thu` là bản thử.
- Nhánh `claude/cool-dijkstra-ejrgjn`, dùng từ 10/12 tới 18/12, đã nằm trọn trong nhánh phát hành: đừng làm tiếp ở đó.
- **Làm tiếp trên nhánh phát hành ở trên**, kể cả khi phiên mới được tạo với một nhánh `claude/...` khác: lấy nhánh
  đó về bằng tên (`git fetch origin claude/determined-heisenberg-b3f8co`). Nếu buộc phải dùng nhánh khác thì báo anh,
  vì PC của anh phải đổi nhánh theo.
- Mỗi việc lớn làm trên nhánh riêng `agvn/pNN-<tên>` rồi gộp vào nhánh phát hành bằng `--no-ff`. NN là số lớn nhất đã
  dùng cộng một: `git fetch origin`, rồi `git branch -a --list "*agvn/p*"` (29/12/2026: PC của anh đã dùng tới `p145`,
  nhiều nhánh chưa đẩy lên GitHub).
- Lệnh anh chạy để đăng bản cho mọi máy (thêm `-BanThu` ở cuối là đăng bản thử, thêm `-TiLe 20` là báo cho 20% số máy
  trước: mục "Ra bản từng đợt" trong `cap-nhat-ung-dung.md`). Script dừng và nhắc nếu `thanh-phan-1` còn thiếu tệp:

  ```powershell
  cd C:\AGVN\ap
  git pull
  powershell -ExecutionPolicy Bypass -File .\tools\agvn\dang-ban-cap-nhat.ps1
  ```

### Nhánh mặc định trên GitHub (việc của anh Sơn)

Ai mở kho, hay một phiên cloud mới, đều nhận nhánh mặc định. Nó đang là `agvn/main`, cũ hơn bản đang phát hành, nên
phiên mới đọc phải tài liệu cũ. Đổi sang nhánh phát hành, chọn một trong hai cách:

- Trên web: trang kho → Settings → General → mục "Default branch" → nút hai mũi tên → chọn
  `claude/determined-heisenberg-b3f8co` → Update → "I understand, update the default branch".
- Trên PC: `gh repo edit son242537-gif/agvn-player --default-branch claude/determined-heisenberg-b3f8co`.

Muốn giữ `agvn/main` làm nhánh mặc định thì sau mỗi bản đưa nó lên bằng nhánh phát hành. Nó chưa có commit riêng nào,
nên lệnh này chỉ đi tới, không mất gì; GitHub từ chối thì dừng lại, đừng thêm `--force`:
`git push origin origin/claude/determined-heisenberg-b3f8co:agvn/main`.

## Trong bản 0.1.119 (mã 133, cho mọi máy theo lời anh Sơn ngày 03/12/2026) có gì

Mục này và mục 0.1.118 bên dưới viết lúc ra hai bản đó, giữ lại để biết tính năng nào ở nhánh nào, tài liệu nào. Các bản
sau: `docs/agvn/release/ghi-chu-phat-hanh-v<bản>.txt`, tóm tắt theo đợt ở `ROADMAP.md`.

Bốn mục, lúc ra bản chưa mục nào chạy trên máy thật:

| Mục | Nhánh | Tài liệu và các bước thử máy |
|---|---|---|
| RTP của RPG Maker 2000 và 2003 cho game chạy bằng EasyRPG: app mời tải từ trang của hãng trước khi mở game | `agvn/p103-rtp-2000`, sửa sau lượt soát ở `agvn/p106-rtp-2000-soat` | `tai-rtp-rpg-maker.md`, mục RTP 2000/2003 |
| C2: bấm "Kiểm tra cập nhật" thì nhận danh sách cấu hình game mới từ bản phát hành `ho-so-game` | `agvn/p104-profile-list` | `ho-so-game-qua-releases.md` |
| B5: menu của engine KiriKiri bằng tiếng Việt (theo ngôn ngữ chọn trong app) | `agvn/p105-kirikiri-tieng-viet` | `kirikiri.md`, bước thử 10 |
| C1: Proton 10 và Wine Mono không còn trong APK, app tải khi game cần (**bật** từ bản này) | `agvn/p96-thanh-phan-tai-khi-can`, bật ở `agvn/p107-c1-bat-c5-giay-phep` | `thanh-phan-tai-khi-can.md`, mục "Thử máy" |

## Trong bản 0.1.118 (mã 131 bản thử, mã 132 cho mọi máy) có gì

Phiên cloud chưa nhận được kết quả thử máy nào của sáu mục dưới đây. Mục đổi cách chạy mặc định là B4 (game RPG
Maker 2000/2003 **mới thêm** chạy bằng EasyRPG) và B1 (game Ren'Py 6/7 trên "Chạy nhẹ" chạy bằng Ren'Py 7); các mục
khác chỉ chạy khi một lỗi hiện ra hoặc khi người chơi tự chọn.

| Mục | Nhánh | Tài liệu và các bước thử máy |
|---|---|---|
| C4: tải RTP của RPG Maker XP, VX, VX Ace từ trang của hãng | `agvn/p98-rtp` | `tai-rtp-rpg-maker.md` |
| B4: RPG Maker 2000/2003 bằng EasyRPG Player (`libeasyrpg.so`) | `agvn/p99-easyrpg` | `engine-rieng.md`, "Đợt 5" |
| B1: Ren'Py 6/7 bằng Ren'Py 7.8.7 | `agvn/p97-renpy7` | `engine-rieng.md`, "Đợt 2" |
| C1: tải Proton 10 và Wine Mono khi cần, **tắt trong bản 0.1.118**, bật từ 0.1.119 | `agvn/p96-thanh-phan-tai-khi-can` | `thanh-phan-tai-khi-can.md` |
| B3: Ruby đời cũ (1.8.7, 1.9.3) cho game RPG Maker dừng vì lỗi script | `agvn/p100-mkxpz-ruby-cu` | `engine-rieng.md`, "Đợt 6" |
| B7: Proton 11, bản Wine thứ ba, luôn tải khi cần (không nằm trong APK) | `agvn/p101-proton-11` | `proton-11.md` |
| B5: engine KiriKiri riêng, bản đầu, người chơi tự chọn trong "Cách chạy" | `agvn/p102-kirikiri` | `kirikiri.md` |

Kế hoạch chung và trạng thái từng mục A, B, C: [`hoc-tu-app-khac.md`](./hoc-tu-app-khac.md).

## Đang chờ anh Sơn

1. Cho em biết sáu mục C4, B4, B1, B3, B7, B5 của bản 0.1.118 và bốn mục của bản 0.1.119 (mọi máy đã có từ
   03/12/2026) chạy thế nào trên máy. Mới thử trên POCO: B1 với một game (18/12), B4 và Ruby 1.8.7 của B3 với game tự
   dựng (29/12), đều chạy. APK nặng hơn bản 0.1.117 khoảng 28 MB: 13 MB vì hai thư viện của B3, 15 MB vì engine
   KiriKiri của B5; nếu anh muốn nhẹ lại, các thư viện đó chuyển được sang "tải khi cần" (C1). Proton 11 không làm
   APK nặng thêm.
2. Giấy phép RTP (`LICENSES.md`, mục "Gói RTP"): app lấy tệp ra khỏi bộ cài của hãng mà không chạy bộ cài. Em đọc đó
   là giải nén, không phải dịch ngược; anh chưa nói đồng ý hay không.
3. Bộ dọn rác của Ruby và thanh ghi trên Android (`scripts/agvn/mkxp-z/old-ruby/README.md`, mục "Bộ dọn rác"). Đã đo
   lại: Ruby 1.9.3 hở thật ở fiber và ở luồng đang chờ, đã vá; đoạn mã đang chạy thì an toàn. Ruby 3.1 trong
   `libmkxp-z.so` đang phát hành không dính chỗ hở của fiber; chỗ luồng đang chờ thì chưa đo. Lời em viết trước đó
   ("kể cả Ruby 3.1 đang phát hành") nặng hơn sự thật. Có đo và dựng lại bản 3.1 hay không là do anh quyết.
4. B5 và B7: anh đã quyết ngày 02/12/2026 ("thêm proton 11", "Bản Yuri nguyên vẹn"). B7 đã có mã. B5: bản đầu đã
   có mã; trong mã bản Yuri có phần gửi tệp báo lỗi ra máy chủ ngoài và một đường dẫn web, em đã cắt theo luật cứng 3
   và báo anh trong `kirikiri.md`. Anh cho biết: engine nằm trong APK (nặng thêm khoảng 15 MB) hay "tải khi cần".
5. C1: **đã bật** theo lời anh ngày 03/12/2026 (`AGVN_OPTIONAL_PARTS=download` từ bản thử 0.1.119, APK nhẹ đi
   151 MB). Ba tệp có trên `thanh-phan-1` (kiểm cùng ngày). Chờ anh thử theo `thanh-phan-tai-khi-can.md`, mục "Thử
   máy". Anh cho bản này ra thẳng mọi máy; nếu người chơi báo không tải được thành phần thì đổi công tắc về
   `bundled` và ra bản mã cao hơn.
6. Việc cũ hơn còn treo:
   - UploadTool ở `C:\Users\Admin\Desktop\UploadTool`: phiên cloud không với tới PC. Anh nén lại, bỏ khoá và mật khẩu,
     đưa đường dẫn tải.
   - Game mẫu cho B2, B6, B9; game KiriKiri hoặc Wolf lỗi phim hay mất nhạc (thử B7); vài game KiriKiri (thử B5).
   - Nhật ký và `Game.ini` của game Wolf bị lag.
   - Dựng trạm nhận nhật ký theo `tools/agvn/nhat-ky-worker/README.md`.
   - C5 (Live2D): đã đọc giấy phép ngày 03/12/2026, **chưa dùng được** (`LICENSES.md`, mục "Live2D Cubism Core").
     App kiểu AGVN Player là "Expandable Application": phải được Live2D duyệt trước, không lợi nhuận cũng không được
     miễn. Làm tiếp chỉ khi anh nộp đơn cho Live2D và được duyệt.
   - B6 (TRGSSX, tktk_bitmap…): cần một game dùng các DLL đó, để đọc đúng các lời gọi trong script của game. Ngày
     03/12/2026 em tìm mã script công khai trên mạng mà không ra.

## Việc kế tiếp của phiên cloud (theo thứ tự)

1. **Nghe phản hồi của bản đang phát hành** (bảng ở trên), sửa trước. Bản lỗi nặng thì rút rồi quay về bản dự phòng:
   "Quay về bản cũ khi bản mới lỗi" trong `cap-nhat-ung-dung.md`.
2. **B3 đã xong phần mã** (02/12/2026). Còn lại sau khi thử máy: các script nạp trước chưa có cho Ruby cũ (tìm tệp
   sai bảng mã, DLL của game trong `rescue`), và đo chỗ hở của bộ dọn rác trên Ruby 3.1.3 nếu anh muốn
   (`scripts/agvn/mkxp-z/old-ruby/README.md`).
3. **RTP 2000/2003** cho B4: xong phần mã ngày 03/12/2026 (`tai-rtp-rpg-maker.md`), chờ thử máy. Hai bộ cài là NSIS
   kiểu "mỗi tệp một khối", công thức làm bằng `scripts/agvn/rtp/make-nsis-recipe.py`.
4. **B8** (chơi thẳng từ tệp ZIP): chưa bắt đầu. EasyRPG Player tự đọc được game trong ZIP.
5. **B5** (engine KiriKiri từ `YuriSizuku/Kirikiroid2Yuri`, dùng nguyên bản theo lời anh): bản đầu đã có mã, đã gộp
   vào nhánh phát hành từ `agvn/p102-kirikiri` (script dựng `scripts/agvn/kirikiri`, thư viện đã commit,
   `AgvnKrkr2Activity`, chọn trong
   "Cách chạy"). Việc tiếp theo ở `kirikiri.md`, mục "Bản đầu chưa có gì"; làm sau khi nghe kết quả thử máy.
6. **C2** (danh sách cấu hình game qua Releases): xong phần mã ngày 03/12/2026 (`ho-so-game-qua-releases.md`). Danh
   sách mới có 2 game; thêm game vào danh sách thì nhớ tăng `catalogVersion` (công cụ
   `tools/agvn/them-vao-kho-cau-hinh.py` tự tăng).
7. **Các mục còn lại đều chờ anh Sơn** (mục "Đang chờ anh Sơn"): A1, A3, A5 cần kết quả hoặc nhật ký từ máy thật; B2,
   B6, B9 cần game mẫu; B8 chờ B4 chạy được trên máy; C1 chờ kết quả thử máy; C5 chờ Live2D duyệt (nếu anh nộp đơn).

## Môi trường của tài khoản mới

Môi trường "AGVN" của tài khoản cũ không đi theo. Tài khoản mới cần:

- **Script cài đặt:** `scripts/agvn/cloud-setup.sh` (SDK, NDK 29.0.14206865 vào `/opt/android-sdk`), và biến
  `ANDROID_HOME=/opt/android-sdk`.
- **Máy chủ được phép** (ngoài các kho gói mặc định), mỗi cái chỉ cần khi làm việc tương ứng:

  | Máy chủ | Dùng cho |
  |---|---|
  | `dl.google.com` | SDK và NDK của Android |
  | `www.renpy.org` | Ren'Py 8.5.3 và 7.8.7 (bản dựng app tải) |
  | `www.rpgmakerweb.com`, `assets.rpgmakerweb.com` | trang và bộ cài RTP (làm lại công thức, kiểm thử với bộ cài thật) |
  | `cache.ruby-lang.org` | mã nguồn Ruby 1.9.3 và 1.8.7 (B3) |
  | `sourceforge.net` (và máy chủ tải của nó) | mã nguồn p7zip 16.02 (B5) |
  | `pixeldrain.com`, `drive.google.com`, `drive.usercontent.google.com` | tệp anh gửi (nhật ký, game mẫu) |

  Thiếu máy chủ nào thì xin anh thêm qua công cụ của môi trường, kèm lý do.
- **Gói cài thêm bằng apt** khi cần: `innoextract p7zip-full` (công thức RTP), `qemu-user-static automake` (B3),
  `ninja-build cmake pkgconf patch bison ruby` (dựng engine).
- **Thư mục dựng không còn:** `build/agvn-easyrpg`, `build/agvn-mkxp-z`, `build/agvn-old-ruby` và mọi tệp tạm. Hai
  thư viện engine đã commit sẵn, nên chỉ dựng lại khi đổi phiên bản hoặc bản vá (`build-easyrpg.sh` khoảng 15 phút,
  `build-mkxp-z.sh` khoảng 40 phút, `build-old-ruby.sh` khoảng 4 phút mỗi bản). Đĩa của phiên chỉ có khoảng 10 GB
  trống.
- **Tệp của MTool, GVNVH, GameHub** mà anh từng gửi qua Pixeldrain đã mất theo phiên cũ. Cần xem lại thì xin anh
  đường dẫn. Chỉ xem cách họ làm; không chép mã, script hay tệp chạy của họ (`LICENSES.md`).

## Kiểm thử

```bash
export ANDROID_HOME=/opt/android-sdk
./gradlew testReleaseUnitTest --no-daemon          # hơn 1.100 bài, khoảng 20 bài tự bỏ qua; lần đầu mất khoảng 10 phút
python3 tools/agvn/chay-thu-nhe.py                  # mọi bài của game web, Ren'Py, bộ công cụ, bản dịch; hơn một phút
for t in scripts/agvn/mkxp-z/test-agvn-*.rb; do ruby $t; done
```

- GitHub tự chạy hai lệnh đầu mỗi lần đẩy mã lên nhánh `agvn/**` hoặc `claude/**` (`.github/workflows/tests.yml`).
  Xem ở tab Actions của kho: dấu đỏ là có bài hỏng. Nó không dựng APK và không giữ khoá nào.
- `mergeReleaseNativeLibs` không chạy được trên máy cloud (thiếu phần CMake). Để kiểm đóng gói, dùng
  `:app:mergeReleaseAssets` và `:app:mergeReleaseJniLibFolders`.
- Kiểm thử với bộ cài RTP thật chỉ chạy khi đặt `AGVN_RTP_DOWNLOADS` (xem `tai-rtp-rpg-maker.md`).
- `node tools/agvn/tests/html_browser.js` chạy lại các lỗi đã biết của "Chạy nhẹ" trong Chrome hoặc Edge có sẵn trên máy,
  ẩn, khoảng 20 giây. Máy không có trình duyệt thì nó báo bỏ qua.

## Những điều đã vấp, đừng vấp lại

- **Lời mời trước khi mở game phải dựa trên dấu hiệu thật.** Bản đầu của lời mời RTP 2000/2003 hỏi cả game đang
  chạy tốt, và hỏi lại mãi vì EasyRPG ghi `Cannot find: Font/Font` ở mọi lần chạy. Một lượt soát mã độc lập (một
  agent khác đọc diff, không được cho biết kết luận của mình) tìm ra trước khi phát hành. Việc lớn chưa thử máy thì
  nên cho soát như vậy trước khi "up".
- **Windows:** kiểm thử chạy trên PC của anh. Bài nào sửa tệp registry hoặc đổi tên đè lên tệp đang có phải bọc
  `Assume.assumeTrue("rename-over needs a POSIX file system", File.separatorChar == '/')`. Bản 0.1.116 từng hỏng bước
  dựng vì thiếu dòng này.
- **`tools/agvn/dang-ban-cap-nhat.ps1`** là UTF-8 có BOM và CRLF: sửa bằng cách ghi byte, không dùng công cụ sửa văn
  bản.
- **Tệp mới:** không quá 200 dòng, dòng không quá 120 ký tự (đếm ký tự, không đếm byte), đầu tệp Java là
  `/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */`.
- **Commit:** dạng conventional, không nhắc tới AI hay tên mô hình ở bất cứ đâu trong kho. Cuối thông điệp commit dùng
  hai dòng ghi công mà **phiên mới** được cấp, không chép của phiên cũ.
- **Không mở PR** khi anh chưa bảo. Không đổi tên tệp `AGVN-Player.apk`. Không tạo khoá ký.
- **Bản chưa chạy trên máy thật** đi bản thử trước, không đi thẳng bản cho mọi máy.
- **Game đang chạy tốt không bị đổi gì:** runner hay cách sửa mới chỉ áp cho game mới thêm, hoặc được mời khi lỗi của
  nó hiện ra. `AgvnLightRecheck` cố ý không chuyển game 2000/2003 cũ sang EasyRPG.
- **Tệp tải về** không bao giờ được chạy trên máy dựng. Đặt mỗi tệp trong thư mục riêng, đọc bằng `python3 -I`.
- **Đã bị từ chối, đừng thử lại:** dò MediaFire và Buzzheavier bằng mã tệp bịa và tiêu đề giả trình duyệt; tải
  PowerShell.
- **App không tải game** (quyết định 02/12/2026): tính năng tải từ Pixeldrain đã gỡ ở 0.1.117. Trình duyệt tải, app
  mời giải nén tệp nén mới trong Download.
- **`archive.ubuntu.com` trả 403** cho tên client mặc định của Python: script tải nguồn phải gửi `User-Agent` thường.
- **Meson dựng chéo** thêm sysroot của NDK vào đường dẫn pkg-config, và nhớ đệm kết quả cũ: xem cách xử lý trong
  `scripts/agvn/mkxp-z/old-ruby/README.md`.

## 15/12/2026: 0.1.143 (mã 157) cho mọi máy

- Anh Sơn: "em cập nhật luôn bản thật tất cả nhánh bản thử đi". 0.1.143 gom mọi thứ của các bản thử 0.1.136-0.1.142
  (kênh chính đang ở 0.1.135): quay video, `libagvnfastdir.so` làm lại, zlib cho game web, `AgvnSilentStart`, hồ sơ
  rỗng, Proton 10 cho phim Electra.
- **Chưa máy nào chạy:** quay video (0.1.141-0.1.142 chưa từng được đăng cả ở kênh thử), thư viện tra tệp mới trên
  máy OPPO/OnePlus từng kẹt, zlib trên game thật.
- Luật 10/12 vẫn giữ: bản mới lên kênh thử trước, lên mọi máy khi anh Sơn nói.

## 18/12/2026: 0.1.146 (mã 160) cho mọi máy

- Anh Sơn chọn "Lên thẳng bản chính". Kênh chính đang ở 0.1.143; 0.1.146 gom 0.1.144 (DNS, tên tệp có %, Web Audio
  cũ), 0.1.145 (shader bản đồ MV/MZ, sửa từ mã GameNative) và các sửa Ren'Py 7 của 0.1.146.
- **Chưa máy nào chạy:** phần shader bản đồ MV/MZ (đụng tới cách vẽ bản đồ của mọi game MV/MZ "Chạy nhẹ"), save riêng
  của Ren'Py 7, lớp `Formatter`. Em đã nói rõ điều này với anh Sơn trước khi anh chọn.
- "Nhập save" / "Xuất save" lúc đó chưa biết thư mục lưu của Ren'Py 7 "Chạy nhẹ"; đã sửa 29/12/2026 (`AgvnRenpySaves`).
