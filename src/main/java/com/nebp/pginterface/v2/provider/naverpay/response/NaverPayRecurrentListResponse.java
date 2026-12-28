package com.nebp.pginterface.v2.provider.naverpay.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nebp.pginterface.v2.provider.naverpay.model.NaverPayRecurrentListBody;

/**
 * 네이버페이 자동결제 등록 내역 조회({@code POST .../payments/recurrent/v1/list}) 응답 레코드입니다.
 *
 * @param code 결과 코드({@code Success})
 * @param message 응답 메시지
 * @param body 페이징된 자동결제 등록 내역을 담은 본문 객체
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayRecurrentListResponse(
        String code,
        String message,
        NaverPayRecurrentListBody body
) {
}
