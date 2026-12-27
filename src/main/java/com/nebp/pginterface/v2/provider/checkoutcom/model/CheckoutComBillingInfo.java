package com.nebp.pginterface.v2.provider.checkoutcom.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 체크아웃닷컴(Checkout.com) Payment Sessions(Flow) 요청의 청구지({@code billing}) 정보를
 * 표현하는 불변 레코드입니다.
 *
 * @param address 청구지 주소(선택, 일부 결제수단은 {@code address.country} 필수)
 * @param phone 청구지 연락처(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComBillingInfo(
        CheckoutComAddressInfo address,
        CheckoutComPhoneInfo phone
) {
}
