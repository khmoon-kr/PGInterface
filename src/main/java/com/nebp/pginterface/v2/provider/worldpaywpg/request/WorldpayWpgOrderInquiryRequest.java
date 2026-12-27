package com.nebp.pginterface.v2.provider.worldpaywpg.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 월드페이 WPG 주문 상태 단건 조회({@code <inquiry><orderInquiry orderCode="..."/></inquiry>})
 * 요청 레코드입니다.
 *
 * @param merchantCode WPG 가맹점 코드(필수)
 * @param orderCode 조회할 주문 고유 코드(필수)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldpayWpgOrderInquiryRequest(
        String merchantCode,
        String orderCode
) {
}
