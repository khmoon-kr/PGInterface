package com.nebp.pginterface.v2.provider.checkoutcom.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * 체크아웃닷컴(Checkout.com) API가 HTTP {@code 4xx} 또는 {@code 5xx} 실패 시 반환하는
 * 표준 JSON 오류 본문을 표현하는 불변 레코드입니다.
 *
 * @param requestId 체크아웃닷컴 요청 추적 식별자(예: {@code 0HL80RJLS76I7})
 * @param errorType 상위 오류 유형(예: {@code request_invalid}, {@code processing_error})
 * @param errorCodes 세부 오류 코드 목록(예: {@code ["payment_source_required"]})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CheckoutComErrorResponse(
        @JsonProperty("request_id") String requestId,
        @JsonProperty("error_type") String errorType,
        @JsonProperty("error_codes") List<String> errorCodes
) {

    /**
     * 세부 오류 코드 목록을 방어적으로 복사하며 {@code null}이면 빈 불변 리스트로 정규화합니다.
     */
    public CheckoutComErrorResponse {
        errorCodes = (errorCodes != null) ? List.copyOf(errorCodes) : List.of();
    }
}
