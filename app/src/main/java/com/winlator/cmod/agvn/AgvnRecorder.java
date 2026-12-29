/* Copyright (c) 2026 agvn.io — MIT License (see LICENSE). */
package com.winlator.cmod.agvn;

import android.hardware.display.DisplayManager;
import android.hardware.display.VirtualDisplay;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioPlaybackCaptureConfiguration;
import android.media.AudioRecord;
import android.media.MediaCodec;
import android.media.MediaCodecInfo;
import android.media.MediaCodecList;
import android.media.MediaFormat;
import android.media.projection.MediaProjection;
import android.os.Build;
import android.os.Process;
import android.util.Log;
import android.view.Surface;

import java.nio.ByteBuffer;
import java.util.Arrays;

/**
 * One recording: the screen through Android's own screen capture into an H.264 encoder, the app's own sound (never
 * the microphone, never another app's) into AAC when the player allowed it and the phone has Android 10, both into
 * an MP4 ({@link AgvnRecordMux}). Runs on its own threads; {@link #stop} ends them and closes the file.
 */
final class AgvnRecorder {
    private static final int RATE = 44100;
    private final MediaProjection projection;
    private final AgvnRecordMux mux;
    private final MediaCodec video;
    private final Surface input;
    private final VirtualDisplay display;
    private MediaCodec audio;
    private AudioRecord sound;
    private Thread videoThread, audioThread;
    private volatile boolean stopping;

