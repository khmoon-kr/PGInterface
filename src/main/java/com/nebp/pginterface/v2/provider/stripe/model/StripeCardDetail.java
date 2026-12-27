package com.nebp.pginterface.v2.provider.stripe.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 스트라이프 PaymentMethod 응답에 포함되는 비민감 카드 메타데이터({@code card}) 레코드입니다.
 *
 * @param brand 카드 브랜드(예: {@code visa}, {@code mastercard}, {@code amex})
 * @param country 카드 발급 국가 2자리 ISO 코드
 * @param expMonth 만료 월(1~12)
 * @param expYear 4자리 만료 연도
 * @param fingerprint 동일 카드 식별용 스트라이프 지문 해시
 * @param funding 카드 자금 유형({@code credit}, {@code debit}, {@code prepaid}, {@code unknown})
 * @param last4 카드 번호 끝 4자리
 * @param checks AVS·CVC 검증 결과 상세
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StripeCardDetail(
        String brand,
        String country,
        @JsonProperty("exp_month") Integer expMonth,
        @JsonProperty("exp_year") Integer expYear,
        String fingerprint,
        String funding,
        String last4,
        StripeCardChecksInfo checks
) {
}
