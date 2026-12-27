package com.nebp.pginterface.v2.provider.omise.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 오미세(Omise) REST API가 HTTP {@code 4xx} 또는 {@code 5xx} 실패 시 반환하는
 * 표준 오류 본문({@code "object": "error"})을 표현하는 불변 레코드입니다.
 *
 * @param object 리소스 객체 타입({@code "error"})
 * @param location 해당 오류 설명 문서 URI(예: {@code https://www.omise.co/api-errors#not-found})
 * @param code 오미세 에러 코드(예: {@code authentication_failure}, {@code invalid_card_token}, {@code failed_capture})
 * @param message 사람이 읽을 수 있는 오류 설명 메시지
 * @param error 일부 {@code 5xx} 게이트웨이 오류에서 {@code message} 대신 반환되는 폴백 오류 텍스트
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OmiseErrorResponse(
        String object,
        String location,
        String code,
        String message,
        String error
) {
}
