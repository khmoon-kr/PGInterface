package com.nebp.pginterface.v2.provider.tosspayments.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 토스페이먼츠 결제 응답({@code Payment.discount})의 카드사·퀵계좌이체 즉시 할인 프로모션 정보를
 * 역직렬화하는 불변 DTO 레코드입니다.
 *
 * @param amount 즉시 할인 프로모션이 적용된 금액
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossPaymentsDiscountInfo(
        Long amount
) {
}
