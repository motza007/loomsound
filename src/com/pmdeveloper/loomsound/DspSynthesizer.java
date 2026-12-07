package com.pmdeveloper.loomsound;

import java.util.Random;

/**
 * Pure-Java zero-asset procedural DSP synthesizer generating smooth 16-bit PCM frames
 * for Brown Noise, Pink Noise, White Noise, Soft Rain, Ocean Swell, and Theta 432Hz harmonic waves.
 */
public final class DspSynthesizer {

    public static final int SAMPLE_RATE = 22050;

    private final Random rng = new Random(0x74337A9L);
    private double brownState = 0.0;
    private double b0 = 0.0, b1 = 0.0, b2 = 0.0;
    private double rainLow = 0.0;
    private double oceanPhase = 0.0;
    private double thetaPhase = 0.0;

    public short[] synthesizeFrame(int sampleCount, float[] channelGains, float masterFadeGain) {
        short[] out = new short[sampleCount];
        float gBrown = gainAt(channelGains, 0);
        float gPink = gainAt(channelGains, 1);
        float gWhite = gainAt(channelGains, 2);
        float gRain = gainAt(channelGains, 3);
        float gOcean = gainAt(channelGains, 4);
        float gTheta = gainAt(channelGains, 5);

        double dt = 1.0 / SAMPLE_RATE;
        for (int i = 0; i < sampleCount; i++) {
            double white = rng.nextDouble() * 2.0 - 1.0;

            // Brown noise (leaky integrator)
            brownState = (brownState + 0.032 * white) / 1.018;
            double brown = Math.max(-1.0, Math.min(1.0, brownState * 3.1));

            // Pink noise (Paul Kellet 3-pole approx)
            b0 = 0.99765 * b0 + white * 0.0990460;
            b1 = 0.96300 * b1 + white * 0.2965164;
            b2 = 0.57000 * b2 + white * 1.0526913;
            double pink = Math.max(-1.0, Math.min(1.0, (b0 + b1 + b2 + white * 0.1848) * 0.16));

            // Soft Rain (band-limited patter modulation)
            double rawRain = (rng.nextDouble() * 2.0 - 1.0);
            rainLow = rainLow * 0.82 + rawRain * 0.18;
            double rainDrop = (rng.nextDouble() < 0.0025) ? (rng.nextDouble() - 0.5) * 0.9 : 0.0;
            double rain = Math.max(-1.0, Math.min(1.0, rainLow * 1.65 + rainDrop));

            // Ocean Swell (0.11 Hz slow surf envelope over filtered pink noise)
            oceanPhase += 2.0 * Math.PI * 0.11 * dt;
            if (oceanPhase > Math.PI * 2.0) oceanPhase -= Math.PI * 2.0;
            double swellEnv = 0.35 + 0.65 * (0.5 + 0.5 * Math.sin(oceanPhase));
            double ocean = pink * swellEnv * 1.15;

            // Theta 432Hz gentle harmonic + 4Hz beat modulation
            thetaPhase += 2.0 * Math.PI * 216.0 * dt;
            if (thetaPhase > Math.PI * 2.0) thetaPhase -= Math.PI * 2.0;
            double beat = 0.72 + 0.28 * Math.sin(oceanPhase * 36.0);
            double theta = Math.sin(thetaPhase) * beat * 0.38;

            double mixed = brown * gBrown * 0.72
                    + pink * gPink * 0.56
                    + white * gWhite * 0.28
                    + rain * gRain * 0.65
                    + ocean * gOcean * 0.68
                    + theta * gTheta * 0.55;

            // Soft tanh limiter prevents digital clipping when stacking 6 channels
            double limited = Math.tanh(mixed * 0.85) * Math.max(0f, Math.min(1f, masterFadeGain));
            out[i] = (short) Math.max(-32760, Math.min(32760, Math.round(limited * 16500.0)));
        }
        return out;
    }

    private float gainAt(float[] arr, int idx) {
        if (arr == null || idx < 0 || idx >= arr.length) return 0f;
        return Math.max(0f, Math.min(1f, arr[idx]));
    }
}
