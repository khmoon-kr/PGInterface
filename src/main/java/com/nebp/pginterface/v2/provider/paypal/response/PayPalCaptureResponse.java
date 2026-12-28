package com.nebp.pginterface.v2.provider.paypal.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalFeeBreakdown;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalLinkInfo;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalMoneyInfo;
import java.util.List;

/**
 * 페이팔 Payments v2 승인 매입 실행 및 매입 단건 조회
 * ({@code /v2/payments/authorizations/{id}/capture}, {@code /v2/payments/captures/{capture_id}})
 * 응답 본문 레코드입니다.
 *
 * @param id 페이팔 매입(Capture) 고유 ID
 * @param status 매입 상태({@code COMPLETED}, {@code DECLINED}, {@code PARTIALLY_REFUNDED}, {@code PENDING}, {@code REFUNDED})
 * @param amount 매입 통화·금액
 * @param finalCapture 최종 매입 여부({@code final_capture})
 * @param invoiceId 가맹점 송장 번호({@code invoice_id})
 * @param customId 가맹점 커스텀 대사 ID({@code custom_id})
 * @param sellerReceivableBreakdown 총액·페이팔 수수료·정산 순액 분해({@code seller_receivable_breakdown})
 * @param createTime 매입 생성 시각(ISO-8601)
 * @param updateTime 최종 갱신 시각(ISO-8601)
 * @param links 관련 HATEOAS 링크 목록({@code self}, {@code refund}, {@code up})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PayPalCaptureResponse(
        String id,
        String status,
        PayPalMoneyInfo amount,
        @JsonProperty("final_capture") Boolean finalCapture,
        @JsonProperty("invoice_id") String invoiceId,
        @JsonProperty("custom_id") String customId,
        @JsonProperty("seller_receivable_breakdown") PayPalFeeBreakdown sellerReceivableBreakdown,
        @JsonProperty("create_time") String createTime,
        @JsonProperty("update_time") String updateTime,
        List<PayPalLinkInfo> links
) {

    /**
     * HATEOAS 링크 목록을 불변 리스트로 방어적 복사합니다.
     */
    public PayPalCaptureResponse {
        links = (links != null) ? List.copyOf(links) : List.of();
    }
}
