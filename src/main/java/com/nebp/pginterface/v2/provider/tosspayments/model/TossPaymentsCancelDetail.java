package com.nebp.pginterface.v2.provider.tosspayments.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.OffsetDateTime;

/**
 * 토스페이먼츠 결제 응답의 취소 이력 배열({@code cancels}) 개별 항목({@code Cancel} 객체)을
 * 표현하는 불변 DTO 레코드입니다.
 *
 * @param transactionKey 취소 거래 고유 키
 * @param cancelReason 결제 취소 사유
 * @param cancelAmount 결제 취소 금액
 * @param canceledAt 결제 취소 처리 시각
 * @param taxFreeAmount 취소 금액 중 면세 금액
 * @param taxExemptionAmount 취소 금액 중 과세 제외 금액
 * @param refundableAmount 취소 후 남은 환불 가능 잔액
 * @param cardDiscountAmount 카드 즉시할인에서 취소된 금액
 * @param transferDiscountAmount 계좌 결제 즉시할인에서 취소된 금액
 * @param easyPayDiscountAmount 간편결제 포인트·쿠폰·즉시할인에서 취소된 금액
 * @param receiptKey 취소 건 현금영수증 키(해당 시)
 * @param cancelStatus 취소 처리 상태(예: {@code DONE})
 * @param cancelRequestId 취소 요청 식별자(비동기 취소 해당 시)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossPaymentsCancelDetail(
        String transactionKey,
        String cancelReason,
        Long cancelAmount,
        OffsetDateTime canceledAt,
        Long taxFreeAmount,
        Long taxExemptionAmount,
        Long refundableAmount,
        Long cardDiscountAmount,
        Long transferDiscountAmount,
        Long easyPayDiscountAmount,
        String receiptKey,
        String cancelStatus,
        String cancelRequestId
) {
}
