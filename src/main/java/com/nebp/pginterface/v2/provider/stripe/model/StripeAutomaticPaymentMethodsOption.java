package com.nebp.pginterface.v2.provider.stripe.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 스트라이프 PaymentIntent 및 SetupIntent의 {@code automatic_payment_methods} 중첩 옵션 레코드입니다.
 *
 * @param enabled 대시보드 기반 자동 결제수단 활성화 여부({@code automatic_payment_methods[enabled]})
 * @param allowRedirects 리다이렉트 기반 결제수단 허용 정책({@code always} 또는 {@code never}, 선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record StripeAutomaticPaymentMethodsOption(
        Boolean enabled,
        @JsonProperty("allow_redirects") String allowRedirects
) {

    /**
     * 기본 리다이렉트 허용 정책으로 자동 결제수단을 활성화하는 옵션을 생성합니다.
     *
     * @return {@code enabled=true} 옵션 인스턴스
     */
    public static StripeAutomaticPaymentMethodsOption ofEnabled() {
        return new StripeAutomaticPaymentMethodsOption(Boolean.TRUE, null);
    }

    /**
     * 리다이렉트 결제수단을 제외({@code allow_redirects=never})하고 자동 결제수단을 활성화하는 옵션을 생성합니다.
     *
     * @return {@code enabled=true, allow_redirects=never} 옵션 인스턴스
     */
    public static StripeAutomaticPaymentMethodsOption withoutRedirects() {
        return new StripeAutomaticPaymentMethodsOption(Boolean.TRUE, "never");
    }
}
