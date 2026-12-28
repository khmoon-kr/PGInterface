package com.nebp.pginterface.v2.provider.naverpay.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nebp.pginterface.v2.provider.naverpay.model.NaverPayPaymentBody;

/**
 * 네이버페이 단건 결제 승인({@code POST .../payments/v2.2/apply/payment}) 및 자동결제 과금 승인
 * ({@code POST .../payments/recurrent/pay/v3/approval}) 응답 레코드입니다.
 *
 * @param code 결과 코드({@code Success})
 * @param message 응답 메시지
 * @param body 결제번호·자동결제 등록번호·결제 상세({@code detail})를 담은 본문 객체
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayApplyResponse(
        String code,
        String message,
        NaverPayPaymentBody body
) {
}
