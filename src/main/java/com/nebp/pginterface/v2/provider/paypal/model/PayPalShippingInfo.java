package com.nebp.pginterface.v2.provider.paypal.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 페이팔 구매 단위의 배송 수령인 및 배송지({@code purchase_units[].shipping})를 표현하는 불변 레코드입니다.
 *
 * @param type 배송 유형({@code SHIPPING}, {@code PICKUP_IN_PERSON} 등, 선택)
 * @param name 수령인 성명(선택)
 * @param address 배송지 주소(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PayPalShippingInfo(
        String type,
        PayPalNameInfo name,
        PayPalAddressInfo address
) {
}
