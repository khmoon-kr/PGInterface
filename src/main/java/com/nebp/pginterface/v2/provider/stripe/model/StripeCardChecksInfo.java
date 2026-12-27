package com.nebp.pginterface.v2.provider.stripe.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 스트라이프 카드 PaymentMethod의 주소(AVS) 및 CVC 검증 결과({@code card.checks}) 레코드입니다.
 *
 * @param addressLine1Check 청구 주소 기본 줄 검증 결과({@code pass}, {@code fail}, {@code unavailable}, {@code unchecked})
 * @param addressPostalCodeCheck 우편번호 검증 결과
 * @param cvcCheck CVC 보안 코드 검증 결과
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StripeCardChecksInfo(
        @JsonProperty("address_line1_check") String addressLine1Check,
        @JsonProperty("address_postal_code_check") String addressPostalCodeCheck,
        @JsonProperty("cvc_check") String cvcCheck
) {
}
