# Nhạc MIDI của game chạy bằng Wine (A2)

Làm ngày 01/12/2026, từ việc học MTool ([`hoc-tu-app-khac.md`](./hoc-tu-app-khac.md), mục A2). Chưa thử trên máy thật.

## Lỗi

Game phát nhạc MIDI qua DirectMusic thì **không có nhạc**, và app không báo gì. Đó là game Wolf RPG dùng GuruGuruSMF,
game RPG Maker đời cũ, nhiều game doujin Nhật.

- **Nguyên nhân:** DirectMusic là một bộ tổng hợp âm thanh. Nó cần một bộ nhạc cụ mặc định. Windows có sẵn tệp
  `gm.dls`; Wine không có tệp nào, nên mọi nốt đều im.
- **Vì sao không báo:** game không lỗi. Nó vẫn chạy, chỉ thiếu nhạc.

## Đã đo gì

Không có máy thật, nhưng các DLL nhạc của Wine là mã Windows thuần, chạy được trên Wine của máy chủ. Em nạp đúng các
DLL 32-bit của Proton 9 và Proton 10 đang gói trong app, cho Wine xuất âm thanh ra tệp, rồi đo cao độ từng nốt
([`scripts/agvn/directmusic/`](../../scripts/agvn/directmusic/)).

| Bộ nhạc cụ mặc định | Game tự đọc MIDI rồi gửi nốt (kiểu GuruGuruSMF) | Game nạp tệp `.mid` làm segment |
|---|---|---|
| Không có (app trước nay) | im | im |
| Tệp SF2 | im hoặc sai tiếng, cả Proton 9 và 10 | im |
| Tệp DLS | đúng nốt, cả Proton 9 và 10 | Proton 10 đúng nốt, **Proton 9 vẫn im** |

Mã nguồn Wine của Proton (`dlls/dmusic`, `dlls/dmsynth`, hai bản giống nhau) giải thích bảng này:

- Phần đọc SF2 của Wine còn dở: không đặt vòng lặp, không đặt âm lượng, không có đường bao.
- Phần đọc DLS chỉ hiểu DLS đời 1 (`rgn `, `art1`).
- Mỗi nốt chỉ phát **một** vùng: vùng đầu tiên khớp phím và lực bấm.
- Thông số trong `art1` được đưa thẳng cho FluidSynth theo đơn vị của SF2.

## Cách sửa

App **tự chuyển** bộ nhạc cụ SF2 có sẵn (`wt_210k_G.sf2`, 1,3 MB, bộ mà mục "MIDI SoundFont" vẫn dùng) sang DLS ngay
trên máy, một lần. APK không lớn thêm.

- `AgvnSf2`: đọc SF2 (preset, vùng, mẫu âm).
- `AgvnDls`, `AgvnDlsArt`, `AgvnRiffOut`: ghi DLS đúng theo cái Wine đọc được.
- `AgvnMidiBank`: lúc mở game, nếu chưa có thì tạo `imagefs/usr/share/agvn/gm-1.dls` (1,4 MB, khoảng 0,3 giây), rồi ghi
  khoá `GMFilePath` ở `HKLM\Software\Microsoft\DirectMusic` (cả nhánh `Wow6432Node`) trỏ tới
  `Z:\usr\share\agvn\gm-1.dls`.
- Wine chỉ đọc tệp này khi game hỏi bộ nhạc cụ mặc định. Game không dùng MIDI thì không tốn gì.
- **Tôn trọng người chơi:** nếu họ đã tự đặt `GMFilePath` khác, hoặc đã chép `gm.dls` vào
  `C:\windows\system32\drivers`, app không đụng tới.
- Nhật ký phiên (`su-kien.txt`) ghi "Nhạc MIDI qua DirectMusic: bộ nhạc cụ mặc định là…" ở lần đầu.

Quét cả 128 nhạc cụ General MIDI và bộ trống qua DLL của Proton 9: nhạc cụ nào cũng ra tiếng, nhạc cụ có cao độ đều
đúng nốt, âm lượng đều nhau (đỉnh 0,03 đến 0,12).

## Chỗ khác với SF2 gốc

- **Một lớp tiếng mỗi nốt.** SF2 có thể chồng hai mẫu âm trên một nốt (ví dụ kênh trái và phải). Wine chỉ phát một,
  nên app lấy lớp đầu và đặt nó ở giữa.
- **Bộ lọc để mở.** Bộ nhạc cụ thường đặt bộ lọc thấp rồi mở nó theo lực bấm bằng "modulator" riêng. Modulator chưa
  chuyển sang được, nên giữ bộ lọc thì tiếng đục và nhỏ.
- **Âm lượng:** độ suy giảm của SF2 nhân 0,4 (quy ước của mọi trình phát SF2; đã đo: Wine hiểu số này nguyên giá trị),
  rồi nâng cả bộ thêm 6 dB. Wine để FluidSynth ở mức 0,2, thấp hơn nhiều so với tiếng động khác của game.
- **Trống giữ nguyên cao độ trên mọi phím** được tách thành từng phím riêng, vì Wine chỉ có một thang cao độ.

## Còn hở

