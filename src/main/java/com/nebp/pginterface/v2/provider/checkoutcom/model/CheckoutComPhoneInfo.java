package com.nebp.pginterface.v2.provider.checkoutcom.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 체크아웃닷컴(Checkout.com) 고객·청구지·배송지 전화번호 정보를 표현하는 불변 레코드입니다.
 *
 * @param countryCode 국제 전화 국가 번호(예: {@code +1}, {@code +44}, {@code +82})
 * @param number 국가 번호를 제외한 전화번호
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComPhoneInfo(
        @JsonProperty("country_code") String countryCode,
        String number
) {
}
