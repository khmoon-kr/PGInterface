package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 페이팔 주문 구매 단위의 개별 상품 항목({@code purchase_units[].items[]})을 표현하는 불변 레코드입니다.
 *
 * @param name 상품명(필수)
 * @param quantity 주문 수량 문자열(필수, 예: {@code "1"})
 * @param description 상품 설명(선택)
 * @param sku 가맹점 SKU 코드(선택)
 * @param category 상품 분류({@code DIGITAL_GOODS}, {@code PHYSICAL_GOODS}, {@code DONATION}, 선택)
 * @param unitAmount 개당 단가({@code unit_amount}, 필수)
 * @param tax 개당 세액(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalOrderItemInfo(
        String name,
        String quantity,
        String description,
        String sku,
        String category,
        @JsonProperty("unit_amount") PayPalMoneyInfo unitAmount,
        PayPalMoneyInfo tax
) {
}
