# Tải RTP của RPG Maker từ trang của hãng (C4)

Làm ngày 02/12/2026 ([`hoc-tu-app-khac.md`](./hoc-tu-app-khac.md), mục C4), trên nhánh `agvn/p98-rtp`. Chưa thử trên
máy thật.

## Vì sao

Game RPG Maker XP, VX và VX Ace thường không kèm hình và nhạc mặc định, mà dùng chung một gói gọi là RTP. Trên PC
người chơi cài RTP một lần. Trên điện thoại, đến giờ app chỉ báo "chép thư mục RTP từ máy tính vào
`AGVN-Player/RTP/<tên>`", và phần lớn người chơi không có máy tính để chép.

Hãng cho tải RTP miễn phí để chơi game, nhưng cấm người khác phát lại. Vì vậy app không gói RTP, mà tải thẳng từ
trang của hãng khi người chơi đồng ý.

## Người chơi thấy gì

1. Game "Chạy nhẹ" dừng vì thiếu file, và máy chưa có RTP mà game ghi trong `Game.ini`. Hộp báo lỗi có nút
   **"Tải RTP (23 MB)"** (dung lượng theo từng gói), cạnh "Chạy bằng Windows" và "Đóng".
2. Bấm: app hiện **giấy phép của hãng** (nguyên văn tiếng Anh, lấy từ trang của hãng), phía trên có vài dòng giải thích
   bằng ngôn ngữ của app. Máy đang dùng dữ liệu di động thì có thêm một dòng báo. Nút "Đồng ý và tải" và "Hủy".
3. "Đồng ý và tải": hộp tiến độ "Đã tải … / …", rồi "Đang cài … / …". Có nút "Hủy".
4. Xong: "Đã cài RTP … Hãy mở lại game." Bấm OK thì màn game đóng. Mở lại: game có RTP.

- Chưa bấm "Đồng ý và tải" thì app không tải gì.
- "Hủy", hoặc tải hỏng: quay lại hộp báo lỗi cũ. Phần đã tải được giữ, lần sau tải tiếp.
- Cài một lần dùng cho mọi game cần gói đó. Game đã có RTP thì không bao giờ thấy nút này.

## Ba gói app biết

| Game | Tên RTP trong `Game.ini` | Tệp của hãng | Tải | Sau khi cài |
|---|---|---|---|---|
| RPG Maker XP | `Standard` | `xp_rtp104e.exe` | 23 MB | 21 MB, 881 tệp |
| RPG Maker VX | `RPGVX` | `vx_rtp102e.zip` | 37 MB | 41 MB, 440 tệp |
| RPG Maker VX Ace | `RPGVXAce` | `RPGVXAce_RTP.zip` | 195 MB | 203 MB, 779 tệp |

- Địa chỉ: `https://assets.rpgmakerweb.com/<tệp>`, là đường tải trên trang chính thức
  `https://www.rpgmakerweb.com/run-time-package`. App không tải RTP từ nơi nào khác (`AgvnRtpRecipe.HOST`).
- Game ghi tên RTP khác (bản tiếng Nhật, RTP của bên thứ ba) thì không có nút tải, app báo cách chép như cũ.
- RPG Maker 2000 và 2003: làm ngày 03/12/2026, xem mục "RPG Maker 2000 và 2003" dưới đây.
- Game đang "Chạy bằng Windows": từ 29/12/2026 (`AgvnWineRtp`, chưa thử máy), trước khi Wine mở, app ghi đường dẫn của RTP
  máy đang có (trong `AGVN-Player/RTP`) vào registry của Wine, đúng chỗ bộ cài của hãng ghi
  (`HKLM\Software\[Wow6432Node\]Enterbrain\RGSS[2|3]\RTP`), nên game XP, VX, VX Ace tìm ra. Đường dẫn do bộ cài hay người
  chơi ghi mà thư mục còn đó thì giữ nguyên. Máy chưa có RTP thì hộp báo thiếu của game được nhận ra (`rtp-missing` trong
  `game-problems.json`): bảng "Tự sửa lỗi" có nút "Tải RTP (…)" như trên, tải xong game tự mở lại.

