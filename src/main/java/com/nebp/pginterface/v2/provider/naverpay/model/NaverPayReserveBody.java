package com.nebp.pginterface.v2.provider.naverpay.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 네이버페이 단건결제 예약 응답의 {@code body} 객체를 표현하는 불변 레코드입니다.
 *
 * @param reserveId 발급된 결제 예약 번호(50바이트 이내)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayReserveBody(
        String reserveId
) {
}
