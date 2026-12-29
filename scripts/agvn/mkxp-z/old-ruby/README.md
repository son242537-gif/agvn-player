# mkxp-z với Ruby 1.9.3 và 1.8.7 (mục B3)

Làm ngày 02/12/2026 trên nhánh `agvn/p100-mkxpz-ruby-cu` (mục B3 của
[`hoc-tu-app-khac.md`](../../../../docs/agvn/hoc-tu-app-khac.md)). Hai thư viện `libmkxp-z-19.so` và `libmkxp-z-18.so`
dựng lại được bằng script, nằm trong `app/src/main/jniLibs`, và app đã biết dùng. **Chưa thư viện nào chạy trên máy
thật:** mọi kiểm tra dưới đây là trên máy dựng (chạy bản Android bằng qemu). Phần còn lại ghi ở cuối tệp.

## Vì sao

`libmkxp-z.so` của app chạy script game bằng Ruby 3.1.3. RPG Maker XP và VX viết cho Ruby 1.8, VX Ace cho Ruby 1.9.
Phần lớn script chạy được trên Ruby 3.1 nhờ các script nạp trước (`agvn_ruby19.rb`…), nhưng có thứ không bù được:

- cú pháp chỉ Ruby 1.8 có (`when 1: lệnh`, `if x: lệnh`): Ruby 1.9 trở lên báo `SyntaxError` ngay khi nạp script;
- khác biệt ngầm của chuỗi, `Hash`, tham số khối giữa các đời Ruby.

Game như vậy hôm nay dừng ở hộp "Script của game dừng vì lỗi" và phải chạy bằng Windows. MTool mang ba bản mkxp-z
(Ruby 1.8.7, 1.9.3, 3.1.3) vì lý do này.

## Đã làm và đã kiểm

| Việc | Kết quả | Kiểm bằng |
|---|---|---|
| Ruby 1.9.3-p551 cho Android arm64 (NDK 29, tĩnh), có Zlib và mọi bảng mã | `libruby-static.a` | chạy bản Android dưới qemu |
| Ruby 1.8.7-p374 cho Android arm64, có Zlib | `libruby-static.a` | chạy bản Android dưới qemu |
| mkxp-z (cùng commit, cùng 6 bản vá của app) với Ruby 1.9.3 | `libmkxp-z-19.so` 16,6 MB | kiểm liên kết, hàm xuất, Ruby bên trong |
| mkxp-z với Ruby 1.8.7 | `libmkxp-z-18.so` 13,2 MB | như trên |
| Script nạp trước cho Ruby cũ (`assets/agvn/mkxp-z/old/`, 11 tệp lúc đó) | 33 phép kiểm | chạy bằng hai bản Ruby Android dưới qemu |

- **Nguồn Ruby:** tệp phát hành chính thức ở `cache.ruby-lang.org`, ghim SHA-256 trong `../sources.lock` (`ruby-1.9`,
  `ruby-1.8`).
- **`build-old-ruby.sh 1.9|1.8`** làm lại toàn bộ phần Ruby: dựng cho máy dựng trước (trình thông dịch tối thiểu của
  nó điều khiển bước dựng chéo), dựng cho Android, rồi **chạy chính bản Android** bằng `qemu-aarch64-static` (bản liên
  kết tĩnh với thư viện C của Android chạy được trên nhân Linux). Sai một bước là dừng:
  - dòng phiên bản phải ghi `aarch64-linux-android`;
  - `ruby-stress.rb` (dọn rác, đệ quy sâu, ngoại lệ, luồng, `Marshal`) phải cho cùng kết quả với bản của máy dựng;
  - `ext-check.rb`: Zlib nén và giải nén đúng; với 1.9, chuyển chữ qua lại Shift_JIS, Windows-31J, EUC-JP, GBK,
    Big5, GB18030, EUC-KR, UTF-16 và các bảng mã Tây Âu, Nga cho đúng byte;
  - `test-old-preload.rb`: các script nạp trước của thư mục `old/` làm đúng việc (mục dưới);
  - `gc-registers-test.c`: bộ dọn rác không bỏ sót đối tượng chỉ còn trong thanh ghi (mục dưới).
