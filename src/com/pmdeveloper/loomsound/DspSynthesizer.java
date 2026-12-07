package com.pmdeveloper.loomsound;

import java.util.Random;

/**
 * Pure-Java zero-asset procedural DSP synthesizer at 44.1 kHz generating distinctly separated
 * 16-bit PCM acoustic profiles for Brown Noise, Pink Noise, White Noise, Soft Rain,
 * Ocean Waves, and Theta 432Hz Harmonic Drone.
 */
public final class DspSynthesizer {

    public static final int SAMPLE_RATE = 44100;
    private static final int DROP_VOICES = 6;

    private final Random rng = new Random(0x74337A9L);

    // Brown noise cascaded 2-pole LPF states
    private double brownStage1 = 0.0;
    private double brownStage2 = 0.0;

    // Pink noise 4-pole Kellet states
    private double p0 = 0.0, p1 = 0.0, p2 = 0.0, p3 = 0.0;

    // White noise high-pass state
    private double whiteLp = 0.0;

    // Soft rain bed bandpass states + polyphonic droplet pool
    private double rainLow = 0.0;
    private double rainSub = 0.0;
    private final double[] dropAmp = new double[DROP_VOICES];
    private final double[] dropPhase = new double[DROP_VOICES];
    private final double[] dropFreq = new double[DROP_VOICES];
    private final double[] dropDecay = new double[DROP_VOICES];
    private int nextDropSlot = 0;

    // Ocean surf asymmetric 9s wave + dynamic LPF
    private double oceanCyclePhase = 0.0; // 0..1 over 9 seconds
    private double oceanSwellLp = 0.0;
    private double oceanBedLp = 0.0;

    // Theta 432Hz singing bowl triad
    private double thetaPhase1 = 0.0; // 216 Hz
    private double thetaPhase2 = 0.0; // 432 Hz
    private double thetaPhase3 = 0.0; // 648 Hz
    private double thetaBeatPhase = 0.0; // 4.0 Hz
    private double thetaShimmerPhase = 0.0; // 0.15 Hz

