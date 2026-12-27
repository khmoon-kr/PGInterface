package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 카드 유효기간(월·연도)을 표현하는 월드페이 엑세스 하위 모델 레코드입니다.
 *
 * @param month 유효기간 월(1~12)
 * @param year 유효기간 4자리 연도(예: {@code 2030})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayAccessExpiryDateInfo(
        Integer month,
        Integer year
) {

    /**
     * 월과 4자리 연도로 {@link WorldpayAccessExpiryDateInfo}를 생성합니다.
     *
     * @param month 유효기간 월(1~12)
     * @param year 유효기간 4자리 연도
     * @return 생성된 {@link WorldpayAccessExpiryDateInfo}
     */
    public static WorldpayAccessExpiryDateInfo of(int month, int year) {
        return new WorldpayAccessExpiryDateInfo(month, year);
    }
}
