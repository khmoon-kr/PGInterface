package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Vault v3 영구 결제 토큰 발급({@code POST /v3/vault/payment-tokens}) 또는 토큰 기반 주문 생성 시 사용하는
 * 토큰 소스({@code payment_source.token})를 표현하는 불변 레코드입니다.
 *
 * @param id 승인 완료된 {@code vaultSetupToken} 또는 빌링 토큰 식별자({@code toString()} 마스킹)
 * @param type 토큰 유형(예: {@code "SETUP_TOKEN"}, {@code "BILLING_AGREEMENT"})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalTokenSourceInfo(
        String id,
        String type
) {

    /**
     * Web SDK v6 {@code createPayPalSavePaymentSession} 승인 후 전달받은 {@code setupTokenId}로부터
     * {@code SETUP_TOKEN} 타입 소스를 생성합니다.
     *
     * @param setupTokenId 구매자 승인이 완료된 Vault Setup Token ID
     * @return {@link PayPalTokenSourceInfo} 인스턴스
     */
    public static PayPalTokenSourceInfo ofSetupToken(String setupTokenId) {
        return new PayPalTokenSourceInfo(setupTokenId, "SETUP_TOKEN");
    }

    /**
     * 토큰 ID가 로그에 평문 노출되지 않도록 마스킹해 반환합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "PayPalTokenSourceInfo[id=" + (id != null ? "[MASKED]" : "null")
                + ", type=" + type + "]";
    }
}
