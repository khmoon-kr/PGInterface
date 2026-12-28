package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 페이팔 주문 구매 단위({@code purchase_units[].amount})의 통화·총액 및 세부 분해 정보를 표현하는 불변 레코드입니다.
 *
 * @param currencyCode 3자리 ISO-4217 통화 코드
 * @param value 총 주문 금액 문자열
 * @param breakdown 항목별 금액 분해 정보(선택, {@code items} 지정 시 필수)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalOrderAmountInfo(
        @JsonProperty("currency_code") String currencyCode,
        String value,
        PayPalAmountBreakdown breakdown
) {

    /**
     * 세부 분해 없이 통화 코드와 총액만으로 {@link PayPalOrderAmountInfo}를 생성합니다.
     *
     * @param currencyCode ISO-4217 통화 코드
     * @param value 총액 문자열
     * @return {@link PayPalOrderAmountInfo} 인스턴스
     */
    public static PayPalOrderAmountInfo of(String currencyCode, String value) {
        return new PayPalOrderAmountInfo(currencyCode, value, null);
    }
}
