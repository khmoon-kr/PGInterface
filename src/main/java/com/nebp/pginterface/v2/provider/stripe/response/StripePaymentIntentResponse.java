package com.nebp.pginterface.v2.provider.stripe.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.stripe.model.StripeErrorDetail;
import com.nebp.pginterface.v2.provider.stripe.model.StripeNextActionInfo;
import java.util.List;
import java.util.Map;

/**
 * 스트라이프 {@code PaymentIntent} 생성·확정·매입·취소·조회 API의 공통 JSON 응답 레코드입니다.
 *
 * <p>프론트엔드 SDK 연동에 사용되는 {@code clientSecret}({@code pi_..._secret_...})이 로그나 디버그 출력에
 * 노출되지 않도록 {@link #toString()}에서 항상 {@code [MASKED]}로 출력합니다.
 *
 * @param id PaymentIntent 고유 식별자({@code pi_...})
 * @param object 리소스 타입({@code payment_intent})
 * @param amount 최소 통화 단위 총 결제 요청 금액
 * @param amountCapturable 수동 매입 대기 중인 매입 가능 금액
 * @param amountReceived 실제 매입 완료된 누적 수령 금액
 * @param currency 3자리 소문자 ISO 통화 코드
 * @param status 현재 상태({@code requires_payment_method}, {@code requires_confirmation}, {@code requires_action}, {@code processing}, {@code requires_capture}, {@code canceled}, {@code succeeded})
 * @param captureMethod 매입 방식({@code automatic}, {@code automatic_async}, {@code manual})
 * @param confirmationMethod 확정 방식({@code automatic}, {@code manual})
 * @param clientSecret 프론트엔드 확정용 클라이언트 시크릿({@link #toString()} 마스킹 대상)
 * @param customer 연결된 고객 식별자({@code cus_...})
 * @param paymentMethod 사용된 결제수단 식별자({@code pm_...})
 * @param latestCharge 가장 최근 생성된 Charge 식별자({@code ch_...} 또는 {@code py_...})
 * @param setupFutureUsage 결제 후 수단 저장 용도({@code on_session}, {@code off_session})
 * @param description 거래 설명 문자열
 * @param receiptEmail 영수증 발송 이메일
 * @param nextAction {@code requires_action} 상태일 때 수행할 3DS·리다이렉트 조치 상세
 * @param lastPaymentError 직전 승인 시도에서 발생한 오류 상세
 * @param cancellationReason 취소 완료 시 기록된 취소 사유
 * @param canceledAt 취소 시각(Unix epoch 초)
 * @param created 생성 시각(Unix epoch 초)
 * @param livemode 라이브 운영 환경 여부
 * @param paymentMethodTypes 허용 결제수단 타입 목록
 * @param metadata 키-값 메타데이터 맵
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StripePaymentIntentResponse(
        String id,
        String object,
        Long amount,
        @JsonProperty("amount_capturable") Long amountCapturable,
        @JsonProperty("amount_received") Long amountReceived,
        String currency,
        String status,
        @JsonProperty("capture_method") String captureMethod,
        @JsonProperty("confirmation_method") String confirmationMethod,
        @JsonProperty("client_secret") String clientSecret,
        String customer,
        @JsonProperty("payment_method") String paymentMethod,
        @JsonProperty("latest_charge") String latestCharge,
        @JsonProperty("setup_future_usage") String setupFutureUsage,
        String description,
        @JsonProperty("receipt_email") String receiptEmail,
        @JsonProperty("next_action") StripeNextActionInfo nextAction,
        @JsonProperty("last_payment_error") StripeErrorDetail lastPaymentError,
        @JsonProperty("cancellation_reason") String cancellationReason,
        @JsonProperty("canceled_at") Long canceledAt,
        Long created,
        Boolean livemode,
        @JsonProperty("payment_method_types") List<String> paymentMethodTypes,
        Map<String, String> metadata
) {

    /**
     * 응답 컬렉션 및 메타데이터 맵을 불변 사본으로 방어적 복사합니다.
     */
    public StripePaymentIntentResponse {
        paymentMethodTypes = (paymentMethodTypes != null) ? List.copyOf(paymentMethodTypes) : null;
        metadata = (metadata != null) ? Map.copyOf(metadata) : null;
    }

    /**
     * {@code clientSecret} 평문이 로그나 예외 문자열에 유출되지 않도록 {@code [MASKED]}로 가린 문자열을 반환합니다.
     *
     * @return {@code clientSecret}이 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "StripePaymentIntentResponse[id=" + id
                + ", status=" + status
                + ", amount=" + amount
                + ", amountCapturable=" + amountCapturable
                + ", amountReceived=" + amountReceived
                + ", currency=" + currency
                + ", captureMethod=" + captureMethod
                + ", clientSecret=[MASKED]"
                + ", customer=" + customer
                + ", paymentMethod=" + paymentMethod
                + ", latestCharge=" + latestCharge + "]";
    }
}
