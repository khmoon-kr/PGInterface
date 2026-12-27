package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 부분 승인 또는 증액 승인(Incremental Authorization) 응답에서 누적 승인 금액 정보를 담는
 * {@code amounts} 모델 레코드입니다.
 *
 * @param totalAuthorized 현재까지 승인된 총 금액(최소 통화 단위)
 * @param currency ISO 4217 통화 코드
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldpayAccessAmountsInfo(
        Long totalAuthorized,
        String currency
) {
}
