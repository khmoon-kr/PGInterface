package com.nebp.pginterface.v2.provider.paypal.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalLinkInfo;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalMoneyInfo;
import java.util.List;

/**
 * 페이팔 Payments v2 선승인 단건 조회·재승인({@code /v2/payments/authorizations/{authorization_id}})
 * 응답 본문 레코드입니다.
 *
 * @param id 페이팔 승인(Authorization) 고유 ID
 * @param status 승인 상태({@code CREATED}, {@code CAPTURED}, {@code DENIED}, {@code PARTIALLY_CAPTURED}, {@code VOIDED}, {@code PENDING})
 * @param amount 승인 통화·금액
 * @param invoiceId 가맹점 송장 번호({@code invoice_id})
 * @param customId 가맹점 커스텀 대사 ID({@code custom_id})
 * @param expirationTime 승인 만료 일시(ISO-8601, 기본 29일 유효)
 * @param createTime 승인 생성 일시(ISO-8601)
 * @param updateTime 최종 갱신 일시(ISO-8601)
 * @param links 관련 HATEOAS 링크 목록({@code self}, {@code capture}, {@code void}, {@code reauthorize})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PayPalAuthorizationResponse(
        String id,
        String status,
        PayPalMoneyInfo amount,
        @JsonProperty("invoice_id") String invoiceId,
        @JsonProperty("custom_id") String customId,
        @JsonProperty("expiration_time") String expirationTime,
        @JsonProperty("create_time") String createTime,
        @JsonProperty("update_time") String updateTime,
        List<PayPalLinkInfo> links
) {

    /**
     * HATEOAS 링크 목록을 불변 리스트로 방어적 복사합니다.
     */
    public PayPalAuthorizationResponse {
        links = (links != null) ? List.copyOf(links) : List.of();
    }
}
