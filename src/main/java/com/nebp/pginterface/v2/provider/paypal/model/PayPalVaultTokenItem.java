package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * 고객별 Vault 결제수단 목록 조회({@code GET /v3/vault/payment-tokens?customer_id=...})의
 * 개별 저장 토큰 항목({@code payment_tokens[]})을 표현하는 불변 레코드입니다.
 *
 * @param id 영구 Vault 결제수단 토큰 ID({@code toString()} 마스킹)
 * @param customer 연결된 고객 식별 정보
 * @param paymentSource 저장된 페이팔 지갑 또는 카드 마스킹 정보
 * @param links 관련 HATEOAS 링크 목록
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalVaultTokenItem(
        String id,
        PayPalCustomerInfo customer,
        @JsonProperty("payment_source") PayPalPaymentSource paymentSource,
        List<PayPalLinkInfo> links
) {

    /**
     * HATEOAS 링크 목록을 불변 리스트로 방어적 복사합니다.
     */
    public PayPalVaultTokenItem {
        links = (links != null) ? List.copyOf(links) : null;
    }

    /**
     * 영구 결제 토큰 ID가 로그에 평문 노출되지 않도록 마스킹해 반환합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "PayPalVaultTokenItem[id=" + (id != null ? "[MASKED]" : "null")
                + ", customer=" + customer
                + ", paymentSource=" + paymentSource + "]";
    }
}
