package com.nebp.pginterface.v2.provider.paypal.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalCustomerInfo;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalLinkInfo;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalVaultTokenItem;
import java.util.List;

/**
 * 페이팔 고객별 저장 결제수단 토큰 목록 조회({@code GET /v3/vault/payment-tokens?customer_id=...})
 * 응답 본문 레코드입니다.
 *
 * @param totalItems 전체 저장 토큰 수({@code total_items}, 선택)
 * @param totalPages 전체 페이지 수({@code total_pages}, 선택)
 * @param customer 조회 대상 고객 식별 정보
 * @param paymentTokens 고객에게 저장된 영구 Vault 결제 토큰 목록({@code payment_tokens[]})
 * @param links 관련 HATEOAS 링크 목록
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PayPalCustomerPaymentTokensResponse(
        @JsonProperty("total_items") Integer totalItems,
        @JsonProperty("total_pages") Integer totalPages,
        PayPalCustomerInfo customer,
        @JsonProperty("payment_tokens") List<PayPalVaultTokenItem> paymentTokens,
        List<PayPalLinkInfo> links
) {

    /**
     * 토큰 목록 및 HATEOAS 링크 목록을 각각 불변 리스트로 방어적 복사합니다.
     */
    public PayPalCustomerPaymentTokensResponse {
        paymentTokens = (paymentTokens != null) ? List.copyOf(paymentTokens) : List.of();
        links = (links != null) ? List.copyOf(links) : List.of();
    }
}
