package com.nebp.pginterface.v2.provider.checkoutcom.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 체크아웃닷컴(Checkout.com) 사기 탐지(Fraud Detection) 요청 설정 및 평가 결과({@code risk})를
 * 표현하는 불변 레코드입니다.
 *
 * @param enabled 리스크 검사 활성화 여부(요청 시 선택)
 * @param flagged 위험 거래로 플래그 지정되었는지 여부(응답)
 * @param score 리스크 평가 점수(응답, 선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComRiskInfo(
        Boolean enabled,
        Boolean flagged,
        Double score
) {
}
