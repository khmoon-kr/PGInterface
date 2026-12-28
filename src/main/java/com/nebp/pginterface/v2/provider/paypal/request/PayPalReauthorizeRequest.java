package com.nebp.pginterface.v2.provider.paypal.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalMoneyInfo;

/**
 * 페이팔 Payments v2 승인 재연장({@code POST /v2/payments/authorizations/{authorization_id}/reauthorize})
 * 요청 본문 레코드입니다.
 *
 * @param amount 재승인할 통화·금액(생략 시 기존 승인 금액 유지)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalReauthorizeRequest(
        PayPalMoneyInfo amount
) {
}
