package com.pmdeveloper.loomsound;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

public final class LoomCanvasViews {

    private LoomCanvasViews() {}

    public static final class LoomBackdropView extends View {
        private final boolean dark;
        private final Paint orbPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public LoomBackdropView(Context ctx, boolean dark) {
            super(ctx);
            this.dark = dark;
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            c.drawColor(dark ? 0xFF0B1022 : 0xFFEFF4FF);

            float r1 = w * 0.48f;
            orbPaint.setShader(new RadialGradient(w * 0.16f, h * 0.14f, r1,
                    new int[]{dark ? 0x554F46E5 : 0x3D6366F1, 0x004F46E5}, null, Shader.TileMode.CLAMP));
            c.drawCircle(w * 0.16f, h * 0.14f, r1, orbPaint);

            float r2 = w * 0.44f;
            orbPaint.setShader(new RadialGradient(w * 0.86f, h * 0.48f, r2,
                    new int[]{dark ? 0x4022D3EE : 0x3638BDF8, 0x0022D3EE}, null, Shader.TileMode.CLAMP));
            c.drawCircle(w * 0.86f, h * 0.48f, r2, orbPaint);
        }
    }

    public static final class WaveVisualizerView extends View {
        private float energy = 0f;
        private int tick = 0;
        private String timerTitle = "All Night Loop";
        private final Paint barPaintA = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint barPaintB = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);

        public WaveVisualizerView(Context ctx, boolean dark) {
            super(ctx);
            barPaintA.setColor(0xFF38BDF8);
            barPaintB.setColor(0xFF818CF8);
            titlePaint.setColor(dark ? 0xFFC7D2FE : 0xFF312E81);
            titlePaint.setTextAlign(Paint.Align.CENTER);
            titlePaint.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
        }

        public void updateWave(float rms, String timerText) {
            this.energy = rms;
            this.tick++;
            if (timerText != null) this.timerTitle = timerText;
            invalidate();
        }

        @Override
        protected void onDraw(Canvas c) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            titlePaint.setTextSize(h * 0.18f);
            c.drawText(timerTitle, w * 0.5f, h * 0.25f, titlePaint);

            int bars = 20;
            float spacing = w * 0.042f;
            float bw = spacing * 0.52f;
            float startX = (w - (bars - 1) * spacing) * 0.5f;
            float cy = h * 0.65f;
            float maxBh = h * 0.48f;

            for (int i = 0; i < bars; i++) {
                double phase = tick * 0.25 + i * 0.55;
                float mod = (float) (0.28 + 0.72 * Math.abs(Math.sin(phase)));
                float bh = Math.max(h * 0.08f, maxBh * mod * (0.25f + energy * 1.15f));
                float bx = startX + i * spacing;
                RectF r = new RectF(bx - bw * 0.5f, cy - bh * 0.5f, bx + bw * 0.5f, cy + bh * 0.5f);
                c.drawRoundRect(r, bw * 0.5f, bw * 0.5f, (i % 2 == 0) ? barPaintA : barPaintB);
            }
        }
    }
}
