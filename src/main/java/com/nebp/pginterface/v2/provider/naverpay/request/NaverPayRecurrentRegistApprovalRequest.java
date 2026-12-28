package com.nebp.pginterface.v2.provider.naverpay.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 네이버페이 자동결제 등록 완료({@code POST .../payments/recurrent/regist/v1/approval}, Form-UrlEncoded)
 * 요청 레코드입니다.
 *
 * @param reserveId 자동결제 등록 예약 번호(필수)
 * @param tempReceiptId 등록 페이지 인증 복귀 시 전달받은 임시 접수 번호(필수, {@code toString()}에서 마스킹)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NaverPayRecurrentRegistApprovalRequest(
        String reserveId,
        String tempReceiptId
) {

    /**
     * 일회성 인증 자격인 {@code tempReceiptId}가 로그에 평문 노출되지 않도록 마스킹해 반환합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "NaverPayRecurrentRegistApprovalRequest[reserveId=" + reserveId
                + ", tempReceiptId=" + (tempReceiptId != null ? "[MASKED]" : "null") + "]";
    }
}
