package com.nebp.pginterface.v2.provider.stripe.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

/**
 * 스트라이프 {@code Refund} 생성·조회 API의 JSON 응답 레코드입니다.
 *
 * @param id 환불 고유 식별자({@code re_...})
 * @param object 리소스 타입({@code refund})
 * @param amount 최소 통화 단위 환불 금액
 * @param currency 3자리 소문자 ISO 통화 코드
 * @param paymentIntent 연관된 {@code PaymentIntent} 식별자({@code pi_...})
 * @param charge 연관된 {@code Charge} 식별자({@code ch_...})
 * @param balanceTransaction 정산 잔액 원장 트랜잭션 식별자({@code txn_...})
 * @param status 환불 상태({@code pending}, {@code requires_action}, {@code succeeded}, {@code failed}, {@code canceled})
 * @param reason 환불 사유({@code duplicate}, {@code fraudulent}, {@code requested_by_customer} 등)
 * @param receiptNumber 환불 영수증 번호
 * @param failureReason 환불 실패 시 사유 코드
 * @param created 생성 시각(Unix epoch 초)
 * @param metadata 키-값 메타데이터 맵
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StripeRefundResponse(
        String id,
        String object,
        Long amount,
        String currency,
        @JsonProperty("payment_intent") String paymentIntent,
        String charge,
        @JsonProperty("balance_transaction") String balanceTransaction,
        String status,
        String reason,
        @JsonProperty("receipt_number") String receiptNumber,
        @JsonProperty("failure_reason") String failureReason,
        Long created,
        Map<String, String> metadata
) {

    /**
     * 메타데이터 맵을 불변 사본으로 방어적 복사합니다.
     */
    public StripeRefundResponse {
        metadata = (metadata != null) ? Map.copyOf(metadata) : null;
    }
}
