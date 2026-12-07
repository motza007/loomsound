import com.pmdeveloper.loomsound.DspSynthesizer;
import com.pmdeveloper.loomsound.LoomCore;
import com.pmdeveloper.loomsound.SoundModels.SoundPreset;

public class HostLoomDspTest {

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError("FAILED: " + msg);
    }

    public static void main(String[] args) {
        // 1. Procedural DSP synthesizer yields non-silent bounded PCM across all channels
        DspSynthesizer dsp = new DspSynthesizer();
        short[] frame = dsp.synthesizeFrame(2048, new float[]{0.8f, 0.5f, 0.2f, 0.6f, 0.4f, 0.4f}, 1.0f);
        check(frame.length == 2048, "exact frame length");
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

        System.out.println("HostLoomDspTest: ALL 4 TESTS PASSED");
    }
}
