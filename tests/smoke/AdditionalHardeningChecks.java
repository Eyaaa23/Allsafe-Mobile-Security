package infosecadventures.allsafe.ci;

import android.content.ComponentName;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Base64;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;

final class AdditionalHardeningChecks {
    private static final String PACKAGE = "infosecadventures.allsafe";
    private static final Uri NOTES = Uri.parse(
            "content://infosecadventures.allsafe.dataprovider/note");

    private static void require(boolean condition, String description) {
        if (!condition) {
            throw new AssertionError(description);
        }
    }

    static void verifyComponentsAndNotes(Context context, Bundle results) throws Exception {
        PackageManager pm = context.getPackageManager();
        ComponentName receiverName = new ComponentName(PACKAGE,
                PACKAGE + ".challenges.NoteReceiver");
        ActivityInfo receiver = pm.getReceiverInfo(receiverName,
                PackageManager.ComponentInfoFlags.of(0));
        ServiceInfo service = pm.getServiceInfo(new ComponentName(PACKAGE,
                        PACKAGE + ".challenges.RecorderService"),
                PackageManager.ComponentInfoFlags.of(0));
        require(receiver.enabled && !receiver.exported,
                "NoteReceiver must be active but private");
        require(service.enabled && !service.exported,
                "RecorderService must be active but private");

        String marker = "ci_private_note_" + SystemClock.uptimeMillis();
        Intent internal = new Intent()
                .setComponent(receiverName)
                .setAction("infosecadventures.allsafe.action.PROCESS_NOTE")
                .putExtra("note", marker);
        // Even with Wi-Fi disabled this must save locally without a remote HTTP call.
        context.sendBroadcast(internal);

        ContentResolver resolver = context.getContentResolver();
        String selection = "note = ?";
        String[] args = {marker};
        boolean found = false;
        long deadline = SystemClock.uptimeMillis() + 8000;
        do {
            try (Cursor cursor = resolver.query(NOTES, new String[]{"user", "note"},
                    selection, args, null)) {
                found = cursor != null && cursor.moveToFirst()
                        && "local".equals(cursor.getString(0))
                        && marker.equals(cursor.getString(1));
            }
            if (!found) {
                SystemClock.sleep(50);
            }
        } while (!found && SystemClock.uptimeMillis() < deadline);

        try {
            require(found, "Explicit private broadcast did not persist a note");
            results.putString("private_component_export", "pass");
            results.putString("offline_note_delivery", "pass");
        } finally {
            resolver.delete(NOTES, selection, args);
        }
    }

    static void verifyCryptography(Context context, Bundle results) throws Exception {
        Class<?> type = context.getClassLoader().loadClass(
                "infosecadventures.allsafe.challenges.WeakCryptography");
        Method encrypt = type.getMethod("encrypt", String.class);
        Method decrypt = type.getMethod("decrypt", String.class);
        Method sha256 = type.getMethod("sha256Hash", String.class);
        Method randomNumber = type.getMethod("randomNumber");
        String sample = "ci_crypto_dummy_123";

        String first = (String) encrypt.invoke(null, sample);
        String second = (String) encrypt.invoke(null, sample);
        require(!first.equals(second), "AES-GCM encryption reused its IV");
        require(sample.equals(decrypt.invoke(null, first))
                && sample.equals(decrypt.invoke(null, second)),
                "AES-GCM did not decrypt the original plaintext");

        byte[] tampered = Base64.decode(first, Base64.DEFAULT);
        require(tampered.length > 28, "Missing AES-GCM IV or authentication tag");
        tampered[tampered.length - 1] ^= 1;
        try {
            decrypt.invoke(null, Base64.encodeToString(tampered, Base64.NO_WRAP));
            throw new AssertionError("AES-GCM accepted a modified authentication tag");
        } catch (InvocationTargetException expected) {
            require(expected.getCause() != null,
                    "Tampering failed without a cryptographic error");
        }
        byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest("abc".getBytes(StandardCharsets.UTF_8));
        StringBuilder expectedHex = new StringBuilder();
        for (byte b : digest) {
            expectedHex.append(String.format(java.util.Locale.ROOT, "%02x", b & 0xff));
        }
        require(expectedHex.toString().equals(sha256.invoke(null, "abc")),
                "SHA-256 produced an unexpected result");

        int random = Integer.parseInt((String) randomNumber.invoke(null));
        require(random >= 1 && random <= 100000, "Random value out of range");
        results.putString("aes_gcm_round_trip_and_authentication", "pass");
        results.putString("sha256_and_secure_random", "pass");
    }
}
