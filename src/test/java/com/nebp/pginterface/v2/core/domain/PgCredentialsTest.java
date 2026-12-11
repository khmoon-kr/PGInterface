package com.nebp.pginterface.v2.core.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

/**
 * {@link PgCredentials} 레코드의 팩토리 생성, 입력값(공백·제어문자) 검증 및
 * {@code toString()} 민감 키 마스킹 동작을 검증하는 단위 테스트입니다.
 */
class PgCredentialsTest {

    /**
     * {@code ofSecretKey}와 {@code of} 팩토리 메서드가 각 인증 필드를 올바르게 설정하는지 검증합니다.
     */
    @Test
    void factoryMethodsPopulateExpectedFields() {
        PgCredentials simple = PgCredentials.ofSecretKey("test_sk_store_a");
        assertThat(simple.secretKey()).isEqualTo("test_sk_store_a");
        assertThat(simple.clientKey()).isNull();
        assertThat(simple.merchantId()).isNull();

        PgCredentials composite = PgCredentials.of("MID_001", "test_ck_001", "test_sk_001");
        assertThat(composite.merchantId()).isEqualTo("MID_001");
        assertThat(composite.clientKey()).isEqualTo("test_ck_001");
        assertThat(composite.secretKey()).isEqualTo("test_sk_001");
    }

    /**
     * {@code toString()} 출력 시 {@code secretKey}와 {@code clientKey} 평문이 절대 노출되지 않고
     * {@code [MASKED]}로 출력되는지 검증합니다.
     */
    @Test
    void toStringMasksSecretAndClientKeys() {
        PgCredentials simple = PgCredentials.ofSecretKey("test_sk_secret_only");
        assertThat(simple.toString())
                .doesNotContain("test_sk_secret_only")
                .contains("secretKey=[MASKED]")
                .contains("clientKey=null");

        PgCredentials composite = PgCredentials.of("MID_STORE_1", "test_ck_live", "test_sk_live");
        assertThat(composite.toString())
                .doesNotContain("test_sk_live")
                .doesNotContain("test_ck_live")
                .contains("secretKey=[MASKED]")
                .contains("clientKey=[MASKED]")
                .contains("merchantId=MID_STORE_1");
    }

    /**
     * {@code null}, 공백 또는 제어 문자(개행 등)가 포함된 인증 키 입력 시
     * {@link IllegalArgumentException}이 발생하는지 검증합니다.
     */
    @Test
    void rejectsBlankWhitespaceOrControlCharacters() {
        assertThatThrownBy(() -> PgCredentials.ofSecretKey(null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PgCredentials.ofSecretKey("   "))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PgCredentials.ofSecretKey("sk_with space"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PgCredentials.ofSecretKey("sk_with_crlf\r\n"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PgCredentials.of("MID_1", "ck_bad\nline", "sk_ok"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
