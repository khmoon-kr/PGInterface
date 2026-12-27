package com.nebp.pginterface.v2.provider.worldpayaccess.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nebp.pginterface.v2.provider.worldpayaccess.model.WorldpayAccessValidationErrorDetail;
import java.util.List;

/**
 * 월드페이 엑세스(Worldpay Access) API가 HTTP 4xx·5xx 오류 발생 시 반환하는 표준 오류 응답 본문
 * 레코드입니다.
 *
 * @param errorName 월드페이 오류 식별자(예: {@code "bodyDoesNotMatchSchema"}, {@code "headerIsMissing"})
 * @param message 오류 요약 설명 메시지
 * @param headerName 헤더 관련 오류 시 문제가 된 HTTP 헤더 이름(선택)
 * @param validationErrors 스키마 검증 실패 시 필드별 상세 검증 오류 목록(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldpayAccessErrorResponse(
        String errorName,
        String message,
        String headerName,
        List<WorldpayAccessValidationErrorDetail> validationErrors
) {

    /**
     * 검증 오류 목록이 {@code null}이 아닌 경우 불변 리스트 사본으로 방어적 복사합니다.
     */
    public WorldpayAccessErrorResponse {
        validationErrors = (validationErrors != null) ? List.copyOf(validationErrors) : null;
    }
}
