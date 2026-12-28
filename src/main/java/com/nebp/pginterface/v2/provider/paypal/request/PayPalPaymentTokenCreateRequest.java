package com.nebp.pginterface.v2.provider.paypal.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalCustomerInfo;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalPaymentSource;

/**
 * 페이팔 Payment Method Tokens(Vault v3) 영구 결제수단 토큰 발급({@code POST /v3/vault/payment-tokens})
 * 요청 본문 레코드입니다.
 *
 * <p>Web SDK v6 {@code onApprove(data)} 콜백으로 전달된 승인 완료 {@code vaultSetupToken}을 서버에서
 * 영구 {@code payment_token}으로 교환합니다. 발급된 토큰 ID는 브라우저로 반환하지 않고 백엔드에 암호화 보관합니다.
 *
 * @param customer 연결할 고객 식별자 정보(선택)
 * @param paymentSource 승인된 {@code SETUP_TOKEN} 또는 결제수단 소스(필수)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalPaymentTokenCreateRequest(
        PayPalCustomerInfo customer,
        @JsonProperty("payment_source") PayPalPaymentSource paymentSource
) {

    /**
     * 승인 완료된 {@code setupTokenId}로부터 영구 Vault 결제수단 토큰 생성 요청을 조립합니다.
     *
     * @param setupTokenId 구매자 승인이 완료된 Vault Setup Token ID
     * @param customer 선택적 고객 매핑 정보({@code null} 허용)
     * @return {@link PayPalPaymentTokenCreateRequest} 인스턴스
     */
    public static PayPalPaymentTokenCreateRequest fromSetupToken(String setupTokenId, PayPalCustomerInfo customer) {
        return new PayPalPaymentTokenCreateRequest(customer, PayPalPaymentSource.ofSetupToken(setupTokenId));
    }
}
