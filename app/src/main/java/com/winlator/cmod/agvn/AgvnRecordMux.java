/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.media.MediaCodec;
import android.media.MediaFormat;
import android.media.MediaMuxer;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

/**
 * The MP4 file of a recording ({@link AgvnRecorder}): the picture's track and, when the sound is recorded, the
 * sound's. The file starts once every expected track is known; what the encoders hand over before that is kept and
 * written first, so the recording does not begin with a picture that has no key frame.
 */
final class AgvnRecordMux {
    private final MediaMuxer muxer;
    private int expected;
    private final List<Object[]> waiting = new ArrayList<>();
    private int tracks;
    private boolean started, stopped;

    AgvnRecordMux(String path, int expectedTracks) throws IOException {
        muxer = new MediaMuxer(path, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4);
        expected = expectedTracks;
    }

    synchronized int add(MediaFormat format) {
        int track = muxer.addTrack(format);
        tracks++;
        startWhenWhole();
        return track;
    }

    /** A track that was expected will not come (the sound could not be recorded): the file goes on without it. */
    synchronized void oneLess() {
        expected--;
        startWhenWhole();
    }

    private void startWhenWhole() {
        if (started || stopped || tracks == 0 || tracks < expected) return;
        muxer.start();
        started = true;
        for (Object[] w : waiting) {
            muxer.writeSampleData((Integer) w[0], (ByteBuffer) w[1], (MediaCodec.BufferInfo) w[2]);
        }
        waiting.clear();
    }

    synchronized void write(int track, ByteBuffer data, MediaCodec.BufferInfo info) {
        if (stopped || info.size <= 0 || (info.flags & MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0) return;
        if (started) {
            muxer.writeSampleData(track, data, info);
            return;
        }
        ByteBuffer copy = ByteBuffer.allocate(info.size);
        data.position(info.offset).limit(info.offset + info.size);
        copy.put(data).flip();
        MediaCodec.BufferInfo kept = new MediaCodec.BufferInfo();
        kept.set(0, info.size, info.presentationTimeUs, info.flags);
        waiting.add(new Object[]{track, copy, kept});
    }

    /** True when the file holds a recording. */
    synchronized boolean finish() {
        if (stopped) return false;
        stopped = true;
        boolean whole = started;
        try {
            if (started) muxer.stop();
        } catch (RuntimeException e) {
            whole = false; // nothing was written
        }
        try {
            muxer.release();
        } catch (RuntimeException ignored) {
        }
        return whole;
    }
}
