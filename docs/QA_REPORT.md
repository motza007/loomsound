# LoomSound — Release Verification & QA Report (`docs/QA_REPORT.md`)

- **App ID:** `com.pmdeveloper.loomsound` (v1.0.0, `targetSdk 36`)
- **Signing Keystore:** `loomsound-release-upload.jks` (`alias: upload_key`, SHA-256 `63:AF:AA:A7:3F:EC:66:C4:DF:F6:F0:12:67:62:8A:18:4B:77:47:04:9C:66:31:1A:14:3B:42:C9:16:26:45:82`)

## Checks & Measured Results
1. **Pure-Java Unit Suite (`HostLoomDspTest`):** `4 / 4 PASSED` (procedural 6-channel DSP synthesizer bounded non-silent PCM, zero-gain silence check, 2-layer free vs 6-layer Pro gate, smooth 60s fade curve & countdown formatter).
2. **Release Build & Verification (`gradle.bat assembleRelease bundleRelease`):**
   - `BUILD SUCCESSFUL` in 1m 49s (R8 minified + resource shrinking + Google Play Billing `8.0.0` `ProductType.INAPP` + AdMob Rewarded + UMP + `AudioTrack` procedural DSP + `ic_app_logo_3d` + adaptive mipmaps).
   - `release_out/loomsound-release.aab`: 4,123,278 bytes (`jarsigner -verify` exit 0).
   - `release_out/loomsound-release.apk`: 2,333,691 bytes (`zipalign -c -P 16 4` exit 0, `apksigner verify` exit 0).
3. **Real-Device Install & Launch Check (`220333QAG`, `adb-fae1903e-lAK3vV._adb-tls-connect._tcp`):**
   - Verified cold install & launch via `adb install -r` + `am start` with zero fatal `logcat` errors.
4. **Visual Assets Inspection:** Inspected [icon_512.png](file:///C:/Users/pmand/Documents/Codex/loomsound/playstore_assets/icon_512.png) and [screen_01_en.png](file:///C:/Users/pmand/Documents/Codex/loomsound/playstore_assets/screen_01_en.png) — twilight indigo glass icon with crescent + wave arcs (zero text/digits) and dark-first channel mixer UI.
