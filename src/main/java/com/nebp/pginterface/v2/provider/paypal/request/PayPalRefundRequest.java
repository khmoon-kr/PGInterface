package com.nebp.pginterface.v2.provider.paypal.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalMoneyInfo;

/**
 * 페이팔 Payments v2 매입 건 환불({@code POST /v2/payments/captures/{capture_id}/refund}) 요청 본문 레코드입니다.
 *
 * @param amount 부분 환불 통화·금액(전액 환불 시 {@code null} 생략)
 * @param customId 가맹점 대사용 외부 환불 ID({@code custom_id}, 선택)
 * @param invoiceId 가맹점 외부 송장 번호({@code invoice_id}, 선택)
 * @param noteToPayer 구매자에게 노출할 환불 사유({@code note_to_payer}, 선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalRefundRequest(
        PayPalMoneyInfo amount,
        @JsonProperty("custom_id") String customId,
        @JsonProperty("invoice_id") String invoiceId,
        @JsonProperty("note_to_payer") String noteToPayer
) {

    /**
     * 금액을 생략하여 매입 전액을 환불하는 요청 객체를 생성합니다.
     *
     * @return 전액 환불용 {@link PayPalRefundRequest}
     */
    public static PayPalRefundRequest fullRefund() {
        return new PayPalRefundRequest(null, null, null, null);
    }

    /**
     * 지정 통화·금액과 사유로 부분 환불 요청 객체를 생성합니다.
     *
     * @param currencyCode ISO-4217 통화 코드
     * @param value 환불 금액 문자열
     * @param noteToPayer 환불 사유(선택)
     * @return 부분 환불용 {@link PayPalRefundRequest}
     */
    public static PayPalRefundRequest partial(String currencyCode, String value, String noteToPayer) {
        return new PayPalRefundRequest(PayPalMoneyInfo.of(currencyCode, value), null, null, noteToPayer);
    }
}
