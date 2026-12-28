package com.nebp.pginterface.v2.provider.naverpay.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nebp.pginterface.v2.provider.naverpay.model.NaverPayCashReceiptItem;
import java.util.List;

/**
 * 네이버페이 현금영수증 금액 조회({@code POST .../payments/v2/receipt/cash-amount}) 응답 레코드입니다.
 *
 * @param code 결과 코드({@code Success})
 * @param message 응답 메시지
 * @param body 결제번호별 현금영수증 발행 대상 금액 목록(불변 방어 복사본)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayCashReceiptResponse(
        String code,
        String message,
        List<NaverPayCashReceiptItem> body
) {

    /**
     * 결제번호별 현금영수증 결과 목록을 불변 리스트로 방어적 복사합니다.
     */
    public NaverPayCashReceiptResponse {
        body = (body != null) ? List.copyOf(body) : List.of();
    }
}
