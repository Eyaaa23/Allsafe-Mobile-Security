# CI and source evidence

The delivery uses the debug APKs from [GitHub Actions run 48175641037](https://github.com/KHULA-SH/Allsafe-mobile-project/actions/runs/48175641037). It built original revision `c7329155cbbd0a2079a48bbfcaa23a6666899ee9` and hardened revision `b503402d96809daf87ee395bdd3c93e414b92e11`. The run recorded **16/16 passed**, comprising six existing original checks, eight existing hardened checks and two new hardened-only checks. The independent static login comparison also passed. [CI check results](CI_CHECKS.tsv) · [Static output](baseline/login-source-check.json)

| Evidence | Observed result |
| --- | --- |
| Logcat and UI | Both dummy markers appeared once in the original log. Neither appeared in the hardened log. Repeated hardened submissions cleared the field and showed a generic confirmation. |
| Preferences | The original form wrote two dummy credential values. After the signed in-place update, the XML and in-memory preferences lacked both legacy keys and retained the unrelated setting. The hardened form kept the file free of those keys after successful validation. |
| Login | The hardened UI rejected the wrong password, accepted valid credentials, and displayed only a generic result. A dummy account name containing an apostrophe and two hyphens was rejected with the wrong password and accepted with the correct one. |
| Provider | The Allsafe process passed dummy note CRUD. The differently signed helper ran as UID 10194 while Allsafe ran as UID 10192. Its read request received `SecurityException`. |
| Signing and APK identity | The APK pair and the in-app instrumenter shared the same certificate. The helper certificate differed. SHA-256 of both downloaded APKs matched the CI manifest. |

The emulator ran Android 14 (API 34), x86_64, with airplane mode on and Wi-Fi and mobile data off. The original punctuation case and the original cross-UID case are **non testé**. Original SQL structure and provider export are supported by the [baseline source and manifest inspection](baseline/README.md).

## Files and runs

The [course ZIP](https://github.com/KHULA-SH/Allsafe-mobile-project/releases/tag/allsafe-course-delivery) retains the main logs and instrumentation outputs under `docs/evidence/ci-run/` alongside the verified APKs.

- [APK revision and SHA-256 manifest](APK_MANIFEST.tsv) for the exact delivery binaries.
- [Build logs, Logcat, signing checks, XML snapshots and instrumentation output](https://github.com/KHULA-SH/Allsafe-mobile-project/actions/runs/48175641037/artifacts/16225520787) in the original CI evidence artifact.
- [Both tested APKs and the run manifest](https://github.com/KHULA-SH/Allsafe-mobile-project/actions/runs/48175641037/artifacts/16224966255) in the CI build artifact.
- [Stage 1 regression](https://github.com/KHULA-SH/Allsafe-mobile-project/actions/runs/48175075738) passed all 14 existing checks. [Manual original-only dispatch](https://github.com/KHULA-SH/Allsafe-mobile-project/actions/runs/48175252007) built the original successfully with the emulator steps skipped by design.

<img src="ci-emulator-api34.png" alt="Android 14 launcher captured after the hardened CI checks" height="300">

*CI emulator launcher after the hardened checks. Allsafe's main window retains `FLAG_SECURE`. The instrumenter and Logcat supply the functional evidence.*
