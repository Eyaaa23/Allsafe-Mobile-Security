#!/usr/bin/env python3
"""Small source-level guardrails for fixes 5-8; runtime tests remain necessary."""
from pathlib import Path

root = Path(__file__).resolve().parents[1]
source = root / "app/src/main/java/infosecadventures/allsafe/challenges"
manifest = (root / "app/src/main/AndroidManifest.xml").read_text(encoding="utf-8")
web = (source / "VulnerableWebView.java").read_text(encoding="utf-8")
broadcast = (source / "InsecureBroadcastReceiver.java").read_text(encoding="utf-8")
receiver = (source / "NoteReceiver.java").read_text(encoding="utf-8")
recorder = (source / "RecorderService.java").read_text(encoding="utf-8")
crypt = (source / "WeakCryptography.java").read_text(encoding="utf-8")

checks = {
    "WebView disables JS/file/content access": all(x in web for x in (
        "setJavaScriptEnabled(false)", "setAllowFileAccess(false)",
        "setAllowContentAccess(false)", "TextUtils.htmlEncode(input)",
        "setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW)"
    )),
    "WebView restricts the HTTPS destination": (
        '"https".equalsIgnoreCase(uri.getScheme())' in web
        and 'TRUSTED_HOST.equalsIgnoreCase(uri.getHost())' in web
    ),
    "Receiver and service are not exported": all(x in manifest for x in (
        'android:name=".challenges.NoteReceiver"\n            android:exported="false"',
        'android:name=".challenges.RecorderService"\n            android:enabled="true"\n            android:exported="false"'
    )),
    "Notes use an explicit internal receiver": (
        "new Intent(requireContext(), NoteReceiver.class)" in broadcast
        and "queryBroadcastReceivers" not in broadcast
        and "getContentResolver().insert(NOTES_URI, values)" in receiver
        and "HttpUrl" not in receiver and "auth_token" not in receiver
    ),
    "Recorder uses app-private storage and is not sticky": (
        'new File(getFilesDir(), "recordings")' in recorder
        and "START_NOT_STICKY" in recorder
        and "getExternalStoragePublicDirectory" not in recorder
    ),
    "Cryptography uses randomized authenticated encryption": (
        '"AES/GCM/NoPadding"' in crypt
        and '"AndroidKeyStore"' in crypt
        and "getIV()" in crypt
        and "GCMParameterSpec" in crypt
        and "SecureRandom" in crypt
        and '"AES/ECB/' not in crypt
        and '"MD5"' not in crypt
    ),
}

for name, ok in checks.items():
    print(("PASS" if ok else "FAIL") + ": " + name)

if not all(checks.values()):
    raise SystemExit(1)
