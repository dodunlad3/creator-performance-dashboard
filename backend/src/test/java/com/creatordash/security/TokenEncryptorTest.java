package com.creatordash.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.creatordash.config.JwtProperties;
import java.time.Duration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class TokenEncryptorTest {

    private final TokenEncryptor encryptor = new TokenEncryptor(new JwtProperties(
            "dGVzdC1zZWNyZXQta2V5LXRlc3Qtc2VjcmV0LWtleS10ZXN0LXNlY3JldC1rZXktMTIzNDU2Nzg=",
            Duration.ofMinutes(15), Duration.ofDays(14)));

    @Test
    @DisplayName("encrypted tokens decrypt back to the original value")
    void roundTrip() {
        String secret = "act.example-tiktok-access-token-value";
        String encrypted = encryptor.encrypt(secret);
        assertThat(encrypted).isNotEqualTo(secret);
        assertThat(encryptor.decrypt(encrypted)).isEqualTo(secret);
    }

    @Test
    @DisplayName("the same plaintext encrypts differently every time (random IV)")
    void randomIv() {
        String secret = "act.example-tiktok-access-token-value";
        assertThat(encryptor.encrypt(secret)).isNotEqualTo(encryptor.encrypt(secret));
    }
}
