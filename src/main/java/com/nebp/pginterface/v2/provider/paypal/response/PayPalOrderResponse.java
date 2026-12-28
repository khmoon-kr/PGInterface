package com.nebp.pginterface.v2.provider.paypal.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalLinkInfo;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalPayerInfo;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalPaymentSource;
import com.nebp.pginterface.v2.provider.paypal.model.PayPalPurchaseUnit;
import java.util.List;

/**
 * 페이팔 Orders v2 주문 생성·단건 조회·승인·매입({@code /v2/checkout/orders}) 응답 본문 레코드입니다.
 *
 * <p>Web SDK v6 프론트엔드의 {@code createOrder()} 콜백에는 본 응답의 {@link #id()}를
 * {@code { orderId: response.id() }} 형태로 전달하며, 매입 완료 후에는 {@code purchaseUnits[0].payments.captures}에서
 * 최종 매입 ID와 정산 수수료 분해 내역을 확인할 수 있습니다.
 *
 * @param id 페이팔 주문 고유 ID(예: {@code "5O190127TN364715T"})
 * @param intent 주문 처리 의도({@code "CAPTURE"} 또는 {@code "AUTHORIZE"})
 * @param status 주문 상태({@code CREATED}, {@code SAVED}, {@code APPROVED}, {@code VOIDED}, {@code COMPLETED}, {@code PAYER_ACTION_REQUIRED})
 * @param paymentSource 결제에 사용된 결제수단 상세 정보
 * @param purchaseUnits 주문 구매 단위 및 승인·매입 트랜잭션 목록
 * @param payer 구매자 정보
 * @param createTime 주문 생성 시각(ISO-8601)
 * @param updateTime 주문 최종 갱신 시각(ISO-8601)
 * @param links HATEOAS 링크 목록({@code self}, {@code payer-action}, {@code capture} 등)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PayPalOrderResponse(
        String id,
        String intent,
        String status,
        @JsonProperty("payment_source") PayPalPaymentSource paymentSource,
        @JsonProperty("purchase_units") List<PayPalPurchaseUnit> purchaseUnits,
        PayPalPayerInfo payer,
        @JsonProperty("create_time") String createTime,
        @JsonProperty("update_time") String updateTime,
        List<PayPalLinkInfo> links
) {

    /**
     * 구매 단위 및 링크 목록을 각각 불변 리스트로 방어적 복사합니다.
     */
    public PayPalOrderResponse {
        purchaseUnits = (purchaseUnits != null) ? List.copyOf(purchaseUnits) : List.of();
        links = (links != null) ? List.copyOf(links) : List.of();
    }
}
