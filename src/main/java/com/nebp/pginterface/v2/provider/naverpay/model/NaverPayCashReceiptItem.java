package com.nebp.pginterface.v2.provider.naverpay.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 네이버페이 현금영수증 금액 조회({@code v2/receipt/cash-amount}) 응답 {@code body[]} 배열의
 * 결제번호별 결과 항목을 표현하는 불변 레코드입니다.
 *
 * @param paymentId 네이버페이 결제번호
 * @param resultCode 건별 조회 결과 코드({@code Success}, {@code InvalidPaymentId}, {@code CancelNotComplete} 등)
 * @param resultMessage 건별 조회 결과 메시지
 * @param cashReceiptAmount 현금영수증 발행 대상 금액 상세({@code resultCode}가 {@code Success}일 때 제공)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayCashReceiptItem(
        String paymentId,
        String resultCode,
        String resultMessage,
        NaverPayCashReceiptAmountDetail cashReceiptAmount
) {
}