## Cách làm

Tệp của hãng là bộ cài cho Windows (Inno Setup). App **không chạy bộ cài**, chỉ đọc nó như một tệp nén:

- Bộ cài giữ mọi tệp trong một luồng nén LZMA. Với mỗi bộ cài, app có sẵn một "công thức"
  (`assets/agvn/rtp/xp.txt`, `vx.txt`, `ace.txt`): luồng nằm ở đâu, và từng tệp hình, nhạc, phông nằm ở đoạn nào của
  luồng, kèm CRC-32.
- App chỉ dùng công thức cho đúng tệp đó: tải xong app so dung lượng và SHA-256 với số trong công thức. Sai thì xóa và
  báo, không giải nén.
- Khi giải nén, từng tệp được so CRC-32. Tệp ra thư mục tạm `AGVN-Player/RTP/<tên>.part` trước, đủ hết mới đổi tên,
  nên RTP dở dang không bao giờ bị coi là RTP đủ.
- Thư viện Windows của trình chơi RPG Maker nằm trong bộ cài (`RGSS*.dll`) app không lấy ra: mkxp-z không cần.
- Thư mục `AGVN-Player/RTP/<tên>` đã có sẵn tệp của người chơi: app chỉ thêm tệp còn thiếu, không ghi đè.
- Xong thì xóa bộ cài đã tải (nằm trong `files/agvn-rtp` của app). Trước khi tải, app kiểm máy còn đủ chỗ cho cả bộ
  cài lẫn RTP sau khi cài, cộng 64 MB dư.
- Việc tải chạy khi hộp tiến độ đang mở. Người chơi rời app giữa chừng thì Android có thể dừng nó; phần đã tải vẫn
  còn, lần sau tải tiếp.
- App chỉ gửi tên "AGVN-Player" khi tải, không gửi gì về máy. Đứt mạng thì tự thử lại 5 lần và tải tiếp từ chỗ dở.

Nếu hãng đổi tệp trên trang: SHA-256 không còn khớp, app báo "Tệp tải về không phải bản RTP mà app biết" và không cài.
Khi đó làm lại công thức (mục dưới) và ra bản app mới.

## RPG Maker 2000 và 2003 (03/12/2026)

Làm trên nhánh `agvn/p103-rtp-2000`. Chưa thử trên máy thật. Từ bản 0.1.118, game 2000/2003 mới thêm chạy bằng EasyRPG
Player, và trước đây RTP của chúng phải chép tay vào `AGVN-Player/RTP/2000` hoặc `2003`.

| Game | Tệp của hãng | Tải | Sau khi cài |
|---|---|---|---|
| RPG Maker 2000 | `rpg2000_rtp_installer.exe` | 10,6 MB | 13,7 MB, 465 tệp, vào `AGVN-Player/RTP/2000` |
| RPG Maker 2003 | `rpg2003_rtp_installer.zip` | 13,3 MB | 18,0 MB, 675 tệp, vào `AGVN-Player/RTP/2003` |

**Khi nào app mời.** EasyRPG Player vẫn chạy game thiếu RTP, chỉ là mất hình hoặc mất nhạc, nên không có hộp lỗi để
gắn nút. App mời ngay trước khi mở game từ thư viện, khi cả bốn điều sau đúng (`AgvnEasyRpgRtp`):

1. game đang chạy bằng EasyRPG Player;
2. game **tự nói nó cần RTP**: `RPG_RT.ini` không có `FullPackageFlag=1`. Đây cũng là cách `RPG_RT.exe` trên Windows
   quyết định có đòi RTP hay không. Game không có `RPG_RT.ini` thì không mời;
3. máy chưa có RTP đó. RTP nào (2000 hay 2003) thì đọc từ cơ sở dữ liệu của game (`RPG_RT.ldb`: RPG Maker 2003 ghi
   số 2003 vào một ô, RPG Maker 2000 không ghi);
