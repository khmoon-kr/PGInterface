package com.nebp.pginterface.v2.provider.naverpay.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nebp.pginterface.v2.provider.naverpay.model.NaverPayErrorDetail;

/**
 * 네이버페이 API 실패 응답 본문을 역직렬화하는 오류 응답 레코드입니다.
 *
 * @param code 네이버페이 결과 코드(예: {@code Fail}, {@code InvalidMerchant}, {@code TimeExpired})
 * @param message 상세 오류 메시지
 * @param error 선택적 세부 오류 분류 객체
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayErrorResponse(
        String code,
        String message,
        NaverPayErrorDetail error
) {
}
