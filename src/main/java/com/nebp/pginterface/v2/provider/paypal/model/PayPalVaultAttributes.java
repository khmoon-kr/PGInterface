package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 주문과 동시에 결제수단을 Vault에 저장할 때({@code VAULT_WITH_PAYMENT}) 지정하는
 * {@code attributes.vault} 옵션을 표현하는 불변 레코드입니다.
 *
 * @param storeInVault 저장 지시값(예: {@code "ON_SUCCESS"})
 * @param description 정기결제·저장 동의 설명 문구(선택)
 * @param usageType 사용 주체({@code "MERCHANT"} 또는 {@code "PLATFORM"}, 선택)
 * @param usagePattern 사용 시점 패턴({@code "IMMEDIATE"}, {@code "DEFERRED"}, {@code "RECURRING_PREPAID"} 등, 선택)
 * @param customerType 고객 유형({@code "CONSUMER"} 또는 {@code "BUSINESS"}, 선택)
 * @param permitMultiplePaymentTokens 동일 구매자 다중 토큰 허용 여부(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalVaultAttributes(
        @JsonProperty("store_in_vault") String storeInVault,
        String description,
        @JsonProperty("usage_type") String usageType,
        @JsonProperty("usage_pattern") String usagePattern,
        @JsonProperty("customer_type") String customerType,
        @JsonProperty("permit_multiple_payment_tokens") Boolean permitMultiplePaymentTokens
) {
}
