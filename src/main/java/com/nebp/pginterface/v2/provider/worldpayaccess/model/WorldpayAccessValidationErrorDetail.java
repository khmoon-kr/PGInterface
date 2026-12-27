package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 월드페이 엑세스 HTTP 4xx 검증 오류 응답 본문의 {@code validationErrors} 배열 항목을
 * 표현하는 하위 오류 상세 레코드입니다.
 *
 * @param errorName 필드 단위 검증 오류 식별자(예: {@code "fieldMustBeNumber"}, {@code "stringIsTooShort"})
 * @param message 사람이 읽을 수 있는 검증 오류 설명 메시지
 * @param jsonPath 검증 오류가 발생한 요청 JSON 경로(예: {@code "$.instruction.value.amount"})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldpayAccessValidationErrorDetail(
        String errorName,
        String message,
        String jsonPath
) {
}
