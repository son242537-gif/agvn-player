# mkxp-z với Ruby 1.9.3 và 1.8.7 (mục B3): phần nền, chưa vào app

Làm ngày 02/12/2026 trên nhánh `agvn/p100-mkxpz-ruby-cu` (mục B3 của
[`hoc-tu-app-khac.md`](../../../../docs/agvn/hoc-tu-app-khac.md)). **Chưa có gì trong thư mục này đi vào APK.** Đây
là phần đã làm chắc được trên máy dựng; phần còn lại ghi ở cuối tệp.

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
| Dựng Ruby 1.9.3-p551 cho Android arm64 (NDK 29, tĩnh) | `libruby-static.a` 3,8 MB | chạy bản Android dưới qemu |
| Dựng Ruby 1.8.7-p374 cho Android arm64 | `libruby-static.a` 2,1 MB | chạy bản Android dưới qemu |
| Dựng mkxp-z (cùng commit, cùng 6 bản vá của app) với Ruby 1.9.3 | `libmkxp-z.so` 14,1 MB | kiểm liên kết và hàm xuất |
| Dựng mkxp-z với Ruby 1.8.7 | `libmkxp-z.so` 13,2 MB | kiểm liên kết và hàm xuất |

- **Nguồn Ruby:** tệp phát hành chính thức ở `cache.ruby-lang.org`, ghim SHA-256 trong `../sources.lock` (`ruby-1.9`,
  `ruby-1.8`).
- **`build-old-ruby.sh 1.9|1.8`** làm lại được toàn bộ phần Ruby: dựng cho máy dựng trước (trình thông dịch tối thiểu
  của nó điều khiển bước dựng chéo), dựng cho Android, rồi **chạy chính bản Android** bằng `qemu-aarch64-static`
  (bản liên kết tĩnh với thư viện C của Android chạy được trên nhân Linux): dòng phiên bản phải ghi
  `aarch64-linux-android`, `ruby-stress.rb` phải cho cùng kết quả với bản của máy dựng, và `gc-registers-test.c`
  không được mất chuỗi nào. `ruby-stress.rb` thử dọn rác khi đối tượng chỉ còn được giữ qua biến cục bộ, đệ quy sâu,
  ngoại lệ, luồng và `Marshal`.
- **mkxp-z:** mã của nó cho Ruby cũ đã lạc hậu ở 4 chỗ nhỏ; `0001-binding-ruby-1.8-1.9.patch` sửa (áp sau
  `../patches/0001`–`0006`, không đổi gì với Ruby 3.1). Lệnh đã dùng, trong cây mã mà `../build-mkxp-z.sh` chuẩn bị:

  ```bash
  meson setup build mkxp-z --cross-file android-aarch64.ini --buildtype release -Db_ndebug=true -Dgfx_backend=gles \
      -Dangle=disabled -Dopenssl=disabled -Diconv_system=enabled -Dcjk_fallback_font=true \
      -Dmri_version=1.9 -Druby_system=enabled     # hoặc 1.8
  ```

  với `pkg_config_libdir` trong tệp cross trỏ tới `ruby-1.9/lib/pkgconfig`, và `pkg-config` là một script bỏ
  `PKG_CONFIG_SYSROOT_DIR` (Meson thêm sysroot của NDK vào trước mọi đường dẫn). Hai thư viện ra chỉ cần thư viện có
  sẵn của Android, xuất `SDL_main`, `JNI_OnLoad` và 44 hàm JNI của `com.winlator.cmod.agvn.sdl`, như bản Ruby 3.1.
  Bước này **chưa đưa vào script**, mới chạy tay.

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

## Còn phải làm trước khi vào app

1. ~~Bản vá dọn rác~~ xong (mục trên).
2. **Zlib:** mkxp-z gọi `require 'zlib'` lúc khởi động và script game dùng `Zlib` (save nén). Hai bản Ruby ở đây
   chưa có phần mở rộng nào. Cần dựng `zlib` liên kết tĩnh (`--with-static-linked-ext`), và với Ruby 1.9 thêm các
   bảng mã (Shift_JIS, Windows-31J, EUC-JP, GBK, Big5, UTF-16).
3. **Đưa bước dựng mkxp-z vào script**, ra `libmkxp-z-19.so` và `libmkxp-z-18.so` với SHA-256 ghim trong `pins.txt`.
   APK nặng thêm khoảng 27 MB.
4. **Script nạp trước:** 20 script trong `AgvnRgssFiles.PRELOAD` viết và thử với Ruby 3.1. Trên Ruby cũ, nhóm làm
   Ruby 3 giống Ruby cũ (`ruby_classic_wrap.rb`, `agvn_ruby19*.rb`) không cần; nhóm còn lại (Win32API giả, tên tệp,
   tệp văn bản, FPS, tua nhanh) phải chạy được trên 1.8.7 và 1.9.3. Các bài thử `test-agvn-*.rb` chạy được bằng
   `miniruby` của máy dựng mà script này dựng ra.
5. **Trong app:** Ruby 3.1 vẫn là mặc định cho mọi game (game đang chạy tốt không đổi gì). Khi game dừng vì lỗi
   script, hộp báo lỗi mời "thử Ruby đời cũ" (1.8 cho XP và VX, 1.9 cho VX Ace); không giúp được thì không mời lại.
6. **Thử máy:** một game XP dùng cú pháp `when x:`; một game VX; một game VX Ace đang lỗi script trên Ruby 3.1.

## Cách chạy

```bash
apt-get install -y gcc make curl automake qemu-user-static
bash scripts/agvn/mkxp-z/old-ruby/build-old-ruby.sh 1.9   # khoảng 4 phút; ra build/agvn-mkxp-z/ruby-1.9
bash scripts/agvn/mkxp-z/old-ruby/build-old-ruby.sh 1.8   # khoảng 4 phút; ra build/agvn-mkxp-z/ruby-1.8
```

`cache.ruby-lang.org` phải nằm trong danh sách máy chủ được phép của môi trường dựng.
