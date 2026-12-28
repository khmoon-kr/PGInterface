package com.nebp.pginterface.v2.provider.naverpay.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nebp.pginterface.v2.provider.naverpay.model.NaverPayHistoryBody;

/**
 * 네이버페이 결제 내역 조회({@code POST .../payments/v2.3/list/history} 및
 * {@code POST .../payments/v2.3/list/history/{paymentId}}) 응답 레코드입니다.
 *
 * @param code 결과 코드({@code Success})
 * @param message 응답 메시지
 * @param body 페이징된 결제·취소 내역 목록을 담은 본문 객체
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayHistoryResponse(
        String code,
        String message,
        NaverPayHistoryBody body
) {
}
