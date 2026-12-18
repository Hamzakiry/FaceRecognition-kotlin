package com.kbyai.facerecognition;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import java.security.KeyStore;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/** Encrypt profile blobs with a non-exportable Android Keystore key. No claim of hardware backing. */
public final class ProfileCrypto {
    private static final String ALIAS = "face_profiles_aes_v1";
    private ProfileCrypto() {}
    private static synchronized SecretKey key() throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        if (store.containsAlias(ALIAS)) return (SecretKey) store.getKey(ALIAS, null);
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return generator.generateKey();
    }
    public static byte[] encrypt(byte[] plain) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key());
            byte[] iv = cipher.getIV(), encrypted = cipher.doFinal(plain);
            byte[] result = new byte[1 + iv.length + encrypted.length];
            result[0] = (byte) iv.length;
            System.arraycopy(iv, 0, result, 1, iv.length);
            System.arraycopy(encrypted, 0, result, 1 + iv.length, encrypted.length);
            return result;
        } catch (Exception error) { throw new IllegalStateException("Profile encryption unavailable", error); }
    }
    public static byte[] decrypt(byte[] data) {
        try {
            if (data == null || data.length < 29 || (data[0] & 255) != 12)
                throw new IllegalArgumentException("Invalid encrypted profile");
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(128, Arrays.copyOfRange(data, 1, 13)));
            return cipher.doFinal(Arrays.copyOfRange(data, 13, data.length));
        } catch (Exception error) { throw new IllegalStateException("Profile decryption unavailable", error); }
    }
}
