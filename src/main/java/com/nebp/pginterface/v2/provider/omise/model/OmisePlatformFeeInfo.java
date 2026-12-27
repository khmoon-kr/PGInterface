package com.nebp.pginterface.v2.provider.omise.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 오미세(Omise) 플랫폼 수수료 설정 및 결과({@code platform_fee})를 표현하는 불변 레코드입니다.
 *
 * @param fixed 정액 플랫폼 수수료(통화 최소 단위 정수, 선택)
 * @param amount 계산된 최종 플랫폼 수수료 금액(응답 전용, 선택)
 * @param percentage 정률 플랫폼 수수료 비율(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record OmisePlatformFeeInfo(
        Long fixed,
        Long amount,
        Double percentage
) {
}
