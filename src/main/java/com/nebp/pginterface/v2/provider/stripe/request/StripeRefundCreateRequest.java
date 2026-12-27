package com.nebp.pginterface.v2.provider.stripe.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Map;
import org.springframework.util.StringUtils;

/**
 * 스트라이프 {@code POST /v1/refunds} 전액·부분 환불 생성 요청 본문 레코드입니다.
 *
 * @param paymentIntent 환불 대상 {@code PaymentIntent} 식별자({@code pi_...}, {@code charge} 미지정 시 필수)
 * @param charge 환불 대상 {@code Charge} 식별자({@code ch_...}, {@code paymentIntent} 미지정 시 필수)
 * @param amount 환불할 최소 통화 단위 양수 금액(미지정 시 잔여 매입액 전액 환불)
 * @param reason 환불 사유({@code duplicate}, {@code fraudulent}, {@code requested_by_customer}, 선택)
 * @param refundApplicationFee Connect 플랫폼 수수료 비례 환불 여부(선택)
 * @param reverseTransfer Connect 하위 계정 정산 이체 역전 여부(선택)
 * @param metadata 환불 원장 추적용 키-값 메타데이터(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record StripeRefundCreateRequest(
        String paymentIntent,
        String charge,
        Long amount,
        String reason,
        Boolean refundApplicationFee,
        Boolean reverseTransfer,
        Map<String, String> metadata
) {

    /**
     * 환불 대상 식별자({@code paymentIntent} 또는 {@code charge}) 존재 여부와 부분 환불 금액 양수 조건을 검증합니다.
     */
    public StripeRefundCreateRequest {
        if (!StringUtils.hasText(paymentIntent) && !StringUtils.hasText(charge)) {
            throw new IllegalArgumentException("Either paymentIntent or charge must be provided");
        }
        if (amount != null && amount <= 0) {
            throw new IllegalArgumentException("amount must be positive when specified");
        }
        metadata = (metadata != null) ? Map.copyOf(metadata) : null;
    }

    /**
     * 지정된 {@code PaymentIntent}에 대한 전액 환불 요청을 생성합니다.
     *
     * @param paymentIntent 대상 {@code pi_...} 식별자
     * @param reason 환불 사유(선택)
     * @param metadata 환불 메타데이터(선택)
     * @return 전액 환불 요청 인스턴스
     */
    public static StripeRefundCreateRequest fullForPaymentIntent(
            String paymentIntent,
            String reason,
            Map<String, String> metadata
    ) {
        return new StripeRefundCreateRequest(paymentIntent, null, null, reason, null, null, metadata);
    }

    /**
     * 지정된 {@code PaymentIntent}에 대한 부분 환불 요청을 생성합니다.
     *
     * @param paymentIntent 대상 {@code pi_...} 식별자
     * @param amount 부분 환불 금액(양수 필수)
     * @param reason 환불 사유(선택)
     * @param metadata 환불 메타데이터(선택)
     * @return 부분 환불 요청 인스턴스
     */
    public static StripeRefundCreateRequest partialForPaymentIntent(
            String paymentIntent,
            Long amount,
            String reason,
            Map<String, String> metadata
    ) {
        return new StripeRefundCreateRequest(paymentIntent, null, amount, reason, null, null, metadata);
    }
}
