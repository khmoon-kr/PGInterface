package com.nebp.pginterface.v2.provider.naverpay.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 네이버페이 거래 완료(구매확정, {@code v1/purchase-confirm}) 응답의 {@code body} 객체를 표현하는
 * 불변 레코드입니다.
 *
 * @param paymentId 구매 확정된 네이버페이 결제번호
 * @param confirmTime 구매 확정 일시({@code yyyyMMddHHmmss})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayPurchaseConfirmBody(
        String paymentId,
        String confirmTime
) {
}
