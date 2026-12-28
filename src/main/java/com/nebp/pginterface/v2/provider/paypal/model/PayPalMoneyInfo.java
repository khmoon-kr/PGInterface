package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 페이팔 통화 코드와 금액 문자열 쌍({@code currency_code}, {@code value})을 표현하는 불변 레코드입니다.
 *
 * @param currencyCode 3자리 ISO-4217 통화 코드(예: {@code "USD"}, {@code "EUR"}, {@code "JPY"})
 * @param value 통화별 소수점 규격을 따르는 금액 문자열(예: {@code "25.00"})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalMoneyInfo(
        @JsonProperty("currency_code") String currencyCode,
        String value
) {

    /**
     * 통화 코드와 금액 문자열로 {@link PayPalMoneyInfo}를 생성합니다.
     *
     * @param currencyCode ISO-4217 통화 코드
     * @param value 금액 문자열
     * @return {@link PayPalMoneyInfo} 인스턴스
     */
    public static PayPalMoneyInfo of(String currencyCode, String value) {
        return new PayPalMoneyInfo(currencyCode, value);
    }
}
