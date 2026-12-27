package com.nebp.pginterface.v2.provider.worldpaywpg.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 월드페이 WPG XML의 {@code <amount value="..." currencyCode="..." exponent="..." debitCreditIndicator="..."/>}
 * 요소를 표현하는 금액 모델 레코드입니다.
 *
 * @param currencyCode ISO 4217 3자리 통화 코드(예: {@code "GBP"}, {@code "EUR"}, {@code "KRW"})
 * @param exponent 통화 소수점 지수(예: {@code 2}는 10^2 소수 단위, {@code 0}은 원화 등 무소수 통화)
 * @param value 최소 통화 단위 정수 금액
 * @param debitCreditIndicator 차변·대변 구분자(선택, 예: {@code "credit"}, {@code "debit"})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayWpgAmountInfo(
        String currencyCode,
        Integer exponent,
        Long value,
        String debitCreditIndicator
) {

    /**
     * 통화 코드, 소수점 지수 및 최소 단위 금액으로 기본 {@link WorldpayWpgAmountInfo}를 생성합니다.
     *
     * @param currencyCode ISO 4217 통화 코드
     * @param exponent 통화 소수점 지수
     * @param value 최소 단위 정수 금액
     * @return 생성된 {@link WorldpayWpgAmountInfo}
     */
    public static WorldpayWpgAmountInfo of(String currencyCode, int exponent, long value) {
        return new WorldpayWpgAmountInfo(currencyCode, exponent, value, null);
    }

    /**
     * 매입·환불 요청 등에 필요한 {@code debitCreditIndicator="credit"}이 포함된 금액 정보를 생성합니다.
     *
     * @param currencyCode ISO 4217 통화 코드
     * @param exponent 통화 소수점 지수
     * @param value 최소 단위 정수 금액
     * @return {@code debitCreditIndicator="credit"}이 설정된 {@link WorldpayWpgAmountInfo}
     */
    public static WorldpayWpgAmountInfo credit(String currencyCode, int exponent, long value) {
        return new WorldpayWpgAmountInfo(currencyCode, exponent, value, "credit");
    }
}
