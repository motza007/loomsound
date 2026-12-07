package com.pmdeveloper.loomsound;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import com.pmdeveloper.loomsound.LoomCanvasViews.LoomBackdropView;
import com.pmdeveloper.loomsound.LoomCanvasViews.WaveVisualizerView;
import com.pmdeveloper.loomsound.SoundModels.SoundChannel;
import com.pmdeveloper.loomsound.SoundModels.SoundPreset;

public class MainActivity extends Activity {

    private LoomTheme theme;
    private boolean isThai;
    private final LoomAudioEngine audioEngine = new LoomAudioEngine();
    private ProEntitlementManager proManager;
    private AdMobRewardedManager adManager;

    private WaveVisualizerView waveView;
    private TextView statusPill;
    private AlertDialog unlockDialog;
    private long lastUnlockPromptMs = 0L;
    private int sleepRemainingSec = -1; // -1 = Continuous

    private final Handler ticker = new Handler(Looper.getMainLooper());
    private final Runnable tickRunnable = new Runnable() {
        @Override
        public void run() {
            if (audioEngine.isPlaying() && sleepRemainingSec > 0) {
                sleepRemainingSec--;
                audioEngine.setMasterFadeGain(LoomCore.fadeGain(sleepRemainingSec, 60));
                if (sleepRemainingSec == 0) {
                    audioEngine.stop();
                    audioEngine.setMasterFadeGain(1f);
                    sleepRemainingSec = -1;
                    rebuildUi();
                    return;
                }
            }
            if (waveView != null) {
                waveView.updateWave(audioEngine.getLastRms(),
                        LoomCore.formatCountdown(sleepRemainingSec, isThai));
            }
            ticker.postDelayed(this, audioEngine.isPlaying() ? 180L : 900L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);

        // Initialize pleasant default Deep Sleep 2-layer mix (Brown 75%, Pink 20%)
        float[] def = SoundPreset.DEEP_SLEEP.levels;
        for (int i = 0; i < def.length; i++) audioEngine.setChannelLevel(i, def[i]);

        adManager = new AdMobRewardedManager(this);
        proManager = new ProEntitlementManager(this, (isPro, price, msg) -> {
            if (msg != null) Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
            refreshTopPill();
        });
        adManager.initAndRequestConsent(this);

        rebuildUi();
    }

    @Override
    protected void onResume() {
        super.onResume();
        ticker.removeCallbacks(tickRunnable);
        ticker.post(tickRunnable);
    }

    @Override
    protected void onPause() {
        ticker.removeCallbacks(tickRunnable);
        super.onPause();
    }

    private void rebuildUi() {
        isThai = AppLang.isThai(this);
        boolean dark = AppLang.isDark(this);
        theme = new LoomTheme(dark);

        Window w = getWindow();
        w.setStatusBarColor(theme.surfaceBg);
        w.setNavigationBarColor(theme.surfaceBg);
        View decor = w.getDecorView();
        int flags = decor.getSystemUiVisibility();
        if (dark) flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        else flags |= View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        decor.setSystemUiVisibility(flags);

        FrameLayout root = new FrameLayout(this);
        root.addView(new LoomBackdropView(this, dark),
                new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        int pad = LoomTheme.dp(this, 14f);
        outer.setPadding(pad, LoomTheme.dp(this, 12f), pad, LoomTheme.dp(this, 12f));

        outer.addView(buildTopBar());
        outer.addView(buildVisualizerCard());
        outer.addView(buildMixerScroll(), new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        outer.addView(buildDock());

        root.addView(outer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);
        refreshTopPill();
    }

    private LinearLayout buildTopBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = LoomTheme.dp(this, 10f);
        bar.setLayoutParams(lp);

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.ic_app_logo_3d);
        LinearLayout.LayoutParams lLp = new LinearLayout.LayoutParams(LoomTheme.dp(this, 36f), LoomTheme.dp(this, 36f));
        lLp.rightMargin = LoomTheme.dp(this, 9f);
        bar.addView(logo, lLp);

        TextView title = new TextView(this);
        title.setText("LoomSound");
        title.setTextColor(theme.ink);
        title.setTextSize(19f);
        title.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
        bar.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        statusPill = new TextView(this);
        statusPill.setTextColor(theme.ink);
        statusPill.setTextSize(11.5f);
        statusPill.setBackground(theme.pillDrawable(this, false));
        statusPill.setPadding(LoomTheme.dp(this, 10f), LoomTheme.dp(this, 5f), LoomTheme.dp(this, 10f), LoomTheme.dp(this, 5f));
        statusPill.setOnClickListener(v -> showUnlockDialog());
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        sLp.rightMargin = LoomTheme.dp(this, 8f);
        bar.addView(statusPill, sLp);

        FrameLayout menuBtn = new FrameLayout(this);
        menuBtn.setBackground(theme.pillDrawable(this, false));
        int sz = LoomTheme.dp(this, 42f);
        ImageView mIc = new ImageView(this);
        mIc.setImageResource(R.drawable.ic_menu);
        mIc.setColorFilter(theme.ink);
        menuBtn.addView(mIc, new FrameLayout.LayoutParams(LoomTheme.dp(this, 22f), LoomTheme.dp(this, 22f), Gravity.CENTER));
        menuBtn.setOnClickListener(this::openOverflowMenu);
        bar.addView(menuBtn, new LinearLayout.LayoutParams(sz, sz));
        return bar;
    }

    private LinearLayout buildVisualizerCard() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(theme.cardDrawable(this, 18f));
        int p = LoomTheme.dp(this, 10f);
        card.setPadding(p, p, p, p);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, LoomTheme.dp(this, 128f));
        lp.bottomMargin = LoomTheme.dp(this, 9f);
        card.setLayoutParams(lp);

