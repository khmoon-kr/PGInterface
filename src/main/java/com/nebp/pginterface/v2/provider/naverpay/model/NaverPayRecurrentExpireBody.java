package com.nebp.pginterface.v2.provider.naverpay.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * 네이버페이 자동결제 등록 해지({@code recurrent/expire/v1/request}) 응답의 {@code body} 객체를
 * 표현하는 불변 레코드입니다.
 *
 * @param recurrentId 해지 완료된 자동결제 등록번호({@code toString()}에서 {@code [MASKED]} 처리)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NaverPayRecurrentExpireBody(
        String recurrentId
) {

    /**
     * 해지된 자동결제 등록번호({@code recurrentId})를 {@code [MASKED]}로 치환해 반환합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "NaverPayRecurrentExpireBody[recurrentId=" + (recurrentId != null ? "[MASKED]" : "null") + "]";
    }
}
