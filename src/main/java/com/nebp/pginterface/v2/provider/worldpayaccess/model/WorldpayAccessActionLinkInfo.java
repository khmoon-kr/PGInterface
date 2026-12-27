package com.nebp.pginterface.v2.provider.worldpayaccess.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.nebp.pginterface.v2.provider.worldpayaccess.WorldpayAccessMasking;

/**
 * 월드페이 엑세스(Worldpay Access) 응답의 {@code _actions} 맵 항목으로 반환되는
 * 후속 실행 액션 링크({@code supply3dsDeviceData}, {@code complete3dsChallenge}, {@code settlePayment} 등)
 * 레코드입니다.
 *
 * @param href 후속 API 호출 시 재인코딩 없이 그대로 호출할 HATEOAS 액션 URL
 * @param method 호출에 사용할 HTTP 메서드(예: {@code "POST"})
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldpayAccessActionLinkInfo(
        String href,
        String method
) {

    /**
     * 로그·디버그 출력 시 암호화된 {@code linkData} 경로가 평문으로 노출되지 않도록 마스킹된 문자열을 반환합니다.
     *
     * @return {@code linkData} 세그먼트가 마스킹된 표현 문자열
     */
    @Override
    public String toString() {
        return "WorldpayAccessActionLinkInfo[href="
                + WorldpayAccessMasking.MASKER.maskFreeText(href)
                + ", method=" + method + "]";
    }
}
