package com.nebp.pginterface.v2.provider.naverpay.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 네이버페이 자동결제 과금 예약({@code recurrent/pay/v3/reserve}) 응답의 {@code body} 객체를
 * 표현하는 불변 레코드입니다.
 *
 * @param recurrentId 과금 대상 자동결제 등록번호({@code toString()}에서 {@code [MASKED]} 처리)
 * @param paymentId 후속 자동결제 승인({@code recurrent/pay/v3/approval})에 전달할 네이버페이 결제번호
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayRecurrentPayReserveBody(
        String recurrentId,
        String paymentId
) {

    /**
     * 자동결제 등록번호({@code recurrentId})를 {@code [MASKED]}로 치환해 반환합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "NaverPayRecurrentPayReserveBody[recurrentId="
                + (recurrentId != null ? "[MASKED]" : "null")
                + ", paymentId=" + paymentId + "]";
    }
}
