package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 월드페이 FraudSight 위험도 평가 결과({@code fraud})를 담는 응답 모델 레코드입니다.
 *
 * @param outcome 위험도 판정 결과(예: {@code "lowRisk"}, {@code "review"}, {@code "highRisk"})
 * @param score 위험도 점수(실수 값)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldpayAccessFraudResultInfo(
        String outcome,
        Double score
) {
}
