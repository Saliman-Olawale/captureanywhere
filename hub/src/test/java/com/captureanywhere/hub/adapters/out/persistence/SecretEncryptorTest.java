package com.captureanywhere.hub.adapters.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SecretEncryptorTest {

    private static final String SECRET = "a-client-secret-é";

    private final SecretEncryptor encryptor = new SecretEncryptor(key("a"));

    @Test
    @DisplayName("TC-35-14 a secret comes back, and never gives the same bytes twice")
    void encryptsAndDecrypts() {
        byte[] first = encryptor.encrypt(SECRET);
        byte[] second = encryptor.encrypt(SECRET);

        assertThat(encryptor.decrypt(first, encryptor.keyId())).isEqualTo(SECRET);
        assertThat(second).isNotEqualTo(first);
        assertThat(new String(first, StandardCharsets.UTF_8)).doesNotContain("client");
    }

    @Test
    @DisplayName("TC-35-14 an encrypted secret changed in the database is refused")
    void refusesAChangedSecret() {
        byte[] encrypted = encryptor.encrypt(SECRET);
        encrypted[encrypted.length - 1] ^= 1;

        assertThatThrownBy(() -> encryptor.decrypt(encrypted, encryptor.keyId())).isInstanceOf(RuntimeException.class);
    }

    @Test
    @DisplayName("TC-35-15 a secret of another key is recognised")
    void refusesAnotherKey() {
        SecretEncryptor other = new SecretEncryptor(key("b"));

        assertThatIllegalStateException()
                .isThrownBy(() -> encryptor.decrypt(other.encrypt(SECRET), other.keyId()))
                .withMessageContaining("another ENCRYPTION_KEY");
    }

    @Test
    @DisplayName("TC-35-15 without a key, the hub starts and only the secrets are unavailable")
    void startsWithoutAKey() {
        SecretEncryptor withoutKey = new SecretEncryptor("");

        assertThatIllegalStateException()
                .isThrownBy(() -> withoutKey.encrypt(SECRET))
                .withMessage("ENCRYPTION_KEY is missing");
    }

    @ParameterizedTest(name = "TC-35-15 a malformed key is refused without being quoted: {0}")
    @ValueSource(strings = {"not base64!", "c2hvcnQ="})
    void refusesAMalformedKey(String key) {
        assertThatIllegalStateException()
                .isThrownBy(() -> new SecretEncryptor(key))
                .withMessage("ENCRYPTION_KEY must be 32 bytes written in Base64")
                .withNoCause();
    }

    private static String key(String letter) {
        return Base64.getEncoder().encodeToString(letter.repeat(32).getBytes(StandardCharsets.UTF_8));
    }
}
