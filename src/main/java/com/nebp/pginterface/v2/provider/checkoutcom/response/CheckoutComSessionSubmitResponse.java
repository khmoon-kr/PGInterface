package com.nebp.pginterface.v2.provider.checkoutcom.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.checkoutcom.model.CheckoutComSessionActionInfo;

/**
 * 체크아웃닷컴(Checkout.com) Flow 세션 제출({@code POST /payment-sessions/{id}/submit}) 및
 * 사전 세션 없는 즉시 완료({@code POST /payment-sessions/complete}) API의 응답 본문을 표현하는
 * 불변 레코드입니다.
 *
 * <p>{@code /payment-sessions/complete} 호출 시 함께 반환될 수 있는 {@code paymentSessionSecret}이
 * 로그로 노출되지 않도록 {@link #toString()}에서 {@code [MASKED]}로 출력합니다.
 *
 * @param id 생성된 결제 식별자(예: {@code pay_...})
 * @param status 세션 제출 결과 상태(예: {@code Approved}, {@code Action Required}, {@code Declined}, {@code Pending})
 * @param type 처리된 결제 수단 유형(예: {@code card}, {@code alipay_cn})
 * @param action 3DS 또는 외부 결제창 리다이렉트 등 추가 고객 액션 정보(선택)
 * @param paymentSessionId 함께 생성된 결제 세션 식별자(예: {@code ps_...}, {@code /complete} 응답 시 선택)
 * @param paymentSessionSecret 함께 생성된 결제 세션 시크릿({@link #toString()}에서 마스킹, 선택)
 * @param declineReason 거절 사유 요약 문자열(거절 시 선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CheckoutComSessionSubmitResponse(
        String id,
        String status,
        String type,
        CheckoutComSessionActionInfo action,
        @JsonProperty("payment_session_id") String paymentSessionId,
        @JsonProperty("payment_session_secret") String paymentSessionSecret,
        @JsonProperty("decline_reason") String declineReason
) {

    /**
     * 로그나 디버그 출력 시 {@code paymentSessionSecret} 평문이 노출되지 않도록 마스킹합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "CheckoutComSessionSubmitResponse[id=" + id
                + ", status=" + status
                + ", type=" + type
                + ", action=" + action
                + ", paymentSessionId=" + paymentSessionId
                + ", paymentSessionSecret=" + (paymentSessionSecret != null ? "[MASKED]" : "null")
                + ", declineReason=" + declineReason + "]";
    }
}
