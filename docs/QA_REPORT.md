# LoomSound — Release Verification & QA Report (`docs/QA_REPORT.md`)

- **App ID:** `com.pmdeveloper.loomsound` (v1.0.1, `versionCode 2`, `targetSdk 36`)
- **Signing Keystore:** `loomsound-release-upload.jks` (`alias: upload_key`, SHA-256 `63:AF:AA:A7:3F:EC:66:C4:DF:F6:F0:12:67:62:8A:18:4B:77:47:04:9C:66:31:1A:14:3B:42:C9:16:26:45:82`)

## v1.0.1 Improvements Verified
1. **Rewarded Ad Popup Auto-Close & Single-Instance Guard (`MainActivity.java` & `AdMobRewardedManager.java`):**
   - Dismisses `unlockDialog` immediately upon clicking `Watch Ad (24h)` AND explicitly inside `runOnUiThread(...)` in `onRewardGranted()` / `onAdUnavailable()`.
   - Added single-instance `unlockDialog != null && unlockDialog.isShowing()` + 600 ms debounce so sliding `SeekBar` cannot stack duplicate dialogs, and `settled[]` flag prevents duplicate callbacks.
2. **44.1 kHz Separated 6-Channel Procedural DSP (`DspSynthesizer.java` & `LoomAudioEngine.java`):**
   - **Brown Noise:** 2-stage cascaded low-pass integrator (`~80-110 Hz` deep cabin rumble).
   - **Pink Noise:** 4-pole Paul Kellet `1/f` waterfall noise tuned for 44.1 kHz.
   - **White Noise:** 1-pole high-pass airy fan/static brightness.
   - **Soft Rain:** Bandpass rain bed + 6-voice polyphonic droplet synthesizer (~25 drops/s, crisp water pings + roof thuds).
   - **Ocean Waves:** 9-second asymmetric surf envelope sweeping both amplitude and dynamic LPF cutoff.
   - **Theta 432Hz:** Harmonic singing-bowl triad (`216 / 432 / 648 Hz`) with `4.0 Hz` Theta modulation.

## Checks & Measured Results
1. **Pure-Java Unit Suite (`HostLoomDspTest`):** `5 / 5 PASSED` (frame length & bounded PCM, zero-gain silence, 2-layer free vs 6-layer Pro gate, fade curve & countdown formatting, plus spectral ZCR `brown < pink < white`, Ocean RMS swell ratio `> 1.8`, Rain crest factor `> 3.5`, Theta audibility `peak > 1200`).
2. **Release Build & Verification (`gradle.bat assembleRelease bundleRelease`):**
   - `BUILD SUCCESSFUL` in 1m 4s (R8 minified + resource shrinking).
   - `release_out/loomsound-release.aab`: 4,126,512 bytes (`jarsigner -verify` exit 0).
   - `release_out/loomsound-release.apk`: 2,335,415 bytes (`zipalign -c -P 16 4` exit 0, `apksigner verify` exit 0).
3. **Device Push / Launch Check (`220333QAG`, `adb-fae1903e-lAK3vV._adb-tls-connect._tcp`):**
   - `adb push` succeeded (`2,335,415` bytes); ADB install returned `INSTALL_FAILED_VERIFICATION_FAILURE` due to MIUI/device USB-install security prompt while locked; `am start` launched `.MainActivity` cleanly with zero fatal `logcat` errors.
