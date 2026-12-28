package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * 페이팔 Orders v2의 주문 구매 단위({@code purchase_units[]})를 표현하는 불변 레코드입니다.
 *
 * @param referenceId 가맹점 구매 단위 식별자(미지정 시 페이팔 기본값 {@code "default"})
 * @param description 구매 설명(선택)
 * @param customId 가맹점 대사용 커스텀 식별자({@code custom_id}, 선택)
 * @param invoiceId 가맹점 주문·송장 고유 번호({@code invoice_id}, 중복 결제 방지 활용, 선택)
 * @param softDescriptor 카드 명세서 표기 가맹점명({@code soft_descriptor}, 선택)
 * @param amount 통화·총액 및 세부 항목 분해(필수)
 * @param items 주문 상품 상세 목록(선택)
 * @param shipping 배송지 정보(선택)
 * @param payments 승인·매입·환불 결과 트랜잭션 모음(응답 전용)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalPurchaseUnit(
        @JsonProperty("reference_id") String referenceId,
        String description,
        @JsonProperty("custom_id") String customId,
        @JsonProperty("invoice_id") String invoiceId,
        @JsonProperty("soft_descriptor") String softDescriptor,
        PayPalOrderAmountInfo amount,
        List<PayPalOrderItemInfo> items,
        PayPalShippingInfo shipping,
        PayPalPaymentCollection payments
) {

    /**
     * 상품 목록이 전달된 경우 불변 리스트로 방어적 복사합니다.
     */
    public PayPalPurchaseUnit {
        items = (items != null) ? List.copyOf(items) : null;
    }

    /**
     * 주문번호({@code invoiceId})와 통화·금액으로 기본 단일 구매 단위를 생성합니다.
     *
     * @param referenceId 구매 단위 참조 ID(예: {@code "default"})
     * @param invoiceId 가맹점 고유 주문번호
     * @param currencyCode ISO-4217 통화 코드(예: {@code "USD"})
     * @param value 결제 금액 문자열(예: {@code "25.00"})
     * @return {@link PayPalPurchaseUnit} 인스턴스
     */
    public static PayPalPurchaseUnit of(String referenceId, String invoiceId, String currencyCode, String value) {
        return new PayPalPurchaseUnit(
                referenceId,
                null,
                null,
                invoiceId,
                null,
                PayPalOrderAmountInfo.of(currencyCode, value),
                null,
                null,
                null
        );
    }
}
