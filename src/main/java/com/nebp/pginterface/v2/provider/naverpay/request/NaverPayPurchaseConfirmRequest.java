package com.nebp.pginterface.v2.provider.naverpay.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 네이버페이 거래 완료(구매확정, {@code POST .../payments/v1/purchase-confirm}, Form-UrlEncoded)
 * 요청 레코드입니다.
 *
 * @param paymentId 구매 확정할 네이버페이 결제번호(필수)
 * @param requester 요청자 구분(필수, {@code "1"}: 구매자, {@code "2"}: 가맹점 관리자)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NaverPayPurchaseConfirmRequest(
        String paymentId,
        String requester
) {

    /**
     * 가맹점 관리자({@code "2"}) 기준 거래 완료 요청을 생성합니다.
     *
     * @param paymentId 네이버페이 결제번호
     * @return {@link NaverPayPurchaseConfirmRequest} 인스턴스
     */
    public static NaverPayPurchaseConfirmRequest ofMerchant(String paymentId) {
        return new NaverPayPurchaseConfirmRequest(paymentId, "2");
    }
}
