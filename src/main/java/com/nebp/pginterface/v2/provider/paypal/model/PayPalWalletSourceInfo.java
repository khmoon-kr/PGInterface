package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Orders v2 및 Vault v3의 페이팔 지갑 결제수단({@code payment_source.paypal}) 요청·응답 모델을 표현하는
 * 불변 레코드입니다.
 *
 * @param vaultId 저장된 페이팔 Vault 결제 토큰 ID(정기·재결제 과금 시 지정, {@code toString()} 마스킹)
 * @param emailAddress 구매자 페이팔 계정 이메일({@code toString()} 마스킹)
 * @param accountId 구매자 페이팔 계정 고유 ID(응답 전용)
 * @param accountStatus 구매자 계정 인증 상태({@code VERIFIED} 등, 응답 전용)
 * @param name 구매자 성명(선택)
 * @param experienceContext Web SDK v6 체크아웃·Vault 경험 설정(선택)
 * @param attributes 주문 동시 Vault 저장 속성(선택)
 * @param description Vault 저장 동의 설명 문구(Vault v3 전용, 선택)
 * @param usageType Vault 토큰 사용 주체({@code MERCHANT} 또는 {@code PLATFORM}, Vault v3 선택)
 * @param usagePattern Vault 토큰 사용 패턴({@code IMMEDIATE}, {@code DEFERRED} 등, Vault v3 선택)
 * @param customerType 구매자 유형({@code CONSUMER} 또는 {@code BUSINESS}, Vault v3 선택)
 * @param permitMultiplePaymentTokens 동일 고객 다중 토큰 허용 여부(Vault v3 선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalWalletSourceInfo(
        @JsonProperty("vault_id") String vaultId,
        @JsonProperty("email_address") String emailAddress,
        @JsonProperty("account_id") String accountId,
        @JsonProperty("account_status") String accountStatus,
        PayPalNameInfo name,
        @JsonProperty("experience_context") PayPalExperienceContext experienceContext,
        PayPalSourceAttributes attributes,
        String description,
        @JsonProperty("usage_type") String usageType,
        @JsonProperty("usage_pattern") String usagePattern,
        @JsonProperty("customer_type") String customerType,
        @JsonProperty("permit_multiple_payment_tokens") Boolean permitMultiplePaymentTokens
) {

    /**
     * {@code vaultId}와 {@code emailAddress}가 로그에 평문 노출되지 않도록 마스킹된 문자열을 반환합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "PayPalWalletSourceInfo[vaultId=" + (vaultId != null ? "[MASKED]" : "null")
                + ", emailAddress=" + (emailAddress != null ? "[MASKED]" : "null")
                + ", accountId=" + accountId
                + ", accountStatus=" + accountStatus + "]";
    }
}
