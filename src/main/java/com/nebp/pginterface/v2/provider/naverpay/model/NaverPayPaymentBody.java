package com.nebp.pginterface.v2.provider.naverpay.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 네이버페이 단건 결제 승인 및 자동결제 승인 응답의 {@code body} 객체를 표현하는 불변 레코드입니다.
 *
 * @param paymentId 네이버페이 결제번호
 * @param recurrentId 자동결제 등록번호(자동결제 승인 응답 시 포함, {@code toString()}에서 마스킹)
 * @param detail 결제 승인 결과 상세 객체
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayPaymentBody(
        String paymentId,
        String recurrentId,
        NaverPayPaymentDetail detail
) {

    /**
     * 자동결제 등록번호({@code recurrentId})를 {@code [MASKED]}로 마스킹한 문자열을 반환합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "NaverPayPaymentBody[paymentId=" + paymentId
                + ", recurrentId=" + (recurrentId != null ? "[MASKED]" : "null")
                + ", detail=" + detail + "]";
    }
}
