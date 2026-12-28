package com.nebp.pginterface.v2.provider.naverpay.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 네이버페이 자동결제 과금 승인({@code POST .../payments/recurrent/pay/v3/approval}, Form-UrlEncoded)
 * 요청 레코드입니다.
 *
 * @param paymentId 자동결제 예약({@code recurrent/pay/v3/reserve}) 응답으로 발급받은 네이버페이 결제번호(필수)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NaverPayRecurrentPayApprovalRequest(
        String paymentId
) {

    /**
     * 예약된 결제번호로 자동결제 과금 승인 요청을 생성합니다.
     *
     * @param paymentId 네이버페이 결제번호
     * @return {@link NaverPayRecurrentPayApprovalRequest} 인스턴스
     */
    public static NaverPayRecurrentPayApprovalRequest of(String paymentId) {
        return new NaverPayRecurrentPayApprovalRequest(paymentId);
    }
}
