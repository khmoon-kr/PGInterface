package com.nebp.pginterface.v2.provider.naverpay.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nebp.pginterface.v2.provider.naverpay.model.NaverPayRecurrentPayReserveBody;

/**
 * 네이버페이 자동결제 과금 예약({@code POST .../payments/recurrent/pay/v3/reserve}) 응답 레코드입니다.
 *
 * @param code 결과 코드({@code Success})
 * @param message 응답 메시지
 * @param body 자동결제 등록번호와 후속 승인용 {@code paymentId}를 담은 본문 객체
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayRecurrentPayReserveResponse(
        String code,
        String message,
        NaverPayRecurrentPayReserveBody body
) {
}
