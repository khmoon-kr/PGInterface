package com.nebp.pginterface.v2.provider.stripe.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 스트라이프 {@code payment_method_options[card]} 중첩 옵션 레코드입니다.
 *
 * @param requestThreeDSecure 3D Secure 요청 정책({@code automatic}, {@code any}, {@code challenge}, 선택)
 * @param setupFutureUsage 카드 수단 한정 향후 사용 설정({@code on_session}, {@code off_session}, {@code none}, 선택)
 * @param captureMethod 카드 수단 한정 매입 방식({@code manual} 등, 선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record StripeCardPaymentMethodOption(
        @JsonProperty("request_three_d_secure") String requestThreeDSecure,
        @JsonProperty("setup_future_usage") String setupFutureUsage,
        @JsonProperty("capture_method") String captureMethod
) {

    /**
     * 지정된 3D Secure 요청 정책만 설정한 카드 결제수단 옵션을 생성합니다.
     *
     * @param policy {@code automatic}, {@code any} 또는 {@code challenge}
     * @return 카드 3DS 요청 옵션 인스턴스
     */
    public static StripeCardPaymentMethodOption ofThreeDSecure(String policy) {
        return new StripeCardPaymentMethodOption(policy, null, null);
    }
}
