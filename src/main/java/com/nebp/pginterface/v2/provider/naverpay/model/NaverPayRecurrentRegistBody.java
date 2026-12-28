package com.nebp.pginterface.v2.provider.naverpay.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 네이버페이 자동결제 등록 예약({@code recurrent/regist/v1/reserve}) 및 등록 완료
 * ({@code recurrent/regist/v1/approval}) 응답의 {@code body} 객체를 표현하는 불변 레코드입니다.
 *
 * @param reserveId 자동결제 등록 예약 번호
 * @param tempReceiptId 등록 페이지 복귀 시 전달된 임시 접수 번호({@code toString()}에서 마스킹)
 * @param recurrentId 정식 발급된 자동결제 등록번호({@code toString()}에서 마스킹)
 * @param userEmail 자동결제 등록 유저 이메일({@code toString()}에서 마스킹)
 * @param userIdentifier 암호화된 사용자 구분값({@code toString()}에서 마스킹)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayRecurrentRegistBody(
        String reserveId,
        String tempReceiptId,
        String recurrentId,
        String userEmail,
        String userIdentifier
) {

    /**
     * 자동결제 등록번호, 임시 접수 번호, 이메일 및 암호화 사용자 구분값을 {@code [MASKED]}로 출력합니다.
     *
     * @return 민감 인증·식별 정보가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "NaverPayRecurrentRegistBody[reserveId=" + reserveId
                + ", tempReceiptId=" + (tempReceiptId != null ? "[MASKED]" : "null")
                + ", recurrentId=" + (recurrentId != null ? "[MASKED]" : "null")
                + ", userEmail=" + (userEmail != null ? "[MASKED]" : "null")
                + ", userIdentifier=" + (userIdentifier != null ? "[MASKED]" : "null") + "]";
    }
}
