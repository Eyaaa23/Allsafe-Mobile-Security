# Allsafe mobile hardening

[![Allsafe security regression](https://github.com/KHULA-SH/Allsafe-mobile-project/actions/workflows/security-regression.yml/badge.svg?branch=main)](https://github.com/KHULA-SH/Allsafe-mobile-project/actions/workflows/security-regression.yml)

A defensive Android mini-project for **Sécurité mobile**, **S5 SITCN**, at **ENSIASD Taroudant**. The project team is **Aya HAMIDI** and **Khaoula SHISSAH**.

Allsafe is an open-source training app from [t0thkr1s/allsafe-android](https://github.com/t0thkr1s/allsafe-android). This project reviews and validates four scoped changes to that app. The starting point is the [pinned upstream revision](https://github.com/t0thkr1s/allsafe-android/commit/c7329155cbbd0a2079a48bbfcaa23a6666899ee9).

## Architecture

The Android app uses a Kotlin activity with a navigation drawer and Java/Kotlin challenge fragments. The reviewed paths use Android's Logcat, private SharedPreferences, a local SQLite login table, and an Android ContentProvider backed by a separate SQLite notes database. The course checks use platform instrumentation and a second APK signed independently to verify the OS permission boundary.

<img src="screenshots/screenshot1.png" alt="Allsafe upstream navigation drawer showing the challenge list" height="300"> <img src="docs/evidence/ci-emulator-api34.png" alt="Android 14 emulator launcher after the hardened checks" height="300">

*Left, the Allsafe challenge menu from the pinned upstream source. Right, the launcher after the hardened CI checks.*

## Security scope

| Finding and source | OWASP MASVS v2.1.0 control | Fix | Validation |
| --- | --- | --- | --- |
| Submitted input exposed in Logcat. `InsecureLogging.java` | [MASVS-STORAGE-2](https://mas.owasp.org/MASVS/controls/MASVS-STORAGE-2/) | Remove the log call, clear the input and show a generic confirmation. | Repeated dummy submissions and Logcat comparison. |
| Credentials persisted in plaintext. `InsecureSharedPreferences.java` | [MASVS-STORAGE-1](https://mas.owasp.org/MASVS/controls/MASVS-STORAGE-1/) | Validate in memory and remove only the legacy keys in the `Application` startup path. | Form checks and a signed in-place upgrade with an unrelated preference preserved. |
| Login concatenated untrusted input and displayed stored hashes. `SQLInjection.kt` | [MASVS-CODE-4](https://mas.owasp.org/MASVS/controls/MASVS-CODE-4/) | Bind both arguments, select a constant and display only the login outcome. | Static comparison and hardened login checks with normal and punctuation-bearing dummy account names. |
| The notes provider was exported without a permission. `AndroidManifest.xml` | [MASVS-PLATFORM-1](https://mas.owasp.org/MASVS/controls/MASVS-PLATFORM-1/) | Make the provider private to the app. | Static manifest comparison, same-UID CRUD and hardened-only denial from a differently signed helper. |

The [measured CI run](https://github.com/KHULA-SH/Allsafe-mobile-project/actions/runs/48175641037) passed 16 emulator checks, including the 14 existing checks. See the [evidence index](docs/evidence/README.md) for observed results and the [MASVS crosswalk](docs/MASVS.md) for the assignment's V1–V8 terminology.

## Repository

| Location | Contents |
| --- | --- |
| `app/` | Allsafe source, layouts, manifest and native build configuration |
| `tests/` | Platform instrumentation and the separate provider test app |
| `scripts/` | Build and test orchestration used by CI |
| `.github/workflows/` | Original Android workflow and the course regression workflow |
| `docs/` | Assignment audit, evidence, report and presentation |
| `screenshots/` | Images inherited from upstream |

The course workflow runs on pushes to `main` and `allsafe-hardening` and supports manual dispatch. It builds the pinned original first and publishes the debug APK pair and its revision/SHA-256 manifest as CI artifacts. Download both builds from the same run for an in-place upgrade. [GitHub Actions](https://github.com/KHULA-SH/Allsafe-mobile-project/actions/workflows/security-regression.yml)

## Course deliverables

- French report in [Word](docs/deliverables/Rapport-Allsafe.docx) and [PDF](docs/deliverables/Rapport-Allsafe.pdf).
- French presentation in [PowerPoint](docs/deliverables/Soutenance-Allsafe.pptx) and [PDF](docs/deliverables/Soutenance-Allsafe.pdf), with speaker notes on all eight slides.
- [Assignment audit](docs/REQUIREMENTS_AUDIT.md), [final compliance check](docs/COMPLIANCE.md), [proposed team plan](docs/TEAM_PLAN.md), and [personal reflection review](docs/REFLECTIONS_REVIEW.md).

[Download the course ZIP with both tested APKs and the evidence](https://github.com/KHULA-SH/Allsafe-mobile-project/releases/tag/allsafe-course-delivery).

## Windows quick start

Use Android Studio or the Android SDK command-line tools with JDK 18, SDK 35, Build Tools 35.0.0, platform-tools, NDK 25.1.8937393 and CMake 3.22.1. The checked-in wrapper uses Gradle 8.11.1 with Android Gradle Plugin 8.9.0. From the repository root in PowerShell, build and install on a fresh, offline Android emulator.

```powershell
.\gradlew.bat :app:assembleDebug
adb install app\build\outputs\apk\debug\app-debug.apk
```

## Limitations and educational use

The tests cover local behavior on the Android 14 CI emulator. The punctuation and external-provider checks run only against the hardened APK. The demo login retains its existing MD5 hashes to isolate the SQL and UI fixes. Other intentionally insecure modules remain out of scope, including the remote challenges. Use dummy data on a disposable offline emulator.

## License and attribution

The preserved upstream [LICENSE](LICENSE) contains the Apache License 2.0. The pinned upstream README describes GPLv3, which conflicts with the license file and GitHub's upstream license metadata. This repository retains the original license text and credits the upstream Allsafe project and contributors. [Pinned upstream license](https://github.com/t0thkr1s/allsafe-android/blob/c7329155cbbd0a2079a48bbfcaa23a6666899ee9/LICENSE)
