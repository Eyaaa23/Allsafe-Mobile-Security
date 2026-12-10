package infosecadventures.allsafe.challenges;

import android.os.Bundle;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;

import androidx.fragment.app.Fragment;

import java.nio.ByteBuffer;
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

public class WeakCryptography extends Fragment {

    private static final String KEY_ALIAS = "allsafe_demo_aes_gcm";
    private static final int GCM_TAG_BITS = 128;
    private static final int GCM_IV_BYTES = 12;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private static synchronized SecretKey getOrCreateKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
        keyStore.load(null);
        SecretKey existing = (SecretKey) keyStore.getKey(KEY_ALIAS, null);
        if (existing != null) {
            return existing;
        }

        KeyGenerator generator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(
                KEY_ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .build());
        return generator.generateKey();
    }

    // Encoded format: 12-byte random GCM IV followed by ciphertext and authentication tag.
    public static String encrypt(String value) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey());
        byte[] iv = cipher.getIV();
        if (iv.length != GCM_IV_BYTES) {
            throw new IllegalStateException("Unexpected IV size");
        }
        byte[] encrypted = cipher.doFinal(value.getBytes(StandardCharsets.UTF_8));
        ByteBuffer output = ByteBuffer.allocate(iv.length + encrypted.length);
        output.put(iv).put(encrypted);
        return Base64.encodeToString(output.array(), Base64.NO_WRAP);
    }

    public static String decrypt(String encoded) throws Exception {
        byte[] combined = Base64.decode(encoded, Base64.DEFAULT);
        if (combined.length < GCM_IV_BYTES + GCM_TAG_BITS / 8) {
            throw new IllegalArgumentException("Invalid encrypted message");
        }
        ByteBuffer input = ByteBuffer.wrap(combined);
        byte[] iv = new byte[GCM_IV_BYTES];
        input.get(iv);
        byte[] encrypted = new byte[input.remaining()];
        input.get(encrypted);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(),
                new GCMParameterSpec(GCM_TAG_BITS, iv));
        return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
    }

    // SHA-256 is for demonstrating an ordinary digest, NOT for password storage.
    public static String sha256Hash(String value) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder(digest.length * 2);
        for (byte item : digest) {
            hex.append(String.format(java.util.Locale.ROOT, "%02x", item & 0xff));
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
            String input = secret.getText().toString();
            if (input.isEmpty()) {
                SnackUtil.INSTANCE.simpleMessage(requireActivity(), "Please enter a sample value.");
                return;
            }
            try {
                String ciphertext = encrypt(input);
                SnackUtil.INSTANCE.simpleMessage(requireActivity(), "AES-GCM (Base64): " + ciphertext);
            } catch (Exception e) {
                SnackUtil.INSTANCE.simpleMessage(requireActivity(), "Encryption unavailable.");
            }
        });
        view.findViewById(R.id.hash).setOnClickListener(v -> {
            String input = secret.getText().toString();
            if (input.isEmpty()) {
                SnackUtil.INSTANCE.simpleMessage(requireActivity(), "Please enter a sample value.");
                return;
            }
            try {
                SnackUtil.INSTANCE.simpleMessage(requireActivity(), "SHA-256: " + sha256Hash(input));
            } catch (Exception e) {
                SnackUtil.INSTANCE.simpleMessage(requireActivity(), "Hashing unavailable.");
            }
        });
        view.findViewById(R.id.random).setOnClickListener(v ->
                SnackUtil.INSTANCE.simpleMessage(requireActivity(), "Secure random: " + randomNumber()));
        return view;
    }
}
