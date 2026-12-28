package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Orders v2(Expanded Checkout / Card Fields) 및 Vault v3의 신용·체크카드 결제수단
 * ({@code payment_source.card}) 요청·응답 모델을 표현하는 불변 레코드입니다.
 *
 * @param name 카드 소유자명(선택)
 * @param number 카드 번호(직접 전달 시 {@code toString()}·로그에서 {@code [MASKED]}, Web SDK v6 Card Fields 권장)
 * @param expiry 카드 유효기간({@code YYYY-MM})
 * @param securityCode 카드 CVV/CVC 보안코드({@code toString()}·로그에서 {@code [MASKED]})
 * @param vaultId 저장된 카드 Vault 결제 토큰 ID(정기·재결제 과금 시 지정, {@code toString()} 마스킹)
 * @param lastDigits 카드 끝 4자리(응답 전용, 예: {@code "1111"})
 * @param brand 카드 브랜드(응답 전용, 예: {@code "VISA"}, {@code "MASTERCARD"})
 * @param type 카드 종류({@code "CREDIT"}, {@code "DEBIT"} 등, 선택)
 * @param billingAddress 청구지 주소(선택)
 * @param verificationMethod 3D Secure 검증 방식(예: {@code "SCA_WHEN_REQUIRED"}, {@code "SCA_ALWAYS"}, 선택)
 * @param experienceContext 리디렉션·브랜드 등 경험 설정(선택)
 * @param attributes 주문 동시 Vault 저장 속성(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalCardSourceInfo(
        String name,
        String number,
        String expiry,
        @JsonProperty("security_code") String securityCode,
        @JsonProperty("vault_id") String vaultId,
        @JsonProperty("last_digits") String lastDigits,
        String brand,
        String type,
        @JsonProperty("billing_address") PayPalAddressInfo billingAddress,
        @JsonProperty("verification_method") String verificationMethod,
        @JsonProperty("experience_context") PayPalExperienceContext experienceContext,
        PayPalSourceAttributes attributes
) {

    /**
     * 카드 번호, 보안코드 및 {@code vaultId}가 평문 노출되지 않도록 마스킹해 반환합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "PayPalCardSourceInfo[brand=" + brand
                + ", lastDigits=" + lastDigits
                + ", expiry=" + expiry
                + ", number=" + (number != null ? "[MASKED]" : "null")
                + ", securityCode=" + (securityCode != null ? "[MASKED]" : "null")
                + ", vaultId=" + (vaultId != null ? "[MASKED]" : "null") + "]";
    }
}
