package com.nebp.pginterface.v2.provider.stripe.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.util.StringUtils;

/**
 * 스트라이프 {@code POST /v1/payment_methods/{id}/attach} 결제수단-고객 연결 요청 본문 레코드입니다.
 *
 * @param customer 결제수단을 연결할 스트라이프 고객 식별자({@code cus_...}, 필수)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StripePaymentMethodAttachRequest(
        String customer
) {

    /**
     * 연결 대상 고객 식별자({@code customer})가 비어 있지 않은지 검증합니다.
     */
    public StripePaymentMethodAttachRequest {
        if (!StringUtils.hasText(customer)) {
            throw new IllegalArgumentException("customer must not be blank");
        }
    }
}
