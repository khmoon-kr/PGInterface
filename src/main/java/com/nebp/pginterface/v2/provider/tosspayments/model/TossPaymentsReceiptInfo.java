package com.nebp.pginterface.v2.provider.tosspayments.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 토스페이먼츠 결제 응답({@code Payment.receipt})의 발행된 매출전표·영수증 URL 정보를
 * 역직렬화하는 불변 DTO 레코드입니다.
 *
 * @param url 구매자에게 제공할 수 있는 발행 영수증 확인 URL
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record TossPaymentsReceiptInfo(
        String url
) {
}
