# Allsafe: additional hardening demonstrations (fixes 5-8)

This branch adds four deliberately scoped remediations to the four earlier fixes.
The original vulnerable application is pinned at `c7329155cbbd0a2079a48bbfcaa23a6666899ee9`.
These changes do **not** claim that every Allsafe challenge is secure.

## 5. WebView (MASVS-PLATFORM)
- **Before:** `VulnerableWebView.java` enabled JavaScript and file access, accepted arbitrary URLs, and interpreted entered HTML.
- **After:** JavaScript, file/content access and mixed HTTP content are disabled; only `https://developer.android.com` (port 443/default, no URL userinfo) may load. Other schemes/hosts are refused. Non-URL text is HTML-escaped before display.
- **Demo:** The original can execute `<script>alert('Allsafe demo')</script>`. Enter the same text in the hardened screen: it displays literally, without a dialog. Also try `file:///etc/hosts` (blocked), `http://example.com` (blocked), and `https://developer.android.com` (permitted). A remote page may still render differently if offline.

## 6. Broadcast receiver and note handling (MASVS-PLATFORM / MASVS-NETWORK)
- **Before:** An exported receiver accepted a caller-controlled `server` extra; the app broadcast notes to all matching receivers and sent note data and a hardcoded token to an HTTP endpoint, logging the URL.
- **After:** The receiver is non-exported, and the sender uses an explicit same-app Intent. It accepts only a bounded note and saves it via the app's existing private `DataProvider`; it neither sends data over HTTP nor logs notes or tokens.
- **Demo:** In the original, save a *dummy* note and explain the discovered-receiver data exposure and HTTP request in the source. In the hardened version, save a dummy note and compare the manifest and source. A separate UID helper is the rigorous way to prove cross-app broadcast isolation; a shell broadcast alone is not the same as a third-party app.
- The note persists in the app's local SQLite database; this is a deliberately offline replacement for the original outbound network feature.

## 7. Audio recording service (MASVS-PLATFORM / MASVS-STORAGE)
- **Before:** `RecorderService` was exported; audio was saved to the public Downloads directory, and `START_STICKY` could restart the service.
- **After:** Service is non-exported and `START_NOT_STICKY`; microphone permission is checked; recording lasts at most ten seconds and saves an `.m4a` file in the app-private `files/recordings` directory. No storage permission is needed for this directory.
- **Demo:** Confirm that starting recording from the app still prompts for microphone permission and starts recording. After it finishes, run:
  ```powershell
  adb exec-out run-as infosecadventures.allsafe ls files/recordings
  ```
  The directory is under the app's private storage, not public Downloads. A separate UID app is the preferred test for external service access. Android background microphone restrictions can also affect this demonstration.

## 8. Cryptography (MASVS-CRYPTO)
- **Before:** Hardcoded AES key and ECB mode, MD5 digest, `java.util.Random`, and unsafe conversion of raw ciphertext into a Java String.
- **After:** Android Keystore AES-256-GCM generates an authenticated ciphertext with a fresh 12-byte IV. The output is Base64(IV || ciphertext || tag) and is decryptable with the same app Keystore key. The hash button demonstrates SHA-256 for *non-password* data; the random button uses `SecureRandom`.
- **Demo:** Enter a dummy phrase and press Encrypt twice: ciphertexts should differ. The same phrase produces the same SHA-256 digest, as expected; SHA-256 alone is **not** appropriate for password storage. A new install/clear-app-data removes the key, so old ciphertext cannot necessarily be decrypted.

## Test and delivery workflow
1. The teammate demonstrates exploits on the **unmodified original** APK; don't use real credentials or notes.
2. The hardened developer uses Android Studio + the existing Android 14/API 34 emulator to install the secured APK and demonstrate blocked/changed behavior.
3. Build from the new branch with `./gradlew :app:assembleDebug` (PowerShell: `.\\gradlew.bat :app:assembleDebug`). Use the existing Java 18 configuration.
4. Let the GitHub Actions regression workflow verify compilation and the four previously protected scenarios, plus hardened-only WebView, internal note delivery/component metadata, and AES-GCM authentication scenarios.
5. Test each of the four new screens manually and record source/manifest changes, successful normal operations and denied malicious operations.
6. The app still includes other intentionally vulnerable challenges. This project establishes these **eight scoped fixes**, not complete app security.

> The `main` branch is intentionally unchanged pending review. The Android build/emulator have to pass before the fixes are counted as fully verified.
