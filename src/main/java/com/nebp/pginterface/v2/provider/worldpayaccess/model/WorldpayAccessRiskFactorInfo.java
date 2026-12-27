package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 월드페이 엑세스 승인 응답의 CVC·AVS 검증 위험 요인({@code riskFactors} 배열 항목)을
 * 표현하는 모델 레코드입니다.
 *
 * @param risk 검증 결과 상태(예: {@code "notMatched"}, {@code "notChecked"}, {@code "notSupplied"})
 * @param type 검증 항목 구분(예: {@code "cvc"}, {@code "avs"})
 * @param detail AVS 세부 검증 대상(예: {@code "address"}, {@code "postcode"}, CVC인 경우 {@code null})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldpayAccessRiskFactorInfo(
        String risk,
        String type,
        String detail
) {
}
