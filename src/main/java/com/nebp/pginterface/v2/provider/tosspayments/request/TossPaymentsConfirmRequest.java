package com.nebp.pginterface.v2.provider.tosspayments.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 토스페이먼츠 일반결제 승인 API({@code POST /v1/payments/confirm}) 요청 본문을
 * 표현하는 불변 DTO 레코드입니다.
 *
 * @param paymentKey 결제창 인증 결과로 전달받은 PG 결제 키
 * @param orderId 가맹점 주문 번호
 * @param amount 승인 요청 결제 금액
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossPaymentsConfirmRequest(
        String paymentKey,
        String orderId,
        long amount
) {
}
