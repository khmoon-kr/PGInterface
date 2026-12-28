package com.nebp.pginterface.v2.provider.naverpay.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nebp.pginterface.v2.provider.naverpay.model.NaverPayReserveBody;

/**
 * 네이버페이 단건결제 예약({@code POST .../payments/v2/reserve}) 응답 레코드입니다.
 *
 * @param code 결과 코드({@code Success})
 * @param message 응답 메시지
 * @param body 발급된 {@code reserveId}를 담은 본문 객체
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayReserveResponse(
        String code,
        String message,
        NaverPayReserveBody body
) {
}
