package com.nebp.pginterface.v2.provider.checkoutcom.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 체크아웃닷컴(Checkout.com) 청구지·배송지 주소 정보를 표현하는 불변 레코드입니다.
 *
 * @param addressLine1 기본 주소 첫째 줄(선택)
 * @param addressLine2 상세 주소 둘째 줄(선택)
 * @param city 도시명(선택)
 * @param state 주·도·지역 코드(선택)
 * @param zip 우편번호(선택)
 * @param country ISO 3166-1 alpha-2 국가 코드(예: {@code GB}, {@code US}, {@code KR})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComAddressInfo(
        @JsonProperty("address_line1") String addressLine1,
        @JsonProperty("address_line2") String addressLine2,
        String city,
        String state,
        String zip,
        String country
) {
}
