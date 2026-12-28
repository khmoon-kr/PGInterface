package com.nebp.pginterface.v2.provider.naverpay.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 네이버페이 단건 결제 승인({@code POST .../payments/v2.2/apply/payment}, Form-UrlEncoded) 요청 레코드입니다.
 *
 * @param paymentId 결제 인증 완료 후 발급받은 네이버페이 결제번호(필수, 50바이트 이내)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NaverPayApplyRequest(
        String paymentId
) {

    /**
     * 결제번호로 단건 결제 승인 요청 객체를 생성합니다.
     *
     * @param paymentId 네이버페이 결제번호
     * @return {@link NaverPayApplyRequest} 인스턴스
     */
    public static NaverPayApplyRequest of(String paymentId) {
        return new NaverPayApplyRequest(paymentId);
    }
}
