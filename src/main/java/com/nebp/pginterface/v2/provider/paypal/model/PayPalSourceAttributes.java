package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 결제수단 소스 내부의 부가 속성({@code payment_source.*.attributes}, 예: {@code vault}, {@code customer})을
 * 표현하는 불변 레코드입니다.
 *
 * @param customer 연결할 가맹점·페이팔 고객 식별자 정보(선택)
 * @param vault 주문 성공 시 결제수단 Vault 저장 옵션(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalSourceAttributes(
        PayPalCustomerInfo customer,
        PayPalVaultAttributes vault
) {
}
