package com.blissapex.hrsp.security;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.AEADBadTagException;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Provides AES-256-GCM encryption/decryption for sensitive employee PII columns.
 * Existing plaintext records stored prior to enabling encryption continue to read cleanly.
 */
@Slf4j
@Component
public class SensitiveDataEncryptor {

    public static final String PREFIX = "enc:v1:";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int IV_LENGTH_BYTES = 12;
    private static final int TAG_LENGTH_BITS = 128;

    private static volatile SecretKey primaryKey;
    private static volatile SecretKey fallbackKey;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    public SensitiveDataEncryptor(
            @Value("${app.security.encryption-key:}") String encryptionKey,
            @Value("${app.jwt.secret}") String jwtSecret
    ) {
        SecretKey derivedFallback = deriveKey("hrsp-pii-v1:" + jwtSecret);
        fallbackKey = derivedFallback;
        if (encryptionKey != null && !encryptionKey.isBlank()) {
            primaryKey = deriveKey(encryptionKey.trim());
        } else {
            primaryKey = derivedFallback;
        }
    }

    public static String encrypt(String plaintext) {
        if (plaintext == null || plaintext.isEmpty()) {
            return plaintext;
        }
        if (plaintext.startsWith(PREFIX)) {
            return plaintext;
        }
        SecretKey key = primaryKey;
        if (key == null) {
            throw new IllegalStateException("SensitiveDataEncryptor has not been initialized");
        }
        try {
            byte[] iv = new byte[IV_LENGTH_BYTES];
            SECURE_RANDOM.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

            ByteBuffer buffer = ByteBuffer.allocate(iv.length + ciphertext.length);
            buffer.put(iv);
            buffer.put(ciphertext);
            return PREFIX + Base64.getEncoder().encodeToString(buffer.array());
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to encrypt sensitive field", ex);
        }
    }

    public static String decrypt(String storedValue) {
        if (storedValue == null || storedValue.isEmpty()) {
            return storedValue;
        }
        // Backwards compatibility with legacy unencrypted database rows
        if (!storedValue.startsWith(PREFIX)) {
            return storedValue;
        }
        SecretKey key = primaryKey;
        if (key == null) {
            throw new IllegalStateException("SensitiveDataEncryptor has not been initialized");
        }
        byte[] payload = Base64.getDecoder().decode(storedValue.substring(PREFIX.length()));
        try {
            return decryptWithKey(payload, key);
        } catch (AEADBadTagException ex) {
            SecretKey fb = fallbackKey;
            if (fb != null && fb != key) {
                try {
                    return decryptWithKey(payload, fb);
                } catch (Exception ignored) {
                    // fall through to failure below
                }
            }
            log.error("Unable to decrypt sensitive field with configured encryption key");
            throw new IllegalStateException("Failed to decrypt sensitive field", ex);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to decrypt sensitive field", ex);
        }
    }

    private static String decryptWithKey(byte[] payload, SecretKey key) throws Exception {
        if (payload.length <= IV_LENGTH_BYTES) {
            throw new IllegalArgumentException("Invalid encrypted payload");
        }
        byte[] iv = new byte[IV_LENGTH_BYTES];
        byte[] ciphertext = new byte[payload.length - IV_LENGTH_BYTES];
        System.arraycopy(payload, 0, iv, 0, IV_LENGTH_BYTES);
        System.arraycopy(payload, IV_LENGTH_BYTES, ciphertext, 0, ciphertext.length);

        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_LENGTH_BITS, iv));
        byte[] plainBytes = cipher.doFinal(ciphertext);
        return new String(plainBytes, StandardCharsets.UTF_8);
    }

    private static SecretKey deriveKey(String secretMaterial) {
        try {
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            byte[] keyBytes = sha256.digest(secretMaterial.getBytes(StandardCharsets.UTF_8));
            return new SecretKeySpec(keyBytes, "AES");
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to initialize encryption key", ex);
        }
    }
}
