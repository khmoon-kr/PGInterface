package com.nebp.pginterface.v2.provider.paypal.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalCustomerInfo;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalLinkInfo;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalPaymentSource;
import java.util.List;

/**
 * 페이팔 Payment Method Tokens(Vault v3) 영구 결제수단 토큰 발급·단건 조회
 * ({@code /v3/vault/payment-tokens}) 응답 본문 레코드입니다.
 *
 * <p>{@link #id()}는 이후 정기결제(MIT) 및 재결제 시 {@code payment_source.paypal.vault_id} 또는
 * {@code payment_source.card.vault_id}로 사용되는 영구 결제 자격이므로 브라우저로 노출하지 않고
 * 상위 애플리케이션에서 암호화 저장해야 하며, {@code toString()}에서도 {@code [MASKED]}로 출력됩니다.
 *
 * @param id 영구 Vault 결제수단 토큰 ID({@code toString()} 마스킹)
 * @param customer 연결된 페이팔·가맹점 고객 식별 정보({@code customer.id} 포함)
 * @param paymentSource 저장된 페이팔 지갑 또는 카드 마스킹 정보
 * @param links 관련 HATEOAS 링크 목록({@code self}, {@code delete})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PayPalPaymentTokenResponse(
        String id,
        PayPalCustomerInfo customer,
        @JsonProperty("payment_source") PayPalPaymentSource paymentSource,
        List<PayPalLinkInfo> links
) {

    /**
     * HATEOAS 링크 목록을 불변 리스트로 방어적 복사합니다.
     */
    public PayPalPaymentTokenResponse {
        links = (links != null) ? List.copyOf(links) : List.of();
    }

    /**
     * 영구 Vault 결제 토큰 ID가 로그에 평문 노출되지 않도록 마스킹해 반환합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "PayPalPaymentTokenResponse[id=" + (id != null ? "[MASKED]" : "null")
                + ", customer=" + customer
                + ", paymentSource=" + paymentSource + "]";
    }
}
