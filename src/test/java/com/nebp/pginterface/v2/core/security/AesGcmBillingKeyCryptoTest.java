package com.nebp.pginterface.v2.core.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Base64;
import org.junit.jupiter.api.Test;

/**
 * {@link AesGcmBillingKeyCrypto}의 AES-GCM 암복호화 라운드트립, 랜덤 IV 생성,
 * 변조 탐지 및 키 길이 검증을 테스트하는 단위 테스트입니다.
 */
class AesGcmBillingKeyCryptoTest {

    private static final String TEST_AES_KEY = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";

    /**
     * 동일 평문 암호화 시 매번 다른 IV 기반 암호문이 생성되며 복호화 시 원문이 복원되는지 검증합니다.
     */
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

    /**
     * 암호문 비트가 1비트라도 변조된 경우 GCM 인증 태그 검증에서 예외가 발생하는지 확인합니다.
     */
    @Test
    void tamperedCiphertextIsRejected() {
        AesGcmBillingKeyCrypto crypto = new AesGcmBillingKeyCrypto(TEST_AES_KEY);

        byte[] raw = Base64.getDecoder().decode(crypto.encrypt("billing_key_secret_value"));
        raw[raw.length - 1] ^= 0x01;
        String tampered = Base64.getEncoder().encodeToString(raw);

        assertThatThrownBy(() -> crypto.decrypt(tampered))
                .isInstanceOf(IllegalStateException.class);
    }

    /**
     * 지원하지 않는 길이의 AES 키 입력 시 초기화 단계에서 {@link IllegalArgumentException}이 발생하는지 검증합니다.
     */
    @Test
    void invalidAesKeyLengthThrowsIllegalArgumentException() {
        String shortKey = Base64.getEncoder().encodeToString(new byte[] { 1, 2, 3 });

        assertThatThrownBy(() -> new AesGcmBillingKeyCrypto(shortKey))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
