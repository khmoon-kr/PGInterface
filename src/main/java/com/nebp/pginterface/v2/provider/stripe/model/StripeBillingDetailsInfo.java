package com.nebp.pginterface.v2.provider.stripe.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 스트라이프 PaymentMethod 객체에 포함되는 청구인 정보({@code billing_details}) 레코드입니다.
 *
 * @param address 청구지 주소
 * @param email 청구인 이메일 주소
 * @param name 청구인 성명
 * @param phone 청구인 전화번호
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record StripeBillingDetailsInfo(
        StripeAddressInfo address,
        String email,
        String name,
        String phone
) {
}
