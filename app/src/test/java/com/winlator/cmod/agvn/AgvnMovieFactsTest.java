/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Lines of a real log: an Unreal game's H.264 movie on Proton 9 (Adreno 830, 0.1.133, 13/12/2026). */
public class AgvnMovieFactsTest {
    private static final String WINE = "0:00:00.214583385   792 0xb400006f6bc67d20 INFO                    WINE ",
            NV12 = WINE + "wg_transform.c:778:wg_transform_get_output_type: transform 0xb40000702bc674c0 output caps "
                    + "video/x-raw, format=(string)NV12, width=(int)1280, height=(int)720, "
                    + "interlace-mode=(string)progressive, pixel-aspect-ratio=(fraction)1/1, framerate=(fraction)24/1",
            DECODER = "0:00:00.264039062   792 0xb400006f6bc67d20 DEBUG           videodecoder gstvideodecoder.c:4474:"
                    + "gst_video_decoder_negotiate_default:<avdec_h264-1> setting caps video/x-raw, "
                    + "format=(string)I420, width=(int)1280, height=(int)720, interlace-mode=(string)progressive";

    private static String picture(String how, long bytes) {
        return WINE + "wg_transform.c:1083:read_transform_output_video: " + how + " " + bytes
                + " bytes, sample 0x58237b0, flags 0xe";
    }

    @Test
    public void aMovieIsSaidOnceAsItsFirstPictureComes() {
        AgvnMovieFacts facts = new AgvnMovieFacts();
        String[] opening = {
                WINE + "wg_transform.c:569:wg_transform_create: transform 0xb40000702bc674c0 output caps video/x-raw, "
                        + "format=(string)NV12, width=(int)1920, height=(int)1080, framerate=(fraction)30000/1001",
                WINE + "unixlib.c:90:factory_create_element: Created element <avdec_h264-1> from factory <avdec_h264>.",
                WINE + "wg_transform.c:1204:wg_transform_read_data: Cannot read 3110400 bytes, no output available",
                "0:00:00.249248281   792 0xb400006f6bc67d20 INFO                   libav :0:: Reinit context to "
                        + "1280x720, pix_fmt: yuv420p", DECODER, NV12};
        for (String line : opening) assertNull(line, facts.line(line));
        assertEquals("Phim trong game: avdec_h264 giải mã ra I420 1280x720, game nhận NV12 1280x720, "
                + "1382400 byte mỗi khung (dòng 1280 byte, không đệm)", facts.line(picture("Copied", 1382400)));
        assertNull("the frames after it", facts.line(picture("Read", 1382400)));
        for (String line : opening) assertNull(facts.line(line));
        assertNull("the same movie again, or another like it", facts.line(picture("Copied", 1382400)));
        assertNull(facts.line(DECODER.replace("avdec_h264-1", "vp9dec0").replace("1280", "2560")
                .replace("720", "1440")));
        assertNull(facts.line(NV12.replace("1280", "2560").replace("720", "1440")));
        assertEquals("Phim trong game: vp9dec giải mã ra I420 2560x1440, game nhận NV12 2560x1440, "
                + "5529600 byte mỗi khung (dòng 2560 byte, không đệm)", facts.line(picture("Copied", 5529600)));
    }

    /** With the log off Wine prints only the frames it copies: neither the decoder nor the format is known. */
    @Test
    public void withoutTheFormatNothingIsSaid() {
        AgvnMovieFacts facts = new AgvnMovieFacts();
        assertNull(facts.line(null));
        assertNull(facts.line("0:00:03.1 792 0xb4 WARN  WINE wg_transform.c:1079:read_transform_output_video: Copied "
                + "5529600 bytes, sample 0x1, flags 0xe"));
        assertNull(facts.line("err:   D3D11DXGIKeyedMutex::AcquireSync: Not supported"));
        assertNull(facts.line(NV12));
        // GST_DEBUG without the decoder's lines
        assertEquals("Phim trong game: game nhận NV12 1280x720, 1382400 byte mỗi khung (dòng 1280 byte, không đệm)",
                facts.line(picture("Read", 1382400)));
    }

    @Test
    public void aRowLongerThanThePictureIsNamed() {
        String nv12 = "format=(string)NV12, width=(int)1280, height=(int)720", rgb = nv12.replace("NV12", "BGRx");
        assertEquals(" (dòng 1472 byte, bề ngang chỉ 1280)", AgvnMovieFacts.rows(nv12, 1472 * 720 * 3 / 2));
        assertEquals(" (dòng 5120 byte, không đệm)", AgvnMovieFacts.rows(rgb, 5120 * 720));
        assertEquals("rows added below", " (không khớp cỡ hình)", AgvnMovieFacts.rows(nv12, 1280 * 740 * 3 / 2));
        assertEquals("", AgvnMovieFacts.rows(nv12.replace("NV12", "P010_10LE"), 2764800));
        assertEquals("", AgvnMovieFacts.rows("format=(string)NV12", 1382400));
    }

    @Test
    public void everyGamesOutputIsReadForIt() throws Exception {
        String watch = new String(Files.readAllBytes(new File(
                "src/main/java/com/winlator/cmod/agvn/AgvnMovieWatch.java").toPath()), StandardCharsets.UTF_8);
        assertTrue(watch.contains("if (fact != null) AgvnSessionLog.event(fact);"));
    }
}
