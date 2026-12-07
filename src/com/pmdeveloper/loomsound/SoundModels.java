package com.pmdeveloper.loomsound;

/**
 * Pure-Java domain models for LoomSound procedural sleep & focus soundscapes.
 */
public final class SoundModels {

    public enum SoundChannel {
        BROWN("Brown Noise", "Brown Noise (ทุ้มลึก)"),
        PINK("Pink Noise", "Pink Noise (สมดุล)"),
        WHITE("White Noise", "White Noise (ใส)"),
        RAIN("Soft Rain", "ฝนตกกลางคืน"),
        OCEAN("Ocean Swell", "คลื่นทะเลสงบ"),
        THETA_WAVE("Theta 432Hz", "คลื่น Theta 432Hz");

        public final String labelEn;
        public final String labelTh;

        SoundChannel(String labelEn, String labelTh) {
            this.labelEn = labelEn;
            this.labelTh = labelTh;
        }
    }

    public enum SoundPreset {
        DEEP_SLEEP("Deep Sleep", "หลับลึก", false, new float[]{0.75f, 0.20f, 0f, 0f, 0f, 0f}),
        ADHD_FOCUS("Deep Focus", "โฟกัสอ่านหนังสือ", false, new float[]{0.35f, 0.65f, 0f, 0f, 0f, 0f}),
        RAINY_NIGHT("Rainy Night", "คืนฝนพรำ", false, new float[]{0.45f, 0f, 0f, 0.72f, 0f, 0f}),
        OCEAN_CALM("Calm Coast", "ริมทะเลกลางคืน", false, new float[]{0f, 0.25f, 0f, 0f, 0.75f, 0f}),
        PRO_THETA_ZEN("Theta Zen (6ch)", "Theta 6 ชั้น (Pro)", true, new float[]{0.55f, 0.35f, 0.15f, 0.35f, 0.30f, 0.45f}),
        PRO_STORM_CABIN("Storm Cabin (6ch)", "บ้านไม้กลางฝน (Pro)", true, new float[]{0.70f, 0.30f, 0.10f, 0.85f, 0.45f, 0.20f});

        public final String labelEn;
        public final String labelTh;
        public final boolean proOnly;
        public final float[] levels;

        SoundPreset(String labelEn, String labelTh, boolean proOnly, float[] levels) {
            this.labelEn = labelEn;
            this.labelTh = labelTh;
            this.proOnly = proOnly;
            this.levels = levels;
        }
    }

    private SoundModels() {}
}
