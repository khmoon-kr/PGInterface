package com.nebp.pginterface.v2.provider.paypal.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalFeeBreakdown;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalLinkInfo;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalMoneyInfo;
import java.util.List;

/**
 * 페이팔 Payments v2 매입 환불 요청 및 환불 단건 조회
 * ({@code /v2/payments/captures/{id}/refund}, {@code /v2/payments/refunds/{refund_id}})
 * 응답 본문 레코드입니다.
 *
 * @param id 페이팔 환불(Refund) 고유 ID
 * @param status 환불 상태({@code CANCELLED}, {@code FAILED}, {@code PENDING}, {@code COMPLETED})
 * @param amount 환불 통화·금액
 * @param invoiceId 가맹점 송장 번호({@code invoice_id})
 * @param customId 가맹점 외부 환불 ID({@code custom_id})
 * @param noteToPayer 구매자에게 전달된 환불 사유({@code note_to_payer})
 * @param sellerPayableBreakdown 환불 총액·수수료 반환액·순차감액 분해({@code seller_payable_breakdown})
 * @param createTime 환불 생성 시각(ISO-8601)
 * @param updateTime 최종 갱신 시각(ISO-8601)
 * @param links 관련 HATEOAS 링크 목록
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PayPalRefundResponse(
        String id,
        String status,
        PayPalMoneyInfo amount,
        @JsonProperty("invoice_id") String invoiceId,
        @JsonProperty("custom_id") String customId,
        @JsonProperty("note_to_payer") String noteToPayer,
        @JsonProperty("seller_payable_breakdown") PayPalFeeBreakdown sellerPayableBreakdown,
        @JsonProperty("create_time") String createTime,
        @JsonProperty("update_time") String updateTime,
        List<PayPalLinkInfo> links
) {

    /**
     * HATEOAS 링크 목록을 불변 리스트로 방어적 복사합니다.
     */
    public PayPalRefundResponse {
        links = (links != null) ? List.copyOf(links) : List.of();
    }
}
