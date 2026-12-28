package com.nebp.pginterface.v2.provider.naverpay.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nebp.pginterface.v2.provider.naverpay.model.NaverPayRecurrentRegistBody;

/**
 * 네이버페이 자동결제 등록 예약({@code POST .../payments/recurrent/regist/v1/reserve}) 및
 * 등록 완료({@code POST .../payments/recurrent/regist/v1/approval}) 응답 레코드입니다.
 *
 * @param code 결과 코드({@code Success})
 * @param message 응답 메시지
 * @param body 등록 예약번호 또는 정식 자동결제 등록번호({@code recurrentId})를 담은 본문 객체
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayRecurrentRegistResponse(
        String code,
        String message,
        NaverPayRecurrentRegistBody body
) {
}
