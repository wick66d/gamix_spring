package com.wick66d.gamix_spring.store.listing.delivery;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import javax.crypto.AEADBadTagException;
import java.util.Arrays;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class DeliverySecretCipherTest {
    private static final String ENCRYPTION_KEY = key((byte) 1);
    private static final String OTHER_ENCRYPTION_KEY = key((byte) 2);
    private static final String FINGERPRINT_KEY = key((byte) 3);
    private static final String OTHER_FINGERPRINT_KEY = key((byte) 4);

    private final DeliverySecretCipher cipher = new DeliverySecretCipher(ENCRYPTION_KEY, FINGERPRINT_KEY);

    @Nested
    class Encryption {
        @ParameterizedTest
        @ValueSource(strings = {"ABCD-1234-EFGH", "login: player / pass: s3cr3t!", "ąčęėįšųūž-кириллица-日本語"})
        void decryptReturnsTheOriginalText(String secret) {
            String stored = cipher.encrypt(secret);

            assertEquals(secret, cipher.decrypt(stored));
        }

        @Test
        void longSecretSurvivesRoundTrip() {
            String secret = "x".repeat(2000);

            assertEquals(secret, cipher.decrypt(cipher.encrypt(secret)));
        }

        @Test
        void storedValueHasVersionPrefixAndHidesThePlaintext() {
            String stored = cipher.encrypt("ABCD-1234-EFGH");

            assertTrue(stored.startsWith("v1:"));
            assertFalse(stored.contains("ABCD-1234-EFGH"));
        }

        @Test
        void sameSecretEncryptsDifferentlyEveryTime() {
            String first = cipher.encrypt("ABCD-1234-EFGH");
            String second = cipher.encrypt("ABCD-1234-EFGH");

            assertNotEquals(first, second);
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        void blankSecretIsRejected(String secret) {
            assertThrows(IllegalArgumentException.class, () -> cipher.encrypt(secret));
        }
    }

    @Nested
    class Decryption {
        @Test
        void tamperedValueIsRejected() {
            String stored = cipher.encrypt("ABCD-1234-EFGH");
            byte[] bytes = Base64.getDecoder().decode(stored.substring("v1:".length()));
            bytes[bytes.length - 1] ^= 1; // flip one bit of the authentication tag
            String tampered = "v1:" + Base64.getEncoder().encodeToString(bytes);

            IllegalStateException ex = assertThrows(IllegalStateException.class, () -> cipher.decrypt(tampered));
            assertInstanceOf(AEADBadTagException.class, ex.getCause());
        }

        @Test
        void valueEncryptedWithAnotherKeyIsRejected() {
            DeliverySecretCipher otherCipher = new DeliverySecretCipher(OTHER_ENCRYPTION_KEY, FINGERPRINT_KEY);
            String stored = otherCipher.encrypt("ABCD-1234-EFGH");

            IllegalStateException ex = assertThrows(IllegalStateException.class, () -> cipher.decrypt(stored));
            assertInstanceOf(AEADBadTagException.class, ex.getCause());
        }

        @ParameterizedTest
        @ValueSource(strings = {"v2:AAAA", "ABCD-1234-EFGH", ""})
        void unknownFormatIsRejected(String stored) {
            assertThrows(IllegalStateException.class, () -> cipher.decrypt(stored));
        }

        @Test
        void nullIsRejected() {
            assertThrows(IllegalStateException.class, () -> cipher.decrypt(null));
        }

        @Test
        void invalidBase64IsRejected() {
            assertThrows(IllegalStateException.class, () -> cipher.decrypt("v1:@@not-base64@@"));
        }

        @Test
        void valueShorterThanTheIvIsRejected() {
            String tooShort = "v1:" + Base64.getEncoder().encodeToString(new byte[5]);

            assertThrows(IllegalStateException.class, () -> cipher.decrypt(tooShort));
        }
    }

    @Nested
    class Fingerprint {
        @Test
        void sameSecretGivesSameFingerprint() {
            assertEquals(cipher.fingerprint("ABCD-1234-EFGH"), cipher.fingerprint("ABCD-1234-EFGH"));
        }

        @Test
        void fingerprintIsSha256Hex() {
            assertTrue(cipher.fingerprint("ABCD-1234-EFGH").matches("[0-9a-f]{64}"));
        }

        @Test
        void differentSecretsGiveDifferentFingerprints() {
            assertNotEquals(cipher.fingerprint("ABCD-1234-EFGH"), cipher.fingerprint("ABCD-1234-EFGI"));
        }

        @Test
        void differentFingerprintKeyGivesDifferentFingerprint() {
            DeliverySecretCipher otherCipher = new DeliverySecretCipher(ENCRYPTION_KEY, OTHER_FINGERPRINT_KEY);

            assertNotEquals(cipher.fingerprint("ABCD-1234-EFGH"), otherCipher.fingerprint("ABCD-1234-EFGH"));
        }

        @Test
        void fingerprintDoesNotDependOnEncryptionKey() {
            DeliverySecretCipher otherCipher = new DeliverySecretCipher(OTHER_ENCRYPTION_KEY, FINGERPRINT_KEY);

            assertEquals(cipher.fingerprint("ABCD-1234-EFGH"), otherCipher.fingerprint("ABCD-1234-EFGH"));
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        void blankSecretIsRejected(String secret) {
            assertThrows(IllegalArgumentException.class, () -> cipher.fingerprint(secret));
        }
    }

    @Nested
    class Keys {
        @Test
        void keyOfWrongLengthIsRejectedAtConstruction() {
            String sixteenBytes = Base64.getEncoder().encodeToString(new byte[16]);

            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> new DeliverySecretCipher(sixteenBytes, FINGERPRINT_KEY));
            assertTrue(ex.getMessage().contains("encryption-key"));
        }

        @Test
        void keyThatIsNotBase64IsRejectedAtConstruction() {
            IllegalStateException ex = assertThrows(IllegalStateException.class,
                    () -> new DeliverySecretCipher(ENCRYPTION_KEY, "not base64 !!"));
            assertTrue(ex.getMessage().contains("fingerprint-key"));
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {"   "})
        void missingKeyIsRejectedAtConstruction(String key) {
            assertThrows(IllegalStateException.class, () -> new DeliverySecretCipher(key, FINGERPRINT_KEY));
        }
    }

    private static String key(byte fill) {
        byte[] bytes = new byte[32];
        Arrays.fill(bytes, fill);
        return Base64.getEncoder().encodeToString(bytes);
    }
}