package com.nebp.pginterface.v2.provider.tosspayments.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 토스페이먼츠 결제 조회 응답({@code Payment.failure})에 포함되는 결제 실패 상세 정보를
 * 역직렬화하는 불변 DTO 레코드입니다.
 *
 * @param code 오류 타입을 나타내는 토스페이먼츠 에러 코드
 * @param message 실패 사유를 설명하는 에러 메시지
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossPaymentsFailureInfo(
        String code,
        String message
) {
}
