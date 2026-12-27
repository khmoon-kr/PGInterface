package com.nebp.pginterface.v2.provider.stripe.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nebp.pginterface.v2.provider.stripe.model.StripeErrorDetail;

/**
 * 스트라이프 HTTP {@code 4xx}/{@code 5xx} 오류 응답의 최상위 래퍼({@code { "error": { ... } }}) 레코드입니다.
 *
 * @param error 스트라이프 오류 상세 객체
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StripeErrorResponse(
        StripeErrorDetail error
) {
}
