package com.nebp.pginterface.v2.provider.paypal.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalCustomerInfo;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalLinkInfo;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalPaymentSource;
import java.util.List;

/**
 * 페이팔 Payment Method Tokens(Vault v3) 임시 설정 토큰 생성·조회
 * ({@code /v3/vault/setup-tokens}) 응답 본문 레코드입니다.
 *
 * <p>Web SDK v6 프론트엔드의 {@code createVaultSetupToken()} 콜백에는 본 응답의 {@link #id()}를
 * {@code { setupToken: response.id() }} 형태로 반환해 구매자 동의 팝업/리디렉션을 시작합니다.
 *
 * @param id 발급된 임시 Vault Setup Token ID
 * @param customer 페이팔이 생성·연결한 고객 식별 정보
 * @param status 설정 토큰 상태({@code CREATED}, {@code PAYER_ACTION_REQUIRED}, {@code APPROVED}, {@code VAULTED}, {@code TOKENIZED})
 * @param paymentSource 저장 대상 결제수단 상세 정보
 * @param links 관련 HATEOAS 링크 목록({@code self}, {@code approve})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PayPalSetupTokenResponse(
        String id,
        PayPalCustomerInfo customer,
        String status,
        @JsonProperty("payment_source") PayPalPaymentSource paymentSource,
        List<PayPalLinkInfo> links
) {

    /**
     * HATEOAS 링크 목록을 불변 리스트로 방어적 복사합니다.
     */
    public PayPalSetupTokenResponse {
        links = (links != null) ? List.copyOf(links) : List.of();
    }
}
