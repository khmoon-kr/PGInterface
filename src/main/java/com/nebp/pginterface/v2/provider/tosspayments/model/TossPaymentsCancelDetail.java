package com.nebp.pginterface.v2.provider.tosspayments.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.OffsetDateTime;

/**
 * 토스페이먼츠 결제 응답의 취소 이력 배열({@code cancels}) 개별 항목을 표현하는 불변 DTO 레코드입니다.
 *
 * @param transactionKey 취소 거래 고유 키
 * @param cancelReason 취소 사유
 * @param cancelAmount 취소 금액
 * @param canceledAt 취소 처리 시각
 * @param refundableAmount 취소 후 남은 환불 가능 잔액
 * @param cancelStatus 취소 처리 상태(예: {@code DONE})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossPaymentsCancelDetail(
        String transactionKey,
        String cancelReason,
        Long cancelAmount,
        OffsetDateTime canceledAt,
        Long refundableAmount,
        String cancelStatus
) {
}
