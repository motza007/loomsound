package com.pmdeveloper.loomsound;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class LoomTheme {

    public final boolean dark;
    public final int surfaceBg;
    public final int frostedCard;
    public final int pillBg;
    public final int rimColor;
    public final int ink;
    public final int muted;
    public final int accentStart;
    public final int accentEnd;
    public final int accentLip;
    public final int neutralStart;
    public final int neutralEnd;
    public final int neutralLip;
    public final int cyanAccent;

    public LoomTheme(boolean dark) {
        this.dark = dark;
        if (dark) {
            surfaceBg = 0xFF0B1022;
            frostedCard = 0xD6141B36;
            pillBg = 0xCC1E2952;
            rimColor = 0x2694A3B8;
            ink = 0xFFF0F9FF;
            muted = 0xFF94A3B8;
            accentStart = 0xFF4F46E5;
            accentEnd = 0xFF4338CA;
            accentLip = 0xFF312E81;
            neutralStart = 0xFF1E2952;
            neutralEnd = 0xFF151E3D;
            neutralLip = 0xFF0A0F24;
            cyanAccent = 0xFF38BDF8;
        } else {
            surfaceBg = 0xFFEFF4FF;
            frostedCard = 0xDAFFFFFF;
            pillBg = 0xEAFFFFFF;
            rimColor = 0xFFFFFFFF;
            ink = 0xFF0F172A;
            muted = 0xFF475569;
            accentStart = 0xFF4F46E5;
            accentEnd = 0xFF4338CA;
            accentLip = 0xFF312E81;
            neutralStart = 0xFFFFFFFF;
            neutralEnd = 0xFFE8EEFF;
            neutralLip = 0xFFC7D2FE;
            cyanAccent = 0xFF0284C7;
        }
    }

    public static int dp(Context ctx, float dp) {
        return Math.round(dp * ctx.getResources().getDisplayMetrics().density);
    }

    public Drawable cardDrawable(Context ctx, float radiusDp) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(dp(ctx, radiusDp));
        d.setColor(frostedCard);
        d.setStroke(dp(ctx, 1f), rimColor);
        return d;
    }

    public Drawable satinSlabDrawable(Context ctx, boolean primary, float radiusDp) {
        int r = dp(ctx, radiusDp);
        int lipPx = dp(ctx, 2f);

        GradientDrawable lip = new GradientDrawable();
        lip.setShape(GradientDrawable.RECTANGLE);
        lip.setCornerRadius(r);
        lip.setColor(primary ? accentLip : neutralLip);

        GradientDrawable face = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{primary ? accentStart : neutralStart, primary ? accentEnd : neutralEnd}
        );
        face.setShape(GradientDrawable.RECTANGLE);
        face.setCornerRadius(r);
        face.setStroke(dp(ctx, 0.75f), primary ? 0x33FFFFFF : (dark ? 0x24FFFFFF : 0xCCFFFFFF));

        LayerDrawable layers = new LayerDrawable(new Drawable[]{lip, face});
        layers.setLayerInset(1, 0, 0, 0, lipPx);
        return layers;
    }

    public Drawable pillDrawable(Context ctx, boolean active) {
        if (active) return satinSlabDrawable(ctx, true, 20f);
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.RECTANGLE);
        d.setCornerRadius(dp(ctx, 20f));
        d.setColor(pillBg);
        d.setStroke(dp(ctx, 0.75f), rimColor);
        return d;
    }

    public LinearLayout buildSatinButton(Context ctx, int iconRes, String label, boolean primary) {
        LinearLayout btn = new LinearLayout(ctx);
        btn.setOrientation(LinearLayout.HORIZONTAL);
        btn.setGravity(Gravity.CENTER);
        btn.setBackground(satinSlabDrawable(ctx, primary, 14f));
        int pxH = dp(ctx, 10f);
        int pxV = dp(ctx, 10f);
        btn.setPadding(pxH, pxV, pxH, pxV + dp(ctx, 1.5f));
        btn.setMinimumHeight(dp(ctx, 48f));
        btn.setClickable(true);
        btn.setFocusable(true);

        int fg = primary ? Color.WHITE : ink;
        if (iconRes != 0) {
            ImageView iv = new ImageView(ctx);
            iv.setImageResource(iconRes);
            iv.setColorFilter(fg);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(ctx, 17f), dp(ctx, 17f));
            lp.rightMargin = dp(ctx, 6f);
            btn.addView(iv, lp);
        }

        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(fg);
        tv.setTextSize(13f);
        tv.setMaxLines(1);
        tv.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL));
        btn.addView(tv);
        return btn;
    }
}
