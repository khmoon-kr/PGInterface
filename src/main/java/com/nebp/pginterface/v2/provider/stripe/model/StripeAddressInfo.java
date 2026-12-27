package com.nebp.pginterface.v2.provider.stripe.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 스트라이프 고객 및 결제수단 청구지에 공통으로 사용되는 주소({@code address}) 레코드입니다.
 *
 * @param city 도시·시/군/구
 * @param country 2자리 ISO 3166-1 alpha-2 국가 코드(예: {@code US}, {@code KR})
 * @param line1 기본 주소 줄
 * @param line2 상세 주소 줄
 * @param postalCode 우편번호
 * @param state 주·도·광역 행정구역
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record StripeAddressInfo(
        String city,
        String country,
        String line1,
        String line2,
        @JsonProperty("postal_code") String postalCode,
        String state
) {
}
