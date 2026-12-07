import com.pmdeveloper.loomsound.DspSynthesizer;
import com.pmdeveloper.loomsound.LoomCore;
import com.pmdeveloper.loomsound.SoundModels.SoundPreset;

public class HostLoomDspTest {

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAILED: " + msg);
    }

    private static double zeroCrossingRate(short[] pcm) {
        int cross = 0;
        for (int i = 1; i < pcm.length; i++) {
            if ((pcm[i - 1] < 0 && pcm[i] >= 0) || (pcm[i - 1] >= 0 && pcm[i] < 0)) {
                cross++;
            }
        }
        return (double) cross / pcm.length;
    }

    private static double rms(short[] pcm) {
        double sum = 0.0;
        for (short s : pcm) sum += (double) s * s;
        return Math.sqrt(sum / pcm.length);
    }

    public static void main(String[] args) {
        // 1. Procedural DSP synthesizer yields non-silent bounded PCM across all channels
        DspSynthesizer dsp = new DspSynthesizer();
        short[] frame = dsp.synthesizeFrame(4096, new float[]{0.8f, 0.5f, 0.2f, 0.6f, 0.4f, 0.4f}, 1.0f);
        check(frame.length == 4096, "exact frame length");
        int maxAbs = 0;
        for (short s : frame) maxAbs = Math.max(maxAbs, Math.abs(s));
        check(maxAbs > 100 && maxAbs <= 32760, "DSP signal active and bounded (maxAbs=" + maxAbs + ")");

        // 2. Zero gain yields silence
        short[] silent = dsp.synthesizeFrame(512, new float[]{0f, 0f, 0f, 0f, 0f, 0f}, 1.0f);
        for (short s : silent) check(s == 0, "zero gains yield silence");

        // 3. Free 2-layer gate vs 6-layer Pro
        check(!LoomCore.exceedsFreeLayers(SoundPreset.DEEP_SLEEP.levels, false), "2-layer preset free");
        check(LoomCore.exceedsFreeLayers(SoundPreset.PRO_THETA_ZEN.levels, false), "6-layer requires unlock");
        check(!LoomCore.exceedsFreeLayers(SoundPreset.PRO_THETA_ZEN.levels, true), "6-layer allowed for Pro");

        // 4. Fade-out curve & countdown formatting
        check(Math.abs(LoomCore.fadeGain(30, 60) - 0.5f) < 1e-4, "50% fade at half window");
        check(Math.abs(LoomCore.fadeGain(-1, 60) - 1.0f) < 1e-4, "continuous gain 1.0");
        check("05:00".equals(LoomCore.formatCountdown(300, false)), "countdown format");

        // 5. Spectral & envelope separation across all 6 channels
        DspSynthesizer sepDsp = new DspSynthesizer();
        // Warm up filters slightly
        sepDsp.synthesizeFrame(4096, new float[]{1f, 0f, 0f, 0f, 0f, 0f}, 1.0f);
        short[] brown = sepDsp.synthesizeFrame(22050, new float[]{1f, 0f, 0f, 0f, 0f, 0f}, 1.0f);
        short[] pink  = sepDsp.synthesizeFrame(22050, new float[]{0f, 1f, 0f, 0f, 0f, 0f}, 1.0f);
        short[] white = sepDsp.synthesizeFrame(22050, new float[]{0f, 0f, 1f, 0f, 0f, 0f}, 1.0f);

        double zcrBrown = zeroCrossingRate(brown);
        double zcrPink = zeroCrossingRate(pink);
        double zcrWhite = zeroCrossingRate(white);
        check(zcrBrown < zcrPink * 0.65, "brown deeper than pink (brown=" + zcrBrown + ", pink=" + zcrPink + ")");
        check(zcrPink < zcrWhite * 0.75, "pink softer than white (pink=" + zcrPink + ", white=" + zcrWhite + ")");

        // Ocean RMS sweep across 10s in 0.5s windows
        double minOceanRms = 1e9, maxOceanRms = 0.0;
        for (int w = 0; w < 20; w++) {
            short[] oc = sepDsp.synthesizeFrame(22050, new float[]{0f, 0f, 0f, 0f, 1f, 0f}, 1.0f);
            double r = rms(oc);
            if (r < minOceanRms) minOceanRms = r;
            if (r > maxOceanRms) maxOceanRms = r;
        }
        check(maxOceanRms / Math.max(1.0, minOceanRms) > 1.8,
                "ocean wave swell ratio > 1.8 (max=" + maxOceanRms + ", min=" + minOceanRms + ")");

        // Rain crest factor > 3.5 across 1s
        short[] rain = sepDsp.synthesizeFrame(44100, new float[]{0f, 0f, 0f, 1f, 0f, 0f}, 1.0f);
        double rainPeak = 0.0;
        for (short s : rain) rainPeak = Math.max(rainPeak, Math.abs(s));
        double rainCrest = rainPeak / Math.max(1.0, rms(rain));
        check(rainCrest > 3.5, "rain crest factor > 3.5 (crest=" + rainCrest + ")");

        // Theta audibility check
        short[] theta = sepDsp.synthesizeFrame(4096, new float[]{0f, 0f, 0f, 0f, 0f, 1f}, 1.0f);
        int thetaPeak = 0;
        for (short s : theta) thetaPeak = Math.max(thetaPeak, Math.abs(s));
        check(thetaPeak > 1200, "theta harmonic drone peak > 1200 (peak=" + thetaPeak + ")");

        System.out.println("HostLoomDspTest: ALL 5 TESTS PASSED");
    }
}
