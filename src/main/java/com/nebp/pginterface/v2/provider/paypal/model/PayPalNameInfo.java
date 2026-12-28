package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 페이팔 구매자 또는 수령인 성명({@code name})을 표현하는 불변 레코드입니다.
 *
 * @param givenName 이름({@code given_name}, 선택)
 * @param surname 성({@code surname}, 선택)
 * @param fullName 전체 성명({@code full_name}, 배송지 수령인용 선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalNameInfo(
        @JsonProperty("given_name") String givenName,
        String surname,
        @JsonProperty("full_name") String fullName
) {
}
