package com.nebp.pginterface.v2.provider.stripe.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.nebp.pginterface.v2.provider.stripe.model.StripeCardPaymentMethodOption;

/**
 * 스트라이프 {@code POST /v1/payment_intents/{id}/confirm} 승인 확정 요청 본문 레코드입니다.
 *
 * @param paymentMethod 확정 시점에 지정·교체할 {@code PaymentMethod} 식별자({@code pm_...}, 선택)
 * @param returnUrl 3DS·리다이렉트 인증 완료 후 복귀할 URL(선택)
 * @param offSession 오프세션 과금 여부(선택)
 * @param captureMethod 매입 방식 오버라이드({@code automatic}, {@code manual} 등, 선택)
 * @param setupFutureUsage 향후 사용을 위한 수단 저장 설정({@code on_session}, {@code off_session}, 선택)
 * @param receiptEmail 영수증 발송 이메일(선택)
 * @param cardOptions 카드 3D Secure 요청 옵션(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record StripePaymentIntentConfirmRequest(
        String paymentMethod,
        String returnUrl,
        Boolean offSession,
        String captureMethod,
        String setupFutureUsage,
        String receiptEmail,
        StripeCardPaymentMethodOption cardOptions
) {

    /**
     * 추가 파라미터 없이 기존 인텐트에 설정된 수단으로 확정하는 빈 요청을 반환합니다.
     *
     * @return 빈 확정 요청 인스턴스
     */
    public static StripePaymentIntentConfirmRequest empty() {
        return new StripePaymentIntentConfirmRequest(null, null, null, null, null, null, null);
    }

    /**
     * 결제수단 식별자와 3DS 복귀 URL을 지정해 인텐트를 확정하는 요청을 생성합니다.
     *
     * @param paymentMethod 사용할 {@code pm_...} 식별자
     * @param returnUrl 3DS 인증 복귀 URL(선택)
     * @return 결제수단 지정 확정 요청
     */
    public static StripePaymentIntentConfirmRequest of(String paymentMethod, String returnUrl) {
        return new StripePaymentIntentConfirmRequest(paymentMethod, returnUrl, null, null, null, null, null);
    }
}
