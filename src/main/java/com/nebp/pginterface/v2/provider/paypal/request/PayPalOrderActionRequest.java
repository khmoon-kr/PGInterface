package com.nebp.pginterface.v2.provider.paypal.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalPaymentSource;

/**
 * 페이팔 Orders v2 주문 승인({@code POST /v2/checkout/orders/{id}/authorize}) 및
 * 주문 매입({@code POST /v2/checkout/orders/{id}/capture})의 선택적 요청 본문 레코드입니다.
 *
 * <p>Web SDK v6 {@code onApprove(data)} 이후 구매자 승인이 이미 완료된 주문을 매입·승인할 때는
 * 빈 객체({@link #empty()}) 또는 {@code null}을 전달할 수 있습니다.
 *
 * @param paymentSource 매입·승인 시점에 함께 확정할 결제수단 소스 정보(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalOrderActionRequest(
        @JsonProperty("payment_source") PayPalPaymentSource paymentSource
) {

    /**
     * 추가 본문 필드 없이 빈 JSON 객체({@code {}})를 전송하는 기본 요청을 반환합니다.
     *
     * @return 빈 {@link PayPalOrderActionRequest}
     */
    public static PayPalOrderActionRequest empty() {
        return new PayPalOrderActionRequest(null);
    }
}
