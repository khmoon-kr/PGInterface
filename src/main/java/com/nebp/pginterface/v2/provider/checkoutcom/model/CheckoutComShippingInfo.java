package com.nebp.pginterface.v2.provider.checkoutcom.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 체크아웃닷컴(Checkout.com) 배송지({@code shipping}) 정보를 표현하는 불변 레코드입니다.
 *
 * @param address 배송지 주소(선택)
 * @param phone 수령인 연락처(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComShippingInfo(
        CheckoutComAddressInfo address,
        CheckoutComPhoneInfo phone
) {
}
