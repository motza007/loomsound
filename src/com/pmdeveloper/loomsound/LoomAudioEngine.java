package com.pmdeveloper.loomsound;

import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioTrack;

/**
 * Continuous streaming AudioTrack DSP playback loop for LoomSound.
 */
public final class LoomAudioEngine {

    private final DspSynthesizer dsp = new DspSynthesizer();
    private final float[] levels = new float[LoomCore.CHANNEL_COUNT];
    private volatile float masterFadeGain = 1.0f;
    private volatile float lastRms = 0f;
    private volatile boolean playing = false;
    private Thread audioThread;

    public synchronized void start() {
        if (playing) return;
        playing = true;
        audioThread = new Thread(this::runLoop, "LoomDspAudio");
        audioThread.start();
    }

    public synchronized void stop() {
        playing = false;
        if (audioThread != null) {
            try { audioThread.join(400L); } catch (InterruptedException ignored) {}
            audioThread = null;
        }
        lastRms = 0f;
    }

    public boolean isPlaying() {
        return playing;
    }

    public void setChannelLevel(int idx, float level) {
        if (idx >= 0 && idx < levels.length) {
            levels[idx] = Math.max(0f, Math.min(1f, level));
        }
    }

    public float[] getLevelsSnapshot() {
        return levels.clone();
    }

    public void setMasterFadeGain(float gain) {
        this.masterFadeGain = Math.max(0f, Math.min(1f, gain));
    }

    public float getLastRms() {
        return playing ? lastRms : 0f;
    }

    private void runLoop() {
        int bufSamples = 4096;
        int minBytes = AudioTrack.getMinBufferSize(
                DspSynthesizer.SAMPLE_RATE, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT);
        int bufBytes = Math.max(minBytes, bufSamples * 2);

        AudioTrack track = null;
        try {
            track = new AudioTrack.Builder()
                    .setAudioAttributes(new AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build())
                    .setAudioFormat(new AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(DspSynthesizer.SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build())
                    .setBufferSizeInBytes(bufBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build();
            track.play();
            while (playing) {
                float[] snap = levels.clone();
                short[] pcm = dsp.synthesizeFrame(bufSamples, snap, masterFadeGain);
                double sumSq = 0.0;
                for (short v : pcm) sumSq += (double) v * v;
                lastRms = (float) Math.min(1.0, Math.sqrt(sumSq / pcm.length) / 9000.0);
                track.write(pcm, 0, pcm.length);
            }
        } catch (Throwable ignored) {
        } finally {
            if (track != null) {
                try { track.stop(); } catch (Throwable ignored) {}
                try { track.release(); } catch (Throwable ignored) {}
            }
        }
    }
}
