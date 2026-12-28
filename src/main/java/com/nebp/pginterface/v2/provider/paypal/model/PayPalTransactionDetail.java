package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * 주문 구매 단위 하위({@code purchase_units[].payments})에 포함되는 개별 승인(Authorization)·매입(Capture)·환불(Refund)
 * 트랜잭션 상세를 표현하는 불변 레코드입니다.
 *
 * @param id 페이팔 트랜잭션 고유 ID({@code capture_id}, {@code authorization_id}, {@code refund_id})
 * @param status 상태({@code COMPLETED}, {@code CREATED}, {@code PENDING}, {@code DECLINED}, {@code VOIDED} 등)
 * @param amount 트랜잭션 통화·금액
 * @param finalCapture 최종 매입 여부({@code final_capture}, 매입 건 전용)
 * @param invoiceId 가맹점 송장 번호({@code invoice_id}, 선택)
 * @param customId 가맹점 커스텀 대사 ID({@code custom_id}, 선택)
 * @param sellerReceivableBreakdown 매입 수수료·정산 금액 분해(매입 건 전용)
 * @param sellerPayableBreakdown 환불 수수료·정산 금액 분해(환불 건 전용)
 * @param expirationTime 승인 만료 시각(승인 건 전용, ISO-8601)
 * @param createTime 생성 시각(ISO-8601)
 * @param updateTime 최종 갱신 시각(ISO-8601)
 * @param links 관련 HATEOAS 링크 목록
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalTransactionDetail(
        String id,
        String status,
        PayPalMoneyInfo amount,
        @JsonProperty("final_capture") Boolean finalCapture,
        @JsonProperty("invoice_id") String invoiceId,
        @JsonProperty("custom_id") String customId,
        @JsonProperty("seller_receivable_breakdown") PayPalFeeBreakdown sellerReceivableBreakdown,
        @JsonProperty("seller_payable_breakdown") PayPalFeeBreakdown sellerPayableBreakdown,
        @JsonProperty("expiration_time") String expirationTime,
        @JsonProperty("create_time") String createTime,
        @JsonProperty("update_time") String updateTime,
        List<PayPalLinkInfo> links
) {

    /**
     * HATEOAS 링크 목록이 전달된 경우 불변 리스트로 방어적 복사합니다.
     */
    public PayPalTransactionDetail {
        links = (links != null) ? List.copyOf(links) : null;
    }
}
