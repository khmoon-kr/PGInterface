package com.nebp.pginterface.v2.provider.tosspayments.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 토스페이먼츠 결제 취소 API({@code POST /v1/payments/{paymentKey}/cancel}) 요청 본문을
 * 표현하는 불변 DTO 레코드입니다.
 *
 * <p>{@code @JsonInclude(NON_NULL)} 설정을 통해 전액 취소 시 {@code cancelAmount} 등
 * 지정되지 않은 선택 필드가 JSON 본문에 직렬화되지 않도록 생략합니다.
 *
 * @param cancelReason 결제 취소 사유(필수)
 * @param cancelAmount 부분 취소 금액(전액 취소 시 {@code null})
 * @param taxFreeAmount 취소 금액 중 면세 금액(선택)
 * @param taxExemptionAmount 취소 금액 중 과세 제외 금액(선택)
 * @param currency 취소 통화 코드(선택, 예: {@code KRW}, {@code USD})
 * @param cancelRequestId 가맹점 취소 요청 식별자(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TossPaymentsCancelRequest(
        String cancelReason,
        Long cancelAmount,
        Long taxFreeAmount,
        Long taxExemptionAmount,
        String currency,
        String cancelRequestId
) {

    /**
     * 취소 사유와 취소 금액만으로 취소 요청 DTO를 생성합니다.
     *
     * @param cancelReason 결제 취소 사유
     * @param cancelAmount 부분 취소 금액(전액 취소 시 {@code null})
     */
    public TossPaymentsCancelRequest(String cancelReason, Long cancelAmount) {
        this(cancelReason, cancelAmount, null, null, null, null);
    }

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
