package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 월드페이 엑세스(Worldpay Access) 결제·부분매입·부분취소·부분환불·증액승인 요청에서
 * 통화 코드와 최소 통화 단위 금액(minor units)을 표현하는 금액 레코드입니다.
 *
 * @param currency ISO 4217 3자리 통화 코드(예: {@code "GBP"}, {@code "USD"}, {@code "KRW"})
 * @param amount 통화별 최소 단위 정수 금액(카드 저장 전용 검증 시 {@code 0} 가능)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessValueInfo(
        String currency,
        Long amount
) {

    /**
     * 통화 코드와 최소 단위 정수 금액으로 {@link WorldpayAccessValueInfo}를 생성합니다.
     *
     * @param currency ISO 4217 통화 코드
     * @param amount 최소 통화 단위 금액
     * @return 생성된 {@link WorldpayAccessValueInfo}
     */
    public static WorldpayAccessValueInfo of(String currency, long amount) {
        return new WorldpayAccessValueInfo(currency, amount);
    }
}
