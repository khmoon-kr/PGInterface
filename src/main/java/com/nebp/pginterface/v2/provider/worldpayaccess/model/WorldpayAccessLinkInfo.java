package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nebp.pginterface.v2.provider.worldpayaccess.WorldpayAccessMasking;

/**
 * 월드페이 엑세스(Worldpay Access) 응답의 {@code _links} 객체(예: {@code self})에 포함되는
 * 리소스 참조 링크 레코드입니다.
 *
 * @param href 리소스 조회에 사용할 HATEOAS 원문 URL 문자열
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldpayAccessLinkInfo(
        String href
) {

    /**
     * 로그·디버그 출력 시 암호화된 {@code linkData} 경로가 평문으로 노출되지 않도록 마스킹된 문자열을 반환합니다.
     *
     * @return {@code linkData} 세그먼트가 마스킹된 표현 문자열
     */
    @Override
    public String toString() {
        return "WorldpayAccessLinkInfo[href=" + WorldpayAccessMasking.MASKER.maskFreeText(href) + "]";
    }
}
