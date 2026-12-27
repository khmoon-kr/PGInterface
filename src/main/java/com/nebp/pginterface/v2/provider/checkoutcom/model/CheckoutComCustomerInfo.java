package com.nebp.pginterface.v2.provider.checkoutcom.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 체크아웃닷컴(Checkout.com) 요청·응답에서 공통으로 사용되는 고객({@code customer}) 정보를
 * 표현하는 불변 레코드입니다.
 *
 * @param id 체크아웃닷컴 고객 식별자(예: {@code cus_...}, 선택)
 * @param email 고객 이메일 주소(선택)
 * @param name 고객 성명(선택)
 * @param phone 고객 전화번호(선택)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComCustomerInfo(
        String id,
        String email,
        String name,
        CheckoutComPhoneInfo phone
) {
}
