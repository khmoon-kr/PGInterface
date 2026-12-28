package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 페이팔 매입·환불 거래의 수수료 및 정산 금액 분해({@code seller_receivable_breakdown},
 * {@code seller_payable_breakdown})를 표현하는 불변 레코드입니다.
 *
 * @param grossAmount 총 거래·환불 금액({@code gross_amount})
 * @param paypalFee 페이팔 수수료 금액({@code paypal_fee})
 * @param netAmount 수수료 차감 후 정산 순액({@code net_amount})
 * @param totalRefundedAmount 누적 총 환불 금액({@code total_refunded_amount}, 환불 응답 전용)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalFeeBreakdown(
        @JsonProperty("gross_amount") PayPalMoneyInfo grossAmount,
        @JsonProperty("paypal_fee") PayPalMoneyInfo paypalFee,
        @JsonProperty("net_amount") PayPalMoneyInfo netAmount,
        @JsonProperty("total_refunded_amount") PayPalMoneyInfo totalRefundedAmount
) {
}