- **Zlib và bảng mã (`ext.sh`):** trên điện thoại Ruby không nạp được phần mở rộng từ tệp, nên Zlib (cả hai bản) và 32
  bảng mã cùng 18 bộ chuyển mã (1.9.3) được dựng thẳng vào `libruby-static.a`, kèm `Init_ext()` liệt kê chúng. Bản
  Ruby 1.8 không có khái niệm bảng mã: chuỗi là dãy byte.
- **`build-mkxp-z-old-ruby.sh 1.9|1.8`** dựng mkxp-z với Ruby đó: cùng commit, cùng thư viện, cùng 6 bản vá
  `../patches`, thêm hai bản vá ở đây. Script kiểm thư viện như `../build-mkxp-z.sh` (chỉ cần thư viện có sẵn của
  Android, xuất `SDL_main`, `JNI_OnLoad`, hàm JNI của `com.winlator.cmod.agvn.sdl`), kiểm đúng bản Ruby, Zlib và bảng
  mã nằm bên trong, rồi ghi SHA-256 vào `pins.txt` (`mkxpz19_so_sha256`, `mkxpz18_so_sha256`; `app/agvn-rgss.gradle`
  kiểm mỗi lần dựng app). Nó **không đụng** `libmkxp-z.so` (Ruby 3.1) đang phát hành.
  - `0001-binding-ruby-1.8-1.9.patch`: mã của mkxp-z cho Ruby cũ đã lạc hậu ở 4 chỗ nhỏ.
  - `0002-start-old-ruby.patch`: mkxp-z không chạy `ruby_options` cho Ruby cũ, nên phải tự gọi `Init_ext()`, đặt
    UTF-8 làm bảng mã của tệp chữ (1.9), cho chuỗi do mkxp-z tạo mang nhãn UTF-8 (1.9), báo cho bộ dọn rác chỗ ngăn
    xếp bắt đầu, và cho luồng chạy script ngăn xếp 16 MB thay vì 1 MB (Ruby 1.8 giữ mọi lời gọi của script trên ngăn
    xếp C, và trên ARM 64-bit mỗi lời gọi tốn gấp đôi so với Windows 32-bit).
- **Giấy phép:** Ruby 1.9.3 theo Ruby License hoặc BSD 2 điều khoản; Ruby 1.8.7 theo Ruby License (phần `regex.c` là
  LGPL 2.1). `licenses-old-ruby.sh` chép nguyên văn vào `assets/agvn/mkxp-z-ruby-<bản>-license.txt`, màn "Giấy phép mã
  nguồn mở" hiện cả hai.

## Script nạp trước cho Ruby cũ

20 script trong `assets/agvn/mkxp-z/` viết bằng Ruby 3 (`&.`, `%i[]`, `String#b`, `prepend`…): 13 cái Ruby cũ không đọc
nổi. Chúng đang chạy tốt trên máy thật nên **giữ nguyên**; thư mục `old/` là bản viết lại bằng thứ Ruby mà cả 1.8.7
lẫn 1.9.3 đều đọc được, cho nhóm việc mà Ruby nào cũng cần:

