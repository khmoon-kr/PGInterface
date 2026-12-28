package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 페이팔 REST 응답에 포함되는 HATEOAS 링크({@code links[]}) 항목을 표현하는 불변 레코드입니다.
 *
 * @param href 대상 리소스 또는 승인 페이지 전체 URL
 * @param rel 링크 관계 식별자(예: {@code self}, {@code payer-action}, {@code approve}, {@code capture})
 * @param method 권장 HTTP 메서드(예: {@code GET}, {@code POST}, {@code PATCH}, {@code DELETE})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalLinkInfo(
        String href,
        String rel,
        String method
) {
}