4. có dấu hiệu game thiếu tệp của RTP:
   - **game đã chạy bằng EasyRPG rồi:** nhật ký của lần chơi trước (`easyrpg-player.log`) nêu một tệp mà RTP có. Đó
     là dòng cảnh báo của chính EasyRPG (`Cannot find: … Install RTP …`), hoặc một tệp nhạc, tiếng động có tên trong
     danh sách tệp của RTP. Game chạy đủ hình đủ nhạc thì **không bao giờ bị hỏi**;
   - **game chưa chạy lần nào:** thư mục game không tự mang gần đủ tệp của RTP (dưới 80% số tệp của RTP có mặt).

Hộp mời có hai nút: "Tải RTP (…)" và "Chơi không cần RTP". Bấm tải thì đi tiếp như ba gói kia: giấy phép của hãng,
"Đồng ý và tải", tiến độ, rồi game mở.

- "Chơi không cần RTP", "Hủy" ở hộp giấy phép hay hộp tiến độ, hoặc tải hỏng (mất mạng, hết chỗ, hãng đổi tệp): game
  vẫn mở. App chỉ mời lại **một lần nữa**, và chỉ khi lần chơi sau đó thật sự thiếu tệp của RTP. Lần hai cũng không
  thành thì thôi hẳn với game đó (luật "lời mời không giúp được thì không mời lại"). Thêm lại game ("Cập nhật") vẫn
  giữ điều này.
- Bấm "Hủy" lúc đang tải: hộp tiến độ ở lại (nút mờ đi) tới khi việc tải dừng hẳn, rồi game mới mở. Mạng treo thì có
  thể mất tới 30 giây.
- Game 2000/2003 đang chạy bằng Windows: không mời trước khi mở. RTP đã có trên máy thì app ghi vào registry của Wine
  (`RuntimePackagePath`, từ 29/12/2026); game vẫn báo thiếu RTP thì có nút tải ở "Tự sửa lỗi".
- `AGVN-Player/RTP` có tệp `.nomedia`, để hình và nhạc của RTP không hiện trong ứng dụng ảnh và nhạc của máy.

Bản đầu (nhánh `agvn/p103-rtp-2000`) hỏi cả game đang chạy tốt, và lời mời đã từ chối luôn hiện lại vì EasyRPG ghi
`Cannot find: Font/Font` ở mọi lần chạy. Lượt soát mã ngày 03/12/2026 tìm ra; sửa trên nhánh `agvn/p106-rtp-2000-soat`
trước khi có bản nào phát hành.

**Cách giải nén.** Hai tệp này là bộ cài NSIS, khác ba gói kia (Inno Setup). Trong bộ cài NSIS loại này, mỗi tệp là
một khối riêng: 4 byte độ dài (bit cao nhất: có nén LZMA), rồi dữ liệu. Công thức (`assets/agvn/rtp/2000.txt`,
`2003.txt`, dòng `kind=nsis`) ghi vị trí từng khối và CRC-32 của tệp. App đọc bộ cài từ đầu tới cuối như một tệp dữ
liệu (`AgvnRtpBlocks`), **không chạy bộ cài**, không lấy `uninst.exe`, biểu tượng hay plugin của bộ cài. Gói 2003 nằm
trong một tệp `.zip`; app đọc thẳng bộ cài bên trong.

**Giấy phép.** Trang của hãng không hiện giấy phép cho hai gói này; giấy phép nằm ở trang đầu của chính bộ cài. Công
cụ làm công thức lấy nguyên văn đó ra (`2000-license.txt`, `2003-license.txt`), và app hiện nó trước khi tải. Điều
khoản giống ba gói kia: dùng miễn phí để chơi game, không phát lại, không dịch ngược.

**Làm lại công thức** (cần `7z` của `p7zip-full`; không chạy tệp nào tải về):

