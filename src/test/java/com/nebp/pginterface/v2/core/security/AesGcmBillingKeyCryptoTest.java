package com.nebp.pginterface.v2.core.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Base64;
import org.junit.jupiter.api.Test;

class AesGcmBillingKeyCryptoTest {

    private static final String TEST_AES_KEY = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";

    @Test
    void encryptAndDecryptRoundTripWithDistinctRandomIv() {
        AesGcmBillingKeyCrypto crypto = new AesGcmBillingKeyCrypto(TEST_AES_KEY);

        String encryptedFirst = crypto.encrypt("billing_key_secret_value");
        String encryptedSecond = crypto.encrypt("billing_key_secret_value");

        assertThat(encryptedFirst).isNotEqualTo("billing_key_secret_value");
        assertThat(encryptedFirst).isNotEqualTo(encryptedSecond);
        assertThat(crypto.decrypt(encryptedFirst)).isEqualTo("billing_key_secret_value");
        assertThat(crypto.decrypt(encryptedSecond)).isEqualTo("billing_key_secret_value");
    }

    @Test
    void tamperedCiphertextIsRejected() {
        AesGcmBillingKeyCrypto crypto = new AesGcmBillingKeyCrypto(TEST_AES_KEY);

        byte[] raw = Base64.getDecoder().decode(crypto.encrypt("billing_key_secret_value"));
        raw[raw.length - 1] ^= 0x01;
        String tampered = Base64.getEncoder().encodeToString(raw);

        assertThatThrownBy(() -> crypto.decrypt(tampered))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void invalidAesKeyLengthThrowsIllegalArgumentException() {
        String shortKey = Base64.getEncoder().encodeToString(new byte[] { 1, 2, 3 });

        assertThatThrownBy(() -> new AesGcmBillingKeyCrypto(shortKey))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
