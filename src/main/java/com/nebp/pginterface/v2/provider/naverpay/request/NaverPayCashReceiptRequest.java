package com.nebp.pginterface.v2.provider.naverpay.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/**
 * 네이버페이 현금영수증 발행 대상 금액 조회({@code POST .../payments/v2/receipt/cash-amount}, JSON)
 * 요청 본문 레코드입니다.
 *
 * @param paymentIds 조회할 네이버페이 결제번호 목록(필수, 최대 100개)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NaverPayCashReceiptRequest(
        List<String> paymentIds
) {

    /**
     * 결제번호 목록을 불변 리스트로 방어적 복사합니다.
     */
    public NaverPayCashReceiptRequest {
        paymentIds = (paymentIds != null) ? List.copyOf(paymentIds) : List.of();
    }

    /**
     * 단일 결제번호에 대한 현금영수증 금액 조회 요청을 생성합니다.
     *
     * @param paymentId 네이버페이 결제번호
     * @return {@link NaverPayCashReceiptRequest} 인스턴스
     */
    public static NaverPayCashReceiptRequest ofSingle(String paymentId) {
        return new NaverPayCashReceiptRequest(List.of(paymentId));
    }
}
