package com.nebp.pginterface.v2.provider.stripe.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 스트라이프 3DS·외부 인증 리다이렉트 시 {@code next_action.redirect_to_url}에 포함되는 URL 정보 레코드입니다.
 *
 * @param returnUrl 고객 인증 완료 후 복귀할 가맹점 {@code return_url}
 * @param url 고객 브라우저를 이동시킬 스트라이프 또는 발급사 인증 페이지 URL
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StripeRedirectToUrlInfo(
        @JsonProperty("return_url") String returnUrl,
        String url
) {
}
