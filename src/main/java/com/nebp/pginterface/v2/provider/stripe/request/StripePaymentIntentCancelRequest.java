package com.nebp.pginterface.v2.provider.stripe.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 스트라이프 {@code POST /v1/payment_intents/{id}/cancel} 미매입·미완료 인텐트 취소 요청 본문 레코드입니다.
 *
 * @param cancellationReason 취소 사유({@code duplicate}, {@code fraudulent}, {@code requested_by_customer}, {@code abandoned}, 선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record StripePaymentIntentCancelRequest(
        String cancellationReason
) {

    /**
     * 취소 사유 미지정 기본 취소 요청을 생성합니다.
     *
     * @return 빈 취소 요청 인스턴스
     */
    public static StripePaymentIntentCancelRequest empty() {
        return new StripePaymentIntentCancelRequest(null);
    }

    /**
     * 공식 취소 사유를 지정한 인텐트 취소 요청을 생성합니다.
     *
     * @param cancellationReason 공식 취소 사유 문자열
     * @return 취소 사유가 포함된 요청 인스턴스
     */
    public static StripePaymentIntentCancelRequest ofReason(String cancellationReason) {
        return new StripePaymentIntentCancelRequest(cancellationReason);
    }
}