| Tệp trong `old/` | Việc |
|---|---|
| `agvn_old.rb` | phần chung: chuỗi là byte (1.8) hay có bảng mã (1.9); `RUBY_VERSION` là số của RGSS thật: `1.8.1` (XP, VX), `1.9.2` (VX Ace) |
| `agvn_regexp.rb` | chỉ Ruby 1.8: dấu `{` đứng đầu hay cuối một biểu thức (`/{(\d+)}/`) là chính ký tự đó, như trên RPG Maker XP; Ruby 1.8.7 từ chối cả script |
| `agvn_win32.rb` | tên DLL viết kiểu nào cũng ra; hàm không có bản thay trả 0 (chuỗi rỗng nếu kiểu trả về là `P`) và ghi vào `tim-tep.txt` |
| `agvn_win32_screen.rb`, `_ini.rb`, `_text.rb`, `_input.rb`, `_mouse.rb` | màn hình, tệp `.ini`, đổi bảng mã, phím, chuột |
| `agvn_dl.rb`, `agvn_dl_cfunc.rb` | thư viện DL mà script VX Ace dùng |
| `agvn_text_files.rb` | đọc tệp chữ như Windows (chỉ Ruby 1.9; Ruby 1.8 không có chế độ đó) |
| `agvn_fps.rb` | số khung hình cho HUD |

Dùng chung với Ruby 3.1, không sửa: `agvn_fast.rb` (tua nhanh), `agvn_screen.rb` (cỡ hình game tự đặt),
`agvn_scaling.rb` (kiểu phóng to hình), `agvn_env.rb` (biến thư mục và tên người dùng của Windows),
`agvn_images*.rb` (các DLL xử lý ảnh mà script mang theo),
`mkxp_wrap.rb`, `win32_wrap.rb` (của mkxp-z).

**Chưa có cho Ruby cũ:** tìm tệp khi tên bị sai bảng mã hay khác dạng Unicode (`agvn_files.rb`, `agvn_names.rb`), DLL
của game báo lỗi trong `rescue` (`agvn_win32_rescue.rb`, đọc mã đã biên dịch của Ruby 3), và đổi bảng mã Nhật trên
Ruby 1.8 (chỉ UTF-8 ↔ UTF-16). Nhóm `ruby_classic_wrap.rb`, `agvn_ruby19*.rb`, `agvn_bools.rb` làm Ruby 3 giống Ruby
cũ nên Ruby cũ không cần.

## Bộ dọn rác của Ruby và thanh ghi trên Android: đã đo, đã vá

- Ruby dọn rác kiểu "dò": nó coi mọi giá trị trên ngăn xếp và trong thanh ghi là có thể đang trỏ tới đối tượng.
  Để đọc thanh ghi, Ruby gọi `setjmp` rồi dò vùng nhớ `jmp_buf`.
- Thư viện C của Android lưu các thanh ghi vào `jmp_buf` ở dạng đã xáo trộn (chống tấn công). `registers-probe.c`
  đo đúng điều đó trên bản Android dưới qemu: giá trị đặt trong thanh ghi x27 **không** đọc được trong `jmp_buf`, còn
  ghi tay 12 thanh ghi ra bộ nhớ thì đọc được.
- Vậy bộ dọn rác chỉ thấy một thanh ghi khi có hàm nào trên đường đi đã đẩy nó ra ngăn xếp. `gc-registers-test.c` đo
  từng thanh ghi x19–x28 (một chuỗi chỉ còn được giữ trong đúng thanh ghi đó, 20 lượt mỗi trường hợp, chạy bản
  Android dưới qemu):

  | Chỗ giữ chuỗi lúc dọn rác | Ruby 1.9.3 chưa vá | Ruby 1.9.3 đã vá | Ruby 1.8.7 |
  |---|---|---|---|
  | đoạn mã đang chạy (`current`) | giữ đủ | giữ đủ | giữ đủ |
  | fiber đã nhường, luồng đã bị lưu lại (`parked`) | **mất** x26–x28 | giữ đủ | giữ đủ |
  | luồng khác đang chờ trong lệnh đọc (`blocked`) | **mất** x24–x28 | giữ đủ | (không có) |

- Đoạn mã đang chạy an toàn vì chính hàm dò (`garbage_collect`, `mark_current_machine_context`) đẩy cả mười thanh
  ghi ra ngăn xếp trong bản dựng này. Chỗ hở thật là **Ruby 1.9.3 khi một fiber nhường hoặc một luồng đang chờ**:
  các hàm trên đường đi (`rb_thread_blocking_region`, `fiber_store`…) chỉ đẩy vài thanh ghi. Script VX Ace dùng
  `Fiber` cho mọi sự kiện, nên đây là chỗ phải vá trước khi dùng.
