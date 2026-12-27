package com.nebp.pginterface.v2.provider.tosspayments.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 토스페이먼츠 빌링키 자동결제 승인 API({@code POST /v1/billing/{billingKey}}) 요청 본문을
 * 표현하는 불변 DTO 레코드입니다.
 *
 * @param customerKey 가맹점 고객 식별자(필수)
 * @param amount 결제 요청 금액(필수)
 * @param orderId 가맹점 주문 번호(필수)
 * @param orderName 주문명(필수)
 * @param customerEmail 구매자 이메일(선택)
 * @param customerName 구매자명(선택)
 * @param customerMobilePhone 구매자 휴대폰 번호(선택, 하이픈 제외 숫자)
 * @param taxFreeAmount 결제 금액 중 면세 금액(선택)
 * @param taxExemptionAmount 결제 금액 중 과세 제외 금액(선택)
 * @param cardInstallmentPlan 카드 할부 개월 수(선택, 일시불은 {@code 0})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record TossPaymentsBillingChargeRequest(
        String customerKey,
        long amount,
        String orderId,
        String orderName,
        String customerEmail,
        String customerName,
        String customerMobilePhone,
        Long taxFreeAmount,
        Long taxExemptionAmount,
        Integer cardInstallmentPlan
) {

    /**
     * 기본 필수 항목과 구매자 이메일·이름만으로 자동결제 요청 DTO를 생성합니다.
     *
     * @param customerKey 가맹점 고객 식별자(필수)
     * @param amount 결제 요청 금액(필수)
     * @param orderId 가맹점 주문 번호(필수)
     * @param orderName 주문명(필수)
     * @param customerEmail 구매자 이메일(선택)
     * @param customerName 구매자명(선택)
     */
    public TossPaymentsBillingChargeRequest(
            String customerKey,
            long amount,
            String orderId,
            String orderName,
            String customerEmail,
            String customerName
    ) {
        this(customerKey, amount, orderId, orderName, customerEmail, customerName, null, null, null, null);
    }
}