    public short[] synthesizeFrame(int sampleCount, float[] channelGains, float masterFadeGain) {
        short[] out = new short[sampleCount];
        float gBrown = gainAt(channelGains, 0);
        float gPink = gainAt(channelGains, 1);
        float gWhite = gainAt(channelGains, 2);
        float gRain = gainAt(channelGains, 3);
        float gOcean = gainAt(channelGains, 4);
        float gTheta = gainAt(channelGains, 5);

        double dt = 1.0 / SAMPLE_RATE;
        double twoPiDt = 2.0 * Math.PI * dt;
        // ~25 drops per second at 44.1 kHz
        double dropTriggerProb = 25.0 * dt;

        for (int i = 0; i < sampleCount; i++) {
            double rawA = rng.nextDouble() * 2.0 - 1.0;
            double rawB = rng.nextDouble() * 2.0 - 1.0;

            // 0: Brown Noise — deep sub-bass cabin rumble (~80-110 Hz)
            brownStage1 = brownStage1 * 0.985 + rawA * 0.015;
            brownStage2 = brownStage2 * 0.975 + brownStage1 * 0.025;
            double brown = Math.max(-1.0, Math.min(1.0, brownStage2 * 14.0));

            // 1: Pink Noise — balanced 1/f waterfall (Paul Kellet tuned for 44.1 kHz)
            p0 = 0.99886 * p0 + rawA * 0.0555179;
            p1 = 0.99332 * p1 + rawA * 0.0750759;
            p2 = 0.96900 * p2 + rawA * 0.1538520;
            p3 = 0.86650 * p3 + rawA * 0.3104856;
            double pink = Math.max(-1.0, Math.min(1.0, (p0 + p1 + p2 + p3 + rawA * 0.115926) * 0.14));

            // 2: White Noise — crisp bright airy fan/static via 1-pole high-pass
            whiteLp = whiteLp * 0.86 + rawB * 0.14;
            double whiteHp = rawB - whiteLp;
            double white = Math.max(-1.0, Math.min(1.0, whiteHp * 0.72));

            // 3: Soft Rain — gentle bandpass rain bed + polyphonic water-droplet impacts
            rainLow = rainLow * 0.72 + rawA * 0.28;
            rainSub = rainSub * 0.94 + rainLow * 0.06;
            double rainBed = (rainLow - rainSub) * 0.45;
            if (gRain > 0.001f && rng.nextDouble() < dropTriggerProb) {
                int s = nextDropSlot;
                nextDropSlot = (nextDropSlot + 1) % DROP_VOICES;
                boolean roofThud = rng.nextDouble() < 0.35;
                if (roofThud) {
                    dropFreq[s] = 280.0 + rng.nextDouble() * 240.0;
                    dropDecay[s] = Math.exp(-dt / (0.018 + rng.nextDouble() * 0.012));
                    dropAmp[s] = 0.42 + rng.nextDouble() * 0.30;
                } else {
                    dropFreq[s] = 1500.0 + rng.nextDouble() * 2100.0;
                    dropDecay[s] = Math.exp(-dt / (0.012 + rng.nextDouble() * 0.010));
                    dropAmp[s] = 0.55 + rng.nextDouble() * 0.45;
                }
                dropPhase[s] = 0.0;
            }
            double dropSum = 0.0;
            for (int v = 0; v < DROP_VOICES; v++) {
                double a = dropAmp[v];
                if (a > 0.0008) {
                    dropPhase[v] += twoPiDt * dropFreq[v];
                    if (dropPhase[v] > Math.PI * 2.0) dropPhase[v] -= Math.PI * 2.0;
                    dropSum += Math.sin(dropPhase[v]) * a;
                    dropAmp[v] = a * dropDecay[v];
                } else {
                    dropAmp[v] = 0.0;
                }
            }
            double rain = Math.max(-1.0, Math.min(1.0, rainBed + dropSum * 0.78));

            // 4: Ocean Waves — 9-second asymmetric surf envelope + dynamic LPF sweep
            oceanCyclePhase += dt / 9.0;
            if (oceanCyclePhase >= 1.0) oceanCyclePhase -= 1.0;
            double surfEnv;
            if (oceanCyclePhase < 0.38) {
                double t = oceanCyclePhase / 0.38;
                surfEnv = 0.22 + 0.63 * (t * t);
            } else if (oceanCyclePhase < 0.52) {
                double t = (oceanCyclePhase - 0.38) / 0.14;
                surfEnv = 0.85 + 0.15 * Math.sin(t * Math.PI * 0.5);
            } else {
                double t = (oceanCyclePhase - 0.52) / 0.48;
                surfEnv = 0.22 + 0.78 * Math.exp(-3.4 * t);
            }
            double alpha = 0.035 + (surfEnv - 0.22) * (0.58 - 0.035) / 0.78;
            oceanBedLp = oceanBedLp * (1.0 - alpha) + (pink * 1.15) * alpha;
            double subSwell = 0.88 + 0.12 * Math.sin(oceanCyclePhase * Math.PI * 4.0);
            oceanSwellLp = oceanSwellLp * 0.9992 + surfEnv * 0.0008;
            double ocean = Math.max(-1.0, Math.min(1.0, oceanBedLp * surfEnv * subSwell * 1.55));

            // 5: Theta 432Hz — singing bowl harmonic triad (216/432/648 Hz) + 4 Hz pulse
            thetaPhase1 += twoPiDt * 216.0;
            if (thetaPhase1 > Math.PI * 2.0) thetaPhase1 -= Math.PI * 2.0;
            thetaPhase2 += twoPiDt * 432.0;
            if (thetaPhase2 > Math.PI * 2.0) thetaPhase2 -= Math.PI * 2.0;
            thetaPhase3 += twoPiDt * 648.0;
            if (thetaPhase3 > Math.PI * 2.0) thetaPhase3 -= Math.PI * 2.0;
            thetaBeatPhase += twoPiDt * 4.0;
            if (thetaBeatPhase > Math.PI * 2.0) thetaBeatPhase -= Math.PI * 2.0;
            thetaShimmerPhase += twoPiDt * 0.15;
            if (thetaShimmerPhase > Math.PI * 2.0) thetaShimmerPhase -= Math.PI * 2.0;

            double beat = 0.68 + 0.32 * Math.sin(thetaBeatPhase);
            double shimmer = 0.90 + 0.10 * Math.sin(thetaShimmerPhase);
            double triad = 0.50 * Math.sin(thetaPhase1)
                    + 0.35 * Math.sin(thetaPhase2)
                    + 0.15 * Math.sin(thetaPhase3);
            double theta = Math.max(-1.0, Math.min(1.0, triad * beat * shimmer * 0.65));

            double mixed = brown * gBrown * 0.78
                    + pink * gPink * 0.64
                    + white * gWhite * 0.34
                    + rain * gRain * 0.72
                    + ocean * gOcean * 0.85
                    + theta * gTheta * 0.62;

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
