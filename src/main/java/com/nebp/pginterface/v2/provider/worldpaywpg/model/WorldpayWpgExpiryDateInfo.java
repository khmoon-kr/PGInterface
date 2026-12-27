package com.nebp.pginterface.v2.provider.worldpaywpg.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 월드페이 WPG 카드 유효기간({@code <expiryDate><date month="MM" year="YYYY"/></expiryDate>})을
 * 표현하는 모델 레코드입니다.
 *
 * @param month 유효기간 월(1~12, XML 직렬화 시 2자리 0-패딩 적용)
 * @param year 유효기간 4자리 연도(예: {@code 2030})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayWpgExpiryDateInfo(
        Integer month,
        Integer year
) {

    /**
     * 월과 4자리 연도로 {@link WorldpayWpgExpiryDateInfo}를 생성합니다.
     *
     * @param month 유효기간 월(1~12)
     * @param year 유효기간 4자리 연도
     * @return 생성된 {@link WorldpayWpgExpiryDateInfo}
     */
    public static WorldpayWpgExpiryDateInfo of(int month, int year) {
        return new WorldpayWpgExpiryDateInfo(month, year);
    }
}
