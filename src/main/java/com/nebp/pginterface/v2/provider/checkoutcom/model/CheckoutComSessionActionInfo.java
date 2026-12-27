package com.nebp.pginterface.v2.provider.checkoutcom.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 체크아웃닷컴(Checkout.com) Flow 세션 제출·완료 응답에서 추가 고객 인증(3DS 또는 외부 결제창 리다이렉트)이
 * 필요할 때 반환되는 후속 액션({@code action}) 정보를 표현하는 불변 레코드입니다.
 *
 * @param type 요구되는 후속 액션 유형(예: {@code 3ds}, {@code redirect})
 * @param url 고객 또는 Flow 컴포넌트가 이동·처리할 대상 URL
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComSessionActionInfo(
        String type,
        String url
) {
}
