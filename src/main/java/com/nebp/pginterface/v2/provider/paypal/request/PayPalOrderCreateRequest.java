package com.nebp.pginterface.v2.provider.paypal.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalPaymentSource;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalPurchaseUnit;
import java.util.List;

/**
 * 페이팔 Orders v2 주문 생성({@code POST /v2/checkout/orders}) 요청 본문 레코드입니다.
 *
 * <p>Web SDK v6의 {@code createOrder()} 콜백용 표준 체크아웃·Card Fields 주문 생성뿐만 아니라,
 * Vault에 저장된 {@code vault_id}를 {@code payment_source}에 지정한 서버 주도 정기결제(MIT) 즉시 매입/승인도
 * 동일 엔드포인트로 호출합니다.
 *
 * @param intent 결제 처리 의도({@code "CAPTURE"}: 즉시 매입, {@code "AUTHORIZE"}: 승인 후 분리 매입)
 * @param purchaseUnits 주문 구매 단위 목록(필수, 최소 1개)
 * @param paymentSource 결제수단 소스 및 Web SDK v6 경험 설정·Vault 토큰 정보(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalOrderCreateRequest(
        String intent,
        @JsonProperty("purchase_units") List<PayPalPurchaseUnit> purchaseUnits,
        @JsonProperty("payment_source") PayPalPaymentSource paymentSource
) {

    /**
     * 구매 단위 목록을 불변 리스트로 방어적 복사합니다.
     */
    public PayPalOrderCreateRequest {
        purchaseUnits = (purchaseUnits != null) ? List.copyOf(purchaseUnits) : null;
    }

    /**
     * 즉시 매입({@code CAPTURE}) 의도의 주문 생성 요청을 조립합니다.
     *
     * @param purchaseUnits 구매 단위 목록
     * @param paymentSource 결제수단 소스(선택)
     * @return {@link PayPalOrderCreateRequest} 인스턴스
     */
    public static PayPalOrderCreateRequest ofCapture(
            List<PayPalPurchaseUnit> purchaseUnits,
            PayPalPaymentSource paymentSource
    ) {
        return new PayPalOrderCreateRequest("CAPTURE", purchaseUnits, paymentSource);
    }

    /**
     * 선승인 후 매입({@code AUTHORIZE}) 의도의 주문 생성 요청을 조립합니다.
     *
     * @param purchaseUnits 구매 단위 목록
     * @param paymentSource 결제수단 소스(선택)
     * @return {@link PayPalOrderCreateRequest} 인스턴스
     */
    public static PayPalOrderCreateRequest ofAuthorize(
            List<PayPalPurchaseUnit> purchaseUnits,
            PayPalPaymentSource paymentSource
    ) {
        return new PayPalOrderCreateRequest("AUTHORIZE", purchaseUnits, paymentSource);
    }
}
