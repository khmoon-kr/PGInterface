package com.nebp.pginterface.v2.provider.tosspayments.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 토스페이먼츠 결제 응답 내 간편결제(토스페이 등) 상세 정보를 역직렬화하는 불변 DTO 레코드입니다.
 *
 * @param provider 선택한 간편결제사명
 * @param amount 간편결제사를 통해 결제된 금액
 * @param discountAmount 간편결제 즉시 할인 금액
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossPaymentsEasyPayInfo(
        String provider,
        Long amount,
        Long discountAmount
) {
}
