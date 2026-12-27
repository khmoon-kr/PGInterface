package com.nebp.pginterface.v2.provider.stripe.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 스트라이프 PaymentIntent·SetupIntent가 {@code requires_action} 상태일 때 고객 추가 조치를 안내하는
 * {@code next_action} 정보 레코드입니다.
 *
 * @param type 추가 조치 유형(예: {@code redirect_to_url}, {@code use_stripe_sdk})
 * @param redirectToUrl 브라우저 리다이렉트 인증 URL 상세({@code type=redirect_to_url}일 때 포함)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StripeNextActionInfo(
        String type,
        @JsonProperty("redirect_to_url") StripeRedirectToUrlInfo redirectToUrl
) {
}
