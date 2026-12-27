package com.nebp.pginterface.v2.provider.checkoutcom.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 체크아웃닷컴(Checkout.com) HAL 응답의 {@code _links} 맵 원소({@code self}, {@code redirect},
 * {@code actions}, {@code capture}, {@code void}, {@code refund}, {@code payment})를 표현하는
 * 불변 링크 레코드입니다.
 *
 * @param href 대상 리소스 또는 리다이렉트 URL
 * @param title 선택적 링크 제목
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record CheckoutComLinkInfo(
        String href,
        String title
) {
}
