# Pinned original source evidence

The original revision is `c7329155cbbd0a2079a48bbfcaa23a6666899ee9`. The [scoped diff](scoped-source.diff) compares the original code to the hardened source. It covers the three challenge fragments, the startup migration and the manifest. [Pinned tree](https://github.com/t0thkr1s/allsafe-android/tree/c7329155cbbd0a2079a48bbfcaa23a6666899ee9)

| Finding | Source evidence before the fix |
| --- | --- |
| Logs | `InsecureLogging.java` passes the input value to `Log.d` after the IME Done action. |
| Preferences | `InsecureSharedPreferences.java` writes `username` and `password` as strings in the `user` preferences. `MODE_PRIVATE` provides app-sandbox access control. The stored strings are in plaintext. |
| SQL login | `SQLInjection.kt` concatenates the username into SQL, selects all columns, and appends the stored hash to the success response. The original punctuation case is **non testé**. |
| Notes provider | The original `AndroidManifest.xml` exports `.challenges.DataProvider` with no provider, read or write permission. The original cross-UID case is **non testé**. |

The baseline Logcat and preference checks use dummy data. The original build also retains its established normal-login and same-UID provider checks. Those paths give compatibility coverage. The evidence for the original SQL structure and external provider exposure is the code and manifest inspection. [CI evidence](../README.md)
