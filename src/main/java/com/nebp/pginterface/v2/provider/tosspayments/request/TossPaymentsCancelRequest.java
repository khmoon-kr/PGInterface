package com.nebp.pginterface.v2.provider.tosspayments.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 토스페이먼츠 결제 취소 API({@code POST /v1/payments/{paymentKey}/cancel}) 요청 본문을
 * 표현하는 불변 DTO 레코드입니다.
 *
 * <p>{@code @JsonInclude(NON_NULL)} 설정을 통해 전액 취소 시 {@code cancelAmount}가
 * JSON 본문에 직렬화되지 않도록 생략합니다.
 *
 * @param cancelReason 결제 취소 사유
 * @param cancelAmount 부분 취소 금액(전액 취소 시 {@code null})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TossPaymentsCancelRequest(
        String cancelReason,
        Long cancelAmount
) {

    /**
     * 취소 금액 필드를 비워 전액 취소를 요청하는 DTO를 생성합니다.
     *
     * @param cancelReason 취소 사유
     * @return 전액 취소용 {@link TossPaymentsCancelRequest}
     */
    public static TossPaymentsCancelRequest fullCancel(String cancelReason) {
        return new TossPaymentsCancelRequest(cancelReason, null);
    }

    /**
     * 지정한 금액만큼 부분 취소를 요청하는 DTO를 생성합니다.
     *
     * @param cancelReason 취소 사유
     * @param cancelAmount 부분 취소 금액
     * @return 부분 취소용 {@link TossPaymentsCancelRequest}
     */
    public static TossPaymentsCancelRequest partialCancel(String cancelReason, long cancelAmount) {
        return new TossPaymentsCancelRequest(cancelReason, cancelAmount);
    }
}