    AgvnRecorder(MediaProjection projection, String path, int screenW, int screenH, int dpi, boolean sharp, boolean withSound)
            throws Exception {
        this.projection = projection;
        int[] size = AgvnRecordSize.of(screenW, screenH, sharp);
        sound = withSound ? sound(projection) : null;
        mux = new AgvnRecordMux(path, sound != null ? 2 : 1);
        MediaFormat f = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, size[0], size[1]);
        f.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface);
        f.setInteger(MediaFormat.KEY_BIT_RATE, AgvnRecordSize.bitrate(size[0], size[1]));
        f.setInteger(MediaFormat.KEY_FRAME_RATE, AgvnRecordSize.FPS);
        f.setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2);
        f.setLong(MediaFormat.KEY_REPEAT_PREVIOUS_FRAME_AFTER, 1_000_000L / AgvnRecordSize.FPS); // a still screen
        video = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC);
        video.configure(f, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
        input = video.createInputSurface();
        video.start();
        display = projection.createVirtualDisplay("AGVN quay video", size[0], size[1], dpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, input, null, null);
        if (sound != null) {
            MediaFormat a = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, RATE, 2);
            a.setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC);
            a.setInteger(MediaFormat.KEY_BIT_RATE, AgvnRecordSize.SOUND_BITRATE);
            a.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384);
            audio = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC);
            audio.configure(a, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE);
            audio.start();
            sound.startRecording();
            audioThread = new Thread(this::pumpSound, "agvn-record-sound");
            audioThread.start();
        }
        videoThread = new Thread(this::drainPicture, "agvn-record-video");
        videoThread.start();
    }

    /** This phone's encoder keeps up with a picture of {@code size}, lying or upright: the screen may be turned by then. */
    static boolean takes(int[] size) {
        try {
            for (MediaCodecInfo codec : new MediaCodecList(MediaCodecList.REGULAR_CODECS).getCodecInfos()) {
                if (!codec.isEncoder() || !Arrays.asList(codec.getSupportedTypes()).contains(MediaFormat.MIMETYPE_VIDEO_AVC)) continue;
                MediaCodecInfo.VideoCapabilities can =
                        codec.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_AVC).getVideoCapabilities();
                return can.areSizeAndRateSupported(size[0], size[1], AgvnRecordSize.FPS)
                        && can.areSizeAndRateSupported(size[1], size[0], AgvnRecordSize.FPS); // the first: createEncoderByType's
            }
        } catch (RuntimeException e) {
            Log.w("AGVN", "video encoders not read", e);
        }
        return false;
    }

    boolean hasSound() {
        return sound != null;
    }

    /** The app's own sound as it plays, or null when the phone or the player does not allow it. */
    private static AudioRecord sound(MediaProjection projection) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null;
        try {
            AudioPlaybackCaptureConfiguration what = new AudioPlaybackCaptureConfiguration.Builder(projection)
                    .addMatchingUid(Process.myUid()).build();
            AudioFormat format = new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(RATE).setChannelMask(AudioFormat.CHANNEL_IN_STEREO).build();
            int min = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_STEREO, AudioFormat.ENCODING_PCM_16BIT);
            AudioRecord r = new AudioRecord.Builder().setAudioFormat(format).setBufferSizeInBytes(Math.max(min, 16384) * 2)
                    .setAudioPlaybackCaptureConfig(what).build();
            if (r.getState() == AudioRecord.STATE_INITIALIZED) return r;
            r.release();
        } catch (RuntimeException e) { // no permission to record sound, or the phone refuses: a silent video
            Log.w("AGVN", "recording without sound", e);
        }
        return null;
    }

    private void pumpSound() {
        byte[] chunk = new byte[4096];
        try {
            while (!stopping) {
                int n = sound.read(chunk, 0, chunk.length);
                if (n <= 0) continue;
                int at = audio.dequeueInputBuffer(10_000);
                if (at >= 0) {
                    ByteBuffer in = audio.getInputBuffer(at);
                    in.clear();
                    in.put(chunk, 0, Math.min(n, in.remaining()));
                    audio.queueInputBuffer(at, 0, in.position(), System.nanoTime() / 1000, 0);
                }
                drainOnce(audio, soundTrack, 0);
            }
            int at = audio.dequeueInputBuffer(100_000);
            if (at >= 0) audio.queueInputBuffer(at, 0, 0, System.nanoTime() / 1000, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
            for (int i = 0; i < 50 && !drainOnce(audio, soundTrack, 20_000); i++) { /* until its last packet */ }
        } catch (RuntimeException e) {
            Log.w("AGVN", "recording: sound stopped", e);
            if (soundTrack[0] < 0) mux.oneLess(); // before its track was known: the picture alone
        }
    }

    private final int[] soundTrack = {-1}, videoTrack = {-1};

    /** The picture's packets into the file until the encoder says it has no more. */
    private void drainPicture() {
        try {
            while (!drainOnce(video, videoTrack, 50_000)) { /* goes on */ }
        } catch (RuntimeException e) {
            Log.w("AGVN", "recording: picture stopped", e);
        }
    }

    /** One packet of {@code codec} into the file; true at its end. */
    private boolean drainOnce(MediaCodec codec, int[] track, long waitUs) {
        MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        int at = codec.dequeueOutputBuffer(info, waitUs);
        if (at == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
            if (track[0] < 0) track[0] = mux.add(codec.getOutputFormat());
            return false;
        }
        if (at < 0) return false;
        ByteBuffer out = codec.getOutputBuffer(at);
        if (out != null && track[0] >= 0) mux.write(track[0], out, info);
        codec.releaseOutputBuffer(at, false);
        return (info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0;
    }

    /** Ends the recording; true when the file holds one. Safe to call twice. */
    synchronized boolean stop() {
        if (stopping) return false;
        stopping = true;
        quietly(video::signalEndOfInputStream);
        join(videoThread);
        join(audioThread);
        boolean whole = mux.finish();
        quietly(display::release);
        quietly(video::stop);
        quietly(video::release);
        quietly(input::release);
        if (audio != null) {
            quietly(audio::stop);
            quietly(audio::release);
        }
        if (sound != null) {
            quietly(sound::stop);
            quietly(sound::release);
        }
        quietly(projection::stop);
        return whole;
    }

    private static void join(Thread t) {
        if (t == null) return;
        try {
            t.join(4000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void quietly(Runnable r) {
        try {
            r.run();
        } catch (RuntimeException ignored) {
        }
    }
}
