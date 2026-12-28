package com.nebp.pginterface.v2.provider.naverpay.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nebp.pginterface.v2.provider.naverpay.model.NaverPayRecurrentExpireBody;

/**
 * 네이버페이 자동결제 등록 해지({@code POST .../payments/recurrent/expire/v1/request}) 응답 레코드입니다.
 *
 * @param code 결과 코드({@code Success})
 * @param message 응답 메시지
 * @param body 해지된 자동결제 등록번호를 담은 본문 객체
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayRecurrentExpireResponse(
        String code,
        String message,
        NaverPayRecurrentExpireBody body
) {
}
