package com.nebp.pginterface.v2.provider.paypal.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalCustomerInfo;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalPaymentSource;

/**
 * 페이팔 Payment Method Tokens(Vault v3) 임시 설정 토큰 생성({@code POST /v3/vault/setup-tokens})
 * 요청 본문 레코드입니다.
 *
 * <p>Web SDK v6의 무결제 수단 저장 흐름({@code VAULT_WITHOUT_PAYMENT},
 * {@code createPayPalSavePaymentSession})에서 구매자 동의 세션을 시작할 {@code setupToken}을 발급받습니다.
 *
 * @param customer 연결할 기존 페이팔 고객 ID 또는 가맹점 회원 ID(선택)
 * @param paymentSource 저장할 결제수단 유형(PayPal 지갑 또는 카드) 및 경험 설정(필수)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalSetupTokenCreateRequest(
        PayPalCustomerInfo customer,
        @JsonProperty("payment_source") PayPalPaymentSource paymentSource
) {
}
