package infosecadventures.allsafe.challenges;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.os.Bundle;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.fragment.app.Fragment;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

import infosecadventures.allsafe.R;
import infosecadventures.allsafe.utils.SnackUtil;

/**
 * Course demo of authenticated encryption and secure random values.
 *
 * AES-GCM uses a non-exportable app key from Android Keystore and a fresh IV
 * for each encryption. The returned Base64 payload is IV || ciphertext || tag.
 * Hashing is SHA-256 for non-password data; it is NOT password storage.
 */
public class WeakCryptography extends Fragment {

    private static final String ALIAS = "allsafe_course_aes_gcm_v1";
    private static final String KEYSTORE = "AndroidKeyStore";
    private static final int IV_BYTES = 12;
    private static final int AUTH_TAG_BITS = 128;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private static SecretKey getOrCreateKey() throws Exception {
        KeyStore store = KeyStore.getInstance(KEYSTORE);
        store.load(null);
        KeyStore.Entry entry = store.getEntry(ALIAS, null);
        if (entry instanceof KeyStore.SecretKeyEntry) {
            return ((KeyStore.SecretKeyEntry) entry).getSecretKey();
        }
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE);
        generator.init(new KeyGenParameterSpec.Builder(
                ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return generator.generateKey();
    }

    public static String encrypt(String value) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey());
        byte[] iv = cipher.getIV();
        if (iv == null || iv.length != IV_BYTES) {
            throw new IllegalStateException("Unexpected GCM nonce length");
        }
        byte[] ciphertext = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
        byte[] result = new byte[iv.length + ciphertext.length];
        System.arraycopy(iv, 0, result, 0, iv.length);
        System.arraycopy(ciphertext, 0, result, iv.length, ciphertext.length);
        return Base64.encodeToString(result, Base64.NO_WRAP);
    }

    public static String decrypt(String encoded) throws Exception {
        byte[] data = Base64.decode(encoded, Base64.NO_WRAP);
        if (data.length < IV_BYTES + AUTH_TAG_BITS / 8) {
            throw new IllegalArgumentException("Invalid ciphertext length");
        }
        byte[] iv = new byte[IV_BYTES];
        System.arraycopy(data, 0, iv, 0, IV_BYTES);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), new GCMParameterSpec(AUTH_TAG_BITS, iv));
        byte[] plaintext = cipher.doFinal(data, IV_BYTES, data.length - IV_BYTES);
        return new String(plaintext, StandardCharsets.UTF_8);
    }

    /** Example digest for non-secret content only; not a password-storage function. */
    public static String sha256Hash(String text) throws Exception {
        byte[] hash = MessageDigest.getInstance("SHA-256")
                .digest(text.getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder(hash.length * 2);
        for (byte b : hash) {
            hex.append(String.format(java.util.Locale.US, "%02x", b & 0xff));
        }
        return hex.toString();
    }

    public static String randomNumber() {
        return Integer.toString(SECURE_RANDOM.nextInt(100000) + 1);
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_weak_cryptography, container, false);
        final EditText secret = view.findViewById(R.id.secret);
        view.findViewById(R.id.encrypt).setOnClickListener(v -> {
            String plaintext = secret.getText().toString();
            if (plaintext.isEmpty()) {
                SnackUtil.INSTANCE.simpleMessage(requireActivity(),
                        "First, you have to enter your secrets!");
                return;
            }
            try {
                String encoded = encrypt(plaintext);
                SnackUtil.INSTANCE.simpleMessage(requireActivity(), "AES-GCM: " + encoded);
            } catch (Exception e) {
                SnackUtil.INSTANCE.simpleMessage(requireActivity(), "Encryption unavailable.");
            }
        });
        view.findViewById(R.id.hash).setOnClickListener(v -> {
            String text = secret.getText().toString();
            if (text.isEmpty()) {
                SnackUtil.INSTANCE.simpleMessage(requireActivity(),
                        "First, you have to enter your secrets!");
                return;
            }
            try {
                SnackUtil.INSTANCE.simpleMessage(requireActivity(),
                        "SHA-256 (not for passwords): " + sha256Hash(text));
            } catch (Exception e) {
                SnackUtil.INSTANCE.simpleMessage(requireActivity(), "Hashing unavailable.");
            }
        });
        view.findViewById(R.id.random).setOnClickListener(v ->
                SnackUtil.INSTANCE.simpleMessage(requireActivity(),
                        "Secure random: " + randomNumber()));
        return view;
    }
}
