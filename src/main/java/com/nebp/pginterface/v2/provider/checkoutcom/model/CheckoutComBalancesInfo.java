package com.nebp.pginterface.v2.provider.checkoutcom.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 체크아웃닷컴(Checkout.com) 결제 단건 조회 응답의 승인·취소·매입·환불 잔액 요약({@code balances})을
 * 표현하는 불변 레코드입니다.
 *
 * @param totalAuthorized 누적 승인 총액
 * @param totalVoided 누적 승인 취소(Void) 총액
 * @param availableToVoid 잔여 승인 취소 가능 금액
 * @param totalCaptured 누적 매입(Capture) 총액
 * @param availableToCapture 잔여 매입 가능 금액
 * @param totalRefunded 누적 환불(Refund) 총액
 * @param availableToRefund 잔여 환불 가능 금액
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComBalancesInfo(
        @JsonProperty("total_authorized") Long totalAuthorized,
        @JsonProperty("total_voided") Long totalVoided,
        @JsonProperty("available_to_void") Long availableToVoid,
        @JsonProperty("total_captured") Long totalCaptured,
        @JsonProperty("available_to_capture") Long availableToCapture,
        @JsonProperty("total_refunded") Long totalRefunded,
        @JsonProperty("available_to_refund") Long availableToRefund
) {
}