```bash
A=app/src/main/assets/agvn/rtp
python3 scripts/agvn/rtp/make-nsis-recipe.py 2000 2000 rpg2000_rtp_installer.exe $A/2000.txt $A/2000-license.txt
python3 scripts/agvn/rtp/make-nsis-recipe.py 2003 2003 rpg2003_rtp_installer.zip rpg2003_rtp_installer.exe \
    $A/2003.txt $A/2003-license.txt
AGVN_RTP_DOWNLOADS=/thư/mục/chứa/hai/tệp ./gradlew testReleaseUnitTest --no-daemon --tests '*AgvnRtpBlocksTest'
```

Công cụ đi qua từng khối, rồi so nội dung từng khối với kết quả giải nén của 7-Zip để biết tên tệp: mỗi dòng công
thức đã được so từng byte. Đã chạy ngày 03/12/2026 với hai tệp tải từ trang của hãng: mã Java của app giải nén đúng cả
hai. SHA-256 ở `scripts/agvn/pins.txt` (`rtp_2000_sha256`, `rtp_2003_sha256`).

**Thử máy.** Cần một game RPG Maker 2000 hoặc 2003 không kèm RTP (mở bằng EasyRPG thấy thiếu hình nhân vật hoặc không
có nhạc), và máy chưa có `AGVN-Player/RTP/2000` (hay `2003`).

1. Game **mới thêm**, chưa mở lần nào: mở từ thư viện, hộp "RTP 2000 của RPG Maker" hiện, hai nút. Bấm "Tải RTP":
   thấy giấy phép (chữ đầu tiên không có ô vuông lạ), "Đồng ý và tải", tiến độ, "Đã cài RTP 2000", OK: game mở, có
   đủ hình và nhạc.
2. Mở game thứ hai cùng loại: vào thẳng, không hỏi.
3. Xoá `AGVN-Player/RTP/2000`. Game đã chơi ở bản 0.1.118 mà **thiếu hình hoặc nhạc**: mở lại, hộp mời hiện. Bấm
   "Chơi không cần RTP": game mở. Mở lần nữa: hộp hiện thêm đúng một lần (game vẫn thiếu tệp). Từ chối tiếp: không
   bao giờ hỏi lại.
4. Game đã chơi ở bản 0.1.118 mà **đủ hình đủ nhạc** (tự mang tệp), kể cả khi `RPG_RT.ini` không ghi
   `FullPackageFlag=1`: mở như cũ, không thấy hộp nào.
5. Game XP, VX, VX Ace, và game chạy bằng Windows: không thấy gì mới.
6. `AGVN-Player/RTP/2000` có các thư mục `CharSet`, `Music`, `System`…; không còn thư mục `.part`. `AGVN-Player/RTP`
   có tệp `.nomedia`; ứng dụng ảnh của máy không hiện hình của RTP.
7. Tắt mạng, bấm "Tải RTP" → "Đồng ý và tải": báo không có mạng, OK, game mở. Bật mạng, mở lại game: hộp mời hiện
   (game thiếu tệp), tải được.
8. Đang tải thì bấm "Hủy": nút mờ đi, hộp đóng trong vài giây, game mở; không có gì tự bật lên sau đó.

## Giấy phép

Ghi ở [`LICENSES.md`](./LICENSES.md), mục "Xét từng món". Tóm tắt: hãng cho dùng RTP miễn phí để chơi game làm bằng
RPG Maker, cấm bán, phát lại, và cấm dịch ngược. App không phát lại (mỗi máy tự tải từ hãng), người chơi đọc và đồng ý
giấy phép trước khi tải, và app chỉ lấy tệp dữ liệu ra khỏi bộ cài chứ không dịch ngược chương trình nào.

## Làm lại công thức (khi hãng đổi tệp)

Cần `innoextract` trên máy dựng. Không chạy tệp nào tải về.

```bash
python3 scripts/agvn/rtp/make-recipe.py xp Standard xp_rtp104e.exe app/src/main/assets/agvn/rtp/xp.txt
python3 scripts/agvn/rtp/make-recipe.py vx RPGVX vx_rtp102e.zip RPGVX_RTP/Setup.exe app/src/main/assets/agvn/rtp/vx.txt
python3 scripts/agvn/rtp/make-recipe.py ace RPGVXAce RPGVXAce_RTP.zip RTP100/Setup-1.bin,RTP100/Setup.exe \
    app/src/main/assets/agvn/rtp/ace.txt
```