- **Bản vá** `ruby-1.9-registers.patch` và `ruby-1.8-registers.patch`: cạnh mỗi `setjmp` mà bộ dọn rác đọc, ghi
  x19–x30 ra một mảng đọc được (`AGVN_SAVE_REGISTERS`) rồi cho bộ dọn rác dò mảng đó. Ruby 1.9.3: luồng nhường quyền
  (`RB_GC_SAVE_MACHINE_CONTEXT`, `rb_thread_mark`), fiber và continuation (`cont_save_machine_stack`, `cont_mark`),
  luồng hiện tại (`mark_current_machine_context`). Ruby 1.8.7: `rb_thread_save_context`, `thread_mark`,
  `garbage_collect`. `build-old-ruby.sh` áp bản vá rồi chạy `gc-registers-test.c`; mất một chuỗi là dừng.
- Với Ruby 1.8.7 em không tìm được trường hợp nào mất khi chưa vá (mọi đường lưu luồng đều qua một hàm đẩy đủ mười
  thanh ghi). Bản vá ở đó là lưới an toàn nếu sau này đổi NDK hay cờ dựng làm trình biên dịch xếp thanh ghi khác đi.
- **Ruby 3.1.3 trong `libmkxp-z.so` đang phát hành:** fiber của nó có ngăn xếp riêng và tự đẩy thanh ghi ra đó, nên
  không dính chỗ hở của fiber. Luồng đang chờ thì dùng cùng cách đọc `jmp_buf` như 1.9.3, có thể hở như vậy; em
  **chưa đo** (cần dựng riêng Ruby 3.1.3 rồi chạy cùng bài thử). Game RPG Maker hiếm khi tạo luồng, chưa có báo cáo
  nào quy được về nó, và thư viện đó chỉ dựng lại khi anh Sơn đồng ý.

## Trong app

Mọi game vẫn mở bằng Ruby 3.1. Khi game dừng vì lỗi script, hộp báo lỗi mời "Thử Ruby đời cũ" (1.8 cho XP và VX, 1.9
cho VX Ace); Ruby cũ được giữ khi nó chạy game xa hơn, bị bỏ và không mời lại khi không hơn (`AgvnRgssRuby`). Cách
hoạt động và các bước thử máy: [`docs/agvn/engine-rieng.md`](../../../../docs/agvn/engine-rieng.md), "Đợt 6".

## Còn phải làm

1. **Thử máy** (`engine-rieng.md`, "Đợt 6"): chưa thư viện nào chạy trên điện thoại.
2. Đo chỗ hở "luồng đang chờ" trên Ruby 3.1.3 (mục "Bộ dọn rác"), nếu anh Sơn muốn.
3. Các script còn thiếu của thư mục `old/` (mục "Script nạp trước"), khi có game cần.
4. Nếu muốn APK nhẹ lại: hai thư viện này hợp với cách "tải khi cần" của mục C1 (chỉ game lỗi script mới dùng tới).

## Cách chạy

```bash
apt-get install -y gcc make curl automake qemu-user-static
bash scripts/agvn/mkxp-z/old-ruby/build-mkxp-z-old-ruby.sh 1.9   # dựng Ruby 1.9.3 (4 phút) rồi mkxp-z (10 phút)
bash scripts/agvn/mkxp-z/old-ruby/build-mkxp-z-old-ruby.sh 1.8
```

`cache.ruby-lang.org` phải nằm trong danh sách máy chủ được phép của môi trường dựng. Bài thử script nạp trước chạy
tay được bằng Ruby 1.8.7 của máy dựng (`build/agvn-mkxp-z/ruby-host-1.8/miniruby`); bản 1.9.3 của máy dựng thì sập ở
`Dir[]` (lỗi của riêng bản dựng cho máy dựng với glibc mới, bản Android không bị).
