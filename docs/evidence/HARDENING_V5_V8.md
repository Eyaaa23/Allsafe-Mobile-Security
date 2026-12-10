# Additional Android hardening (V5–V8)

This branch extends the original four scoped fixes in \`main\`. It is a course
demonstration, **not** a whole-app security assessment.

## V5 — WebView (MASVS-PLATFORM-2)

**Before:** User-controlled HTML was interpreted inside a JavaScript-enabled
WebView, with local file access permitted.

**After:** JavaScript, file/content access, and mixed content are disabled.
Only HTTPS URLs are loaded; other content is escaped and displayed literally.
Unsupported schemes are rejected. This demo intentionally does not execute
user-supplied HTML anymore.

**Manual check:** Open *Vulnerable WebView*, enter
\`<script>alert('XSS')</script>\`, tap Execute; the tag is displayed as text,
and no alert runs. A \`file:///etc/hosts\` URL is rejected.

## V6 — Broadcast receiver (MASVS-PLATFORM-1, MASVS-STORAGE-2)

**Before:** An exported note receiver accepted arbitrary broadcasts; the sender
enumerated receivers and sent the note to each, while the receiver could leak
notes and an embedded token through an HTTP query string and Logcat.

**After:** The receiver is non-exported; the sender targets that receiver
explicitly; notes are bounded, appended to an app-private file, and never
transmitted or logged. The notification shows only a generic confirmation.

**Manual check:** Save a dummy note using the UI. The app-private file is
\`files/allsafe-notes.txt\` (check using \`adb exec-out run-as
infosecadventures.allsafe cat files/allsafe-notes.txt\` on a debuggable build).
An external \`adb shell am broadcast -n
infosecadventures.allsafe/.challenges.NoteReceiver -a
infosecadventures.allsafe.action.PROCESS_NOTE --es note external_test\`
should be denied by Android; verify the file was not changed.

## V7 — Recording service (MASVS-PLATFORM-1, MASVS-STORAGE-1)

**Before:** RecorderService was exported and recorded to public Downloads.

**After:** It is non-exported, microphone permission is checked, recordings go
to the app-specific Music directory as .m4a, and the recorder stops at ten
seconds and releases resources.

**Manual check:** With permission granted, use *Insecure Service* to start a
recording. Check for the output in the app-specific Music directory. Try
\`adb shell am startservice -n
infosecadventures.allsafe/.challenges.RecorderService\` from the shell;
Android should deny this exported-component boundary. Android microphone
and background-execution restrictions can also influence outcomes—verify
them separately.

## V8 — Weak cryptography (MASVS-CRYPTO-1/2)

**Before:** AES/ECB used a hardcoded key and returned malformed ciphertext
text; MD5 and java.util.Random were used.

**After:** AES/GCM/NoPadding uses an app-specific Android Keystore key with a
fresh random nonce and a 128-bit authentication tag. The Base64 output is
IV (12 bytes) followed by ciphertext and tag. A decrypt() helper is provided
for round-trip and tamper tests. SHA-256 replaces the old demonstration MD5
digest, **only for non-password data**; SecureRandom replaces Random.

**Manual check:** Encrypt the same dummy text twice: the resulting Base64
strings should differ. Round-trip and tamper detection require calling the
decrypt helper in an Android test. This is not a password hashing solution.

## Test status

These are proposed local verification steps, *not* assertions that they have
already passed on Windows or in an emulator. The pre-existing CI regression
checks focus on V1–V4. They must not be represented as dynamic proof for V5–V8.
The saved original/hardened comparison must keep APK provenance and signing
identity explicit. No real secrets or sensitive notes should be used.

### Files touched

- \`VulnerableWebView.java\`
- \`InsecureBroadcastReceiver.java\`, \`NoteReceiver.java\`
- \`InsecureService.java\`, \`RecorderService.java\`
- \`WeakCryptography.java\`
- \`AndroidManifest.xml\`

The visible challenge briefing text still describes the *original* training
scenario. For the oral defense, use the before/after source and the actual test
results, not those inherited headings, as evidence of the fix.
