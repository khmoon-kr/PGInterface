package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 페이팔 Orders v2 및 Vault v3 요청·응답에서 사용하는 통합 결제수단 컨테이너({@code payment_source})를
 * 표현하는 불변 레코드입니다.
 *
 * @param paypal 페이팔 지갑(PayPal / Pay Later / Vaulted PayPal) 결제수단 정보(선택)
 * @param card 신용·체크카드(Web SDK v6 Card Fields / Vaulted Card) 결제수단 정보(선택)
 * @param token Vault {@code SETUP_TOKEN} 또는 빌링 토큰 결제수단 정보(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalPaymentSource(
        PayPalWalletSourceInfo paypal,
        PayPalCardSourceInfo card,
        PayPalTokenSourceInfo token
) {

    /**
     * 페이팔 지갑 결제수단 소스를 생성합니다.
     *
     * @param paypal 페이팔 지갑 소스 정보
     * @return {@link PayPalPaymentSource} 인스턴스
     */
    public static PayPalPaymentSource ofPayPal(PayPalWalletSourceInfo paypal) {
        return new PayPalPaymentSource(paypal, null, null);
    }

    /**
     * 카드 결제수단 소스를 생성합니다.
     *
     * @param card 카드 소스 정보
     * @return {@link PayPalPaymentSource} 인스턴스
     */
    public static PayPalPaymentSource ofCard(PayPalCardSourceInfo card) {
        return new PayPalPaymentSource(null, card, null);
    }

    /**
     * Vault Setup Token 기반 결제수단 소스를 생성합니다.
     *
     * @param setupTokenId 승인된 Setup Token ID
     * @return {@link PayPalPaymentSource} 인스턴스
     */
    public static PayPalPaymentSource ofSetupToken(String setupTokenId) {
        return new PayPalPaymentSource(null, null, PayPalTokenSourceInfo.ofSetupToken(setupTokenId));
    }
}
