package com.captureanywhere.hub.adapters.out.persistence;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HexFormat;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.encrypt.AesGcmBytesEncryptor;
import org.springframework.security.crypto.encrypt.BytesEncryptor;
import org.springframework.stereotype.Component;

/**
 * Encrypts the secrets of the database with AES-256-GCM (ADR-011). The key stays outside the database.
 * Without a key the hub starts and receives captures, but it cannot read or save a secret.
 */
@Component
class SecretEncryptor {

    private static final int KEY_LENGTH = 32;

    private final BytesEncryptor encryptor;
    private final String keyId;

    SecretEncryptor(@Value("${captureanywhere.encryption-key}") String base64Key) {
        if (base64Key.isBlank()) {
            encryptor = null;
            keyId = null;
            return;
        }
        byte[] key = decode(base64Key.strip());
        encryptor = AesGcmBytesEncryptor.withSecretKey(new SecretKeySpec(key, "AES")).build();
        keyId = fingerprint(key);
    }

    /** Stored next to each secret, to know which key opens it after a rotation. It reveals nothing of the key. */
    String keyId() {
        checkKey();
        return keyId;
    }

    byte[] encrypt(String secret) {
        checkKey();
        return encryptor.encrypt(secret.getBytes(StandardCharsets.UTF_8));
    }

    String decrypt(byte[] encrypted, String encryptedWith) {
        checkKey();
        if (!keyId.equals(encryptedWith)) {
            throw new IllegalStateException("This secret was encrypted with another ENCRYPTION_KEY");
        }
        return new String(encryptor.decrypt(encrypted), StandardCharsets.UTF_8);
    }

    private void checkKey() {
        if (encryptor == null) {
            throw new IllegalStateException("ENCRYPTION_KEY is missing");
        }
    }

    /** The message never quotes the value: it can be a real key with a typing error. */
    private static byte[] decode(String base64Key) {
        byte[] key;
        try {
            key = Base64.getDecoder().decode(base64Key);
        } catch (IllegalArgumentException e) {
            key = new byte[0];
        }
        if (key.length != KEY_LENGTH) {
            throw new IllegalStateException("ENCRYPTION_KEY must be 32 bytes written in Base64");
        }
        return key;
    }

    private static String fingerprint(byte[] key) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(key), 0, 4);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Every Java platform provides SHA-256", e);
        }
    }
}
