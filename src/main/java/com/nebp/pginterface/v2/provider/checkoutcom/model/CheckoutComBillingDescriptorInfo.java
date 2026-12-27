package com.nebp.pginterface.v2.provider.checkoutcom.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 체크아웃닷컴(Checkout.com) 카드 명세서 표기 정보({@code billing_descriptor})를 표현하는
 * 불변 레코드입니다.
 *
 * @param name 고객 카드 명세서에 표시할 가맹점명(선택)
 * @param city 고객 카드 명세서에 표시할 가맹점 도시명(선택)
 * @param reference 동적 명세서 참조 문자열(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComBillingDescriptorInfo(
        String name,
        String city,
        String reference
) {
}