- Công cụ giải nén bộ cài bằng `innoextract`, rồi tìm từng tệp trong luồng LZMA. Mỗi dòng của công thức vì vậy đã
  được so với kết quả của `innoextract`, từng byte.
- Sau đó sửa ba dòng `rtp_*_sha256` trong `scripts/agvn/pins.txt`, và chạy test với bộ cài thật:

  ```bash
  AGVN_RTP_DOWNLOADS=/thư/mục/chứa/ba/tệp ./gradlew testReleaseUnitTest --no-daemon --tests '*AgvnRtpUnpackTest'
  ```

  Không đặt `AGVN_RTP_DOWNLOADS` thì test này tự bỏ qua. Đã chạy ngày 02/12/2026 với ba tệp tải từ trang của hãng: cả
  ba giải nén đúng.

## Thử máy

Cần một game XP, một game VX hoặc VX Ace không kèm RTP (thư mục game không có `Graphics/Titles` hay `Audio/BGM` đầy
đủ), và máy chưa có `AGVN-Player/RTP/<tên>`.

1. Mở game: hộp lỗi có nút "Tải RTP (…)". Bấm: thấy giấy phép tiếng Anh, cuộn được. Bấm "Hủy": về lại hộp lỗi.
2. Bấm lại, "Đồng ý và tải": tiến độ chạy, rồi "Đang cài". Xong báo "Đã cài RTP". Mở lại game: vào được, có hình và
   nhạc của RTP.
3. Mở game thứ hai cùng loại: vào thẳng, không hỏi gì.
4. Đang tải gói VX Ace (195 MB) thì tắt Wi-Fi 10 giây rồi bật lại: tải tiếp, không về 0.
5. Tắt mạng rồi bấm tải: báo "không có mạng, hoặc không tới được trang của RPG Maker". Bật mạng, bấm lại: tải tiếp.
6. Bấm "Hủy" giữa chừng: về hộp lỗi. Bấm tải lại: tiếp từ chỗ dở.
7. Sau khi cài: `AGVN-Player/RTP/Standard` (hoặc `RPGVX`, `RPGVXAce`) có `Graphics` và `Audio`; không còn thư mục
   `.part`; thư mục `files/agvn-rtp` của app không còn tệp lớn.
8. Game XP, VX, VX Ace có kèm RTP sẵn: mở như cũ, không thấy gì mới.

## Mã

- `AgvnRtpRecipe`: đọc công thức, từ chối đường dẫn ra ngoài thư mục RTP.
- `AgvnRtpUnpack`: giải nén theo công thức bằng `LZMAInputStream` của xz-java (đã có sẵn trong app).
- `AgvnRtp`: gói nào ứng với game nào, tải (dùng `AgvnPartFetch`), kiểm, giải nén, xóa bộ cài.
- `AgvnRtpDialog`: hộp giấy phép, hộp tiến độ, lý do lỗi.
- Chỗ nối: `AgvnRgssFailure.ask` và `AgvnRgssFailure.message`.
- Test: `AgvnRtpUnpackTest` (bộ cài tự làm trong test, và bộ cài thật khi có), `AgvnRtpTest` (tải từ máy chủ giả: đứt
  mạng, tệp sai, từ chối, hủy, giải nén hỏng thì giữ bộ cài).
- `scripts/agvn/rtp/make-recipe.py`: công cụ làm công thức.
- RPG Maker 2000/2003: `AgvnRtpBlocks` (đọc bộ cài NSIS theo khối), `AgvnEasyRpgRtp` (game nào cần RTP nào, khi nào
  mời, hộp mời; nối vào `PreLaunchCheck.run`), `AgvnEasyRpgDatabase` (game làm bằng RPG Maker 2000 hay 2003), `scripts/agvn/rtp/make-nsis-recipe.py`; test `AgvnRtpBlocksTest`,
  `AgvnEasyRpgRtpTest`.
