package com.nebp.pginterface.v2.provider.tosspayments.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 토스페이먼츠 빌링키 자동결제 승인 API({@code POST /v1/billing/{billingKey}}) 요청 본문을
 * 표현하는 불변 DTO 레코드입니다.
 *
 * @param customerKey 가맹점 고객 식별자
 * @param amount 결제 요청 금액
 * @param orderId 가맹점 주문 번호
 * @param orderName 주문명
 * @param customerEmail 고객 이메일(선택)
 * @param customerName 고객명(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TossPaymentsBillingChargeRequest(
        String customerKey,
        long amount,
        String orderId,
        String orderName,
        String customerEmail,
        String customerName
) {
}
