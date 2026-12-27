package com.nebp.pginterface.v2.provider.stripe.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 스트라이프 Customer 응답의 인보이스·구독 기본 설정({@code invoice_settings}) 레코드입니다.
 *
 * @param defaultPaymentMethod 고객에게 연결된 기본 {@code PaymentMethod} 식별자({@code pm_...})
 * @param footer 인보이스 하단 문구(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StripeInvoiceSettingsInfo(
        @JsonProperty("default_payment_method") String defaultPaymentMethod,
        String footer
) {
}
