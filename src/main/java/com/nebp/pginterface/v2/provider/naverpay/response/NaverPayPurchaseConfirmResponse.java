package com.nebp.pginterface.v2.provider.naverpay.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nebp.pginterface.v2.provider.naverpay.model.NaverPayPurchaseConfirmBody;

/**
 * 네이버페이 거래 완료(구매확정, {@code POST .../payments/v1/purchase-confirm}) 응답 레코드입니다.
 *
 * @param code 결과 코드({@code Success})
 * @param message 응답 메시지
 * @param body 구매 확정된 결제번호 및 확정 일시를 담은 본문 객체
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayPurchaseConfirmResponse(
        String code,
        String message,
        NaverPayPurchaseConfirmBody body
) {
}
