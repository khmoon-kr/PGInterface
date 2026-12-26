package com.nebp.pginterface.v2.provider.tosspayments.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 토스페이먼츠 API 호출 실패 시 반환되는 오류 응답 본문({@code code}, {@code message})을
 * 역직렬화하는 불변 DTO 레코드입니다.
 *
 * @param code 토스페이먼츠 표준 에러 코드
 * @param message 토스페이먼츠 에러 상세 메시지
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossPaymentsErrorResponse(
        String code,
        String message
) {
}
