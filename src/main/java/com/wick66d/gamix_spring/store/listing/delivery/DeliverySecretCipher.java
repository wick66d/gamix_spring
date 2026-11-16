package com.wick66d.gamix_spring.store.listing.delivery;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;

@Component
public class DeliverySecretCipher {
    private static final String VERSION_PREFIX = "v1:";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private final SecretKeySpec encryptionKey;
    private final SecretKeySpec fingerprintKey;
    private final SecureRandom secureRandom = new SecureRandom();
    private static final int KEY_LENGTH_BYTES = 32;
    private static final int IV_LENGTH_BYTES = 12;
    private static final int TAG_LENGTH_BITS = 128;

    public DeliverySecretCipher(@Value("${gamix.delivery.encryption-key}")
                                String encryptionKey,
                                @Value("${gamix.delivery.fingerprint-key}")
                                String fingerprintKey) {
        this.encryptionKey = new SecretKeySpec(decodeKey(encryptionKey, "encryption-key"), "AES");
        this.fingerprintKey = new SecretKeySpec(decodeKey(fingerprintKey, "fingerprint-key"), HMAC_ALGORITHM);
    }

    public String encrypt(String plaintext) {
        requireText(plaintext);
        try {
            byte[] iv = new byte[IV_LENGTH_BYTES];
            secureRandom.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, encryptionKey, new GCMParameterSpec(TAG_LENGTH_BITS, iv));

            byte[] sealed = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8)); //ciphertext + 16byte tag

            byte[] stored = ByteBuffer.allocate(iv.length + sealed.length).put(iv).put(sealed).array();
            return VERSION_PREFIX + Base64.getEncoder().encodeToString(stored);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Could not encrypt delivery secret", ex);
        }
    }

    public String decrypt(String stored) {
        if (stored == null || !stored.startsWith(VERSION_PREFIX)) {
            throw new IllegalStateException("Unknown delivery secret format");
        }
        try {
            byte[] bytes = Base64.getDecoder().decode(stored.substring(VERSION_PREFIX.length()));
            if (bytes.length <= IV_LENGTH_BYTES) {
                throw new IllegalStateException("Delivery secret is too short");
            }

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, encryptionKey,
                    new GCMParameterSpec(TAG_LENGTH_BITS, bytes, 0, IV_LENGTH_BYTES));
            byte[] plain = cipher.doFinal(bytes, IV_LENGTH_BYTES, bytes.length - IV_LENGTH_BYTES);

            return new String(plain, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IllegalArgumentException ex) {
            throw new IllegalStateException("Could not decrypt secret", ex);
        }
    }

    public String fingerprint(String normalizedSecret) {
        requireText(normalizedSecret);
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(fingerprintKey);
            return HexFormat.of().formatHex(mac.doFinal(normalizedSecret.toUpperCase(Locale.ROOT).getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Could not fingerprint delivery secret", ex);
        }

    }

    private static byte[] decodeKey(String base64Key, String propertyName) {
        if (base64Key == null || base64Key.isBlank()) {
            throw new IllegalStateException("gamix.delivery." + propertyName + " is not set");
        }
        byte[] key;
        try {
            key = Base64.getDecoder().decode(base64Key.trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("gamix.delivery." + propertyName + " is not valid Base64", ex);
        }
        if (key.length != KEY_LENGTH_BYTES) {
            throw new IllegalStateException("gamix.delivery." + propertyName + " must be "
                    + KEY_LENGTH_BYTES + " bytes, was " + key.length);
        }
        return key;
    }

    private static void requireText(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Delivery secret must not be blank");
        }
    }
}
