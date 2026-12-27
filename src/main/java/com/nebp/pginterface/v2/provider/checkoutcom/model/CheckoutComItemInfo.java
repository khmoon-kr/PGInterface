package com.nebp.pginterface.v2.provider.checkoutcom.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 체크아웃닷컴(Checkout.com) 주문 상품 품목({@code items[]}) 정보를 표현하는 불변 레코드입니다.
 *
 * @param name 상품명
 * @param quantity 주문 수량
 * @param unitPrice 단가(통화 최소 단위 정수)
 * @param reference 가맹점 상품 식별 코드(선택)
 * @param totalAmount 품목 총액(통화 최소 단위 정수, 선택)
 * @param taxAmount 품목 세액(통화 최소 단위 정수, 선택)
 * @param discountAmount 품목 할인 금액(통화 최소 단위 정수, 선택)
 * @param url 상품 상세 페이지 URL(선택)
 * @param imageUrl 상품 이미지 URL(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComItemInfo(
        String name,
        Integer quantity,
        @JsonProperty("unit_price") Long unitPrice,
        String reference,
        @JsonProperty("total_amount") Long totalAmount,
        @JsonProperty("tax_amount") Long taxAmount,
        @JsonProperty("discount_amount") Long discountAmount,
        String url,
        @JsonProperty("image_url") String imageUrl
) {
}
