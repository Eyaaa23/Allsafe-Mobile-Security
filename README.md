# Allsafe · Android security hardening

[![Allsafe security regression](https://github.com/Eyaaa23/Allsafe-Mobile-Security/actions/workflows/security-regression.yml/badge.svg?branch=main)](https://github.com/Eyaaa23/Allsafe-Mobile-Security/actions/workflows/security-regression.yml)

**Mobile security coursework · Mid-November to December 10, 2026**

This two-person course project covers **eight security fixes** in [Allsafe](https://github.com/t0thkr1s/allsafe-android), an Android training app. The goal was to check that each change protects the intended data while preserving the app’s legitimate behavior.

[Successful Android 14 run on main](https://github.com/Eyaaa23/Allsafe-Mobile-Security/actions/runs/48655217475) · [Regression workflow](.github/workflows/security-regression.yml) · [Test code](tests/) · [Build instructions](#windows-quick-start)

## How we checked the fixes

- **Private notes.** The app must still be able to create, read, edit and delete its own notes. A separate test app with a different signing key must be denied access to the notes provider.
- **App upgrades.** An in-place upgrade must remove the two legacy credential entries and preserve an unrelated preference. This catches a migration that simply wipes all settings.
- **Authenticated encryption.** The tests check that encrypting the same input twice produces different ciphertexts, that a valid message decrypts and that modified ciphertext is rejected.

The [CI workflow](.github/workflows/security-regression.yml) builds the [pinned upstream revision](https://github.com/t0thkr1s/allsafe-android/commit/c7329155cbbd0a2079a48bbfcaa23a6666899ee9) and the modified app, then runs [emulator checks](scripts/ci-regression.sh). The [source checks](scripts/check-additional-hardening.py) supplement the runtime tests. The table below identifies checks that still require manual review.

## Security scope

| Finding and source | OWASP MASVS v2.1.0 control | Fix | Validation |
| --- | --- | --- | --- |
| Submitted input exposed in Logcat. `InsecureLogging.java` | [MASVS-STORAGE-2](https://mas.owasp.org/MASVS/controls/MASVS-STORAGE-2/) | Remove the log call, clear the input and show a generic confirmation. | Repeated dummy submissions and Logcat comparison. |
| Credentials persisted in plaintext. `InsecureSharedPreferences.java` | [MASVS-STORAGE-1](https://mas.owasp.org/MASVS/controls/MASVS-STORAGE-1/) | Validate in memory and remove only the legacy keys in the `Application` startup path. | Form checks and a signed in-place upgrade with an unrelated preference preserved. |
| Login concatenated untrusted input and displayed stored hashes. `SQLInjection.kt` | [MASVS-CODE-4](https://mas.owasp.org/MASVS/controls/MASVS-CODE-4/) | Bind both arguments, select a constant and display only the login outcome. | Static comparison and hardened login checks with normal and punctuation-bearing dummy account names. |
| The notes provider was exported without a permission. `AndroidManifest.xml` | [MASVS-PLATFORM-1](https://mas.owasp.org/MASVS/controls/MASVS-PLATFORM-1/) | Make the provider private to the app. | Static manifest comparison, same-UID CRUD and hardened-only denial from a differently signed helper. |
| Untrusted WebView executed user HTML and JavaScript. `VulnerableWebView.java` | [MASVS-PLATFORM-2](https://mas.owasp.org/MASVS/controls/MASVS-PLATFORM-2/) | Disable JavaScript, file access and content access, escape raw HTML, restrict the allowed HTTPS host. | Source and hardened emulator checks, plus a manual before-and-after comparison. |
| Exported note receiver could leak notes via insecure broadcasts and HTTP. `NoteReceiver.java`, `InsecureBroadcastReceiver.java` | [MASVS-PLATFORM-1](https://mas.owasp.org/MASVS/controls/MASVS-PLATFORM-1/) / MASVS-NETWORK-1 | Private explicit in-app broadcast and bounded local note storage. The receiver no longer uses HTTP or a token. | Manifest/source checks and offline SQLite persistence test. |
| Recording service exported, audio written to public Downloads. `RecorderService.java` | [MASVS-PLATFORM-1](https://mas.owasp.org/MASVS/controls/MASVS-PLATFORM-1/) / MASVS-STORAGE-1 | Private non-sticky service, microphone permission check, app-private `.m4a` recordings. | Component metadata check and manual recording test. |
| Weak encryption and random values. `WeakCryptography.java` | [MASVS-CRYPTO-1](https://mas.owasp.org/MASVS/controls/MASVS-CRYPTO-1/) / [MASVS-CRYPTO-2](https://mas.owasp.org/MASVS/controls/MASVS-CRYPTO-2/) | Android Keystore AES-GCM with fresh IV, `SecureRandom`, SHA-256 general-purpose digest. | Ciphertext uniqueness, decryption and tamper-detection emulator checks. |

## Evidence and project history

We developed the changes locally and committed them in batches from December 8 to 10. Earlier commits belong to the upstream Allsafe project.

The [expanded regression run](https://github.com/Eyaaa23/Allsafe-Mobile-Security/actions/runs/48655217475) passed on commit [46273da](https://github.com/Eyaaa23/Allsafe-Mobile-Security/commit/46273dac7f925f447e7227472877f41b4c58bdd3). See the [additional hardening guide](docs/security-hardening-5-to-8.md) for the second set of changes.

The [original evidence index](docs/evidence/README.md) records **16 passing emulator checks for the first four fixes**. The [initial MASVS mapping](docs/MASVS.md) and [French course materials](docs/deliverables/) also cover that earlier scope.

## Repository

| Location | Contents |
| --- | --- |
| `app/` | Allsafe source, layouts, manifest and native build configuration |
| `tests/` | Platform instrumentation and the separate provider test app |
| `scripts/` | Build and test orchestration used by CI |
| `.github/workflows/` | Original Android workflow and the course regression workflow |
| `docs/` | Test evidence, control mappings and earlier course materials |
| `screenshots/` | Images inherited from upstream |

## Windows quick start

Use Android Studio or the Android SDK command-line tools with JDK 18, SDK 35, Build Tools 35.0.0, platform-tools, NDK 25.1.8937393 and CMake 3.22.1. The checked-in wrapper uses Gradle 8.11.1 with Android Gradle Plugin 8.9.0. From the repository root in PowerShell, build and install on a fresh, offline Android emulator.

```powershell
.\gradlew.bat :app:assembleDebug
adb install app\build\outputs\apk\debug\app-debug.apk
```

## Scope and limitations

Use dummy data on a disposable offline emulator. Allsafe intentionally includes insecure exercises outside the eight changes above. The demonstration login still uses the original MD5 fixture. The query and display changes do not address password storage. The tests cover selected local behaviors on Android 14, and several checks run only against the modified app.

## License and attribution

The preserved upstream [LICENSE](LICENSE) contains the Apache License 2.0. The pinned upstream README describes GPLv3, which conflicts with the license file and GitHub's upstream license metadata. This repository retains the original license text and credits the upstream Allsafe project and contributors. [Pinned upstream license](https://github.com/t0thkr1s/allsafe-android/blob/c7329155cbbd0a2079a48bbfcaa23a6666899ee9/LICENSE)
