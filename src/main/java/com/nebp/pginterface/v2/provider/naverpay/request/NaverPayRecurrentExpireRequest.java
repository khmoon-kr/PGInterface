package com.nebp.pginterface.v2.provider.naverpay.request;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * 네이버페이 자동결제 등록 해지({@code POST .../payments/recurrent/expire/v1/request}, Form-UrlEncoded)
 * 요청 레코드입니다.
 *
 * @param recurrentId 해지할 자동결제 등록번호(필수, {@code toString()}에서 마스킹)
 * @param expireRequester 해지 요청자 구분(필수, {@code "1"}: 구매자, {@code "2"}: 가맹점 관리자)
 * @param expireReason 해지 사유(필수, 256바이트 이내)
 */
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NaverPayRecurrentExpireRequest(
        String recurrentId,
        String expireRequester,
        String expireReason
) {

    /**
     * 자동결제 등록번호({@code recurrentId})를 {@code [MASKED]}로 치환해 반환합니다.
     *
     * @return 민감 필드가 마스킹된 문자열 표현
     */
    @Override
    public String toString() {
        return "NaverPayRecurrentExpireRequest[recurrentId="
                + (recurrentId != null ? "[MASKED]" : "null")
                + ", expireRequester=" + expireRequester
                + ", expireReason=" + expireReason + "]";
    }
}