- **Game nạp tệp `.mid` làm segment** (RPG Maker XP/VX chạy bằng Wine) vẫn im trên Proton 9, vì phần phát segment của
  Proton 9 chưa xong. Trên Proton 10 thì có nhạc. App không tự chuyển các game đó, vì cần thử máy trước. Từ 29/12/2026,
  người chơi báo "Không có tiếng…" ở game Proton 9 có tệp `.mid` thì "Tự sửa lỗi" có nút sang Proton 10 (`AgvnMidiFix`).
- **Game dùng `midiOut` của winmm** (RPG Maker 2000/2003, KiriKiri) đi đường khác: bộ phát MIDI của Winlator. Đường
  này mặc định tắt. Người chơi bật bằng cách chọn `wt_210k_G.sf2` ở "MIDI SoundFont" trong cài đặt của game. Chưa bật
  mặc định vì bộ phát đó cắt mọi nốt sau 0,1 giây không có lệnh MIDI: cần nghe thử trên máy. Từ 29/12/2026 "Tự sửa lỗi"
  có nút "Bật bộ phát nhạc MIDI của app" (`midi-on`) khi báo "Không có tiếng…" ở game có tệp `.mid`, trừ RPG Maker XP, VX.
  Tệp MIDI nằm trong gói (KiriKiri `.xp3`, RTP) thì app không thấy, nên không có nút.
- **GeneralUser GS ở game Windows** (32 MB, hay hơn nhiều; "Chạy nhẹ" đã có mã, xem mục dưới) chuyển được bằng cùng bộ chuyển (đã thử: 287 nhạc cụ, đúng nốt). Để thành
  phần tải khi cần ở đợt 3 (C1). Khi đó nên chọn lớp tiếng to nhất thay vì lớp đầu, và chuyển cả modulator.
- Wine chưa làm "nhóm loại trừ" (hi-hat mở bị hi-hat đóng cắt).

## GeneralUser GS cho "Chạy nhẹ" (29/12/2026, đang tắt)

Game RPG Maker 2000 tới VX Ace ở "Chạy nhẹ" phát MIDI bằng FluidLite và FluidSynth, đọc thẳng SF2, nên không phải chuyển
sang DLS (`AgvnMidiSound`).

- Menu của nút Quay lại có dòng "Nhạc MIDI hay hơn". Bấm thì app hỏi tải bộ tiếng 32 MB từ Releases của kho này. Mọi game
  loại đó dùng nó **từ lần mở sau**. Bấm lần nữa thì bỏ được, máy lấy lại chỗ.
- Chỉ hiện ở game có nhạc MIDI: RPG Maker 2000, 2003, XP; VX và VX Ace thì phải có tệp `.mid` trong `Audio/BGM` hay
  `Audio/ME`.
- Ước chừng tốn thêm 30 MB RAM. Không chữa được game đang im hẳn nhạc.
- Tệp **chưa đăng** nên dòng đó chưa hiện. Cách đăng: [`thanh-phan-tai-khi-can.md`](./thanh-phan-tai-khi-can.md).

## Giấy phép

`wt_210k_G.sf2` là SONiVOX EAS GM Wavetable, Copyright 1993 Sonic Network, Inc., giấy phép Creative Commons
Attribution 3.0. Tệp DLS là bản chuyển thể: tên tác giả được ghi trong chính tệp (mục `ICOP`) và ở màn giấy phép của
app. Xem [`LICENSES.md`](./LICENSES.md).

## Chạy lại phép đo

```bash
scripts/agvn/directmusic/run.sh proton9 scan     # quét 128 nhạc cụ qua DLL của Proton 9
scripts/agvn/directmusic/run.sh proton10 file    # phát một tệp .mid qua DLL của Proton 10
scripts/agvn/directmusic/run.sh proton9 scan /đường/dẫn/GeneralUser-GS.sf2
```

Cần Wine 9 (có wine32), `i686-w64-mingw32-gcc`, JDK, `zstd`, Python có numpy. Test JVM: `AgvnDlsTest`.

## Thử máy

1. Một game Wolf RPG có nhạc MIDI (GuruGuruSMF, cài đặt nhạc "phần mềm"): có nhạc. `su-kien.txt` có dòng "Nhạc MIDI
   qua DirectMusic".
2. Nghe độ to của nhạc so với tiếng động trong cùng game: nhạc quá to, quá nhỏ hay vừa. Báo lại để chỉnh mức 6 dB.
3. Một game không dùng MIDI: mở như cũ, không chậm hơn.
4. `Android/data/…/imagefs/usr/share/agvn/gm-1.dls` có, khoảng 1,4 MB.
5. Một game RPG Maker XP/VX chạy bằng Wine có nhạc MIDI: vẫn im trên Proton 9 (đã biết). Đổi game sang Proton 10 rồi
   mở lại: có nhạc không. Đổi bằng "Tự sửa lỗi" → "Không có tiếng, tiếng rè hoặc lắp" → "Chạy bằng Wine mới (Proton 10)".
6. Một game RPG Maker 2000/2003 chạy bằng Windows: "Không có tiếng…" → "Bật bộ phát nhạc MIDI của app", mở lại. Có nhạc không, nốt dài có bị cắt
   không.