        waveView = new WaveVisualizerView(this, theme.dark);
        waveView.updateWave(0f, LoomCore.formatCountdown(sleepRemainingSec, isThai));
        card.addView(waveView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return card;
    }

    private ScrollView buildMixerScroll() {
        ScrollView sv = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);

        float[] snap = audioEngine.getLevelsSnapshot();
        SoundChannel[] channels = SoundChannel.values();
        for (int i = 0; i < channels.length; i++) {
            final int chIdx = i;
            SoundChannel ch = channels[i];

            LinearLayout rowCard = new LinearLayout(this);
            rowCard.setOrientation(LinearLayout.VERTICAL);
            rowCard.setBackground(theme.cardDrawable(this, 14f));
            int cp = LoomTheme.dp(this, 10f);
            rowCard.setPadding(cp, cp, cp, cp);
            LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            cLp.bottomMargin = LoomTheme.dp(this, 7f);
            rowCard.setLayoutParams(cLp);

            LinearLayout hdr = new LinearLayout(this);
            hdr.setOrientation(LinearLayout.HORIZONTAL);
            TextView lbl = new TextView(this);
            lbl.setText(isThai ? ch.labelTh : ch.labelEn);
            lbl.setTextColor(theme.ink);
            lbl.setTextSize(13.5f);
            lbl.setTypeface(android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.BOLD));
            hdr.addView(lbl, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView pctTv = new TextView(this);
            pctTv.setText(Math.round(snap[i] * 100f) + "%");
            pctTv.setTextColor(theme.cyanAccent);
            pctTv.setTextSize(12.5f);
            hdr.addView(pctTv);
            rowCard.addView(hdr);

            SeekBar sb = new SeekBar(this);
            sb.setMax(100);
            sb.setProgress(Math.round(snap[i] * 100f));
            sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                    if (!fromUser) return;
                    float nextVal = progress / 100f;
                    float[] nextSnap = audioEngine.getLevelsSnapshot();
                    nextSnap[chIdx] = nextVal;
                    if (nextVal > 0.02f && LoomCore.exceedsFreeLayers(nextSnap, proManager.hasFull6LayerAccess())) {
                        seekBar.setProgress(0);
                        pctTv.setText("0%");
                        audioEngine.setChannelLevel(chIdx, 0f);
                        showUnlockDialog();
                        return;
                    }
                    audioEngine.setChannelLevel(chIdx, nextVal);
                    pctTv.setText(progress + "%");
                }
                @Override public void onStartTrackingTouch(SeekBar seekBar) {}
                @Override public void onStopTrackingTouch(SeekBar seekBar) {}
            });
            rowCard.addView(sb);
            list.addView(rowCard);
        }
        sv.addView(list);
        return sv;
    }

    private LinearLayout buildDock() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams dLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        dLp.topMargin = LoomTheme.dp(this, 8f);
        row.setLayoutParams(dLp);

        boolean playing = audioEngine.isPlaying();
        LinearLayout playBtn = theme.buildSatinButton(this,
                playing ? R.drawable.ic_pause : R.drawable.ic_play,
                playing ? AppLang.t(isThai, "หยุดเล่น", "Pause")
                        : AppLang.t(isThai, "เปิดมิกซ์", "Play Mix"),
                true);
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.05f);
        lp1.rightMargin = LoomTheme.dp(this, 6f);
        playBtn.setOnClickListener(v -> {
            if (audioEngine.isPlaying()) audioEngine.stop();
            else {
                audioEngine.setMasterFadeGain(1f);
                audioEngine.start();
            }
            rebuildUi();
        });
        row.addView(playBtn, lp1);

        LinearLayout preBtn = theme.buildSatinButton(this, R.drawable.ic_book,
                AppLang.t(isThai, "พรีเซ็ต", "Presets"), false);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f);
        lp2.rightMargin = LoomTheme.dp(this, 6f);
        preBtn.setOnClickListener(v -> openPresetPicker());
        row.addView(preBtn, lp2);

        LinearLayout timerBtn = theme.buildSatinButton(this, R.drawable.ic_timer,
                AppLang.t(isThai, "ตั้งเวลา", "Timer"), false);
        LinearLayout.LayoutParams lp3 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f);
        timerBtn.setOnClickListener(v -> openTimerPicker());
        row.addView(timerBtn, lp3);

        return row;
    }

    private void openPresetPicker() {
        SoundPreset[] presets = SoundPreset.values();
        String[] labels = new String[presets.length];
        for (int i = 0; i < presets.length; i++) {
            String base = isThai ? presets[i].labelTh : presets[i].labelEn;
            labels[i] = presets[i].proOnly ? (base + " [PRO / Ad]") : base;
        }
        new AlertDialog.Builder(this)
                .setTitle(AppLang.t(isThai, "เลือกบรรยากาศเสียง", "Select Soundscape Preset"))
                .setItems(labels, (d, idx) -> {
                    SoundPreset chosen = presets[idx];
                    if (chosen.proOnly && !proManager.hasFull6LayerAccess()) {
                        showUnlockDialog();
                        return;
                    }
                    for (int k = 0; k < chosen.levels.length; k++) {
                        audioEngine.setChannelLevel(k, chosen.levels[k]);
                    }
                    if (!audioEngine.isPlaying()) {
                        audioEngine.setMasterFadeGain(1f);
                        audioEngine.start();
                    }
                    rebuildUi();
                })
                .show();
    }

    private void openTimerPicker() {
        String[] labels = isThai
                ? new String[]{"15 นาที", "30 นาที", "45 นาที", "60 นาที", "เล่นต่อเนื่องทั้งคืน"}
                : new String[]{"15 minutes", "30 minutes", "45 minutes", "60 minutes", "Continuous (All Night)"};
        int[] secs = {900, 1800, 2700, 3600, -1};
        new AlertDialog.Builder(this)
                .setTitle(AppLang.t(isThai, "ตั้งเวลาค่อยๆ หรี่เสียงดับ", "Sleep Fade Timer"))
                .setItems(labels, (d, idx) -> {
                    sleepRemainingSec = secs[idx];
                    audioEngine.setMasterFadeGain(1f);
                    if (waveView != null) {
                        waveView.updateWave(audioEngine.getLastRms(),
                                LoomCore.formatCountdown(sleepRemainingSec, isThai));
                    }
                })
                .show();
    }

    private void openOverflowMenu(View anchor) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenu().add(0, 1, 0, AppLang.t(isThai, "เปลี่ยนภาษา: ไทย / EN", "Language: EN / ไทย"));
        popup.getMenu().add(0, 2, 1, AppLang.t(isThai, "สลับธีม: กลางคืน / สว่าง", "Toggle Dark / Light"));
        popup.getMenu().add(0, 3, 2, AppLang.t(isThai, "ปลดล็อกมิกซ์ 6 ช่อง (" + proManager.getPriceLabel(true) + ")",
                "Unlock 6-Layer Mixer (" + proManager.getPriceLabel(false) + ")"));
        popup.getMenu().add(0, 4, 3, AppLang.t(isThai, "กู้คืนการซื้อ (Restore)", "Restore Purchase"));

        popup.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case 1: AppLang.toggleLang(this); rebuildUi(); return true;
                case 2: AppLang.toggleDark(this); rebuildUi(); return true;
                case 3: showUnlockDialog(); return true;
                case 4: proManager.restorePurchases(true); return true;
                default: return false;
            }
        });
        popup.show();
    }

    private void showUnlockDialog() {
        if (proManager.isPro()) {
            Toast.makeText(this, "LoomSound Pro active", Toast.LENGTH_SHORT).show();
            return;
        }
        if (unlockDialog != null && unlockDialog.isShowing()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastUnlockPromptMs < 600L) {
            return;
        }
        lastUnlockPromptMs = now;
        String price = proManager.getPriceLabel(isThai);
        unlockDialog = new AlertDialog.Builder(this)
                .setTitle(AppLang.t(isThai, "ปลดล็อกมิกซ์เสียง 6 ช่องพร้อมกัน", "Unlock Full 6-Channel Mixer"))
                .setMessage(AppLang.t(isThai,
                        "ฟรีมิกซ์ได้พร้อมกัน 2 ช่อง • ดูโฆษณาสั้นเพื่อมิกซ์ 6 ช่องฟรี 24 ชม. หรือซื้อถาวร " + price + " (ไร้โฆษณารบกวนเวลานอน 100%)",
                        "Free includes 2 active layers • Watch 1 short ad for 24h 6-channel mixing, or unlock forever for " + price))
                .setNegativeButton(AppLang.t(isThai, "ซื้อถาวร " + price, "Unlock Pro " + price),
                        (d, w) -> {
                            d.dismiss();
                            proManager.launchPurchaseFlow(this, isThai);
                        })
                .setPositiveButton(AppLang.t(isThai, "ดูโฆษณา 24 ชม.", "Watch Ad (24h)"), (d, w) -> {
                    d.dismiss();
                    adManager.showRewarded(this, new AdMobRewardedManager.RewardCallback() {
                        @Override
                        public void onRewardGranted() {
                            runOnUiThread(() -> {
                                if (unlockDialog != null && unlockDialog.isShowing()) {
                                    unlockDialog.dismiss();
                                }
                                proManager.grant24hMixerPass();
                                Toast.makeText(MainActivity.this,
                                        AppLang.t(isThai, "ปลดล็อก 6 ช่อง 24 ชม. แล้ว", "6-Layer 24h Pass Active"),
                                        Toast.LENGTH_SHORT).show();
                                refreshTopPill();
                            });
                        }

                        @Override
                        public void onAdUnavailable() {
                            runOnUiThread(() -> {
                                if (unlockDialog != null && unlockDialog.isShowing()) {
                                    unlockDialog.dismiss();
                                }
                                Toast.makeText(MainActivity.this,
                                        AppLang.t(isThai, "โฆษณากำลังโหลด โปรดลองอีกครั้ง", "Ad loading"),
                                        Toast.LENGTH_SHORT).show();
                            });
                        }
                    });
                })
                .create();
        unlockDialog.setOnDismissListener(d -> unlockDialog = null);
        unlockDialog.show();
    }

    private void refreshTopPill() {
        if (statusPill == null) return;
        if (proManager.isPro()) statusPill.setText("PRO 6-CH");
        else if (proManager.hasFull6LayerAccess()) statusPill.setText("24H 6-CH");
        else statusPill.setText(AppLang.t(isThai, "ออฟไลน์ DSP", "Offline DSP"));
    }

    @Override
    protected void onDestroy() {
        ticker.removeCallbacks(tickRunnable);
        audioEngine.stop();
        if (proManager != null) proManager.destroy();
        super.onDestroy();
    }
}
